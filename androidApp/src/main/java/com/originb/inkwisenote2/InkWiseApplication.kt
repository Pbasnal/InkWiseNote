package com.originb.inkwisenote2

import android.app.Application
import android.os.SystemClock
import android.view.Choreographer
import androidx.work.Configuration
import androidx.work.WorkManager
import com.originb.inkwisenote2.bootstrap.toBootstrapConfig
import com.originb.inkwisenote2.config.ConfigKeys
import com.originb.inkwisenote2.config.ConfigReader
import com.originb.inkwisenote2.debug.BootPerfLog
import com.originb.inkwisenote2.di.androidPlatformModule
import com.originb.inkwisenote2.di.sharedActualsModule
import com.originb.inkwisenote2.modules.ocr.AndroidDigitalInkRecognition
import com.originb.inkwisenote2.modules.ocr.DigitalInkRecognizerService
import org.basnalcorp.shared.bootstrap.InkWiseBootstrap
import org.basnalcorp.shared.di.appShellModule
import org.basnalcorp.shared.di.sharedModule
import org.basnalcorp.shared.systems.cascade.DeleteCascadeCoordinator
import org.koin.android.ext.koin.androidContext
import org.koin.java.KoinJavaComponent.get

class InkWiseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // #region agent log
        BootPerfLog.appOnCreateElapsedRealtime = SystemClock.elapsedRealtime()
        val t0 = SystemClock.elapsedRealtime()
        BootPerfLog.log(
            hypothesisId = "H_preApp",
            location = "InkWiseApplication.onCreate",
            message = "app onCreate start (processAge includes classload before Application)",
            data = mapOf("phase" to "app_onCreate_begin"),
        )
        // #endregion

        // Lightweight notes-root without parsing config.json (ConfigReader is lazy).
        ConfigReader.setRuntimeSetting(ConfigKeys.NOTES_ROOT_DIRECTORY, filesDir.path)

        val tWmStart = SystemClock.elapsedRealtime()
        val workManagerConfiguration = Configuration.Builder()
            .setWorkerFactory(getKoinWorkManagerFactory())
            .build()
        WorkManager.initialize(this, workManagerConfiguration)
        // #region agent log
        val tWm = SystemClock.elapsedRealtime()
        BootPerfLog.log(
            hypothesisId = "H_workManager",
            location = "InkWiseApplication.onCreate",
            message = "WorkManager.initialize done",
            data = mapOf("phase" to "workmanager", "ms" to (tWm - tWmStart).toString()),
        )
        // #endregion

        val tKoinStart = SystemClock.elapsedRealtime()
        InkWiseBootstrap.start(toBootstrapConfig()) {
            androidContext(applicationContext)
            modules(
                androidPlatformModule(this@InkWiseApplication),
                sharedActualsModule,
                sharedModule(),
                appShellModule(),
            )
        }
        // #region agent log
        val tKoin = SystemClock.elapsedRealtime()
        BootPerfLog.log(
            hypothesisId = "H_koinStart",
            location = "InkWiseApplication.onCreate",
            message = "InkWiseBootstrap.start done",
            data = mapOf(
                "phase" to "koin",
                "ms" to (tKoin - tKoinStart).toString(),
                "msAppOnCreateSoFar" to (tKoin - t0).toString(),
            ),
        )
        // #endregion

        // Start cascade after next frame so Koin/DB graph is not on the first-paint path.
        Choreographer.getInstance().postFrameCallback {
            try {
                get<DeleteCascadeCoordinator>(DeleteCascadeCoordinator::class.java)
                // #region agent log
                BootPerfLog.log(
                    hypothesisId = "H_cascadeStart",
                    location = "InkWiseApplication.postFrameCascade",
                    message = "DeleteCascadeCoordinator resolved after first frame",
                    data = mapOf("phase" to "cascade_post_frame"),
                )
                // #endregion
            } catch (e: Exception) {
                // #region agent log
                BootPerfLog.log(
                    hypothesisId = "H_cascadeStart",
                    location = "InkWiseApplication.postFrameCascade",
                    message = "DeleteCascadeCoordinator resolve failed",
                    data = mapOf(
                        "phase" to "cascade_post_frame",
                        "error" to (e.message ?: e.javaClass.simpleName),
                    ),
                )
                // #endregion
            }
        }

        // Warm ML Kit off the main thread so first OCR is ready without delaying first frame.
        kotlin.concurrent.thread(name = "inkwise-mlkit-warmup", isDaemon = true) {
            try {
                val tw = SystemClock.elapsedRealtime()
                get<AndroidDigitalInkRecognition>(AndroidDigitalInkRecognition::class.java)
                get<DigitalInkRecognizerService>(DigitalInkRecognizerService::class.java)
                    .ensureInitialized()
                // #region agent log
                BootPerfLog.log(
                    hypothesisId = "H_mlkitBlock",
                    location = "InkWiseApplication.mlkitWarmup",
                    message = "background ML Kit warmup finished",
                    data = mapOf(
                        "phase" to "mlkit_warmup_bg",
                        "ms" to (SystemClock.elapsedRealtime() - tw).toString(),
                    ),
                )
                // #endregion
            } catch (e: Exception) {
                // #region agent log
                BootPerfLog.log(
                    hypothesisId = "H_mlkitBlock",
                    location = "InkWiseApplication.mlkitWarmup",
                    message = "background ML Kit warmup failed",
                    data = mapOf(
                        "phase" to "mlkit_warmup_bg",
                        "error" to (e.message ?: e.javaClass.simpleName),
                    ),
                )
                // #endregion
            }
        }
        // #region agent log
        BootPerfLog.log(
            hypothesisId = "H_boot",
            location = "InkWiseApplication.onCreate",
            message = "app onCreate end (returning to framework)",
            data = mapOf(
                "phase" to "app_onCreate_end",
                "ms" to (SystemClock.elapsedRealtime() - t0).toString(),
            ),
        )
        // #endregion
    }
}
