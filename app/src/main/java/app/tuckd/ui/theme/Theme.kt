package app.tuckd.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Primary40,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = PrimaryContainer80,
    onPrimaryContainer = PrimaryContainer40,
    secondary = Secondary40,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = SecondaryContainer80,
    onSecondaryContainer = SecondaryContainer40,
    tertiary = Tertiary40,
    onTertiary = androidx.compose.ui.graphics.Color.White,
    background = Background,
    onBackground = OnSurface,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    error = Error40,
    errorContainer = ErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = Primary80,
    onPrimary = PrimaryContainer40,
    primaryContainer = Primary40,
    onPrimaryContainer = PrimaryContainer80,
    secondary = Secondary80,
    onSecondary = SecondaryContainer40,
    background = androidx.compose.ui.graphics.Color(0xFF191C1B),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE0E3E1),
    surface = androidx.compose.ui.graphics.Color(0xFF191C1B),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE0E3E1)
)

@Composable
fun TuckdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
