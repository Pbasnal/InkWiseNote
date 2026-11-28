package org.basnalcorp.shared.systems.query

data class StandingQuery(
    val name: String,
    val wordsToFind: String = "",
    val wordsToIgnore: String = "",
    val createdTimeMillis: Long = 0L,
)

data class QueryHit(
    val noteId: Long,
    val notebookId: String,
    val title: String,
    val matchedTermCount: Int,
)

data class QueryEvaluationResult(
    val queryName: String,
    val hits: List<QueryHit>,
)

sealed class QuerySaveResult {
    data object Saved : QuerySaveResult()
    data class Failed(val message: String) : QuerySaveResult()
}
