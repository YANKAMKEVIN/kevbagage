package dev.kevin.kevbagage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevbagage.ui.theme.BagColors

/** Humeurs et poses de Tonton Bouc, le chauffeur du taxi-brousse. */
enum class Mood { HAPPY, CHEER, WINK, PROUD, SAD }

/**
 * Tonton Bouc, le bouc chauffeur vu de face : casquette de chauffeur à insigne doré, cornes recourbées,
 * oreilles tombantes, barbiche et chemise verte assortie à la bande du taxi, les mains sur le volant.
 * Dessiné en code, il reste net à toutes les tailles et change de tête selon le moment.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

/** Repère de 100 x 100 unités centré dans la zone de dessin. */
private class Frame(
    val u: Float,
    val left: Float,
    val top: Float,
) {
    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun size(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)
}

private fun DrawScope.drawMascot(mood: Mood) {
    val u = size.minDimension / UNITS
    val f = Frame(u, (size.width - UNITS * u) / 2, (size.height - UNITS * u) / 2)
    drawOval(BagColors.Shadow, f.at(16f, 92f), f.size(68f, 7f))
    drawBody(f)
    drawHorns(f)
    drawEars(f, mood)
    drawHead(f)
    drawEyes(f, mood)
    drawMouth(f, mood)
    drawCap(f, mood)
    drawWheel(f)
}

private fun DrawScope.drawBody(f: Frame) {
    val u = f.u
    drawRoundRect(MascotColors.ShirtDark, f.at(16f, 74f), f.size(68f, 22f), CornerRadius(14f * u))
    drawRoundRect(MascotColors.Shirt, f.at(18f, 76f), f.size(64f, 20f), CornerRadius(12f * u))
    // Motif de la chemise : petits losanges clairs, façon pagne.
    for (x in listOf(25f, 35f, 65f, 75f)) {
        drawCircle(MascotColors.ShirtDot, 1.6f * u, f.at(x, 84f))
    }
    val collar = Path()
    collar.moveTo(f.at(40f, 76f).x, f.at(40f, 76f).y)
    collar.lineTo(f.at(50f, 88f).x, f.at(50f, 88f).y)
    collar.lineTo(f.at(60f, 76f).x, f.at(60f, 76f).y)
    collar.close()
    drawPath(collar, BagColors.Paper)
}

