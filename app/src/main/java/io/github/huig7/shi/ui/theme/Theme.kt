package io.github.huig7.shi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 首页、弹层与系统控件共享的明暗配色。 */
private val LightColors = lightColorScheme(
    primary = Pine,
    onPrimary = Color.White,
    primaryContainer = PineSoft,
    onPrimaryContainer = Color(0xFF00382D),
    inversePrimary = Color(0xFF98E0CD),
    secondary = Clay,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EAE0),
    onSecondaryContainer = Color(0xFF102F24),
    tertiary = Color(0xFFA94910),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF4E7CC),
    onTertiaryContainer = Color(0xFF402200),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFDFEBE4),
    onSurfaceVariant = InkMuted,
    surfaceTint = Pine,
    inverseSurface = Color(0xFF27342F),
    inverseOnSurface = Color(0xFFEBF3EE),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF6B7B73),
    outlineVariant = Hairline,
    scrim = Color.Black,
    surfaceBright = Paper,
    surfaceDim = Color(0xFFDAE4DE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEBF3EE),
    surfaceContainer = Color(0xFFE6EFE9),
    surfaceContainerHigh = Color(0xFFDFEBE4),
    surfaceContainerHighest = Color(0xFFD8E4DD),
)

private val DarkColors = darkColorScheme(
    primary = NightPine,
    onPrimary = Color(0xFF00372D),
    primaryContainer = Color(0xFF074F42),
    onPrimaryContainer = NightInk,
    inversePrimary = Pine,
    secondary = Color(0xFFB4CFC2),
    onSecondary = Color(0xFF14372C),
    secondaryContainer = Color(0xFF2D4C40),
    onSecondaryContainer = Color(0xFFD6EDDF),
    tertiary = Color(0xFFFFB875),
    onTertiary = Color(0xFF3A2F14),
    tertiaryContainer = Color(0xFF4A3E22),
    onTertiaryContainer = Color(0xFFF5E6BE),
    background = PaperDark,
    onBackground = NightInk,
    surface = PaperDark,
    onSurface = NightInk,
    surfaceVariant = NightSurface,
    onSurfaceVariant = NightMuted,
    surfaceTint = NightPine,
    inverseSurface = Color(0xFFE7EAE5),
    inverseOnSurface = Color(0xFF2A2E2A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF9399A9),
    outlineVariant = NightHairline,
    scrim = Color.Black,
    surfaceBright = Color(0xFF2A2F29),
    surfaceDim = Color(0xFF0E100E),
    surfaceContainerLowest = Color(0xFF19211E),
    surfaceContainerLow = Color(0xFF19211E),
    surfaceContainer = Color(0xFF202B26),
    surfaceContainerHigh = Color(0xFF27342F),
    surfaceContainerHighest = Color(0xFF313D37),
)

@Composable
fun TimeLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TimeLogTypography,
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                content = content,
            )
        },
    )
}
