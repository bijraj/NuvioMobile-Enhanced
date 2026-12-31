package com.nuvio.app.features.details

import com.nuvio.app.core.storage.DesktopStorage

internal actual object OmdbEpisodeRatingsStorage {
    private val store = DesktopStorage.store("nuvio_omdb_episode_ratings")
    private const val key = "omdb_episode_ratings_cache"

    actual fun loadPayload(): String? = store.getString(key)

    actual fun savePayload(payload: String) = store.putString(key, payload)
}
