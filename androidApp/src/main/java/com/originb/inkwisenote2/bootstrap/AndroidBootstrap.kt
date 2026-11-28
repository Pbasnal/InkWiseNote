package com.originb.inkwisenote2.bootstrap

import android.app.Application
import com.originb.inkwisenote2.BuildConfig
import org.basnalcorp.shared.bootstrap.AppSecretsConfig
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.bootstrap.PlatformInfo

fun Application.toBootstrapConfig(): BootstrapConfig {
    val storageRoot = filesDir.absolutePath
    return BootstrapConfig(
        storageRoot = storageRoot,
        notesRoot = "$storageRoot/notes",
        secrets = AppSecretsConfig(
            visionApiKey = BuildConfig.VISION_API_KEY,
            visionApiEndpoint = BuildConfig.VISION_API_ENDPOINT,
        ),
        platform = PlatformInfo.Android,
    )
}
