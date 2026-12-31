package com.nuvio.app.features.livetv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.nuvio.app.core.ui.pickDesktopFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Files

@Composable
internal actual fun rememberLiveTvPlaylistFilePicker(
    onPlaylistLoaded: (fileName: String?, content: String) -> Unit,
    onError: (String) -> Unit,
): LiveTvPlaylistFilePicker {
    val scope = rememberCoroutineScope()
    val loaded = rememberUpdatedState(onPlaylistLoaded)
    val error = rememberUpdatedState(onError)
    return remember(scope) {
        LiveTvPlaylistFilePicker(canPickFiles = true) {
            scope.launch {
                val path = pickDesktopFile("Open TV playlist", listOf("m3u", "m3u8", "txt")) ?: return@launch
                val content = withContext(Dispatchers.IO) { runCatching { Files.readString(path) } }
                content.onSuccess { loaded.value(path.fileName.toString(), it.removePrefix("\uFEFF")) }
                    .onFailure { error.value(it.message ?: "Unable to read playlist") }
            }
        }
    }
}
