package org.basnalcorp.shared.ui.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCommandResult
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.systems.chroniclecore.NotebookCoverAnchor
import org.basnalcorp.shared.systems.chroniclecore.NotebookEmblemId
import org.basnalcorp.shared.systems.chroniclecore.NotebookTitleFontId
import org.basnalcorp.shared.systems.chroniclecore.saveLibraryNotebookAppearance
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem

class NotebookAppearanceSettingsController(
    private val notebookId: String?,
    private val chronicleCore: ChronicleCore?,
    private val configurationSystem: IConfigurationSystem?,
    private val scope: CoroutineScope,
    private val onShowToast: ((String) -> Unit)? = null,
    private val onSaved: (() -> Unit)? = null,
) {
    private val _draft = MutableStateFlow(NotebookAppearance.Default)
    val draft: StateFlow<NotebookAppearance> = _draft.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val isPerNotebook: Boolean = notebookId != null
    val previewTitle: String = notebookId ?: "New Notebook"

    fun load() {
        if (notebookId != null && chronicleCore != null) {
            scope.launch {
                val notebook = chronicleCore.getNotebook(notebookId)
                _draft.value = notebook?.appearance ?: NotebookAppearance.Default
            }
        } else if (configurationSystem != null) {
            _draft.value = NotebookAppearance.fromLibraryConfiguration(configurationSystem)
        }
    }

    fun applyArchivalPreset(index: Int) {
        val preset = NotebookAppearance.fromArchivalPreset(index)
        _draft.value = _draft.value.copy(
            pagesColorArgb = preset.pagesColorArgb,
            coverColorArgb = preset.coverColorArgb,
            ribbonColorArgb = preset.ribbonColorArgb,
            clipColorArgb = preset.clipColorArgb,
        )
    }

    fun setPagesColor(argb: Long) {
        _draft.value = _draft.value.copy(pagesColorArgb = argb)
    }

    fun setCoverColor(argb: Long) {
        _draft.value = _draft.value.copy(coverColorArgb = argb)
    }

    fun setRibbonColor(argb: Long) {
        _draft.value = _draft.value.copy(ribbonColorArgb = argb)
    }

    fun setClipColor(argb: Long) {
        _draft.value = _draft.value.copy(clipColorArgb = argb)
    }

    fun setEmblem(id: NotebookEmblemId) {
        _draft.value = _draft.value.copy(emblemId = id)
    }

    fun setEmblemAlignment(anchor: NotebookCoverAnchor) {
        _draft.value = _draft.value.copy(emblemAlignment = anchor)
    }

    fun setTitleAlignment(anchor: NotebookCoverAnchor) {
        _draft.value = _draft.value.copy(titleAlignment = anchor)
    }

    fun setTitleFont(id: NotebookTitleFontId) {
        _draft.value = _draft.value.copy(titleFontId = id)
    }

    fun save() {
        scope.launch {
            _isSaving.value = true
            try {
                when {
                    notebookId != null && chronicleCore != null -> {
                        when (val result = chronicleCore.updateNotebookAppearance(notebookId, _draft.value)) {
                            is ChronicleCommandResult.Success -> {
                                onShowToast?.invoke("Notebook cover saved")
                                onSaved?.invoke()
                            }
                            is ChronicleCommandResult.Failure ->
                                onShowToast?.invoke(result.message)
                            is ChronicleCommandResult.FailButRetry ->
                                onShowToast?.invoke(result.message)
                        }
                    }
                    configurationSystem != null -> {
                        when (saveLibraryNotebookAppearance(configurationSystem, _draft.value)) {
                            is org.basnalcorp.shared.systems.configurations.ConfigOpStatus.Ok -> {
                                onShowToast?.invoke("Default cover saved for new notebooks")
                                onSaved?.invoke()
                            }
                            is org.basnalcorp.shared.systems.configurations.ConfigOpStatus.ConfigTypeNotSupported,
                            is org.basnalcorp.shared.systems.configurations.ConfigOpStatus.InvalidValueType,
                            is org.basnalcorp.shared.systems.configurations.ConfigOpStatus.KeyConflict,
                            -> onShowToast?.invoke("Could not save defaults")
                        }
                    }
                    else -> onShowToast?.invoke("Nothing to save")
                }
            } finally {
                _isSaving.value = false
            }
        }
    }
}