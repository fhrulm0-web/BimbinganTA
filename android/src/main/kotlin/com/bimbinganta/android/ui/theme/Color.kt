package com.bimbinganta.android.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Scheme — Scholarly Paper
val PaperCream = Color(0xFFFAF9F6)
val CardWhite = Color(0xFFFFFFFF)
val WarmSand = Color(0xFFF2EFE9)
val SoftLinen = Color(0xFFEAE5DC)

val OxfordNavy = Color(0xFF1E2B58)
val OnOxfordNavy = Color(0xFFFFFFFF)
val OxfordNavyContainer = Color(0xFFE3E8F6)
val OnOxfordNavyContainer = Color(0xFF121A3A)

val SlateInk = Color(0xFF475569)
val SlateInkContainer = Color(0xFFE6EAEF)
val OnSlateInkContainer = Color(0xFF1E293B)

val ForestEmerald = Color(0xFF047857)
val ForestEmeraldContainer = Color(0xFFD1FAE5)
val OnForestEmeraldContainer = Color(0xFF064E3B)

val WarmAmber = Color(0xFFB45309)
val WarmAmberContainer = Color(0xFFFEF3C7)
val OnWarmAmberContainer = Color(0xFF78350F)

val CrimsonRose = Color(0xFFBE123C)
val CrimsonRoseContainer = Color(0xFFFFE4E6)
val OnCrimsonRoseContainer = Color(0xFF881337)

val CobaltSky = Color(0xFF0369A1)
val CobaltSkyContainer = Color(0xFFE0F2FE)
val OnCobaltSkyContainer = Color(0xFF0C4A6E)

val InkCharcoal = Color(0xFF141824)
val InkMuted = Color(0xFF525B6C)
val HairlineOutline = Color(0xFFD6D0C4)
val HairlineSubtle = Color(0xFFE6E1D6)

// Dark Scheme — Night Study
val NightInkBackground = Color(0xFF0F1420)
val NightInkSurface = Color(0xFF171E2E)
val NightInkSurfaceLow = Color(0xFF1A2234)
val NightInkSurfaceHigh = Color(0xFF222B3F)

val NightPrimary = Color(0xFFB8C7F4)
val NightOnPrimary = Color(0xFF121B3D)
val NightPrimaryContainer = Color(0xFF27376B)
val NightOnPrimaryContainer = Color(0xFFE3E8F6)

val NightSecondary = Color(0xFFCBD5E1)
val NightOnSecondary = Color(0xFF0F172A)
val NightSecondaryContainer = Color(0xFF283247)
val NightOnSecondaryContainer = Color(0xFFE2E8F0)

val NightTertiary = Color(0xFF6EE7B7)
val NightOnTertiary = Color(0xFF064E3B)
val NightTertiaryContainer = Color(0xFF065F46)
val NightOnTertiaryContainer = Color(0xFFD1FAE5)

val NightWarning = Color(0xFFFBBF24)
val NightWarningContainer = Color(0xFF452708)
val NightOnWarningContainer = Color(0xFFFDE68A)

val NightInfo = Color(0xFF38BDF8)
val NightInfoContainer = Color(0xFF0C4A6E)
val NightOnInfoContainer = Color(0xFFE0F2FE)

val NightError = Color(0xFFFDA4AF)
val NightOnError = Color(0xFF881337)
val NightErrorContainer = Color(0xFF9F1239)
val NightOnErrorContainer = Color(0xFFFFE4E6)

val NightTextPrimary = Color(0xFFF1EFEA)
val NightTextMuted = Color(0xFFC2CAD8)
val NightOutline = Color(0xFF3B465E)
val NightOutlineSubtle = Color(0xFF2A3347)

@Immutable
data class BimbinganSemanticColors(
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val tonalSurface: Color,
    val tonalSurfaceHigh: Color,
)

val LightSemanticColors = BimbinganSemanticColors(
    warning = WarmAmber,
    warningContainer = WarmAmberContainer,
    onWarningContainer = OnWarmAmberContainer,
    info = CobaltSky,
    infoContainer = CobaltSkyContainer,
    onInfoContainer = OnCobaltSkyContainer,
    success = ForestEmerald,
    successContainer = ForestEmeraldContainer,
    onSuccessContainer = OnForestEmeraldContainer,
    tonalSurface = WarmSand,
    tonalSurfaceHigh = SoftLinen,
)

val DarkSemanticColors = BimbinganSemanticColors(
    warning = NightWarning,
    warningContainer = NightWarningContainer,
    onWarningContainer = NightOnWarningContainer,
    info = NightInfo,
    infoContainer = NightInfoContainer,
    onInfoContainer = NightOnInfoContainer,
    success = NightTertiary,
    successContainer = NightTertiaryContainer,
    onSuccessContainer = NightOnTertiaryContainer,
    tonalSurface = NightInkSurfaceLow,
    tonalSurfaceHigh = NightInkSurfaceHigh,
)

val LightBimbinganColorScheme = lightColorScheme(
    primary = OxfordNavy,
    onPrimary = OnOxfordNavy,
    primaryContainer = OxfordNavyContainer,
    onPrimaryContainer = OnOxfordNavyContainer,
    secondary = SlateInk,
    onSecondary = Color.White,
    secondaryContainer = SlateInkContainer,
    onSecondaryContainer = OnSlateInkContainer,
    tertiary = ForestEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ForestEmeraldContainer,
    onTertiaryContainer = OnForestEmeraldContainer,
    error = CrimsonRose,
    onError = Color.White,
    errorContainer = CrimsonRoseContainer,
    onErrorContainer = OnCrimsonRoseContainer,
    background = PaperCream,
    onBackground = InkCharcoal,
    surface = CardWhite,
    onSurface = InkCharcoal,
    surfaceVariant = WarmSand,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = WarmSand,
    surfaceContainerHigh = SoftLinen,
    outline = HairlineOutline,
    outlineVariant = HairlineSubtle,
)

val DarkBimbinganColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    onSecondary = NightOnSecondary,
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = NightOnSecondaryContainer,
    tertiary = NightTertiary,
    onTertiary = NightOnTertiary,
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = NightOnTertiaryContainer,
    error = NightError,
    onError = NightOnError,
    errorContainer = NightErrorContainer,
    onErrorContainer = NightOnErrorContainer,
    background = NightInkBackground,
    onBackground = NightTextPrimary,
    surface = NightInkSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightInkSurfaceHigh,
    onSurfaceVariant = NightTextMuted,
    surfaceContainerLow = NightInkSurfaceLow,
    surfaceContainerHigh = NightInkSurfaceHigh,
    outline = NightOutline,
    outlineVariant = NightOutlineSubtle,
)
