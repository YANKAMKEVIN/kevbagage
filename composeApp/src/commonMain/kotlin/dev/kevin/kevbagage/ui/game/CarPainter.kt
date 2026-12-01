package dev.kevin.kevbagage.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Zone
import dev.kevin.kevbagage.scene.BoardGeometry
import dev.kevin.kevbagage.ui.theme.BagColors

/** Où commence le coffre : la première colonne qui porte une case de coffre (l'habitacle est à gauche). */
fun trunkColumn(board: Board): Int =
    (0 until board.width).firstOrNull { x -> (0 until board.height).any { board.zone(x, it) == Zone.COFFRE } } ?: 0

/**
 * Le taxi-brousse vu de côté : la route, les roues, la caisse crème à bande verte, l'habitacle à gauche
 * (pare-brise et Tonton Bouc au volant), le coffre ouvert en coupe à droite (fond sombre, fenêtres
 * vitrées hachurées de reflets) et la galerie à barreaux sur le toit.
 */
fun DrawScope.drawCar(
    g: BoardGeometry,
    board: Board,
) {
    val c = g.cell
    val left = g.gridLeft
    val right = g.gridLeft + board.width * c
    val roofTop = g.gridTop + board.roofRow * c
    val bottom = g.gridTop + board.height * c
    val trunk = trunkColumn(board)
    // La route sous les roues.
    drawRoundRect(BagColors.Road, Offset(0f, g.carBottom - c * 0.12f), Size(size.width, c * 0.24f), CornerRadius(c * 0.12f))
    // Caisse.
    val body = Offset(left - c * BODY_OUT, roofTop + c * 0.18f)
    val bodySize = Size(right - left + 2 * c * BODY_OUT, bottom - roofTop + c * 0.1f)
    drawRoundRect(BagColors.Shadow, body + Offset(0f, c * 0.08f), bodySize, CornerRadius(c * 0.4f))
    drawRoundRect(BagColors.CarDark, body, bodySize, CornerRadius(c * 0.4f))
    drawRoundRect(
        BagColors.Car,
        body + Offset(c * 0.06f, c * 0.06f),
        Size(bodySize.width - c * 0.12f, bodySize.height - c * 0.12f),
        CornerRadius(c * 0.34f),
    )
    // Bande verte le long du bas de caisse.
    drawRect(BagColors.Stripe, Offset(body.x + c * 0.06f, bottom - c * 0.06f), Size(bodySize.width - c * 0.12f, c * 0.12f))
    drawCabin(g, trunk, roofTop, bottom)
    drawTrunk(g, board)
    drawRack(g, board, roofTop)
    // Roues : sous l'habitacle et sous le coffre.
    val wheelY = g.carBottom - c * WHEEL
    val trunkMid = left + (trunk + board.width) * c / 2
    val cabinMid = if (trunk > 0) left + trunk * c / 2 else left + c * 0.8f
    for (x in listOf(cabinMid, trunkMid)) {
        drawCircle(BagColors.Tyre, c * WHEEL, Offset(x, wheelY))
        drawCircle(BagColors.CarDark, c * WHEEL * 0.5f, Offset(x, wheelY))
        drawCircle(BagColors.Tyre, c * WHEEL * 0.16f, Offset(x, wheelY))
    }
}

