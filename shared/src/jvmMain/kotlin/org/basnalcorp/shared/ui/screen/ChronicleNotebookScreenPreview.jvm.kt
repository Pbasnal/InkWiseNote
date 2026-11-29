package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.Platform
import org.basnalcorp.shared.ui.WindowSizeClass

@Preview
@Composable
fun ChronicleNotebookCompactPreview() {
    InteractivePreviewContainer(initialTheme = org.basnalcorp.shared.ui.theme.ThemeId.Light) { _, _ ->
        Box(Modifier.width(390.dp).fillMaxSize()) {
            ChronicleNotebookScreen(
                context = LayoutContext(
                    platform = Platform.Desktop,
                    windowSizeClass = WindowSizeClass.Compact,
                ),
                notebookId = "Field Notes",
                controller = ChronicleNotebookController.preview(notebookId = "Field Notes"),
                chronicleCore = null,
                chronicleFileSystem = null,
                notesRoot = null,
                storageRoot = null,
                configurationSystem = null,
                ocrSystem = null,
                tfIdfSystem = null,
                relationDiscoverySystem = null,
                pageSurfaceSystem = null,
                notebookDeleteSystem = null,
                onBack = {},
                onNavigate = {},
            )
        }
    }
}