package org.basnalcorp.shared.systems.search

import org.basnalcorp.shared.data.repository.NoteTermFrequencyRepository
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCoreDb
import org.basnalcorp.shared.systems.tfidf.TfIdfTokenizer

class SearchSystem(
    private val termFrequencyRepository: NoteTermFrequencyRepository,
    private val chronicleDb: ChronicleCoreDb,
) : ISearchSystem {

    override fun search(rawQuery: String): SearchQueryResult {
        val trimmed = rawQuery.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) {
            return SearchQueryResult.TooShort(MIN_QUERY_LENGTH)
        }

        val terms = TfIdfTokenizer.extractTerms(trimmed)
        val matchedCounts = mutableMapOf<Long, Int>()
        if (terms.isNotEmpty()) {
            val findHits = termFrequencyRepository.getNoteIdsForTerms(terms.toSet())
            for ((_, noteIds) in findHits) {
                for (noteId in noteIds) {
                    matchedCounts[noteId] = (matchedCounts[noteId] ?: 0) + 1
                }
            }
        }

        val noteHits = matchedCounts.entries
            .mapNotNull { (noteId, count) ->
                val meta = chronicleDb.getNote(noteId) ?: return@mapNotNull null
                SearchNoteHit(
                    noteId = noteId,
                    notebookId = meta.notebookId,
                    title = meta.title.ifBlank { "Note $noteId" },
                    matchedTermCount = count,
                )
            }
            .sortedByDescending { it.matchedTermCount }

        val queryLower = trimmed.lowercase()
        val notebookHits = linkedMapOf<String, SearchNotebookHit>()
        for (notebookId in chronicleDb.listNotebookIdsInDb()) {
            if (notebookId.lowercase().contains(queryLower)) {
                val notes = chronicleDb.listNotes(notebookId)
                notebookHits[notebookId] = SearchNotebookHit(
                    notebookId = notebookId,
                    pageCount = notes.size,
                )
            }
        }
        for (hit in noteHits) {
            if (hit.notebookId !in notebookHits) {
                notebookHits[hit.notebookId] = SearchNotebookHit(
                    notebookId = hit.notebookId,
                    pageCount = chronicleDb.listNotes(hit.notebookId).size,
                )
            }
        }

        return SearchQueryResult.Ok(
            SearchResult(
                query = trimmed,
                notebooks = notebookHits.values.toList(),
                notes = noteHits,
            )
        )
    }

    companion object {
        const val MIN_QUERY_LENGTH = 3
    }
}
