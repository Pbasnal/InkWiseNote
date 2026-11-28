package com.originb.inkwisenote2.debug

import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** Startup timing probes for debug session de9d1b. */
object BootPerfLog {
    @Volatile
    var appOnCreateElapsedRealtime: Long = -1L

    fun processAgeMs(): Long =
        SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

    fun msSinceAppOnCreate(): Long {
        val start = appOnCreateElapsedRealtime
        return if (start < 0L) -1L else SystemClock.elapsedRealtime() - start
    }

    fun log(hypothesisId: String, location: String, message: String, data: Map<String, String> = emptyMap()) {
        // #region agent log
        val enriched = data.toMutableMap().apply {
            putIfAbsent("runId", "boot-profile")
            put("processAgeMs", processAgeMs().toString())
            put("msSinceAppOnCreate", msSinceAppOnCreate().toString())
            put("thread", Thread.currentThread().name)
        }
        val dataJson = enriched.entries.joinToString(",") { (k, v) ->
            "\"$k\":${jsonString(v)}"
        }
        val payload =
            """{"sessionId":"de9d1b","hypothesisId":${jsonString(hypothesisId)},"location":${jsonString(location)},"message":${jsonString(message)},"data":{$dataJson},"timestamp":${System.currentTimeMillis()}}"""
        Log.d("InkWiseDbg", payload)
        thread(name = "inkwise-boot-dbg", isDaemon = true) {
            try {
                val conn = (URL("http://127.0.0.1:7491/ingest/e7ef04ab-2927-4a3c-b17c-3aa6cfbeb65e").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-Debug-Session-Id", "de9d1b")
                    doOutput = true
                    connectTimeout = 400
                    readTimeout = 400
                }
                OutputStreamWriter(conn.outputStream).use { it.write(payload) }
                conn.responseCode
                conn.disconnect()
            } catch (_: Exception) {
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
}
