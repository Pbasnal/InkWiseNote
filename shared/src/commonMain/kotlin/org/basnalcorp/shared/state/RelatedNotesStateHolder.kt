package org.basnalcorp.shared.state

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.relations.RelatedNotebook

data class RelatedNotebookItem(
    val notebookId: String,
    val pageCount: Int,
    val score: Double,
)

/**
 * Loads related Chronicle notebooks for [notebookId] via [IRelationDiscoverySystem].
 */
class RelatedNotesStateHolder(
    private val relationDiscoverySystem: IRelationDiscoverySystem,
    private val chronicleCore: ChronicleCore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _rootNotebookId = MutableStateFlow<String?>(null)
    val rootNotebookId: StateFlow<String?> = _rootNotebookId.asStateFlow()

    private val _related = MutableStateFlow<List<RelatedNotebookItem>>(emptyList())
    val related: StateFlow<List<RelatedNotebookItem>> = _related.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun load(notebookId: String) {
        scope.launch {
            _isLoading.value = true
            _rootNotebookId.value = notebookId
            val relatedRows = relationDiscoverySystem.getRelatedNotebookIds(notebookId)
            _related.value = relatedRows.map { row -> row.toItem() }
            _isLoading.value = false
        }
    }

    private suspend fun RelatedNotebook.toItem(): RelatedNotebookItem {
        val notebook: ChronicleNotebook? = chronicleCore.getNotebook(notebookId)
        return RelatedNotebookItem(
            notebookId = notebookId,
            pageCount = notebook?.noteIds?.size ?: noteCount,
            score = score,
        )
    }
}
