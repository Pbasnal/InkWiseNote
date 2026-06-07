package org.basnalcorp.shared.config

import org.basnalcorp.shared.systems.handwritten.HandwrittenConfig

/**
 * Domain-neutral app configuration port. Android loads from config.json; desktop uses defaults.
 */
interface InkWiseAppConfig : FeatureFlags {
    fun isAzureOcrEnabled(): Boolean
    fun notesRootDirectory(): String
    fun canvasWidth(): Int
    fun canvasHeight(): Int
    fun ruledPageLineSpacing(): Int
    fun ruledPageLineColor(): String
    fun ruledPageLineWidth(): Int
}

class DefaultInkWiseAppConfig(
    private val notesRoot: String = "",
) : InkWiseAppConfig {
    override fun isEnabled(feature: AppFeature): Boolean = feature == AppFeature.MarkdownEditor

    override fun isAzureOcrEnabled(): Boolean = false

    override fun notesRootDirectory(): String = notesRoot

    override fun canvasWidth(): Int = HandwrittenConfig.DEFAULT_CANVAS_WIDTH

    override fun canvasHeight(): Int = HandwrittenConfig.DEFAULT_CANVAS_HEIGHT

    override fun ruledPageLineSpacing(): Int = 30

    override fun ruledPageLineColor(): String = "#600b182e"

    override fun ruledPageLineWidth(): Int = 1
}
