package dev.kevin.kevbagage.domain.model

/** Une case de la grille (x vers la droite, y vers le bas). */
data class Cell(
    val x: Int,
    val y: Int,
)

/**
 * La forme d'un bagage : un polyomino. Ses cases sont normalisées (coin haut-gauche en 0,0) et triées
 * ligne par ligne, si bien que deux formes égales ont la même liste. On la tourne par quarts de tour
 * dans le sens des aiguilles d'une montre ; jamais en miroir (un bagage ne se retourne pas comme un gant).
 */
class Shape private constructor(
    val cells: List<Cell>,
) {
    val width: Int = cells.maxOf { it.x } + 1
    val height: Int = cells.maxOf { it.y } + 1
    val size: Int get() = cells.size

    private val turns: List<Shape> by lazy {
        val list = ArrayList<Shape>(TURNS)
        var s = this
        repeat(TURNS) {
            list += s
            s = s.quarter()
        }
        list
    }

    /** La forme tournée de [rot] quarts de tour (0..3). */
    fun rotated(rot: Int): Shape = turns[rot.mod(TURNS)]

    /** Les rotations qui donnent des formes différentes (la première de chaque classe). */
    val distinctRotations: List<Int> by lazy { (0 until TURNS).filter { r -> (0 until r).none { rotated(it) == rotated(r) } } }

    /** Vrai si [other] est cette forme, à une rotation près. */
    fun sameAs(other: Shape): Boolean = (0 until TURNS).any { rotated(it) == other }

    private fun quarter(): Shape = of(cells.map { Cell(-it.y, it.x) })

    override fun equals(other: Any?): Boolean = other is Shape && other.cells == cells

    override fun hashCode(): Int = cells.hashCode()

    override fun toString(): String = cells.joinToString(" ") { "${it.x},${it.y}" }

    companion object {
        const val TURNS = 4

        fun of(cells: Collection<Cell>): Shape {
            require(cells.isNotEmpty()) { "Forme vide" }
            val minX = cells.minOf { it.x }
            val minY = cells.minOf { it.y }
            return Shape(cells.map { Cell(it.x - minX, it.y - minY) }.distinct().sortedWith(compareBy({ it.y }, { it.x })))
        }

        /** Forme dessinée en lignes : `#` pour une case, tout autre caractère pour du vide. */
        fun parse(vararg rows: String): Shape =
            of(rows.flatMapIndexed { y, row -> row.mapIndexedNotNull { x, ch -> if (ch == '#') Cell(x, y) else null } })
    }
}
