package dev.kevin.kevbagage.domain.rules

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Piece
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.model.Zone

/** Une pose possible d'un bagage, avec les cases qu'elle couvre (un bit par case). */
internal class Option(
    val pieceId: Int,
    val at: Placement,
    val mask: Long,
)

/** Ce qu'on sait d'une pose sans regarder les autres bagages : débordement et contrainte du bagage. */
object Fit {
    fun cells(
        piece: Piece,
        at: Placement,
    ): List<Cell> =
        piece.shape
            .rotated(at.rot)
            .cells
            .map { Cell(it.x + at.x, it.y + at.y) }

    /** Raison pour laquelle [piece] ne peut pas être posé en [at], même dans un taxi vide ; `null` si la pose tient. */
    fun refusal(
        board: Board,
        piece: Piece,
        at: Placement,
    ): Refusal? {
        val cells = cells(piece, at)
        if (cells.any { !board.inside(it.x, it.y) }) return Refusal.OUT
        val ok =
            when (piece.tag) {
                Tag.NONE -> true
                Tag.FRAGILE -> cells.all { c -> !board.inside(c.x, c.y - 1) || Cell(c.x, c.y - 1) in cells }
                Tag.POULET -> cells.any { board.isWindow(it.x, it.y) }
                Tag.LOURD -> cells.all { board.zone(it.x, it.y) == Zone.COFFRE } && cells.any { board.isFloor(it.x, it.y) }
            }
        return if (ok) null else Refusal.valueOf(piece.tag.name)
    }

    fun mask(
        board: Board,
        cells: List<Cell>,
    ): Long = cells.fold(0L) { m, c -> m or (1L shl board.bit(c.x, c.y)) }
}

/**
 * Index d'un niveau, calculé une fois : toutes les poses valides de chaque bagage (taxi vide), rangées
 * aussi par case couverte, et les groupes de bagages identiques (même allure, même forme à une rotation près).
 */
internal class LevelIndex(
    level: Level,
) {
    private val board = level.board
    private val pieces = level.pieces

    /** Toutes les cases de chargement. */
    val full: Long = Fit.mask(board, board.cells)

    /** Poses valides de chaque bagage, une par rotation distincte et par position. */
    val options: List<List<Option>> =
        pieces.map { piece ->
            piece.shape.distinctRotations.flatMap { rot ->
                val s = piece.shape.rotated(rot)
                (0..board.height - s.height).flatMap { y ->
                    (0..board.width - s.width).mapNotNull { x ->
                        val at = Placement(rot, x, y)
                        if (Fit.refusal(board, piece, at) == null) Option(piece.id, at, Fit.mask(board, Fit.cells(piece, at))) else null
                    }
                }
            }
        }

    /** Poses valides qui couvrent chaque case (indice = bit de la case). */
    val byCell: Array<List<Option>> =
        Array(Board.MAX_CELLS) { bit -> options.flatten().filter { it.mask and (1L shl bit) != 0L } }

    /** Groupe de chaque bagage : deux bagages du même groupe sont interchangeables. */
    val group: IntArray =
        IntArray(pieces.size) { i ->
            pieces.indexOfFirst { it.kind == pieces[i].kind && it.shape.sameAs(pieces[i].shape) }
        }

    /** Cases couvertes par [pieceId] posé en [at] (la pose est supposée dans la grille). */
    fun mask(
        pieceId: Int,
        at: Placement,
    ): Long = Fit.mask(board, Fit.cells(pieces[pieceId], at))
}
