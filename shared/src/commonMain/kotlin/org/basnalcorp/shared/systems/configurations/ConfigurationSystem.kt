package org.basnalcorp.shared.systems.configurations

import org.basnalcorp.shared.bootstrap.PlatformInfo

interface IConfigurationSystem {
    fun <T> readValue(key: String): ConfigOpResult<T>
    fun <T> saveUserConfig(key: String, entry: T): ConfigOpStatus
    fun commitUserChanges(): ConfigOpStatus
}

class ConfigurationSystem(
    private val fileAccess: ConfigFileAccess,
    private val configRoot: String,
    platform: PlatformInfo,
    embeddedDefaults: String = ConfigurationDefaults.EMBEDDED_PROPERTIES,
    additionalPropertyFileNames: List<String> = emptyList(),
) : IConfigurationSystem {

    private val intConfigStore = ConfigStore<Int>()
    private val floatConfigStore = ConfigStore<Float>()
    private val stringConfigStore = ConfigStore<String>()
    private val valueConfigStore = ConfigStore<IConfigValue>()

    private val userConfigPath = "$configRoot/user.properties"
    private val userDirtyKeys = mutableSetOf<String>()

    private val layeredPropertyPaths: List<String> = buildList {
        add("$configRoot/${ConfigurationDefaults.FILE_NAME}")
        add("$configRoot/profile-${platform.name.lowercase()}.properties")
        addAll(additionalPropertyFileNames.map { name ->
            if (name.contains('/')) name else "$configRoot/$name"
        })
    }

    init {
        bootstrap(embeddedDefaults)
    }

    private var loadedEmbeddedDefaults: String = embeddedDefaults

    /** Loads embedded defaults, then on-disk property layers (low → high), then user overrides. */
    fun bootstrap(embeddedDefaults: String = ConfigurationDefaults.EMBEDDED_PROPERTIES) {
        loadedEmbeddedDefaults = embeddedDefaults
        applyPropertiesContent(embeddedDefaults, userLayer = false)
        seedDiskLayerFilesIfMissing()
        for (path in layeredPropertyPaths) {
            if (!fileAccess.exists(path)) continue
            applyPropertiesContent(fileAccess.readTextFile(path), userLayer = false)
        }
        if (fileAccess.exists(userConfigPath)) {
            applyPropertiesContent(fileAccess.readTextFile(userConfigPath), userLayer = true)
        }
    }

    private fun applyPropertiesContent(content: String, userLayer: Boolean) {
        for ((key, raw) in parsePropertiesFile(content)) {
            val decoded = decodePropertyValue(raw)
            assignKey(key, decoded, userLayer)
        }
    }

    private fun assignKey(key: String, value: Any, userLayer: Boolean): ConfigOpStatus {
        val attempted = kindOf(value)
        if (attempted == ConfigKind.NONE) {
            return ConfigOpStatus.ConfigTypeNotSupported("Unsupported value type for key $key")
        }
        val existing = locateKey(key)
        if (existing != ConfigKind.NONE && existing != attempted) {
            return ConfigOpStatus.KeyConflict("Key '$key' already registered as $existing")
        }
        when (attempted) {
            ConfigKind.INT -> if (userLayer) {
                intConfigStore.saveUserConfig(key, value as Int)
            } else {
                intConfigStore.putProperty(key, value as Int)
            }
            ConfigKind.FLOAT -> if (userLayer) {
                floatConfigStore.saveUserConfig(key, value as Float)
            } else {
                floatConfigStore.putProperty(key, value as Float)
            }
            ConfigKind.STRING -> if (userLayer) {
                stringConfigStore.saveUserConfig(key, value as String)
            } else {
                stringConfigStore.putProperty(key, value as String)
            }
            ConfigKind.OBJECT -> if (userLayer) {
                valueConfigStore.saveUserConfig(key, value as IConfigValue)
            } else {
                valueConfigStore.putProperty(key, value as IConfigValue)
            }
            ConfigKind.NONE -> Unit
        }
        return ConfigOpStatus.Ok
    }

    override fun <T> readValue(key: String): ConfigOpResult<T> {
        val raw: ConfigOpResult<*> = when (locateKey(key)) {
            ConfigKind.INT -> intConfigStore.readConfig(key)
            ConfigKind.FLOAT -> floatConfigStore.readConfig(key)
            ConfigKind.STRING -> stringConfigStore.readConfig(key)
            ConfigKind.OBJECT -> valueConfigStore.readConfig(key)
            ConfigKind.NONE -> ConfigOpResult(
                ConfigOpStatus.ConfigTypeNotSupported("Key '$key' not found"),
                null,
            )
        }
        @Suppress("UNCHECKED_CAST")
        return try {
            ConfigOpResult(raw.status, raw.configValue as T?)
        } catch (_: ClassCastException) {
            // Properties bootstrap may decode numeric strings as Int/Float; callers asking
            // for a different type must get a typed failure instead of a crash.
            ConfigOpResult(
                ConfigOpStatus.InvalidValueType(
                    "Key '$key' has incompatible stored type (requested cast failed)",
                ),
                null,
            )
        }
    }

    override fun <T> saveUserConfig(key: String, entry: T): ConfigOpStatus {
        val attempted = when (entry) {
            is Int -> ConfigKind.INT
            is Float -> ConfigKind.FLOAT
            is String -> ConfigKind.STRING
            is IConfigValue -> ConfigKind.OBJECT
            else -> ConfigKind.NONE
        }
        if (attempted == ConfigKind.NONE) {
            return ConfigOpStatus.ConfigTypeNotSupported("Provided value type is not supported")
        }
        val existing = locateKey(key)
        if (existing != ConfigKind.NONE && existing != attempted) {
            return ConfigOpStatus.InvalidValueType(
                "Provided value type is invalid for key: $key (existing kind: $existing)",
            )
        }
        when (attempted) {
            ConfigKind.INT -> intConfigStore.saveUserConfig(key, entry as Int)
            ConfigKind.FLOAT -> floatConfigStore.saveUserConfig(key, entry as Float)
            ConfigKind.STRING -> stringConfigStore.saveUserConfig(key, entry as String)
            ConfigKind.OBJECT -> valueConfigStore.saveUserConfig(key, entry as IConfigValue)
            ConfigKind.NONE -> Unit
        }
        userDirtyKeys.add(key)
        return ConfigOpStatus.Ok
    }

    override fun commitUserChanges(): ConfigOpStatus {
        if (userDirtyKeys.isEmpty()) return ConfigOpStatus.Ok
        val parent = userConfigPath.substringBeforeLast('/', missingDelimiterValue = "")
        if (parent.isNotEmpty()) fileAccess.createDirectory(parent)
        val entries = linkedMapOf<String, String>()
        if (fileAccess.exists(userConfigPath)) {
            entries.putAll(parsePropertiesFile(fileAccess.readTextFile(userConfigPath)))
        }
        for (key in allUserOverrideKeys()) {
            val value = resolveUserValue(key) ?: continue
            entries[key] = encodePropertyValue(value)
        }
        fileAccess.writeTextFile(userConfigPath, serializeUserProperties(entries))
        userDirtyKeys.clear()
        return ConfigOpStatus.Ok
    }

    private fun seedDiskLayerFilesIfMissing() {
        fileAccess.createDirectory(configRoot)
        val defaultsPath = "$configRoot/${ConfigurationDefaults.FILE_NAME}"
        if (!fileAccess.exists(defaultsPath)) {
            fileAccess.writeTextFile(defaultsPath, loadedEmbeddedDefaults)
        }
    }

    private fun allUserOverrideKeys(): Set<String> = buildSet {
        addAll(intConfigStore.userEntries().keys)
        addAll(floatConfigStore.userEntries().keys)
        addAll(stringConfigStore.userEntries().keys)
        addAll(valueConfigStore.userEntries().keys)
    }

    private fun resolveUserValue(key: String): Any? = when (locateKey(key)) {
        ConfigKind.INT -> intConfigStore.getUserValue(key)
        ConfigKind.FLOAT -> floatConfigStore.getUserValue(key)
        ConfigKind.STRING -> stringConfigStore.getUserValue(key)
        ConfigKind.OBJECT -> valueConfigStore.getUserValue(key)
        ConfigKind.NONE -> null
    }

    private fun locateKey(key: String): ConfigKind = when {
        intConfigStore.containsKey(key) -> ConfigKind.INT
        floatConfigStore.containsKey(key) -> ConfigKind.FLOAT
        stringConfigStore.containsKey(key) -> ConfigKind.STRING
        valueConfigStore.containsKey(key) -> ConfigKind.OBJECT
        else -> ConfigKind.NONE
    }
}