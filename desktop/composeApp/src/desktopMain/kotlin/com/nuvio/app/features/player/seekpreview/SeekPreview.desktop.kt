package com.nuvio.app.features.player.seekpreview

import androidx.compose.ui.graphics.ImageBitmap
import com.nuvio.app.core.storage.DesktopCache
import com.nuvio.app.features.player.desktop.DesktopHostOs
import java.io.File
import java.net.URI
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

private object DesktopFfmpeg {
    val binary: File? by lazy { runCatching { resolve() }.getOrNull() }

    private fun resolve(): File? {
        val windows = DesktopHostOs.current == DesktopHostOs.WINDOWS
        val name = if (windows) "ffmpeg.exe" else "ffmpeg"
        val platform = DesktopHostOs.current.name.lowercase()
        val resource = "native/$platform/$name"
        val appDir = ProcessHandle.current().info().command().orElse(null)?.let { File(it).parentFile }
        val packaged = System.getProperty("compose.application.resources.dir")?.let { File(it, resource) }
        val candidates = listOfNotNull(packaged, appDir?.resolve(name), File(System.getProperty("java.home"), "bin/$name"))
        candidates.firstOrNull { it.isFile && it.canExecute() }?.let { return it }
        val bundled = DesktopFfmpeg::class.java.getResource("/$resource")
        if (bundled != null) {
            val file = DesktopCache.installVersionedResources("ffmpeg/$platform", mapOf(name to bundled))
                .resolve(name).toFile()
            if (file.canExecute() || file.setExecutable(true, true)) return file
        }
        return System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .map(::File).filter(File::isAbsolute).map { it.resolve(name) }.firstOrNull { it.isFile && it.canExecute() }
    }

    val timeouts = Executors.newSingleThreadScheduledExecutor { job ->
        Thread(job, "nuvio-preview-timeout").apply { isDaemon = true }
    }
}

internal actual fun openSeekPreviewFrameSource(
    url: String,
    headers: Map<String, String>,
): SeekPreviewFrameSource? {
    val executable = DesktopFfmpeg.binary ?: return null
    val network = url.startsWith("https://", true) || url.startsWith("http://", true)
    val input = when {
        network -> url
        url.startsWith("file:", true) -> runCatching { File(URI(url)).absolutePath }.getOrNull() ?: return null
        File(url).isAbsolute -> url
        else -> return null
    }
    val options = buildList {
        addAll(listOf(executable.absolutePath, "-nostdin", "-hide_banner", "-loglevel", "error", "-threads", "1"))
        if (network) {
            addAll(listOf("-rw_timeout", "6000000", "-protocol_whitelist", "http,https,tcp,tls,crypto"))
            val safeHeaders = headers.filter { (key, value) ->
                key.matches(Regex("[A-Za-z0-9_-]+")) && !key.equals("Range", true) &&
                    value.none { it == '\r' || it == '\n' || it == '\u0000' }
            }
            if (safeHeaders.isNotEmpty()) {
                add("-headers")
                add(safeHeaders.entries.joinToString("") { (key, value) -> "$key: $value\r\n" })
            }
        }
    }
    return DesktopPreviewSource(options, input)
}

