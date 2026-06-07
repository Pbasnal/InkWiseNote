package com.originb.inkwisenote2

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.originb.inkwisenote2.bootstrap.toBootstrapConfig
import com.originb.inkwisenote2.di.androidPlatformModule
import com.originb.inkwisenote2.di.legacyModule
import com.originb.inkwisenote2.di.sharedActualsModule
import org.basnalcorp.shared.bootstrap.InkWiseBootstrap
import org.basnalcorp.shared.di.appShellModule
import org.basnalcorp.shared.di.sharedModule
import org.koin.android.ext.koin.androidContext

class InkWiseApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val workManagerConfiguration = Configuration.Builder()
            .setWorkerFactory(getKoinWorkManagerFactory())
            .build()
        WorkManager.initialize(this, workManagerConfiguration)

        InkWiseBootstrap.start(toBootstrapConfig()) {
            androidContext(applicationContext)
            modules(
                androidPlatformModule(this@InkWiseApplication),
                sharedActualsModule,
                sharedModule(),
                appShellModule(),
                legacyModule,
            )
        }
    }
}
