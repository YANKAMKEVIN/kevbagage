package dev.kevin.kevbagage.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, indigo pour agir ; Material 3 pour les composants système. */
@Composable
fun BagTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = BagColors.Action,
            onPrimary = BagColors.White,
            secondary = BagColors.Sun,
            onSecondary = BagColors.Ink,
            background = BagColors.Cream,
            onBackground = BagColors.Ink,
            surface = BagColors.Paper,
            onSurface = BagColors.Ink,
            surfaceVariant = BagColors.CreamDeep,
            onSurfaceVariant = BagColors.InkSoft,
            outline = BagColors.Line,
            error = BagColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalBagTypography provides bagTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `BagTheme.type.title`. */
object BagTheme {
    val type: BagTypography
        @Composable @ReadOnlyComposable
        get() = LocalBagTypography.current
}
