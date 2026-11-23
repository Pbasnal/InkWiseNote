package org.basnalcorp.shared.state

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.data.repository.SmartNotebookRepository
import org.basnalcorp.shared.domain.SmartNotebook
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import kotlin.time.Clock

/**
 * UI State for the notebook list screen.
 */
data class NotebookListUiState(
    val isChronicle: Boolean = false,
    val chronicleNotebooks: List<ChronicleNotebook> = emptyList(),
    val smartNotebooks: List<SmartNotebook> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val isEmpty: Boolean
        get() = if (isChronicle) chronicleNotebooks.isEmpty() else smartNotebooks.isEmpty()
}

/**
 * Shared state holder for the notebook list screen.
 * Encapsulates data flow and business logic (fetching notebooks, creating notebooks).
 * When [chronicleCore] is available, manages Chronicle notebooks; otherwise falls back to [SmartNotebookRepository].
 */
class NotebookListStateHolder(
    private val smartNotebookRepository: SmartNotebookRepository,
    private val chronicleCore: ChronicleCore?,
    private val configurationSystem: IConfigurationSystem?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val isChronicleAvailable: Boolean = chronicleCore != null

    /** Legacy: all SmartNotebooks (used when Chronicle is not available). */
    val notebooks: Flow<List<SmartNotebook>> = flow {
        emit(smartNotebookRepository.getAll())
    }

    private val _chronicleNotebooks = MutableStateFlow<List<ChronicleNotebook>>(emptyList())
    /** First 10 Chronicle notebooks for the home list. Call [refreshChronicleNotebooks] or [refresh] to update. */
    val chronicleNotebooks: StateFlow<List<ChronicleNotebook>> = _chronicleNotebooks.asStateFlow()

    private val _uiState = MutableStateFlow(
        NotebookListUiState(isChronicle = chronicleCore != null)
    )
    /** StateFlow stream of UI state for screens and components. */
    val uiState: StateFlow<NotebookListUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /**
     * Refreshes the notebook list depending on whether Chronicle is active or legacy repository is used.
     */
    fun refresh() {
        scope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            if (chronicleCore != null) {
                val list = chronicleCore.listNotebooks().take(10)
                _chronicleNotebooks.value = list
                _uiState.value = _uiState.value.copy(
                    chronicleNotebooks = list,
                    isLoading = false
                )
            } else {
                val list = smartNotebookRepository.getAll()
                _uiState.value = _uiState.value.copy(
                    smartNotebooks = list,
                    isLoading = false
                )
            }
        }
    }

    /**
     * Refresh chronicle notebooks list.
     */
    fun refreshChronicleNotebooks() {
        if (chronicleCore == null) return
        scope.launch {
            val list = chronicleCore.listNotebooks().take(10)
            _chronicleNotebooks.value = list
            _uiState.value = _uiState.value.copy(
                chronicleNotebooks = list
            )
        }
    }

    /**
     * Creates a new notebook.
     * When Chronicle is enabled, invokes [ChronicleCore.createNotebook] and invokes [onSuccess] with the notebook ID.
     * When in legacy mode, invokes [onSuccess] with null to navigate to standard note initialization.
     */
    fun createNotebook(
        onSuccess: (chronicleNotebookId: String?) -> Unit,
        onError: (message: String) -> Unit
    ) {
        if (chronicleCore != null) {
            scope.launch {
                val name = "notebook-${Clock.System.now().toEpochMilliseconds()}"
                val initialAppearance = configurationSystem?.let {
                    NotebookAppearance.fromLibraryConfiguration(it)
                }
                when (val result = chronicleCore.createNotebook(name, initialAppearance)) {
                    is ChronicleCommandResult.Success -> {
                        refreshChronicleNotebooks()
                        onSuccess(result.value.notebookId)
                    }
                    is ChronicleCommandResult.Failure -> {
                        val message = "Error: ${result.message}"
                        _uiState.value = _uiState.value.copy(error = message)
                        onError(message)
                    }
                    is ChronicleCommandResult.FailButRetry -> {
                        val message = "Retry: ${result.message}"
                        _uiState.value = _uiState.value.copy(error = message)
                        onError(message)
                    }
                }
            }
        } else {
            onSuccess(null)
        }
    }
}
