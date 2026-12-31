package com.nuvio.app.features.watching.domain

import com.nuvio.app.core.storage.DesktopStorage

internal actual object WatchedThresholdStorage {
    private val store = DesktopStorage.store("nuvio_watched_threshold")
    private const val key = "watched_threshold_percent"

    actual val isReady: Boolean = true

    actual fun load(): Int? = store.getInt(key)

    actual fun save(value: Int) = store.putInt(key, value)
}
