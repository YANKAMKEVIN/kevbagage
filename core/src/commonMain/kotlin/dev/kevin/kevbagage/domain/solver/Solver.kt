package dev.kevin.kevbagage.domain.solver

import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.rules.Option
import dev.kevin.kevbagage.domain.rules.Rules

enum class Verdict { WINNABLE, DEAD, UNKNOWN }

/** Une pose de la solution. */
data class Step(
    val pieceId: Int,
    val at: Placement,
)

/** Résultat d'une recherche : verdict, et les poses qui terminent le chargement si c'est gagnable. */
data class Solution(
    val verdict: Verdict,
    val steps: List<Step> = emptyList(),
    val nodes: Int = 0,
)

/**
 * Solveur de pavage exact : à chaque nœud, il remplit la case libre qui a le moins de poses possibles,
 * en essayant chaque bagage restant (un seul par groupe de bagages identiques) ; il garde en mémoire les
 * positions sans issue. Sert à vérifier les niveaux, à mesurer leur difficulté (nombre de solutions),
 * à signaler une impasse et à donner un indice qui s'explique.
 */
object Solver {
    const val DEFAULT_BUDGET = 40_000

    fun solve(
        state: GameState,
        budget: Int = DEFAULT_BUDGET,
    ): Solution {
        if (state.status == Status.WON) return Solution(Verdict.WINNABLE)
        if (state.status == Status.LOST) return Solution(Verdict.DEAD)
        val search = Search(state, budget, cap = 1)
        val path = ArrayList<Step>()
        val found = search.count(Rules.occupied(state), waiting(state), path)
        val verdict =
            when {
                search.exhausted -> Verdict.UNKNOWN
                found > 0 -> Verdict.WINNABLE
                else -> Verdict.DEAD
            }
        return Solution(verdict, if (verdict == Verdict.WINNABLE) path.reversed() else emptyList(), search.nodes)
    }

    /** Nombre de chargements différents (bagages identiques confondus), plafonné à [cap] ; `null` si la recherche n'a pas fini. */
    fun count(
        state: GameState,
        cap: Int,
        budget: Int = DEFAULT_BUDGET * 4,
    ): Int? {
        if (state.status == Status.WON) return 1
        if (state.status == Status.LOST) return 0
        val search = Search(state, budget, cap)
        val n = search.count(Rules.occupied(state), waiting(state), null)
        return if (search.exhausted) null else n
    }

    private fun waiting(state: GameState): Long = state.placed.foldIndexed(0L) { id, m, p -> if (p == null) m or (1L shl id) else m }

    private class Search(
        state: GameState,
        private val budget: Int,
        private val cap: Int,
    ) {
        private val index = state.level.index
        private val full = index.full
        private val memo = HashMap<Key, Int>()
        var nodes = 0
        var exhausted = false

        /** Nombre de solutions depuis cette position (au plus [cap]) ; [path] reçoit la première, à l'envers. */
        fun count(
            occupied: Long,
            waiting: Long,
            path: MutableList<Step>?,
        ): Int {
            if (waiting == 0L) return 1
            val key = Key(occupied, waiting)
            val known = memo[key]
            if (known != null && (path == null || known == 0)) return known
            if (++nodes > budget) exhausted = true
            val choices = if (exhausted) null else tightest(occupied, waiting)
            if (choices == null) {
                if (!exhausted) memo[key] = 0
                return 0
            }
            val total = branch(choices, occupied, waiting, path)
            if (!exhausted) memo[key] = total
            return total
        }

        private fun branch(
            choices: List<Option>,
            occupied: Long,
            waiting: Long,
            path: MutableList<Step>?,
        ): Int {
            var total = 0
            for (o in choices) {
                val n = count(occupied or o.mask, waiting and (1L shl o.pieceId).inv(), path)
                if (n > 0 && path != null && total == 0) path += Step(o.pieceId, o.at)
                total += n
                if (exhausted || total >= cap) break
            }
            return total.coerceAtMost(cap)
        }

        /** Les poses possibles pour la case libre la plus contrainte ; `null` si une case n'en a aucune. */
        private fun tightest(
            occupied: Long,
            waiting: Long,
        ): List<Option>? {
            var free = full and occupied.inv()
            var best: List<Option>? = null
            while (free != 0L) {
                val bit = free.countTrailingZeroBits()
                free = free and (1L shl bit).inv()
                val list = index.byCell[bit].filter { fits(it, occupied, waiting) }
                if (list.isEmpty()) return null
                if (best == null || list.size < best.size) best = list
                if (best.size == 1) break
            }
            return best
        }

        /** La pose tient, et c'est le premier bagage libre de son groupe (les bagages identiques ne comptent qu'une fois). */
        private fun fits(
            o: Option,
            occupied: Long,
            waiting: Long,
        ): Boolean {
            if (o.mask and occupied != 0L || waiting and (1L shl o.pieceId) == 0L) return false
            val g = index.group[o.pieceId]
            for (other in 0 until o.pieceId) {
                if (index.group[other] == g && waiting and (1L shl other) != 0L) return false
            }
            return true
        }
    }

    private data class Key(
        val occupied: Long,
        val waiting: Long,
    )
}
