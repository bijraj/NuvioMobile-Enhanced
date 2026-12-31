package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Files

@Composable
internal actual fun rememberAppFontFilePicker(onResult: (Result<PickedFontFile>) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latest = rememberUpdatedState(onResult)
    return {
        scope.launch {
            val path = pickDesktopFile("Import app font", listOf("ttf", "otf")) ?: return@launch
            latest.value(withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = Files.newInputStream(path).use { it.readNBytes(MaxAppFontBytes + 1) }
                    require(bytes.size <= MaxAppFontBytes) { "Font is larger than 10 MB" }
                    PickedFontFile(path.fileName.toString(), bytes)
                }
            })
        }
    }
}
