package org.basnalcorp.shared.systems.chroniclecore

import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.ConfigOpStatus
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.parsePropertiesFile
import org.basnalcorp.shared.systems.configurations.readIntOrDefault
import org.basnalcorp.shared.systems.configurations.readStringOrDefault

const val DEFAULT_PAGES_COLOR = 0xFFFFFFFFL
const val DEFAULT_COVER_COLOR = 0xFFFAF7F0L
const val DEFAULT_RIBBON_COLOR = 0xFF1E6B52L
const val DEFAULT_CLIP_COLOR = 0xFFE5DFD2L

/** @deprecated use [DEFAULT_RIBBON_COLOR] */
const val DEFAULT_SPINE_COLOR = DEFAULT_RIBBON_COLOR

private val LEGACY_CLOTH_COLORS = longArrayOf(
    0xFF1E6B52L,
    0xFFD95338L,
    0xFF25589BL,
    0xFFE09626L,
    0xFF6B366EL,
)

enum class NotebookEmblemId {
    Botanical,
    Nib,
    AppIcon,
    None,
    ;

    companion object {
        fun fromKey(key: String): NotebookEmblemId = when (key.lowercase()) {
            "emblem_botanical", "botanical" -> Botanical
            "emblem_nib", "nib" -> Nib
            "app_icon" -> AppIcon
            "none" -> None
            else -> Botanical
        }

        fun toKey(id: NotebookEmblemId): String = when (id) {
            Botanical -> "emblem_botanical"
            Nib -> "emblem_nib"
            AppIcon -> "app_icon"
            None -> "none"
        }
    }
}

enum class NotebookTitleFontId {
    Serif,
    Sans,
    Monospace,
    Script,
    ;

    companion object {
        fun fromKey(key: String): NotebookTitleFontId = when (key.lowercase()) {
            "serif" -> Serif
            "sans", "sans_serif" -> Sans
            "monospace", "mono" -> Monospace
            "script", "cursive" -> Script
            else -> Serif
        }

        fun toKey(id: NotebookTitleFontId): String = when (id) {
            Serif -> "serif"
            Sans -> "sans"
            Monospace -> "monospace"
            Script -> "script"
        }
    }
}

enum class NotebookCoverAnchor {
    TopStart,
    TopCenter,
    TopEnd,
    CenterStart,
    Center,
    CenterEnd,
    BottomStart,
    BottomCenter,
    BottomEnd,
    ;

    companion object {
        fun fromKey(key: String): NotebookCoverAnchor = when (key.lowercase()) {
            "top_start" -> TopStart
            "top_center" -> TopCenter
            "top_end" -> TopEnd
            "center_start" -> CenterStart
            "center" -> Center
            "center_end" -> CenterEnd
            "bottom_start" -> BottomStart
            "bottom_center" -> BottomCenter
            "bottom_end" -> BottomEnd
            else -> Center
        }

        fun toKey(anchor: NotebookCoverAnchor): String = when (anchor) {
            TopStart -> "top_start"
            TopCenter -> "top_center"
            TopEnd -> "top_end"
            CenterStart -> "center_start"
            Center -> "center"
            CenterEnd -> "center_end"
            BottomStart -> "bottom_start"
            BottomCenter -> "bottom_center"
            BottomEnd -> "bottom_end"
        }
    }
}

