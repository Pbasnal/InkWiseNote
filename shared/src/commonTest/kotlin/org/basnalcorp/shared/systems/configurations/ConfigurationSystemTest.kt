package org.basnalcorp.shared.systems.configurations

import org.basnalcorp.shared.bootstrap.PlatformInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigurationSystemTest {

    private val fs = InMemoryConfigFileAccess()

    @Test
    fun bootstrapLoadsEmbeddedDefaults() {
        val config = ConfigurationSystem(
            fileAccess = fs,
            configRoot = "/cfg",
            platform = PlatformInfo.Desktop,
        )
        val width = config.readValue<Int>("handwritten.canvas.width")
        assertTrue(width.status is ConfigOpStatus.Ok)
        assertEquals(595, width.configValue)
    }

    @Test
    fun userSaveAndCommitPersists() {
        val config = ConfigurationSystem(fs, "/cfg", PlatformInfo.Desktop)
        assertEquals(ConfigOpStatus.Ok, config.saveUserConfig("notebook.library.gridMinDp", 200))
        assertEquals(ConfigOpStatus.Ok, config.commitUserChanges())
        assertTrue(fs.exists("/cfg/user.properties"))
        val reloaded = ConfigurationSystem(fs, "/cfg", PlatformInfo.Desktop)
        val grid = reloaded.readValue<Int>("notebook.library.gridMinDp")
        assertEquals(200, grid.configValue)
    }

    @Test
    fun newKeySaveAllowed() {
        val config = ConfigurationSystem(fs, "/cfg", PlatformInfo.Desktop)
        assertEquals(ConfigOpStatus.Ok, config.saveUserConfig("custom.label", "draft"))
        val read = config.readValue<String>("custom.label")
        assertEquals("draft", read.configValue)
    }

    @Test
    fun commitMergesMultipleUserOverrides() {
        val config = ConfigurationSystem(fs, "/cfg", PlatformInfo.Desktop)
        assertEquals(ConfigOpStatus.Ok, config.saveUserConfig("notebook.library.gridMinDp", 210))
        assertEquals(ConfigOpStatus.Ok, config.commitUserChanges())
        assertEquals(ConfigOpStatus.Ok, config.saveUserConfig("custom.label", "kept"))
        assertEquals(ConfigOpStatus.Ok, config.commitUserChanges())
        val reloaded = ConfigurationSystem(fs, "/cfg", PlatformInfo.Desktop)
        assertEquals(210, reloaded.readValue<Int>("notebook.library.gridMinDp").configValue)
        assertEquals("kept", reloaded.readValue<String>("custom.label").configValue)
    }
}

private class InMemoryConfigFileAccess : ConfigFileAccess {
    private val files = mutableMapOf<String, String>()

    override fun readTextFile(path: String): String =
        files[path] ?: error("missing $path")

    override fun writeTextFile(path: String, content: String) {
        files[path] = content
    }

    override fun exists(path: String): Boolean = files.containsKey(path)

    override fun createDirectory(path: String): Boolean = true
}