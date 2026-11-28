package org.basnalcorp.shared.systems.markdownnote

/** Stable content hash for markdown title+body TF-IDF change detection. */
internal fun markdownContentHash(title: String, body: String): String {
    val payload = "$title\n$body"
    var hash = 5381L
    for (ch in payload) {
        hash = ((hash shl 5) + hash) + ch.code
    }
    return hash.toULong().toString(16)
}
