package top.uxjl.echo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class UxjlTokens(
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgSubtle: Color,
    val borderHairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val green: Color,
    val greenSoft: Color,
    val amber: Color,
    val amberSoft: Color
)

val LightUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFFF8F7F4),
    bgSurface = Color(0xFFFFFFFF),
    bgSubtle = Color(0xFFF2F0EC),
    borderHairline = Color(0x1318181B),
    textPrimary = Color(0xFF18181B),
    textSecondary = Color(0xFF52525B),
    textMuted = Color(0xFF71717A),
    accent = Color(0xFF007AFF),
    accentSoft = Color(0x1A007AFF),
    green = Color(0xFF34C759),
    greenSoft = Color(0x1F34C759),
    amber = Color(0xFFFF9500),
    amberSoft = Color(0x1FFF9500)
)

val DarkUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFF0E0F11),
    bgSurface = Color(0xFF16181C),
    bgSubtle = Color(0xFF1E2026),
    borderHairline = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF4F4F5),
    textSecondary = Color(0xFFA1A1AA),
    textMuted = Color(0xFF71717A),
    accent = Color(0xFF0A84FF),
    accentSoft = Color(0x290A84FF),
    green = Color(0xFF30D158),
    greenSoft = Color(0x2930D158),
    amber = Color(0xFFFF9F0A),
    amberSoft = Color(0x29FF9F0A)
)

val LocalUxjlTokens = staticCompositionLocalOf { LightUxjlTokens }

@Composable
fun EchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkUxjlTokens else LightUxjlTokens
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accent,
            background = tokens.bgCanvas,
            surface = tokens.bgSurface,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            background = tokens.bgCanvas,
            surface = tokens.bgSurface,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    }

    CompositionLocalProvider(LocalUxjlTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