/** L'habitacle : pare-brise penché, vitre de portière, le chauffeur et son phare. */
private fun DrawScope.drawCabin(
    g: BoardGeometry,
    trunk: Int,
    roofTop: Float,
    bottom: Float,
) {
    if (trunk == 0) return
    val c = g.cell
    val left = g.gridLeft
    val cabinRight = left + trunk * c
    val glassTop = roofTop + c * 0.45f
    val glassBottom = (roofTop + bottom) / 2 + c * 0.1f
    val glass =
        Path().apply {
            moveTo(left + c * 0.15f, glassBottom)
            lineTo(left + c * 0.6f, glassTop)
            lineTo(cabinRight - c * 0.2f, glassTop)
            lineTo(cabinRight - c * 0.2f, glassBottom)
            close()
        }
    drawPath(glass, BagColors.Glass)
    // Le chauffeur : silhouette de Tonton Bouc, cornes et casquette, derrière la vitre.
    val head = Offset(cabinRight - c * 0.75f, glassBottom - c * 0.32f)
    val r = c * 0.24f
    drawLine(BagColors.InkSoft, head + Offset(-r * 0.5f, -r * 0.6f), head + Offset(-r * 1.3f, -r * 1.6f), c * 0.07f, StrokeCap.Round)
    drawLine(BagColors.InkSoft, head + Offset(r * 0.5f, -r * 0.6f), head + Offset(r * 1.3f, -r * 1.6f), c * 0.07f, StrokeCap.Round)
    drawCircle(BagColors.InkSoft, r, head)
    drawRoundRect(BagColors.Ink, head + Offset(-r * 1.05f, -r * 1.05f), Size(r * 2.1f, r * 0.7f), CornerRadius(r * 0.3f))
    // Reflets du pare-brise.
    drawLine(
        BagColors.White.copy(alpha = 0.45f),
        Offset(left + c * 0.55f, glassBottom - c * 0.1f),
        Offset(
            left + c * 0.85f,
            glassTop + c * 0.15f,
        ),
        c * 0.06f,
        StrokeCap.Round,
    )
    drawPath(glass, BagColors.CarDark, style = Stroke(c * 0.06f))
    // Portière et poignée.
    drawLine(BagColors.CarDark, Offset(cabinRight - c * 0.1f, glassTop), Offset(cabinRight - c * 0.1f, bottom - c * 0.1f), c * 0.04f)
    drawRoundRect(
        BagColors.CarDark,
        Offset(cabinRight - c * 0.55f, glassBottom + c * 0.25f),
        Size(c * 0.3f, c * 0.08f),
        CornerRadius(c * 0.04f),
    )
    // Phare.
    drawCircle(BagColors.Sun, c * 0.13f, Offset(left - c * 0.05f, bottom - c * 0.35f))
    drawCircle(BagColors.SunDeep, c * 0.13f, Offset(left - c * 0.05f, bottom - c * 0.35f), style = Stroke(c * 0.03f))
}

/** Le coffre ouvert en coupe : fond sombre, cases marquées, fenêtres vitrées à reflets. */
private fun DrawScope.drawTrunk(
    g: BoardGeometry,
    board: Board,
) {
    val c = g.cell
    for (y in 0 until board.height) {
        for (x in 0 until board.width) {
            if (board.zone(x, y) != Zone.COFFRE) continue
            val box = g.cellBox(x, y)
            val at = Offset(box.left, box.top)
            drawRect(BagColors.Hold, at, Size(c, c))
            if (board.isWindow(x, y)) {
                // Fenêtre : vitre claire et deux reflets obliques, pour qu'on la reconnaisse sans la couleur.
                drawRoundRect(BagColors.Glass, at + Offset(c * 0.08f, c * 0.08f), Size(c * 0.84f, c * 0.84f), CornerRadius(c * 0.12f))
                drawLine(
                    BagColors.White.copy(alpha = 0.7f),
                    at + Offset(c * 0.22f, c * 0.62f),
                    at + Offset(c * 0.5f, c * 0.22f),
                    c * 0.06f,
                    StrokeCap.Round,
                )
                drawLine(
                    BagColors.White.copy(alpha = 0.7f),
                    at + Offset(c * 0.42f, c * 0.74f),
                    at + Offset(c * 0.74f, c * 0.3f),
                    c * 0.06f,
                    StrokeCap.Round,
                )
            }
            drawRect(BagColors.HoldLine, at, Size(c, c), style = Stroke(c * 0.025f))
        }
    }
    // Plancher : une latte claire sous les cases posées au fond.
    for (x in 0 until board.width) {
        for (y in 0 until board.height) {
            if (!board.isFloor(x, y)) continue
            val box = g.cellBox(x, y)
            drawRect(BagColors.CarDark, Offset(box.left, box.bottom - c * 0.05f), Size(c, c * 0.08f))
        }
    }
}

