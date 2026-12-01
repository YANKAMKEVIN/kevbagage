package dev.kevin.kevbagage.ui.game

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.scene.BoardGeometry
import dev.kevin.kevbagage.scene.Ghost
import dev.kevin.kevbagage.scene.Pt
import dev.kevin.kevbagage.scene.Snap

/** Un bagage tenu au doigt : lequel, sous quelle rotation, où on l'a saisi (fraction de sa boîte) et où est le doigt. */
data class Drag(
    val pieceId: Int,
    val rot: Int,
    val grab: Pt,
    val finger: Offset,
)

/** Coin haut-gauche (en pixels) du bagage tenu, à la taille du taxi. */
fun BoardGeometry.dragTopLeft(
    drag: Drag,
    game: GameState,
): Pt {
    val shape =
        game.level.pieces[drag.pieceId]
            .shape
            .rotated(drag.rot)
    return dragTopLeft(Pt(drag.finger.x, drag.finger.y), drag.grab, shape.width, shape.height)
}

/** Le fantôme du bagage tenu : où il tomberait si on le lâchait là, et s'il y tient ; `null` hors du taxi. */
fun BoardGeometry.ghostOf(
    drag: Drag,
    game: GameState,
): Ghost? {
    val at = toCells(dragTopLeft(drag, game))
    return Snap.ghost(game, drag.pieceId, drag.rot, at.x, at.y)
}

/**
 * Ce qu'un doigt posé en [p] attrape : un bagage du trottoir (partie en cours) ou un bagage déjà
 * posé dans le taxi (partie en cours ou bloquée, pour le déplacer). `null` ailleurs.
 */
fun BoardGeometry.pick(
    p: Offset,
    game: GameState,
    rotations: List<Int>,
): Drag? {
    val point = Pt(p.x, p.y)
    val fromTray = slotAt(point)?.takeIf { game.status == Status.PLAYING && !game.isPlaced(it) }
    val fromBoard = cellAt(point)?.takeIf { game.status != Status.WON }?.let { game.pieceAt(it.x, it.y) }
    return when {
        fromTray != null -> {
            val rot = rotations.getOrElse(fromTray) { 0 }
            val shape =
                game.level.pieces[fromTray]
                    .shape
                    .rotated(rot)
            val m = trayCell(fromTray, rot)
            Drag(fromTray, rot, grab(point, trayTopLeft(fromTray, rot), shape.width * m, shape.height * m), p)
        }
        fromBoard != null -> {
            val at = game.placed[fromBoard] ?: return null
            val shape =
                game.level.pieces[fromBoard]
                    .shape
                    .rotated(at.rot)
            val box = cellBox(at.x, at.y)
            Drag(fromBoard, at.rot, grab(point, Pt(box.left, box.top), shape.width * cell, shape.height * cell), p)
        }
        else -> null
    }
}

/**
 * Le glisser-déposer du plateau. Il écoute en passe initiale sans rien consommer tant que le doigt
 * n'a pas bougé : un simple toucher reste aux cibles (cases et bagages), qui le traitent. Dès que le
 * doigt glisse, le geste devient un déplacement et n'appartient plus qu'au plateau.
 */
fun Modifier.boardGestures(
    pick: (Offset) -> Drag?,
    onStart: (Drag) -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val picked = pick(down.position) ?: return@awaitEachGesture
            var dragging = false
            var ended = false
            try {
                while (!ended) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        if (dragging) {
                            change?.consume()
                            onEnd()
                        }
                        ended = true
                    } else {
                        if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            dragging = true
                            onStart(picked.copy(finger = change.position))
                        }
                        if (dragging) {
                            change.consume()
                            onMove(change.position)
                        }
                    }
                }
            } finally {
                if (dragging && !ended) onCancel()
            }
        }
    }
