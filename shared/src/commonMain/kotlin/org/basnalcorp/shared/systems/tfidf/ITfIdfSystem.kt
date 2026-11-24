package org.basnalcorp.shared.systems.tfidf

interface ITfIdfSystem {
    suspend fun indexDocument(doc: TfIdfDocument): TfIdfIndexResult
    suspend fun removeDocument(noteId: Long): TfIdfIndexResult
    fun getTfIdf(noteId: Long): Map<String, Double>
    fun getRelatedNoteIds(noteId: Long, minScore: Double = 0.1): Set<Long>
    fun needsReindex(noteId: Long, contentHash: String): Boolean
}
