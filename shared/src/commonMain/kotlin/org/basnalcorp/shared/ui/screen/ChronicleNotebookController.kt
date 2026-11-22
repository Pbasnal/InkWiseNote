package org.basnalcorp.shared.ui.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNoteMeta
import org.basnalcorp.shared.systems.handwritten.DrawingTool
import org.basnalcorp.shared.systems.handwritten.setStrokesBlockInBody
import org.basnalcorp.shared.ui.nav.Route
import kotlin.time.Clock

/**
 * Controller for [ChronicleNotebookScreen].
 * Manages the handwritten pages of a Chronicle notebook, page flipping, and adding new pages directly.
 */
class ChronicleNotebookController(
    val notebookId: String,
    val chronicleCore: ChronicleCore?,
    val chronicleFileSystem: ChronicleFileSystem? = null,
    val notesRoot: String? = null,
    val scope: CoroutineScope,
    val onNavigate: (Route) -> Unit,
    val onShowToast: ((String) -> Unit)? = null
) {
    // --- Fine-Grained StateFlows (UI subscribes independently) ---
    private val _notes = MutableStateFlow<List<ChronicleNoteMeta>>(emptyList())
    val notes: StateFlow<List<ChronicleNoteMeta>> = _notes.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentTool = MutableStateFlow(DrawingTool.Pen)
    val currentTool: StateFlow<DrawingTool> = _currentTool.asStateFlow()

    val isReady: Boolean
        get() = chronicleCore != null && chronicleFileSystem != null && !notesRoot.isNullOrBlank()

    fun selectTool(tool: DrawingTool) {
        _currentTool.value = tool
    }

    fun loadNotes(initialSelectedNoteId: Long? = null) {
        val core = chronicleCore ?: run {
            return
        }
        scope.launch {
            _isLoading.value = true
            try {
                val list = core.listNotes(notebookId)
                if (list.isEmpty()) {
                    // Automatically create Page 1 so the user can start writing immediately!
                    addNewHandwrittenPage()
                } else {
                    _notes.value = list
                    if (initialSelectedNoteId != null) {
                        val index = list.indexOfFirst { it.noteId == initialSelectedNoteId }
                        if (index >= 0) {
                            _currentPageIndex.value = index
                        }
                    } else if (_currentPageIndex.value >= list.size) {
                        _currentPageIndex.value = maxOf(0, list.size - 1)
                    }
                }
            } catch (e: Exception) {
                onShowToast?.invoke("Error loading notes: ${e.message}")
            } finally {
                _isLoading.value = false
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
            val body = setStrokesBlockInBody("", "$creationTime.strokes.json")

            when (val result = core.createNote(
                notebookId = notebookId,
                title = title,
                body = body,
                optionalFrontmatter = mapOf(
                    "note_type" to "handwritten",
                    "creation_time" to creationTime.toString()
                )
            )) {
                is ChronicleCommandResult.Success -> {
                    val list = core.listNotes(notebookId)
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
