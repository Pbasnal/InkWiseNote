package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNoteMeta
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.Platform
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.theme.ThemeId

/**
 * JVM Desktop Preview: Chronicle Notebook (Desktop wide-view with horizontally scrollable pages + "Add New Page" sheet at the end).
 */
@Preview
@Composable
fun ChronicleNotebookExpandedPreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, _ ->
        ChronicleNotebookScreen(
            context = LayoutContext(
                platform = Platform.Desktop,
                windowSizeClass = WindowSizeClass.Expanded
            ),
            notebookId = "Research Notes",
            chronicleCore = null,
            controller = ChronicleNotebookController.preview(
                notebookId = "Research Notes",
                notes = listOf(
                    ChronicleNoteMeta(1L, "Research Notes", "Page 1 - System Architecture", 1000L, 1000L, ""),
                    ChronicleNoteMeta(2L, "Research Notes", "Page 2 - Data Flow Diagram", 2000L, 2000L, ""),
                    ChronicleNoteMeta(3L, "Research Notes", "Page 3 - UI Wireframes", 3000L, 3000L, ""),
                    ChronicleNoteMeta(4L, "Research Notes", "Page 4 - Brainstorming", 4000L, 4000L, "")
                )
            ),
            onBack = {},
            onNavigate = {}
        )
    }
}

/**
 * JVM Desktop Preview: Chronicle Notebook (Phone viewport with horizontally scrollable pages).
 */
@Preview
@Composable
fun ChronicleNotebookCompactPreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, _ ->
        Box(modifier = Modifier.width(380.dp).fillMaxSize()) {
            ChronicleNotebookScreen(
                context = LayoutContext(
                    platform = Platform.Desktop,
                    windowSizeClass = WindowSizeClass.Compact
                ),
                notebookId = "Research Notes",
                chronicleCore = null,
                controller = ChronicleNotebookController.preview(
                    notebookId = "Research Notes",
                    notes = listOf(
                        ChronicleNoteMeta(1L, "Research Notes", "Page 1 - System Architecture", 1000L, 1000L, ""),
                        ChronicleNoteMeta(2L, "Research Notes", "Page 2 - Data Flow Diagram", 2000L, 2000L, ""),
                        ChronicleNoteMeta(3L, "Research Notes", "Page 3 - UI Wireframes", 3000L, 3000L, "")
                    )
                ),
                onBack = {},
                onNavigate = {}
            )
        }
    }
}

/**
 * JVM Desktop Preview: Dark Mode with horizontally scrollable pages.
 */
@Preview
@Composable
fun ChronicleNotebookDarkModePreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Dark) { _, _ ->
        ChronicleNotebookScreen(
            context = LayoutContext(
                platform = Platform.Desktop,
                windowSizeClass = WindowSizeClass.Expanded
            ),
            notebookId = "Research Notes",
            chronicleCore = null,
            controller = ChronicleNotebookController.preview(
                notebookId = "Research Notes"
            ),
            onBack = {},
            onNavigate = {}
        )
    }
}

/**
 * JVM Desktop Preview: Empty state ("Add First Page" sheet ready to create first handwritten page).
 */
@Preview
@Composable
fun ChronicleNotebookEmptyStatePreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, _ ->
        ChronicleNotebookScreen(
            context = LayoutContext(
                platform = Platform.Desktop,
                windowSizeClass = WindowSizeClass.Expanded
            ),
            notebookId = "New Handwritten Notebook",
            chronicleCore = null,
            controller = ChronicleNotebookController.preview(
                notebookId = "New Handwritten Notebook",
                notes = emptyList()
            ),
            onBack = {},
            onNavigate = {}
        )
    }
}

/**
 * Standalone runnable main function.
 * You can right-click and run this directly in IntelliJ/IDEA
 * to launch an instant interactive desktop preview window of the notebook viewer!
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "InkWiseNote - ChronicleNotebookScreen Preview"
    ) {
        ChronicleNotebookExpandedPreview()
    }
}