private fun DrawScope.drawHorns(f: Frame) {
    val u = f.u
    for (side in listOf(-1f, 1f)) {
        val horn = Path()
        val base = f.at(50f + side * 12f, 26f)
        horn.moveTo(base.x, base.y)
        horn.quadraticTo(
            f.at(50f + side * 30f, 20f).x,
            f.at(50f + side * 30f, 20f).y,
            f.at(50f + side * 33f, 6f).x,
            f.at(50f + side * 33f, 6f).y,
        )
        drawPath(horn, MascotColors.HornDark, style = Stroke(8.5f * u, cap = StrokeCap.Round))
        drawPath(horn, MascotColors.Horn, style = Stroke(6f * u, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawEars(
    f: Frame,
    mood: Mood,
) {
    val droop = if (mood == Mood.SAD) EAR_SAD else EAR_UP
    for (side in listOf(-1f, 1f)) {
        val center = f.at(50f + side * 28f, 46f)
        rotate(side * droop, center) {
            drawOval(MascotColors.FurDark, Offset(center.x - 12f * f.u, center.y - 6f * f.u), f.size(24f, 12f))
            drawOval(MascotColors.EarInside, Offset(center.x - 9f * f.u, center.y - 3.5f * f.u), f.size(18f, 7f))
        }
    }
}

private fun DrawScope.drawHead(f: Frame) {
    val u = f.u
    drawRoundRect(MascotColors.FurDark, f.at(27f, 23f), f.size(46f, 56f), CornerRadius(23f * u))
    drawRoundRect(MascotColors.Fur, f.at(29f, 25f), f.size(42f, 52f), CornerRadius(21f * u))
    drawOval(MascotColors.Muzzle, f.at(34f, 52f), f.size(32f, 24f))
    // Barbiche.
    val beard = Path()
    beard.moveTo(f.at(43f, 74f).x, f.at(43f, 74f).y)
    beard.quadraticTo(f.at(50f, 96f).x, f.at(50f, 96f).y, f.at(57f, 74f).x, f.at(57f, 74f).y)
    beard.close()
    drawPath(beard, MascotColors.Beard)
    drawPath(beard, MascotColors.FurDark, style = Stroke(1.2f * u))
    // Nez et joues.
    drawOval(BagColors.Ink, f.at(44.5f, 56f), f.size(3.5f, 2.4f))
    drawOval(BagColors.Ink, f.at(52f, 56f), f.size(3.5f, 2.4f))
    drawOval(MascotColors.Blush, f.at(31f, 56f), f.size(8f, 5f))
    drawOval(MascotColors.Blush, f.at(61f, 56f), f.size(8f, 5f))
}

private fun DrawScope.drawEyes(
    f: Frame,
    mood: Mood,
) {
    val u = f.u
    val gaze =
        when (mood) {
            Mood.CHEER -> Offset(0f, -1.2f * u)
            Mood.SAD -> Offset(0f, 1.5f * u)
            else -> Offset.Zero
        }
    for (x in listOf(40f, 60f)) {
        val closed = mood == Mood.PROUD || (mood == Mood.WINK && x > 50f)
        if (closed) {
            val lid = Path()
            lid.moveTo(f.at(x - 5f, 44f).x, f.at(x - 5f, 44f).y)
            lid.quadraticTo(f.at(x, 38f).x, f.at(x, 38f).y, f.at(x + 5f, 44f).x, f.at(x + 5f, 44f).y)
            drawPath(lid, BagColors.Ink, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        } else {
            drawCircle(BagColors.White, 6.2f * u, f.at(x, 43f))
            drawCircle(BagColors.Ink, 3.4f * u, f.at(x, 43.5f) + gaze)
            drawCircle(BagColors.White, 1.2f * u, f.at(x - 1.2f, 42f) + gaze)
        }
    }
    if (mood == Mood.SAD) {
        drawLine(BagColors.Ink, f.at(33f, 34f), f.at(45f, 37f), 2.2f * u, StrokeCap.Round)
        drawLine(BagColors.Ink, f.at(67f, 34f), f.at(55f, 37f), 2.2f * u, StrokeCap.Round)
    }
}

private fun DrawScope.drawMouth(
    f: Frame,
    mood: Mood,
) {
    val u = f.u
    val mouth = Path()
    when (mood) {
        Mood.CHEER -> {
            mouth.moveTo(f.at(42f, 63f).x, f.at(42f, 63f).y)
            mouth.quadraticTo(f.at(50f, 78f).x, f.at(50f, 78f).y, f.at(58f, 63f).x, f.at(58f, 63f).y)
            mouth.close()
            drawPath(mouth, BagColors.Ink)
            drawOval(MascotColors.Tongue, f.at(46.5f, 67.5f), f.size(7f, 4f))
        }
        Mood.SAD -> {
            mouth.moveTo(f.at(44f, 69f).x, f.at(44f, 69f).y)
            mouth.quadraticTo(f.at(50f, 63f).x, f.at(50f, 63f).y, f.at(56f, 69f).x, f.at(56f, 69f).y)
            drawPath(mouth, BagColors.Ink, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
        Mood.WINK -> {
            mouth.moveTo(f.at(44f, 64f).x, f.at(44f, 64f).y)
            mouth.quadraticTo(f.at(52f, 69f).x, f.at(52f, 69f).y, f.at(57f, 62f).x, f.at(57f, 62f).y)
            drawPath(mouth, BagColors.Ink, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
        Mood.HAPPY, Mood.PROUD -> {
            val wide = if (mood == Mood.PROUD) 2f else 0f
            mouth.moveTo(f.at(43f - wide, 63f).x, f.at(43f - wide, 63f).y)
            mouth.quadraticTo(f.at(50f, 71f).x, f.at(50f, 71f).y, f.at(57f + wide, 63f).x, f.at(57f + wide, 63f).y)
            drawPath(mouth, BagColors.Ink, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawCap(
    f: Frame,
    mood: Mood,
) {
    val u = f.u
    // Pour fêter, il soulève un peu sa casquette.
    val lift = if (mood == Mood.CHEER) -3f else 0f
    drawRoundRect(MascotColors.Cap, f.at(29f, 13f + lift), f.size(42f, 15f), CornerRadius(7f * u))
    drawRoundRect(MascotColors.CapBand, f.at(29f, 23f + lift), f.size(42f, 4f), CornerRadius(1.5f * u))
    drawRoundRect(BagColors.Ink, f.at(27f, 27f + lift), f.size(46f, 4.5f), CornerRadius(2.2f * u))
    drawCircle(BagColors.SunDeep, 3.6f * u, f.at(50f, 19f + lift))
    drawCircle(BagColors.Sun, 2.6f * u, f.at(50f, 19f + lift))
}

private fun DrawScope.drawWheel(f: Frame) {
    val u = f.u
    drawCircle(BagColors.Tyre, 10f * u, f.at(50f, 89f), style = Stroke(3.5f * u))
    drawLine(BagColors.Tyre, f.at(41f, 91f), f.at(59f, 91f), 2.6f * u, StrokeCap.Round)
    drawCircle(BagColors.Tyre, 2.4f * u, f.at(50f, 91f))
    // Les mains (sabots) sur le volant.
    drawCircle(MascotColors.FurDark, 4f * u, f.at(40f, 85f))
    drawCircle(MascotColors.FurDark, 4f * u, f.at(60f, 85f))
}

private object MascotColors {
    val Fur = Color(0xFFEFE2CC)
    val FurDark = Color(0xFFA9855E)
    val Muzzle = Color(0xFFFBF4E8)
    val Beard = Color(0xFFF6EEDD)
    val EarInside = Color(0xFFE9B9A0)
    val Horn = Color(0xFFD9C29A)
    val HornDark = Color(0xFF8C6E4C)
    val Blush = Color(0x55F0782A)
    val Tongue = Color(0xFFE86B5B)
    val Cap = Color(0xFF3B2A20)
    val CapBand = Color(0xFF2E8A57)
    val Shirt = Color(0xFF2E8A57)
    val ShirtDark = Color(0xFF1F6340)
    val ShirtDot = Color(0xFFFFC23A)
}

private const val UNITS = 100f
private const val EAR_UP = 18f
private const val EAR_SAD = 42f
