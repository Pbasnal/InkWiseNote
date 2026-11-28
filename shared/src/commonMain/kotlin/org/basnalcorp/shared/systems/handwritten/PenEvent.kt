package org.basnalcorp.shared.systems.handwritten

/**
 * Pen / pointer lifecycle for spatial ink (logical page coordinates).
 */
enum class PenState {
    Hover,
    Down,
    Move,
    Up,
    HoverExit,
}

enum class PenToolKind {
    Unknown,
    Finger,
    Stylus,
    Eraser,
}

/**
 * Single pen sample in logical page space (same as [StrokePoint] x/y).
 */
data class PenEvent(
    val x: Float,
    val y: Float,
    val state: PenState,
    val pressure: Float = 1f,
    val tool: PenToolKind = PenToolKind.Unknown,
    val timestamp: Long = 0L,
)
