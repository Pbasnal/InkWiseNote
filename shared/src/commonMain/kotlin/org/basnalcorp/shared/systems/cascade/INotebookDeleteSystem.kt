package org.basnalcorp.shared.systems.cascade

import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult

/**
 * Deletes a Chronicle notebook completely: TF-IDF, relations, FS directory (notes, OCR, strokes,
 * appearance), and chronicle_notes rows.
 */
interface INotebookDeleteSystem {
    suspend fun deleteNotebook(notebookId: String): ChronicleCommandResult<Unit>
}
