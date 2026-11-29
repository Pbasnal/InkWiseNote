package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import kotlinx.coroutines.launch
import org.basnalcorp.shared.ui.component.InkWiseLibraryNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.basnalcorp.shared.state.NotebookListStateHolder
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readIntOrDefault
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.WindowSizeClass
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import org.basnalcorp.shared.ui.component.ChronicleNotebookGrid
import org.basnalcorp.shared.ui.component.LibrarySectionHeader
import org.basnalcorp.shared.ui.component.DesignFloatingActionButton
import org.basnalcorp.shared.ui.component.EmptyStateView
import org.basnalcorp.shared.ui.component.LibraryNavigationSidebar
import org.basnalcorp.shared.ui.component.NotebookListTopAppBar
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.DesignSpacing
import org.basnalcorp.shared.ui.theme.draftingMatSurface

/**
 * Screen composable for the notebook list (Phase 6.1 / Controller Architecture).
 * Follows the architecture of [ChronicleHandwrittenNoteScreen]:
 * - Logic and StateFlows are encapsulated in [NotebookListController].
 * - Screen retains the pure Kotlin controller via remember.
 * - Sub-composables subscribe independently to fine-grained StateFlows, preventing unnecessary recompositions of Scaffold.
 */
@Composable
fun NotebookListScreen(
    context: LayoutContext,
    stateHolder: NotebookListStateHolder? = null,
    chronicleCore: ChronicleCore? = null,
    configurationSystem: IConfigurationSystem? = null,
    notebookDeleteSystem: org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem? = null,
    controller: NotebookListController? = null,
    onNavigate: (Route) -> Unit = {},
    onThemeToggle: (() -> Unit)? = null,
    onShowToast: ((String) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    // #region agent log
    LaunchedEffect(Unit) {
        org.basnalcorp.shared.systems.handwritten.agentDebugLog(
            hypothesisId = "H_composeFirst",
            location = "NotebookListScreen",
            message = "NotebookListScreen first composition",
            data = mapOf("phase" to "home_screen_composed"),
        )
    }
    // #endregion
    // First frame uses default; config I/O happens after paint (was sync on composition path).
    var libraryGridMinDp by remember { mutableIntStateOf(185) }
    LaunchedEffect(configurationSystem) {
        if (configurationSystem == null) return@LaunchedEffect
        val value = withContext(Dispatchers.Default) {
            // #region agent log
            val t0 = kotlin.time.TimeSource.Monotonic.markNow()
            // #endregion
            configurationSystem.readIntOrDefault(ConfigurationKeys.NOTEBOOK_LIBRARY_GRID_MIN_DP, 185).also {
                // #region agent log
                org.basnalcorp.shared.systems.handwritten.agentDebugLog(
                    hypothesisId = "H_composeFirst",
                    location = "NotebookListScreen.libraryGridMinDp",
                    message = "async NOTEBOOK_LIBRARY_GRID_MIN_DP",
                    data = mapOf(
                        "phase" to "home_config_read",
                        "ms" to t0.elapsedNow().inWholeMilliseconds.toString(),
                    ),
                )
                // #endregion
            }
        }
        libraryGridMinDp = value
    }

    // 1. Retain pure Kotlin controller across recompositions (or use passed controller for previews)
    val activeController = controller ?: remember(
        stateHolder,
        chronicleCore,
        notebookDeleteSystem,
        onNavigate,
        onShowToast,
    ) {
        NotebookListController(
            chronicleCore = chronicleCore,
            stateHolder = stateHolder,
            scope = scope,
            onNavigate = onNavigate,
            onShowToast = onShowToast,
            configurationSystem = configurationSystem,
            notebookDeleteSystem = notebookDeleteSystem,
        )
    }

    // 2. Lifecycle triggers delegated to controller (skip auto-load when preview controller is supplied)
    LaunchedEffect(activeController) {
        if (controller == null) {
            activeController.loadNotebooks()
        }
    }

    // 3. UI Layout per WindowSizeClass (Scaffold never re-runs when notebooks update!)
    when (context.windowSizeClass) {
        // Phones (including large devices < 840dp): grid without sidebar so covers stay multi-column.
        WindowSizeClass.Compact,
        WindowSizeClass.Medium -> NotebookListCompactLayout(
            controller = activeController,
            libraryGridMinDp = libraryGridMinDp,
            onNavigate = onNavigate,
            onThemeToggle = onThemeToggle
        )
        WindowSizeClass.Expanded -> NotebookListExpandedLayout(
            controller = activeController,
            libraryGridMinDp = libraryGridMinDp,
            onNavigate = onNavigate,
            onThemeToggle = onThemeToggle
        )
    }
}

/**
 * Phone / narrow layout: top bar + adaptive notebook grid (no side rail).
 */
@Composable
internal fun NotebookListCompactLayout(
    controller: NotebookListController,
    libraryGridMinDp: Int = 185,
    onNavigate: (Route) -> Unit = {},
    onThemeToggle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val closeDrawer: () -> Unit = { scope.launch { drawerState.close() } }

    InkWiseLibraryNavigationDrawer(
        drawerState = drawerState,
        onNavigate = onNavigate,
        onThemeToggle = onThemeToggle,
        onDismiss = closeDrawer,
    ) {
        Scaffold(
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                NotebookListTopAppBar(
                    onNavigate = onNavigate,
                    onThemeToggle = onThemeToggle,
                    dense = true,
                    showLibraryMenuButton = true,
                    onOpenLibraryDrawer = openDrawer,
                )
            },
            floatingActionButton = {
                DesignFloatingActionButton(onClick = controller::createNotebook)
            }
        ) { padding ->
            NotebookListContent(
                controller = controller,
                isCompact = true,
                compactChrome = true,
                libraryGridMinDp = libraryGridMinDp,
                modifier = Modifier
                    .padding(padding)
                    .draftingMatSurface(),
            )
        }
    }
}

