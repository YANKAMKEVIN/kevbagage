package dev.kevin.kevbagage.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.scene.ColorMath
import dev.kevin.kevbagage.scene.Palette
import dev.kevin.kevbagage.ui.theme.BagColors
import dev.kevin.kevbagage.ui.theme.colors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Les couleurs de l'écran sont celles de [Palette], où contrastes et daltonismes sont vérifiés (tests
 * de `core`). Ici, on vérifie seulement que l'écran les reprend sans écart.
 */
class PaletteTest {
    private fun argb(c: Color): Long = c.toArgb().toLong() and 0xFFFFFFFFL

    @Test
    fun `l'ecran reprend la palette verifiee`() {
        assertEquals(Palette.CREAM, argb(BagColors.Cream))
        assertEquals(Palette.INK, argb(BagColors.Ink))
        assertEquals(Palette.ACTION, argb(BagColors.Action))
        assertEquals(Palette.HOLD, argb(BagColors.Hold))
        assertEquals(Palette.PAPER, argb(BagColors.Paper))
        Kind.entries.forEach {
            assertEquals(Palette.kind(it), argb(it.colors.main))
            assertEquals(Palette.dark(Palette.kind(it)), argb(it.colors.dark))
        }
    }

    @Test
    fun `le texte brun se lit sur le fond creme`() {
        assertTrue(ColorMath.contrast(argb(BagColors.Ink), argb(BagColors.Cream)) >= 4.5)
        assertTrue(ColorMath.contrast(argb(BagColors.InkSoft), argb(BagColors.Paper)) >= 4.5)
        assertTrue(ColorMath.contrast(argb(BagColors.White), argb(BagColors.Action)) >= 4.5)
    }
}
