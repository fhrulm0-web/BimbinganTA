package com.bimbinganta.android

import androidx.compose.ui.graphics.Color
import com.bimbinganta.android.ui.theme.BimbinganSpacing
import com.bimbinganta.android.ui.theme.DarkBimbinganColorScheme
import com.bimbinganta.android.ui.theme.DarkSemanticColors
import com.bimbinganta.android.ui.theme.LightBimbinganColorScheme
import com.bimbinganta.android.ui.theme.LightSemanticColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

class ThemeTokensTest {
    @Test
    fun `light and dark schemes satisfy WCAG AA 4_5 contrast for text pairs`() {
        val pairs = listOf(
            "light.onBackground/background" to
                (LightBimbinganColorScheme.onBackground to LightBimbinganColorScheme.background),
            "light.onSurface/surface" to
                (LightBimbinganColorScheme.onSurface to LightBimbinganColorScheme.surface),
            "light.onSurfaceVariant/surface" to
                (LightBimbinganColorScheme.onSurfaceVariant to LightBimbinganColorScheme.surface),
            "light.onPrimary/primary" to
                (LightBimbinganColorScheme.onPrimary to LightBimbinganColorScheme.primary),
            "light.onPrimaryContainer/primaryContainer" to
                (LightBimbinganColorScheme.onPrimaryContainer to LightBimbinganColorScheme.primaryContainer),
            "light.onWarningContainer/warningContainer" to
                (LightSemanticColors.onWarningContainer to LightSemanticColors.warningContainer),
            "light.onSuccessContainer/successContainer" to
                (LightSemanticColors.onSuccessContainer to LightSemanticColors.successContainer),
            "light.onInfoContainer/infoContainer" to
                (LightSemanticColors.onInfoContainer to LightSemanticColors.infoContainer),
            "dark.onBackground/background" to
                (DarkBimbinganColorScheme.onBackground to DarkBimbinganColorScheme.background),
            "dark.onSurface/surface" to
                (DarkBimbinganColorScheme.onSurface to DarkBimbinganColorScheme.surface),
            "dark.onSurfaceVariant/surface" to
                (DarkBimbinganColorScheme.onSurfaceVariant to DarkBimbinganColorScheme.surface),
            "dark.onPrimary/primary" to
                (DarkBimbinganColorScheme.onPrimary to DarkBimbinganColorScheme.primary),
            "dark.onPrimaryContainer/primaryContainer" to
                (DarkBimbinganColorScheme.onPrimaryContainer to DarkBimbinganColorScheme.primaryContainer),
            "dark.onWarningContainer/warningContainer" to
                (DarkSemanticColors.onWarningContainer to DarkSemanticColors.warningContainer),
            "dark.onSuccessContainer/successContainer" to
                (DarkSemanticColors.onSuccessContainer to DarkSemanticColors.successContainer),
            "dark.onInfoContainer/infoContainer" to
                (DarkSemanticColors.onInfoContainer to DarkSemanticColors.infoContainer),
        )

        pairs.forEach { (label, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue(ratio >= 4.5, "Expected contrast >= 4.5 for $label, got $ratio")
        }
    }

    @Test
    fun `spacing scale increases strictly`() {
        val spacing = BimbinganSpacing()
        assertTrue(
            spacing.xxs < spacing.xs &&
                spacing.xs < spacing.sm &&
                spacing.sm < spacing.md &&
                spacing.md < spacing.lg &&
                spacing.lg < spacing.xl &&
                spacing.xl < spacing.xxl,
        )
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }
}
