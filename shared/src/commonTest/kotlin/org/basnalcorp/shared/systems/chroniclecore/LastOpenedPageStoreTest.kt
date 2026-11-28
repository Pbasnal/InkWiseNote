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
        val values = mutableMapOf<String, Any>()
        var commits = 0

        @Suppress("UNCHECKED_CAST")
        override fun <T> readValue(key: String): ConfigOpResult<T> {
            val value = values[key] ?: return ConfigOpResult(
                ConfigOpStatus.ConfigTypeNotSupported("missing"),
                null,
            )
            return try {
                ConfigOpResult(ConfigOpStatus.Ok, value as T)
            } catch (_: ClassCastException) {
                ConfigOpResult(
                    ConfigOpStatus.InvalidValueType("cast failed"),
                    null,
                )
            }
        }

        override fun <T> saveUserConfig(key: String, entry: T): ConfigOpStatus {
            values[key] = entry as Any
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
    fun setAndGetRoundTripUsesPrefixedString() {
        val config = FakeConfig()
        val store = LastOpenedPageStore(config)
        store.set("Research", 42L)
        assertEquals("n:42", config.values[ConfigurationKeys.chronicleLastNoteIdKey("Research")])
        assertEquals(42L, store.get("Research"))
        assertEquals(1, config.commits)
    }

    @Test
    fun getAcceptsLegacyBareNumericString() {
        val config = FakeConfig()
        config.values[ConfigurationKeys.chronicleLastNoteIdKey("nb")] = "99"
        assertEquals(99L, LastOpenedPageStore(config).get("nb"))
    }

    @Test
    fun getAcceptsLegacyIntWithoutCrashing() {
        val config = FakeConfig()
        config.values[ConfigurationKeys.chronicleLastNoteIdKey("nb")] = 77
        assertEquals(77L, LastOpenedPageStore(config).get("nb"))
    }

    @Test
    fun getAcceptsLegacyFloatWithoutCrashing() {
        val config = FakeConfig()
        config.values[ConfigurationKeys.chronicleLastNoteIdKey("nb")] = 55f
        assertEquals(55L, LastOpenedPageStore(config).get("nb"))
    }

    @Test
    fun renameMovesKey() {
        val config = FakeConfig()
        val store = LastOpenedPageStore(config)
        store.set("Old", 9L)
        store.renameNotebook("Old", "New")
        assertEquals(9L, store.get("New"))
        assertNull(store.get("Old"))
    }

    @Test
    fun parseStoredNoteId() {
        assertEquals(12L, LastOpenedPageStore.parseStoredNoteId("n:12"))
        assertEquals(12L, LastOpenedPageStore.parseStoredNoteId("12"))
        assertNull(LastOpenedPageStore.parseStoredNoteId(""))
    }
}
