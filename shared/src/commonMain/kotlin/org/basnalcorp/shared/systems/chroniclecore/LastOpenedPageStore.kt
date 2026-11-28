package org.basnalcorp.shared.systems.chroniclecore

import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readStringOrDefault

/**
 * Persists the last-opened handwritten page (noteId) per Chronicle notebook
 * in user.properties via [IConfigurationSystem].
 */
class LastOpenedPageStore(
    private val configuration: IConfigurationSystem?,
) {
    fun get(notebookId: String): Long? {
        val config = configuration ?: return null
        val raw = config.readStringOrDefault(
            ConfigurationKeys.chronicleLastNoteIdKey(notebookId),
            "",
        )
        return raw.toLongOrNull()
    }

    fun set(notebookId: String, noteId: Long) {
        val config = configuration ?: return
        config.saveUserConfig(ConfigurationKeys.chronicleLastNoteIdKey(notebookId), noteId.toString())
        config.commitUserChanges()
    }

    /** Moves the saved last-page entry when a notebook is renamed. */
    fun renameNotebook(oldNotebookId: String, newNotebookId: String) {
        val config = configuration ?: return
        val noteId = get(oldNotebookId) ?: return
        config.saveUserConfig(ConfigurationKeys.chronicleLastNoteIdKey(newNotebookId), noteId.toString())
        config.saveUserConfig(ConfigurationKeys.chronicleLastNoteIdKey(oldNotebookId), "")
        config.commitUserChanges()
    }
}
