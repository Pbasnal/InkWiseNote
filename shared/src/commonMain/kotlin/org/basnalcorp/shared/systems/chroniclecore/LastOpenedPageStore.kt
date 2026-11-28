package org.basnalcorp.shared.systems.chroniclecore

import org.basnalcorp.shared.systems.configurations.ConfigOpStatus
import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readStringOrDefault
import org.basnalcorp.shared.systems.handwritten.agentDebugLog

/**
 * Persists the last-opened handwritten page (noteId) per Chronicle notebook
 * in user.properties via [IConfigurationSystem].
 *
 * Values are stored as `n:<noteId>` so properties bootstrap cannot coerce them
 * into Int/Float (which previously ClassCastException'd string reads).
 */
class LastOpenedPageStore(
    private val configuration: IConfigurationSystem?,
) {
    fun get(notebookId: String): Long? {
        val config = configuration ?: return null
        val key = ConfigurationKeys.chronicleLastNoteIdKey(notebookId)
        val fromString = parseStoredNoteId(config.readStringOrDefault(key, ""))
        if (fromString != null) {
            // #region agent log
            agentDebugLog(
                hypothesisId = "H_lastPageCast",
                location = "LastOpenedPageStore.get",
                message = "read last opened page from string",
                data = mapOf(
                    "runId" to "post-fix",
                    "notebookId" to notebookId,
                    "parsed" to fromString.toString(),
                ),
            )
            // #endregion
            return fromString
        }

        val legacy = readLegacyNumeric(config, key)
        // #region agent log
        agentDebugLog(
            hypothesisId = "H_lastPageCast",
            location = "LastOpenedPageStore.get",
            message = "read last opened page legacy/numeric",
            data = mapOf(
                "runId" to "post-fix",
                "notebookId" to notebookId,
                "parsed" to (legacy?.toString() ?: "null"),
            ),
        )
        // #endregion
        return legacy
    }

    fun set(notebookId: String, noteId: Long) {
        val config = configuration ?: return
        val key = ConfigurationKeys.chronicleLastNoteIdKey(notebookId)
        val encoded = encodeStoredNoteId(noteId)
        val status = config.saveUserConfig(key, encoded)
        // #region agent log
        agentDebugLog(
            hypothesisId = "H_lastPageCast",
            location = "LastOpenedPageStore.set",
            message = "write last opened page",
            data = mapOf(
                "runId" to "post-fix",
                "notebookId" to notebookId,
                "encoded" to encoded,
                "status" to status.toString(),
            ),
        )
        // #endregion
        if (status is ConfigOpStatus.Ok) {
            config.commitUserChanges()
        }
    }

    /** Moves the saved last-page entry when a notebook is renamed. */
    fun renameNotebook(oldNotebookId: String, newNotebookId: String) {
        val noteId = get(oldNotebookId) ?: return
        set(newNotebookId, noteId)
        val config = configuration ?: return
        config.saveUserConfig(ConfigurationKeys.chronicleLastNoteIdKey(oldNotebookId), "")
        config.commitUserChanges()
    }

    private fun readLegacyNumeric(config: IConfigurationSystem, key: String): Long? {
        try {
            val asInt = config.readValue<Int>(key)
            if (asInt.status is ConfigOpStatus.Ok && asInt.configValue != null) {
                return (asInt.configValue as Int).toLong()
            }
        } catch (_: ClassCastException) {
            // fall through
        }
        try {
            val asFloat = config.readValue<Float>(key)
            if (asFloat.status is ConfigOpStatus.Ok && asFloat.configValue != null) {
                return (asFloat.configValue as Float).toLong()
            }
        } catch (_: ClassCastException) {
            // fall through
        }
        return null
    }

    companion object {
        private const val PREFIX = "n:"

        fun encodeStoredNoteId(noteId: Long): String = PREFIX + noteId

        fun parseStoredNoteId(raw: String): Long? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            if (trimmed.startsWith(PREFIX)) {
                return trimmed.removePrefix(PREFIX).toLongOrNull()
            }
            return trimmed.toLongOrNull()
        }
    }
}
