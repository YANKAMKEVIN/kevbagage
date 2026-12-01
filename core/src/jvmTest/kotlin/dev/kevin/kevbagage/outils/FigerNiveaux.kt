package dev.kevin.kevbagage.outils

import dev.kevin.kevbagage.domain.campaign.Campaign
import dev.kevin.kevbagage.domain.campaign.Feature
import dev.kevin.kevbagage.domain.campaign.LevelCodec
import dev.kevin.kevbagage.domain.generator.Difficulty
import dev.kevin.kevbagage.domain.generator.LevelGenerator
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Verdict
import java.io.File
import kotlin.math.abs
import kotlin.math.ln
import kotlin.test.Test

/**
 * Outil de conception : génère et choisit chaque niveau de la route (5 à 60) pour suivre la courbe de
 * difficulté (réussite d'un joueur pressé, voir [Difficulty]), puis écrit les niveaux figés dans
 * `build/niveaux-figes.txt`, à recopier dans `CampaignData`. À lancer avec `KEV_FIGER=1`.
 */
class FigerNiveaux {
    @Test
    fun `fige les niveaux de la route`() {
        if (System.getenv("KEV_FIGER") == null) return
        val lines = ArrayList<String>()
        for (number in FIRST_GENERATED..Campaign.LEVELS) {
            val target = target(number)
            val params = Campaign.params(number)
            val candidates =
                (0 until TRIES).mapNotNull { i ->
                    val level = LevelGenerator.generate(params, Campaign.seed(number) + i) ?: return@mapNotNull null
                    if (!fits(number, level)) return@mapNotNull null
                    if (Solver.solve(Rules.initial(level)).verdict != Verdict.WINNABLE) return@mapNotNull null
                    level to Difficulty.randomWinRate(level, PLAYOUTS, RATE_SEED)
                }
            check(candidates.isNotEmpty()) { "Aucun niveau pour $number" }
            val (level, rate) = candidates.minBy { (_, r) -> abs(ln(r + FLOOR) - ln(target + FLOOR)) }
            val solutions = Solver.count(Rules.initial(level), COUNT_CAP)
            println("niveau $number : ${level.pieces.size} bagages, réussite $rate (cible $target), solutions $solutions")
            lines += "            // $number. ${level.pieces.size} bagages, réussite pressée ${"%.3f".format(rate)}, solutions $solutions"
            lines += "            \"${LevelCodec.encode(level)}\","
        }
        File("build/niveaux-figes.txt").writeText(lines.joinToString("\n") + "\n")
    }

    /** Les nouveautés apparaissent exactement au niveau annoncé, et pas avant. */
    private fun fits(
        number: Int,
        level: Level,
    ): Boolean {
        val big = level.pieces.any { it.shape.size >= MALLE }
        if (number < Feature.MALLES.level && big) return false
        if (number == Feature.MALLES.level && !big) return false
        val tags = mapOf(Tag.FRAGILE to Feature.FRAGILE, Tag.POULET to Feature.POULET, Tag.LOURD to Feature.LOURD)
        return tags.all { (tag, feature) ->
            val has = tag in level.tags
            when {
                number < feature.level -> !has
                number == feature.level -> has
                else -> true
            }
        }
    }

    private companion object {
        const val FIRST_GENERATED = 5
        const val TRIES = 150
        const val PLAYOUTS = 400
        const val RATE_SEED = 7L
        const val FLOOR = 0.004
        const val COUNT_CAP = 999
        const val MALLE = 5

        /** Réussite visée : elle baisse d'étape en étape, chute sur les niveaux corsés, remonte juste après. */
        val STAGE_RATES = listOf(0.95 to 0.5, 0.6 to 0.2, 0.4 to 0.08, 0.3 to 0.05, 0.12 to 0.02, 0.08 to 0.01)

        fun target(number: Int): Double {
            val (high, low) = STAGE_RATES[Campaign.stage(number)]
            val step = (number - 1) % Campaign.STAGE
            return when {
                Campaign.isHard(number) -> low * 0.5
                step == Campaign.STAGE / 2 -> high
                else -> high + (low - high) * step / (Campaign.STAGE - 1)
            }
        }
    }
}
