package com.originb.inkwisenote2.di

import android.app.Application
import com.originb.inkwisenote2.bridge.AndroidPlatformWorkScheduler
import com.originb.inkwisenote2.config.AndroidInkWiseAppConfig
import com.originb.inkwisenote2.config.ConfigKeys
import com.originb.inkwisenote2.config.ConfigReader
import com.originb.inkwisenote2.modules.ocr.AndroidDigitalInkRecognition
import com.originb.inkwisenote2.modules.ocr.DigitalInkRecognizerService
import com.originb.inkwisenote2.modules.ocr.worker.ChronicleHandwrittenOcrWorker
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.config.FeatureFlags
import org.basnalcorp.shared.config.InkWiseAppConfig
import org.basnalcorp.shared.config.PlatformWorkScheduler
import org.basnalcorp.shared.recognition.setDigitalInkRecognition
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.module

/**
 * Android-only platform services: config port, OCR recognizer, WorkManager bridge.
 */
fun androidPlatformModule(application: Application) = module {
    single<Application> { application }

    // Lazy: JSON parse previously blocked Koin start ~149ms (createdAtStart).
    single {
        // #region agent log
        val t0 = android.os.SystemClock.elapsedRealtime()
        // #endregion
        ConfigReader.fromContext(application).also {
            ConfigReader.setRuntimeSetting(ConfigKeys.NOTES_ROOT_DIRECTORY, application.filesDir.path)
        }.also {
            // #region agent log
            com.originb.inkwisenote2.debug.BootPerfLog.log(
                hypothesisId = "H_configReader",
                location = "androidPlatformModule.ConfigReader",
                message = "ConfigReader lazy factory done",
                data = mapOf(
                    "phase" to "config_reader",
                    "ms" to (android.os.SystemClock.elapsedRealtime() - t0).toString(),
                ),
            )
            // #endregion
        }
    }

    single<InkWiseAppConfig> {
        AndroidInkWiseAppConfig(get())
    }
    single<FeatureFlags> { get<InkWiseAppConfig>() }

    single { DigitalInkRecognizerService() }
    // Lazy: do not createAtStart — ML Kit model check previously blocked Application.onCreate ~30s.
    single {
        // #region agent log
        val t0 = System.currentTimeMillis()
        com.originb.inkwisenote2.debug.BootPerfLog.log(
            hypothesisId = "H_mlkitBlock",
            location = "androidPlatformModule.digitalInk",
            message = "lazy DigitalInk factory",
            data = mapOf(
                "runId" to "post-fix",
                "thread" to Thread.currentThread().name,
            ),
        )
        // #endregion
        AndroidDigitalInkRecognition(get()).also { setDigitalInkRecognition(it) }.also {
            // #region agent log
            com.originb.inkwisenote2.debug.BootPerfLog.log(
                hypothesisId = "H_mlkitBlock",
                location = "androidPlatformModule.digitalInk",
                message = "lazy DigitalInk factory done",
                data = mapOf(
                    "runId" to "post-fix",
                    "ms" to (System.currentTimeMillis() - t0).toString(),
                    "thread" to Thread.currentThread().name,
                ),
            )
            // #endregion
        }
    }

    single<PlatformWorkScheduler> {
        AndroidPlatformWorkScheduler(
            context = application,
            bootstrapConfig = get<BootstrapConfig>(),
        )
    }

    worker {
        ChronicleHandwrittenOcrWorker(
            get(),
            get(),
            get(),
            get(),
            get(),
        )
    }
}
