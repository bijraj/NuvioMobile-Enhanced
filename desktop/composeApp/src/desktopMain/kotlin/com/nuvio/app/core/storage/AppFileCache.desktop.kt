package com.nuvio.app.core.storage

import java.nio.file.Files
import java.nio.file.Path

internal actual object AppFileCache {
    private val directory get() = DesktopStorage.cacheDir.resolve("nuvio_file_cache")

    private fun target(path: String): Path {
        val file = directory.resolve(path).normalize()
        require(file != directory && file.startsWith(directory))
        return file
    }

    actual fun read(path: String): String? =
        runCatching { Files.readString(target(path)) }.getOrNull()?.takeIf { it.isNotEmpty() }

    actual fun write(path: String, payload: String) {
        DesktopCache.writeAtomically(target(path)) { Files.writeString(it, payload) }
    }
}
