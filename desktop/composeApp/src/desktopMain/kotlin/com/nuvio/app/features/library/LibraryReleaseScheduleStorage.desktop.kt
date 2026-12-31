package com.nuvio.app.features.library

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object LibraryReleaseScheduleStorage {
    private val store = DesktopStorage.store("nuvio_library_release_schedule")
    private const val key = "library_release_schedule_payload"

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of(key))

    actual fun savePayload(payload: String) = store.putString(ProfileScopedKey.of(key), payload)
}
