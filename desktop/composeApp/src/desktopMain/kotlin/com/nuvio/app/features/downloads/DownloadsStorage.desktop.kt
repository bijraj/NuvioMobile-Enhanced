package com.nuvio.app.features.downloads

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.features.profiles.MAX_PROFILES
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path

internal actual object DownloadsStorage {
    private val store = DesktopStorage.store("nuvio_downloads")

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of("downloads"))

    actual fun savePayload(payload: String) = store.putString(ProfileScopedKey.of("downloads"), payload)

    actual fun loadOfflineMetadataPayload(): String? =
        store.getString(ProfileScopedKey.of("downloads_offline_metadata"))

    actual fun saveOfflineMetadataPayload(payload: String) =
        store.putString(ProfileScopedKey.of("downloads_offline_metadata"), payload)

    actual fun getDownloadLocationUri(): String? = store.getString(ProfileScopedKey.of("download_location_uri"))

    actual fun setDownloadLocationUri(uri: String?) =
        store.putString(ProfileScopedKey.of("download_location_uri"), uri)

    internal fun directory(uri: String? = getDownloadLocationUri()): Path =
        uri?.let { runCatching { Path.of(URI(it)) }.getOrNull() }
            ?.takeIf { it.isAbsolute } ?: DesktopStorage.rootDir.resolve("downloads")

    actual fun clearUnfinishedDownloads() {
        for (profileId in 1..MAX_PROFILES) {
            val key = ProfileScopedKey.of("downloads", profileId)
            val items = DownloadsCodec.decodePayload(store.getString(key) ?: continue).items
            val folder = directory(store.getString(ProfileScopedKey.of("download_location_uri", profileId)))
            val (completed, unfinished) = items.partition { it.status == DownloadStatus.Completed }
            if (unfinished.isEmpty()) continue
            unfinished.forEach { item ->
                val partial = folder.resolve("${item.fileName}.part").normalize()
                if (partial.parent == folder) runCatching { Files.deleteIfExists(partial) }
            }
            store.putString(key, DownloadsCodec.encodePayload(completed))
        }
    }
}
