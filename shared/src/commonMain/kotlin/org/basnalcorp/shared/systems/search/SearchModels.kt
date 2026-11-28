package org.basnalcorp.shared.systems.search

data class SearchNoteHit(
    val noteId: Long,
    val notebookId: String,
    val title: String,
    val matchedTermCount: Int,
)

data class SearchNotebookHit(
    val notebookId: String,
    val pageCount: Int,
)

data class SearchResult(
    val query: String,
    val notebooks: List<SearchNotebookHit>,
    val notes: List<SearchNoteHit>,
)

sealed class SearchQueryResult {
    data class Ok(val result: SearchResult) : SearchQueryResult()
    data class TooShort(val minLength: Int = 3) : SearchQueryResult()
}
