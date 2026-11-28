package org.basnalcorp.shared.systems.ocr

/**
 * Independent OCR system: reads Chronicle stroke files, runs recognition, writes `{noteId}.ocr.txt`.
 * Does not depend on ChronicleCore.
 */
interface IOcrSystem {
    suspend fun processHandwrittenNote(
        notesRoot: String,
        notebookId: String,
        noteId: Long,
    ): OcrProcessResult

    fun readSidecar(
        notesRoot: String,
        notebookId: String,
        noteId: Long,
    ): OcrSidecar?

    /** Deletes OCR and strokes sidecar files for a note if they exist. */
    fun deleteSidecars(
        notesRoot: String,
        notebookId: String,
        noteId: Long,
    )
}
