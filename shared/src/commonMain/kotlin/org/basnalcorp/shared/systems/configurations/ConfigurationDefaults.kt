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
    """.trimIndent()
}