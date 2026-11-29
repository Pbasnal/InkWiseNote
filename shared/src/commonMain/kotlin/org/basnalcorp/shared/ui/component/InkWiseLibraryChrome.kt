package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.component.InkWiseIcon
import org.basnalcorp.shared.ui.component.InkWiseIconName
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.DesignSpacing
import org.basnalcorp.shared.ui.theme.InkWiseChromeColors
import org.basnalcorp.shared.ui.theme.inkWiseChrome
import androidx.compose.ui.graphics.luminance

data class LibraryNavItem(
    val label: String,
    val meta: String,
    val route: Route,
    val icon: InkWiseIconName,
)

private val primaryNav = listOf(
    LibraryNavItem("Search", "Find content", Route.Search, InkWiseIconName.Search),
    LibraryNavItem("Saved queries", "Query list", Route.QueryList, InkWiseIconName.Bookmark),
    LibraryNavItem("File explorer", "Files on device", Route.FileExplorer(initialPath = null), InkWiseIconName.Folder),
)

private val defaultsNav = listOf(
    LibraryNavItem("Notebook cover defaults", "Library-wide appearance", Route.NotebookLibraryAppearance, InkWiseIconName.Book),
    LibraryNavItem("Page surface defaults", "Library-wide surface", Route.NotebookLibraryPageSurface, InkWiseIconName.Page),
)

private val utilityNav = listOf(
    LibraryNavItem("Admin", "Workspace controls", Route.Admin, InkWiseIconName.Page),
    LibraryNavItem("Chronicle test", "Internal screen", Route.ChronicleTest, InkWiseIconName.Page),
)

@Composable
fun InkWiseHomeTopBar(
    title: String,
    onSearch: () -> Unit,
    sidebarToggle: (@Composable () -> Unit)?,
    overflow: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val chrome = inkWiseChrome()
    Row(
        modifier = modifier
            .background(chrome.panel.copy(alpha = 0.92f))
            .padding(horizontal = DesignSpacing.layoutPaddingMobile, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "INKWISE",
                style = MaterialTheme.typography.labelSmall,
                color = chrome.marigoldDeep,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = chrome.ink,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(text = "Search notes", onClick = onSearch)
            sidebarToggle?.invoke()
            overflow?.invoke()
        }
    }
}

@Composable
fun LibraryNavigationSidebar(
    onNavigate: (Route) -> Unit,
    onThemeToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    onToggleExpanded: (() -> Unit)? = null,
    headerDismissAsClose: Boolean = false,
) {
    val chrome = inkWiseChrome()
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sidebarWidth = if (expanded) 280.dp else 76.dp
    Column(
        modifier = modifier
            .width(sidebarWidth)
            .fillMaxHeight()
            .background(chrome.panel)
            .padding(
                horizontal = if (expanded) DesignSpacing.scale12 else 10.dp,
                vertical = DesignSpacing.scale12,
            )
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (expanded) 8.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            if (expanded) {
                Text(
                    text = "LIBRARY",
                    style = MaterialTheme.typography.labelSmall,
                    color = chrome.marigoldDeep,
                )
            } else {
                Spacer(Modifier.width(1.dp))
            }
            if (onToggleExpanded != null) {
                IconButton(onClick = onToggleExpanded) {
                    InkWiseIcon(
                        name = if (headerDismissAsClose) InkWiseIconName.Close else InkWiseIconName.Chevron,
                        size = 18.dp,
                        contentDescription = when {
                            headerDismissAsClose -> "Close library menu"
                            expanded -> "Collapse sidebar"
                            else -> "Expand sidebar"
                        },
                        modifier = if (headerDismissAsClose) {
                            Modifier
                        } else {
                            Modifier.graphicsLayer {
                                rotationZ = if (expanded) 180f else 0f
                            }
                        },
                    )
                }
            }
        }
        NavGroup(items = primaryNav, onNavigate = onNavigate, expanded = expanded)
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        NavGroup(items = defaultsNav, onNavigate = onNavigate, expanded = expanded)
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        NavGroup(items = utilityNav, onNavigate = onNavigate, expanded = expanded)
        if (onThemeToggle != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SidebarRow(
                label = "Theme",
                meta = if (isDarkTheme) "Switch to light" else "Switch to dark",
                icon = InkWiseIconName.Theme,
                onClick = onThemeToggle,
                expanded = expanded,
                chrome = chrome,
            )
        }
    }
}

@Composable
private fun NavGroup(
    items: List<LibraryNavItem>,
    onNavigate: (Route) -> Unit,
    expanded: Boolean,
) {
    val chrome = inkWiseChrome()
    items.forEach { item ->
        SidebarRow(
            label = item.label,
            meta = item.meta,
            icon = item.icon,
            onClick = { onNavigate(item.route) },
            expanded = expanded,
            chrome = chrome,
        )
    }
}

@Composable
private fun SidebarRow(
    label: String,
    meta: String,
    icon: InkWiseIconName,
    onClick: () -> Unit,
    expanded: Boolean,
    chrome: InkWiseChromeColors,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val rowShape = RoundedCornerShape(8.dp)
    val rowHighlight = if (isHovered) {
        chrome.marigold.copy(alpha = 0.11f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(rowShape)
            .hoverable(interactionSource)
            .background(rowHighlight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (expanded) 8.dp else 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(7.dp))
                .border(1.dp, chrome.line, RoundedCornerShape(7.dp))
                .background(chrome.paper.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            InkWiseIcon(
                name = icon,
                size = 18.dp,
                contentDescription = null,
            )
        }
        if (expanded) {
            Column(modifier = Modifier.padding(start = 11.dp)) {
                Text(text = label, style = MaterialTheme.typography.bodyMedium, color = chrome.ink)
                Text(text = meta, style = MaterialTheme.typography.labelSmall, color = chrome.muted)
            }
        }
    }
}

/**
 * Phone layout: same [LibraryNavigationSidebar] as tablet, sliding in from the left.
 */
@Composable
fun InkWiseLibraryNavigationDrawer(
    drawerState: DrawerState,
    onNavigate: (Route) -> Unit,
    onThemeToggle: (() -> Unit)?,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = inkWiseChrome().panel,
            ) {
                LibraryNavigationSidebar(
                    onNavigate = { route ->
                        onDismiss()
                        onNavigate(route)
                    },
                    onThemeToggle = onThemeToggle,
                    modifier = Modifier.fillMaxHeight(),
                    expanded = true,
                    onToggleExpanded = onDismiss,
                    headerDismissAsClose = true,
                )
            }
        },
        content = content,
    )
}

@Composable
fun InkWiseLibraryOverflowDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (Route) -> Unit,
    onThemeToggle: (() -> Unit)?,
) {
    androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        (primaryNav + defaultsNav + utilityNav).forEach { item ->
            androidx.compose.material3.DropdownMenuItem(
                text = {
                    Column {
                        Text(item.label)
                        Text(item.meta, style = MaterialTheme.typography.labelSmall)
                    }
                },
                onClick = {
                    onDismiss()
                    onNavigate(item.route)
                },
            )
        }
        if (onThemeToggle != null) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Toggle theme") },
                onClick = {
                    onDismiss()
                    onThemeToggle()
                },
            )
        }
    }
}