package org.basnalcorp.shared

import org.basnalcorp.shared.bootstrap.BootstrapHolder

actual class AppSecrets actual constructor() {
    actual val visionApiKey: String
        get() = BootstrapHolder.requireConfig().secrets.visionApiKey
    actual val visionApiEndpoint: String
        get() = BootstrapHolder.requireConfig().secrets.visionApiEndpoint
}
