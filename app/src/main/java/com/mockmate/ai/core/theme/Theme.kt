package com.mockmate.ai.core.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = LimePrimary,
    onPrimary = DarkCharcoal,
    primaryContainer = LimeSoft,
    onPrimaryContainer = DarkCharcoal,
    secondary = PastelPurple,
    onSecondary = DarkCharcoal,
    secondaryContainer = PastelBlue,
    onSecondaryContainer = DarkCharcoal,
    tertiary = PastelOrange,
    onTertiary = DarkCharcoal,
    background = BackgroundCream,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = BorderLight,
    error = SemanticError,
    onError = SurfaceWhite
)

private val DarkInterviewColorScheme = darkColorScheme(
    primary = LimePrimary,
    onPrimary = DarkCharcoal,
    primaryContainer = DarkCard,
    onPrimaryContainer = LimePrimary,
    secondary = PastelPurple,
    onSecondary = DarkCharcoal,
    tertiary = PastelOrange,
    onTertiary = DarkCharcoal,
    background = DarkCharcoal,
    onBackground = SurfaceWhite,
    surface = DarkSurface,
    onSurface = SurfaceWhite,
    surfaceVariant = DarkCard,
    onSurfaceVariant = Color(0xFFB8B8B3),
    outline = DarkBorder,
    error = SemanticError,
    onError = SurfaceWhite
)

@Composable
fun MockMateTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkInterviewColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MockMateTypography,
        shapes = MockMateShapes,
        content = content
    )
}
