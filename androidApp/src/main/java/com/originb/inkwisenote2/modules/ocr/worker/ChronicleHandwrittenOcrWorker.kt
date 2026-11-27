package com.originb.inkwisenote2.modules.ocr.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.originb.inkwisenote2.common.Logger
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.ocr.OcrProcessResult
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.relations.RelationDiscoverResult
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem
import org.basnalcorp.shared.systems.tfidf.TfIdfDocument
import org.basnalcorp.shared.systems.tfidf.TfIdfIndexResult
import org.basnalcorp.shared.systems.tfidf.TfIdfSource

/**
 * OCR worker for Chronicle handwritten notes. Delegates to shared [IOcrSystem].
 * On [OcrProcessResult.Written], indexes OCR text and discovers relations when newly indexed.
 */
class ChronicleHandwrittenOcrWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val ocrSystem: IOcrSystem,
    private val tfIdfSystem: ITfIdfSystem,
    private val relationDiscoverySystem: IRelationDiscoverySystem,
) : CoroutineWorker(context, workerParams) {
    private val logger = Logger("ChronicleHandwrittenOcrWorker")

    override suspend fun doWork(): Result {
        val notebookId = inputData.getString(KEY_NOTEBOOK_ID) ?: return Result.failure()
        val noteId = inputData.getLong(KEY_NOTE_ID, -1L)
        val notesRoot = inputData.getString(KEY_NOTES_ROOT) ?: return Result.failure()
        if (noteId <= 0) return Result.failure()

        return when (val outcome = ocrSystem.processHandwrittenNote(notesRoot, notebookId, noteId)) {
            is OcrProcessResult.Written -> {
                logger.debug("Saved Chronicle OCR for note $noteId")
                when (
                    val indexResult = tfIdfSystem.indexDocument(
                        TfIdfDocument(
                            noteId = noteId,
                            text = outcome.sidecar.text,
                            contentHash = outcome.sidecar.strokesHash,
                            source = TfIdfSource.OcrSidecar,
                        )
                    )
                ) {
                    is TfIdfIndexResult.Indexed -> {
                        logger.debug("TF-IDF indexed note $noteId terms=${indexResult.termCount}")
                        when (
                            val discovered = relationDiscoverySystem.discoverForNote(notebookId, noteId)
                        ) {
                            is RelationDiscoverResult.Updated ->
                                logger.debug("Relations updated for note $noteId count=${discovered.relatedNoteCount}")
                            is RelationDiscoverResult.Cleared ->
                                logger.debug("No related notes for note $noteId")
                            is RelationDiscoverResult.Failed ->
                                logger.error("Relation discovery failed for note $noteId: ${discovered.message}")
                        }
                    }
                    is TfIdfIndexResult.SkippedUnchanged ->
                        logger.debug("TF-IDF skipped unchanged note $noteId")
                    is TfIdfIndexResult.Failed ->
                        logger.error("TF-IDF index failed for note $noteId: ${indexResult.message}")
                    is TfIdfIndexResult.Removed -> Unit
                }
                Result.success()
            }
            is OcrProcessResult.SkippedUnchanged -> {
                logger.debug("OCR already up to date for note $noteId")
                Result.success()
            }
            is OcrProcessResult.SkippedEmptyStrokes -> {
                logger.debug("No strokes to recognize for note $noteId")
                Result.success()
            }
            is OcrProcessResult.Failed -> {
                logger.error("OCR failed for note $noteId: ${outcome.message}")
                Result.failure()
            }
        }
    }

    companion object {
        const val KEY_NOTEBOOK_ID = "notebook_id"
        const val KEY_NOTE_ID = "note_id"
        const val KEY_NOTES_ROOT = "notes_root"
    }
}
