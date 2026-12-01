package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Level
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/** Un rectangle à l'écran, en pixels. */
data class Box(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val center: Pt get() = Pt(left + width / 2, top + height / 2)

    fun contains(p: Pt): Boolean = p.x >= left && p.x < right && p.y >= top && p.y < bottom
}

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels. En haut, toujours au même endroit,
 * le taxi vu de côté (galerie, toit, habitacle et coffre) posé sur ses roues ; en bas, le trottoir où les
 * bagages attendent, chacun dans sa case fixe (sa place ne bouge pas quand les autres partent).
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
    private val level: Level,
) {
    private val board = level.board
    private val margin = width * MARGIN

    /** Côté d'une case du taxi. */
    val cell: Float =
        min((width - 2 * margin) / board.width, height * CAR_SHARE / (board.height + TOP_PAD + WHEELS))

    val gridLeft: Float = (width - cell * board.width) / 2
    val gridTop: Float = cell * TOP_PAD

    /** Bas du taxi, roues comprises. */
    val carBottom: Float = gridTop + cell * (board.height + WHEELS)

    private val trayTop = carBottom + cell * TRAY_GAP
    private val trayHeight = (height - trayTop - margin).coerceAtLeast(cell)
    private val count = level.pieces.size

    /** Colonnes du trottoir : la disposition qui donne les plus grandes cases. */
    val trayColumns: Int =
        (MIN_COLUMNS..MAX_COLUMNS).maxBy { cols -> slotFor(cols) }.coerceAtMost(maxOf(count, 1))

    /** Côté d'une case du trottoir. */
    val slot: Float = slotFor(trayColumns)

    private val trayRows = ceil(count / trayColumns.toFloat()).toInt().coerceAtLeast(1)
    private val trayLeft = (width - slot * trayColumns) / 2
    private val trayFirst = trayTop + (trayHeight - slot * trayRows) / 2

    private fun slotFor(cols: Int): Float {
        val rows = ceil(count / cols.toFloat()).coerceAtLeast(1f)
        return min((width - 2 * margin) / cols, trayHeight / rows)
    }

    /** La case ([x], [y]) du taxi à l'écran. */
    fun cellBox(
        x: Int,
        y: Int,
    ): Box = Box(gridLeft + x * cell, gridTop + y * cell, cell, cell)

    /** Toute la grille du taxi. */
    val grid: Box get() = Box(gridLeft, gridTop, cell * board.width, cell * board.height)

    /** Case de la grille sous le point [p], ou `null`. */
    fun cellAt(p: Pt): Cell? {
        val x = floor((p.x - gridLeft) / cell).toInt()
        val y = floor((p.y - gridTop) / cell).toInt()
        return if (x in 0 until board.width && y in 0 until board.height) Cell(x, y) else null
    }

    /** La case du trottoir du bagage [pieceId]. */
    fun slotBox(pieceId: Int): Box {
        val col = pieceId % trayColumns
        val row = pieceId / trayColumns
        val inset = slot * SLOT_INSET
        return Box(trayLeft + col * slot + inset, trayFirst + row * slot + inset, slot - 2 * inset, slot - 2 * inset)
    }

    /** Bagage dont la case du trottoir est sous [p], ou `null`. */
    fun slotAt(p: Pt): Int? = (0 until count).firstOrNull { slotBox(it).contains(p) }

    /** Côté d'une case d'un bagage dessiné en petit sur le trottoir, sous la rotation [rot]. */
    fun trayCell(
        pieceId: Int,
        rot: Int,
    ): Float {
        val s = level.pieces[pieceId].shape.rotated(rot)
        val inner = slotBox(pieceId).width * (1 - 2 * TRAY_PAD)
        return min(cell * TRAY_SCALE, inner / maxOf(s.width, s.height))
    }

    /** Coin haut-gauche du bagage dessiné sur le trottoir (centré dans sa case). */
    fun trayTopLeft(
        pieceId: Int,
        rot: Int,
    ): Pt {
        val s = level.pieces[pieceId].shape.rotated(rot)
        val m = trayCell(pieceId, rot)
        val c = slotBox(pieceId).center
        return Pt(c.x - s.width * m / 2, c.y - s.height * m / 2)
    }

    /**
     * Où le doigt tient le bagage, en fraction de sa boîte (0..1 sur chaque axe) : quand on le tire, ce
     * point reste sous le doigt, que le bagage soit petit (trottoir) ou en grand (taxi).
     */
    fun grab(
        touch: Pt,
        topLeft: Pt,
        boxWidth: Float,
        boxHeight: Float,
    ): Pt =
        Pt(
            ((touch.x - topLeft.x) / boxWidth).coerceIn(0f, 1f),
            ((touch.y - topLeft.y) / boxHeight).coerceIn(0f, 1f),
        )

    /** Coin haut-gauche du bagage tenu sous le doigt, à la taille du taxi, un peu soulevé pour rester visible. */
    fun dragTopLeft(
        finger: Pt,
        grab: Pt,
        cellsWide: Int,
        cellsHigh: Int,
    ): Pt = Pt(finger.x - grab.x * cellsWide * cell, finger.y - cell * LIFT - grab.y * cellsHigh * cell)

    /** Position, en cases (fractionnaires), d'un coin haut-gauche donné en pixels. */
    fun toCells(p: Pt): Pt = Pt((p.x - gridLeft) / cell, (p.y - gridTop) / cell)

    companion object {
        /** Le bagage tenu flotte d'une demi-case au-dessus du doigt. */
        const val LIFT = 0.5f
        private const val MARGIN = 0.025f
        private const val CAR_SHARE = 0.6f
        private const val TOP_PAD = 0.25f
        private const val WHEELS = 0.5f
        private const val TRAY_GAP = 0.25f
        private const val MIN_COLUMNS = 3
        private const val MAX_COLUMNS = 6
        private const val SLOT_INSET = 0.04f
        private const val TRAY_PAD = 0.12f
        private const val TRAY_SCALE = 0.62f
    }
}
