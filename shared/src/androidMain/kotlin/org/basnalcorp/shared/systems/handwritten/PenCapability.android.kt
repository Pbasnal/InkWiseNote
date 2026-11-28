package org.basnalcorp.shared.systems.handwritten

import android.view.InputDevice

actual fun isStylusDevicePresent(): Boolean {
    return InputDevice.getDeviceIds().any { id ->
        val device = InputDevice.getDevice(id) ?: return@any false
        val sources = device.sources
        (sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS ||
            (sources and InputDevice.SOURCE_BLUETOOTH_STYLUS) == InputDevice.SOURCE_BLUETOOTH_STYLUS
    }
}

actual fun platformHoverUnsupported(): Boolean = false
