package org.basnalcorp.shared.systems.handwritten

import android.util.Log
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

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
    Log.d("InkWiseDbg", payload)
    thread(name = "inkwise-dbg", isDaemon = true) {
        try {
            val conn = (URL("http://127.0.0.1:7491/ingest/e7ef04ab-2927-4a3c-b17c-3aa6cfbeb65e").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-Debug-Session-Id", "de9d1b")
                doOutput = true
                connectTimeout = 500
                readTimeout = 500
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            conn.responseCode
            conn.disconnect()
        } catch (_: Exception) {
            // ingest unavailable without adb reverse
        }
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
