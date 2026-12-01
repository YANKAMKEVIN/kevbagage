package dev.kevin.kevbagage.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Shape
import dev.kevin.kevbagage.ui.theme.BagColors
import dev.kevin.kevbagage.ui.theme.colors

/**
 * Remplit la forme [shape] posée en [topLeft] (cases de côté [cell]), rentrée de [inset] sur son
 * pourtour : chaque case a un cœur aux coins arrondis seulement vers l'extérieur, relié à ses voisines
 * par des ponts, de sorte que le bagage se lit d'un seul tenant.
 */
private fun DrawScope.fillShape(
    shape: Shape,
    topLeft: Offset,
    cell: Float,
    inset: Float,
    radius: Float,
    color: Color,
) {
    val set = shape.cells.toSet()

    fun has(
        x: Int,
        y: Int,
    ) = Cell(x, y) in set
    for (c in shape.cells) {
        val left = topLeft.x + c.x * cell
        val top = topLeft.y + c.y * cell
        val up = has(c.x, c.y - 1)
        val down = has(c.x, c.y + 1)
        val west = has(c.x - 1, c.y)
        val east = has(c.x + 1, c.y)

        fun corner(round: Boolean) = if (round) CornerRadius(radius) else CornerRadius.Zero
        val core =
            RoundRect(
                left = left + inset,
                top = top + inset,
                right = left + cell - inset,
                bottom = top + cell - inset,
                topLeftCornerRadius = corner(!up && !west),
                topRightCornerRadius = corner(!up && !east),
                bottomRightCornerRadius = corner(!down && !east),
                bottomLeftCornerRadius = corner(!down && !west),
            )
        drawPath(Path().apply { addRoundRect(core) }, color)
        // Ponts vers la droite et vers le bas (les voisins de gauche et du haut tracent les leurs).
        if (east) drawRect(color, Offset(left + cell - inset, top + inset), Size(2 * inset, cell - 2 * inset))
        if (down) drawRect(color, Offset(left + inset, top + cell - inset), Size(cell - 2 * inset, 2 * inset))
        if (east && down && has(c.x + 1, c.y + 1)) {
            drawRect(color, Offset(left + cell - inset, top + cell - inset), Size(2 * inset, 2 * inset))
        }
    }
}

/** La case du bagage la plus proche de son centre : on y pose le symbole. */
fun anchorCell(shape: Shape): Cell {
    val cx = shape.cells.sumOf { it.x }.toFloat() / shape.size
    val cy = shape.cells.sumOf { it.y }.toFloat() / shape.size
    return shape.cells.minBy { (it.x - cx) * (it.x - cx) + (it.y - cy) * (it.y - cy) }
}

/**
 * Un bagage : liseré clair (il se détache du coffre sombre), contour sombre, corps de la couleur de son
 * allure, décor propre à l'allure, et une pastille blanche portant son symbole.
 */
fun DrawScope.drawPiece(
    shape: Shape,
    kind: Kind,
    topLeft: Offset,
    cell: Float,
    alpha: Float = 1f,
) {
    if (alpha <= 0f) return
    val colors = kind.colors
    fillShape(
        shape,
        topLeft + Offset(0f, cell * SHADOW),
        cell,
        cell * RIM,
        cell * ROUND,
        BagColors.Shadow.copy(
            alpha =
                BagColors.Shadow.alpha * alpha,
        ),
    )
    fillShape(shape, topLeft, cell, cell * RIM, cell * ROUND, BagColors.Paper.copy(alpha = alpha))
    fillShape(shape, topLeft, cell, cell * EDGE, cell * ROUND * 0.8f, colors.dark.copy(alpha = alpha))
    fillShape(shape, topLeft, cell, cell * BODY, cell * ROUND * 0.6f, colors.main.copy(alpha = alpha))
    drawDecor(shape, kind, topLeft, cell, alpha)
    val a = anchorCell(shape)
    val center = Offset(topLeft.x + (a.x + 0.5f) * cell, topLeft.y + (a.y + 0.5f) * cell)
    drawCircle(BagColors.White.copy(alpha = alpha), cell * BADGE, center)
    drawCircle(colors.dark.copy(alpha = alpha), cell * BADGE, center, style = Stroke(cell * 0.035f))
    drawKindSymbol(kind, center, cell * SYMBOL, colors.dark.copy(alpha = alpha))
}

