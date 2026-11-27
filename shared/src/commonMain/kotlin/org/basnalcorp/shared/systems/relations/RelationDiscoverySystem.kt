package org.basnalcorp.shared.systems.relations

import org.basnalcorp.shared.LogLevel
import org.basnalcorp.shared.PlatformLogger
import org.basnalcorp.shared.db.NotesDatabase
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCoreDb
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem

class RelationDiscoverySystem(
    private val db: NotesDatabase,
    private val chronicleDb: ChronicleCoreDb,
    private val tfIdfSystem: ITfIdfSystem,
    private val logger: PlatformLogger,
) : IRelationDiscoverySystem {
    private val tag = "RelationDiscoverySystem"

    override suspend fun discoverForNote(notebookId: String, noteId: Long): RelationDiscoverResult {
        return try {
            val scores = tfIdfSystem.getRelatedNoteScores(noteId)
            db.noteRelationQueries.deleteOutgoingNoteRelations(noteId)
            for ((relatedId, score) in scores) {
                if (relatedId == noteId) continue
                db.noteRelationQueries.insertNoteRelation(
                    note_id = noteId,
                    related_note_id = relatedId,
                    score = score,
                )
            }
            logger.log(
                LogLevel.DEBUG,
                tag,
                "Discovered ${scores.size} relations for note=$noteId notebook=$notebookId",
            )
            if (scores.isEmpty()) RelationDiscoverResult.Cleared
            else RelationDiscoverResult.Updated(relatedNoteCount = scores.size)
        } catch (e: Exception) {
            logger.log(LogLevel.ERROR, tag, "discoverForNote failed: ${e.message}")
            RelationDiscoverResult.Failed(e.message ?: "Relation discovery failed")
        }
    }

    override suspend fun removeForNote(noteId: Long) {
        db.noteRelationQueries.deleteNoteRelationsInvolvingNote(noteId, noteId)
    }

    override fun getRelatedNotebookIds(notebookId: String, minScore: Double): List<RelatedNotebook> {
        val notes = chronicleDb.listNotes(notebookId)
        if (notes.isEmpty()) return emptyList()

        val notebookScores = mutableMapOf<String, Double>()
        val notebookNoteCounts = mutableMapOf<String, Int>()

        for (note in notes) {
            val rows = db.noteRelationQueries
                .getNoteRelationsInvolvingNote(note.noteId, note.noteId)
                .executeAsList()
            for (row in rows) {
                if (row.score < minScore) continue
                val otherNoteId = if (row.note_id == note.noteId) {
                    row.related_note_id
                } else {
                    row.note_id
                }
                if (otherNoteId == note.noteId) continue
                val otherMeta = chronicleDb.getNote(otherNoteId) ?: continue
                if (otherMeta.notebookId == notebookId) continue
                notebookScores[otherMeta.notebookId] =
                    (notebookScores[otherMeta.notebookId] ?: 0.0) + row.score
                notebookNoteCounts[otherMeta.notebookId] =
                    (notebookNoteCounts[otherMeta.notebookId] ?: 0) + 1
            }
        }

        return notebookScores.entries
            .map { (id, score) ->
                RelatedNotebook(
                    notebookId = id,
                    score = score,
                    noteCount = notebookNoteCounts[id] ?: 0,
                )
            }
            .sortedByDescending { it.score }
    }
}
