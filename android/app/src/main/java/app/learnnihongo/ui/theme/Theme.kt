package app.learnnihongo.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** Material 3 is only the base layer; components read the tokens in this package. Light design only. */
@Composable
fun LearnNihongoTheme(reducedMotion: Boolean = systemReducedMotion(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.Cta,
            onPrimary = Palette.White,
            secondary = Palette.DeepGreen,
            background = Palette.GroundToday,
            onBackground = Palette.Ink,
            surface = Palette.White,
            onSurface = Palette.Ink,
            error = Palette.Wrong,
        ),
        typography = Typography(bodyLarge = Type.body, bodyMedium = Type.body, bodySmall = Type.small),
    ) {
        CompositionLocalProvider(
            LocalReducedMotion provides reducedMotion,
            LocalContentColor provides Palette.Ink,
            LocalTextStyle provides Type.body,
            content = content,
        )
    }
}
