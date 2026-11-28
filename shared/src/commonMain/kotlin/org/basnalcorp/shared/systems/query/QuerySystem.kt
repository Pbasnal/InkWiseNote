package org.basnalcorp.shared.systems.query

import kotlinx.datetime.Clock
import org.basnalcorp.shared.data.repository.NoteTermFrequencyRepository
import org.basnalcorp.shared.data.repository.QueryRepository
import org.basnalcorp.shared.domain.Query
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCoreDb
import org.basnalcorp.shared.systems.tfidf.TfIdfTokenizer

class QuerySystem(
    private val queryRepository: QueryRepository,
    private val termFrequencyRepository: NoteTermFrequencyRepository,
    private val chronicleDb: ChronicleCoreDb,
) : IQuerySystem {

    override suspend fun save(query: StandingQuery): QuerySaveResult {
        val name = query.name.trim()
        if (name.isBlank()) return QuerySaveResult.Failed("Name required")
        val created = if (query.createdTimeMillis > 0L) {
            query.createdTimeMillis
        } else {
            Clock.System.now().toEpochMilliseconds()
        }
        return try {
            queryRepository.insertOrReplace(
                Query(
                    name = name,
                    wordsToFind = query.wordsToFind.trim().ifBlank { null },
                    wordsToIgnore = query.wordsToIgnore.trim().ifBlank { null },
                    createdTimeMillis = created,
                )
            )
            QuerySaveResult.Saved
        } catch (e: Exception) {
            QuerySaveResult.Failed(e.message ?: "Save failed")
        }
    }

    override suspend fun delete(name: String) {
        queryRepository.delete(name)
    }

    override fun listQueries(): List<StandingQuery> =
        queryRepository.getAll().map { it.toStanding() }

    override fun getQuery(name: String): StandingQuery? =
        queryRepository.get(name)?.toStanding()

    override fun evaluate(name: String): QueryEvaluationResult {
        val query = queryRepository.get(name) ?: return QueryEvaluationResult(name, emptyList())
        val findTerms = parseTerms(query.wordsToFind)
        if (findTerms.isEmpty()) return QueryEvaluationResult(name, emptyList())
        val ignoreTerms = parseTerms(query.wordsToIgnore)

        val findHits = termFrequencyRepository.getNoteIdsForTerms(findTerms)
        val matchedCounts = mutableMapOf<Long, Int>()
        for ((_, noteIds) in findHits) {
            for (noteId in noteIds) {
                matchedCounts[noteId] = (matchedCounts[noteId] ?: 0) + 1
            }
        }

        val ignoredNoteIds = if (ignoreTerms.isEmpty()) {
            emptySet()
        } else {
            termFrequencyRepository.getNoteIdsForTerms(ignoreTerms).values.flatten().toSet()
        }

        val hits = matchedCounts.entries
            .asSequence()
            .filter { (noteId, _) -> noteId !in ignoredNoteIds }
            .mapNotNull { (noteId, count) ->
                val meta = chronicleDb.getNote(noteId) ?: return@mapNotNull null
                QueryHit(
                    noteId = noteId,
                    notebookId = meta.notebookId,
                    title = meta.title.ifBlank { "Note $noteId" },
                    matchedTermCount = count,
                )
            }
            .sortedByDescending { it.matchedTermCount }
            .toList()

        return QueryEvaluationResult(queryName = name, hits = hits)
    }

    private fun parseTerms(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .flatMap { TfIdfTokenizer.extractTerms(it) }
            .toSet()
    }

    private fun Query.toStanding() = StandingQuery(
        name = name,
        wordsToFind = wordsToFind.orEmpty(),
        wordsToIgnore = wordsToIgnore.orEmpty(),
        createdTimeMillis = createdTimeMillis,
    )
}
