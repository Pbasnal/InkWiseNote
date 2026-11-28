package org.basnalcorp.shared.systems.tfidf

/**
 * Tokenizes note text for TF-IDF indexing.
 * Port of legacy TextProcessingWorker.extractTermsFromNote:
 * lowercase, strip non-alphanumeric, split whitespace, drop pure numbers.
 */
object TfIdfTokenizer {
    private val nonAlphanumeric = Regex("[^a-z0-9\\s]")
    private val whitespace = Regex("\\s+")

    fun extractTerms(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val normalized = text.lowercase().replace(nonAlphanumeric, "")
        return normalized
            .split(whitespace)
            .asSequence()
            .filter { it.isNotEmpty() && !isPureNumber(it) }
            .toList()
    }

    private fun isPureNumber(term: String): Boolean =
        term.toIntOrNull() != null
}
