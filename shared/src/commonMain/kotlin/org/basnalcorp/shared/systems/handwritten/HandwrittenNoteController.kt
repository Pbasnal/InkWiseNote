package org.basnalcorp.shared.systems.handwritten

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNoteMeta
import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readIntOrDefault
private const val STROKES_FILENAME_SUFFIX = ".strokes.json"

class HandwrittenNoteController(
    private val notebookId: String,
    private val noteId: Long,
    private val chronicleCore: ChronicleCore?,
    private val chronicleFileSystem: ChronicleFileSystem?,
    private val notesRoot: String?,
    private val onShowToast: ((String) -> Unit)? = null,
    private val onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)? = null,
    configuration: IConfigurationSystem? = null,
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

    private val _frontmatter = MutableStateFlow<Map<String, String>>(emptyMap())
    val frontmatter: StateFlow<Map<String, String>> = _frontmatter.asStateFlow()

    val config: HandwrittenConfig =
        configuration?.let { HandwrittenConfig.from(it) } ?: HandwrittenConfig.default()

    private val autosaveDebounceMs: Long =
        configuration?.readIntOrDefault(ConfigurationKeys.HANDWRITTEN_AUTOSAVE_DEBOUNCE_MS, 500)?.toLong()
            ?: 500L

    private val _penConfig = MutableStateFlow(
        PenConfig(config.defaultColor, config.defaultThickness)
    )
    val penConfig: StateFlow<PenConfig> = _penConfig.asStateFlow()

    fun setPenConfig(pen: PenConfig) {
        _penConfig.value = pen
    }

    // --- Internal Document Metadata ---
    private var body: String = ""
    private var unknownFrontmatter: Map<String, String> = emptyMap()
    private var expectedLastModified: Long = 0L
    private var lastSavedHash: String = ""
    private var autosaveJob: Job? = null

    /** Saves outlive Compose page scope (dispose must not cancel in-flight writes). */
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val strokesFilePath: String? =
        if (notesRoot.isNullOrBlank()) null else "$notesRoot/$notebookId/$noteId$STROKES_FILENAME_SUFFIX"

    val isReady: Boolean
        get() = chronicleCore != null && chronicleFileSystem != null && !notesRoot.isNullOrBlank()

    /** Toasts must run on Main (Android Toast requires a Looper). */
    private suspend fun toast(message: String) {
        val callback = onShowToast ?: return
        withContext(Dispatchers.Main.immediate) {
            callback(message)
        }
    }

    // --- Actions ---
    fun selectTool(tool: DrawingTool) {
        _currentTool.value = tool
    }

    fun onStrokeCommitted(stroke: Stroke) {
        _strokes.value = _strokes.value + stroke
        scheduleDebouncedAutosave()
    }

    /** Replaces all strokes (e.g. eraser). */
    fun onStrokesUpdated(newStrokes: List<Stroke>) {
        _strokes.value = newStrokes
        scheduleDebouncedAutosave()
    }

    /**
     * Whole-stroke eraser: removes any stroke that has a point within [radius] of (x, y)
     * in logical page coordinates.
     */
    fun eraseNear(x: Float, y: Float, radius: Float) {
        val r2 = radius * radius
        val current = _strokes.value
        val remaining = current.filterNot { stroke ->
            stroke.points.any { p ->
                val dx = p.x - x
                val dy = p.y - y
                dx * dx + dy * dy <= r2
            }
        }
        if (remaining.size != current.size) {
            _strokes.value = remaining
            scheduleDebouncedAutosave()
        }
    }

    suspend fun loadNote(fallbackMeta: ChronicleNoteMeta? = null) {
        if (!isReady || chronicleCore == null || chronicleFileSystem == null) return

        val note = chronicleCore.getNote(notebookId, noteId)
        if (note != null) {
            _title.value = note.title
            body = note.body
            unknownFrontmatter = note.unknownFrontmatter
            _frontmatter.value = note.unknownFrontmatter
            expectedLastModified = note.lastModified
        } else if (fallbackMeta != null) {
            _title.value = fallbackMeta.title
            body = ""
            unknownFrontmatter = emptyMap()
            _frontmatter.value = emptyMap()
            expectedLastModified = fallbackMeta.lastModified
        } else {
            toast("Could not load note metadata")
            return
        }

        if (expectedLastModified == 0L) {
            toast("Note is missing save metadata")
            return
        }

        val path = strokesFilePath ?: return

        val loadedStrokes = if (chronicleFileSystem.exists(path)) {
            StrokeStorage.loadStrokes(chronicleFileSystem, path)
        } else {
            emptyList()
        }
        _strokes.value = loadedStrokes
        lastSavedHash = StrokeStorage.strokesHash(loadedStrokes)
        _isLoaded.value = true
    }

    /**
     * Applies a frontmatter patch (e.g. page surface keys) and persists note metadata.
     * Null values in [patch] remove keys (inherit).
     */
    fun applyFrontmatterPatch(patch: Map<String, String?>) {
        if (!_isLoaded.value || chronicleCore == null) return
        val next = unknownFrontmatter.toMutableMap()
        for ((key, value) in patch) {
            if (value == null) next.remove(key) else next[key] = value
        }
        unknownFrontmatter = next
        _frontmatter.value = next
        persistenceScope.launch {
            saveMetadataOnly()
        }
    }

    private suspend fun saveMetadataOnly() {
        val core = chronicleCore ?: return
        if (expectedLastModified == 0L) return
        val preserveKeys = unknownFrontmatter.toMutableMap().apply {
            put("note_type", "handwritten")
        }
        when (
            val result = core.updateNote(
                noteId = noteId,
                notebookId = notebookId,
                updatedTitle = _title.value,
                updatedBody = body,
                expectedLastModified = expectedLastModified,
                preserveUnknownKeys = preserveKeys,
            )
        ) {
            is ChronicleCommandResult.Success -> {
                expectedLastModified = result.value.lastModified
                unknownFrontmatter = result.value.unknownFrontmatter
                _frontmatter.value = result.value.unknownFrontmatter
                toast("Page style saved")
            }
            is ChronicleCommandResult.Failure ->
                toast("Save failed: ${result.message}")
            is ChronicleCommandResult.FailButRetry ->
                toast("Conflict: ${result.message}")
        }
    }

    private fun scheduleDebouncedAutosave() {
        if (!_isLoaded.value || chronicleCore == null) return
        autosaveJob?.cancel()
        autosaveJob = persistenceScope.launch {
            delay(autosaveDebounceMs)
            saveNow(isAutosave = true)
        }
    }

    fun flushOnDispose() {
        autosaveJob?.cancel()
        if (StrokeStorage.strokesHash(_strokes.value) == lastSavedHash) return
        runBlocking {
            withContext(NonCancellable) {
                saveNow(isAutosave = false)
            }
        }
    }

    private suspend fun saveNow(isAutosave: Boolean, allowConflictRetry: Boolean = true) {
        val core = chronicleCore ?: return
        val fs = chronicleFileSystem ?: return
        val path = strokesFilePath ?: return

        val currentStrokes = _strokes.value
        val newHash = StrokeStorage.strokesHash(currentStrokes)
        if (newHash == lastSavedHash) return

        StrokeStorage.saveStrokes(fs, path, currentStrokes)
        lastSavedHash = newHash

        if (expectedLastModified == 0L) {
            val refreshed = core.getNote(notebookId, noteId)
            if (refreshed != null) {
                expectedLastModified = refreshed.lastModified
                body = refreshed.body
                unknownFrontmatter = refreshed.unknownFrontmatter
                _title.value = refreshed.title
            } else {
                return
            }
        }

        val newBody = setStrokesBlockInBody(body, "$noteId$STROKES_FILENAME_SUFFIX")
        val preserveKeys = unknownFrontmatter.toMutableMap().apply {
            put("note_type", "handwritten")
        }

        when (val result = core.updateNote(
            noteId = noteId,
            notebookId = notebookId,
            updatedTitle = _title.value,
            updatedBody = newBody,
            expectedLastModified = expectedLastModified,
            preserveUnknownKeys = preserveKeys,
        )) {
            is ChronicleCommandResult.Success -> {
                expectedLastModified = result.value.lastModified
                body = newBody
                unknownFrontmatter = result.value.unknownFrontmatter
                _frontmatter.value = result.value.unknownFrontmatter
                onHandwrittenNoteSaved?.invoke(HandwrittenNoteSaved(noteId, notebookId, isAutosave))
                if (!isAutosave) toast("Saved")
            }
            is ChronicleCommandResult.Failure ->
                toast("Save failed: ${result.message}")
            is ChronicleCommandResult.FailButRetry -> {
                if (allowConflictRetry) {
                    val refreshed = core.getNote(notebookId, noteId)
                    if (refreshed != null) {
                        expectedLastModified = refreshed.lastModified
                        body = refreshed.body
                        unknownFrontmatter = refreshed.unknownFrontmatter
                        _frontmatter.value = refreshed.unknownFrontmatter
                        saveNow(isAutosave = isAutosave, allowConflictRetry = false)
                        return
                    }
                }
                toast("Conflict: ${result.message}")
            }
        }
    }
}