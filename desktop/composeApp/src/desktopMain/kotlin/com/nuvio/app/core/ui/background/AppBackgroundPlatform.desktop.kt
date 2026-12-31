package com.nuvio.app.core.ui.background

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import coil3.request.ImageRequest
import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.ui.pickDesktopFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

internal actual object AppBackgroundStorage {
    private val store = DesktopStorage.store("nuvio_app_background")
    private val directory get() = DesktopStorage.rootDir.resolve("backgrounds")

    actual fun load(): String? = store.getString(ProfileScopedKey.of("configuration"))
    actual fun save(value: String) = store.putString(ProfileScopedKey.of("configuration"), value)

    private fun path(fileName: String): Path {
        require(fileName.matches(Regex("bg-[a-f0-9-]+[.][a-z0-9]+")))
        return directory.resolve(fileName)
    }

    // Common code prefixes this with file://. URI paths also support Windows drive letters.
    actual fun localFilePath(fileName: String): String =
        runCatching { path(fileName).toUri().rawPath }.getOrDefault("")

    actual fun deleteLocalFile(fileName: String) {
        Files.deleteIfExists(path(fileName))
    }

    fun importFile(source: Path): String {
        val extension = source.fileName.toString().substringAfterLast('.').lowercase()
        require(extension in backgroundFormats) { "Unsupported background image" }
        val name = "bg-${UUID.randomUUID()}.$extension"
        DesktopCache.writeAtomically(path(name)) { pending ->
            Files.copy(source, pending, StandardCopyOption.REPLACE_EXISTING)
        }
        return name
    }
}

private val backgroundFormats = listOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")

// Coil's desktop Skia decoder already produces software images.
internal actual fun ImageRequest.Builder.softwareBitmap(): ImageRequest.Builder = this

@Composable
internal actual fun rememberAppBackgroundImagePicker(
    onPicked: (fileName: String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val picked = rememberUpdatedState(onPicked)
    val error = rememberUpdatedState(onError)
    return {
        scope.launch {
            val source = pickDesktopFile("Choose background image", backgroundFormats) ?: return@launch
            val result = withContext(Dispatchers.IO) { runCatching { AppBackgroundStorage.importFile(source) } }
            result.onSuccess(picked.value).onFailure { error.value(it.message ?: "Unable to import background") }
        }
    }
}
