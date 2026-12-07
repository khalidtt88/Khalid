package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SciCalcLightColorScheme =
  lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltSoft,
    onPrimaryContainer = CobaltPrimary,
    secondary = SciButtonText,
    onSecondary = Color.White,
    secondaryContainer = SciButtonBg,
    onSecondaryContainer = SciButtonText,
    tertiary = CoralAccent,
    onTertiary = Color.White,
    tertiaryContainer = CoralClearBg,
    onTertiaryContainer = CoralClearText,
    background = DaylightBackground,
    onBackground = InkPrimary,
    surface = DaylightSurface,
    onSurface = InkPrimary,
    surfaceVariant = SciButtonBg,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = DaylightSurfaceTint,
    surfaceContainer = DaylightBackground,
    surfaceContainerHigh = DaylightSurface,
    surfaceContainerHighest = UtilityButtonBg,
    outline = DaylightBorder,
    outlineVariant = CobaltSoftBorder,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorRed,
  )

@Composable
fun SciCalcTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SciCalcLightColorScheme,
    typography = SciCalcTypography,
    content = content,
  )
}
