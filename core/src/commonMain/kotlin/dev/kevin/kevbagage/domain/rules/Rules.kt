package dev.kevin.kevbagage.domain.rules

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Loss
import dev.kevin.kevbagage.domain.model.Move
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.model.Status

/**
 * Règles du chargement.
 *  - Un bagage se pose dans le coffre ou sur la galerie, sans déborder ni chevaucher un autre.
 *  - Le fragile touche le toit partout (rien ne pourra se poser dessus), le poulet touche une fenêtre,
 *    le bidon lourd repose sur le plancher du coffre.
 *  - On peut reprendre un bagage posé, ou le déplacer.
 *  - Gagné quand tout est casé (il ne reste alors aucun trou) ; bloqué si un bagage ne trouve plus de place
 *    ou si un recoin vide est trop petit pour tous ceux qui restent.
 */
object Rules {
    fun initial(level: Level): GameState {
        val start = GameState(level, List(level.pieces.size) { null }, Status.PLAYING)
        return conclude(start)
    }

    /** Cases déjà occupées. */
    fun occupied(state: GameState): Long =
        state.placed.foldIndexed(0L) { id, m, at -> if (at == null) m else m or state.level.index.mask(id, at) }

    /** Pourquoi [pieceId] ne peut pas aller en [at] maintenant ; `null` si la pose est permise. */
    fun refusal(
        state: GameState,
        pieceId: Int,
        at: Placement,
    ): Refusal? {
        val level = state.level
        Fit.refusal(level.board, level.pieces[pieceId], at)?.let { return it }
        val others = state.placed.foldIndexed(0L) { id, m, p -> if (p == null || id == pieceId) m else m or level.index.mask(id, p) }
        return if (level.index.mask(pieceId, at) and others != 0L) Refusal.OVERLAP else null
    }

    fun play(
        state: GameState,
        move: Move,
    ): MoveResult {
        val id =
            when (move) {
                is Move.Place -> move.pieceId
                is Move.Remove -> move.pieceId
            }
        if (id !in state.level.pieces.indices) return MoveResult.Ignored
        val canRemove = state.status != Status.WON && state.isPlaced(id)
        return when (move) {
            is Move.Remove -> if (canRemove) moved(state, id, null, move) else MoveResult.Ignored
            is Move.Place -> {
                if (state.status != Status.PLAYING && !canRemove) return MoveResult.Ignored
                if (state.status == Status.LOST && !state.isPlaced(id)) return MoveResult.Ignored
                refusal(state, id, move.at)?.let { return MoveResult.Refused(id, it) }
                moved(state, id, move.at, move)
            }
        }
    }

    private fun moved(
        state: GameState,
        id: Int,
        at: Placement?,
        move: Move,
    ): MoveResult.Moved {
        val placed = state.placed.toMutableList().also { it[id] = at }
        return MoveResult.Moved(conclude(GameState(state.level, placed, Status.PLAYING)), move)
    }

    /** Gagné, bloqué ou en cours. */
    fun conclude(state: GameState): GameState {
        if (state.remaining == 0) return state.copy(status = Status.WON, loss = null)
        val loss = loss(state) ?: return state.copy(status = Status.PLAYING, loss = null)
        return state.copy(status = Status.LOST, loss = loss)
    }

    /** Le blocage évident de la position, s'il y en a un. */
    fun loss(state: GameState): Loss? {
        val index = state.level.index
        val occupied = occupied(state)
        val waiting = state.placed.indices.filter { state.placed[it] == null }
        waiting.firstOrNull { id -> index.options[id].none { it.mask and occupied == 0L } }?.let { return Loss.NoRoom(it) }
        val smallest =
            waiting.minOf {
                state.level.pieces[it]
                    .shape.size
            }
        return holes(state.level.board, occupied).firstOrNull { it.size < smallest }?.let { Loss.Hole(it) }
    }

    /** Les recoins vides : groupes de cases libres qui se touchent par un côté. */
    fun holes(
        board: Board,
        occupied: Long,
    ): List<List<Cell>> {
        val seen = HashSet<Cell>()
        val groups = ArrayList<List<Cell>>()
        for (start in board.cells) {
            if (start in seen || occupied and (1L shl board.bit(start.x, start.y)) != 0L) continue
            val group = ArrayList<Cell>()
            val stack = ArrayDeque(listOf(start))
            seen += start
            while (stack.isNotEmpty()) {
                val c = stack.removeLast()
                group += c
                for (n in listOf(Cell(c.x + 1, c.y), Cell(c.x - 1, c.y), Cell(c.x, c.y + 1), Cell(c.x, c.y - 1))) {
                    val free = board.inside(n.x, n.y) && occupied and (1L shl board.bit(n.x, n.y)) == 0L
                    if (free && seen.add(n)) stack += n
                }
            }
            groups += group.sortedWith(compareBy({ it.y }, { it.x }))
        }
        return groups
    }

    /** Un niveau est cohérent si les bagages ont exactement autant de cases que le taxi. */
    fun validate(level: Level): String? {
        val board = level.board
        return when {
            board.width > Move.GRID || board.height > Move.GRID -> "Taxi trop grand"
            board.width * board.height > Board.MAX_CELLS -> "Trop de cases"
            level.pieces.isEmpty() || level.pieces.size > Move.MAX_PIECES -> "Nombre de bagages invalide"
            level.pieces.withIndex().any { (i, p) -> p.id != i } -> "Identifiants de bagages désordonnés"
            level.pieces.sumOf { it.shape.size } != board.cells.size -> "Cases et bagages ne correspondent pas"
            level.pieces.any { level.index.options[it.id].isEmpty() } -> "Un bagage n'a aucune place possible"
            else -> null
        }
    }
}
