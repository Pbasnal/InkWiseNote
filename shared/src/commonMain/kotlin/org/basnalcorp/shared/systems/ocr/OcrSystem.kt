package org.basnalcorp.shared.systems.ocr

import org.basnalcorp.shared.recognition.DigitalInkRecognition
import org.basnalcorp.shared.recognition.InkPoint
import org.basnalcorp.shared.recognition.InkStroke
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.handwritten.Stroke
import org.basnalcorp.shared.systems.handwritten.StrokeStorage

class OcrSystem(
    private val fileSystem: ChronicleFileSystem,
    private val recognition: DigitalInkRecognition,
) : IOcrSystem {

    override suspend fun processHandwrittenNote(
        notesRoot: String,
        notebookId: String,
        noteId: Long,
    ): OcrProcessResult {
        val strokesPath = OcrSidecarIo.strokesPath(notesRoot, notebookId, noteId)
        val ocrPath = OcrSidecarIo.ocrPath(notesRoot, notebookId, noteId)
        val strokes = StrokeStorage.loadStrokes(fileSystem, strokesPath)
        if (strokes.isEmpty()) {
            return OcrProcessResult.SkippedEmptyStrokes
        }

        val hash = StrokeStorage.strokesHash(strokes)
        val existing = OcrSidecarIo.read(fileSystem, ocrPath)
        if (existing != null && existing.strokesHash == hash) {
            return OcrProcessResult.SkippedUnchanged(existing)
        }

        if (!recognition.isAvailable()) {
            return OcrProcessResult.Failed("Digital ink recognition is not available on this platform")
        }

        val recognized = recognition.recognize(strokes.toInkStrokes())
        val text = recognized.getOrElse { err ->
            return OcrProcessResult.Failed(err.message ?: "Recognition failed")
        }
        if (text.isBlank()) {
            return OcrProcessResult.Failed("OCR produced no text")
        }

        val sidecar = OcrSidecar(strokesHash = hash, text = text)
        return try {
            OcrSidecarIo.write(fileSystem, ocrPath, sidecar)
            OcrProcessResult.Written(sidecar)
        } catch (e: Exception) {
            OcrProcessResult.Failed(e.message ?: "Failed to write OCR sidecar")
        }
    }

    override fun readSidecar(
        notesRoot: String,
        notebookId: String,
        noteId: Long,
    ): OcrSidecar? {
        val path = OcrSidecarIo.ocrPath(notesRoot, notebookId, noteId)
        return OcrSidecarIo.read(fileSystem, path)
    }

    override fun deleteSidecars(
        notesRoot: String,
        notebookId: String,
        noteId: Long,
    ) {
        val strokes = OcrSidecarIo.strokesPath(notesRoot, notebookId, noteId)
        val ocr = OcrSidecarIo.ocrPath(notesRoot, notebookId, noteId)
        if (fileSystem.exists(strokes)) fileSystem.deleteFile(strokes)
        if (fileSystem.exists(ocr)) fileSystem.deleteFile(ocr)
    }
}

private fun List<Stroke>.toInkStrokes(): List<InkStroke> =
    map { stroke ->
        InkStroke(
            points = stroke.points.map { p ->
                InkPoint(x = p.x, y = p.y, timestampMs = p.timestamp)
            },
        )
    }
