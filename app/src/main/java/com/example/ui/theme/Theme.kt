package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class IntelSemanticColors(
    val live: Color,
    val liveContainer: Color,
    val verified: Color,
    val verifiedContainer: Color,
    val sample: Color,
    val sampleContainer: Color,
    val ai: Color,
    val aiContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

private val DarkSemantic = IntelSemanticColors(
    live = EmeraldVerified,
    liveContainer = EmeraldContainerDark,
    verified = CyanPrimaryDark,
    verifiedContainer = CyanContainerDark,
    sample = AmberCaution,
    sampleContainer = AmberContainerDark,
    ai = VioletAi,
    aiContainer = VioletContainerDark,
    danger = RoseError,
    dangerContainer = RoseContainerDark,
    cardBorder = SlateBorder,
    subtleSurface = SlateElevated
)

private val LightSemantic = IntelSemanticColors(
    live = EmeraldLight,
    liveContainer = EmeraldContainerLight,
    verified = CyanPrimaryLight,
    verifiedContainer = CyanContainerLight,
    sample = AmberLight,
    sampleContainer = AmberContainerLight,
    ai = VioletLight,
    aiContainer = VioletContainerLight,
    danger = RoseLight,
    dangerContainer = RoseContainerLight,
    cardBorder = LightBorder,
    subtleSurface = CoolGrayElevated
)

val LocalIntelColors = staticCompositionLocalOf { DarkSemantic }

private val DarkColorScheme = darkColorScheme(
    primary = CyanPrimaryDark,
    onPrimary = ObsidianCanvas,
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = EmeraldVerified,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = VioletAi,
    onTertiary = Color(0xFF1E103B),
    tertiaryContainer = VioletContainerDark,
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = ObsidianCanvas,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    outlineVariant = Color(0xFF1E293B),
    error = RoseError,
    onError = Color(0xFF450A0A),
    errorContainer = RoseContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val LightColorScheme = lightColorScheme(
    primary = CyanPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CyanContainerLight,
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = EmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = VioletLight,
    onTertiary = Color.White,
    tertiaryContainer = VioletContainerLight,
    onTertiaryContainer = Color(0xFF4C1D95),
    background = AlabasterCanvas,
    onBackground = InkPrimary,
    surface = PureWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = CoolGrayVariant,
    onSurfaceVariant = InkSecondary,
    outline = LightBorder,
    outlineVariant = CoolGrayElevated,
    error = RoseLight,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PhdIntelTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemantic else LightSemantic
    CompositionLocalProvider(LocalIntelColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
