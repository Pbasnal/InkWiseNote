package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.handwritten.DrawingSurface
import org.basnalcorp.shared.systems.handwritten.DrawingTool
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteController
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved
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
import org.basnalcorp.shared.ui.component.PageSurfaceEditor
import org.basnalcorp.shared.ui.component.TopBarIconButton
import org.basnalcorp.shared.ui.component.notebook.NotebookPageViewMode
import org.basnalcorp.shared.ui.component.notebook.WritingToolDock
import org.basnalcorp.shared.ui.component.notebook.writingToolDockTopInset
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.basnalcorp.shared.ui.theme.FigmaChromeTokens

private enum class NoteViewMode {
    Ink,
    Text,
}

@Composable
fun ChronicleHandwrittenNoteScreen(
    context: LayoutContext,
    notebookId: String,
    noteId: Long,
    chronicleCore: ChronicleCore?,
    chronicleFileSystem: ChronicleFileSystem?,
    notesRoot: String?,
    storageRoot: String? = null,
    configurationSystem: IConfigurationSystem? = null,
    ocrSystem: IOcrSystem? = null,
    tfIdfSystem: ITfIdfSystem? = null,
    relationDiscoverySystem: IRelationDiscoverySystem? = null,
    pageSurfaceSystem: IPageSurfaceSystem? = null,
    onBack: () -> Unit,
    onNavigate: (Route) -> Unit,
    onShowToast: ((String) -> Unit)? = null,
    onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)? = null
) {
    val controller = remember(
        notebookId,
        noteId,
        chronicleCore,
        chronicleFileSystem,
        notesRoot,
        configurationSystem,
    ) {
        HandwrittenNoteController(
            notebookId = notebookId,
            noteId = noteId,
            chronicleCore = chronicleCore,
            chronicleFileSystem = chronicleFileSystem,
            notesRoot = notesRoot,
            onShowToast = onShowToast,
            onHandwrittenNoteSaved = onHandwrittenNoteSaved,
            configuration = configurationSystem,
        )
    }

    var viewMode by remember { mutableStateOf(NoteViewMode.Ink) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var ocrBusy by remember { mutableStateOf(false) }
    var topTfIdfTerms by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    var editPageSurface by remember { mutableStateOf(false) }
    var showPenSettings by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val penColorSwatches = listOf(
        0xFF000000L,
        0xFF0000FFL,
        0xFFFF0000L,
        0xFF008000L,
        0xFF6B7280L,
    )

    val pageEditorController = remember(controller, pageSurfaceSystem, notebookId) {
        pageSurfaceSystem?.let {
            PageSurfaceSettingsController(
                scopeKind = PageSurfaceScope.Page,
                notebookId = notebookId,
                pageSurfaceSystem = it,
                handwrittenController = controller,
                coroutineScope = scope,
                onShowToast = onShowToast,
                onSaved = { editPageSurface = false },
            )
        }
    }
    LaunchedEffect(editPageSurface, pageEditorController) {
        if (editPageSurface) pageEditorController?.load()
    }

    fun refreshOcrText() {
        val root = notesRoot
        val system = ocrSystem
        if (root == null || system == null) {
            ocrText = null
            return
        }
        ocrText = system.readSidecar(root, notebookId, noteId)?.text
    }

    fun refreshTfIdfTerms() {
        val system = tfIdfSystem ?: return
        topTfIdfTerms = system.getTfIdf(noteId)
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key to it.value }
    }

    suspend fun indexOcrSidecar(noteId: Long, text: String, contentHash: String): String? {
        val system = tfIdfSystem ?: return null
        return when (
            val result = system.indexDocument(
                TfIdfDocument(
                    noteId = noteId,
                    text = text,
                    contentHash = contentHash,
                    source = TfIdfSource.OcrSidecar,
                )
            )
        ) {
            is TfIdfIndexResult.Indexed -> {
                refreshTfIdfTerms()
                relationDiscoverySystem?.discoverForNote(notebookId, noteId)
                "Indexed ${result.termCount} terms"
            }
            is TfIdfIndexResult.SkippedUnchanged -> {
                refreshTfIdfTerms()
                "TF-IDF already up to date"
            }
            is TfIdfIndexResult.Failed -> "TF-IDF failed: ${result.message}"
            is TfIdfIndexResult.Removed -> null
        }
    }

    LaunchedEffect(controller, notebookId, noteId, chronicleCore) {
        val fallback = chronicleCore?.listNotes(notebookId)?.find { it.noteId == noteId }
        controller.loadNote(fallbackMeta = fallback)
    }

    LaunchedEffect(viewMode, notebookId, noteId, ocrSystem, notesRoot, tfIdfSystem) {
        if (viewMode == NoteViewMode.Text) {
            refreshOcrText()
            refreshTfIdfTerms()
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.flushOnDispose() }
    }

    if (editPageSurface && pageEditorController != null) {
        val draft by pageEditorController.draft.collectAsState()
        val isSaving by pageEditorController.isSaving.collectAsState()
        val importPath by pageEditorController.importPath.collectAsState()
        AlertDialog(
            onDismissRequest = { editPageSurface = false },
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
                TextButton(onClick = { editPageSurface = false }) { Text("Close") }
            },
        )
    }

    val penConfig by controller.penConfig.collectAsState()
    val currentTool by controller.currentTool.collectAsState()
    val ocrAvailable = ocrSystem != null && notesRoot != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NoteEditorTopBar(
                controller = controller,
                onBack = onBack,
                onPageStyleClick = { editPageSurface = true },
            )
        },
        bottomBar = {},
    ) { padding: PaddingValues ->
        val dockMode = if (viewMode == NoteViewMode.Ink) {
            NotebookPageViewMode.Ink
        } else {
            NotebookPageViewMode.Text
        }
        val compactToolDock = context.windowSizeClass != WindowSizeClass.Expanded
        val penSettingsOpen = showPenSettings &&
            dockMode == NotebookPageViewMode.Ink &&
            currentTool == DrawingTool.Pen
        val dockTopInset = writingToolDockTopInset(
            compact = compactToolDock,
            penSettingsVisible = penSettingsOpen,
        )
        val showDock = viewMode == NoteViewMode.Ink || ocrAvailable
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (viewMode) {
                NoteViewMode.Ink -> NoteEditorContent(
                    controller = controller,
                    notebookId = notebookId,
                    notesRoot = notesRoot,
                    storageRoot = storageRoot,
                    pageSurfaceSystem = pageSurfaceSystem,
                    onShowToast = onShowToast,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = if (showDock) dockTopInset else 0.dp),
                )
                NoteViewMode.Text -> OcrTextPane(
                    text = ocrText,
                    busy = ocrBusy,
                    topTfIdfTerms = topTfIdfTerms,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = if (showDock) dockTopInset else 0.dp),
                )
            }
            if (showDock) {
                WritingToolDock(
                    viewMode = dockMode,
                    onViewModeChange = {
                        viewMode = when (it) {
                            NotebookPageViewMode.Ink -> NoteViewMode.Ink
                            NotebookPageViewMode.Text -> NoteViewMode.Text
                        }
                    },
                    currentTool = currentTool,
                    onSelectPen = {
                        controller.selectTool(DrawingTool.Pen)
                        showPenSettings = true
                    },
                    onSelectEraser = {
                        showPenSettings = false
                        controller.selectTool(DrawingTool.Eraser)
                    },
                    penConfig = penConfig,
                    showPenSettings = showPenSettings,
                    onTogglePenSettings = {
                        controller.selectTool(DrawingTool.Pen)
                        showPenSettings = !showPenSettings
                    },
                    onPenWidthChange = { width ->
                        controller.setPenConfig(penConfig.copy(width = width))
                    },
                    onPenColorChange = { color ->
                        controller.setPenConfig(penConfig.copy(color = color))
                    },
                    penColorSwatches = penColorSwatches,
                    userZoom = 1f,
                    onZoomOut = {},
                    onZoomIn = {},
                    onZoomFit = {},
                    ocrAvailable = ocrAvailable,
                    ocrBusy = ocrBusy,
                    onRefreshOcr = {
                        refreshOcrText()
                        refreshTfIdfTerms()
                    },
                    onRunOcr = {
                    val root = notesRoot
                    val system = ocrSystem
                    if (root == null || system == null) {
                        onShowToast?.invoke("OCR not available")
                    } else scope.launch {
                        ocrBusy = true
                        try {
                            when (val result = system.processHandwrittenNote(root, notebookId, noteId)) {
                                is OcrProcessResult.Written -> {
                                    ocrText = result.sidecar.text
                                    val indexMsg = indexOcrSidecar(
                                        noteId = noteId,
                                        text = result.sidecar.text,
                                        contentHash = result.sidecar.strokesHash,
                                    )
                                    onShowToast?.invoke(
                                        if (indexMsg != null) "OCR updated · $indexMsg" else "OCR updated"
                                    )
                                }
                                is OcrProcessResult.SkippedUnchanged -> {
                                    ocrText = result.sidecar.text
                                    refreshTfIdfTerms()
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
                    compact = context.windowSizeClass != WindowSizeClass.Expanded,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 8.dp, end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun NoteEditorTopBar(
    controller: HandwrittenNoteController,
    onBack: () -> Unit,
    onPageStyleClick: () -> Unit,
) {
    val title by controller.title.collectAsState()

    DesignTopAppBar(
        title = title.ifBlank { "Note" },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Text("←", style = MaterialTheme.typography.bodyLarge)
            }
        },
        actions = {
            TopBarIconButton(
                iconText = "Style",
                onClick = onPageStyleClick,
                contentDescription = "This page style",
            )
        },
    )
}

@Composable
private fun ToolActionText(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(8.dp)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun NoteEditorContent(
    controller: HandwrittenNoteController,
    notebookId: String,
    notesRoot: String?,
    storageRoot: String?,
    pageSurfaceSystem: IPageSurfaceSystem?,
    onShowToast: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isLoaded by controller.isLoaded.collectAsState()
    val strokes by controller.strokes.collectAsState()
    val penConfig by controller.penConfig.collectAsState()
    val currentTool by controller.currentTool.collectAsState()
    val frontmatter by controller.frontmatter.collectAsState()
    val revisionFlow = remember(pageSurfaceSystem) {
        pageSurfaceSystem?.revision ?: MutableStateFlow(0L)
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

    if (!isLoaded || !controller.isReady) {
        Text(
            text = "Loading…",
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier
        )
    } else {
        DrawingSurface(
            modifier = modifier,
            strokes = strokes,
            onStrokeCommitted = controller::onStrokeCommitted,
            onEraseNear = controller::eraseNear,
            tool = currentTool,
            config = controller.config,
            penConfig = penConfig,
            style = pageStyle,
            notesRoot = notesRoot,
            storageRoot = storageRoot,
            onShowToast = onShowToast,
        )
    }
}

@Composable
private fun OcrTextPane(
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
