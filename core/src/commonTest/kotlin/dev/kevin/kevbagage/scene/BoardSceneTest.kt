package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing(popMs = 200, turnMs = 100, shakeMs = 400, closeMs = 400)

    private fun scene(t: Timing = timing) = BoardScene(t).also { it.reset(Rules.initial(LOADED)) }

    @Test
    fun `au repos rien ne bouge`() {
        val s = scene()
        assertFalse(s.animating(0))
        assertEquals(1f, s.pop(0, 0))
        assertEquals(1f, s.trayPop(1, 0))
        assertEquals(0f, s.turn(2, 0))
        assertEquals(0f, s.shake(0, 0))
        assertEquals(0f, s.closing(0))
    }

    @Test
    fun `un bagage pose rebondit puis se tasse`() {
        val s = scene()
        s.placed(0, 1_000)
        assertEquals(1f, s.pop(0, 1_000))
        assertEquals(1.12f, s.pop(0, 1_100), 1e-4f)
        assertEquals(1f, s.pop(0, 1_200))
        assertEquals(1_200, s.settleAt)
        assertTrue(s.animating(1_199))
        assertFalse(s.animating(1_200))
        s.lifted(1, 1_000)
        assertEquals(1.12f, s.trayPop(1, 1_100), 1e-4f)
    }

    @Test
    fun `le quart de tour rattrape son retard`() {
        val s = scene()
        s.turned(1, 0)
        assertEquals(-BoardScene.QUARTER, s.turn(1, 0))
        assertEquals(-22.5f, s.turn(1, 50), 1e-4f)
        assertEquals(0f, s.turn(1, 100))
    }

    @Test
    fun `un refus secoue puis s'arrete`() {
        val s = scene()
        s.refused(2, 0)
        assertEquals(0f, s.shake(2, 0), 1e-4f)
        assertEquals(0.9f, s.shake(2, 40), 1e-4f)
        assertEquals(0f, s.shake(2, 400))
        // Un bagage inconnu ne casse rien.
        s.placed(9, 0)
        assertEquals(1f, s.pop(9, 0))
        assertEquals(400, s.settleAt)
    }

    @Test
    fun `le hayon se ferme a la victoire`() {
        val s = scene()
        s.closed(0)
        assertEquals(0.75f, s.closing(200), 1e-4f)
        assertEquals(1f, s.closing(400))
        s.reset(Rules.initial(LOADED))
        assertEquals(0f, s.closing(400))
    }

    @Test
    fun `en mode rapide tout est instantane`() {
        val s = scene(Timing.INSTANT)
        s.placed(0, 7)
        s.turned(1, 7)
        s.refused(2, 7)
        s.closed(7)
        assertEquals(1f, s.pop(0, 7))
        assertEquals(0f, s.turn(1, 7))
        assertEquals(0f, s.shake(2, 7))
        assertEquals(1f, s.closing(7))
        assertFalse(s.animating(7))
        assertEquals(0f, BoardScene.easeOut(0f))
        assertEquals(1f, BoardScene.bounce(1f))
    }
}
