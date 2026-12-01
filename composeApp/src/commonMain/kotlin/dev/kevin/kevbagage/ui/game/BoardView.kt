package dev.kevin.kevbagage.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.model.Zone
import dev.kevin.kevbagage.domain.session.Hint
import dev.kevin.kevbagage.game.GameEvent
import dev.kevin.kevbagage.game.GameUiState
import dev.kevin.kevbagage.game.Overlay
import dev.kevin.kevbagage.game.Pointer
import dev.kevin.kevbagage.resources.Res
import dev.kevin.kevbagage.resources.cell_coffre
import dev.kevin.kevbagage.resources.cell_free
import dev.kevin.kevbagage.resources.cell_galerie
import dev.kevin.kevbagage.resources.cell_label
import dev.kevin.kevbagage.resources.cell_taken
import dev.kevin.kevbagage.resources.cell_window
import dev.kevin.kevbagage.resources.piece_advised
import dev.kevin.kevbagage.resources.piece_selected
import dev.kevin.kevbagage.resources.piece_waiting
import dev.kevin.kevbagage.scene.BoardGeometry
import dev.kevin.kevbagage.scene.BoardScene
import dev.kevin.kevbagage.ui.components.BagIcons
import dev.kevin.kevbagage.ui.components.LocalAnimated
import dev.kevin.kevbagage.ui.components.pulse
import dev.kevin.kevbagage.ui.text.label
import dev.kevin.kevbagage.ui.text.pieceLabel
import dev.kevin.kevbagage.ui.theme.BagColors
import dev.kevin.kevbagage.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Le plateau : le taxi en haut, toujours au même endroit, et le trottoir dessous. Il ne redessine en
 * continu que pendant une animation ou un glisser ; au repos, il ne coûte rien. On joue de deux façons :
 * en faisant glisser un bagage (un fantôme montre la pose avant de lâcher), ou en touchant un bagage
 * puis une case. Chaque bagage du trottoir et chaque case est une cible lisible par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    game: GameState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = game.level
    val animated = LocalAnimated.current
    var frame by remember { mutableLongStateOf(now()) }
    var drag by remember { mutableStateOf<Drag?>(null) }
    val guiding = state.pointAt != null || state.hint is Hint.Place || state.hint is Hint.Remove
    val beat by pulse(guiding, rest = 1f)
    LaunchedEffect(game, state.refusal?.stamp, state.rotations, state.overlay) {
        do {
            withFrameNanos { }
            val t = now()
            frame = t
        } while (scene.animating(t))
    }
    val handBeat by pulse(animated && state.pointAt != null, periodMs = SLIDE_MS)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), level)
            }
        val current by rememberUpdatedState(state)
        val currentGame by rememberUpdatedState(game)
        val geometry by rememberUpdatedState(g)
        val send by rememberUpdatedState(onEvent)
        val free = state.overlay == Overlay.None
        // Le geste de glisser se lit sur le parent des cibles : en passe initiale, il passe avant elles.
        Box(
            Modifier
                .fillMaxSize()
                .testTag("plateau")
                .boardGestures(
                    pick = { p -> if (current.overlay == Overlay.None) geometry.pick(p, currentGame, current.rotations) else null },
                    onStart = { d ->
                        drag = d
                        send(GameEvent.DragStarted(d.pieceId))
                    },
                    onMove = { p -> drag = drag?.copy(finger = p) },
                    onEnd = {
                        val d = drag
                        drag = null
                        if (d != null) {
                            val ghost = geometry.ghostOf(d, currentGame)
                            send(if (ghost != null) GameEvent.Dropped(d.pieceId, ghost.at) else GameEvent.DroppedOff(d.pieceId))
                        }
                    },
                    onCancel = { drag = null },
                ),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawBoard(g, state, game, scene, frame, BoardMarks(drag, beat, spotlight = state.pointAt != null && free))
            }
            if (free) Targets(g, state, game, onEvent)
            val pointer = state.pointAt
            if (pointer != null && free && drag == null) GuideHand(pointer, g, game, handBeat, animated)
        }
    }
}

