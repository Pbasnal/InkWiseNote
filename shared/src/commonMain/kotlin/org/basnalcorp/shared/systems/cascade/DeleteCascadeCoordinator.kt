package org.basnalcorp.shared.systems.cascade

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.basnalcorp.shared.LogLevel
import org.basnalcorp.shared.PlatformLogger
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleEvent
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem

/**
 * Fan-out on Chronicle delete events: clear TF-IDF, relations, and OCR/strokes sidecars.
 * Resolved after first frame (not Koin createdAtStart) so boot is not blocked by DB graph.
 */
class DeleteCascadeCoordinator(
    chronicleCore: ChronicleCore,
    private val tfIdfSystem: ITfIdfSystem,
    private val relationDiscoverySystem: IRelationDiscoverySystem,
    private val ocrSystem: IOcrSystem,
    private val notesRoot: String,
    private val logger: PlatformLogger,
    scope: CoroutineScope,
) {
    private val tag = "DeleteCascadeCoordinator"

    init {
        // #region agent log
        org.basnalcorp.shared.systems.handwritten.agentDebugLog(
            hypothesisId = "H_cascadeStart",
            location = "DeleteCascadeCoordinator.init",
            message = "cascade coordinator listening",
            data = mapOf(
                "runId" to "boot-profile",
                "notesRoot" to notesRoot,
            ),
        )
        // #endregion
        scope.launch {
            chronicleCore.events.collect { event ->
                when (event) {
                    is ChronicleEvent.NoteDeleted ->
                        cleanupNote(event.notebookId, event.noteId, deleteSidecars = true)
                    is ChronicleEvent.NotebookDeleted -> {
                        // Directory delete already removed sidecar files.
                        for (noteId in event.noteIds) {
                            cleanupNote(event.notebookId, noteId, deleteSidecars = false)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private suspend fun cleanupNote(notebookId: String, noteId: Long, deleteSidecars: Boolean) {
        try {
            tfIdfSystem.removeDocument(noteId)
            relationDiscoverySystem.removeForNote(noteId)
            if (deleteSidecars) {
                ocrSystem.deleteSidecars(notesRoot, notebookId, noteId)
            }
            logger.log(LogLevel.DEBUG, tag, "Cascaded delete cleanup for note=$noteId notebook=$notebookId")
        } catch (e: Exception) {
            logger.log(LogLevel.ERROR, tag, "Cascade failed for note=$noteId: ${e.message}")
        }
    }
}
