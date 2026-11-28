package org.basnalcorp.shared.systems.configurations

interface IConfigValue

data class MapConfigValue(
    val entries: Map<String, Any>,
) : IConfigValue

data class ConfigOpResult<T>(
    val status: ConfigOpStatus,
    val configValue: T? = null,
)

sealed interface ConfigOpStatus {
    data object Ok : ConfigOpStatus
    data class ConfigTypeNotSupported(val message: String) : ConfigOpStatus
    data class InvalidValueType(val message: String) : ConfigOpStatus
    data class KeyConflict(val message: String) : ConfigOpStatus
}

enum class ConfigKind { INT, FLOAT, STRING, OBJECT, NONE }

internal fun kindOf(value: Any): ConfigKind = when (value) {
    is Int -> ConfigKind.INT
    is Float -> ConfigKind.FLOAT
    is String -> ConfigKind.STRING
    is IConfigValue -> ConfigKind.OBJECT
    else -> ConfigKind.NONE
}