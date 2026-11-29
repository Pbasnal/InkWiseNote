package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.Platform
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.component.NotebookListTopAppBar
import org.basnalcorp.shared.ui.component.archival.BoundNotebookCoverCard
import org.basnalcorp.shared.ui.theme.ThemeId
import org.basnalcorp.shared.ui.theme.ThemeRegistry

/**
 * Interactive preview container that manages light/dark theme switching dynamically.
 */
@Composable
fun InteractivePreviewContainer(
    initialTheme: ThemeId = ThemeId.Light,
    content: @Composable (themeId: ThemeId, onThemeToggle: () -> Unit) -> Unit
) {
    var currentThemeId by remember { mutableStateOf(initialTheme) }
    val theme = ThemeRegistry.get(currentThemeId)

    MaterialTheme(colorScheme = theme.colorScheme, typography = theme.typography) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content(currentThemeId) {
                currentThemeId = if (currentThemeId == ThemeId.Light) ThemeId.Dark else ThemeId.Light
            }
        }
    }
}

/**
 * JVM Desktop Preview: Compact layout (phone-sized two-column grid) with theme toggle enabled.
 */
@Preview
@Composable
fun NotebookListCompactPreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, onThemeToggle ->
        Box(modifier = Modifier.width(380.dp).fillMaxSize()) {
            NotebookListScreen(
                context = LayoutContext(
                    platform = Platform.Desktop,
                    windowSizeClass = WindowSizeClass.Compact
                ),
                controller = NotebookListController.preview(),
                onNavigate = {},
                onThemeToggle = onThemeToggle
            )
        }
    }
}

/**
 * JVM Desktop Preview: Expanded layout (Tablet / Desktop wide screen grid) with theme toggle enabled.
 */
@Preview
@Composable
fun NotebookListExpandedPreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, onThemeToggle ->
        NotebookListScreen(
            context = LayoutContext(
                platform = Platform.Desktop,
                windowSizeClass = WindowSizeClass.Expanded
            ),
            controller = NotebookListController.preview(),
            onNavigate = {},
            onThemeToggle = onThemeToggle
        )
    }
}

/**
 * JVM Desktop Preview: Dark mode with Expanded layout and theme toggle enabled.
 */
@Preview
@Composable
fun NotebookListDarkModePreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Dark) { _, onThemeToggle ->
        NotebookListScreen(
            context = LayoutContext(
                platform = Platform.Desktop,
                windowSizeClass = WindowSizeClass.Expanded
            ),
            controller = NotebookListController.preview(),
            onNavigate = {},
            onThemeToggle = onThemeToggle
        )
    }
}

/**
 * JVM Desktop Preview: Empty state with theme toggle enabled.
 */
@Preview
@Composable
fun NotebookListEmptyStatePreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, onThemeToggle ->
        NotebookListScreen(
            context = LayoutContext(
                platform = Platform.Desktop,
                windowSizeClass = WindowSizeClass.Compact
            ),
            controller = NotebookListController.preview(
                chronicleNotebooks = emptyList(),
                isEmpty = true
            ),
            onNavigate = {},
            onThemeToggle = onThemeToggle
        )
    }
}

/**
 * Standalone preview for [BoundNotebookCoverCard].
 */
@Preview
@Composable
fun NotebookCoverCardStandalonePreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, _ ->
        Box(modifier = Modifier.padding(16.dp)) {
            BoundNotebookCoverCard(
                title = "Design System Notes",
                pageCount = 3,
                appearance = NotebookAppearance.Default,
                onClick = {},
            )
        }
    }
}

/**
 * Standalone preview for [NotebookListTopAppBar].
 */
@Preview
@Composable
fun NotebookListTopAppBarStandalonePreview() {
    InteractivePreviewContainer(initialTheme = ThemeId.Light) { _, onThemeToggle ->
        NotebookListTopAppBar(
            onNavigate = {},
            onThemeToggle = onThemeToggle
        )
    }
}

/**
 * Standalone runnable main function.
 * You can right-click and run this directly in IntelliJ/IDEA or via terminal
 * to launch an instant interactive desktop preview window with working theme toggle!
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "InkWiseNote - NotebookListScreen Preview"
    ) {
        NotebookListExpandedPreview()
    }
}
