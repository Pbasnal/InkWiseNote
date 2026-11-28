package org.basnalcorp.shared.recognition

/**
 * Android holder for recognition implementations.
 * App sets the real ML Kit impl via [setDigitalInkRecognition] so shared does not depend on ML Kit.
 *
 * [createDigitalInkRecognition] returns a proxy that always reads the holder, so Koin can resolve
 * [DigitalInkRecognition] before the Android impl is registered without freezing NoOp forever.
 */
private object RecognitionHolder {
    var digitalInkRecognition: DigitalInkRecognition = NoOpDigitalInkRecognition
    var imageOcrService: ImageOcrService = NoOpImageOcrService
}

fun setDigitalInkRecognition(impl: DigitalInkRecognition) {
    RecognitionHolder.digitalInkRecognition = impl
}

fun setImageOcrService(impl: ImageOcrService) {
    RecognitionHolder.imageOcrService = impl
}

private class HolderBackedDigitalInkRecognition : DigitalInkRecognition {
    override fun isAvailable(): Boolean = RecognitionHolder.digitalInkRecognition.isAvailable()

    override suspend fun recognize(strokes: List<InkStroke>): Result<String> =
        RecognitionHolder.digitalInkRecognition.recognize(strokes)
}

private class HolderBackedImageOcrService : ImageOcrService {
    override fun isAvailable(): Boolean = RecognitionHolder.imageOcrService.isAvailable()

    override suspend fun recognizeImage(imageBytes: ByteArray): Result<String> =
        RecognitionHolder.imageOcrService.recognizeImage(imageBytes)
}

actual fun createDigitalInkRecognition(): DigitalInkRecognition = HolderBackedDigitalInkRecognition()
actual fun createImageOcrService(): ImageOcrService = HolderBackedImageOcrService()
