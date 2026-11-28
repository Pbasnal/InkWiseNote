package org.basnalcorp.shared.state

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import kotlin.time.Clock

/**
 * UI State for the notebook list screen (Chronicle-only).
 */
data class NotebookListUiState(
    val chronicleNotebooks: List<ChronicleNotebook> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val isEmpty: Boolean
        get() = chronicleNotebooks.isEmpty()
}

/**
 * Shared state holder for the Chronicle notebook list screen.
 */
class NotebookListStateHolder(
    private val chronicleCore: ChronicleCore?,
    private val configurationSystem: IConfigurationSystem?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val isChronicleAvailable: Boolean = chronicleCore != null

    private val _chronicleNotebooks = MutableStateFlow<List<ChronicleNotebook>>(emptyList())
    val chronicleNotebooks: StateFlow<List<ChronicleNotebook>> = _chronicleNotebooks.asStateFlow()

    // Start loading so reportFullyDrawn waits for the first refresh (init calls refresh()).
    private val _uiState = MutableStateFlow(NotebookListUiState(isLoading = true))
    val uiState: StateFlow<NotebookListUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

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
                _uiState.value = _uiState.value.copy(
                    chronicleNotebooks = emptyList(),
                    isLoading = false,
                    error = "Chronicle unavailable",
                )
            }
        }
    }

    fun refreshChronicleNotebooks() {
        if (chronicleCore == null) return
        scope.launch {
            val list = chronicleCore.listNotebooks().take(10)
            _chronicleNotebooks.value = list
            _uiState.value = _uiState.value.copy(chronicleNotebooks = list)
        }
    }

    fun createNotebook(
        onSuccess: (chronicleNotebookId: String?) -> Unit,
        onError: (message: String) -> Unit
    ) {
        if (chronicleCore == null) {
            onError("Chronicle unavailable")
            return
        }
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
    }
}