data class NotebookAppearance(
    val pagesColorArgb: Long = DEFAULT_PAGES_COLOR,
    val coverColorArgb: Long = DEFAULT_COVER_COLOR,
    val ribbonColorArgb: Long = DEFAULT_RIBBON_COLOR,
    val clipColorArgb: Long = DEFAULT_CLIP_COLOR,
    val emblemId: NotebookEmblemId = NotebookEmblemId.Botanical,
    val emblemAlignment: NotebookCoverAnchor = NotebookCoverAnchor.BottomEnd,
    val titleAlignment: NotebookCoverAnchor = NotebookCoverAnchor.Center,
    val shadowElevationDp: Int = 4,
    val titleFontId: NotebookTitleFontId = NotebookTitleFontId.Serif,
) {
    companion object {
        val Default = NotebookAppearance()

        fun fromArchivalPreset(index: Int): NotebookAppearance {
            val spine = LEGACY_CLOTH_COLORS[index.mod(LEGACY_CLOTH_COLORS.size)]
            return NotebookAppearance(
                pagesColorArgb = DEFAULT_PAGES_COLOR,
                coverColorArgb = DEFAULT_COVER_COLOR,
                ribbonColorArgb = spine,
                clipColorArgb = DEFAULT_CLIP_COLOR,
            )
        }

        fun fromLibraryConfiguration(configuration: IConfigurationSystem): NotebookAppearance {
            val coverFromConfig = configuration.readStringOrDefault(
                ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_COLOR,
                "",
            )
            val pagesFromConfig = configuration.readStringOrDefault(
                ConfigurationKeys.NOTEBOOK_DEFAULT_PAGES_COLOR,
                "",
            )
            val ribbonFromConfig = configuration.readStringOrDefault(
                ConfigurationKeys.NOTEBOOK_DEFAULT_RIBBON_COLOR,
                "",
            ).ifBlank {
                configuration.readStringOrDefault(ConfigurationKeys.NOTEBOOK_DEFAULT_SPINE_COLOR, "")
            }
            val clipFromConfig = configuration.readStringOrDefault(
                ConfigurationKeys.NOTEBOOK_DEFAULT_CLIP_COLOR,
                "",
            )
            val colorsFromConfig = coverFromConfig.isNotBlank() || ribbonFromConfig.isNotBlank()
            val clothIndex = configuration.readIntOrDefault(
                ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_CLOTH_INDEX,
                -1,
            )
            val base = when {
                colorsFromConfig -> NotebookAppearance(
                    pagesColorArgb = parseColorHex(pagesFromConfig) ?: DEFAULT_PAGES_COLOR,
                    coverColorArgb = parseColorHex(coverFromConfig) ?: DEFAULT_COVER_COLOR,
                    ribbonColorArgb = parseColorHex(ribbonFromConfig) ?: DEFAULT_RIBBON_COLOR,
                    clipColorArgb = parseColorHex(clipFromConfig) ?: DEFAULT_CLIP_COLOR,
                )
                clothIndex >= 0 -> fromArchivalPreset(clothIndex)
                else -> Default
            }
            return base.copy(
                emblemId = NotebookEmblemId.fromKey(
                    configuration.readStringOrDefault(
                        ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_EMBLEM,
                        NotebookEmblemId.toKey(NotebookEmblemId.Botanical),
                    ),
                ),
                emblemAlignment = NotebookCoverAnchor.fromKey(
                    configuration.readStringOrDefault(
                        ConfigurationKeys.NOTEBOOK_DEFAULT_EMBLEM_ALIGN,
                        NotebookCoverAnchor.toKey(NotebookCoverAnchor.BottomEnd),
                    ),
                ),
                titleAlignment = NotebookCoverAnchor.fromKey(
                    configuration.readStringOrDefault(
                        ConfigurationKeys.NOTEBOOK_DEFAULT_TITLE_ALIGN,
                        NotebookCoverAnchor.toKey(NotebookCoverAnchor.Center),
                    ),
                ),
                shadowElevationDp = configuration.readIntOrDefault(
                    ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_SHADOW_DP,
                    4,
                ),
                titleFontId = NotebookTitleFontId.fromKey(
                    configuration.readStringOrDefault(
                        ConfigurationKeys.NOTEBOOK_DEFAULT_TITLE_FONT,
                        NotebookTitleFontId.toKey(NotebookTitleFontId.Serif),
                    ),
                ),
            )
        }
    }
}

const val NOTEBOOK_APPEARANCE_FILENAME = "notebook.properties"

internal fun notebookAppearancePath(notesRoot: String, notebookId: String): String =
    "$notesRoot/$notebookId/$NOTEBOOK_APPEARANCE_FILENAME"

fun colorToHex(argb: Long): String {
    val rgb = argb and 0xFFFFFF
    return "#${rgb.toString(16).padStart(6, '0').uppercase()}"
}

fun parseColorHex(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim().removePrefix("#")
    return when (trimmed.length) {
        6 -> 0xFF000000L or trimmed.toLong(16)
        8 -> trimmed.toLong(16)
        else -> null
    }
}

fun serializeNotebookAppearance(appearance: NotebookAppearance): String = buildString {
    append("# Chronicle notebook cover appearance (layered PNG tints)\n")
    append("pages.color=").append(colorToHex(appearance.pagesColorArgb)).append('\n')
    append("cover.color=").append(colorToHex(appearance.coverColorArgb)).append('\n')
    append("ribbon.color=").append(colorToHex(appearance.ribbonColorArgb)).append('\n')
    append("clip.color=").append(colorToHex(appearance.clipColorArgb)).append('\n')
    append("cover.emblem=").append(NotebookEmblemId.toKey(appearance.emblemId)).append('\n')
    append("emblem.align=").append(NotebookCoverAnchor.toKey(appearance.emblemAlignment)).append('\n')
    append("title.align=").append(NotebookCoverAnchor.toKey(appearance.titleAlignment)).append('\n')
    append("cover.shadowDp=").append(appearance.shadowElevationDp).append('\n')
    append("title.font=").append(NotebookTitleFontId.toKey(appearance.titleFontId)).append('\n')
}

