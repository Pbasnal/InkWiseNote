package org.basnalcorp.shared.systems.configurations

object ConfigurationKeys {
    const val UI_THEME_ID = "ui.theme.id"
    const val NOTEBOOK_LIBRARY_GRID_MIN_DP = "notebook.library.gridMinDp"
    const val HANDWRITTEN_CANVAS_WIDTH = "handwritten.canvas.width"
    const val HANDWRITTEN_CANVAS_HEIGHT = "handwritten.canvas.height"
    const val HANDWRITTEN_AUTOSAVE_DEBOUNCE_MS = "handwritten.autosave.debounceMs"
    const val HANDWRITTEN_PEN_COLOR = "handwritten.pen.color"
    const val HANDWRITTEN_PEN_WIDTH = "handwritten.pen.width"

    /**
     * Prefix for per-notebook last-opened note id: chronicle.lastOpenedNote.<notebookId>
     * (v2 key — v1 `chronicle.lastNoteId.*` could be decoded as Int/Float by properties bootstrap).
     */
    const val CHRONICLE_LAST_NOTE_ID_PREFIX = "chronicle.lastOpenedNote."

    fun chronicleLastNoteIdKey(notebookId: String): String =
        CHRONICLE_LAST_NOTE_ID_PREFIX + notebookId

    const val NOTEBOOK_DEFAULT_COVER_CLOTH_INDEX = "notebook.appearance.coverClothIndex"
    const val NOTEBOOK_DEFAULT_PAGES_COLOR = "notebook.appearance.pagesColor"
    const val NOTEBOOK_DEFAULT_COVER_COLOR = "notebook.appearance.coverColor"
    const val NOTEBOOK_DEFAULT_RIBBON_COLOR = "notebook.appearance.ribbonColor"
    /** Legacy key; read-only fallback */
    const val NOTEBOOK_DEFAULT_SPINE_COLOR = "notebook.appearance.spineColor"
    const val NOTEBOOK_DEFAULT_CLIP_COLOR = "notebook.appearance.clipColor"
    const val NOTEBOOK_DEFAULT_COVER_EMBLEM = "notebook.appearance.emblem"
    const val NOTEBOOK_DEFAULT_EMBLEM_ALIGN = "notebook.appearance.emblemAlign"
    const val NOTEBOOK_DEFAULT_TITLE_ALIGN = "notebook.appearance.titleAlign"
    const val NOTEBOOK_DEFAULT_COVER_SHADOW_DP = "notebook.appearance.shadowDp"
    const val NOTEBOOK_DEFAULT_TITLE_FONT = "notebook.appearance.titleFont"

    const val PAGE_SURFACE_PATTERN = "page.surface.pattern"
    const val PAGE_SURFACE_TEXTURE = "page.surface.texture"
    const val PAGE_SURFACE_CUSTOM_TEXTURE = "page.surface.customTexture"
    const val PAGE_SURFACE_PAPER_COLOR = "page.surface.paperColor"
}
