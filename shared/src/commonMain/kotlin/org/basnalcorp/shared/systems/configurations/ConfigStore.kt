package org.basnalcorp.shared.systems.configurations

class ConfigStore<T> {
    private val propertiesConfigs = mutableMapOf<String, T>()
    private val userConfigs = mutableMapOf<String, T>()

    fun readConfig(key: String): ConfigOpResult<T> {
        return listOf(userConfigs[key], propertiesConfigs[key])
            .firstNotNullOfOrNull { it }
            ?.let { ConfigOpResult(ConfigOpStatus.Ok, it) }
            ?: ConfigOpResult(
                ConfigOpStatus.ConfigTypeNotSupported("$key doesn't exist for requested value type"),
            )
    }

    fun putProperty(key: String, value: T) {
        propertiesConfigs[key] = value
    }

    fun saveUserConfig(key: String, value: T): T {
        userConfigs[key] = value
        return value
    }

    fun getUserValue(key: String): T? = userConfigs[key]

    fun containsKey(key: String): Boolean =
        userConfigs.containsKey(key) || propertiesConfigs.containsKey(key)

    fun userEntries(): Map<String, T> = userConfigs.toMap()
}