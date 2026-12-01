package dev.kevin.kevbagage.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.session.Hint
import dev.kevin.kevbagage.game.GameUiState
import dev.kevin.kevbagage.scene.BoardGeometry
import dev.kevin.kevbagage.scene.BoardScene
import dev.kevin.kevbagage.ui.theme.BagColors

/** Ce que le dessin d'une image doit savoir en plus de la scène. */
class BoardMarks(
    /** Bagage tenu au doigt, ou `null`. */
    val drag: Drag?,
    /** Battement de 0 à 1 pour ce qui attire l'œil (indice, tutoriel). */
    val beat: Float,
    /** Le tutoriel assombrit tout sauf le bagage à prendre et sa place. */
    val spotlight: Boolean,
)

/** Tout le plateau à l'instant [t] : le taxi, les bagages posés, le trottoir, les repères, le bagage tenu. */
fun DrawScope.drawBoard(
    g: BoardGeometry,
    state: GameUiState,
    game: GameState,
    scene: BoardScene,
    t: Long,
    marks: BoardMarks,
) {
    val level = game.level
    val dragged = marks.drag?.pieceId
    drawCar(g, level.board)
    level.pieces.forEach { piece ->
        val at = game.placed[piece.id] ?: return@forEach
        if (piece.id == dragged) return@forEach
        val shape = piece.shape.rotated(at.rot)
        val box = g.cellBox(at.x, at.y)
        val pivot = Offset(box.left + shape.width * g.cell / 2, box.top + shape.height * g.cell / 2)
        val shake = scene.shake(piece.id, t) * g.cell * SHAKE
        translate(shake, 0f) {
            scale(scene.pop(piece.id, t), pivot) { drawPiece(shape, piece.kind, Offset(box.left, box.top), g.cell) }
        }
    }
    drawTailgate(g, level.board, scene.closing(t))
    drawTray(g, state, game, scene, t, dragged)
    drawAdvice(g, state, game, marks)
    val drag = marks.drag ?: return
    g.ghostOf(drag, game)?.let { ghost ->
        val box = g.cellBox(ghost.at.x, ghost.at.y)
        drawGhost(
            level.pieces[drag.pieceId].shape.rotated(drag.rot),
            level.pieces[drag.pieceId].kind,
            Offset(box.left, box.top),
            g.cell,
            ghost.valid,
        )
    }
    val tl = g.dragTopLeft(drag, game)
    val piece = level.pieces[drag.pieceId]
    drawPiece(piece.shape.rotated(drag.rot), piece.kind, Offset(tl.x, tl.y), g.cell, DRAG_ALPHA)
}

/** Le trottoir : une case fixe par bagage. Le bagage choisi est cerclé de la couleur d'action et porte la flèche « tourner ». */
private fun DrawScope.drawTray(
    g: BoardGeometry,
    state: GameUiState,
    game: GameState,
    scene: BoardScene,
    t: Long,
    dragged: Int?,
) {
    game.level.pieces.forEach { piece ->
        val id = piece.id
        val slot = g.slotBox(id)
        val corner = CornerRadius(slot.width * 0.16f)
        val rot = state.rotations.getOrElse(id) { piece.startRot }
        val shape = piece.shape.rotated(rot)
        val m = g.trayCell(id, rot)
        val tl = g.trayTopLeft(id, rot)
        val away = game.isPlaced(id) || id == dragged
        if (away) {
            // Sa place reste marquée : le contour en pointillé du bagage parti.
            drawRoundRect(BagColors.CreamDeep, Offset(slot.left, slot.top), Size(slot.width, slot.height), corner)
            drawEdges(shape, Offset(tl.x, tl.y), m, BagColors.Line, dashed = true, width = m * 0.08f)
            return@forEach
        }
        val selected = state.selected == id
        val lift = if (selected) slot.height * LIFT else 0f
        drawRoundRect(BagColors.Shadow, Offset(slot.left, slot.top + slot.height * 0.04f), Size(slot.width, slot.height), corner)
        drawRoundRect(BagColors.Paper, Offset(slot.left, slot.top - lift), Size(slot.width, slot.height), corner)
        drawRoundRect(
            if (selected) BagColors.Action else BagColors.Line,
            Offset(slot.left, slot.top - lift),
            Size(slot.width, slot.height),
            corner,
            style = Stroke(slot.width * if (selected) 0.05f else 0.02f),
        )
        val center = Offset(slot.center.x, slot.center.y - lift)
        val shake = scene.shake(id, t) * m * SHAKE * 2
        translate(shake, -lift) {
            rotate(scene.turn(id, t), Offset(slot.center.x, slot.center.y)) {
                scale(scene.trayPop(id, t), Offset(slot.center.x, slot.center.y)) {
                    drawPiece(shape, piece.kind, Offset(tl.x, tl.y), m)
                }
            }
        }
        if (selected) drawTurnBadge(Offset(slot.right - slot.width * 0.12f, center.y - slot.height * 0.38f), slot.width * 0.11f)
    }
}

