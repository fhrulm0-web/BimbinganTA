package com.bimbinganta.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalBimbinganColors = staticCompositionLocalOf { LightSemanticColors }

object BimbinganThemeTokens {
    val colors: BimbinganSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBimbinganColors.current

    val spacing: BimbinganSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalBimbinganSpacing.current
}

@Composable
fun BimbinganTaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) DarkBimbinganColorScheme else LightBimbinganColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalBimbinganColors provides semanticColors,
        LocalBimbinganSpacing provides BimbinganSpacing(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BimbinganTypography,
            shapes = BimbinganShapes,
            content = content,
        )
    }
}
