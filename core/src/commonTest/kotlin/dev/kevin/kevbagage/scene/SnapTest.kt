package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnapTest {
    private val start = Rules.initial(LOADED)

    @Test
    fun `une pose valide proche attire le bagage`() {
        assertEquals(Ghost(0, Placement(0, 0, 0), null), Snap.ghost(start, 0, 0, 0.2f, 0.1f))
        // Entre deux rangées, l'aimant choisit celle où le fragile tient.
        val g = Snap.ghost(start, 1, 0, 2.4f, 2.6f)
        assertEquals(Ghost(1, Placement(0, 2, 2), null), g)
        assertTrue(g!!.valid)
    }

    @Test
    fun `sinon le fantome montre la pose refusee et pourquoi`() {
        val g = Snap.ghost(start, 1, 0, 2f, 3f)
        assertEquals(Ghost(1, Placement(0, 2, 3), Refusal.FRAGILE), g)
        assertFalse(g!!.valid)
    }

    @Test
    fun `loin du taxi il n'y a pas de fantome`() {
        assertNull(Snap.ghost(start, 0, 0, -5f, 0f))
        assertNull(Snap.ghost(start, 0, 0, 0f, -2f))
        assertNull(Snap.ghost(start, 0, 0, 6f, 0f))
        assertNull(Snap.ghost(start, 0, 0, 0f, 4f))
    }

    @Test
    fun `au toucher le bagage couvre la case touchee`() {
        assertEquals(Ghost(1, Placement(0, 2, 2), null), Snap.tap(start, 1, 0, Cell(4, 2)))
        assertEquals(Ghost(1, Placement(0, 3, 3), Refusal.OUT), Snap.tap(start, 1, 0, Cell(3, 3)))
    }
}
