package dev.kevin.kevbagage.domain.session

import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Verdict

/** Pourquoi l'indice propose ce bagage à cet endroit. */
enum class HintReason {
    /** Ce recoin ne peut accueillir qu'un seul bagage. */
    ONLY_FIT,

    /** La contrainte du bagage (fragile, poulet, lourd) ne lui laisse presque pas le choix. */
    RULE,

    /** Le plus encombrant d'abord : les petits se glissent ensuite. */
    BIGGEST,

    /** Le recoin le plus serré d'abord. */
    TIGHT,
}

/** Un indice qui s'explique, sans jouer à la place du joueur. */
sealed interface Hint {
    data class Place(
        val pieceId: Int,
        val at: Placement,
        val reason: HintReason,
    ) : Hint

    /** La position est sans issue, mais reprendre ce bagage la débloque. */
    data class Remove(
        val pieceId: Int,
    ) : Hint

    /** Rien ne se débloque en reprenant un seul bagage : mieux vaut recommencer. */
    data object Restart : Hint

    /** Recherche trop longue : pas d'indice sûr. */
    data object None : Hint
}

/** Calcul des indices : pur, utilisable hors du fil principal. */
object Hints {
    /** Indice pour [state] ; [recent] liste les bagages posés, du plus récent au plus ancien. */
    fun hintFor(
        state: GameState,
        recent: List<Int> = emptyList(),
        budget: Int = Solver.DEFAULT_BUDGET,
    ): Hint {
        if (state.status == Status.WON) return Hint.None
        val solution = Solver.solve(state, budget)
        return when (solution.verdict) {
            Verdict.UNKNOWN -> Hint.None
            Verdict.DEAD -> unblock(state, recent, budget)
            Verdict.WINNABLE -> explain(state, solution.steps.associate { it.pieceId to it.at })
        }
    }

    /** Le bagage de la solution qui remplit le recoin le plus serré, et pourquoi. */
    private fun explain(
        state: GameState,
        plan: Map<Int, Placement>,
    ): Hint {
        val level = state.level
        val index = level.index
        val occupied = Rules.occupied(state)
        var bestBit = -1
        var bestCount = Int.MAX_VALUE
        for (c in level.board.cells) {
            val bit = level.board.bit(c.x, c.y)
            if (occupied and (1L shl bit) != 0L) continue
            val n = index.byCell[bit].count { !state.isPlaced(it.pieceId) && it.mask and occupied == 0L }
            if (n < bestCount) {
                bestCount = n
                bestBit = bit
            }
        }
        val (id, at) = plan.entries.first { (id, at) -> index.mask(id, at) and (1L shl bestBit) != 0L }
        val piece = level.pieces[id]
        val biggest = plan.keys.maxOf { level.pieces[it].shape.size }
        val reason =
            when {
                bestCount == 1 -> HintReason.ONLY_FIT
                piece.tag != Tag.NONE -> HintReason.RULE
                piece.shape.size == biggest -> HintReason.BIGGEST
                else -> HintReason.TIGHT
            }
        return Hint.Place(id, at, reason)
    }

    /** Cherche le bagage à reprendre pour retrouver une position gagnable (les plus récents d'abord). */
    private fun unblock(
        state: GameState,
        recent: List<Int>,
        budget: Int,
    ): Hint {
        val placed = state.placed.indices.filter { state.isPlaced(it) }
        val order = recent.filter { it in placed } + placed.filter { it !in recent }
        for (id in order) {
            val without = Rules.conclude(state.copy(placed = state.placed.toMutableList().also { it[id] = null }))
            if (Solver.solve(without, budget / order.size.coerceAtLeast(1)).verdict == Verdict.WINNABLE) return Hint.Remove(id)
        }
        return Hint.Restart
    }
}
