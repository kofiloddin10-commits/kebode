package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KeyLinkDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F26),
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = Color(0xFF97F0FF),
    secondary = SignalIndigo,
    onSecondary = Color(0xFF101538),
    secondaryContainer = SignalIndigoContainer,
    onSecondaryContainer = Color(0xFFDCE0FF),
    tertiary = ConnectedGreen,
    onTertiary = Color(0xFF00210D),
    tertiaryContainer = ConnectedGreenContainer,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianTrackpad,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2D3849),
    outline = HairlineOutline,
    outlineVariant = SubtleOutline,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val KeyLinkLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF4FB),
    onPrimaryContainer = Color(0xFF002026),
    secondary = Color(0xFF4C5BD4),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E4FF),
    onSecondaryContainer = Color(0xFF101538),
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = Color(0xFFDC2626),
    onError = Color.White
)

val KeyLinkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KeyLinkTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KeyLinkDarkColorScheme else KeyLinkLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KeyLinkTypography,
        shapes = KeyLinkShapes,
        content = content
    )
}
