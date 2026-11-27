package com.originb.inkwisenote2.modules.ocr

import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import com.google.mlkit.vision.digitalink.RecognitionResult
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

    init {
        initializeRecognizer()
    }

    fun recognize(strokes: List<Stroke>): String? {
        if (strokes.isEmpty()) return null
        return recognizeInkText(strokes)
    }

    private fun initializeRecognizer() {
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
            if (modelReadyFuture.get(30, TimeUnit.SECONDS) == true) {
                recognizer = DigitalInkRecognition.getClient(
                    DigitalInkRecognizerOptions.builder(model).build()
                )
            }
        } catch (e: Exception) {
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
        if (recognizer == null) {
            initializeRecognizer()
            if (recognizer == null) return null
        }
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
                    val text = result?.candidates?.firstOrNull()?.text ?: ""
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
