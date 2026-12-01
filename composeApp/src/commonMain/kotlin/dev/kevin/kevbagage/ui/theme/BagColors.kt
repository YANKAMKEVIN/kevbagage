package dev.kevin.kevbagage.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.scene.Palette

/**
 * Couleurs de l'écran, reprises telles quelles de [Palette] (où contrastes et daltonismes sont testés).
 * Fond crème, texte brun, une seule couleur d'action (le bleu indigo) qu'aucun bagage ne porte.
 */
object BagColors {
    val Cream = Color(Palette.CREAM)
    val CreamDeep = Color(Palette.CREAM_DEEP)
    val Line = Color(Palette.LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(0x66664532)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.DANGER)
    val White = Color(Palette.WHITE)
    val Car = Color(Palette.CAR)
    val CarDark = Color(Palette.CAR_DARK)
    val Stripe = Color(Palette.STRIPE)
    val Hold = Color(Palette.HOLD)
    val HoldLine = Color(Palette.HOLD_LINE)
    val Glass = Color(Palette.GLASS)
    val Tyre = Color(Palette.TYRE)
    val Rack = Color(Palette.RACK)
    val Road = Color(Palette.ROAD)
    val Shadow = Color(0x33301808)
    val Scrim = Color(0xB82A1608)
    val Mystery = Color(0xFF9A8C7E)
}

/** Couleur d'une allure de bagage et sa nuance sombre (contour, symbole). */
data class KindColors(
    val main: Color,
    val dark: Color,
)

val Kind.colors: KindColors
    get() {
        val main = Palette.kind(this)
        return KindColors(Color(main), Color(Palette.dark(main)))
    }
