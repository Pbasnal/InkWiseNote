package org.basnalcorp.shared.systems.chroniclecore

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotebookAppearanceTest {

    @Test
    fun roundTripNewFormat() {
        val original = NotebookAppearance(
            pagesColorArgb = DEFAULT_PAGES_COLOR,
            coverColorArgb = 0xFFFAF7F0L,
            ribbonColorArgb = 0xFFD95338L,
            clipColorArgb = 0xFFE5DFD2L,
            emblemId = NotebookEmblemId.Nib,
            emblemAlignment = NotebookCoverAnchor.BottomEnd,
            titleAlignment = NotebookCoverAnchor.Center,
            shadowElevationDp = 8,
            titleFontId = NotebookTitleFontId.Script,
        )
        val parsed = parseNotebookAppearanceFile(serializeNotebookAppearance(original))
        assertEquals(original, parsed)
    }

    @Test
    fun legacyClothIndexFallback() {
        val content = """
            cover.clothIndex=2
            cover.emblem=emblem_botanical
            cover.shadowDp=4
            title.font=serif
        """.trimIndent()
        val parsed = parseNotebookAppearanceFile(content)
        assertEquals(0xFF25589BL, parsed.ribbonColorArgb)
        assertEquals(DEFAULT_COVER_COLOR, parsed.coverColorArgb)
    }

    @Test
    fun legacySpineColorKey() {
        val content = """
            spine.color=#1E6B52
            cover.color=#FAF7F0
        """.trimIndent()
        val parsed = parseNotebookAppearanceFile(content)
        assertEquals(0xFF1E6B52L, parsed.ribbonColorArgb)
    }

    @Test
    fun parseColorHexVariants() {
        assertEquals(0xFFFAF7F0L, parseColorHex("#FAF7F0"))
        assertEquals(0xFFFAF7F0L, parseColorHex("FAF7F0"))
        assertTrue(colorToHex(0xFF1E6B52L).equals("#1E6B52", ignoreCase = true))
    }
}