package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.rules.Rules
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** L'aperçu d'une pose avant de lâcher : où le bagage tomberait, et pourquoi il serait refusé (`null` : il tient). */
data class Ghost(
    val pieceId: Int,
    val at: Placement,
    val refusal: Refusal?,
) {
    val valid: Boolean get() = refusal == null
}

/**
 * L'aimant : il transforme la position du doigt en pose sur la grille. Une pose valide proche attire le
 * bagage (on n'a pas besoin d'être précis au pixel) ; sinon le fantôme montre la pose la plus proche,
 * refusée, et la raison du refus.
 */
object Snap {
    /** Distance (en cases) jusqu'à laquelle une pose valide attire le bagage. */
    const val MAGNET = 0.75f

    /** Marge hors de la grille au-delà de laquelle on considère que le bagage est lâché hors du taxi. */
    const val OFF = 0.6f

    /** Fantôme du bagage [pieceId], tourné de [rot], dont le coin haut-gauche est en ([fx], [fy]) cases ; `null` hors du taxi. */
    fun ghost(
        state: GameState,
        pieceId: Int,
        rot: Int,
        fx: Float,
        fy: Float,
    ): Ghost? {
        val board = state.level.board
        val shape =
            state.level.pieces[pieceId]
                .shape
                .rotated(rot)
        val off = fx + shape.width < OFF || fy + shape.height < OFF || fx > board.width - OFF || fy > board.height - OFF
        if (off) return null
        val candidates =
            listOf(floor(fx).toInt(), ceil(fx).toInt()).distinct().flatMap { x ->
                listOf(floor(fy).toInt(), ceil(fy).toInt()).distinct().map { y -> Placement(rot, x, y) }
            }
        val near =
            candidates
                .filter { dist(it, fx, fy) <= MAGNET && Rules.refusal(state, pieceId, it) == null }
                .minByOrNull { dist(it, fx, fy) }
        if (near != null) return Ghost(pieceId, near, null)
        val at = Placement(rot, fx.roundToInt(), fy.roundToInt())
        return Ghost(pieceId, at, Rules.refusal(state, pieceId, at))
    }

    /**
     * Pose au toucher : la première case du bagage (en haut à gauche) va sur la case touchée ; si ça ne
     * tient pas, toute autre pose qui couvre la case touchée. Sinon, la première pose et son refus.
     */
    fun tap(
        state: GameState,
        pieceId: Int,
        rot: Int,
        cell: Cell,
    ): Ghost {
        val cells =
            state.level.pieces[pieceId]
                .shape
                .rotated(rot)
                .cells
        val tries = cells.map { Placement(rot, cell.x - it.x, cell.y - it.y) }
        val ok = tries.firstOrNull { Rules.refusal(state, pieceId, it) == null }
        return if (ok != null) Ghost(pieceId, ok, null) else Ghost(pieceId, tries[0], Rules.refusal(state, pieceId, tries[0]))
    }

    private fun dist(
        at: Placement,
        fx: Float,
        fy: Float,
    ): Float {
        val dx = at.x - fx
        val dy = at.y - fy
        return sqrt(dx * dx + dy * dy)
    }
}
