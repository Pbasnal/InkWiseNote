package org.basnalcorp.shared.systems.pagesurface

import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.colorToHex
import org.basnalcorp.shared.systems.chroniclecore.parseColorHex
import org.basnalcorp.shared.systems.configurations.parsePropertiesFile

fun notebookPageSurfacePath(notesRoot: String, notebookId: String): String =
    "$notesRoot/$notebookId/$NOTEBOOK_PAGE_SURFACE_FILENAME"

fun serializePageSurfaceSpec(spec: PageSurfaceSpec): String = buildString {
    append("# Chronicle notebook page surface (pattern + texture)\n")
    spec.pattern?.let {
        append(PageSurfacePropertyKeys.PATTERN).append('=').append(PagePatternId.toKey(it)).append('\n')
    }
    if (spec.textureId != PageTextureId.Unset) {
        append(PageSurfacePropertyKeys.TEXTURE).append('=').append(PageTextureId.toKey(spec.textureId)).append('\n')
    }
    when {
        spec.customTextureRelPath == null -> Unit
        spec.customTextureRelPath.isEmpty() ->
            append(PageSurfacePropertyKeys.CUSTOM_TEXTURE).append('=').append('\n')
        else ->
            append(PageSurfacePropertyKeys.CUSTOM_TEXTURE).append('=').append(spec.customTextureRelPath).append('\n')
    }
    spec.paperColorArgb?.let {
        append(PageSurfacePropertyKeys.PAPER_COLOR).append('=').append(colorToHex(it)).append('\n')
    }
}

fun parsePageSurfaceProperties(content: String): PageSurfaceSpec {
    val props = parsePropertiesFile(content)
    val hasCustomKey = props.containsKey(PageSurfacePropertyKeys.CUSTOM_TEXTURE)
    val customRaw = props[PageSurfacePropertyKeys.CUSTOM_TEXTURE]
    return PageSurfaceSpec(
        pattern = PagePatternId.fromKey(props[PageSurfacePropertyKeys.PATTERN]),
        textureId = PageTextureId.fromKey(props[PageSurfacePropertyKeys.TEXTURE]),
        customTextureRelPath = when {
            !hasCustomKey -> null
            customRaw.isNullOrBlank() -> ""
            else -> customRaw
        },
        paperColorArgb = parseColorHex(props[PageSurfacePropertyKeys.PAPER_COLOR]),
    )
}

fun loadNotebookPageSurface(
    fileSystem: ChronicleFileSystem,
    notesRoot: String,
    notebookId: String,
): PageSurfaceSpec {
    val path = notebookPageSurfacePath(notesRoot, notebookId)
    if (!fileSystem.exists(path)) return PageSurfaceSpec()
    return parsePageSurfaceProperties(fileSystem.readTextFile(path))
}

fun saveNotebookPageSurface(
    fileSystem: ChronicleFileSystem,
    notesRoot: String,
    notebookId: String,
    spec: PageSurfaceSpec,
) {
    val path = notebookPageSurfacePath(notesRoot, notebookId)
    if (spec == PageSurfaceSpec()) {
        if (fileSystem.exists(path)) fileSystem.deleteFile(path)
        return
    }
    fileSystem.writeTextFile(path, serializePageSurfaceSpec(spec))
}

fun pageSpecFromFrontmatter(frontmatter: Map<String, String>): PageSurfaceSpec {
    val hasPath = frontmatter.containsKey(PageSurfaceFrontmatterKeys.TEXTURE_PATH)
    val pathRaw = frontmatter[PageSurfaceFrontmatterKeys.TEXTURE_PATH]
    return PageSurfaceSpec(
        pattern = PagePatternId.fromKey(frontmatter[PageSurfaceFrontmatterKeys.PATTERN]),
        textureId = PageTextureId.fromKey(frontmatter[PageSurfaceFrontmatterKeys.TEXTURE]),
        customTextureRelPath = when {
            !hasPath -> null
            pathRaw.isNullOrBlank() -> ""
            else -> pathRaw
        },
        paperColorArgb = parseColorHex(frontmatter[PageSurfaceFrontmatterKeys.PAPER_COLOR]),
    )
}

/**
 * Frontmatter patch for a page-level spec.
 * `null` value means remove the key (inherit).
 */
fun frontmatterPatchFromSpec(spec: PageSurfaceSpec): Map<String, String?> {
    val patch = linkedMapOf<String, String?>()
    patch[PageSurfaceFrontmatterKeys.PATTERN] = spec.pattern?.let { PagePatternId.toKey(it) }
    patch[PageSurfaceFrontmatterKeys.TEXTURE] =
        if (spec.textureId == PageTextureId.Unset) null else PageTextureId.toKey(spec.textureId)
    patch[PageSurfaceFrontmatterKeys.TEXTURE_PATH] = when (val p = spec.customTextureRelPath) {
        null -> null
        else -> p
    }
    patch[PageSurfaceFrontmatterKeys.PAPER_COLOR] = spec.paperColorArgb?.let { colorToHex(it) }
    return patch
}

fun resolvePageSurfaceStyle(
    page: PageSurfaceSpec = PageSurfaceSpec(),
    notebook: PageSurfaceSpec = PageSurfaceSpec(),
    library: PageSurfaceSpec = PageSurfaceSpec(),
    builtIn: PageSurfaceStyle = PageSurfaceStyle.BuiltIn,
): PageSurfaceStyle {
    val pattern = page.pattern ?: notebook.pattern ?: library.pattern ?: builtIn.pattern

    val textureId = when {
        page.textureId != PageTextureId.Unset -> page.textureId
        notebook.textureId != PageTextureId.Unset -> notebook.textureId
        library.textureId != PageTextureId.Unset -> library.textureId
        else -> builtIn.textureId
    }

    val customPath = when {
        page.customTextureRelPath != null -> page.customTextureRelPath.ifBlank { null }
        notebook.customTextureRelPath != null -> notebook.customTextureRelPath.ifBlank { null }
        library.customTextureRelPath != null -> library.customTextureRelPath.ifBlank { null }
        else -> builtIn.customTextureRelPath
    }

    val paper = page.paperColorArgb
        ?: notebook.paperColorArgb
        ?: library.paperColorArgb
        ?: builtIn.paperColorArgb

    val spacing = when (pattern) {
        PagePatternId.Dotted -> builtIn.patternSpacingDp
        PagePatternId.Ruled, PagePatternId.EnglishRuled -> 28f
        PagePatternId.Grid -> 24f
        PagePatternId.Blank -> builtIn.patternSpacingDp
    }

    // Custom path wins over built-in texture id for drawing (textureId still used if path null).
    val effectiveTexture = if (!customPath.isNullOrBlank()) {
        // Keep resolved textureId for UI; renderer prefers custom path.
        textureId
    } else {
        textureId
    }

    return PageSurfaceStyle(
        pattern = pattern,
        textureId = if (effectiveTexture == PageTextureId.Unset) PageTextureId.None else effectiveTexture,
        customTextureRelPath = customPath,
        paperColorArgb = paper,
        patternSpacingDp = spacing,
    )
}
