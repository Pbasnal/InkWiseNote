package org.basnalcorp.shared.systems.pagesurface

/**
 * Built-in page pattern ids. Null in [PageSurfaceSpec] means inherit from a higher tier.
 */
enum class PagePatternId {
    Dotted,
    Ruled,
    EnglishRuled,
    Grid,
    Blank,
    ;

    companion object {
        fun fromKey(raw: String?): PagePatternId? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }

        fun toKey(id: PagePatternId): String = id.name
    }
}

/**
 * Built-in tiled texture ids.
 * [Unset] means inherit; [None] means no texture overlay (wins over library grain).
 */
enum class PageTextureId {
    Unset,
    None,
    PaperGrain,
    ;

    companion object {
        fun fromKey(raw: String?): PageTextureId {
            if (raw.isNullOrBlank()) return Unset
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: Unset
        }

        fun toKey(id: PageTextureId): String = id.name
    }
}

/**
 * Partial surface settings at one tier (library / notebook / page). Null / Unset = inherit.
 *
 * [customTextureRelPath]:
 * - `null` = inherit
 * - `""` = clear custom path (use textureId only)
 * - non-blank = relative path under notesRoot or storageRoot
 */
data class PageSurfaceSpec(
    val pattern: PagePatternId? = null,
    val textureId: PageTextureId = PageTextureId.Unset,
    val customTextureRelPath: String? = null,
    val paperColorArgb: Long? = null,
)

/**
 * Fully resolved style for [org.basnalcorp.shared.systems.handwritten.DrawingSurface]. No inherit sentinels.
 */
data class PageSurfaceStyle(
    val pattern: PagePatternId,
    val textureId: PageTextureId,
    val customTextureRelPath: String?,
    val paperColorArgb: Long,
    val patternSpacingDp: Float,
) {
    companion object {
        /** Matches today's hardcoded DrawingSurface look. */
        val BuiltIn: PageSurfaceStyle = PageSurfaceStyle(
            pattern = PagePatternId.Dotted,
            textureId = PageTextureId.PaperGrain,
            customTextureRelPath = null,
            paperColorArgb = DEFAULT_PAPER_COLOR_ARGB,
            patternSpacingDp = DEFAULT_PATTERN_SPACING_DP,
        )
    }
}

const val DEFAULT_PAPER_COLOR_ARGB = 0xFFFAF7F0L
const val DEFAULT_PATTERN_SPACING_DP = 16f

/** Frontmatter keys for per-page overrides. */
object PageSurfaceFrontmatterKeys {
    const val PATTERN = "page_pattern"
    const val TEXTURE = "page_texture"
    const val TEXTURE_PATH = "page_texture_path"
    const val PAPER_COLOR = "page_paper_color"
}

/** Property file keys (library + notebook.page.properties). */
object PageSurfacePropertyKeys {
    const val PATTERN = "page.surface.pattern"
    const val TEXTURE = "page.surface.texture"
    const val CUSTOM_TEXTURE = "page.surface.customTexture"
    const val PAPER_COLOR = "page.surface.paperColor"
}

const val NOTEBOOK_PAGE_SURFACE_FILENAME = "notebook.page.properties"
