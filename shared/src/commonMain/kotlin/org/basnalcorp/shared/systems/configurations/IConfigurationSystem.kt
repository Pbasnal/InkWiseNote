package org.basnalcorp.shared.systems.configurations

interface IConfigurationSystem {
    fun <T> readValue(key: String): ConfigOpResult<T>
    fun <T> saveUserConfig(key: String, entry: T): ConfigOpStatus
}

interface IConfigValue {}


class ConfigurationSystem() : IConfigurationSystem {

    val intConfigStore = ConfigStore<Int>()
    val floatConfigStore = ConfigStore<Float>()
    val stringConfigStore = ConfigStore<String>()
    val valueConfigStore = ConfigStore<IConfigValue>()

    override fun <T> readValue(key: String): ConfigOpResult<T> {
        val raw: ConfigOpResult<*> = when (locateKey(key)) {
            ConfigKind.INT -> intConfigStore.readConfig(key)
            ConfigKind.FLOAT -> floatConfigStore.readConfig(key)
            ConfigKind.STRING -> stringConfigStore.readConfig(key)
            ConfigKind.OBJECT -> valueConfigStore.readConfig(key)
            ConfigKind.NONE -> ConfigOpResult(
                ConfigOpStatus.ConfigTypeNotSupported("Key '$key' not found"), null
            )
        }

        @Suppress("UNCHECKED_CAST")
        return ConfigOpResult(raw.status, raw.configValue as T?)
    }

    override fun <T> saveUserConfig(key: String, entry: T): ConfigOpStatus {

        val attempted = when (entry) {
            is Int -> ConfigKind.INT
            is Float -> ConfigKind.FLOAT
            is String -> ConfigKind.STRING
            is IConfigValue -> ConfigKind.OBJECT
            else -> ConfigKind.NONE
        }

        val valueIsValid = locateKey(key) == attempted

        val saveResult = when (valueIsValid) {
            true -> when (attempted) {
                ConfigKind.INT -> {
                    intConfigStore.saveUserConfig(key, entry as Int)
                    ConfigOpStatus.Ok
                }

                ConfigKind.FLOAT -> {
                    floatConfigStore.saveUserConfig(key, entry as Float)
                    ConfigOpStatus.Ok
                }

                ConfigKind.STRING -> {
                    stringConfigStore.saveUserConfig(key, entry as String)
                    ConfigOpStatus.Ok
                }

                ConfigKind.OBJECT -> {
                    valueConfigStore.saveUserConfig(key, entry as IConfigValue)
                    ConfigOpStatus.Ok
                }

                ConfigKind.NONE -> ConfigOpStatus.ConfigTypeNotSupported("Provided value type is not supported")
            }

            false -> {
                ConfigOpStatus.InvalidValueType("Provided value type is invalid for key: $key")
            }
        }

        return saveResult
    }


    private fun locateKey(key: String): ConfigKind = when {
        intConfigStore.containsKey(key) -> ConfigKind.INT
        floatConfigStore.containsKey(key) -> ConfigKind.FLOAT
        stringConfigStore.containsKey(key) -> ConfigKind.STRING
        valueConfigStore.containsKey(key) -> ConfigKind.OBJECT
        else -> ConfigKind.NONE
    }

}

class ConfigStore<T>() {
    val propertiesConfigs: Map<String, T> = mapOf()
    val userConfigs: MutableMap<String, T> = mutableMapOf()


    fun readConfig(key: String): ConfigOpResult<T> {
        return listOf(userConfigs[key], propertiesConfigs[key])
            .firstNotNullOfOrNull { it }
            ?.let { ConfigOpResult(ConfigOpStatus.Ok, it) }
            ?: ConfigOpResult(ConfigOpStatus.ConfigTypeNotSupported("$key doesn't exists for requested value type"))
    }

    fun saveUserConfig(key: String, value: T): T {
        userConfigs[key] = value
        return value
    }

    fun containsKey(key: String): Boolean {
        return userConfigs.containsKey(key) || propertiesConfigs.containsKey(key)
    }
}


data class ConfigOpResult<T>(
    val status: ConfigOpStatus,
    val configValue: T? = null
)

sealed interface ConfigOpStatus {
    data object Ok : ConfigOpStatus
    data class ConfigTypeNotSupported(val message: String) : ConfigOpStatus
    data class InvalidValueType(val message: String) : ConfigOpStatus
}

enum class ConfigKind { INT, FLOAT, STRING, OBJECT, NONE }