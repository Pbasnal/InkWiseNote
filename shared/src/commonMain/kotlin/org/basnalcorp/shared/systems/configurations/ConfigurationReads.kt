package org.basnalcorp.shared.systems.configurations

fun IConfigurationSystem.readStringOrDefault(key: String, default: String): String {
    return try {
        val result = readValue<String>(key)
        if (result.status is ConfigOpStatus.Ok && result.configValue != null) {
            result.configValue as String
        } else {
            default
        }
    } catch (_: ClassCastException) {
        // Properties bootstrap may decode numeric strings as Int/Float.
        default
    }
}

fun IConfigurationSystem.readIntOrDefault(key: String, default: Int): Int {
    return try {
        val result = readValue<Int>(key)
        if (result.status is ConfigOpStatus.Ok && result.configValue != null) {
            result.configValue as Int
        } else {
            default
        }
    } catch (_: ClassCastException) {
        default
    }
}

fun IConfigurationSystem.readFloatOrDefault(key: String, default: Float): Float {
    return try {
        val result = readValue<Float>(key)
        if (result.status is ConfigOpStatus.Ok && result.configValue != null) {
            result.configValue as Float
        } else {
            // Bare integers in properties decode as Int; accept them for float keys.
            try {
                val asInt = readValue<Int>(key)
                if (asInt.status is ConfigOpStatus.Ok && asInt.configValue != null) {
                    (asInt.configValue as Int).toFloat()
                } else {
                    default
                }
            } catch (_: ClassCastException) {
                default
            }
        }
    } catch (_: ClassCastException) {
        try {
            val asInt = readValue<Int>(key)
            if (asInt.status is ConfigOpStatus.Ok && asInt.configValue != null) {
                (asInt.configValue as Int).toFloat()
            } else {
                default
            }
        } catch (_: ClassCastException) {
            default
        }
    }
}

fun IConfigurationSystem.handwrittenConfig(): org.basnalcorp.shared.systems.handwritten.HandwrittenConfig =
    org.basnalcorp.shared.systems.handwritten.HandwrittenConfig.from(this)
