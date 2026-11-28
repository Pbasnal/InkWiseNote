package org.basnalcorp.shared.systems.handwritten

/**
 * Debug-mode NDJSON logger (session de9d1b). Prefer HTTP ingest; JVM also appends to workspace log.
 */
internal expect fun agentDebugLog(
    hypothesisId: String,
    location: String,
    message: String,
    data: Map<String, String> = emptyMap(),
)
