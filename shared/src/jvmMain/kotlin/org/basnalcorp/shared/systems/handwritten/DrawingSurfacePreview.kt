package org.basnalcorp.shared.systems.handwritten

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Preview
@Composable
fun DrawingSurfacePreview() {
    DrawingSurface(
        modifier = Modifier.fillMaxSize(),
        onStrokeCommitted = {}
    )
}

//@Preview
//@Composable
//fun HandwritingCanvasPreview() {
//    HandwritingCanvas(Modifier.fillMaxSize())
//}