package dev.kevin.kevbagage.domain.model

import dev.kevin.kevbagage.domain.rules.LevelIndex

/** Les deux endroits où l'on charge : le coffre (à l'arrière, sous le toit) et la galerie (sur le toit). */
enum class Zone { COFFRE, GALERIE }

/** La contrainte que porte un bagage. Chacune a son symbole à l'écran : jamais la couleur seule. */
enum class Tag {
    NONE,

    /** Rien ne doit pouvoir se poser dessus : toutes ses cases du haut touchent le toit. */
    FRAGILE,

    /** La cage du poulet doit toucher une case de fenêtre. */
    POULET,

    /** Le bidon lourd voyage dans le coffre, posé sur le plancher. */
    LOURD,
}

/** L'allure d'un bagage (dessin et couleur) ; les trois derniers portent une contrainte. */
enum class Kind(
    val tag: Tag,
) {
    VALISE(Tag.NONE),
    SAC(Tag.NONE),
    BANANES(Tag.NONE),
    NATTE(Tag.NONE),
    CARTON(Tag.NONE),
    FRAGILE(Tag.FRAGILE),
    POULET(Tag.POULET),
    BIDON(Tag.LOURD),
    ;

    companion object {
        val PLAIN: List<Kind> = entries.filter { it.tag == Tag.NONE }

        fun of(tag: Tag): Kind = entries.first { it.tag == tag }
    }
}

/** Un bagage : sa forme, son allure, et la rotation sous laquelle il attend sur le trottoir. */
data class Piece(
    val id: Int,
    val shape: Shape,
    val kind: Kind,
    val startRot: Int = 0,
) {
    val tag: Tag get() = kind.tag
}

/**
 * Le taxi-brousse vu de côté, dessiné en lignes de caractères : `G` une case de galerie, `C` une case de
 * coffre, `W` une case de coffre contre la fenêtre, `.` hors chargement (toit, habitacle, vide).
 * Les lignes de galerie viennent en haut, puis une ligne de toit, puis le coffre à côté de l'habitacle.
 */
data class Board(
    val rows: List<String>,
) {
    val width: Int = rows.firstOrNull()?.length ?: 0
    val height: Int = rows.size

    init {
        require(rows.all { it.length == width }) { "Lignes de longueurs différentes" }
        require(rows.all { row -> row.all { it in LEGEND } }) { "Caractère inconnu" }
    }

    fun zone(
        x: Int,
        y: Int,
    ): Zone? {
        if (x !in 0 until width || y !in 0 until height) return null
        return when (rows[y][x]) {
            'G' -> Zone.GALERIE
            'C', 'W' -> Zone.COFFRE
            else -> null
        }
    }

    fun inside(
        x: Int,
        y: Int,
    ): Boolean = zone(x, y) != null

    fun isWindow(
        x: Int,
        y: Int,
    ): Boolean = x in 0 until width && y in 0 until height && rows[y][x] == 'W'

    /** Case sous le toit (ou sous le ciel, sur la galerie) : rien ne peut s'y poser dessus. */
    fun isCeiling(
        x: Int,
        y: Int,
    ): Boolean = inside(x, y) && !inside(x, y - 1)

    /** Case du coffre posée sur le plancher. */
    fun isFloor(
        x: Int,
        y: Int,
    ): Boolean = zone(x, y) == Zone.COFFRE && !inside(x, y + 1)

    /** Les cases de chargement, ligne par ligne. */
    val cells: List<Cell> by lazy { (0 until height).flatMap { y -> (0 until width).filter { inside(it, y) }.map { Cell(it, y) } } }

    /** Première ligne de toit (aucune case de chargement), sous les lignes de galerie. */
    val roofRow: Int by lazy { (0 until height).firstOrNull { y -> (0 until width).none { inside(it, y) } } ?: 0 }

    fun bit(
        x: Int,
        y: Int,
    ): Int = y * width + x

    companion object {
        const val LEGEND = ".CWG"

        /** Au plus 64 cases : une grille tient dans un `Long`. */
        const val MAX_CELLS = 64

        fun of(vararg rows: String): Board = Board(rows.toList())
    }
}

/** Un niveau : le taxi et les bagages à caser, tous, sans laisser un trou. */
data class Level(
    val board: Board,
    val pieces: List<Piece>,
) {
    /** Index précalculé des poses possibles, partagé entre les règles et le solveur. */
    internal val index: LevelIndex by lazy { LevelIndex(this) }

    val tags: Set<Tag> get() = pieces.map { it.tag }.toSet() - Tag.NONE
}
