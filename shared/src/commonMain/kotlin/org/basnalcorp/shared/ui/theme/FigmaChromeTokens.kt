package org.basnalcorp.shared.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Figma Make reference chrome (docs/figma-design/src/index.css).
 * Used for app chrome; archival palette remains for covers and paper.
 */
object FigmaChromeTokens {
    val ink = Color(0xFF292D2B)
    val muted = Color(0xFF77766E)
    val mat = Color(0xFFE7E4DA)
    val paper = Color(0xFFF6F1E5)
    val panel = Color(0xFFF3F0E7)
    val line = Color(0x262D2F2C) // rgba(45, 47, 44, 0.15) approx on white
    val marigold = Color(0xFFD99A21)
    val marigoldDeep = Color(0xFFA96A08)
    val workspaceMat = Color(0xFFD7D4CA)
    val dockBackground = Color(0xF5F9F6EE)

    val topBarHeight: Dp = 72.dp
    val toolDockHeight: Dp = 58.dp
    val pageFooterHeight: Dp = 52.dp
}