private class DesktopPreviewSource(
    private val options: List<String>,
    private val input: String,
) : SeekPreviewFrameSource {
    private var closed = false
    private var process: Process? = null

    @OptIn(ExperimentalResourceApi::class)
    override fun frameAt(positionMs: Long, maxWidthPx: Int): ImageBitmap? =
        frameJpeg(positionMs, maxWidthPx)?.decodeToImageBitmap()

    override fun frameJpeg(positionMs: Long, maxWidthPx: Int): ByteArray? {
        val width = maxWidthPx.coerceIn(32, 640)
        val seek = (positionMs.coerceAtLeast(0L) / 1000.0).toString()
        val command = options + listOf(
            "-ss", seek, "-i", input, "-map", "0:v:0", "-an", "-sn", "-frames:v", "1",
            "-vf", "scale=$width:$width:force_original_aspect_ratio=decrease:force_divisible_by=2",
            "-threads", "1", "-q:v", "4", "-f", "image2pipe", "-vcodec", "mjpeg", "pipe:1",
        )
        val child = synchronized(this) {
            if (closed || process != null) return null
            ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start().also { process = it }
        }
        val timeout = DesktopFfmpeg.timeouts.schedule(Runnable { child.destroyForcibly() }, 10, TimeUnit.SECONDS)
        try {
            val bytes = child.inputStream.use { it.readNBytes(2 * 1024 * 1024) }
            if (bytes.isEmpty() || bytes.size == 2 * 1024 * 1024 || child.waitFor() != 0) return null
            return bytes
        } finally {
            timeout.cancel(false)
            if (child.isAlive) child.destroyForcibly()
            synchronized(this) { process = null }
        }
    }

    @Synchronized
    override fun cancel() {
        process?.destroyForcibly()
    }

    @Synchronized
    override fun close() {
        closed = true
        cancel()
    }
}

// Use the shared on-demand worker and its in-memory cache. Opening a process per frame for
// an entire two-hour film would create hundreds of unnecessary connections to the provider.
internal actual fun openSeekPreviewFeed(
    url: String,
    headers: Map<String, String>,
    onThumbnail: (positionMs: Long, bitmap: ImageBitmap?, error: String?) -> Unit,
): SeekPreviewFeed? = null

internal actual object SeekPreviewDisk {
    actual val supported: Boolean = false
    actual fun write(setId: String, name: String, bytes: ByteArray): Boolean = false
    actual fun read(setId: String, name: String): ByteArray? = null
    actual fun list(setId: String): List<String> = emptyList()
    actual fun listSets(): List<String> = emptyList()
    actual fun delete(setId: String) = Unit
    actual fun sizeBytes(setId: String): Long = 0L
}

internal actual fun seekPreviewThermalLevel(): Int = 0
internal actual fun seekPreviewBatteryLow(): Boolean = false
internal actual fun seekPreviewLowPowerMode(): Boolean = false
internal actual fun seekPreviewOnWifiOrCable(): Boolean = false

internal fun desktopSeekPreviewAvailable(): Boolean = DesktopFfmpeg.binary != null

/** One active decode, bounded per-source memory cache. All requests and results use the Swing EDT. */
internal class DesktopSeekPreview(private val refresh: () -> Unit) {
    private val frames = linkedMapOf<Long, String>()
    private var source: SeekPreviewFrameSource? = null
    var position = -1L
        private set
    var jpeg = ""
        private set

    fun request(url: String, headers: Map<String, String>, target: Long) {
        if (position == target && (source != null || jpeg.isNotEmpty())) return
        clear()
        if (target < 0L) return
        position = target
        frames[target]?.let {
            jpeg = it
            refresh()
            return
        }
        val decoder = openSeekPreviewFrameSource(url, headers) ?: return
        source = decoder
        worker.execute {
            val image = runCatching {
                decoder.frameJpeg(target, 320)?.takeIf { it.size <= 128 * 1024 }
                    ?.let { java.util.Base64.getEncoder().encodeToString(it) }
            }.getOrNull()
            decoder.close()
            javax.swing.SwingUtilities.invokeLater {
                if (decoder !== source) return@invokeLater
                source = null
                if (image != null) {
                    if (frames.size >= 16) frames.remove(frames.keys.first())
                    frames[target] = image
                    jpeg = image
                    refresh()
                }
            }
        }
    }

    fun clear(reset: Boolean = false) {
        source?.close()
        source = null
        position = -1
        jpeg = ""
        if (reset) frames.clear()
    }

    private companion object {
        val worker = Executors.newSingleThreadExecutor { job ->
            Thread(job, "nuvio-seek-preview").apply { isDaemon = true }
        }
    }
}
