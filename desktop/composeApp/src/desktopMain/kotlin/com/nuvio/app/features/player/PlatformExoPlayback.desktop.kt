package com.nuvio.app.features.player

import java.lang.management.ManagementFactory

internal actual object PlaybackMemoryInfo {
    actual fun deviceMemoryMb(): Int = runCatching {
        val os = ManagementFactory.getOperatingSystemMXBean() as com.sun.management.OperatingSystemMXBean
        (os.totalMemorySize / (1024L * 1024L)).toInt().takeIf { it > 0 }
    }.getOrNull() ?: (Runtime.getRuntime().maxMemory() / (1024L * 1024L)).toInt()

    actual fun javaHeapBufferLimitMb(): Int =
        (Runtime.getRuntime().maxMemory() / (4L * 1024L * 1024L)).toInt().coerceAtLeast(32)
}
