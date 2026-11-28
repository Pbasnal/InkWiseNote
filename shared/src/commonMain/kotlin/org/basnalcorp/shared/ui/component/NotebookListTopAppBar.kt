package org.basnalcorp.shared.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.ui.nav.Route

/**
 * Reusable TopAppBar for Notebook List screen with navigation action buttons.
 */
@Composable
fun NotebookListTopAppBar(
    onSearchClick: () -> Unit,
    onQueryListClick: () -> Unit,
    onFileExplorerClick: () -> Unit,
    onNotebookAppearanceClick: () -> Unit,
    onPageSurfaceClick: () -> Unit,
    onAdminClick: () -> Unit,
    onChronicleTestClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Notebooks",
    onThemeToggle: (() -> Unit)? = null
) {
    DesignTopAppBar(
        title = title,
        modifier = modifier,
        showArchivalBrandMark = true,
        actions = {
            TopBarIconButton(
                iconText = "🔍",
                onClick = onSearchClick,
                contentDescription = "Search"
            )
            TopBarIconButton(
                iconText = "Q",
                onClick = onQueryListClick,
                textStyle = MaterialTheme.typography.titleMedium,
                contentDescription = "Queries"
            )
            TopBarIconButton(
                iconText = "📁",
                onClick = onFileExplorerClick,
                contentDescription = "File Explorer"
            )
            TopBarIconButton(
                iconText = "📔",
                onClick = onNotebookAppearanceClick,
                contentDescription = "Notebook cover defaults"
            )
            TopBarIconButton(
                iconText = "▦",
                onClick = onPageSurfaceClick,
                contentDescription = "Default page surface"
            )
            TopBarIconButton(
                iconText = "⚙",
                onClick = onAdminClick,
                contentDescription = "Admin"
            )
            TopBarIconButton(
                iconText = "C",
                onClick = onChronicleTestClick,
                textStyle = MaterialTheme.typography.titleMedium,
                contentDescription = "Chronicle Test"
            )
            if (onThemeToggle != null) {
                TopBarIconButton(
                    iconText = "🌓",
                    onClick = onThemeToggle,
                    contentDescription = "Toggle Theme"
                )
            }
        }
    )
}

/**
 * Convenience overload accepting [onNavigate].
 */
@Composable
fun NotebookListTopAppBar(
    onNavigate: (Route) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Notebooks",
    onThemeToggle: (() -> Unit)? = null
) {
    NotebookListTopAppBar(
        title = title,
        modifier = modifier,
        onSearchClick = { onNavigate(Route.Search) },
        onQueryListClick = { onNavigate(Route.QueryList) },
        onFileExplorerClick = { onNavigate(Route.FileExplorer(initialPath = null)) },
        onNotebookAppearanceClick = { onNavigate(Route.NotebookLibraryAppearance) },
        onPageSurfaceClick = { onNavigate(Route.NotebookLibraryPageSurface) },
        onAdminClick = { onNavigate(Route.Admin) },
        onChronicleTestClick = { onNavigate(Route.ChronicleTest) },
        onThemeToggle = onThemeToggle
    )
}
