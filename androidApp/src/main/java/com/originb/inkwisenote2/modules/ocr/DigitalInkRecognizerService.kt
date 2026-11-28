package com.originb.inkwisenote2.modules.ocr

import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.common.RecognitionResult
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import com.originb.inkwisenote2.common.Logger
import org.basnalcorp.shared.systems.handwritten.Stroke
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * ML Kit digital ink recognition for Chronicle OCR workers.
 */
class DigitalInkRecognizerService {
    private val logger = Logger("DigitalInkRecognizerService")
    private var recognizer: DigitalInkRecognizer? = null
    private val initLock = Any()

    /**
     * Ensures the ML Kit client is ready. Safe to call from a background thread;
     * must not run on the main thread at app start (previously blocked boot ~30s).
     */
    fun ensureInitialized() {
        if (recognizer != null) return
        synchronized(initLock) {
            if (recognizer != null) return
            initializeRecognizer()
        }
    }

    fun recognize(strokes: List<Stroke>): String? {
        if (strokes.isEmpty()) return null
        return recognizeInkText(strokes)
    }

    private fun initializeRecognizer() {
        // #region agent log
        val t0 = System.currentTimeMillis()
        com.originb.inkwisenote2.debug.BootPerfLog.log(
            hypothesisId = "H_mlkitBlock",
            location = "DigitalInkRecognizerService.initializeRecognizer",
            message = "ML Kit init start (lazy, may block caller)",
            data = mapOf(
                "runId" to "post-fix",
                "thread" to Thread.currentThread().name,
            ),
        )
        // #endregion
        try {
            val languageTag = "en-US"
            val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
            if (modelIdentifier == null) {
                logger.error("Model for language $languageTag not found")
                return
            }
            val model = DigitalInkRecognitionModel.builder(modelIdentifier).build()
            val modelManager = RemoteModelManager.getInstance()
            val modelReadyFuture = CompletableFuture<Boolean>()
            modelManager.isModelDownloaded(model)
                .addOnSuccessListener { isDownloaded ->
                    if (isDownloaded) {
                        verifyModel(model, modelManager, modelReadyFuture)
                    } else {
                        modelManager.download(model, DownloadConditions.Builder().build())
                            .addOnSuccessListener { verifyModel(model, modelManager, modelReadyFuture) }
                            .addOnFailureListener { modelReadyFuture.complete(false) }
                    }
                }
                .addOnFailureListener { modelReadyFuture.complete(false) }
            // #region agent log
            val tBeforeGet = System.currentTimeMillis()
            // #endregion
            val ready = modelReadyFuture.get(30, TimeUnit.SECONDS) == true
            // #region agent log
            com.originb.inkwisenote2.debug.BootPerfLog.log(
                hypothesisId = "H_mlkitBlock",
                location = "DigitalInkRecognizerService.initializeRecognizer",
                message = "ML Kit future.get returned",
                data = mapOf(
                    "runId" to "post-fix",
                    "ready" to ready.toString(),
                    "msWait" to (System.currentTimeMillis() - tBeforeGet).toString(),
                    "msTotal" to (System.currentTimeMillis() - t0).toString(),
                    "thread" to Thread.currentThread().name,
                ),
            )
            // #endregion
            if (ready) {
                recognizer = DigitalInkRecognition.getClient(
                    DigitalInkRecognizerOptions.builder(model).build()
                )
            }
        } catch (e: Exception) {
            // #region agent log
            com.originb.inkwisenote2.debug.BootPerfLog.log(
                hypothesisId = "H_mlkitBlock",
                location = "DigitalInkRecognizerService.initializeRecognizer",
                message = "ML Kit init failed",
                data = mapOf(
                    "runId" to "post-fix",
                    "error" to (e.message ?: e.javaClass.simpleName),
                    "msTotal" to (System.currentTimeMillis() - t0).toString(),
                    "thread" to Thread.currentThread().name,
                ),
            )
            // #endregion
            logger.error("Failed to initialize ML Kit: ${e.message}")
        }
    }

    private fun verifyModel(
        model: DigitalInkRecognitionModel,
        modelManager: RemoteModelManager,
        resultFuture: CompletableFuture<Boolean>,
    ) {
        val testRecognizer = DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(model).build()
        )
        val inkBuilder = Ink.builder()
        val strokeBuilder = Ink.Stroke.builder()
        strokeBuilder.addPoint(Ink.Point.create(0f, 0f, 0))
        strokeBuilder.addPoint(Ink.Point.create(10f, 10f, 10))
        inkBuilder.addStroke(strokeBuilder.build())
        testRecognizer.recognize(inkBuilder.build())
            .addOnSuccessListener { resultFuture.complete(true) }
            .addOnFailureListener { resultFuture.complete(false) }
    }

    private fun recognizeInkText(strokes: List<Stroke>): String? {
        ensureInitialized()
        if (recognizer == null) return null
        return try {
            val inkBuilder = Ink.builder()
            for (stroke in strokes) {
                val strokeBuilder = Ink.Stroke.builder()
                for (point in stroke.points) {
                    strokeBuilder.addPoint(
                        Ink.Point.create(point.x, point.y, point.timestamp)
                    )
                }
                inkBuilder.addStroke(strokeBuilder.build())
            }
            val future = CompletableFuture<String?>()
            recognizer!!.recognize(inkBuilder.build())
                .addOnSuccessListener(OnSuccessListener { result: RecognitionResult? ->
                    val text = result?.candidates?.firstOrNull()?.text.orEmpty()
                    future.complete(text)
                })
                .addOnFailureListener(OnFailureListener { future.complete(null) })
            future.get(15, TimeUnit.SECONDS)
        } catch (e: TimeoutException) {
            logger.error("Recognition timed out")
            null
        } catch (e: Exception) {
            logger.error("Recognition error: ${e.message}")
            null
        }
    }
}
