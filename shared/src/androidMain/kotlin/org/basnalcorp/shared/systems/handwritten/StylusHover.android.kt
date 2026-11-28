package org.basnalcorp.shared.systems.handwritten

import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInteropFilter

/**
 * Delivers S Pen hover via [pointerInteropFilter] (raw ACTION_HOVER_*),
 * which Compose receives more reliably than [android.view.View.setOnHoverListener]
 * on the host ComposeView.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.stylusHoverInput(
    boundsInWindow: Rect?,
    onHover: (screenX: Float, screenY: Float, exiting: Boolean) -> Unit,
): Modifier {
    val latestBounds by rememberUpdatedState(boundsInWindow)
    val latestOnHover by rememberUpdatedState(onHover)

    return this.pointerInteropFilter { event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                val bounds = latestBounds
                if (bounds != null) {
                    // event.x/y are relative to this composable.
                    latestOnHover(bounds.left + event.x, bounds.top + event.y, false)
                }
                false
            }
            MotionEvent.ACTION_HOVER_EXIT -> {
                val bounds = latestBounds
                if (bounds != null) {
                    latestOnHover(bounds.left + event.x, bounds.top + event.y, true)
                } else {
                    latestOnHover(0f, 0f, true)
                }
                false
            }
            else -> false
        }
    }
}
