package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class OperationalColors(
    val pending: Color,
    val pendingContainer: Color,
    val inProgress: Color,
    val inProgressContainer: Color,
    val completed: Color,
    val completedContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val high: Color,
    val highContainer: Color,
    val medium: Color,
    val mediumContainer: Color,
    val low: Color,
    val lowContainer: Color,
    val cardBorder: Color,
    val bannerScrimTop: Color,
    val bannerScrimBottom: Color,
)

private val DarkOperationalColors = OperationalColors(
    pending = AviationAmber,
    pendingContainer = AviationAmberContainer,
    inProgress = RadarCyan,
    inProgressContainer = RadarCyanDeep,
    completed = ClearEmerald,
    completedContainer = ClearEmeraldContainer,
    critical = SignalRed,
    criticalContainer = SignalRedContainer,
    high = AviationAmber,
    highContainer = AviationAmberContainer,
    medium = RadarCyan,
    mediumContainer = RadarCyanDeep,
    low = SlateLow,
    lowContainer = SlateLowContainer,
    cardBorder = RadarLineDark,
    bannerScrimTop = Color(0x990B1117),
    bannerScrimBottom = ObsidianCanvas,
)

private val LightOperationalColors = OperationalColors(
    pending = AmberLight,
    pendingContainer = AmberLightContainer,
    inProgress = SkyCobaltText,
    inProgressContainer = SkyCobaltContainer,
    completed = EmeraldLight,
    completedContainer = EmeraldLightContainer,
    critical = RedLight,
    criticalContainer = RedLightContainer,
    high = AmberLight,
    highContainer = AmberLightContainer,
    medium = SkyCobaltText,
    mediumContainer = SkyCobaltContainer,
    low = SlateLowLight,
    lowContainer = SlateLowLightContainer,
    cardBorder = RadarLineLight,
    bannerScrimTop = Color(0xB30B1117),
    bannerScrimBottom = Color(0xEA0B1117),
)

val LocalOperationalColors = staticCompositionLocalOf { DarkOperationalColors }

private val GhostLineDarkScheme = darkColorScheme(
    primary = RadarCyan,
    onPrimary = TextOnAccentDark,
    primaryContainer = RadarCyanDeep,
    onPrimaryContainer = RadarCyanSoft,
    secondary = AviationAmber,
    onSecondary = Color(0xFF281600),
    secondaryContainer = AviationAmberContainer,
    onSecondaryContainer = AviationAmberSoft,
    tertiary = ClearEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = ClearEmeraldContainer,
    onTertiaryContainer = ClearEmeraldSoft,
    error = SignalRed,
    onError = Color(0xFF310004),
    errorContainer = SignalRedContainer,
    onErrorContainer = SignalRedSoft,
    background = ObsidianCanvas,
    onBackground = TextPrimaryDark,
    surface = CockpitSlate,
    onSurface = TextPrimaryDark,
    surfaceVariant = CockpitElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = CockpitSlate,
    surfaceContainer = CockpitElevated,
    surfaceContainerHigh = CockpitHighest,
    surfaceContainerHighest = Color(0xFF2B3D54),
    outline = RadarLineDark,
    outlineVariant = Color(0xFF1D2A3A),
)

private val GhostLineLightScheme = lightColorScheme(
    primary = SkyCobalt,
    onPrimary = TextOnAccentLight,
    primaryContainer = SkyCobaltContainer,
    onPrimaryContainer = SkyCobaltText,
    secondary = AmberLight,
    onSecondary = TextOnAccentLight,
    secondaryContainer = AmberLightContainer,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = EmeraldLight,
    onTertiary = TextOnAccentLight,
    tertiaryContainer = EmeraldLightContainer,
    onTertiaryContainer = Color(0xFF022C22),
    error = RedLight,
    onError = TextOnAccentLight,
    errorContainer = RedLightContainer,
    onErrorContainer = Color(0xFF450A0A),
    background = CloudCanvas,
    onBackground = TextPrimaryLight,
    surface = FlightCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = FlightContainerLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = FlightCardLight,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = FlightContainerLight,
    surfaceContainerHigh = FlightHighestLight,
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = RadarLineLight,
    outlineVariant = Color(0xFFE2E8F0),
)

private val GhostLineShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val LocalCalmSpacing = staticCompositionLocalOf { false }

object GhostLineTheme {
    val opsColors: OperationalColors
        @Composable
        get() = LocalOperationalColors.current

    val calmSpacing: Boolean
        @Composable
        get() = LocalCalmSpacing.current
}

private fun scaleTypography(base: androidx.compose.material3.Typography, factor: Float) =
    base.copy(
        displaySmall = base.displaySmall.copy(fontSize = base.displaySmall.fontSize * factor, lineHeight = base.displaySmall.lineHeight * factor),
        headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * factor, lineHeight = base.headlineMedium.lineHeight * factor),
        titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * factor, lineHeight = base.titleLarge.lineHeight * factor),
        titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * factor, lineHeight = base.titleMedium.lineHeight * factor),
        titleSmall = base.titleSmall.copy(fontSize = base.titleSmall.fontSize * factor, lineHeight = base.titleSmall.lineHeight * factor),
        bodyLarge = base.bodyLarge.copy(fontSize = base.bodyLarge.fontSize * factor, lineHeight = base.bodyLarge.lineHeight * factor),
        bodyMedium = base.bodyMedium.copy(fontSize = base.bodyMedium.fontSize * factor, lineHeight = base.bodyMedium.lineHeight * factor),
        bodySmall = base.bodySmall.copy(fontSize = base.bodySmall.fontSize * factor, lineHeight = base.bodySmall.lineHeight * factor),
        labelLarge = base.labelLarge.copy(fontSize = base.labelLarge.fontSize * factor, lineHeight = base.labelLarge.lineHeight * factor),
        labelMedium = base.labelMedium.copy(fontSize = base.labelMedium.fontSize * factor, lineHeight = base.labelMedium.lineHeight * factor),
        labelSmall = base.labelSmall.copy(fontSize = base.labelSmall.fontSize * factor, lineHeight = base.labelSmall.lineHeight * factor),
    )

@Composable
fun GhostLineTheme(
    darkTheme: Boolean = true,
    readableTextScale: Boolean = false,
    calmSpacingMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GhostLineDarkScheme else GhostLineLightScheme
    val opsColors = if (darkTheme) DarkOperationalColors else LightOperationalColors
    val typography = if (readableTextScale) scaleTypography(GhostLineTypography, 1.12f) else GhostLineTypography

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalOperationalColors provides opsColors,
        LocalCalmSpacing provides calmSpacingMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = GhostLineShapes,
            content = content,
        )
    }
}
