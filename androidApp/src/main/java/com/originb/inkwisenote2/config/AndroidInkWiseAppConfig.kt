package com.originb.inkwisenote2.config

import com.originb.inkwisenote2.modules.handwrittennotes.PageBackgroundType
import org.basnalcorp.shared.config.AppFeature
import org.basnalcorp.shared.config.InkWiseAppConfig

/**
 * Android adapter for [InkWiseAppConfig]. Wraps JSON config loaded by [ConfigReader].
 */
class AndroidInkWiseAppConfig(
    private val reader: ConfigReader,
) : InkWiseAppConfig {

    override fun isEnabled(feature: AppFeature): Boolean {
        val legacy = featureMapping(feature) ?: return false
        return reader.isFeatureEnabled(legacy)
    }

    override fun isAzureOcrEnabled(): Boolean = ConfigReader.isAzureOcrEnabled

    override fun notesRootDirectory(): String =
        ConfigReader.getRuntimeSetting(ConfigKeys.NOTES_ROOT_DIRECTORY, "")

    override fun canvasWidth(): Int =
        reader.getAppConfig().getCanvasSizes().firstOrNull()?.width ?: 1000

    override fun canvasHeight(): Int =
        reader.getAppConfig().getCanvasSizes().firstOrNull()?.height ?: 1400

    override fun ruledPageLineSpacing(): Int =
        reader.getAppConfig().getPageTemplates()
            ?.get(PageBackgroundType.BASIC_RULED_PAGE_TEMPLATE.name)
            ?.lineSpacing ?: 30

    override fun ruledPageLineColor(): String =
        reader.getAppConfig().getPageTemplates()
            ?.get(PageBackgroundType.BASIC_RULED_PAGE_TEMPLATE.name)
            ?.lineColor ?: "#600b182e"

    override fun ruledPageLineWidth(): Int =
        reader.getAppConfig().getPageTemplates()
            ?.get(PageBackgroundType.BASIC_RULED_PAGE_TEMPLATE.name)
            ?.lineWidth ?: 1

    private fun featureMapping(feature: AppFeature): Feature? = when (feature) {
        AppFeature.HomePageNavigationSidebar -> Feature.HOME_PAGE_NAVIGATION_SIDEBAR
        AppFeature.HomePageSidebarFoldersList -> Feature.HOME_PAGE_SIDEBAR_FOLDERS_LIST
        AppFeature.AzureOcr -> Feature.AZURE_OCR
        AppFeature.MarkdownEditor -> Feature.MARKDOWN_EDITOR
        AppFeature.AdminView -> Feature.ADMIN_VIEW
        AppFeature.CameraNote -> Feature.CAMERA_NOTE
        AppFeature.Drawing -> Feature.DRAWING
    }
}
