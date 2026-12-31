package com.nuvio.app.features.plugins

import com.nuvio.app.core.storage.DesktopStorage

internal actual object PluginScrapingStorage {
    private val store = DesktopStorage.store("nuvio_plugin_scraping")
    private const val key = "plugin_scraper_concurrency"

    actual fun loadConcurrency(): Int? = store.getInt(key)

    actual fun saveConcurrency(value: Int) = store.putInt(key, value)
}
