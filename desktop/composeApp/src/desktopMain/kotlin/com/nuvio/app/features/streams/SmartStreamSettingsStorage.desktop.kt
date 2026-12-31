package com.nuvio.app.features.streams

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object SmartStreamSettingsStorage {
    private val store = DesktopStorage.store("nuvio_smart_stream_settings")
    private const val key = "smart_stream_sort_filter_settings"

    actual fun load(): String? = store.getString(ProfileScopedKey.of(key))

    actual fun save(value: String) = store.putString(ProfileScopedKey.of(key), value)
}
