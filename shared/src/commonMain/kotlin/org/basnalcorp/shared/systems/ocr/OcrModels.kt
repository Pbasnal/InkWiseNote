package org.basnalcorp.shared.systems.ocr

data class OcrSidecar(
    val strokesHash: String,
    val text: String,
)

sealed class OcrProcessResult {
    data class Written(val sidecar: OcrSidecar) : OcrProcessResult()
    data class SkippedUnchanged(val sidecar: OcrSidecar) : OcrProcessResult()
    data object SkippedEmptyStrokes : OcrProcessResult()
    data class Failed(val message: String) : OcrProcessResult()
}
