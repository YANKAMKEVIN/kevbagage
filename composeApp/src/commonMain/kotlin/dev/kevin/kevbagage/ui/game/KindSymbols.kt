package dev.kevin.kevbagage.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevbagage.domain.model.Kind

/**
 * Symbole d'une allure de bagage, dessiné dans un carré de côté [size] centré sur [center]. Chaque
 * allure a sa silhouette : les règles (fragile, poulet, bidon) ne reposent jamais sur la couleur seule.
 */
fun DrawScope.drawKindSymbol(
    kind: Kind,
    center: Offset,
    size: Float,
    color: Color,
) {
    val h = size / 2
    val line = Stroke(width = size * LINE, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (kind) {
        Kind.VALISE -> valise(center, h, color, line)
        Kind.SAC -> sac(center, h, color, line)
        Kind.BANANES -> bananes(center, h, color, line)
        Kind.NATTE -> natte(center, h, color, line)
        Kind.CARTON -> carton(center, h, color, line)
        Kind.FRAGILE -> fragile(center, h, color, line)
        Kind.POULET -> poulet(center, h, color)
        Kind.BIDON -> bidon(center, h, color, line)
    }
}

/** Une poignée sur le dessus et deux sangles. */
private fun DrawScope.valise(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    val handle =
        Path().apply {
            moveTo(c.x - h * 0.35f, c.y - h * 0.3f)
            lineTo(c.x - h * 0.35f, c.y - h * 0.7f)
            lineTo(c.x + h * 0.35f, c.y - h * 0.7f)
            lineTo(c.x + h * 0.35f, c.y - h * 0.3f)
        }
    drawPath(handle, color, style = line)
    drawRoundRect(color, Offset(c.x - h * 0.8f, c.y - h * 0.3f), Size(h * 1.6f, h * 1.1f), CornerRadius(h * 0.2f), style = line)
    drawLine(color, Offset(c.x - h * 0.3f, c.y - h * 0.3f), Offset(c.x - h * 0.3f, c.y + h * 0.8f), line.width)
    drawLine(color, Offset(c.x + h * 0.3f, c.y - h * 0.3f), Offset(c.x + h * 0.3f, c.y + h * 0.8f), line.width)
}

/** Un baluchon noué. */
private fun DrawScope.sac(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    val body =
        Path().apply {
            moveTo(c.x - h * 0.25f, c.y - h * 0.45f)
            cubicTo(c.x - h * 1.1f, c.y - h * 0.1f, c.x - h * 0.9f, c.y + h * 0.85f, c.x, c.y + h * 0.85f)
            cubicTo(c.x + h * 0.9f, c.y + h * 0.85f, c.x + h * 1.1f, c.y - h * 0.1f, c.x + h * 0.25f, c.y - h * 0.45f)
        }
    drawPath(body, color, style = line)
    drawLine(color, Offset(c.x - h * 0.45f, c.y - h * 0.8f), Offset(c.x + h * 0.45f, c.y - h * 0.45f), line.width, StrokeCap.Round)
    drawLine(color, Offset(c.x + h * 0.45f, c.y - h * 0.8f), Offset(c.x - h * 0.45f, c.y - h * 0.45f), line.width, StrokeCap.Round)
}

/** Deux bananes en croissant. */
private fun DrawScope.bananes(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    for (shift in listOf(-0.3f, 0.3f)) {
        val banana =
            Path().apply {
                moveTo(c.x - h * 0.8f, c.y - h * 0.5f + shift * h)
                quadraticTo(c.x, c.y + h * 0.7f + shift * h, c.x + h * 0.8f, c.y - h * 0.5f + shift * h)
            }
        drawPath(banana, color, style = line)
    }
}

/** Une natte roulée vue par le bout : une spirale. */
private fun DrawScope.natte(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    drawCircle(color, h * 0.8f, c, style = line)
    drawCircle(color, h * 0.42f, c, style = line)
    drawCircle(color, h * 0.1f, c)
}

/** Le ruban adhésif en croix. */
private fun DrawScope.carton(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    drawLine(color, Offset(c.x - h * 0.8f, c.y), Offset(c.x + h * 0.8f, c.y), line.width * 1.3f, StrokeCap.Round)
    drawLine(color, Offset(c.x, c.y - h * 0.8f), Offset(c.x, c.y + h * 0.8f), line.width * 1.3f, StrokeCap.Round)
}

/** Le verre à pied des colis fragiles. */
private fun DrawScope.fragile(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    val cup =
        Path().apply {
            moveTo(c.x - h * 0.55f, c.y - h * 0.85f)
            lineTo(c.x + h * 0.55f, c.y - h * 0.85f)
            quadraticTo(c.x + h * 0.55f, c.y + h * 0.05f, c.x, c.y + h * 0.1f)
            quadraticTo(c.x - h * 0.55f, c.y + h * 0.05f, c.x - h * 0.55f, c.y - h * 0.85f)
            close()
        }
    drawPath(cup, color)
    drawLine(color, Offset(c.x, c.y + h * 0.1f), Offset(c.x, c.y + h * 0.75f), line.width)
    drawLine(color, Offset(c.x - h * 0.45f, c.y + h * 0.8f), Offset(c.x + h * 0.45f, c.y + h * 0.8f), line.width, StrokeCap.Round)
}

/** Une tête de poulet : crête, bec et œil. */
private fun DrawScope.poulet(
    c: Offset,
    h: Float,
    color: Color,
) {
    drawCircle(color, h * 0.55f, Offset(c.x - h * 0.05f, c.y + h * 0.15f))
    for (i in -1..1) drawCircle(color, h * 0.2f, Offset(c.x - h * 0.05f + i * h * 0.28f, c.y - h * 0.5f))
    val beak =
        Path().apply {
            moveTo(c.x + h * 0.45f, c.y)
            lineTo(c.x + h * 0.95f, c.y + h * 0.18f)
            lineTo(c.x + h * 0.45f, c.y + h * 0.36f)
            close()
        }
    drawPath(beak, color)
    drawCircle(Color.White, h * 0.13f, Offset(c.x + h * 0.12f, c.y + h * 0.02f))
}

/** Un poids de marché à anneau : le bidon est lourd. */
private fun DrawScope.bidon(
    c: Offset,
    h: Float,
    color: Color,
    line: Stroke,
) {
    drawCircle(color, h * 0.25f, Offset(c.x, c.y - h * 0.55f), style = line)
    val weight =
        Path().apply {
            moveTo(c.x - h * 0.45f, c.y - h * 0.25f)
            lineTo(c.x + h * 0.45f, c.y - h * 0.25f)
            lineTo(c.x + h * 0.85f, c.y + h * 0.8f)
            lineTo(c.x - h * 0.85f, c.y + h * 0.8f)
            close()
        }
    drawPath(weight, color)
}

private const val LINE = 0.13f
