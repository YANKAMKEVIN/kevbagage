package dev.kevin.kevbagage.domain.generator

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kit.random.Mulberry32

/**
 * Découpe aléatoire du taxi en bagages (polyominos) de [minSize] à [maxSize] cases, sans franchir la
 * limite entre coffre et galerie. On part toujours de la case libre la plus enclavée et l'on grandit vers
 * les cases les plus enclavées : on évite ainsi les cases orphelines qu'aucun bagage ne pourrait couvrir.
 */
internal object Partition {
    fun cut(
        board: Board,
        minSize: Int,
        maxSize: Int,
        rng: Mulberry32,
    ): List<List<Cell>>? {
        val free = LinkedHashSet(board.cells)
        val parts = ArrayList<List<Cell>>()
        while (free.isNotEmpty()) {
            val start = mostEnclosed(free.toList(), board, free, rng)
            val target = minSize + rng.nextInt(maxSize - minSize + 1)
            val part = arrayListOf(start)
            free -= start
            while (part.size < target) {
                val frontier =
                    part.flatMap { neighbors(it) }.distinct().filter {
                        it in free &&
                            board.zone(it.x, it.y) == board.zone(start.x, start.y)
                    }
                if (frontier.isEmpty()) break
                val next = if (rng.next() < GREEDY) mostEnclosed(frontier, board, free, rng) else frontier[rng.nextInt(frontier.size)]
                part += next
                free -= next
            }
            if (part.size < minSize || pockets(board, free).any { it < minSize }) return null
            parts += part
        }
        return parts
    }

    private fun neighbors(c: Cell) = listOf(Cell(c.x + 1, c.y), Cell(c.x - 1, c.y), Cell(c.x, c.y + 1), Cell(c.x, c.y - 1))

    /** La case de [candidates] qui a le moins de voisines libres (au hasard entre les ex aequo). */
    private fun mostEnclosed(
        candidates: List<Cell>,
        board: Board,
        free: Set<Cell>,
        rng: Mulberry32,
    ): Cell {
        val degree = candidates.associateWith { c -> neighbors(c).count { it in free && board.zone(it.x, it.y) == board.zone(c.x, c.y) } }
        val min = degree.values.min()
        val best = candidates.filter { degree.getValue(it) == min }
        return best[rng.nextInt(best.size)]
    }

    /** Tailles des groupes de cases libres (même zone, côte à côte). */
    private fun pockets(
        board: Board,
        free: Set<Cell>,
    ): List<Int> {
        val seen = HashSet<Cell>()
        val sizes = ArrayList<Int>()
        for (start in free) {
            if (!seen.add(start)) continue
            var size = 0
            val stack = ArrayDeque(listOf(start))
            while (stack.isNotEmpty()) {
                val c = stack.removeLast()
                size++
                neighbors(c).filter { it in free && board.zone(it.x, it.y) == board.zone(c.x, c.y) && seen.add(it) }.forEach { stack += it }
            }
            sizes += size
        }
        return sizes
    }

    private const val GREEDY = 0.55
}
