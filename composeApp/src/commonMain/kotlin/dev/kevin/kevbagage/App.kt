package dev.kevin.kevbagage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.kevin.kevbagage.presentation.AppConfig
import dev.kevin.kevbagage.presentation.AppController
import dev.kevin.kevbagage.presentation.navigation.AppNavigator
import dev.kevin.kevbagage.resources.Res
import dev.kevin.kevbagage.ui.components.LocalAnimated
import dev.kevin.kevbagage.ui.components.LocalUiFeedback
import dev.kevin.kevbagage.ui.navigation.AppNavHost
import dev.kevin.kevbagage.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevbagage.ui.theme.GareTheme
import dev.kevin.kit.ui.PlatformServices
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    config: AppConfig = koinInject(),
) {
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    GareTheme {
        CompositionLocalProvider(
            LocalUiFeedback provides controller::uiTap,
            LocalEdgeSwipeBack provides services.edgeSwipeBack,
            LocalAnimated provides !config.fast,
        ) {
            AppNavHost(navigator)
        }
    }
}
