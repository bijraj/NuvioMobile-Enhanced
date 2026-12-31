package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.AppFileCache

internal actual object ProfileTitleFactsStorage {
    private const val path = "profile_insight/title_facts.json"

    actual fun load(): String? = AppFileCache.read(path)

    actual fun save(payload: String) = AppFileCache.write(path, payload)
}
