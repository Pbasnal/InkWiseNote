package org.basnalcorp.shared.systems.relations

data class RelatedNotebook(
    val notebookId: String,
    val score: Double,
    val noteCount: Int,
)

sealed class RelationDiscoverResult {
    data class Updated(val relatedNoteCount: Int) : RelationDiscoverResult()
    data object Cleared : RelationDiscoverResult()
    data class Failed(val message: String) : RelationDiscoverResult()
}
