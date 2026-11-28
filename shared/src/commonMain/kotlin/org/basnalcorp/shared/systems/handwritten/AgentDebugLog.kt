package org.basnalcorp.shared.systems.handwritten

internal expect fun agentDebugLog(
    hypothesisId: String,
    location: String,
    message: String,
    data: Map<String, String>,
)
