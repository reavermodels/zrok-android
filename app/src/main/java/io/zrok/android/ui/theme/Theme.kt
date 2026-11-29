package io.zrok.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ZrokGreen = Color(0xFF3DDC84)
private val ZrokGreenDark = Color(0xFF188957)

private val DarkColors = darkColorScheme(
    primary = ZrokGreen,
    onPrimary = Color(0xFF04220F),
    primaryContainer = Color(0xFF0F3D26),
    onPrimaryContainer = Color(0xFFB8F2CE),
    secondary = Color(0xFF7ADBA9),
    onSecondary = Color(0xFF062012),
    background = Color(0xFF0E1512),
    onBackground = Color(0xFFE2EFE7),
    surface = Color(0xFF14201A),
    onSurface = Color(0xFFE2EFE7),
    surfaceVariant = Color(0xFF1E2B24),
    onSurfaceVariant = Color(0xFFA6BCAF),
    error = Color(0xFFFF8A80),
)

private val LightColors = lightColorScheme(
    primary = ZrokGreenDark,
    onPrimary = Color.White,
    secondary = Color(0xFF1E7A50),
    background = Color(0xFFF6FBF7),
    onBackground = Color(0xFF16211A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16211A),
)

/** zrok green on a deep forest dark surface; plain paper in light mode. */
@Composable
fun ZrokTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
