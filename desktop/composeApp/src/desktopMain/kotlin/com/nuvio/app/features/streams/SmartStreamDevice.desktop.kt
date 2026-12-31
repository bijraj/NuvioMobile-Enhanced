package com.nuvio.app.features.streams

import java.awt.GraphicsEnvironment
import java.awt.KeyboardFocusManager

internal actual fun readSmartScreenInfo(): SmartScreenInfo {
    val primary = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice
    val screen = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        .activeWindow?.graphicsConfiguration?.device ?: primary
    val mode = screen.displayMode
    val longSide = maxOf(mode.width, mode.height)
    val shortSide = minOf(mode.width, mode.height)
    // The JVM reports the active monitor's resolution, but cannot attest HDR and codec acceleration.
    return SmartScreenInfo(
        longSidePx = longSide,
        shortSidePx = shortSide,
        hdrFormats = emptySet(),
        hevcHardware = false,
        av1Hardware = false,
        decodes4k = longSide >= 3840 && shortSide >= 2160,
        externalDisplay = screen != primary,
        isTablet = false,
    )
}
