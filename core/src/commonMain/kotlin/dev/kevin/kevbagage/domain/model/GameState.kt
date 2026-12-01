package dev.kevin.kevbagage.domain.model

/** Où est posé un bagage : sa rotation et le coin haut-gauche de sa forme tournée. */
data class Placement(
    val rot: Int,
    val x: Int,
    val y: Int,
)

enum class Status { PLAYING, WON, LOST }

/** Pourquoi une pose est refusée. */
enum class Refusal {
    /** Une case déborde du coffre ou de la galerie. */
    OUT,

    /** Une case est déjà prise. */
    OVERLAP,

    /** Un fragile qui ne touche pas le toit partout. */
    FRAGILE,

    /** Un poulet loin de la fenêtre. */
    POULET,

    /** Un bidon hors du coffre, ou qui ne repose pas sur le plancher. */
    LOURD,
}

/** Pourquoi la partie est bloquée (il faut reprendre un bagage). */
sealed interface Loss {
    /** Ce bagage ne trouve plus aucune place. */
    data class NoRoom(
        val pieceId: Int,
    ) : Loss

    /** Un recoin vide est plus petit que tous les bagages restants. */
    data class Hole(
        val cells: List<Cell>,
    ) : Loss
}

/** État d'une partie : la pose de chaque bagage (`null` s'il attend sur le trottoir). */
data class GameState(
    val level: Level,
    val placed: List<Placement?>,
    val status: Status,
    val loss: Loss? = null,
) {
    fun isPlaced(pieceId: Int): Boolean = placed.getOrNull(pieceId) != null

    val remaining: Int get() = placed.count { it == null }

    /** Bagage qui occupe la case ([x], [y]), ou `null`. */
    fun pieceAt(
        x: Int,
        y: Int,
    ): Int? {
        if (!level.board.inside(x, y)) return null
        val bit = 1L shl level.board.bit(x, y)
        return placed.indices.firstOrNull { id -> placed[id]?.let { level.index.mask(id, it) and bit != 0L } == true }
    }
}

/** Un coup : poser (ou déplacer) un bagage, ou le reprendre sur le trottoir. */
sealed interface Move {
    data class Place(
        val pieceId: Int,
        val at: Placement,
    ) : Move

    data class Remove(
        val pieceId: Int,
    ) : Move

    /** Un coup tient dans un entier (sauvegarde). */
    fun encode(): Int =
        when (this) {
            is Place -> pieceId * PIECE_STEP + at.rot * ROT_STEP + at.y * GRID + at.x
            is Remove -> -(pieceId + 1)
        }

    companion object {
        const val GRID = 8
        const val ROT_STEP = GRID * GRID
        const val PIECE_STEP = ROT_STEP * 4
        const val MAX_PIECES = 32
        val RANGE: IntRange = -MAX_PIECES until MAX_PIECES * PIECE_STEP

        fun decode(code: Int): Move? =
            when {
                code !in RANGE -> null
                code < 0 -> Remove(-code - 1)
                else -> Place(code / PIECE_STEP, Placement((code % PIECE_STEP) / ROT_STEP, code % GRID, (code % ROT_STEP) / GRID))
            }
    }
}

/** Résultat d'un coup. */
sealed interface MoveResult {
    data class Moved(
        val state: GameState,
        val move: Move,
    ) : MoveResult

    /** Pose refusée : on dit pourquoi. */
    data class Refused(
        val pieceId: Int,
        val reason: Refusal,
    ) : MoveResult

    /** Coup sans objet (partie finie, bagage inconnu, déjà au trottoir). */
    data object Ignored : MoveResult
}
