package org.basnalcorp.shared.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * App chrome colors that follow [MaterialTheme] so light/dark toggles are visible.
 * Light values match [FigmaChromeTokens]; dark values align with [ThemeRegistry] dark scheme.
 */
data class InkWiseChromeColors(
    val ink: Color,
    val muted: Color,
    val mat: Color,
    val paper: Color,
    val panel: Color,
    val line: Color,
    val marigold: Color,
    val marigoldDeep: Color,
    val workspaceMat: Color,
    val dockBackground: Color,
)

@Composable
fun inkWiseChrome(): InkWiseChromeColors {
    val scheme = MaterialTheme.colorScheme
    if (scheme.background.luminance() >= 0.5f) {
        return InkWiseChromeColors(
            ink = FigmaChromeTokens.ink,
            muted = FigmaChromeTokens.muted,
            mat = FigmaChromeTokens.mat,
            paper = FigmaChromeTokens.paper,
            panel = FigmaChromeTokens.panel,
            line = FigmaChromeTokens.line,
            marigold = FigmaChromeTokens.marigold,
            marigoldDeep = FigmaChromeTokens.marigoldDeep,
            workspaceMat = FigmaChromeTokens.workspaceMat,
            dockBackground = FigmaChromeTokens.dockBackground,
        )
    }
    return InkWiseChromeColors(
        ink = scheme.onBackground,
        muted = scheme.onSurfaceVariant,
        mat = scheme.background,
        paper = scheme.surface,
        panel = scheme.surface,
        line = scheme.outline.copy(alpha = 0.35f),
        marigold = DesignColors.accentWarm,
        marigoldDeep = DesignColors.accentSoftOrange,
        workspaceMat = scheme.background,
        dockBackground = scheme.surface.copy(alpha = 0.96f),
    )
}