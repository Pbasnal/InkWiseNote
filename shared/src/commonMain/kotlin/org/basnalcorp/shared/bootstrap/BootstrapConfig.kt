package org.basnalcorp.shared.bootstrap

data class AppSecretsConfig(
    val visionApiKey: String = "",
    val visionApiEndpoint: String = "",
)

enum class PlatformInfo {
    Android,
    Desktop,
    Ios,
}

/**
 * Platform-neutral bootstrap inputs. Host apps construct this once and pass it to [InkWiseBootstrap.start].
 */
data class BootstrapConfig(
    val storageRoot: String,
    val notesRoot: String,
    val secrets: AppSecretsConfig = AppSecretsConfig(),
    val platform: PlatformInfo,
) {
    companion object {
        fun desktop(
            storageRoot: String = defaultDesktopStorageRoot(),
            secrets: AppSecretsConfig = AppSecretsConfig(),
        ): BootstrapConfig = BootstrapConfig(
            storageRoot = storageRoot,
            notesRoot = "$storageRoot/notes",
            secrets = secrets,
            platform = PlatformInfo.Desktop,
        )
    }
}

expect fun defaultDesktopStorageRoot(): String
