package com.nuvio.app.features.details

import com.nuvio.app.core.storage.DesktopStorage

internal actual object OmdbSettingsStorage {
    private val store = DesktopStorage.store("nuvio_omdb_settings")
    private const val key = "omdb_api_key"

    actual fun loadApiKey(): String? = store.getString(key)

    actual fun saveApiKey(apiKey: String) = store.putString(key, apiKey)
}
