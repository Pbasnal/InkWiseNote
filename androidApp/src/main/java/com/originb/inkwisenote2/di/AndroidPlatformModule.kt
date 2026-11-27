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

    single(createdAtStart = true) {
        ConfigReader.fromContext(application).also {
            ConfigReader.setRuntimeSetting(ConfigKeys.NOTES_ROOT_DIRECTORY, application.filesDir.path)
        }
    }

    single<InkWiseAppConfig> {
        AndroidInkWiseAppConfig(get())
    }
    single<FeatureFlags> { get<InkWiseAppConfig>() }

    single { DigitalInkRecognizerService() }
    // Registers ML Kit into RecognitionHolder before OCR runs (proxy reads holder at call time).
    single(createdAtStart = true) {
        AndroidDigitalInkRecognition(get()).also { setDigitalInkRecognition(it) }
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