/**
 * Expanded layout for multi-column displays (tablets, desktops).
 */
@Composable
internal fun NotebookListExpandedLayout(
    controller: NotebookListController,
    libraryGridMinDp: Int = 185,
    onNavigate: (Route) -> Unit = {},
    onThemeToggle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var sidebarExpanded by remember { mutableStateOf(true) }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NotebookListTopAppBar(
                onNavigate = onNavigate,
                onThemeToggle = onThemeToggle
            )
        },
        floatingActionButton = {
            DesignFloatingActionButton(onClick = controller::createNotebook)
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LibraryNavigationSidebar(
                onNavigate = onNavigate,
                onThemeToggle = onThemeToggle,
                modifier = Modifier.fillMaxHeight(),
                expanded = sidebarExpanded,
                onToggleExpanded = { sidebarExpanded = !sidebarExpanded },
            )
            NotebookListContent(
                controller = controller,
                isCompact = false,
                libraryGridMinDp = libraryGridMinDp,
                modifier = Modifier
                    .weight(1f)
                    .draftingMatSurface(),
            )
        }
    }
}

/**
 * Content composable that subscribes to fine-grained StateFlows in [NotebookListController].
 */
@Composable
internal fun NotebookListContent(
    controller: NotebookListController,
    isCompact: Boolean,
    libraryGridMinDp: Int = 185,
    compactChrome: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isEmpty by controller.isEmpty.collectAsState()

    if (isEmpty) {
        EmptyStateView(
            message = "No notebooks yet",
            modifier = modifier
        )
    } else if (controller.isChronicle) {
        val notebooks by controller.chronicleNotebooks.collectAsState()
        val gridMinDp = if (isCompact) {
            minOf(libraryGridMinDp, 118)
        } else {
            libraryGridMinDp
        }
        Column(modifier = modifier) {
            LibrarySectionHeader(compact = compactChrome)
            ChronicleNotebookGrid(
                notebooks = notebooks,
                onNotebookClick = controller::openChronicleNotebook,
                onNotebookRename = controller::renameChronicleNotebook,
                onNotebookRelatedClick = controller::openRelatedNotes,
                onNotebookDeleteClick = controller::deleteChronicleNotebook,
                minColumnSize = gridMinDp.dp,
                gridSpacing = if (compactChrome) 12.dp else 20.dp,
                contentPadding = if (compactChrome) {
                    PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                } else {
                    PaddingValues(DesignSpacing.layoutPaddingMobile)
                },
                modifier = Modifier.weight(1f, fill = true),
            )
        }
    } else {
        // Chronicle-only happy path: legacy SmartNotebook list is no longer shown.
        EmptyStateView(
            message = "Chronicle unavailable",
            modifier = modifier
        )
    }
}
