package org.basnalcorp.shared.systems.relations

interface IRelationDiscoverySystem {
    suspend fun discoverForNote(notebookId: String, noteId: Long): RelationDiscoverResult
    suspend fun removeForNote(noteId: Long)
    fun getRelatedNotebookIds(notebookId: String, minScore: Double = 0.1): List<RelatedNotebook>
}
