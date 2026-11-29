package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.ui.nav.Route

/**
 * Notebook library top bar: minimal chrome with search shortcut and overflow navigation.
 */
@Composable
fun NotebookListTopAppBar(
    onNavigate: (Route) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Notebooks",
    onThemeToggle: (() -> Unit)? = null,
    showInkwiseEyebrow: Boolean = true,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        DesignTopAppBar(
            title = title,
            modifier = modifier,
            showArchivalBrandMark = true,
            showInkwiseEyebrow = showInkwiseEyebrow,
            actions = {
                TopBarIconButton(
                    icon = InkWiseIconName.Search,
                    onClick = { onNavigate(Route.Search) },
                    contentDescription = "Search",
                )
                TopBarIconButton(
                    icon = InkWiseIconName.More,
                    onClick = { menuOpen = true },
                    contentDescription = "Library menu",
                )
            },
        )
        InkWiseLibraryOverflowDropdown(
            expanded = menuOpen,
            onDismiss = { menuOpen = false },
            onNavigate = onNavigate,
            onThemeToggle = onThemeToggle,
        )
    }
}