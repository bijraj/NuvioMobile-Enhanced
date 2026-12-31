package com.nuvio.app.features.downloads

import com.nuvio.app.core.storage.DesktopStorage
import java.nio.file.Files

actual object DownloadsStoragePlatform {
    actual fun getDeviceStorageStats(): DeviceStorageStats {
        val path = DownloadsStorage.directory().takeIf(Files::exists) ?: DesktopStorage.rootDir
        val store = Files.getFileStore(path)
        return DeviceStorageStats(totalBytes = store.totalSpace, freeBytes = store.usableSpace)
    }
}
