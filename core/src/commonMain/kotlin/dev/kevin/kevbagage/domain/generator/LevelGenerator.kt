package dev.kevin.kevbagage.domain.generator

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Piece
import dev.kevin.kevbagage.domain.model.Shape
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32

/**
 * Paramètres d'un niveau généré : les silhouettes de taxi possibles, la taille des bagages, le nombre
 * de bagages qui portent chaque contrainte, et s'ils attendent tournés au hasard sur le trottoir.
 */
data class GenParams(
    val bodies: List<Board>,
    val minSize: Int,
    val maxSize: Int,
    val fragile: Int = 0,
    val poulet: Int = 0,
    val lourd: Int = 0,
    val turned: Boolean = true,
) {
    val tags: Map<Tag, Int> get() = mapOf(Tag.FRAGILE to fragile, Tag.POULET to poulet, Tag.LOURD to lourd)
}

/**
 * Générateur reproductible (même graine, même niveau) et gagnable par construction : il découpe le
 * taxi en bagages (pavage aléatoire), puis donne les contraintes à des bagages qui les respectent déjà
 * dans ce découpage. La solution existe donc toujours ; le solveur la retrouve dans les tests.
 */
object LevelGenerator {
    /** Essais de découpage avant d'abandonner (la génération est bornée : jamais de boucle sans fin). */
    const val ATTEMPTS = 300

    fun generate(
        params: GenParams,
        seed: Long,
        attempts: Int = ATTEMPTS,
    ): Level? {
        require(params.minSize in 1..params.maxSize) { "Tailles de bagages invalides" }
        val rng = Mulberry32(seed)
        repeat(attempts) {
            val board = params.bodies[rng.nextInt(params.bodies.size)]
            val parts = Partition.cut(board, params.minSize, params.maxSize, rng) ?: return@repeat
            val level = dress(board, parts, params, rng) ?: return@repeat
            if (Rules.validate(level) == null) return level
        }
        return null
    }

    /** Habille le découpage : contraintes, allures, ordre sur le trottoir et rotations de départ. */
    private fun dress(
        board: Board,
        parts: List<List<Cell>>,
        params: GenParams,
        rng: Mulberry32,
    ): Level? {
        val kinds = arrayOfNulls<Kind>(parts.size)
        for ((tag, count) in params.tags) {
            val eligible = parts.indices.filter { kinds[it] == null && fits(board, parts[it], tag) }
            if (eligible.size < count) return null
            shuffled(eligible, rng).take(count).forEach { kinds[it] = Kind.of(tag) }
        }
        val order = shuffled(parts.indices.toList(), rng)
        val pieces =
            order.mapIndexed { id, i ->
                val shape = Shape.of(parts[i])
                val kind = kinds[i] ?: plainKind(shape, rng)
                val turns = shape.distinctRotations
                Piece(id, shape, kind, if (params.turned) turns[rng.nextInt(turns.size)] else 0)
            }
        return Level(board, pieces)
    }

    /** Le bagage respecte déjà la contrainte à sa place dans le découpage. */
    private fun fits(
        board: Board,
        cells: List<Cell>,
        tag: Tag,
    ): Boolean =
        when (tag) {
            Tag.NONE -> true
            Tag.FRAGILE -> cells.all { !board.inside(it.x, it.y - 1) || Cell(it.x, it.y - 1) in cells }
            Tag.POULET -> cells.any { board.isWindow(it.x, it.y) }
            Tag.LOURD ->
                cells.all { board.zone(it.x, it.y) == board.zone(cells[0].x, cells[0].y) } &&
                    cells.any { board.isFloor(it.x, it.y) }
        }

    /** L'allure suit la forme : une natte roulée est longue, un carton ou une valise sont pleins. */
    private fun plainKind(
        shape: Shape,
        rng: Mulberry32,
    ): Kind {
        val straight = shape.width == 1 || shape.height == 1
        val full = shape.width * shape.height == shape.size
        return when {
            straight && shape.size >= LONG -> Kind.NATTE
            full -> if (rng.nextInt(2) == 0) Kind.VALISE else Kind.CARTON
            else -> if (rng.nextInt(2) == 0) Kind.SAC else Kind.BANANES
        }
    }

    internal fun <T> shuffled(
        items: List<T>,
        rng: Mulberry32,
    ): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list
    }

    private const val LONG = 3
}
