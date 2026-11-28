package org.basnalcorp.shared.systems.pagesurface

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PageSurfaceResolveTest {

    @Test
    fun builtInWhenAllEmpty() {
        val style = resolvePageSurfaceStyle()
        assertEquals(PagePatternId.Dotted, style.pattern)
        assertEquals(PageTextureId.PaperGrain, style.textureId)
        assertNull(style.customTextureRelPath)
        assertEquals(DEFAULT_PAPER_COLOR_ARGB, style.paperColorArgb)
    }

    @Test
    fun pageOverridesNotebookAndLibrary() {
        val style = resolvePageSurfaceStyle(
            page = PageSurfaceSpec(pattern = PagePatternId.Grid),
            notebook = PageSurfaceSpec(pattern = PagePatternId.Ruled),
            library = PageSurfaceSpec(pattern = PagePatternId.Blank),
        )
        assertEquals(PagePatternId.Grid, style.pattern)
    }

    @Test
    fun notebookOverridesLibrary() {
        val style = resolvePageSurfaceStyle(
            notebook = PageSurfaceSpec(pattern = PagePatternId.EnglishRuled),
            library = PageSurfaceSpec(pattern = PagePatternId.Blank),
        )
        assertEquals(PagePatternId.EnglishRuled, style.pattern)
    }

    @Test
    fun libraryOverridesBuiltIn() {
        val style = resolvePageSurfaceStyle(
            library = PageSurfaceSpec(pattern = PagePatternId.Ruled, textureId = PageTextureId.None),
        )
        assertEquals(PagePatternId.Ruled, style.pattern)
        assertEquals(PageTextureId.None, style.textureId)
    }

    @Test
    fun textureNoneBeatsLibraryGrain() {
        val style = resolvePageSurfaceStyle(
            page = PageSurfaceSpec(textureId = PageTextureId.None),
            library = PageSurfaceSpec(textureId = PageTextureId.PaperGrain),
        )
        assertEquals(PageTextureId.None, style.textureId)
    }

    @Test
    fun customPathEmptyClearsInheritedPath() {
        val style = resolvePageSurfaceStyle(
            page = PageSurfaceSpec(customTextureRelPath = ""),
            notebook = PageSurfaceSpec(customTextureRelPath = "nb/textures/a.png"),
        )
        assertNull(style.customTextureRelPath)
    }

    @Test
    fun customPathWinsFromPage() {
        val style = resolvePageSurfaceStyle(
            page = PageSurfaceSpec(customTextureRelPath = "nb/textures/page.png"),
            notebook = PageSurfaceSpec(customTextureRelPath = "nb/textures/nb.png"),
        )
        assertEquals("nb/textures/page.png", style.customTextureRelPath)
    }

    @Test
    fun frontmatterRoundTrip() {
        val spec = PageSurfaceSpec(
            pattern = PagePatternId.Grid,
            textureId = PageTextureId.None,
            customTextureRelPath = "x/y.png",
            paperColorArgb = 0xFFFFFFFFL,
        )
        val patch = frontmatterPatchFromSpec(spec)
        val map = patch.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
        val parsed = pageSpecFromFrontmatter(map)
        assertEquals(spec.pattern, parsed.pattern)
        assertEquals(spec.textureId, parsed.textureId)
        assertEquals(spec.customTextureRelPath, parsed.customTextureRelPath)
        assertEquals(spec.paperColorArgb, parsed.paperColorArgb)
    }

    @Test
    fun propertiesRoundTrip() {
        val spec = PageSurfaceSpec(
            pattern = PagePatternId.Blank,
            textureId = PageTextureId.PaperGrain,
            paperColorArgb = 0xFFFAF7F0L,
        )
        val parsed = parsePageSurfaceProperties(serializePageSurfaceSpec(spec))
        assertEquals(spec.pattern, parsed.pattern)
        assertEquals(spec.textureId, parsed.textureId)
        assertEquals(spec.paperColorArgb, parsed.paperColorArgb)
    }
}
