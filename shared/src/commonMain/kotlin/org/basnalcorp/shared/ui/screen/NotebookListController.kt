package org.basnalcorp.shared.ui.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.domain.SmartNotebook
import org.basnalcorp.shared.state.NotebookListStateHolder
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.nav.sanitizeNotebookName
import kotlin.time.Clock

/**
 * Pure Kotlin controller for [NotebookListScreen], matching the architecture of [org.basnalcorp.shared.systems.handwritten.HandwrittenNoteController].
 * Encapsulates all state flows, coroutine operations, mutation, and navigation triggers.
 */
class NotebookListController(
    private val chronicleCore: ChronicleCore?,
    private val stateHolder: NotebookListStateHolder? = null,
    private val scope: CoroutineScope,
    private val onNavigate: (Route) -> Unit,
    private val onShowToast: ((String) -> Unit)? = null,
    private val configurationSystem: IConfigurationSystem? = null,
    private val notebookDeleteSystem: INotebookDeleteSystem? = null,
) {
    var isChronicle: Boolean = chronicleCore != null || (stateHolder?.isChronicleAvailable == true)

    // --- Fine-Grained StateFlows (UI subscribes independently) ---
    private val _chronicleNotebooks = MutableStateFlow<List<ChronicleNotebook>>(emptyList())
    val chronicleNotebooks: StateFlow<List<ChronicleNotebook>> = _chronicleNotebooks.asStateFlow()

    private val _smartNotebooks = MutableStateFlow<List<SmartNotebook>>(emptyList())
    val smartNotebooks: StateFlow<List<SmartNotebook>> = _smartNotebooks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isEmpty = MutableStateFlow(true)
    val isEmpty: StateFlow<Boolean> = _isEmpty.asStateFlow()

    init {
        // Observe StateHolder if provided to keep state synchronized
        if (stateHolder != null) {
            scope.launch {
                stateHolder.uiState.collect { state ->
                    _chronicleNotebooks.value = state.chronicleNotebooks
                    _smartNotebooks.value = state.smartNotebooks
                    _isEmpty.value = state.isEmpty
                    _isLoading.value = state.isLoading
                }
            }
        }
    }

    // --- Actions ---
    fun loadNotebooks() {
        scope.launch {
            _isLoading.value = true
            if (stateHolder != null) {
                stateHolder.refresh()
            } else if (chronicleCore != null) {
                val list = chronicleCore.listNotebooks().take(10)
                _chronicleNotebooks.value = list
                _isEmpty.value = list.isEmpty()
            } else {
                _isEmpty.value = true
            }
            _isLoading.value = false
        }
    }

    fun createNotebook() {
        if (stateHolder != null) {
            stateHolder.createNotebook(
                onSuccess = { chronicleId ->
                    loadNotebooks()
                    if (chronicleId != null) {
                        onNavigate(
                            Route.ChronicleNotebook(
                                notebookId = chronicleId
                            )
                        )
                    } else {
                        onShowToast?.invoke("Could not create Chronicle notebook")
                    }
                },
                onError = { message ->
                    onShowToast?.invoke(message)
                }
            )
        } else if (chronicleCore != null) {
            scope.launch {
                val name = "notebook-${Clock.System.now().toEpochMilliseconds()}"
                val initialAppearance = configurationSystem?.let {
                    NotebookAppearance.fromLibraryConfiguration(it)
                }
                when (val result = chronicleCore.createNotebook(name, initialAppearance)) {
                    is ChronicleCommandResult.Success -> {
                        loadNotebooks()
                        onNavigate(
                            Route.ChronicleNotebook(
                                notebookId = result.value.notebookId
                            )
                        )
                    }
                    is ChronicleCommandResult.Failure ->
                        onShowToast?.invoke("Error: ${result.message}")
                    is ChronicleCommandResult.FailButRetry ->
                        onShowToast?.invoke("Retry: ${result.message}")
                }
            }
        } else {
            onShowToast?.invoke("Chronicle unavailable")
        }
    }

    fun openChronicleNotebook(notebook: ChronicleNotebook) {
        onNavigate(
            Route.ChronicleNotebook(
                notebookId = notebook.notebookId
            )
        )
    }

    fun openRelatedNotes(notebook: ChronicleNotebook) {
        onNavigate(Route.RelatedNotes(notebookId = notebook.notebookId))
    }

    fun deleteChronicleNotebook(notebook: ChronicleNotebook) {
        scope.launch {
            val deleter = notebookDeleteSystem
            if (deleter == null) {
                onShowToast?.invoke("Delete not available")
                return@launch
            }
            when (val result = deleter.deleteNotebook(notebook.notebookId)) {
                is ChronicleCommandResult.Success -> {
                    if (stateHolder != null) {
                        stateHolder.refreshChronicleNotebooks()
                    } else {
                        loadNotebooks()
                    }
                    onShowToast?.invoke("Deleted ${notebook.notebookId}")
                }
                is ChronicleCommandResult.Failure ->
                    onShowToast?.invoke("Delete failed: ${result.message}")
                is ChronicleCommandResult.FailButRetry ->
                    onShowToast?.invoke("Delete retry: ${result.message}")
            }
        }
    }

    fun renameChronicleNotebook(notebook: ChronicleNotebook, newName: String) {
        val newId = sanitizeNotebookName(newName)
        if (newId == null) {
            onShowToast?.invoke("Invalid notebook name")
            return
        }
        if (newId == notebook.notebookId) return

        scope.launch {
            val renameCore = chronicleCore
            if (renameCore == null) {
                onShowToast?.invoke("Rename not available")
                return@launch
            }
            when (val result = renameCore.renameNotebook(notebook.notebookId, newId)) {
                is ChronicleCommandResult.Success -> {
                    if (stateHolder != null) {
                        stateHolder.refreshChronicleNotebooks()
                    } else {
                        loadNotebooks()
                    }
                    onShowToast?.invoke("Renamed to $newId")
                }
                is ChronicleCommandResult.Failure ->
                    onShowToast?.invoke("Rename failed: ${result.message}")
                is ChronicleCommandResult.FailButRetry ->
                    onShowToast?.invoke("Rename retry: ${result.message}")
            }
        }
    }

    fun openSmartNotebook(notebook: SmartNotebook) {
        onNavigate(Route.SmartNotebook(bookId = notebook.smartBook.bookId))
    }

    companion object {
        /**
         * Factory function to create a [NotebookListController] with static mock data for previews.
         */
        fun preview(
            chronicleNotebooks: List<ChronicleNotebook> = listOf(
                ChronicleNotebook("Research Notes", listOf(1L, 2L, 3L, 4L)),
                ChronicleNotebook("Daily Journal", listOf(10L, 11L)),
                ChronicleNotebook("Project InkWise", listOf(20L, 21L, 22L, 23L, 24L)),
                ChronicleNotebook("Architecture Ideas", listOf(30L))
            ),
            smartNotebooks: List<SmartNotebook> = emptyList(),
            isChronicle: Boolean = true,
            isLoading: Boolean = false,
            isEmpty: Boolean = false,
            scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
        ): NotebookListController {
            val controller = NotebookListController(
                chronicleCore = null,
                stateHolder = null,
                scope = scope,
                onNavigate = {},
                onShowToast = {}
            )
            controller.isChronicle = isChronicle
            controller._chronicleNotebooks.value = chronicleNotebooks
            controller._smartNotebooks.value = smartNotebooks
            controller._isLoading.value = isLoading
            controller._isEmpty.value = isEmpty || (if (isChronicle) chronicleNotebooks.isEmpty() else smartNotebooks.isEmpty())
            return controller
        }
    }
}
