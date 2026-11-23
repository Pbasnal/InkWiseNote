package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNoteMeta
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.handwritten.DrawingSurface
import org.basnalcorp.shared.systems.handwritten.DrawingTool
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteController
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.GhostButton
import org.basnalcorp.shared.ui.component.TopBarIconButton
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.component.TopBarIconButton
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.basnalcorp.shared.ui.theme.DesignColors
import org.basnalcorp.shared.ui.theme.DesignRadius
import org.basnalcorp.shared.ui.theme.DesignSpacing

/**
 * Chronicle notebook: one handwritten [DrawingSurface] per page in a horizontal pager.
 * Swipe or use Prev/Next to change pages; drawing and autosave happen on each page without extra navigation.
 */
@Composable
fun ChronicleNotebookScreen(
    context: LayoutContext,
    notebookId: String,
    selectedNoteId: Long? = null,
    chronicleCore: ChronicleCore?,
    chronicleFileSystem: ChronicleFileSystem? = null,
    notesRoot: String? = null,
    configurationSystem: IConfigurationSystem? = null,
    controller: ChronicleNotebookController? = null,
    onBack: () -> Unit,
    onNavigate: (Route) -> Unit,
    onShowToast: ((String) -> Unit)? = null,
    onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()

    val activeController = controller ?: remember(notebookId, chronicleCore, chronicleFileSystem, notesRoot) {
        ChronicleNotebookController(
            notebookId = notebookId,
            chronicleCore = chronicleCore,
            chronicleFileSystem = chronicleFileSystem,
            notesRoot = notesRoot,
            scope = scope,
            onNavigate = onNavigate,
            onShowToast = onShowToast
        )
    }

    LaunchedEffect(activeController, selectedNoteId) {
        activeController.loadNotes(initialSelectedNoteId = selectedNoteId)
    }

    val isCompact = context.windowSizeClass == WindowSizeClass.Compact

    ChronicleNotebookHorizontalLayout(
        controller = activeController,
        chronicleCore = chronicleCore,
        chronicleFileSystem = chronicleFileSystem,
        notesRoot = notesRoot,
        configurationSystem = configurationSystem,
        isCompact = isCompact,
        onBack = onBack,
        onNavigate = onNavigate,
        onShowToast = onShowToast,
        onHandwrittenNoteSaved = onHandwrittenNoteSaved,
    )
}

