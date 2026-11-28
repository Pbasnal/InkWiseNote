package com.originb.inkwisenote2.modules.ocr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.basnalcorp.shared.recognition.DigitalInkRecognition
import org.basnalcorp.shared.recognition.InkStroke
import org.basnalcorp.shared.systems.handwritten.Stroke
import org.basnalcorp.shared.systems.handwritten.StrokePoint

/**
 * Bridges [DigitalInkRecognizerService] (ML Kit) into the shared [DigitalInkRecognition] API.
 */
class AndroidDigitalInkRecognition(
    private val recognizerService: DigitalInkRecognizerService,
) : DigitalInkRecognition {

    override fun isAvailable(): Boolean = true

    override suspend fun recognize(strokes: List<InkStroke>): Result<String> =
        withContext(Dispatchers.IO) {
            if (strokes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("No strokes to recognize"))
            }
            val shared = strokes.map { ink ->
                Stroke(
                    color = 0xFF000000L,
                    width = 1f,
                    points = ink.points.map { p ->
                        StrokePoint(
                            x = p.x,
                            y = p.y,
                            pressure = 1f,
                            timestamp = p.timestampMs,
                        )
                    },
                )
            }
            val text = recognizerService.recognize(shared)
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("ML Kit returned empty recognition"))
            } else {
                Result.success(text)
            }
        }
}
