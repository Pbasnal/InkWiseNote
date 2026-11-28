package org.basnalcorp.shared.systems.cascade

import org.basnalcorp.shared.LogLevel
import org.basnalcorp.shared.PlatformLogger
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem

class NotebookDeleteSystem(
    private val chronicleCore: ChronicleCore,
    private val fileSystem: ChronicleFileSystem,
    private val notesRoot: String,
    private val tfIdfSystem: ITfIdfSystem,
    private val relationDiscoverySystem: IRelationDiscoverySystem,
    private val logger: PlatformLogger,
) : INotebookDeleteSystem {
    private val tag = "NotebookDeleteSystem"

    override suspend fun deleteNotebook(notebookId: String): ChronicleCommandResult<Unit> {
        val id = notebookId.trim()
        if (id.isEmpty()) {
            return ChronicleCommandResult.Failure("notebook id required")
        }

        val noteIds = collectNoteIds(id)
        for (noteId in noteIds) {
            try {
                tfIdfSystem.removeDocument(noteId)
                relationDiscoverySystem.removeForNote(noteId)
            } catch (e: Exception) {
                logger.log(LogLevel.ERROR, tag, "Index cleanup failed for note=$noteId: ${e.message}")
            }
        }

        val result = chronicleCore.deleteNotebook(id)
        when (result) {
            is ChronicleCommandResult.Success ->
                logger.log(
                    LogLevel.DEBUG,
                    tag,
                    "Deleted notebook=$id notes=${noteIds.size} (FS + chronicle_notes + indices)",
                )
            is ChronicleCommandResult.Failure ->
                logger.log(LogLevel.ERROR, tag, "deleteNotebook failed: ${result.message}")
            is ChronicleCommandResult.FailButRetry ->
                logger.log(LogLevel.ERROR, tag, "deleteNotebook retry: ${result.message}")
        }
        return result
    }

    private suspend fun collectNoteIds(notebookId: String): Set<Long> {
        val ids = linkedSetOf<Long>()
        chronicleCore.listNotes(notebookId).forEach { ids.add(it.noteId) }
        chronicleCore.getNotebook(notebookId)?.noteIds?.forEach { ids.add(it) }
        val dir = "$notesRoot/$notebookId"
        if (fileSystem.exists(dir)) {
            fileSystem.listDirectory(dir)
                .asSequence()
                .filter { !it.isDirectory }
                .forEach { entry ->
                    val name = entry.name
                    when {
                        name.endsWith(".md") ->
                            name.removeSuffix(".md").toLongOrNull()?.let { ids.add(it) }
                        name.endsWith(".strokes.json") ->
                            name.removeSuffix(".strokes.json").toLongOrNull()?.let { ids.add(it) }
                        name.endsWith(".ocr.txt") ->
                            name.removeSuffix(".ocr.txt").toLongOrNull()?.let { ids.add(it) }
                    }
                }
        }
        return ids
    }
}
