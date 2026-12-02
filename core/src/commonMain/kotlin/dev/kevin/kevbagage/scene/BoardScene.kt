package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.domain.model.GameState
import kotlin.math.PI
import kotlin.math.sin

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val popMs: Long = 260,
    val turnMs: Long = 150,
    val shakeMs: Long = 320,
    val closeMs: Long = 420,
    /** Grille résolue laissée à l'écran, animations finies, avant la fenêtre de victoire. */
    val solvedHoldMs: Long = 900,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0)
    }
}

/**
 * La scène animée du plateau, en Kotlin pur : elle retient l'instant de chaque événement visuel
 * (bagage posé qui rebondit, bagage repris qui revient sur le trottoir, quart de tour, refus qui
 * secoue, coffre qui se ferme) et l'écran la lit à chaque image. Le plateau ne redessine que tant
 * qu'une animation court ; le joueur peut rejouer pendant ce temps.
 */
class BoardScene(
    private val timing: Timing = Timing(),
) {
    private var popAt = LongArray(0)
    private var trayAt = LongArray(0)
    private var turnAt = LongArray(0)
    private var shakeAt = LongArray(0)
    private var closeAt = NEVER

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène au repos pour l'état [state] (reprise, annulation, nouveau niveau). */
    fun reset(state: GameState) {
        val n = state.level.pieces.size
        popAt = LongArray(n) { PAST }
        trayAt = LongArray(n) { PAST }
        turnAt = LongArray(n) { PAST }
        shakeAt = LongArray(n) { PAST }
        closeAt = NEVER
        settleAt = PAST
    }

    /** Un bagage vient d'être posé à l'instant [now] : il rebondit. */
    fun placed(
        pieceId: Int,
        now: Long,
    ) = mark(popAt, pieceId, now, timing.popMs)

    /** Un bagage revient sur le trottoir : il y réapparaît avec un rebond. */
    fun lifted(
        pieceId: Int,
        now: Long,
    ) = mark(trayAt, pieceId, now, timing.popMs)

    /** Un bagage du trottoir tourne d'un quart de tour. */
    fun turned(
        pieceId: Int,
        now: Long,
    ) = mark(turnAt, pieceId, now, timing.turnMs)

    /** Une pose est refusée : le bagage secoue la tête. */
    fun refused(
        pieceId: Int,
        now: Long,
    ) = mark(shakeAt, pieceId, now, timing.shakeMs)

    /** Tout est casé : le hayon se ferme. */
    fun closed(now: Long) {
        closeAt = now
        settle(now + timing.closeMs)
    }

    private fun mark(
        times: LongArray,
        pieceId: Int,
        now: Long,
        duration: Long,
    ) {
        if (pieceId !in times.indices) return
        times[pieceId] = now
        settle(now + duration)
    }

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Échelle d'un bagage posé : il arrive un peu gros puis se tasse (rebond). */
    fun pop(
        pieceId: Int,
        now: Long,
    ): Float = bounce(progress(popAt, pieceId, now, timing.popMs))

    /** Échelle d'un bagage qui réapparaît sur le trottoir. */
    fun trayPop(
        pieceId: Int,
        now: Long,
    ): Float = bounce(progress(trayAt, pieceId, now, timing.popMs))

    /** Angle restant (en degrés, négatif) du quart de tour en cours : 0 au repos. */
    fun turn(
        pieceId: Int,
        now: Long,
    ): Float {
        val t = progress(turnAt, pieceId, now, timing.turnMs)
        return if (t >= 1f) 0f else -QUARTER * (1f - easeOut(t))
    }

    /** Décalage horizontal du refus, en fraction de case (-1..1) : 0 au repos. */
    fun shake(
        pieceId: Int,
        now: Long,
    ): Float {
        val t = progress(shakeAt, pieceId, now, timing.shakeMs)
        return if (t >= 1f) 0f else sin(t * SHAKES * 2 * PI.toFloat()) * (1f - t)
    }

    /** Fermeture du hayon (0 ouvert, 1 fermé). */
    fun closing(now: Long): Float = if (closeAt == NEVER) 0f else easeOut(ratio(now, closeAt, timing.closeMs))

    private fun progress(
        times: LongArray,
        pieceId: Int,
        now: Long,
        duration: Long,
    ): Float = if (pieceId !in times.indices) 1f else ratio(now, times[pieceId], duration)

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0 || start == PAST) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    companion object {
        const val QUARTER = 90f
        private const val SHAKES = 2.5f
        private const val OVERSHOOT = 0.16f
        private const val NEVER = Long.MAX_VALUE
        private const val PAST = Long.MIN_VALUE / 4

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        /** De 0 à 1 : grossit jusqu'à 1 + 16 % puis revient à 1. */
        fun bounce(t: Float): Float = if (t >= 1f) 1f else 1f + OVERSHOOT * sin(t * PI.toFloat()) * (1f - t * HALF)

        private const val HALF = 0.5f
    }
}
