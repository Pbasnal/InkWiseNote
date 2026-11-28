package org.basnalcorp.shared.systems.pagesurface

import kotlinx.coroutines.runBlocking
import org.basnalcorp.shared.bootstrap.PlatformInfo
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileEntry
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.configurations.ConfigFileAccess
import org.basnalcorp.shared.systems.configurations.ConfigurationSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageSurfaceSystemSmokeTest {

    @Test
    fun liveCascadeLibraryNotebookPageAndBlankCustom() = runBlocking {
        val mem = InMemoryFs()
        val config = ConfigurationSystem(mem, "/storage/config", PlatformInfo.Desktop)
        val system = PageSurfaceSystem(
            configuration = config,
            fileSystem = mem,
            notesRoot = "/storage/notes",
            storageRoot = "/storage",
        )

        // Built-in when nothing set
        var style = system.resolve(notebookId = "nb1")
        assertEquals(PagePatternId.Dotted, style.pattern)
        assertEquals(PageTextureId.PaperGrain, style.textureId)

        system.saveLibrarySpec(
            PageSurfaceSpec(pattern = PagePatternId.Blank, textureId = PageTextureId.None),
        )
        assertTrue(system.revision.value >= 1)
        style = system.resolve(notebookId = "nb1")
        assertEquals(PagePatternId.Blank, style.pattern)
        assertEquals(PageTextureId.None, style.textureId)

        system.saveNotebookSpec(
            "nb1",
            PageSurfaceSpec(
                pattern = PagePatternId.Grid,
                customTextureRelPath = "nb1/textures/grain.png",
            ),
        )
        style = system.resolve(notebookId = "nb1")
        assertEquals(PagePatternId.Grid, style.pattern)
        assertEquals("nb1/textures/grain.png", style.customTextureRelPath)

        // Page override sticky over notebook
        val page = PageSurfaceSpec(pattern = PagePatternId.Ruled, textureId = PageTextureId.None)
        style = system.resolve(page = page, notebookId = "nb1")
        assertEquals(PagePatternId.Ruled, style.pattern)
        assertEquals(PageTextureId.None, style.textureId)
        // custom path still from notebook when page does not clear it
        assertEquals("nb1/textures/grain.png", style.customTextureRelPath)

        // Page clears custom path
        style = system.resolve(
            page = PageSurfaceSpec(customTextureRelPath = ""),
            notebookId = "nb1",
        )
        assertNull(style.customTextureRelPath)
        assertEquals(PagePatternId.Grid, style.pattern)

        // Notebook file deleted when reset to inherit
        system.saveNotebookSpec("nb1", PageSurfaceSpec())
        assertTrue(!mem.exists("/storage/notes/nb1/notebook.page.properties"))
    }
}

private class InMemoryFs : ChronicleFileSystem, ConfigFileAccess {
    private val files = mutableMapOf<String, String>()
    private val dirs = mutableSetOf<String>()

    override fun readTextFile(path: String): String =
        files[path] ?: error("missing $path")

    override fun writeTextFile(path: String, content: String) {
        val parent = path.substringBeforeLast('/', missingDelimiterValue = "")
        if (parent.isNotEmpty()) dirs.add(parent)
        files[path] = content
    }

    override fun createDirectory(path: String): Boolean {
        dirs.add(path)
        return true
    }

    override fun deleteFile(path: String): Boolean {
        files.remove(path)
        return true
    }

    override fun deleteDirectory(path: String): Boolean {
        files.keys.filter { it == path || it.startsWith("$path/") }.toList().forEach { files.remove(it) }
        dirs.removeAll { it == path || it.startsWith("$path/") }
        return true
    }

    override fun renameDirectory(oldPath: String, newPath: String): Boolean = false

    override fun exists(path: String): Boolean = files.containsKey(path) || dirs.contains(path)

    override fun listDirectory(path: String): List<ChronicleFileEntry> = emptyList()
}
