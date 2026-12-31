package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.core.ui.pickDesktopFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Files

@Composable
internal actual fun rememberSettingsConfigFileLauncher(
    onSaved: () -> Unit,
    onSaveFailed: () -> Unit,
    onLoaded: (content: String) -> Unit,
    onLoadFailed: () -> Unit,
): SettingsConfigFileLauncher {
    val scope = rememberCoroutineScope()
    val saved = rememberUpdatedState(onSaved)
    val saveFailed = rememberUpdatedState(onSaveFailed)
    val loaded = rememberUpdatedState(onLoaded)
    val loadFailed = rememberUpdatedState(onLoadFailed)
    return remember(scope) {
        SettingsConfigFileLauncher(
            launchSaver = { fileName, content ->
                scope.launch {
                    val path = pickDesktopFile("Export settings", listOf("json"), fileName) ?: return@launch
                    val result = withContext(Dispatchers.IO) {
                        runCatching { DesktopCache.writeAtomically(path) { Files.writeString(it, content) } }
                    }
                    if (result.isSuccess) saved.value() else saveFailed.value()
                }
            },
            launchPicker = {
                scope.launch {
                    val path = pickDesktopFile("Import settings", listOf("json", "txt")) ?: return@launch
                    val content = withContext(Dispatchers.IO) { runCatching { Files.readString(path) }.getOrNull() }
                    if (content.isNullOrBlank()) loadFailed.value() else loaded.value(content)
                }
            },
        )
    }
}
