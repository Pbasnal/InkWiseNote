package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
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
import org.basnalcorp.shared.systems.handwritten.PenConfig
import org.basnalcorp.shared.systems.handwritten.toComposeColor
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.ocr.OcrProcessResult
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceStyle
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem
import org.basnalcorp.shared.systems.tfidf.TfIdfDocument
import org.basnalcorp.shared.systems.tfidf.TfIdfIndexResult
import org.basnalcorp.shared.systems.tfidf.TfIdfSource
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.GhostButton
import org.basnalcorp.shared.ui.component.PageSurfaceEditor
import org.basnalcorp.shared.ui.component.TopBarIconButton
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.basnalcorp.shared.ui.theme.DesignColors
import org.basnalcorp.shared.ui.theme.DesignRadius
import org.basnalcorp.shared.ui.theme.DesignSpacing

private enum class NotebookPageViewMode {
    Ink,
    Text,
}

private val PenColorSwatches = listOf(
    0xFF000000L,
    0xFF0000FFL,
    0xFFFF0000L,
    0xFF008000L,
    0xFF6B7280L,
)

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
    storageRoot: String? = null,
    configurationSystem: IConfigurationSystem? = null,
    ocrSystem: IOcrSystem? = null,
    tfIdfSystem: ITfIdfSystem? = null,
    relationDiscoverySystem: IRelationDiscoverySystem? = null,
    notebookDeleteSystem: INotebookDeleteSystem? = null,
    pageSurfaceSystem: IPageSurfaceSystem? = null,
    controller: ChronicleNotebookController? = null,
    onBack: () -> Unit,
    onNavigate: (Route) -> Unit,
    onShowToast: ((String) -> Unit)? = null,
    onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)? = null,
    onNotebookRenamed: ((oldId: String, newId: String, selectedNoteId: Long?) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()

    val activeController = controller ?: remember(
        notebookId,
        chronicleCore,
        chronicleFileSystem,
        notesRoot,
        notebookDeleteSystem,
        configurationSystem,
    ) {
        ChronicleNotebookController(
            notebookId = notebookId,
            chronicleCore = chronicleCore,
            chronicleFileSystem = chronicleFileSystem,
            notesRoot = notesRoot,
            scope = scope,
            onNavigate = onNavigate,
            onShowToast = onShowToast,
            onNotebookRenamed = onNotebookRenamed,
            notebookDeleteSystem = notebookDeleteSystem,
            onNotebookDeleted = onBack,
            configurationSystem = configurationSystem,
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
        storageRoot = storageRoot,
        configurationSystem = configurationSystem,
        ocrSystem = ocrSystem,
        tfIdfSystem = tfIdfSystem,
        relationDiscoverySystem = relationDiscoverySystem,
        pageSurfaceSystem = pageSurfaceSystem,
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
    storageRoot: String?,
    configurationSystem: IConfigurationSystem?,
    ocrSystem: IOcrSystem?,
    tfIdfSystem: ITfIdfSystem?,
    relationDiscoverySystem: IRelationDiscoverySystem?,
    pageSurfaceSystem: IPageSurfaceSystem?,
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
    val penConfig by controller.penConfig.collectAsState()
    val userZoom by controller.userZoom.collectAsState()
    val panX by controller.panX.collectAsState()
    val panY by controller.panY.collectAsState()
    val notebookId by controller.notebookId.collectAsState()
    var viewMode by remember { mutableStateOf(NotebookPageViewMode.Ink) }
    var showPenSettings by remember { mutableStateOf(false) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var ocrBusy by remember { mutableStateOf(false) }
    var topTfIdfTerms by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    var editingTitle by remember { mutableStateOf(false) }
    var draftTitle by remember(notebookId) { mutableStateOf(notebookId) }
    var titleHadFocus by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDeletePage by remember { mutableStateOf(false) }
    var editPageSurface by remember { mutableStateOf(false) }
    val titleFocusRequester = remember { FocusRequester() }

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
                    notes.getOrNull(page)?.noteId?.let { controller.rememberLastOpenedPage(it) }
                }
            }
    }

    DisposableEffect(controller, notes) {
        onDispose {
            val index = controller.currentPageIndex.value
            notes.getOrNull(index)?.noteId?.let { controller.rememberLastOpenedPage(it) }
        }
    }

    val editingPage = pagerState.currentPage < notes.size
    val activeNote = notes.getOrNull(pagerState.currentPage)
    val ocrAvailable = ocrSystem != null && notesRoot != null

    fun refreshOcrText(noteId: Long) {
        val root = notesRoot
        val system = ocrSystem
        if (root == null || system == null) {
            ocrText = null
            return
        }
        ocrText = system.readSidecar(root, notebookId, noteId)?.text
    }

    fun refreshTfIdfTerms(noteId: Long) {
        val system = tfIdfSystem ?: return
        topTfIdfTerms = system.getTfIdf(noteId)
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key to it.value }
    }

    LaunchedEffect(viewMode, activeNote?.noteId, ocrSystem, notesRoot, tfIdfSystem) {
        val noteId = activeNote?.noteId
        if (viewMode == NotebookPageViewMode.Text && noteId != null) {
            refreshOcrText(noteId)
            refreshTfIdfTerms(noteId)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage >= notes.size) {
            viewMode = NotebookPageViewMode.Ink
        }
    }

    val pageSuffix = when {
        !editingPage || notes.isEmpty() -> null
        else -> {
            val page = pagerState.currentPage + 1
            " · Page $page / ${notes.size}"
        }
    }

    fun commitTitleEdit() {
        if (!editingTitle) return
        editingTitle = false
        titleHadFocus = false
        val next = draftTitle.trim()
        if (next.isNotEmpty() && next != notebookId) {
            controller.renameNotebook(next)
        } else {
            draftTitle = notebookId
        }
    }

    LaunchedEffect(editingTitle) {
        if (editingTitle) {
            titleHadFocus = false
            titleFocusRequester.requestFocus()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DesignTopAppBar(
                title = {
                    if (editingTitle) {
                        BasicTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(titleFocusRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        titleHadFocus = true
                                    } else if (titleHadFocus) {
                                        commitTitleEdit()
                                    }
                                },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { commitTitleEdit() }),
                        )
                    } else {
                        Text(
                            text = notebookId + (pageSuffix ?: ""),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.clickable {
                                draftTitle = notebookId
                                editingTitle = true
                            },
                            maxLines = 1,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", style = MaterialTheme.typography.bodyLarge)
                    }
                },
                actions = {
                    if (editingPage) {
                        if (viewMode == NotebookPageViewMode.Ink) {
                            NotebookToolAction(
                                label = "Pen",
                                isSelected = currentTool == DrawingTool.Pen,
                                onClick = {
                                    controller.selectTool(DrawingTool.Pen)
                                    showPenSettings = !showPenSettings
                                }
                            )
                            NotebookToolAction(
                                label = "Eraser",
                                isSelected = currentTool == DrawingTool.Eraser,
                                onClick = {
                                    showPenSettings = false
                                    controller.selectTool(DrawingTool.Eraser)
                                }
                            )
                            NotebookToolAction(
                                label = "−",
                                isSelected = false,
                                onClick = {
                                    controller.setUserZoom(userZoom - 0.25f)
                                }
                            )
                            NotebookToolAction(
                                label = "+",
                                isSelected = false,
                                onClick = {
                                    controller.setUserZoom(userZoom + 0.25f)
                                }
                            )
                            NotebookToolAction(
                                label = "Fit",
                                isSelected = userZoom <= 1.01f,
                                onClick = { controller.resetZoom() }
                            )
                        } else if (ocrAvailable) {
                            NotebookToolAction(
                                label = "Refresh",
                                isSelected = false,
                                onClick = {
                                    activeNote?.noteId?.let {
                                        refreshOcrText(it)
                                        refreshTfIdfTerms(it)
                                    }
                                },
                            )
                            NotebookToolAction(
                                label = if (ocrBusy) "OCR…" else "Run OCR",
                                isSelected = false,
                                onClick = {
                                    if (ocrBusy) return@NotebookToolAction
                                    val root = notesRoot
                                    val system = ocrSystem
                                    val noteId = activeNote?.noteId
                                    if (root == null || system == null || noteId == null) {
                                        onShowToast?.invoke("OCR not available")
                                        return@NotebookToolAction
                                    }
                                    scope.launch {
                                        ocrBusy = true
                                        try {
                                            when (
                                                val result = system.processHandwrittenNote(
                                                    root,
                                                    notebookId,
                                                    noteId,
                                                )
                                            ) {
                                                is OcrProcessResult.Written -> {
                                                    ocrText = result.sidecar.text
                                                    val indexMsg = tfIdfSystem?.let { tf ->
                                                        when (
                                                            val indexed = tf.indexDocument(
                                                                TfIdfDocument(
                                                                    noteId = noteId,
                                                                    text = result.sidecar.text,
                                                                    contentHash = result.sidecar.strokesHash,
                                                                    source = TfIdfSource.OcrSidecar,
                                                                )
                                                            )
                                                        ) {
                                                            is TfIdfIndexResult.Indexed -> {
                                                                refreshTfIdfTerms(noteId)
                                                                relationDiscoverySystem?.discoverForNote(
                                                                    notebookId,
                                                                    noteId,
                                                                )
                                                                "Indexed ${indexed.termCount} terms"
                                                            }
                                                            is TfIdfIndexResult.SkippedUnchanged -> {
                                                                refreshTfIdfTerms(noteId)
                                                                "TF-IDF already up to date"
                                                            }
                                                            is TfIdfIndexResult.Failed ->
                                                                "TF-IDF failed: ${indexed.message}"
                                                            is TfIdfIndexResult.Removed -> null
                                                        }
                                                    }
                                                    onShowToast?.invoke(
                                                        if (indexMsg != null) "OCR updated · $indexMsg"
                                                        else "OCR updated"
                                                    )
                                                }
                                                is OcrProcessResult.SkippedUnchanged -> {
                                                    ocrText = result.sidecar.text
                                                    refreshTfIdfTerms(noteId)
                                                    onShowToast?.invoke("OCR already up to date")
                                                }
                                                is OcrProcessResult.SkippedEmptyStrokes -> {
                                                    ocrText = null
                                                    onShowToast?.invoke("No strokes to recognize")
                                                }
                                                is OcrProcessResult.Failed -> {
                                                    onShowToast?.invoke(result.message)
                                                }
                                            }
                                        } finally {
                                            ocrBusy = false
                                        }
                                    }
                                },
                            )
                        }
                        if (ocrAvailable) {
                            NotebookToolAction(
                                label = if (viewMode == NotebookPageViewMode.Ink) "Text" else "Ink",
                                isSelected = viewMode == NotebookPageViewMode.Text,
                                onClick = {
                                    viewMode = if (viewMode == NotebookPageViewMode.Ink) {
                                        NotebookPageViewMode.Text
                                    } else {
                                        NotebookPageViewMode.Ink
                                    }
                                },
                            )
                        }
                    }
                    TopBarIconButton(
                        iconText = "🔗",
                        onClick = {
                            onNavigate(Route.RelatedNotes(notebookId = notebookId))
                        },
                        contentDescription = "Related notebooks"
                    )
                    TopBarIconButton(
                        iconText = "📔",
                        onClick = {
                            onNavigate(Route.ChronicleNotebookAppearance(notebookId = notebookId))
                        },
                        contentDescription = "Notebook cover"
                    )
                    TopBarIconButton(
                        iconText = "▦",
                        onClick = {
                            onNavigate(Route.ChronicleNotebookPageSurface(notebookId = notebookId))
                        },
                        contentDescription = "Notebook page style"
                    )
                    TopBarIconButton(
                        iconText = "📄",
                        onClick = { editPageSurface = true },
                        contentDescription = "This page style"
                    )
                    if (editingPage) {
                        TopBarIconButton(
                            iconText = "📄🗑",
                            onClick = { confirmDeletePage = true },
                            contentDescription = "Delete page"
                        )
                    }
                    TopBarIconButton(
                        iconText = "🗑",
                        onClick = { confirmDelete = true },
                        contentDescription = "Delete notebook"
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
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete notebook?") },
                text = {
                    Text(
                        "This permanently deletes \"$notebookId\" and all pages, OCR text, " +
                            "strokes, and search index data."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = false
                            controller.deleteNotebook()
                        },
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text("Cancel")
                    }
                },
            )
        }
        if (confirmDeletePage) {
            val pageLabel = activeNote?.title ?: "this page"
            AlertDialog(
                onDismissRequest = { confirmDeletePage = false },
                title = { Text("Delete page?") },
                text = {
                    Text(
                        "This permanently deletes \"$pageLabel\" and its ink, OCR text, " +
                            "and search index data. Other pages in the notebook are kept."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDeletePage = false
                            controller.deleteCurrentPage()
                        },
                    ) {
                        Text("Delete page")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeletePage = false }) {
                        Text("Cancel")
                    }
                },
            )
        }
        if (isLoading && notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading notebook…", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (showPenSettings &&
                    viewMode == NotebookPageViewMode.Ink &&
                    currentTool == DrawingTool.Pen &&
                    editingPage
                ) {
                    PenSettingsBar(
                        penConfig = penConfig,
                        onWidthChange = { width ->
                            controller.setPenConfig(penConfig.copy(width = width))
                        },
                        onColorChange = { color ->
                            controller.setPenConfig(penConfig.copy(color = color))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DesignSpacing.layoutPaddingMobile, vertical = 4.dp),
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val pagePeek = if (isCompact) 20.dp else 32.dp

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = pagePeek),
                    pageSpacing = 8.dp,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = viewMode == NotebookPageViewMode.Ink && userZoom <= 1.01f,
                ) { pageIndex ->
                    if (pageIndex < notes.size) {
                        val note = notes[pageIndex]
                        key(note.noteId) {
                            val isActive = pagerState.currentPage == pageIndex
                            NotebookHandwrittenPage(
                                notebookId = notebookId,
                                note = note,
                                isActive = isActive,
                                activeTool = currentTool,
                                penConfig = penConfig,
                                userZoom = if (isActive) userZoom else 1f,
                                panX = if (isActive) panX else 0f,
                                panY = if (isActive) panY else 0f,
                                onViewportChanged = { zoom, px, py ->
                                    controller.setUserZoom(zoom)
                                    controller.setPan(px, py)
                                },
                                viewMode = viewMode,
                                ocrText = if (isActive) ocrText else null,
                                ocrBusy = isActive && ocrBusy,
                                topTfIdfTerms = if (isActive) topTfIdfTerms else emptyList(),
                                chronicleCore = chronicleCore,
                                chronicleFileSystem = chronicleFileSystem,
                                notesRoot = notesRoot,
                                storageRoot = storageRoot,
                                configurationSystem = configurationSystem,
                                pageSurfaceSystem = pageSurfaceSystem,
                                showPageSurfaceEditor = isActive && editPageSurface,
                                onPageSurfaceEditorDismiss = { editPageSurface = false },
                                onShowToast = onShowToast,
                                onHandwrittenNoteSaved = onHandwrittenNoteSaved,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        AddPagePaperSheet(
                            notebookId = notebookId,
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
                } // Box
            } // Column
        }
    }
}

