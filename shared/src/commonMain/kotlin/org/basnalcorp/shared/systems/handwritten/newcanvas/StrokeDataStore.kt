package org.basnalcorp.shared.systems.handwritten.newcanvas

class StrokeDataStore(private val capacity: Int = 100_000) {
    var count: Int = 0
        private set

    val posX = FloatArray(capacity)
    val posY = FloatArray(capacity)
    val pressure = FloatArray(capacity)

    fun appendPoint(logicalX: Float, logicalY: Float, pointPressure: Float = 1f) {
        if (count >= capacity) return;

        posX[count] = logicalX
        posY[count] = logicalY
        pressure[count] = pointPressure
        count++
    }

    fun resetActiveStroke() {
        count = 0;
    }
}