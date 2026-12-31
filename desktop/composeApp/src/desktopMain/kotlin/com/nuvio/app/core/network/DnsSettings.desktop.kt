package com.nuvio.app.core.network

import com.nuvio.app.core.storage.DesktopStorage
import io.ktor.client.engine.HttpClientEngine

// Desktop clients use the OS resolver and their own supplied transport.
internal actual object DnsPlatform {
    private val store = DesktopStorage.store("nuvio_dns")

    actual val isSupported: Boolean = false
    actual fun load(): String? = store.getString("provider")
    actual fun save(storageId: String) = store.putString("provider", storageId)
    actual fun apply(provider: DnsProvider) = Unit
}

internal actual fun platformHttpEngine(): HttpClientEngine? = null
