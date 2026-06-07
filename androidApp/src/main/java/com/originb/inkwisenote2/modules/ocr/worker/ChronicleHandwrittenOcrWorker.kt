package com.originb.inkwisenote2.modules.ocr.worker

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.originb.inkwisenote2.common.Logger
import com.originb.inkwisenote2.modules.ocr.DigitalInkRecognizerService
import org.basnalcorp.shared.config.InkWiseAppConfig
import org.basnalcorp.shared.systems.handwritten.StrokeJson
import org.basnalcorp.shared.systems.handwritten.StrokeStorage
import java.io.File

/**
 * OCR worker for Chronicle handwritten notes. Reads strokes from the Chronicle filesystem
 * and writes recognized text to a sidecar file (no Room dependency).
 */
class ChronicleHandwrittenOcrWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val recognizerService: DigitalInkRecognizerService,
    private val appConfig: InkWiseAppConfig,
) : Worker(context, workerParams) {
    private val logger = Logger("ChronicleHandwrittenOcrWorker")

    override fun doWork(): Result {
        val notebookId = inputData.getString(KEY_NOTEBOOK_ID) ?: return Result.failure()
        val noteId = inputData.getLong(KEY_NOTE_ID, -1L)
        val notesRoot = inputData.getString(KEY_NOTES_ROOT) ?: return Result.failure()
        if (noteId <= 0) return Result.failure()

        if (appConfig.isAzureOcrEnabled()) {
            logger.debug("Azure OCR enabled but Chronicle path uses ML Kit only for now; skipping Azure")
        }

        val strokesPath = "$notesRoot/$notebookId/$noteId$STROKES_SUFFIX"
        val strokesFile = File(strokesPath)
        if (!strokesFile.exists()) {
            logger.error("Strokes file not found: $strokesPath")
            return Result.failure()
        }

        val strokes = try {
            StrokeJson.decode(strokesFile.readText())
        } catch (e: Exception) {
            logger.error("Failed to read strokes: ${e.message}")
            return Result.failure()
        }
        if (strokes.isEmpty()) {
            logger.debug("No strokes to recognize for note $noteId")
            return Result.success()
        }

        val strokesHash = StrokeStorage.strokesHash(strokes)
        val ocrFile = File("$notesRoot/$notebookId/$noteId$OCR_SUFFIX")
        val existing = readOcrSidecar(ocrFile)
        if (existing?.strokesHash == strokesHash) {
            logger.debug("OCR already up to date for note $noteId")
            return Result.success()
        }

        val recognized = recognizerService.recognize(strokes)
        if (recognized.isNullOrBlank()) {
            logger.error("OCR produced no text for note $noteId")
            return Result.failure()
        }

        writeOcrSidecar(ocrFile, strokesHash, recognized)
        logger.debug("Saved Chronicle OCR for note $noteId")
        return Result.success()
    }

    private data class OcrSidecar(val strokesHash: String, val text: String)

    private fun readOcrSidecar(file: File): OcrSidecar? {
        if (!file.exists()) return null
        return try {
            val lines = file.readLines()
            if (lines.size < 2) return null
            OcrSidecar(strokesHash = lines[0], text = lines.drop(1).joinToString("\n"))
        } catch (_: Exception) {
            null
        }
    }

    private fun writeOcrSidecar(file: File, strokesHash: String, text: String) {
        file.parentFile?.mkdirs()
        file.writeText("$strokesHash\n$text")
    }

    companion object {
        const val KEY_NOTEBOOK_ID = "notebook_id"
        const val KEY_NOTE_ID = "note_id"
        const val KEY_NOTES_ROOT = "notes_root"
        private const val STROKES_SUFFIX = ".strokes.json"
        private const val OCR_SUFFIX = ".ocr.txt"
    }
}
