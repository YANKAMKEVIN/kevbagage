package dev.kevin.kevbagage.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Loss
import dev.kevin.kevbagage.game.GameEvent
import dev.kevin.kevbagage.game.Overlay
import dev.kevin.kevbagage.resources.Res
import dev.kevin.kevbagage.resources.lost_hole_text
import dev.kevin.kevbagage.resources.lost_hole_title
import dev.kevin.kevbagage.resources.lost_restart
import dev.kevin.kevbagage.resources.lost_room_text
import dev.kevin.kevbagage.resources.lost_room_title
import dev.kevin.kevbagage.resources.lost_undo
import dev.kevin.kevbagage.resources.pause_home
import dev.kevin.kevbagage.resources.pause_restart
import dev.kevin.kevbagage.resources.pause_resume
import dev.kevin.kevbagage.resources.pause_saved
import dev.kevin.kevbagage.resources.pause_title
import dev.kevin.kevbagage.ui.components.AppButton
import dev.kevin.kevbagage.ui.components.ButtonStyle
import dev.kevin.kevbagage.ui.components.Mascot
import dev.kevin.kevbagage.ui.components.Mood
import dev.kevin.kevbagage.ui.components.Panel
import dev.kevin.kevbagage.ui.text.label
import dev.kevin.kevbagage.ui.theme.BagColors
import dev.kevin.kevbagage.ui.theme.BagTheme
import dev.kevin.kevbagage.ui.theme.Dimens
import dev.kevin.kevbagage.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : le plateau reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(BagColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Pause : reprendre est le geste évident ; toucher à côté reprend aussi. */
@Composable
fun PauseSheet(onEvent: (GameEvent) -> Unit) {
    Scrim(Modifier.testTag("pause-fenetre"), onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) {
            Text(
                stringResource(Res.string.pause_title),
                style = BagTheme.type.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Text(
                stringResource(Res.string.pause_saved),
                style = BagTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
            )
            AppButton(
                stringResource(Res.string.pause_resume),
                { onEvent(GameEvent.ResumeClicked) },
                Modifier.fillMaxWidth().testTag("reprendre"),
                ButtonStyle.PRIMARY,
            )
            AppButton(
                stringResource(Res.string.pause_restart),
                { onEvent(GameEvent.RestartClicked) },
                Modifier.fillMaxWidth(),
                small = true,
            )
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.fillMaxWidth().testTag("accueil"),
                small = true,
            )
        }
    }
}

/**
 * Échec : court, expliqué, sans punition. Un toucher annule le dernier coup et remet en jeu ;
 * rien n'est perdu, il n'y a ni vies ni attente.
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    game: GameState?,
    canUndo: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    val loss = overlay.loss
    val title = if (loss is Loss.NoRoom) Res.string.lost_room_title else Res.string.lost_hole_title
    val text =
        if (loss is Loss.NoRoom && game != null) {
            stringResource(
                Res.string.lost_room_text,
                stringResource(
                    game.level.pieces[loss.pieceId]
                        .kind.label,
                ),
            )
        } else {
            stringResource(Res.string.lost_hole_text)
        }
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(Mood.SAD, Modifier.size(Dimens.mascotSmall))
            Panel(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(title),
                    style = BagTheme.type.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
                Text(
                    text,
                    style = BagTheme.type.body,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    if (canUndo) {
                        AppButton(
                            stringResource(Res.string.lost_undo),
                            { onEvent(GameEvent.UndoClicked) },
                            Modifier.fillMaxWidth().testTag("annuler-dernier"),
                            ButtonStyle.PRIMARY,
                        )
                    }
                    AppButton(
                        stringResource(Res.string.lost_restart),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        if (canUndo) ButtonStyle.SECONDARY else ButtonStyle.PRIMARY,
                    )
                }
            }
        }
    }
}
