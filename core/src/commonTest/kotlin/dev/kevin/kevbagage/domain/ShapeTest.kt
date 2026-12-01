package dev.kevin.kevbagage.domain

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Shape
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.domain.model.Zone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ShapeTest {
    private val ell = Shape.parse("#.", "##")

    @Test
    fun `une forme est normalisee et triee ligne par ligne`() {
        val s = Shape.of(listOf(Cell(5, 4), Cell(4, 3), Cell(4, 4), Cell(4, 4)))
        assertEquals(listOf(Cell(0, 0), Cell(0, 1), Cell(1, 1)), s.cells)
        assertEquals(ell, s)
        assertEquals(ell.hashCode(), s.hashCode())
        assertEquals(2, s.width)
        assertEquals(2, s.height)
        assertEquals(3, s.size)
        assertEquals("0,0 0,1 1,1", s.toString())
        assertFailsWith<IllegalArgumentException> { Shape.of(emptyList()) }
    }

    @Test
    fun `un quart de tour dans le sens des aiguilles d'une montre`() {
        val bar = Shape.parse("###")
        assertEquals(Shape.parse("#", "#", "#"), bar.rotated(1))
        assertEquals(bar, bar.rotated(2))
        assertEquals(bar, bar.rotated(-2))
        assertEquals(Shape.parse("##", "#."), ell.rotated(1))
        assertEquals(Shape.parse("##", ".#"), ell.rotated(2))
        assertEquals(Shape.parse(".#", "##"), ell.rotated(3))
        assertEquals(ell, ell.rotated(4))
    }

    @Test
    fun `les rotations distinctes tiennent compte des symetries`() {
        assertEquals(listOf(0), Shape.parse("##", "##").distinctRotations)
        assertEquals(listOf(0, 1), Shape.parse("####").distinctRotations)
        assertEquals(listOf(0, 1, 2, 3), ell.distinctRotations)
        assertEquals(listOf(0, 1), Shape.parse("##.", ".##").distinctRotations)
    }

    @Test
    fun `jamais de miroir - un S n'est pas un Z`() {
        val s = Shape.parse(".##", "##.")
        val z = Shape.parse("##.", ".##")
        assertFalse(s.sameAs(z))
        assertTrue(ell.sameAs(Shape.parse("##", ".#")))
        assertNotEquals<Any>(ell, "##")
    }

    @Test
    fun `le taxi se lit ligne par ligne`() {
        val b = Board.of("GG..", "....", "..WC", "..CC")
        assertEquals(4, b.width)
        assertEquals(4, b.height)
        assertEquals(Zone.GALERIE, b.zone(0, 0))
        assertEquals(Zone.COFFRE, b.zone(2, 2))
        assertEquals(null, b.zone(9, 0))
        assertTrue(b.isWindow(2, 2))
        assertFalse(b.isWindow(3, 2))
        assertFalse(b.isWindow(-1, 2))
        assertTrue(b.isCeiling(0, 0))
        assertTrue(b.isCeiling(2, 2))
        assertFalse(b.isCeiling(2, 3))
        assertTrue(b.isFloor(2, 3))
        assertFalse(b.isFloor(0, 0))
        assertEquals(1, b.roofRow)
        assertEquals(6, b.cells.size)
        assertEquals(9, b.bit(1, 2))
        assertFailsWith<IllegalArgumentException> { Board.of("GG", "G") }
        assertFailsWith<IllegalArgumentException> { Board.of("GX") }
    }

    @Test
    fun `chaque contrainte a son allure et inversement`() {
        assertEquals(5, Kind.PLAIN.size)
        assertEquals(Kind.FRAGILE, Kind.of(Tag.FRAGILE))
        assertEquals(Kind.POULET, Kind.of(Tag.POULET))
        assertEquals(Kind.BIDON, Kind.of(Tag.LOURD))
        assertEquals(Tag.LOURD, Kind.BIDON.tag)
    }
}
