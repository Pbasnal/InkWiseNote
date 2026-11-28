package org.basnalcorp.shared.systems.configurations

/**
 * Packaged defaults applied on [ConfigurationSystem] bootstrap before on-disk layer files.
 */
object ConfigurationDefaults {
    const val FILE_NAME = "defaults.properties"

    val EMBEDDED_PROPERTIES: String = """
        # Notebook library (Archival Studio)
        notebook.library.gridMinDp=185
        
        # Handwritten logical page (A4 @ 72dpi)
        handwritten.canvas.width=595
        handwritten.canvas.height=842
        handwritten.autosave.debounceMs=500
        
        # Default notebook cover for newly created notebooks
        notebook.appearance.pagesColor=#FFFFFF
        notebook.appearance.coverColor=#FAF7F0
        notebook.appearance.ribbonColor=#1E6B52
        notebook.appearance.clipColor=#E5DFD2
        notebook.appearance.emblem=emblem_botanical
        notebook.appearance.emblemAlign=bottom_end
        notebook.appearance.titleAlign=center
        notebook.appearance.shadowDp=4
        notebook.appearance.titleFont=serif
        
        # Default handwritten page surface (empty = inherit built-in at resolve)
        page.surface.pattern=
        page.surface.texture=
        page.surface.customTexture=
        page.surface.paperColor=
    """.trimIndent()
}
