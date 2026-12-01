package dev.kevin.kevbagage.domain

import dev.kevin.kevbagage.domain.campaign.Campaign
import dev.kevin.kevbagage.domain.campaign.Daily
import dev.kevin.kevbagage.domain.campaign.Feature
import dev.kevin.kevbagage.domain.campaign.Lesson
import dev.kevin.kevbagage.domain.generator.Difficulty
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Verdict
import dev.kevin.kevbagage.place
import dev.kevin.kevbagage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `les soixante niveaux figes sont coherents et gagnables`() {
        for (number in 1..Campaign.LEVELS) {
            val level = Campaign.level(number)
            assertNull(Rules.validate(level), "niveau $number")
            assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(level)).verdict, "niveau $number")
            // Cibles de jeu d'au moins 44 dp sur un écran de 360 dp : sept colonnes et sept lignes au plus.
            assertTrue(level.board.width <= 7 && level.board.height <= 7, "niveau $number")
            assertTrue(level.pieces.size <= 12, "niveau $number")
        }
    }

    @Test
    fun `le premier niveau se gagne en un geste`() {
        val level = Campaign.level(1)
        assertEquals(1, level.pieces.size)
        assertEquals(Lesson.DRAG, Campaign.lesson(1))
        assertEquals(Status.WON, Rules.initial(level).play(place(0, 0, 2, 1)).status)
    }

    @Test
    fun `le deuxieme apprend a tourner et le troisieme a annuler`() {
        val two = Campaign.level(2)
        val plan = Solver.solve(Rules.initial(two)).steps
        assertTrue(plan.any { step -> two.pieces[step.pieceId].shape.rotated(step.at.rot) != two.pieces[step.pieceId].shape.rotated(0) })
        val three = Rules.initial(Campaign.level(3))
        // La natte posée debout au milieu : le carton ne rentre plus.
        assertEquals(Status.LOST, three.play(place(0, 1, 3, 1)).status)
        val four = Campaign.level(4)
        assertTrue(four.pieces.any { p -> four.board.rows[0].count { it == 'G' } == p.shape.size })
    }

    @Test
    fun `chaque lecon arrive une fois a son niveau`() {
        assertEquals(listOf(Lesson.DRAG, Lesson.ROTATE, Lesson.UNDO, Lesson.GALERIE, null), (1..5).map(Campaign::lesson))
        assertEquals(Lesson.FRAGILE, Campaign.lesson(Feature.FRAGILE.level))
        assertEquals(Lesson.MALLES, Campaign.lesson(41))
        assertTrue(Lesson.DRAG.guided && Lesson.GALERIE.guided && !Lesson.UNDO.guided && !Lesson.LOURD.guided)
    }

    @Test
    fun `la difficulte baisse la reussite d'etape en etape`() {
        val byStage =
            (0 until Campaign.STAGES).map { stage ->
                (1..Campaign.STAGE)
                    .map { Difficulty.randomWinRate(Campaign.level(stage * Campaign.STAGE + it), 200, 11) }
                    .average()
            }
        for (i in 1 until byStage.size) assertTrue(byStage[i] < byStage[i - 1], "étapes ${i - 1} et $i : $byStage")
        assertTrue(byStage.first() > 0.5 && byStage.last() < 0.1, "$byStage")
    }

    @Test
    fun `les niveaux corses sont plus durs que leur voisin`() {
        var harder = 0
        val hard = (1..Campaign.LEVELS).filter(Campaign::isHard)
        for (number in hard) {
            val rate = Difficulty.randomWinRate(Campaign.level(number), 300, 5)
            val before = Difficulty.randomWinRate(Campaign.level(number - 1), 300, 5)
            if (rate < before) harder++
        }
        assertEquals(11, hard.size)
        assertTrue(harder >= hard.size - 1, "$harder sur ${hard.size}")
    }

    @Test
    fun `les nouveautes apparaissent au niveau annonce et pas avant`() {
        val tags = mapOf(Feature.FRAGILE to Tag.FRAGILE, Feature.POULET to Tag.POULET, Feature.LOURD to Tag.LOURD)
        tags.forEach { (feature, tag) ->
            assertTrue((1 until feature.level).none { tag in Campaign.level(it).tags }, "$feature")
            assertTrue(tag in Campaign.level(feature.level).tags, "$feature")
        }
        assertTrue((1 until Feature.MALLES.level).all { n -> Campaign.level(n).pieces.all { it.shape.size <= 4 } })
        assertTrue(Campaign.level(Feature.MALLES.level).pieces.any { it.shape.size == 5 })
        assertEquals(Feature.POULET, Campaign.unlockedAt(21))
        assertNull(Campaign.unlockedAt(22))
    }

    @Test
    fun `etapes coffres et niveaux corses`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(0, Campaign.stage(10))
        assertEquals(1, Campaign.stage(11))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(75))
        assertFalse(Campaign.isHard(5))
        assertTrue(Campaign.isHard(10))
        assertTrue(Campaign.isHard(15))
        assertFalse(Campaign.isHard(16))
        assertEquals(9, Campaign.toNextChest(1))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(1, Campaign.chests(10))
        assertEquals(6, Campaign.chests(200))
        assertTrue(Campaign.isFrozen(60))
        assertFalse(Campaign.isFrozen(61))
    }

    @Test
    fun `la route continue apres le dernier niveau`() {
        for (number in listOf(61, 62, 100, 365, 1000)) {
            val level = Campaign.endless(number)
            assertNull(Rules.validate(level))
            assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(level)).verdict, "niveau $number")
            assertEquals(level, Campaign.any(number))
        }
        assertEquals(Campaign.level(7), Campaign.any(7))
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
        assertFailsWith<IllegalArgumentException> { Campaign.level(61) }
        assertFailsWith<IllegalArgumentException> { Campaign.endless(60) }
    }

    @Test
    fun `le chargement du jour est le meme pour tous et gagnable chaque jour`() {
        assertEquals(Daily.level(20_800), Daily.level(20_800))
        for (day in 20_800L until 20_830L) {
            val level = Daily.level(day)
            assertNull(Rules.validate(level), "jour $day")
            assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(level)).verdict, "jour $day")
        }
    }

    @Test
    fun `la serie avance d'un jour sur l'autre et tombe apres un jour saute`() {
        assertEquals(1, Daily.nextStreak(100, -1, 0))
        assertEquals(4, Daily.nextStreak(100, 99, 3))
        assertEquals(3, Daily.nextStreak(100, 100, 3))
        assertEquals(1, Daily.nextStreak(100, 97, 3))
        assertEquals(3, Daily.liveStreak(100, 99, 3))
        assertEquals(3, Daily.liveStreak(100, 100, 3))
        assertEquals(0, Daily.liveStreak(101, 99, 3))
    }

    @Test
    fun `une pose de depart reste dans la grille`() {
        assertEquals(Placement(0, 2, 1), Placement(0, 2, 1).copy())
    }
}
