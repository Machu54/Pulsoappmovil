package com.example.pulsoappmovil.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = PulsoDarkPrimary,
    onPrimary = Color(0xFF0F1A1B),
    primaryContainer = PulsoDarkPrimaryContainer,
    onPrimaryContainer = PulsoDarkTextPrimary,
    secondary = PulsoDarkSecondary,
    onSecondary = Color(0xFF0F1A1B),
    secondaryContainer = Color(0xFF1E3335),
    onSecondaryContainer = PulsoDarkTextPrimary,
    tertiary = PulsoSky,
    onTertiary = Color(0xFF0F1A1B),
    background = PulsoDarkBackground,
    onBackground = PulsoDarkTextPrimary,
    surface = PulsoDarkSurface,
    onSurface = PulsoDarkTextPrimary,
    surfaceVariant = PulsoDarkSurfaceVariant,
    onSurfaceVariant = PulsoDarkTextSecondary,
    outline = PulsoDarkBorder,
    outlineVariant = Color(0xFF1B2B2D),
    error = PulsoRedAlert,
    onError = Color.White,
    errorContainer = PulsoDarkRedSoft,
    onErrorContainer = Color(0xFFFFB4AB)
)

private val LightColorScheme = lightColorScheme(
    primary = PulsoBrandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EEEE),
    onPrimaryContainer = PulsoTextPrimary,
    secondary = PulsoBrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F4F2),
    onSecondaryContainer = PulsoTextPrimary,
    tertiary = PulsoSky,
    onTertiary = PulsoTextPrimary,
    background = PulsoBackground,
    onBackground = PulsoTextPrimary,
    surface = PulsoSurface,
    onSurface = PulsoTextPrimary,
    surfaceVariant = PulsoSurfaceVariant,
    onSurfaceVariant = PulsoTextSecondary,
    outline = PulsoBorder,
    outlineVariant = Color(0xFFEFF5F4),
    error = PulsoRedAlert,
    onError = Color.White,
    errorContainer = PulsoRedSoft,
    onErrorContainer = PulsoRedAlert
)

// Helper gradientes de marca Pulso (#2D6E73 -> #4A9C9C -> #A9D8A0)
val PulsoBrandGradient = Brush.horizontalGradient(
    colors = listOf(PulsoBrandPrimary, PulsoBrandSecondary, PulsoMint)
)

val PulsoHeaderGradient = Brush.verticalGradient(
    colors = listOf(PulsoBrandDark, PulsoBrandPrimary)
)

// Semantic status helpers basados en luminancia del fondo (soporta cambio en tiempo real Light/Dark)
val ColorScheme.okColor: Color
    get() = PulsoGreenHealth

val ColorScheme.warningColor: Color
    get() = PulsoAmberWarning

val ColorScheme.emergencyColor: Color
    get() = PulsoRedAlert

val ColorScheme.okContainer: Color
    get() = if (background.luminance() < 0.5f) PulsoDarkGreenSoft else PulsoGreenSoft

val ColorScheme.warningContainer: Color
    get() = if (background.luminance() < 0.5f) PulsoDarkAmberSoft else PulsoAmberSoft

val ColorScheme.emergencyContainer: Color
    get() = if (background.luminance() < 0.5f) PulsoDarkRedSoft else PulsoRedSoft

@Composable
fun PulsoappmovilTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // false para preservar identidad de marca
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
