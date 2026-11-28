package org.basnalcorp.shared.systems.handwritten

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

/**
 * Platform hook that delivers stylus hover in screen coordinates relative to the window.
 * [boundsInWindow] limits delivery to the drawing surface.
 */
@Composable
expect fun Modifier.stylusHoverInput(
    boundsInWindow: Rect?,
    onHover: (screenX: Float, screenY: Float, exiting: Boolean) -> Unit,
): Modifier
