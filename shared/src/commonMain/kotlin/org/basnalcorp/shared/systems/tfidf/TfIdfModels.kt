package org.basnalcorp.shared.systems.tfidf

enum class TfIdfSource {
    OcrSidecar,
    MarkdownBody,
}

data class TfIdfDocument(
    val noteId: Long,
    val text: String,
    val contentHash: String,
    val source: TfIdfSource,
)

sealed class TfIdfIndexResult {
    data class Indexed(val termCount: Int) : TfIdfIndexResult()
    data object SkippedUnchanged : TfIdfIndexResult()
    data object Removed : TfIdfIndexResult()
    data class Failed(val message: String) : TfIdfIndexResult()
}
