package org.basnalcorp.shared.systems.handwritten

import java.io.File

internal actual fun agentDebugLog(
    hypothesisId: String,
    location: String,
    message: String,
    data: Map<String, String>,
) {
    // #region agent log
    val dataJson = data.entries.joinToString(",") { (k, v) ->
        "\"$k\":${jsonString(v)}"
    }
    val payload =
        """{"sessionId":"de9d1b","hypothesisId":${jsonString(hypothesisId)},"location":${jsonString(location)},"message":${jsonString(message)},"data":{$dataJson},"timestamp":${System.currentTimeMillis()}}"""
    try {
        File("/Users/basnal/repos/InkWiseNote/.cursor/debug-de9d1b.log").appendText(payload + "\n")
    } catch (_: Exception) {
    }
    // #endregion
}

private fun jsonString(value: String): String =
    buildString {
        append('"')
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(c)
            }
        }
        append('"')
    }
