package org.basnalcorp.shared.ui.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNoteMeta
import org.basnalcorp.shared.systems.chroniclecore.LastOpenedPageStore
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.handwritten.DrawingTool
import org.basnalcorp.shared.systems.handwritten.PenConfig
import org.basnalcorp.shared.systems.handwritten.HandwrittenConfig
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.nav.sanitizeNotebookName
import kotlin.time.Clock

/**
 * Controller for [ChronicleNotebookScreen].
 * Manages the handwritten pages of a Chronicle notebook, page flipping, and adding new pages directly.
 */
class ChronicleNotebookController(
    notebookId: String,
    val chronicleCore: ChronicleCore?,
    val chronicleFileSystem: ChronicleFileSystem? = null,
    val notesRoot: String? = null,
    val scope: CoroutineScope,
    val onNavigate: (Route) -> Unit,
    val onShowToast: ((String) -> Unit)? = null,
    private val onNotebookRenamed: ((oldId: String, newId: String, selectedNoteId: Long?) -> Unit)? = null,
    private val notebookDeleteSystem: INotebookDeleteSystem? = null,
    private val onNotebookDeleted: (() -> Unit)? = null,
    private val configurationSystem: IConfigurationSystem? = null,
) {
    private val lastOpenedPageStore = LastOpenedPageStore(configurationSystem)
    private val handwrittenConfig: HandwrittenConfig =
        configurationSystem?.let { HandwrittenConfig.from(it) } ?: HandwrittenConfig.default()
    private val _notebookId = MutableStateFlow(notebookId)
    val notebookId: StateFlow<String> = _notebookId.asStateFlow()

    // --- Fine-Grained StateFlows (UI subscribes independently) ---
    private val _notes = MutableStateFlow<List<ChronicleNoteMeta>>(emptyList())
    val notes: StateFlow<List<ChronicleNoteMeta>> = _notes.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentTool = MutableStateFlow(DrawingTool.Pen)
    val currentTool: StateFlow<DrawingTool> = _currentTool.asStateFlow()

    private val _penConfig = MutableStateFlow(
        PenConfig(handwrittenConfig.defaultColor, handwrittenConfig.defaultThickness)
    )
    val penConfig: StateFlow<PenConfig> = _penConfig.asStateFlow()

    private val _userZoom = MutableStateFlow(1f)
    val userZoom: StateFlow<Float> = _userZoom.asStateFlow()

    private val _panX = MutableStateFlow(0f)
    val panX: StateFlow<Float> = _panX.asStateFlow()

    private val _panY = MutableStateFlow(0f)
    val panY: StateFlow<Float> = _panY.asStateFlow()

    val isReady: Boolean
        get() = chronicleCore != null && chronicleFileSystem != null && !notesRoot.isNullOrBlank()

    fun selectTool(tool: DrawingTool) {
        _currentTool.value = tool
    }

    fun setPenConfig(config: PenConfig) {
        _penConfig.value = config
        val cfg = configurationSystem ?: return
        cfg.saveUserConfig(
            org.basnalcorp.shared.systems.configurations.ConfigurationKeys.HANDWRITTEN_PEN_COLOR,
            HandwrittenConfig.encodePenColor(config.color),
        )
        cfg.saveUserConfig(
            org.basnalcorp.shared.systems.configurations.ConfigurationKeys.HANDWRITTEN_PEN_WIDTH,
            config.width,
        )
        cfg.commitUserChanges()
    }

    fun setUserZoom(zoom: Float) {
        _userZoom.value = zoom.coerceIn(MIN_USER_ZOOM, MAX_USER_ZOOM)
    }

    fun setPan(x: Float, y: Float) {
        _panX.value = x
        _panY.value = y
    }

    fun resetZoom() {
        _userZoom.value = 1f
        _panX.value = 0f
        _panY.value = 0f
    }

    fun rememberLastOpenedPage(noteId: Long) {
        lastOpenedPageStore.set(_notebookId.value, noteId)
    }

    fun loadNotes(initialSelectedNoteId: Long? = null) {
        val core = chronicleCore ?: run {
            return
        }
        val id = _notebookId.value
        scope.launch {
            _isLoading.value = true
            try {
                val list = core.listNotes(id)
                if (list.isEmpty()) {
                    // Automatically create Page 1 so the user can start writing immediately!
                    addNewHandwrittenPage()
                } else {
                    _notes.value = list
                    if (initialSelectedNoteId != null) {
                        val index = list.indexOfFirst { it.noteId == initialSelectedNoteId }
                        if (index >= 0) {
                            _currentPageIndex.value = index
                        } else {
                            _currentPageIndex.value = list.lastIndex
                        }
                    } else {
                        // Pages are oldest-first; open on the newest page.
                        _currentPageIndex.value = list.lastIndex
                    }
                }
            } catch (e: Exception) {
                onShowToast?.invoke("Error loading notes: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun renameNotebook(newName: String) {
        val core = chronicleCore ?: run {
            onShowToast?.invoke("Rename not available")
            return
        }
        val newId = sanitizeNotebookName(newName) ?: run {
            onShowToast?.invoke("Invalid notebook name")
            return
        }
        val oldId = _notebookId.value
        if (newId == oldId) return
        scope.launch {
            when (val result = core.renameNotebook(oldId, newId)) {
                is ChronicleCommandResult.Success -> {
                    lastOpenedPageStore.renameNotebook(oldId, newId)
                    _notebookId.value = newId
                    val selectedNoteId = _notes.value.getOrNull(_currentPageIndex.value)?.noteId
                    onNotebookRenamed?.invoke(oldId, newId, selectedNoteId)
                    onShowToast?.invoke("Renamed to $newId")
                }
                is ChronicleCommandResult.Failure ->
                    onShowToast?.invoke("Rename failed: ${result.message}")
                is ChronicleCommandResult.FailButRetry ->
                    onShowToast?.invoke("Rename retry: ${result.message}")
            }
        }
    }

    fun deleteNotebook() {
        val deleter = notebookDeleteSystem ?: run {
            onShowToast?.invoke("Delete not available")
            return
        }
        val id = _notebookId.value
        scope.launch {
            when (val result = deleter.deleteNotebook(id)) {
                is ChronicleCommandResult.Success -> {
                    onShowToast?.invoke("Deleted $id")
                    onNotebookDeleted?.invoke() ?: onNavigate(Route.Home)
                }
                is ChronicleCommandResult.Failure ->
                    onShowToast?.invoke("Delete failed: ${result.message}")
                is ChronicleCommandResult.FailButRetry ->
                    onShowToast?.invoke("Delete retry: ${result.message}")
            }
        }
    }

    /**
     * Deletes the currently selected handwritten page.
     * Sidecar cleanup (strokes/OCR/TF-IDF) is handled by [org.basnalcorp.shared.systems.cascade.DeleteCascadeCoordinator].
     */
    fun deleteCurrentPage() {
        val core = chronicleCore ?: run {
            onShowToast?.invoke("Chronicle core not ready")
            return
        }
        val deletedIndex = _currentPageIndex.value
        val note = _notes.value.getOrNull(deletedIndex) ?: run {
            onShowToast?.invoke("No page to delete")
            return
        }
        val id = _notebookId.value
        scope.launch {
            when (
                val result = core.deleteNote(
                    noteId = note.noteId,
                    notebookId = id,
                    expectedLastModified = note.lastModified,
                )
            ) {
                is ChronicleCommandResult.Success -> {
                    val list = core.listNotes(id)
                    _notes.value = list
                    if (list.isEmpty()) {
                        addNewHandwrittenPage()
                        onShowToast?.invoke("Page deleted")
                    } else {
                        val nextIndex = nextPageIndexAfterDelete(deletedIndex, list.size)
                            .coerceIn(0, list.lastIndex)
                        _currentPageIndex.value = nextIndex
                        list.getOrNull(nextIndex)?.noteId?.let { rememberLastOpenedPage(it) }
                        onShowToast?.invoke("Page deleted")
                    }
                }
                is ChronicleCommandResult.Failure ->
                    onShowToast?.invoke("Delete page failed: ${result.message}")
                is ChronicleCommandResult.FailButRetry -> {
                    onShowToast?.invoke("Delete page retry: ${result.message}")
                    try {
                        _notes.value = core.listNotes(id)
                    } catch (_: Exception) {
                        // keep current list
                    }
                }
            }
        }
    }

    fun selectPage(index: Int) {
        val count = _notes.value.size
        if (count > 0) {
            _currentPageIndex.value = index.coerceIn(0, count - 1)
        }
    }

    fun previousPage() {
        if (_currentPageIndex.value > 0) {
            _currentPageIndex.value -= 1
        }
    }

    fun nextPage() {
        if (_currentPageIndex.value < _notes.value.size - 1) {
            _currentPageIndex.value += 1
        }
    }

    fun addNewHandwrittenPage() {
        val core = chronicleCore ?: run {
            onShowToast?.invoke("Chronicle core not ready")
            return
        }
        scope.launch {
            val creationTime = Clock.System.now().toEpochMilliseconds()
            val pageNumber = _notes.value.size + 1
            val title = "Page $pageNumber"
            val id = _notebookId.value
            when (val result = core.createNote(
                notebookId = id,
                title = title,
                body = "",
                optionalFrontmatter = mapOf(
                    "note_type" to "handwritten",
                    "creation_time" to creationTime.toString()
                )
            )) {
                is ChronicleCommandResult.Success -> {
                    val list = core.listNotes(id)
                    _notes.value = list
                    val newIndex = list.indexOfFirst { it.noteId == result.value.noteId }
                    if (newIndex >= 0) {
                        _currentPageIndex.value = newIndex
                    } else {
                        _currentPageIndex.value = maxOf(0, list.size - 1)
                    }
                }
                is ChronicleCommandResult.Failure ->
                    onShowToast?.invoke("Failed to add page: ${result.message}")
                is ChronicleCommandResult.FailButRetry ->
                    onShowToast?.invoke("Retry adding page: ${result.message}")
            }
        }
    }

    companion object {
        const val MIN_USER_ZOOM = 1f
        const val MAX_USER_ZOOM = 4f

        /**
         * After deleting [deletedIndex], choose the page to show given [newSize] remaining pages.
         * Prefers the previous page; otherwise index 0. Returns -1 when [newSize] is 0 (caller should add a page).
         */
        fun nextPageIndexAfterDelete(deletedIndex: Int, newSize: Int): Int {
            if (newSize <= 0) return -1
            return if (deletedIndex > 0) {
                (deletedIndex - 1).coerceAtMost(newSize - 1)
            } else {
                0
            }
        }

        fun preview(
            notebookId: String = "Research Notes",
            notes: List<ChronicleNoteMeta> = listOf(
                ChronicleNoteMeta(1L, "Research Notes", "Page 1", 1000L, 1000L, ""),
                ChronicleNoteMeta(2L, "Research Notes", "Page 2", 2000L, 2000L, ""),
                ChronicleNoteMeta(3L, "Research Notes", "Page 3", 3000L, 3000L, "")
            ),
            scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
        ): ChronicleNotebookController {
            val controller = ChronicleNotebookController(
                notebookId = notebookId,
                chronicleCore = null,
                chronicleFileSystem = null,
                notesRoot = null,
                scope = scope,
                onNavigate = {},
                onShowToast = {}
            )
            controller._notes.value = notes
            return controller
        }
    }
}
