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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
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
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette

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
    configurationSystem: IConfigurationSystem? = null,
    ocrSystem: IOcrSystem? = null,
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
    val scope = rememberCoroutineScope()

    fun refreshOcrText() {
        val root = notesRoot
        val system = ocrSystem
        if (root == null || system == null) {
            ocrText = null
            return
        }
        ocrText = system.readSidecar(root, notebookId, noteId)?.text
    }

    LaunchedEffect(controller, notebookId, noteId, chronicleCore) {
        val fallback = chronicleCore?.listNotes(notebookId)?.find { it.noteId == noteId }
        controller.loadNote(fallbackMeta = fallback)
    }

    LaunchedEffect(viewMode, notebookId, noteId, ocrSystem, notesRoot) {
        if (viewMode == NoteViewMode.Text) {
            refreshOcrText()
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.flushOnDispose() }
    }

    Scaffold(
        topBar = {
            NoteEditorTopBar(
                controller = controller,
                viewMode = viewMode,
                ocrAvailable = ocrSystem != null && notesRoot != null,
                ocrBusy = ocrBusy,
                onBack = onBack,
                onToggleViewMode = {
                    viewMode = if (viewMode == NoteViewMode.Ink) NoteViewMode.Text else NoteViewMode.Ink
                },
                onRefreshOcr = { refreshOcrText() },
                onRunOcrNow = {
                    val root = notesRoot
                    val system = ocrSystem
                    if (root == null || system == null) {
                        onShowToast?.invoke("OCR not available")
                        return@NoteEditorTopBar
                    }
                    scope.launch {
                        ocrBusy = true
                        try {
                            when (val result = system.processHandwrittenNote(root, notebookId, noteId)) {
                                is OcrProcessResult.Written -> {
                                    ocrText = result.sidecar.text
                                    onShowToast?.invoke("OCR updated")
                                }
                                is OcrProcessResult.SkippedUnchanged -> {
                                    ocrText = result.sidecar.text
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
    ) { padding: PaddingValues ->
        when (viewMode) {
            NoteViewMode.Ink -> NoteEditorContent(
                controller = controller,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
            NoteViewMode.Text -> OcrTextPane(
                text = ocrText,
                busy = ocrBusy,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        }
    }
}

@Composable
private fun NoteEditorTopBar(
    controller: HandwrittenNoteController,
    viewMode: NoteViewMode,
    ocrAvailable: Boolean,
    ocrBusy: Boolean,
    onBack: () -> Unit,
    onToggleViewMode: () -> Unit,
    onRefreshOcr: () -> Unit,
    onRunOcrNow: () -> Unit,
) {
    val title by controller.title.collectAsState()
    val currentTool by controller.currentTool.collectAsState()

    DesignTopAppBar(
        title = title.ifBlank { "Note" },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Text("←", style = MaterialTheme.typography.bodyLarge)
            }
        },
        actions = {
            if (viewMode == NoteViewMode.Ink) {
                ToolActionText(
                    label = "Pen",
                    isSelected = currentTool == DrawingTool.Pen,
                    onClick = { controller.selectTool(DrawingTool.Pen) },
                )
                ToolActionText(
                    label = "Eraser",
                    isSelected = currentTool == DrawingTool.Eraser,
                    onClick = { controller.selectTool(DrawingTool.Eraser) },
                )
            } else if (ocrAvailable) {
                ToolActionText(
                    label = "Refresh",
                    isSelected = false,
                    onClick = onRefreshOcr,
                )
                ToolActionText(
                    label = if (ocrBusy) "OCR…" else "Run OCR",
                    isSelected = false,
                    onClick = { if (!ocrBusy) onRunOcrNow() },
                )
            }
            if (ocrAvailable) {
                ToolActionText(
                    label = if (viewMode == NoteViewMode.Ink) "Text" else "Ink",
                    isSelected = viewMode == NoteViewMode.Text,
                    onClick = onToggleViewMode,
                )
            }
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
    modifier: Modifier = Modifier
) {
    val isLoaded by controller.isLoaded.collectAsState()
    val strokes by controller.strokes.collectAsState()
    val penConfig by controller.penConfig.collectAsState()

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
            config = controller.config,
            penConfig = penConfig,
        )
    }
}

@Composable
private fun OcrTextPane(
    text: String?,
    busy: Boolean,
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
