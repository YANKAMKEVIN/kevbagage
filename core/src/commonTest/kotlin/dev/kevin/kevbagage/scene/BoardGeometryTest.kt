package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeometryTest {
    private val g = BoardGeometry(400f, 800f, LOADED)

    @Test
    fun `le taxi se cale en haut a la largeur de l'ecran`() {
        assertEquals(76f, g.cell)
        assertEquals(10f, g.gridLeft)
        assertEquals(19f, g.gridTop)
        assertEquals(361f, g.carBottom)
        assertEquals(Box(86f, 171f, 76f, 76f), g.cellBox(1, 2))
        assertEquals(Box(10f, 19f, 380f, 304f), g.grid)
        // Sur un écran large, c'est la hauteur qui borne la case.
        val wide = BoardGeometry(2_000f, 475f, LOADED)
        assertEquals(60f, wide.cell)
    }

    @Test
    fun `une case se retrouve sous le doigt`() {
        assertEquals(Cell(1, 2), g.cellAt(g.cellBox(1, 2).center))
        assertNull(g.cellAt(Pt(5f, 100f)))
        assertNull(g.cellAt(Pt(100f, 330f)))
        assertEquals(Pt(2f, 1f), g.toCells(Pt(g.cellBox(2, 1).left, g.cellBox(2, 1).top)))
    }

    @Test
    fun `chaque bagage a sa case fixe sur le trottoir`() {
        assertEquals(3, g.trayColumns)
        (0 until 3).forEach { id ->
            val box = g.slotBox(id)
            assertTrue(box.top > g.carBottom)
            assertTrue(box.bottom <= 800f)
            assertEquals(id, g.slotAt(box.center))
            val m = g.trayCell(id, 0)
            assertTrue(m <= g.cell * 0.62f + 1e-3f)
            val tl = g.trayTopLeft(id, 0)
            val w = LOADED.pieces[id].shape.width * m
            assertEquals(box.center.x, tl.x + w / 2, 1e-3f)
        }
        assertNull(g.slotAt(Pt(0f, 0f)))
        // Beaucoup de bagages : plusieurs rangées, jamais plus de six colonnes.
        val many = Level(LOADED.board, List(14) { LOADED.pieces[0].copy(id = it) })
        val crowd = BoardGeometry(400f, 800f, many)
        assertTrue(crowd.trayColumns in 3..6)
        assertTrue(crowd.slotBox(13).bottom <= 800f)
    }

    @Test
    fun `le bagage tenu reste sous le doigt en grandissant`() {
        val grab = g.grab(Pt(30f, 15f), Pt(10f, 10f), 40f, 20f)
        assertEquals(Pt(0.5f, 0.25f), grab)
        assertEquals(Pt(0f, 1f), g.grab(Pt(0f, 99f), Pt(10f, 10f), 40f, 20f))
        val tl = g.dragTopLeft(Pt(200f, 300f), grab, 2, 1)
        assertEquals(Pt(200f - 76f, 300f - 38f - 19f), tl)
    }

    @Test
    fun `une boite connait ses bords`() {
        val b = Box(1f, 2f, 3f, 4f)
        assertEquals(4f, b.right)
        assertEquals(6f, b.bottom)
        assertTrue(b.contains(Pt(1f, 2f)))
        assertTrue(!b.contains(Pt(4f, 6f)))
    }
}
