package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import com.nuvio.app.core.ui.pickDesktopDirectory
import java.net.URI
import java.nio.file.Path

@Composable
internal actual fun DownloadLocationPicker(
    onLocationSelected: (uri: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val selected = rememberUpdatedState(onLocationSelected)
    val dismissed = rememberUpdatedState(onDismiss)
    LaunchedEffect(Unit) {
        val path = pickDesktopDirectory()
        if (path == null) dismissed.value() else selected.value(path.toUri().toString())
    }
}

internal actual fun formatUriForDisplay(uri: String): String =
    runCatching { Path.of(URI(uri)).toString() }.getOrDefault(uri)
