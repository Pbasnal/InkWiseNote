package org.basnalcorp.shared.systems.handwritten

/**
 * One-shot toast reporting for stylus presence and hover availability.
 *
 * On Android, hover is only confirmed when a real Hover event arrives — never inferred
 * from pen Down (that was a false negative when hover capture lagged).
 */
class PenCapabilityTracker(
    private val onToast: (String) -> Unit,
) {
    private var announcedPresence = false
    private var announcedHoverAvailable = false
    private val hoverUnsupported: Boolean = platformHoverUnsupported()

    fun onSurfaceReady() {
        if (announcedPresence) return
        announcedPresence = true
        onToast(if (isStylusDevicePresent()) "Stylus: found" else "Stylus: not found")
        if (hoverUnsupported) {
            onToast("Stylus hover: not available")
        }
    }

    fun onPenEvent(event: PenEvent) {
        when (event.state) {
            PenState.Hover, PenState.HoverExit -> {
                if (!announcedHoverAvailable && !hoverUnsupported) {
                    announcedHoverAvailable = true
                    onToast("Stylus hover: available")
                }
            }
            PenState.Down, PenState.Move, PenState.Up -> Unit
        }
    }
}
