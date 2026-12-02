package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PenCraftLightColors = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = Color(0xFF0F296D),
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = EmeraldMastery,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFF064E3B),
    background = GlassCanvasLight,
    onBackground = InkDark,
    surface = GlassSurfaceLight,
    onSurface = InkDark,
    surfaceVariant = GlassSurfaceVariantLight,
    onSurfaceVariant = InkMuted,
    outline = GlassBorderLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = CoralError,
    onError = Color.White
)

private val PenCraftDarkColors = darkColorScheme(
    primary = SapphireGlow,
    onPrimary = NightObsidian,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = IvoryText,
    secondary = IndigoGlow,
    onSecondary = NightObsidian,
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = EmeraldGlow,
    onTertiary = NightObsidian,
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = EmeraldGlow,
    background = NightObsidian,
    onBackground = IvoryText,
    surface = NightGlassCard,
    onSurface = IvoryText,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    outline = GlassBorderDark,
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFFCA5A5),
    onError = NightObsidian
)

private val HighContrastLightColors = lightColorScheme(
    primary = Color(0xFF0A2463),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC7DCFF),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF7C2D12),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFF064E3B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFA7F3D0),
    onTertiaryContainer = Color(0xFF000000),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF0F172A),
    outline = Color(0xFF334155),
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val HighContrastDarkColors = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFDE047),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF422006),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF022C22),
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0A0F1C),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFFFFFFF),
    outline = Color(0xFF94A3B8),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF000000)
)

private val KidsLightColors = lightColorScheme(
    primary = KidsSky,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBAE6FD),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = KidsSunny,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = KidsMint,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFA7F3D0),
    onTertiaryContainer = Color(0xFF064E3B),
    background = KidsCream,
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = KidsSkyBg,
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFBAE6FD),
    error = KidsCoral,
    onError = Color.White
)

private val PenCraftShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun PenCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useDyslexiaFont: Boolean = false,
    highContrast: Boolean = false,
    isKidsMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        isKidsMode && !darkTheme -> KidsLightColors
        highContrast && darkTheme -> HighContrastDarkColors
        highContrast -> HighContrastLightColors
        darkTheme -> PenCraftDarkColors
        else -> PenCraftLightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildPenCraftTypography(useDyslexiaFont),
        shapes = PenCraftShapes,
        content = content
    )
}
