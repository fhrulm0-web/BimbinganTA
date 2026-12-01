package com.bimbinganta.android

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.bimbinganta.android.ui.components.compactLabel
import com.bimbinganta.android.ui.components.statusColorForApproval
import com.bimbinganta.android.ui.components.statusColorForPriority
import com.bimbinganta.android.ui.components.statusColorForRevision
import com.bimbinganta.android.ui.theme.BimbinganSemanticColors
import com.bimbinganta.android.ui.theme.BimbinganSpacing
import com.bimbinganta.android.ui.theme.DarkBimbinganColorScheme
import com.bimbinganta.android.ui.theme.DarkSemanticColors
import com.bimbinganta.android.ui.theme.LightBimbinganColorScheme
import com.bimbinganta.android.ui.theme.LightSemanticColors
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

class ThemeTokensTest {
    @Test
    fun `light and dark schemes satisfy WCAG AA 4_5 contrast for all text and semantic pairs`() {
        val pairs = buildThemePairs("light", LightBimbinganColorScheme, LightSemanticColors) +
            buildThemePairs("dark", DarkBimbinganColorScheme, DarkSemanticColors)

        pairs.forEach { (label, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue(ratio >= 4.5, "Expected contrast >= 4.5 for $label, got $ratio")
        }
    }

    @Test
    fun `status colors meet WCAG AA 4_5 text contrast on both background and surface`() {
        val themes = listOf(
            Triple("light", LightBimbinganColorScheme, LightSemanticColors),
            Triple("dark", DarkBimbinganColorScheme, DarkSemanticColors),
        )
        themes.forEach { (mode, scheme, semantic) ->
            ApprovalStatus.entries.forEach { status ->
                val fg = statusColorForApproval(status, scheme, semantic)
                assertTrue(
                    contrastRatio(fg, scheme.surface) >= 4.5,
                    "Expected $mode ApprovalStatus.$status text >= 4.5 on surface, got ${contrastRatio(fg, scheme.surface)}",
                )
                assertTrue(
                    contrastRatio(fg, scheme.background) >= 4.5,
                    "Expected $mode ApprovalStatus.$status text >= 4.5 on background, got ${contrastRatio(fg, scheme.background)}",
                )
            }
            RevisionPriority.entries.forEach { priority ->
                val dot = statusColorForPriority(priority, scheme, semantic)
                assertTrue(
                    contrastRatio(dot, scheme.surface) >= 3.0,
                    "Expected $mode RevisionPriority.$priority dot >= 3.0 on surface, got ${contrastRatio(dot, scheme.surface)}",
                )
            }
            RevisionStatus.entries.forEach { revStatus ->
                val dot = statusColorForRevision(revStatus, scheme, semantic)
                assertTrue(
                    contrastRatio(dot, scheme.surface) >= 3.0,
                    "Expected $mode RevisionStatus.$revStatus dot >= 3.0 on surface, got ${contrastRatio(dot, scheme.surface)}",
                )
            }
        }
    }

    @Test
    fun `approval compact labels stay concise for single-line mobile rows`() {
        ApprovalStatus.entries.forEach { status ->
            val compact = status.compactLabel()
            assertTrue(compact.isNotBlank() && compact.length <= 12, "Too long compact label: $compact")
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

    private fun buildThemePairs(
        prefix: String,
        scheme: ColorScheme,
        semantic: BimbinganSemanticColors,
    ): List<Pair<String, Pair<Color, Color>>> = listOf(
        "$prefix.onBackground/background" to (scheme.onBackground to scheme.background),
        "$prefix.onSurface/surface" to (scheme.onSurface to scheme.surface),
        "$prefix.onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
        "$prefix.onSurfaceVariant/tonalSurface" to (scheme.onSurfaceVariant to semantic.tonalSurface),
        "$prefix.onSurface/tonalSurface" to (scheme.onSurface to semantic.tonalSurface),
        "$prefix.onPrimary/primary" to (scheme.onPrimary to scheme.primary),
        "$prefix.onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
        "$prefix.onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
        "$prefix.onTertiaryContainer/tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
        "$prefix.onError/error" to (scheme.onError to scheme.error),
        "$prefix.onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
        "$prefix.onWarningContainer/warningContainer" to (semantic.onWarningContainer to semantic.warningContainer),
        "$prefix.onSuccessContainer/successContainer" to (semantic.onSuccessContainer to semantic.successContainer),
        "$prefix.onInfoContainer/infoContainer" to (semantic.onInfoContainer to semantic.infoContainer),
        "$prefix.success/tonalSurface" to (semantic.success to semantic.tonalSurface),
        "$prefix.error/surface" to (scheme.error to scheme.surface),
    )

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
