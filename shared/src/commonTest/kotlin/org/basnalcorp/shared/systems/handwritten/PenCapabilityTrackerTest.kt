package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PenCapabilityTrackerTest {
    @Test
    fun surfaceReady_announcesPresenceAndHoverOnUnsupportedPlatforms() {
        val messages = mutableListOf<String>()
        val tracker = PenCapabilityTracker { messages += it }
        tracker.onSurfaceReady()
        assertTrue(messages.any { it.startsWith("Stylus:") })
        if (platformHoverUnsupported()) {
            assertTrue(messages.any { it == "Stylus hover: not available" })
        }
    }

    @Test
    fun firstDown_doesNotClaimHoverUnavailable() {
        if (platformHoverUnsupported()) return
        val messages = mutableListOf<String>()
        val tracker = PenCapabilityTracker { messages += it }
        tracker.onSurfaceReady()
        tracker.onPenEvent(
            PenEvent(10f, 10f, PenState.Down, tool = PenToolKind.Stylus, timestamp = 1L),
        )
        assertFalse(messages.any { it.contains("hover: not available") })
    }

    @Test
    fun firstHover_announcesAvailable() {
        if (platformHoverUnsupported()) return
        val messages = mutableListOf<String>()
        val tracker = PenCapabilityTracker { messages += it }
        tracker.onSurfaceReady()
        tracker.onPenEvent(
            PenEvent(10f, 10f, PenState.Hover, tool = PenToolKind.Stylus, timestamp = 1L),
        )
        assertTrue(messages.any { it == "Stylus hover: available" })
    }
}
