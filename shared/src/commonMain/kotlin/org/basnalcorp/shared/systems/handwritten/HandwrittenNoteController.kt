package org.basnalcorp.shared.systems.handwritten

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem

private const val AUTOSAVE_DEBOUNCE_MS = 500L
private const val STROKES_FILENAME_SUFFIX = ".strokes.json"

class HandwrittenNoteController(
    private val notebookId: String,
    private val noteId: Long,
    private val chronicleCore: ChronicleCore?,
    private val chronicleFileSystem: ChronicleFileSystem?,
    private val notesRoot: String?,
    private val scope: CoroutineScope,
    private val onShowToast: ((String) -> Unit)? = null,
    private val onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)? = null
) {
    // --- Fine-Grained StateFlows (UI subscribes independently) ---
    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _currentTool = MutableStateFlow(DrawingTool.Pen)
    val currentTool: StateFlow<DrawingTool> = _currentTool.asStateFlow()

    private val _strokes = MutableStateFlow<List<Stroke>>(emptyList())
    val strokes: StateFlow<List<Stroke>> = _strokes.asStateFlow()

    val config: HandwrittenConfig = HandwrittenConfig.default()

    private val _penConfig = MutableStateFlow(
        PenConfig(config.defaultColor, config.defaultThickness)
    )
    val penConfig: StateFlow<PenConfig> = _penConfig.asStateFlow()

    // --- Internal Document Metadata ---
    private var body: String = ""
    private var expectedLastModified: Long = 0L
    private var lastSavedHash: String = ""
    private var autosaveJob: Job? = null

    private val strokesFilePath: String? =
        if (notesRoot.isNullOrBlank()) null else "$notesRoot/$notebookId/$noteId$STROKES_FILENAME_SUFFIX"

    val isReady: Boolean
        get() = chronicleCore != null && chronicleFileSystem != null && !notesRoot.isNullOrBlank()

    // --- Actions ---
    fun selectTool(tool: DrawingTool) {
        _currentTool.value = tool
    }

    fun onStrokesUpdated(newStrokes: List<Stroke>) {
        _strokes.value = newStrokes
        scheduleDebouncedAutosave()
    }

    suspend fun loadNote() {
        if (!isReady || chronicleCore == null || chronicleFileSystem == null) return

        val note = chronicleCore.getNote(notebookId, noteId) ?: run {
            _isLoaded.value = true
            return
        }

        _title.value = note.title
        body = note.body
        expectedLastModified = note.lastModified
        parseStrokesBlock(note.body)

        val path = strokesFilePath ?: run {
            _isLoaded.value = true
            return
        }

        if (!chronicleFileSystem.exists(path)) {
            StrokeStorage.saveStrokes(chronicleFileSystem, path, emptyList())
        }

        val loadedStrokes = StrokeStorage.loadStrokes(chronicleFileSystem, path)
        _strokes.value = loadedStrokes
        lastSavedHash = StrokeStorage.strokesHash(loadedStrokes)
        _isLoaded.value = true
    }

    private fun scheduleDebouncedAutosave() {
        if (!_isLoaded.value || chronicleCore == null) return
        autosaveJob?.cancel()
        autosaveJob = scope.launch {
            delay(AUTOSAVE_DEBOUNCE_MS)
            saveNow(isAutosave = true)
        }
    }

    fun flushOnDispose() {
        autosaveJob?.cancel()
        if (StrokeStorage.strokesHash(_strokes.value) != lastSavedHash) {
            scope.launch {
                // NonCancellable guarantees disk write finishes even as UI scope tears down
                withContext(NonCancellable) {
                    saveNow(isAutosave = false)
                }
            }
        }
    }

    private suspend fun saveNow(isAutosave: Boolean) {
        val core = chronicleCore ?: return
        val fs = chronicleFileSystem ?: return
        val path = strokesFilePath ?: return
        if (expectedLastModified == 0L) return

        val currentStrokes = _strokes.value
        val newHash = StrokeStorage.strokesHash(currentStrokes)
        if (newHash == lastSavedHash) return

        StrokeStorage.saveStrokes(fs, path, currentStrokes)
        val newBody = setStrokesBlockInBody(body, "$noteId$STROKES_FILENAME_SUFFIX")

        when (val result = core.updateNote(
            noteId = noteId,
            notebookId = notebookId,
            updatedTitle = _title.value,
            updatedBody = newBody,
            expectedLastModified = expectedLastModified,
            preserveUnknownKeys = mapOf("note_type" to "handwritten")
        )) {
            is ChronicleCommandResult.Success -> {
                expectedLastModified = result.value.lastModified
                body = newBody
                lastSavedHash = newHash
                onHandwrittenNoteSaved?.invoke(HandwrittenNoteSaved(noteId, notebookId, isAutosave))
                if (!isAutosave) onShowToast?.invoke("Saved")
            }
            is ChronicleCommandResult.Failure ->
                onShowToast?.invoke("Save failed: ${result.message}")
            is ChronicleCommandResult.FailButRetry ->
                onShowToast?.invoke("Conflict: ${result.message}")
        }
    }
}