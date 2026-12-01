package dev.kevin.kevbagage.domain

import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.domain.campaign.LevelCodec
import dev.kevin.kevbagage.domain.generator.Bodies
import dev.kevin.kevbagage.domain.generator.Difficulty
import dev.kevin.kevbagage.domain.generator.GenParams
import dev.kevin.kevbagage.domain.generator.LevelGenerator
import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeneratorTest {
    private val params = GenParams(Bodies.LONG, 3, 4, fragile = 1, poulet = 1, lourd = 1)

    @Test
    fun `meme graine meme niveau`() {
        assertEquals(LevelGenerator.generate(params, 42), LevelGenerator.generate(params, 42))
    }

    @Test
    fun `chaque niveau genere est coherent gagnable et respecte ses contraintes`() {
        for (seed in 0L until 30L) {
            val level = assertNotNull(LevelGenerator.generate(params, seed), "graine $seed")
            assertNull(Rules.validate(level), "graine $seed")
            assertEquals(Verdict.WINNABLE, Solver.solve(Rules.initial(level)).verdict, "graine $seed")
            assertEquals(setOf(Tag.FRAGILE, Tag.POULET, Tag.LOURD), level.tags, "graine $seed")
            assertTrue(level.pieces.all { it.shape.size in 3..4 }, "graine $seed")
            assertTrue(level.board in Bodies.LONG)
        }
    }

    @Test
    fun `sans rotation les bagages attendent droits`() {
        val flat = GenParams(Bodies.SMALL, 2, 3, turned = false)
        repeat(10) { seed -> assertTrue(LevelGenerator.generate(flat, seed.toLong())!!.pieces.all { it.startRot == 0 }) }
    }

    @Test
    fun `la generation est bornee et peut renoncer`() {
        // Aucun bagage de 4 cases ne remplit un coffre de 3.
        assertNull(LevelGenerator.generate(GenParams(listOf(Board.of("CCC")), 4, 4), 1))
        // Pas de fenêtre : aucun poulet possible.
        assertNull(LevelGenerator.generate(GenParams(listOf(Board.of("CC", "CC")), 2, 2, poulet = 1), 1, attempts = 5))
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(GenParams(Bodies.SMALL, 3, 2), 1) }
    }

    @Test
    fun `toutes les silhouettes tiennent dans la grille et ont un toit`() {
        val all = Bodies.SMALL + Bodies.MEDIUM + Bodies.TALL + Bodies.LONG + Bodies.LARGE + Bodies.HUGE
        all.forEach { b ->
            assertTrue(b.width <= 7 && b.height <= 7 && b.width * b.height <= Board.MAX_CELLS, b.rows.toString())
            assertTrue(b.roofRow > 0, b.rows.toString())
            assertTrue(b.cells.any { b.isWindow(it.x, it.y) }, b.rows.toString())
        }
    }

    @Test
    fun `la mesure de difficulte va de zero a un`() {
        val easy = Difficulty.randomWinRate(LOADED, 50, 1)
        assertTrue(easy in 0.0..1.0)
        val level = LevelGenerator.generate(params, 3)!!
        assertTrue(Difficulty.randomWinRate(level, 50, 1) < 1.0)
    }

    @Test
    fun `l'ecriture compacte fait l'aller-retour`() {
        val level = LevelGenerator.generate(params, 9)!!
        assertEquals(level, LevelCodec.decode(LevelCodec.encode(level)))
        assertEquals(LOADED.copy(), LevelCodec.decode(LevelCodec.encode(LOADED)))
        assertFailsWith<IllegalArgumentException> { LevelCodec.decode("CC") }
        assertFailsWith<IllegalArgumentException> { LevelCodec.decode("CC|V0") }
        assertFailsWith<IllegalStateException> { LevelCodec.decode("CC|X00010") }
    }
}
