package dev.kevin.kevbagage.domain.campaign

import dev.kevin.kevbagage.domain.generator.Bodies
import dev.kevin.kevbagage.domain.generator.GenParams
import dev.kevin.kevbagage.domain.generator.LevelGenerator
import dev.kevin.kevbagage.domain.model.Level

/**
 * Le chargement du jour : un niveau par jour, le même pour tout le monde (la graine est le jour).
 * Il se génère hors du fil principal ; si la génération échoue, on reprend un niveau figé de la route.
 */
object Daily {
    private val PARAMS = GenParams(Bodies.TALL + Bodies.LONG, 3, 4, fragile = 1, poulet = 1)

    fun level(day: Long): Level =
        LevelGenerator.generate(PARAMS, DAY_SEED + day) ?: Campaign.level(FALLBACK_FROM + (day % Campaign.STAGE).toInt())

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
    private const val FALLBACK_FROM = 31
}
