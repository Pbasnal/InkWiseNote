package org.basnalcorp.shared.di

import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.config.DefaultInkWiseAppConfig
import org.basnalcorp.shared.config.InkWiseAppConfig
import org.basnalcorp.shared.config.NoOpPlatformWorkScheduler
import org.basnalcorp.shared.config.PlatformWorkScheduler
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Default config + no-op scheduler for platforms without Android services.
 * Android replaces these bindings in [com.originb.inkwisenote2.di.androidPlatformModule].
 */
fun configModule(): Module = module {
    single<InkWiseAppConfig> {
        DefaultInkWiseAppConfig(notesRoot = get<BootstrapConfig>().notesRoot)
    }
    single<PlatformWorkScheduler> { NoOpPlatformWorkScheduler }
}
