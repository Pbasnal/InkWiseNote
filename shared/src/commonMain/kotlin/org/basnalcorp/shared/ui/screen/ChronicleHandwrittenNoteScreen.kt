package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.handwritten.DrawingSurface
import org.basnalcorp.shared.systems.handwritten.DrawingTool
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteController
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.nav.Route

@Composable
fun ChronicleHandwrittenNoteScreen(
    context: LayoutContext,
    notebookId: String,
    noteId: Long,
    chronicleCore: ChronicleCore?,
    chronicleFileSystem: ChronicleFileSystem?,
    notesRoot: String?,
    configurationSystem: IConfigurationSystem? = null,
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

    // 2. Lifecycle triggers delegated to controller
    LaunchedEffect(controller, notebookId, noteId, chronicleCore) {
        val fallback = chronicleCore?.listNotes(notebookId)?.find { it.noteId == noteId }
        controller.loadNote(fallbackMeta = fallback)
    }

    DisposableEffect(controller) {
        onDispose { controller.flushOnDispose() }
    }

    // 3. UI Layout (Scaffold never re-runs when title, tool, or strokes change!)
    Scaffold(
        topBar = {
            NoteEditorTopBar(
                controller = controller,
                onBack = onBack
            )
        }
    ) { padding: PaddingValues ->
        NoteEditorContent(
            controller = controller,
            modifier = Modifier

                .fillMaxSize()
                .padding(padding)
        )
    }
}

@Composable
private fun NoteEditorTopBar(
    controller: HandwrittenNoteController,
    onBack: () -> Unit
) {
    // Only NoteEditorTopBar subscribes to `title` and `currentTool`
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
            ToolActionText(
                label = "Pen",
                isSelected = currentTool == DrawingTool.Pen,
                onClick = { controller.selectTool(DrawingTool.Pen) }
            )
            ToolActionText(
                label = "Eraser",
                isSelected = currentTool == DrawingTool.Eraser,
                onClick = { controller.selectTool(DrawingTool.Eraser) }
            )
        }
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
    // Only NoteEditorContent subscribes to `isLoaded` and `strokes`
    val isLoaded by controller.isLoaded.collectAsState()
    val strokes by controller.strokes.collectAsState()
    val currentTool by controller.currentTool.collectAsState()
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