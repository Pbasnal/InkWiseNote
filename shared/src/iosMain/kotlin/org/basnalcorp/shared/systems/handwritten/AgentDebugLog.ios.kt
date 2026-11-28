package org.basnalcorp.shared.systems.handwritten

internal actual fun agentDebugLog(
    hypothesisId: String,
    location: String,
    message: String,
    data: Map<String, String>,
) {
    // no-op on iOS for this debug session
}
