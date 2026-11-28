package org.basnalcorp.shared.systems.tfidf

import kotlinx.datetime.Clock
import org.basnalcorp.shared.LogLevel
import org.basnalcorp.shared.PlatformLogger
import org.basnalcorp.shared.db.NotesDatabase
import org.basnalcorp.shared.tfidf.NoteTfIdfLogic

class TfIdfSystem(
    private val db: NotesDatabase,
    private val logic: NoteTfIdfLogic,
    private val logger: PlatformLogger,
) : ITfIdfSystem {
    private val tag = "TfIdfSystem"

    override suspend fun indexDocument(doc: TfIdfDocument): TfIdfIndexResult {
        return try {
            val existing = db.noteTfIdfStateQueries.getState(doc.noteId).executeAsOneOrNull()
            if (existing != null && existing.content_hash == doc.contentHash) {
                logger.log(LogLevel.DEBUG, tag, "Skip unchanged noteId=${doc.noteId}")
                return TfIdfIndexResult.SkippedUnchanged
            }

            val terms = TfIdfTokenizer.extractTerms(doc.text)
            logic.addOrUpdateNote(doc.noteId, terms)
            db.noteTfIdfStateQueries.upsertState(
                note_id = doc.noteId,
                content_hash = doc.contentHash,
                source = doc.source.name,
                indexed_at = Clock.System.now().toEpochMilliseconds(),
            )
            logger.log(
                LogLevel.DEBUG,
                tag,
                "Indexed noteId=${doc.noteId} terms=${terms.size} source=${doc.source}",
            )
            TfIdfIndexResult.Indexed(termCount = terms.size)
        } catch (e: Exception) {
            logger.log(LogLevel.ERROR, tag, "indexDocument failed: ${e.message}")
            TfIdfIndexResult.Failed(e.message ?: "TF-IDF index failed")
        }
    }

    override suspend fun removeDocument(noteId: Long): TfIdfIndexResult {
        return try {
            logic.deleteDocument(noteId)
            db.noteTfIdfStateQueries.deleteState(noteId)
            TfIdfIndexResult.Removed
        } catch (e: Exception) {
            logger.log(LogLevel.ERROR, tag, "removeDocument failed: ${e.message}")
            TfIdfIndexResult.Failed(e.message ?: "TF-IDF remove failed")
        }
    }

    override fun getTfIdf(noteId: Long): Map<String, Double> = logic.getTfIdf(noteId)

    override fun getRelatedNoteIds(noteId: Long, minScore: Double): Set<Long> =
        getRelatedNoteScores(noteId, minScore).keys

    override fun getRelatedNoteScores(noteId: Long, minScore: Double): Map<Long, Double> {
        val tfidf = getTfIdf(noteId)
        if (tfidf.isEmpty()) return emptyMap()
        val termNoteIds = logic.getRelatedDocuments(tfidf.keys)
        val scores = mutableMapOf<Long, Double>()
        for ((term, noteIds) in termNoteIds) {
            val weight = tfidf[term] ?: continue
            for (otherId in noteIds) {
                if (otherId == noteId) continue
                scores[otherId] = (scores[otherId] ?: 0.0) + weight
            }
        }
        return scores.filterValues { it >= minScore }
    }

    override fun needsReindex(noteId: Long, contentHash: String): Boolean {
        val existing = db.noteTfIdfStateQueries.getState(noteId).executeAsOneOrNull()
        return existing == null || existing.content_hash != contentHash
    }
}
