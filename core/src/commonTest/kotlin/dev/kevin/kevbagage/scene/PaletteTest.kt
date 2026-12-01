package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Tag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaletteTest {
    private fun readable(
        fg: Long,
        bg: Long,
        min: Double = 4.5,
    ) = assertTrue(ColorMath.contrast(fg, bg) >= min, "contraste ${ColorMath.contrast(fg, bg)} sous $min")

    @Test
    fun `le texte se lit sur tous les fonds`() {
        listOf(Palette.CREAM, Palette.CREAM_DEEP, Palette.PAPER).forEach {
            readable(Palette.INK, it)
            readable(Palette.INK_SOFT, it)
            readable(Palette.ACTION, it)
        }
        readable(Palette.WHITE, Palette.ACTION)
        readable(Palette.WHITE, Palette.ACTION_DEEP)
        readable(Palette.WHITE, Palette.DANGER)
    }

    @Test
    fun `le bord clair des bagages se detache du coffre et de la galerie`() {
        readable(Palette.PAPER, Palette.HOLD, 3.0)
        readable(Palette.PAPER, Palette.RACK, 3.0)
        readable(Palette.CAR, Palette.HOLD, 3.0)
    }

    @Test
    fun `chaque allure garde son symbole lisible`() {
        Kind.entries.forEach { readable(Palette.dark(Palette.kind(it)), Palette.kind(it), 2.0) }
        assertEquals(0xFF7F7F7FL, Palette.dark(Palette.WHITE))
    }

    @Test
    fun `les allures se distinguent meme pour les daltoniens`() {
        ColorMath.Vision.entries.forEach { vision ->
            Kind.entries.forEach { a ->
                Kind.entries.filter { it != a }.forEach { b ->
                    val d = ColorMath.deltaE(Palette.kind(a), Palette.kind(b), vision)
                    val min = if (a.tag != Tag.NONE || b.tag != Tag.NONE) RULE_GAP else GAP
                    assertTrue(d >= min, "$a et $b trop proches en $vision : $d")
                }
                assertTrue(ColorMath.deltaE(Palette.ACTION, Palette.kind(a), vision) >= RULE_GAP, "action et $a en $vision")
            }
        }
    }

    @Test
    fun `les calculs de couleur tombent juste`() {
        assertEquals(21.0, ColorMath.contrast(Palette.WHITE, 0xFF000000L), 0.01)
        assertEquals(1.0, ColorMath.luminance(Palette.WHITE), 1e-9)
        assertEquals(0.0, ColorMath.deltaE(Palette.CREAM, Palette.CREAM), 1e-9)
        assertEquals(100.0, ColorMath.deltaE(Palette.WHITE, 0xFF000000L), 0.5)
    }

    private companion object {
        const val GAP = 10.0
        const val RULE_GAP = 11.0
    }
}
