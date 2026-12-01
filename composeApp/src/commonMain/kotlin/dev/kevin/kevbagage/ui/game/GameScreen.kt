package dev.kevin.kevbagage.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevbagage.game.GameEvent
import dev.kevin.kevbagage.game.GameMode
import dev.kevin.kevbagage.game.GameUiState
import dev.kevin.kevbagage.game.Overlay
import dev.kevin.kevbagage.presentation.game.GameViewModel
import dev.kevin.kevbagage.resources.Res
import dev.kevin.kevbagage.resources.loading
import dev.kevin.kevbagage.scene.BoardScene
import dev.kevin.kevbagage.ui.components.Mascot
import dev.kevin.kevbagage.ui.components.Mood
import dev.kevin.kevbagage.ui.components.ScreenBackground
import dev.kevin.kevbagage.ui.theme.BagTheme
import dev.kevin.kevbagage.ui.theme.Dimens
import dev.kevin.kevbagage.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    mode: GameMode,
    viewModel: GameViewModel = koinViewModel { parametersOf(mode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onBack() }
    GameScreenContent(state, viewModel.scene, viewModel::now, viewModel::onEvent, viewModel::starShown, viewModel::chestShown)
}

/**
 * L'écran de jeu. De haut en bas, toujours au même endroit : la barre du niveau, le bandeau de
 * conseil (hauteur fixe : le plateau ne bouge jamais), le taxi et son trottoir, puis les trois outils
 * sous le pouce.
 */
@Composable
fun GameScreenContent(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit = {},
    onChest: () -> Unit = {},
) {
    ScreenBackground(Modifier.testTag("ecran-partie")) {
        Column(Modifier.fillMaxSize()) {
            GameTopBar(state, onEvent)
            MessageStrip(state)
            val game = state.game
            if (game == null) {
                Loading(Modifier.weight(1f).fillMaxWidth())
            } else {
                BoardView(
                    state = state,
                    game = game,
                    scene = scene,
                    now = now,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            GameToolBar(state, onEvent)
        }
        when (val overlay = state.overlay) {
            Overlay.None -> Unit
            Overlay.Pause -> PauseSheet(onEvent)
            is Overlay.Won -> WinOverlay(overlay, state.mode, onEvent, onStar, onChest)
            is Overlay.Lost -> LostOverlay(overlay, state.game, state.canUndo, onEvent)
        }
    }
}

/** Pendant que le niveau se prépare (au-delà de la route, chargement du jour) : Tonton Bouc patiente. */
@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Column(
        modifier.testTag("chargement"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Mascot(Mood.HAPPY, Modifier.size(Dimens.mascotSmall))
        Text(stringResource(Res.string.loading), style = BagTheme.type.bodyStrong, modifier = Modifier.padding(Spacing.m))
    }
}