/** La main du tutoriel : elle glisse du bagage à sa place, ou tapote le bagage s'il faut d'abord le tourner. */
@Composable
private fun GuideHand(
    pointer: Pointer,
    g: BoardGeometry,
    game: GameState,
    beat: Float,
    animated: Boolean,
) {
    val density = LocalDensity.current
    val slot = g.slotBox(pointer.pieceId).center
    val tap = pointer.rotateFirst
    val box = g.cellBox(pointer.at.x, pointer.at.y)
    val shape =
        game.level.pieces[pointer.pieceId]
            .shape
            .rotated(pointer.at.rot)
    val targetX = box.left + shape.width * g.cell / 2
    val targetY = box.top + shape.height * g.cell / 2
    val p = if (tap || !animated) 0f else BoardScene.easeOut(beat)
    val x = slot.x + (targetX - slot.x) * p
    val y = slot.y + (targetY - slot.y) * p
    val hand = with(density) { Dimens.hand.toPx() }
    Icon(
        BagIcons.Hand,
        contentDescription = null,
        tint = BagColors.Ink,
        modifier =
            Modifier
                .offset { IntOffset((x - hand * HAND_TIP_X).roundToInt(), (y - hand * HAND_TIP_Y).roundToInt()) }
                .size(Dimens.hand)
                .graphicsLayer {
                    val press = if (tap && animated) beat else 0f
                    scaleX = 1f - press * TAP_PRESS
                    scaleY = 1f - press * TAP_PRESS
                },
    )
}

/** Les cibles tactiles (et lisibles) : chaque case du taxi, chaque bagage qui attend sur le trottoir. */
@Composable
private fun Targets(
    g: BoardGeometry,
    state: GameUiState,
    game: GameState,
    onEvent: (GameEvent) -> Unit,
) {
    CellTargets(g, game, onEvent)
    game.level.pieces.forEach { piece ->
        if (!game.isPlaced(piece.id) && game.status == Status.PLAYING) PieceTarget(piece.id, g, state, game, onEvent)
    }
}

/** Une cible par case du taxi : toucher pose le bagage choisi, ou reprend celui qui l'occupe. */
@Composable
private fun CellTargets(
    g: BoardGeometry,
    game: GameState,
    onEvent: (GameEvent) -> Unit,
) {
    val density = LocalDensity.current
    val side = with(density) { g.cell.toDp() }
    val board = game.level.board
    val free = stringResource(Res.string.cell_free)
    val zones =
        mapOf(
            Zone.GALERIE to stringResource(Res.string.cell_galerie),
            Zone.COFFRE to stringResource(Res.string.cell_coffre),
        )
    val window = stringResource(Res.string.cell_window)
    val names = game.level.pieces.map { stringResource(it.kind.label) }
    board.cells.forEach { cell ->
        val zone = board.zone(cell.x, cell.y) ?: return@forEach
        val occupant = game.pieceAt(cell.x, cell.y)
        val where = if (board.isWindow(cell.x, cell.y)) window else zones.getValue(zone)
        val label = stringResource(Res.string.cell_label, cell.x + 1, cell.y + 1) + ", " + where
        val status = occupant?.let { stringResource(Res.string.cell_taken, names[it]) } ?: free
        val box = g.cellBox(cell.x, cell.y)
        Box(
            Modifier
                .offset { IntOffset(box.left.roundToInt(), box.top.roundToInt()) }
                .size(side)
                .testTag("case-${cell.x}-${cell.y}")
                .semantics {
                    contentDescription = label
                    stateDescription = status
                }.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    enabled = occupant != null || game.status == Status.PLAYING,
                ) { onEvent(GameEvent.CellTapped(cell.x, cell.y)) },
        )
    }
}

/** Cible d'un bagage du trottoir : sa case fixe. Toucher le choisit, toucher encore le tourne. */
@Composable
private fun PieceTarget(
    id: Int,
    g: BoardGeometry,
    state: GameUiState,
    game: GameState,
    onEvent: (GameEvent) -> Unit,
) {
    val density = LocalDensity.current
    val slot = g.slotBox(id)
    val label = pieceLabel(game.level.pieces[id])
    val advised = (state.hint as? Hint.Place)?.pieceId == id || state.pointAt?.pieceId == id
    val status =
        stringResource(
            when {
                state.selected == id -> Res.string.piece_selected
                advised -> Res.string.piece_advised
                else -> Res.string.piece_waiting
            },
        )
    Box(
        Modifier
            .offset { IntOffset(slot.left.roundToInt(), slot.top.roundToInt()) }
            .size(with(density) { slot.width.toDp() }, with(density) { slot.height.toDp() })
            .testTag("piece-$id")
            .semantics {
                contentDescription = label
                stateDescription = status
            }.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
            ) { onEvent(GameEvent.TrayTapped(id)) },
    )
}

private const val SLIDE_MS = 1100
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
private const val TAP_PRESS = 0.15f