@Composable
private fun NotebookHandwrittenPage(
    notebookId: String,
    note: ChronicleNoteMeta,
    isActive: Boolean,
    activeTool: DrawingTool,
    penConfig: PenConfig,
    userZoom: Float,
    panX: Float,
    panY: Float,
    onViewportChanged: (Float, Float, Float) -> Unit,
    viewMode: NotebookPageViewMode,
    ocrText: String?,
    ocrBusy: Boolean,
    topTfIdfTerms: List<Pair<String, Double>>,
    chronicleCore: ChronicleCore?,
    chronicleFileSystem: ChronicleFileSystem?,
    notesRoot: String?,
    storageRoot: String?,
    configurationSystem: IConfigurationSystem?,
    pageSurfaceSystem: IPageSurfaceSystem?,
    showPageSurfaceEditor: Boolean,
    onPageSurfaceEditorDismiss: () -> Unit,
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

    LaunchedEffect(penConfig) {
        handwrittenController.setPenConfig(penConfig)
    }

    val isLoaded by handwrittenController.isLoaded.collectAsState()
    val isReady = handwrittenController.isReady
    val strokes by handwrittenController.strokes.collectAsState()
    val frontmatter by handwrittenController.frontmatter.collectAsState()
    val revisionFlow = remember(pageSurfaceSystem) {
        pageSurfaceSystem?.revision ?: kotlinx.coroutines.flow.MutableStateFlow(0L)
    }
    val surfaceRevision by revisionFlow.collectAsState()
    val pageStyle = remember(frontmatter, surfaceRevision, notebookId, pageSurfaceSystem) {
        val system = pageSurfaceSystem
        if (system == null) {
            PageSurfaceStyle.BuiltIn
        } else {
            system.resolve(
                page = system.pageSpec(frontmatter),
                notebookId = notebookId,
            )
        }
    }

    val editorScope = rememberCoroutineScope()
    val pageEditorController = remember(handwrittenController, pageSurfaceSystem, notebookId) {
        pageSurfaceSystem?.let {
            PageSurfaceSettingsController(
                scopeKind = PageSurfaceScope.Page,
                notebookId = notebookId,
                pageSurfaceSystem = it,
                handwrittenController = handwrittenController,
                coroutineScope = editorScope,
                onShowToast = onShowToast,
                onSaved = onPageSurfaceEditorDismiss,
            )
        }
    }
    LaunchedEffect(showPageSurfaceEditor, pageEditorController) {
        if (showPageSurfaceEditor) pageEditorController?.load()
    }

    if (showPageSurfaceEditor && pageEditorController != null) {
        val draft by pageEditorController.draft.collectAsState()
        val isSaving by pageEditorController.isSaving.collectAsState()
        val importPath by pageEditorController.importPath.collectAsState()
        AlertDialog(
            onDismissRequest = onPageSurfaceEditorDismiss,
            title = { Text("This page style") },
            text = {
                PageSurfaceEditor(
                    scopeKind = PageSurfaceScope.Page,
                    draft = draft,
                    importPath = importPath,
                    isSaving = isSaving,
                    onPattern = pageEditorController::setPattern,
                    onTexture = pageEditorController::setTexture,
                    onPaperColor = pageEditorController::setPaperColor,
                    onImportPathChange = pageEditorController::setImportPath,
                    onImportCustom = pageEditorController::importCustomTexture,
                    onClearCustom = pageEditorController::clearCustomTexture,
                    onResetInherit = pageEditorController::resetToInherit,
                    onSave = pageEditorController::save,
                )
            },
            confirmButton = {
                TextButton(onClick = onPageSurfaceEditorDismiss) { Text("Close") }
            },
        )
    }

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
            viewMode == NotebookPageViewMode.Text && isActive -> {
                NotebookOcrTextPane(
                    text = ocrText,
                    busy = ocrBusy,
                    topTfIdfTerms = topTfIdfTerms,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                DrawingSurface(
                    modifier = Modifier.fillMaxSize(),
                    strokes = strokes,
                    onStrokeCommitted = handwrittenController::onStrokeCommitted,
                    onEraseNear = handwrittenController::eraseNear,
                    tool = activeTool,
                    config = handwrittenController.config,
                    penConfig = penConfig,
                    style = pageStyle,
                    notesRoot = notesRoot,
                    storageRoot = storageRoot,
                    onShowToast = onShowToast,
                    userZoom = userZoom,
                    panX = panX,
                    panY = panY,
                    onViewportChanged = onViewportChanged,
                )
            }
        }
    }
}

@Composable
private fun NotebookOcrTextPane(
    text: String?,
    busy: Boolean,
    topTfIdfTerms: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(ArchivalStudioPalette.PaperIvory)
            .padding(16.dp),
    ) {
        when {
            busy -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            text.isNullOrBlank() -> {
                Text(
                    text = "No OCR text yet — write on the page, wait for autosave (or tap Run OCR), then switch back.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart),
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (topTfIdfTerms.isNotEmpty()) {
                        Text(
                            text = "TF-IDF top terms",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = topTfIdfTerms.joinToString(" · ") { (term, score) ->
                                "$term (${(score * 1000.0).toInt() / 1000.0})"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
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

@Composable
private fun PenSettingsBar(
    penConfig: PenConfig,
    onWidthChange: (Float) -> Unit,
    onColorChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DesignRadius.card))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = "Width ${penConfig.width.toInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = penConfig.width,
            onValueChange = onWidthChange,
            valueRange = 1f..12f,
            steps = 10,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            for (color in PenColorSwatches) {
                val selected = penConfig.color == color
                val borderMod = if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color.toComposeColor())
                        .then(borderMod)
                        .clickable { onColorChange(color) },
                )
            }
        }
    }
}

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
