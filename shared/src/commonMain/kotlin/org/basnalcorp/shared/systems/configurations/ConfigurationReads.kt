package org.basnalcorp.shared.systems.configurations

fun IConfigurationSystem.readStringOrDefault(key: String, default: String): String {
    val result = readValue<String>(key)
    return if (result.status is ConfigOpStatus.Ok && result.configValue != null) {
        result.configValue!!
    } else {
        default
    }
}

fun IConfigurationSystem.readIntOrDefault(key: String, default: Int): Int {
    val result = readValue<Int>(key)
    return if (result.status is ConfigOpStatus.Ok && result.configValue != null) {
        result.configValue!!
    } else {
        default
    }
}

fun IConfigurationSystem.readFloatOrDefault(key: String, default: Float): Float {
    val result = readValue<Float>(key)
    return if (result.status is ConfigOpStatus.Ok && result.configValue != null) {
        result.configValue!!
    } else {
        default
    }
}

fun IConfigurationSystem.handwrittenConfig(): org.basnalcorp.shared.systems.handwritten.HandwrittenConfig =
    org.basnalcorp.shared.systems.handwritten.HandwrittenConfig.from(this)