/** La galerie du toit : un plateau à barreaux, cases en pointillé. */
private fun DrawScope.drawRack(
    g: BoardGeometry,
    board: Board,
    roofTop: Float,
) {
    val c = g.cell
    val racked = (0 until board.width).filter { x -> (0 until board.roofRow).any { board.zone(x, it) == Zone.GALERIE } }
    if (racked.isEmpty()) return
    val from = g.gridLeft + racked.first() * c
    val to = g.gridLeft + (racked.last() + 1) * c
    val top = g.gridTop + (0 until board.roofRow).first { y -> racked.any { board.zone(it, y) == Zone.GALERIE } } * c
    val dash = PathEffect.dashPathEffect(floatArrayOf(c * 0.12f, c * 0.1f))
    for (y in 0 until board.roofRow) {
        for (x in racked) {
            if (board.zone(x, y) != Zone.GALERIE) continue
            val box = g.cellBox(x, y)
            drawRoundRect(
                BagColors.Paper.copy(alpha = 0.6f),
                Offset(box.left + c * 0.06f, box.top + c * 0.06f),
                Size(c * 0.88f, c * 0.88f),
                CornerRadius(c * 0.1f),
            )
            drawRoundRect(
                BagColors.Line,
                Offset(box.left + c * 0.06f, box.top + c * 0.06f),
                Size(c * 0.88f, c * 0.88f),
                CornerRadius(c * 0.1f),
                style = Stroke(c * 0.03f, pathEffect = dash),
            )
        }
    }
    // Plateau, montants et rambarde.
    val floor = roofTop + c * 0.02f
    drawRoundRect(
        BagColors.Rack,
        Offset(from - c * 0.1f, floor - c * 0.06f),
        Size(to - from + c * 0.2f, c * 0.14f),
        CornerRadius(c * 0.07f),
    )
    for (x in listOf(from - c * 0.05f, to + c * 0.05f)) {
        drawLine(BagColors.Rack, Offset(x, floor), Offset(x, top + c * 0.55f), c * 0.08f, StrokeCap.Round)
    }
    drawLine(
        BagColors.Rack,
        Offset(from - c * 0.05f, top + c * 0.55f),
        Offset(from + c * 0.2f, top + c * 0.55f),
        c * 0.06f,
        StrokeCap.Round,
    )
    drawLine(BagColors.Rack, Offset(to + c * 0.05f, top + c * 0.55f), Offset(to - c * 0.2f, top + c * 0.55f), c * 0.06f, StrokeCap.Round)
    // Pieds de galerie posés sur le toit.
    drawLine(BagColors.Rack, Offset(from + c * 0.3f, floor), Offset(from + c * 0.3f, roofTop + c * 0.2f), c * 0.06f)
    drawLine(BagColors.Rack, Offset(to - c * 0.3f, floor), Offset(to - c * 0.3f, roofTop + c * 0.2f), c * 0.06f)
}

/** Le hayon qui descend sur le coffre à la victoire ([progress] de 0 à 1). */
fun DrawScope.drawTailgate(
    g: BoardGeometry,
    board: Board,
    progress: Float,
) {
    if (progress <= 0f) return
    val c = g.cell
    val trunk = trunkColumn(board)
    val first = (0 until board.height).firstOrNull { y -> (trunk until board.width).any { board.zone(it, y) == Zone.COFFRE } } ?: return
    val left = g.gridLeft + trunk * c
    val top = g.gridTop + first * c
    val width = (board.width - trunk) * c
    val height = (board.height - first) * c * progress
    drawRoundRect(
        BagColors.CarDark,
        Offset(left - c * 0.04f, top - c * 0.04f),
        Size(width + c * 0.08f, height + c * 0.08f),
        CornerRadius(c * 0.16f),
    )
    drawRoundRect(BagColors.Car, Offset(left, top), Size(width, height), CornerRadius(c * 0.14f))
    if (progress >= 1f) {
        drawRect(BagColors.Stripe, Offset(left, top + height * 0.55f), Size(width, c * 0.16f))
        drawRoundRect(
            BagColors.CarDark,
            Offset(left + width / 2 - c * 0.25f, top + height * 0.3f),
            Size(c * 0.5f, c * 0.1f),
            CornerRadius(c * 0.05f),
        )
    }
}

private const val BODY_OUT = 0.12f
private const val WHEEL = 0.42f
