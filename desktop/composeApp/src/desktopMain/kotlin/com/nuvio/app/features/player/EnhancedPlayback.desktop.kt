package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import com.nuvio.app.core.storage.DesktopStorage
import java.nio.file.Files

internal actual fun writeTemporaryHlsPlaylist(playlistText: String): String? = runCatching {
    val dir = Files.createDirectories(DesktopStorage.cacheDir.resolve("quality"))
    val file = Files.createTempFile(dir, "variant-", ".m3u8")
    file.toFile().deleteOnExit()
    Files.writeString(file, playlistText).toUri().toASCIIString()
}.getOrNull()

internal actual object SubtitleDevicePreferencesStorage {
    private val store = DesktopStorage.store("nuvio_subtitle_device_preferences")

    actual fun load(profileId: Int): String? = store.getString(profileId.toString())
    actual fun save(profileId: Int, value: String) = store.putString(profileId.toString(), value)
    actual fun saveForMigration(profileId: Int, value: String) = save(profileId, value)
    actual fun remove(profileId: Int) = store.remove(profileId.toString())
}

internal actual fun supportsNativeSubtitleBlur(): Boolean = false

// Native mpv renders to a separate surface. Use the common translucent fallback for controls.
@Composable
internal actual fun rememberVideoFrameBackdrop(enabled: Boolean): VideoFrameBackdrop? = null

@Composable
actual fun rememberPlayerOrientationToggleSupported(): Boolean = false

// Desktop PiP reparents the current surface. There is no detached mobile background player to stop.
internal actual fun closeBackgroundPlayerForNewPlayback() = Unit

internal actual object IosExperimentalPictureInPictureSettingsStorage {
    actual val isAvailable: Boolean = false
    actual fun loadSinglePrimaryRendererEnabled(): Boolean = false
    actual fun saveSinglePrimaryRendererEnabled(enabled: Boolean) = Unit
}
