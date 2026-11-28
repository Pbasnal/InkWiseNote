package org.basnalcorp.shared.systems.handwritten

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

@Composable
actual fun Modifier.stylusHoverInput(
    boundsInWindow: Rect?,
    onHover: (screenX: Float, screenY: Float, exiting: Boolean) -> Unit,
): Modifier = this
