package org.basnalcorp.shared.ui.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteController
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.systems.pagesurface.PagePatternId
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceSpec
import org.basnalcorp.shared.systems.pagesurface.PageTextureId

enum class PageSurfaceScope {
    Library,
    Notebook,
    Page,
}

class PageSurfaceSettingsController(
    val scopeKind: PageSurfaceScope,
    private val notebookId: String?,
    private val pageSurfaceSystem: IPageSurfaceSystem,
    private val handwrittenController: HandwrittenNoteController? = null,
    private val coroutineScope: CoroutineScope,
    private val onShowToast: ((String) -> Unit)? = null,
    private val onSaved: (() -> Unit)? = null,
) {
    private val _draft = MutableStateFlow(PageSurfaceSpec())
    val draft: StateFlow<PageSurfaceSpec> = _draft.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _importPath = MutableStateFlow("")
    val importPath: StateFlow<String> = _importPath.asStateFlow()

    fun load() {
        _draft.value = when (scopeKind) {
            PageSurfaceScope.Library -> pageSurfaceSystem.librarySpec()
            PageSurfaceScope.Notebook -> {
                val id = notebookId ?: return
                pageSurfaceSystem.notebookSpec(id)
            }
            PageSurfaceScope.Page -> {
                val fm = handwrittenController?.frontmatter?.value.orEmpty()
                pageSurfaceSystem.pageSpec(fm)
            }
        }
        _importPath.value = _draft.value.customTextureRelPath.orEmpty()
    }

    fun setPattern(pattern: PagePatternId?) {
        _draft.value = _draft.value.copy(pattern = pattern)
    }

    fun setTexture(textureId: PageTextureId) {
        _draft.value = _draft.value.copy(textureId = textureId)
    }

    fun setPaperColor(argb: Long?) {
        _draft.value = _draft.value.copy(paperColorArgb = argb)
    }

    fun setImportPath(path: String) {
        _importPath.value = path
    }

    fun clearCustomTexture() {
        _draft.value = _draft.value.copy(customTextureRelPath = "")
        _importPath.value = ""
    }

    fun resetToInherit() {
        _draft.value = PageSurfaceSpec()
        _importPath.value = ""
    }

    fun importCustomTexture() {
        val source = _importPath.value.trim()
        if (source.isBlank()) {
            onShowToast?.invoke("Enter an absolute image path")
            return
        }
        coroutineScope.launch {
            val rel = pageSurfaceSystem.importCustomTexture(
                absoluteSourcePath = source,
                notebookId = if (scopeKind == PageSurfaceScope.Library) null else notebookId,
            )
            if (rel == null) {
                onShowToast?.invoke("Could not import texture")
                return@launch
            }
            _draft.value = _draft.value.copy(
                customTextureRelPath = rel,
                textureId = PageTextureId.None,
            )
            _importPath.value = rel
            onShowToast?.invoke("Texture imported")
        }
    }

    fun save() {
        if (_isSaving.value) return
        _isSaving.value = true
        coroutineScope.launch {
            try {
                when (scopeKind) {
                    PageSurfaceScope.Library -> {
                        pageSurfaceSystem.saveLibrarySpec(_draft.value)
                        onShowToast?.invoke("Default page surface saved")
                    }
                    PageSurfaceScope.Notebook -> {
                        val id = notebookId
                        if (id.isNullOrBlank()) {
                            onShowToast?.invoke("Missing notebook")
                            return@launch
                        }
                        pageSurfaceSystem.saveNotebookSpec(id, _draft.value)
                        onShowToast?.invoke("Notebook page surface saved")
                    }
                    PageSurfaceScope.Page -> {
                        val controller = handwrittenController
                        if (controller == null) {
                            onShowToast?.invoke("Page not ready")
                            return@launch
                        }
                        controller.applyFrontmatterPatch(
                            pageSurfaceSystem.frontmatterPatch(_draft.value),
                        )
                    }
                }
                onSaved?.invoke()
            } finally {
                _isSaving.value = false
            }
        }
    }
}
