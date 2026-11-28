package org.basnalcorp.shared.systems.tfidf

interface ITfIdfSystem {
    suspend fun indexDocument(doc: TfIdfDocument): TfIdfIndexResult
    suspend fun removeDocument(noteId: Long): TfIdfIndexResult
    fun getTfIdf(noteId: Long): Map<String, Double>
    fun getRelatedNoteIds(noteId: Long, minScore: Double = 0.1): Set<Long>
    /** Related note IDs with similarity scores (same algorithm as [getRelatedNoteIds]). */
    fun getRelatedNoteScores(noteId: Long, minScore: Double = 0.1): Map<Long, Double>
    fun needsReindex(noteId: Long, contentHash: String): Boolean
}
