package org.basnalcorp.shared.systems.ocr

import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem

internal object OcrSidecarIo {
    const val STROKES_SUFFIX = ".strokes.json"
    const val OCR_SUFFIX = ".ocr.txt"

    fun strokesPath(notesRoot: String, notebookId: String, noteId: Long): String =
        "$notesRoot/$notebookId/$noteId$STROKES_SUFFIX"

    fun ocrPath(notesRoot: String, notebookId: String, noteId: Long): String =
        "$notesRoot/$notebookId/$noteId$OCR_SUFFIX"

    fun read(fileSystem: ChronicleFileSystem, path: String): OcrSidecar? {
        if (!fileSystem.exists(path)) return null
        return try {
            val content = fileSystem.readTextFile(path)
            val lines = content.split('\n')
            if (lines.isEmpty()) return null
            val hash = lines.first().trim()
            if (hash.isEmpty()) return null
            val text = lines.drop(1).joinToString("\n")
            OcrSidecar(strokesHash = hash, text = text)
        } catch (_: Exception) {
            null
        }
    }

    fun write(fileSystem: ChronicleFileSystem, path: String, sidecar: OcrSidecar) {
        fileSystem.writeTextFile(path, "${sidecar.strokesHash}\n${sidecar.text}")
    }
}
