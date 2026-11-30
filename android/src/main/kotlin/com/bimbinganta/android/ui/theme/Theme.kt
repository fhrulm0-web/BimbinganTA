package com.bimbinganta.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Scholarly Academic Palette: Indigo + Slate + Emerald
val AcademicIndigo = Color(0xFF312E81)
val AcademicIndigoBright = Color(0xFF4338CA)
val AcademicIndigoContainer = Color(0xFFE0E7FF)
val AcademicOnIndigoContainer = Color(0xFF1E1B4B)

val AcademicSlate = Color(0xFF334155)
val AcademicSlateMuted = Color(0xFF64748B)
val AcademicSlateContainer = Color(0xFFE2E8F0)
val AcademicOnSlateContainer = Color(0xFF0F172A)

val AcademicEmerald = Color(0xFF047857)
val AcademicEmeraldContainer = Color(0xFFD1FAE5)
val AcademicOnEmeraldContainer = Color(0xFF064E3B)

val AcademicAmber = Color(0xFFB45309)
val AcademicAmberContainer = Color(0xFFFEF3C7)
val AcademicOnAmberContainer = Color(0xFF78350F)

val AcademicRose = Color(0xFFBE123C)
val AcademicRoseContainer = Color(0xFFFFE4E6)
val AcademicOnRoseContainer = Color(0xFF881337)

val AcademicSky = Color(0xFF0369A1)
val AcademicSkyContainer = Color(0xFFE0F2FE)
val AcademicOnSkyContainer = Color(0xFF0C4A6E)

val PaperBackground = Color(0xFFF8FAFC)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceVariant = Color(0xFFF1F5F9)
val PaperOutline = Color(0xFFCBD5E1)
val PaperOutlineVariant = Color(0xFFE2E8F0)

private val LightColorScheme = lightColorScheme(
    primary = AcademicIndigo,
    onPrimary = Color.White,
    primaryContainer = AcademicIndigoContainer,
    onPrimaryContainer = AcademicOnIndigoContainer,
    secondary = AcademicSlate,
    onSecondary = Color.White,
    secondaryContainer = AcademicSlateContainer,
    onSecondaryContainer = AcademicOnSlateContainer,
    tertiary = AcademicEmerald,
    onTertiary = Color.White,
    tertiaryContainer = AcademicEmeraldContainer,
    onTertiaryContainer = AcademicOnEmeraldContainer,
    error = AcademicRose,
    onError = Color.White,
    errorContainer = AcademicRoseContainer,
    onErrorContainer = AcademicOnRoseContainer,
    background = PaperBackground,
    onBackground = Color(0xFF0F172A),
    surface = PaperSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFCBD5E1),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFF1F5F9),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF064E3B),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF881337),
    errorContainer = Color(0xFF9F1239),
    onErrorContainer = Color(0xFFFFE4E6),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF334155),
)

private val AcademicTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun BimbinganTaTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AcademicTypography,
        content = content,
    )
}