/** Pastille « touche encore pour tourner » : une flèche en arc. */
private fun DrawScope.drawTurnBadge(
    center: Offset,
    r: Float,
) {
    drawCircle(BagColors.Action, r, center)
    drawArc(
        BagColors.White,
        startAngle = -60f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.55f, center.y - r * 0.55f),
        size = Size(r * 1.1f, r * 1.1f),
        style = Stroke(r * 0.22f, cap = StrokeCap.Round),
    )
    drawLine(
        BagColors.White,
        Offset(center.x + r * 0.3f, center.y - r * 0.5f),
        Offset(center.x + r * 0.62f, center.y - r * 0.2f),
        r * 0.22f,
        StrokeCap.Round,
    )
}

/** Repères de l'indice et du tutoriel : la place conseillée et le bagage à prendre, cerclés de soleil. */
private fun DrawScope.drawAdvice(
    g: BoardGeometry,
    state: GameUiState,
    game: GameState,
    marks: BoardMarks,
) {
    val pointer = state.pointAt
    val hint = state.hint
    val target: Pair<Int, Placement>? =
        when {
            hint is Hint.Place -> hint.pieceId to hint.at
            pointer != null -> pointer.pieceId to pointer.at
            else -> null
        }
    if (marks.spotlight && target != null) {
        // Tutoriel : tout s'assombrit, sauf la place à remplir et le bagage à prendre.
        drawRect(BagColors.Scrim.copy(alpha = SPOT_DIM), Offset.Zero, size)
        val waiting = !game.isPlaced(target.first) && marks.drag?.pieceId != target.first
        if (waiting) {
            val slot = g.slotBox(target.first)
            drawRoundRect(BagColors.Paper, Offset(slot.left, slot.top), Size(slot.width, slot.height), CornerRadius(slot.width * 0.16f))
            val piece = game.level.pieces[target.first]
            val rot = state.rotations.getOrElse(target.first) { piece.startRot }
            val tl = g.trayTopLeft(target.first, rot)
            drawPiece(piece.shape.rotated(rot), piece.kind, Offset(tl.x, tl.y), g.trayCell(target.first, rot))
        }
    }
    val glow = BagColors.Sun.copy(alpha = GLOW_MIN + (1f - GLOW_MIN) * marks.beat)
    if (target != null) {
        val shape =
            game.level.pieces[target.first]
                .shape
                .rotated(target.second.rot)
        val box = g.cellBox(target.second.x, target.second.y)
        if (marks.spotlight) {
            // La place à remplir s'éclaire au milieu du voile.
            shape.cells.forEach { c ->
                drawRect(
                    BagColors.Sun.copy(alpha = TARGET_LIGHT),
                    Offset(box.left + c.x * g.cell, box.top + c.y * g.cell),
                    Size(g.cell, g.cell),
                )
            }
        }
        drawEdges(shape, Offset(box.left, box.top), g.cell, glow, dashed = false, width = g.cell * 0.1f)
        if (!game.isPlaced(target.first)) {
            val slot = g.slotBox(target.first)
            drawRoundRect(
                glow,
                Offset(slot.left, slot.top),
                Size(slot.width, slot.height),
                CornerRadius(slot.width * 0.16f),
                style =
                    Stroke(slot.width * 0.06f),
            )
        }
    }
    if (hint is Hint.Remove) {
        val at = game.placed[hint.pieceId] ?: return
        val shape =
            game.level.pieces[hint.pieceId]
                .shape
                .rotated(at.rot)
        val box = g.cellBox(at.x, at.y)
        // Le bagage à reprendre : contour soleil en tirets, qui bat.
        drawEdges(shape, Offset(box.left, box.top), g.cell, glow, dashed = true, width = g.cell * 0.12f)
    }
}

private const val SHAKE = 0.16f
private const val LIFT = 0.06f
private const val DRAG_ALPHA = 0.94f
private const val SPOT_DIM = 0.42f
private const val GLOW_MIN = 0.4f
private const val TARGET_LIGHT = 0.35f