fun parseNotebookAppearanceFile(content: String): NotebookAppearance {
    val props = parsePropertiesFile(content)
    val pagesHex = props["pages.color"]
    val coverHex = props["cover.color"]
    val ribbonHex = props["ribbon.color"] ?: props["spine.color"]
    val clipHex = props["clip.color"]
    val legacyCloth = props["cover.clothIndex"]?.toIntOrNull()

    val colorsPresent = pagesHex != null || coverHex != null || ribbonHex != null || clipHex != null
    val fromLegacy = !colorsPresent && legacyCloth != null

    val appearance = when {
        fromLegacy -> NotebookAppearance.fromArchivalPreset(legacyCloth!!)
        else -> NotebookAppearance(
            pagesColorArgb = parseColorHex(pagesHex) ?: DEFAULT_PAGES_COLOR,
            coverColorArgb = parseColorHex(coverHex) ?: DEFAULT_COVER_COLOR,
            ribbonColorArgb = parseColorHex(ribbonHex) ?: DEFAULT_RIBBON_COLOR,
            clipColorArgb = parseColorHex(clipHex) ?: DEFAULT_CLIP_COLOR,
        )
    }

    return appearance.copy(
        emblemId = NotebookEmblemId.fromKey(props["cover.emblem"] ?: "emblem_botanical"),
        emblemAlignment = NotebookCoverAnchor.fromKey(props["emblem.align"] ?: "bottom_end"),
        titleAlignment = NotebookCoverAnchor.fromKey(props["title.align"] ?: "center"),
        shadowElevationDp = props["cover.shadowDp"]?.toIntOrNull() ?: 4,
        titleFontId = NotebookTitleFontId.fromKey(props["title.font"] ?: "serif"),
    )
}

fun loadNotebookAppearance(
    fileSystem: ChronicleFileSystem,
    notesRoot: String,
    notebookId: String,
): NotebookAppearance? {
    val path = notebookAppearancePath(notesRoot, notebookId)
    if (!fileSystem.exists(path)) return null
    return parseNotebookAppearanceFile(fileSystem.readTextFile(path))
}

fun saveNotebookAppearance(
    fileSystem: ChronicleFileSystem,
    notesRoot: String,
    notebookId: String,
    appearance: NotebookAppearance,
) {
    val path = notebookAppearancePath(notesRoot, notebookId)
    fileSystem.writeTextFile(path, serializeNotebookAppearance(appearance))
}

fun saveLibraryNotebookAppearance(
    configuration: IConfigurationSystem,
    appearance: NotebookAppearance,
): ConfigOpStatus {
    configuration.saveUserConfig(ConfigurationKeys.NOTEBOOK_DEFAULT_PAGES_COLOR, colorToHex(appearance.pagesColorArgb))
    configuration.saveUserConfig(ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_COLOR, colorToHex(appearance.coverColorArgb))
    configuration.saveUserConfig(ConfigurationKeys.NOTEBOOK_DEFAULT_RIBBON_COLOR, colorToHex(appearance.ribbonColorArgb))
    configuration.saveUserConfig(ConfigurationKeys.NOTEBOOK_DEFAULT_CLIP_COLOR, colorToHex(appearance.clipColorArgb))
    configuration.saveUserConfig(
        ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_EMBLEM,
        NotebookEmblemId.toKey(appearance.emblemId),
    )
    configuration.saveUserConfig(
        ConfigurationKeys.NOTEBOOK_DEFAULT_EMBLEM_ALIGN,
        NotebookCoverAnchor.toKey(appearance.emblemAlignment),
    )
    configuration.saveUserConfig(
        ConfigurationKeys.NOTEBOOK_DEFAULT_TITLE_ALIGN,
        NotebookCoverAnchor.toKey(appearance.titleAlignment),
    )
    configuration.saveUserConfig(ConfigurationKeys.NOTEBOOK_DEFAULT_COVER_SHADOW_DP, appearance.shadowElevationDp)
    configuration.saveUserConfig(
        ConfigurationKeys.NOTEBOOK_DEFAULT_TITLE_FONT,
        NotebookTitleFontId.toKey(appearance.titleFontId),
    )
    return configuration.commitUserChanges()
}