@Composable
private fun ChronicleNotebookHorizontalLayout(
    controller: ChronicleNotebookController,
    chronicleCore: ChronicleCore?,
    chronicleFileSystem: ChronicleFileSystem?,
    notesRoot: String?,
    configurationSystem: IConfigurationSystem?,
    isCompact: Boolean,
    onBack: () -> Unit,
    onNavigate: (Route) -> Unit,
    onShowToast: ((String) -> Unit)?,
    onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val isLoading by controller.isLoading.collectAsState()
    val notes by controller.notes.collectAsState()
    val currentTool by controller.currentTool.collectAsState()

    val totalPages = notes.size + 1
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalPages }
    )

    val controllerPageIndex by controller.currentPageIndex.collectAsState()
    LaunchedEffect(controllerPageIndex, notes.size) {
        if (controllerPageIndex in 0 until notes.size && pagerState.currentPage != controllerPageIndex) {
            pagerState.scrollToPage(controllerPageIndex)
        }
    }

    LaunchedEffect(pagerState, notes.size) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (page < notes.size) {
                    controller.selectPage(page)
                }
            }
    }

    val editingPage = pagerState.currentPage < notes.size
    val pageTitle = when {
        !editingPage -> controller.notebookId
        notes.isEmpty() -> controller.notebookId
        else -> {
            val page = pagerState.currentPage + 1
            "${controller.notebookId} · Page $page / ${notes.size}"
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DesignTopAppBar(
                title = pageTitle,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", style = MaterialTheme.typography.bodyLarge)
                    }
                },
                actions = {
                    if (editingPage) {
                        NotebookToolAction(
                            label = "Pen",
                            isSelected = currentTool == DrawingTool.Pen,
                            onClick = { controller.selectTool(DrawingTool.Pen) }
                        )
                        NotebookToolAction(
                            label = "Eraser",
                            isSelected = currentTool == DrawingTool.Eraser,
                            onClick = { controller.selectTool(DrawingTool.Eraser) }
                        )
                    }
                    TopBarIconButton(
                        iconText = "📔",
                        onClick = {
                            onNavigate(Route.ChronicleNotebookAppearance(notebookId = controller.notebookId))
                        },
                        contentDescription = "Notebook cover"
                    )
                    TopBarIconButton(
                        iconText = "+",
                        onClick = controller::addNewHandwrittenPage,
                        textStyle = MaterialTheme.typography.titleLarge,
                        contentDescription = "Add Page"
                    )
                }
            )
        }
    ) { padding ->
        if (isLoading && notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading notebook…", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                val pagePeek = if (isCompact) 20.dp else 32.dp

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = pagePeek),
                    pageSpacing = 8.dp,
                    beyondViewportPageCount = 1,
                ) { pageIndex ->
                    if (pageIndex < notes.size) {
                        val note = notes[pageIndex]
                        key(note.noteId) {
                            val isActive = pagerState.currentPage == pageIndex
                            NotebookHandwrittenPage(
                                notebookId = controller.notebookId,
                                note = note,
                                isActive = isActive,
                                activeTool = currentTool,
                                chronicleCore = chronicleCore,
                                chronicleFileSystem = chronicleFileSystem,
                                notesRoot = notesRoot,
                                configurationSystem = configurationSystem,
                                onShowToast = onShowToast,
                                onHandwrittenNoteSaved = onHandwrittenNoteSaved,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        AddPagePaperSheet(
                            notebookId = controller.notebookId,
                            nextNumber = notes.size + 1,
                            onClick = controller::addNewHandwrittenPage,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = DesignSpacing.layoutPaddingMobile, vertical = 8.dp)
                        .clip(RoundedCornerShape(DesignRadius.card))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GhostButton(
                        text = "← Prev",
                        onClick = {
                            scope.launch {
                                if (pagerState.currentPage > 0) {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                    )

                    val pageLabel = if (pagerState.currentPage < notes.size) {
                        "Swipe for pages"
                    } else {
                        "+ Add page"
                    }

                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    GhostButton(
                        text = "Next →",
                        onClick = {
                            scope.launch {
                                if (pagerState.currentPage < totalPages - 1) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage < totalPages - 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotebookHandwrittenPage(
    notebookId: String,
    note: ChronicleNoteMeta,
    isActive: Boolean,
    activeTool: DrawingTool,
    chronicleCore: ChronicleCore?,
    chronicleFileSystem: ChronicleFileSystem?,
    notesRoot: String?,
    configurationSystem: IConfigurationSystem?,
    onShowToast: ((String) -> Unit)?,
    onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val handwrittenController = remember(
        notebookId,
        note.noteId,
        chronicleCore,
        chronicleFileSystem,
        notesRoot,
        configurationSystem,
    ) {
        HandwrittenNoteController(
            notebookId = notebookId,
            noteId = note.noteId,
            chronicleCore = chronicleCore,
            chronicleFileSystem = chronicleFileSystem,
            notesRoot = notesRoot,
            onShowToast = onShowToast,
            onHandwrittenNoteSaved = onHandwrittenNoteSaved,
            configuration = configurationSystem,
        )
    }

    LaunchedEffect(handwrittenController, note.noteId) {
        handwrittenController.loadNote(fallbackMeta = note)
    }

    LaunchedEffect(isActive, activeTool) {
        if (isActive) {
            handwrittenController.selectTool(activeTool)
        }
    }

    DisposableEffect(handwrittenController) {
        onDispose { handwrittenController.flushOnDispose() }
    }

    val isLoaded by handwrittenController.isLoaded.collectAsState()
    val isReady = handwrittenController.isReady
    val strokes by handwrittenController.strokes.collectAsState()
    val penConfig by handwrittenController.penConfig.collectAsState()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(DesignRadius.card))
            .background(ArchivalStudioPalette.PaperCard),
    ) {
        when {
            !isReady -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Notebook not ready",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            !isLoaded -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Loading page…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                DrawingSurface(
                    modifier = Modifier.fillMaxSize(),
                    strokes = strokes,
                    onStrokeCommitted = handwrittenController::onStrokeCommitted,
                    config = handwrittenController.config,
                    penConfig = penConfig,
                )
            }
        }
    }
}

@Composable
private fun NotebookToolAction(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(8.dp)
            .clickable(onClick = onClick),
    )
}

/**
 * Final pager sheet: tap to create another handwritten page in this notebook.
 */
@Composable
private fun AddPagePaperSheet(
    notebookId: String,
    nextNumber: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DesignRadius.card),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.5.dp, DesignColors.primaryBase.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(DesignSpacing.cardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(DesignColors.primaryBase.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineLarge,
                    color = DesignColors.primaryBase
                )
            }
            Box(modifier = Modifier.height(16.dp))
            Text(
                text = "Add New Page",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap to create Page $nextNumber in $notebookId",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}