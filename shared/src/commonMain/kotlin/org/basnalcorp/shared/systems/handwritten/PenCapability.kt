package org.basnalcorp.shared.systems.handwritten

/**
 * Platform stylus / hover capability probe.
 * Android may report a stylus device; hover is confirmed only after a real hover event.
 */
expect fun isStylusDevicePresent(): Boolean

/** True when this platform never delivers stylus hover (desktop/iOS fallback). */
expect fun platformHoverUnsupported(): Boolean
