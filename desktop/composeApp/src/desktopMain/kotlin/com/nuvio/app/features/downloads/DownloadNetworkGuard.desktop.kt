package com.nuvio.app.features.downloads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// JVM network interfaces do not expose OS-level metering. Desktop transfers default to unrestricted.
internal actual object DownloadNetworkGuard {
    actual val transportState: StateFlow<Boolean> = MutableStateFlow(true)
    actual fun isOnWifi(): Boolean = transportState.value
}
