package org.basnalcorp.shared.bootstrap

import org.basnalcorp.shared.di.bootstrapModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin

/**
 * Single composition root for all platforms. Replaces imperative setXxx() calls in Application.onCreate.
 */
object InkWiseBootstrap {
    fun start(
        config: BootstrapConfig,
        configure: KoinApplication.() -> Unit,
    ): KoinApplication {
        BootstrapHolder.install(config)
        return startKoin {
            modules(bootstrapModule(config))
            configure()
        }
    }
}
