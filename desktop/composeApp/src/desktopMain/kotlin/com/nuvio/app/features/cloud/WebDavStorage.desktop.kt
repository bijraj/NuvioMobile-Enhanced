package com.nuvio.app.features.cloud

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object WebDavStorage {
    private val store = DesktopStorage.store("nuvio_webdav")
    private const val key = "webdav_connections"

    actual fun load(): String? = store.getString(ProfileScopedKey.of(key))

    actual fun save(payload: String) = store.putString(ProfileScopedKey.of(key), payload)
}
