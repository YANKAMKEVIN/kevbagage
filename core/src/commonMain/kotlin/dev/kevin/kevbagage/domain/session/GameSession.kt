package dev.kevin.kevbagage.domain.session

import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Move
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver

/** Partie en cours, telle qu'on la sauvegarde : les coups joués (codés en entiers) et l'aide utilisée. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
) {
    /** Rien à garder : aucun coup, aucun indice (un indice vu reste compté, même avant le premier coup). */
    val blank: Boolean get() = moves.isEmpty() && hints == 0
}

/**
 * Une partie sur un niveau : état courant, rotation de chaque bagage qui attend sur le trottoir,
 * historique pour annuler (gratuit et illimité, même bloqué) et décompte de l'aide pour les étoiles.
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Move>()
    private val trayRot = IntArray(level.pieces.size) { level.pieces[it].startRot }

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    val moves: List<Move> get() = played.toList()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    /** Rotation actuelle de chaque bagage : celle de sa pose, ou celle qu'il a sur le trottoir. */
    val rotations: List<Int> get() = trayRot.toList()

    init {
        // Une sauvegarde abîmée s'arrête au premier coup impossible : la partie reste jouable.
        for (code in saved.moves) {
            val move = Move.decode(code) ?: break
            if (play(move) !is MoveResult.Moved) break
        }
    }

    fun place(
        pieceId: Int,
        at: Placement,
    ): MoveResult = play(Move.Place(pieceId, at))

    fun remove(pieceId: Int): MoveResult = play(Move.Remove(pieceId))

    private fun play(move: Move): MoveResult {
        val result = Rules.play(state, move)
        if (result is MoveResult.Moved) {
            history += state
            played += move
            state = result.state
            if (move is Move.Place) trayRot[move.pieceId] = move.at.rot
        }
        return result
    }

    /** Tourne d'un quart de tour un bagage qui attend sur le trottoir (ce n'est pas un coup). */
    fun rotate(pieceId: Int): Boolean {
        if (pieceId !in trayRot.indices || state.isPlaced(pieceId) || state.status == Status.WON) return false
        trayRot[pieceId] = (trayRot[pieceId] + 1) % TURNS
        return true
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return true
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        level.pieces.forEach { trayRot[it.id] = it.startRot }
        // Recommencer efface les annulations, pas les indices déjà vus.
        undos = 0
    }

    fun snapshot(): SavedRun = SavedRun(played.map { it.encode() }, undos, hints)

    /** Bagages posés, du plus récent au plus ancien. */
    fun recent(): List<Int> =
        played
            .asReversed()
            .map {
                when (it) {
                    is Move.Place -> it.pieceId
                    is Move.Remove -> it.pieceId
                }
            }.distinct()
            .filter { state.isPlaced(it) }

    /** Compte un indice demandé (il coûte une étoile). */
    fun useHint() {
        hints++
    }

    /** Demande un indice sur la position actuelle. */
    fun hint(budget: Int = Solver.DEFAULT_BUDGET): Hint {
        if (state.status == Status.WON) return Hint.None
        useHint()
        return Hints.hintFor(state, recent(), budget)
    }

    /** Étoiles d'une victoire : 3 sans aucune aide, 2 sans indice, 1 sinon. */
    fun stars(): Int =
        when {
            hints == 0 && undos == 0 -> 3
            hints == 0 -> 2
            else -> 1
        }

    private companion object {
        const val TURNS = 4
    }
}