/** Le décor de l'allure, case par case : reflet, tressage de la natte, ruban du carton, sangles. */
private fun DrawScope.drawDecor(
    shape: Shape,
    kind: Kind,
    topLeft: Offset,
    cell: Float,
    alpha: Float,
) {
    val dark = kind.colors.dark.copy(alpha = DECOR_ALPHA * alpha)
    val inner = cell * BODY
    for (c in shape.cells) {
        val left = topLeft.x + c.x * cell
        val top = topLeft.y + c.y * cell
        // Reflet en haut de chaque case : le volume.
        drawRect(
            BagColors.White.copy(alpha = HIGHLIGHT * alpha),
            Offset(left + inner * 1.3f, top + inner * 1.2f),
            Size(cell - inner * 2.6f, cell * 0.07f),
        )
        when (kind) {
            Kind.NATTE ->
                for (i in 1..3) {
                    val x = left + cell * i / 4f
                    drawLine(dark, Offset(x, top + inner), Offset(x, top + cell - inner), cell * 0.05f)
                }
            Kind.CARTON ->
                drawRect(dark, Offset(left, top + cell * 0.44f), Size(cell, cell * 0.12f))
            Kind.VALISE ->
                drawLine(dark, Offset(left + inner, top + cell * 0.7f), Offset(left + cell - inner, top + cell * 0.7f), cell * 0.05f)
            Kind.BANANES ->
                drawCircle(dark, cell * 0.05f, Offset(left + cell * 0.25f, top + cell * 0.75f))
            else -> Unit
        }
    }
}

/**
 * Le fantôme d'une pose, avant de lâcher. Valide : le bagage en transparence, contour plein et coche.
 * Refusée : hachures rouges, contour en tirets et croix. La forme dit le verdict, pas seulement la couleur.
 */
fun DrawScope.drawGhost(
    shape: Shape,
    kind: Kind,
    topLeft: Offset,
    cell: Float,
    valid: Boolean,
) {
    val a = anchorCell(shape)
    val center = Offset(topLeft.x + (a.x + 0.5f) * cell, topLeft.y + (a.y + 0.5f) * cell)
    if (valid) {
        fillShape(shape, topLeft, cell, cell * RIM, cell * ROUND, kind.colors.main.copy(alpha = GHOST_ALPHA))
        drawEdges(shape, topLeft, cell, BagColors.Ink, dashed = false)
        drawCircle(BagColors.Paper, cell * BADGE, center)
        drawMark(center, cell * BADGE, BagColors.Stripe, cross = false)
    } else {
        for (c in shape.cells) {
            val left = topLeft.x + c.x * cell
            val top = topLeft.y + c.y * cell
            clipRect(left, top, left + cell, top + cell) {
                drawRect(BagColors.Danger.copy(alpha = 0.18f), Offset(left, top), Size(cell, cell))
                var d = -cell
                while (d < cell) {
                    drawLine(BagColors.Danger.copy(alpha = 0.7f), Offset(left + d, top + cell), Offset(left + d + cell, top), cell * 0.05f)
                    d += cell * HATCH
                }
            }
        }
        drawEdges(shape, topLeft, cell, BagColors.Danger, dashed = true)
        drawCircle(BagColors.Paper, cell * BADGE, center)
        drawMark(center, cell * BADGE, BagColors.Danger, cross = true)
    }
}

/** Le pourtour d'une forme : seulement les côtés de case sans voisine. */
fun DrawScope.drawEdges(
    shape: Shape,
    topLeft: Offset,
    cell: Float,
    color: Color,
    dashed: Boolean,
    width: Float = cell * 0.07f,
) {
    val set = shape.cells.toSet()
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(cell * 0.16f, cell * 0.1f)) else null
    val i = cell * RIM
    for (c in shape.cells) {
        val l = topLeft.x + c.x * cell
        val t = topLeft.y + c.y * cell
        val r = l + cell
        val b = t + cell
        if (Cell(c.x, c.y - 1) !in set) drawLine(color, Offset(l + i, t + i), Offset(r - i, t + i), width, StrokeCap.Round, effect)
        if (Cell(c.x, c.y + 1) !in set) drawLine(color, Offset(l + i, b - i), Offset(r - i, b - i), width, StrokeCap.Round, effect)
        if (Cell(c.x - 1, c.y) !in set) drawLine(color, Offset(l + i, t + i), Offset(l + i, b - i), width, StrokeCap.Round, effect)
        if (Cell(c.x + 1, c.y) !in set) drawLine(color, Offset(r - i, t + i), Offset(r - i, b - i), width, StrokeCap.Round, effect)
    }
}

/** Une coche (pose possible) ou une croix (pose refusée) dans un rond de rayon [r]. */
fun DrawScope.drawMark(
    center: Offset,
    r: Float,
    color: Color,
    cross: Boolean,
) {
    val w = r * 0.28f
    if (cross) {
        val d = r * 0.48f
        drawLine(color, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), w, StrokeCap.Round)
        drawLine(color, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), w, StrokeCap.Round)
    } else {
        drawLine(color, Offset(center.x - r * 0.5f, center.y), Offset(center.x - r * 0.12f, center.y + r * 0.4f), w, StrokeCap.Round)
        drawLine(
            color,
            Offset(center.x - r * 0.12f, center.y + r * 0.4f),
            Offset(center.x + r * 0.55f, center.y - r * 0.4f),
            w,
            StrokeCap.Round,
        )
    }
}

private const val SHADOW = 0.06f
private const val RIM = 0.04f
private const val EDGE = 0.08f
private const val BODY = 0.12f
private const val ROUND = 0.2f
private const val BADGE = 0.27f
private const val SYMBOL = 0.36f
private const val DECOR_ALPHA = 0.45f
private const val HIGHLIGHT = 0.22f
private const val GHOST_ALPHA = 0.5f
private const val HATCH = 0.28f
