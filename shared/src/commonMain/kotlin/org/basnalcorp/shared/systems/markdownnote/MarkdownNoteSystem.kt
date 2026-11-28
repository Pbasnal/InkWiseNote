package org.basnalcorp.shared.systems.markdownnote

import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNoteContent
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem
import org.basnalcorp.shared.systems.tfidf.TfIdfDocument
import org.basnalcorp.shared.systems.tfidf.TfIdfSource

/**
 * Thin layer over ChronicleCore that ensures [note_type] in frontmatter for markdown notes
 * and delegates all persistence to ChronicleCore. Indexes body text into TF-IDF after save.
 */
class MarkdownNoteSystem(
    private val chronicleCore: ChronicleCore,
    private val tfIdfSystem: ITfIdfSystem,
) {
    suspend fun createNote(
        notebookId: String,
        title: String,
        body: String,
        noteType: String = DEFAULT_NOTE_TYPE
    ): ChronicleCommandResult<ChronicleNoteContent> {
        val result = chronicleCore.createNote(
            notebookId = notebookId,
            title = title,
            body = body,
            optionalFrontmatter = mapOf(NOTE_TYPE_KEY to noteType)
        )
        if (result is ChronicleCommandResult.Success) {
            indexMarkdown(result.value.noteId, title, body)
        }
        return result
    }

    suspend fun updateNote(
        noteId: Long,
        notebookId: String,
        title: String,
        body: String,
        expectedLastModified: Long,
        noteType: String = DEFAULT_NOTE_TYPE
    ): ChronicleCommandResult<ChronicleNoteContent> {
        val result = chronicleCore.updateNote(
            noteId = noteId,
            notebookId = notebookId,
            updatedTitle = title,
            updatedBody = body,
            expectedLastModified = expectedLastModified,
            preserveUnknownKeys = mapOf(NOTE_TYPE_KEY to noteType)
        )
        if (result is ChronicleCommandResult.Success) {
            indexMarkdown(noteId, title, body)
        }
        return result
    }

    suspend fun getNote(notebookId: String, noteId: Long): MarkdownNoteContent? =
        chronicleCore.getNote(notebookId, noteId)?.let { MarkdownNoteContent.fromChronicleContent(it) }

    private suspend fun indexMarkdown(noteId: Long, title: String, body: String) {
        val text = buildString {
            if (title.isNotBlank()) append(title).append('\n')
            append(body)
        }
        if (text.isBlank()) {
            tfIdfSystem.removeDocument(noteId)
            return
        }
        tfIdfSystem.indexDocument(
            TfIdfDocument(
                noteId = noteId,
                text = text,
                contentHash = markdownContentHash(title, body),
                source = TfIdfSource.MarkdownBody,
            )
        )
    }

    companion object {
        private const val DEFAULT_NOTE_TYPE = "markdown"
        private const val NOTE_TYPE_KEY = "note_type"
    }
}
