package org.basnalcorp.shared.systems.chroniclecore

import org.basnalcorp.shared.systems.configurations.ConfigOpResult
import org.basnalcorp.shared.systems.configurations.ConfigOpStatus
import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LastOpenedPageStoreTest {

    private class FakeConfig : IConfigurationSystem {
        val strings = mutableMapOf<String, String>()
        var commits = 0

        @Suppress("UNCHECKED_CAST")
        override fun <T> readValue(key: String): ConfigOpResult<T> {
            val value = strings[key] as? T
            return if (value != null) {
                ConfigOpResult(ConfigOpStatus.Ok, value)
            } else {
                ConfigOpResult(ConfigOpStatus.ConfigTypeNotSupported("missing"), null)
            }
        }

        override fun <T> saveUserConfig(key: String, entry: T): ConfigOpStatus {
            strings[key] = entry.toString()
            return ConfigOpStatus.Ok
        }

        override fun commitUserChanges(): ConfigOpStatus {
            commits++
            return ConfigOpStatus.Ok
        }
    }

    @Test
    fun getReturnsNullWhenMissing() {
        val store = LastOpenedPageStore(FakeConfig())
        assertNull(store.get("nb"))
    }

    @Test
    fun setAndGetRoundTrip() {
        val config = FakeConfig()
        val store = LastOpenedPageStore(config)
        store.set("Research", 42L)
        assertEquals(42L, store.get("Research"))
        assertEquals("42", config.strings[ConfigurationKeys.chronicleLastNoteIdKey("Research")])
        assertEquals(1, config.commits)
    }

    @Test
    fun renameMovesKey() {
        val config = FakeConfig()
        val store = LastOpenedPageStore(config)
        store.set("Old", 9L)
        store.renameNotebook("Old", "New")
        assertEquals(9L, store.get("New"))
        assertNull(store.get("Old"))
        assertEquals("", config.strings[ConfigurationKeys.chronicleLastNoteIdKey("Old")])
    }
}
