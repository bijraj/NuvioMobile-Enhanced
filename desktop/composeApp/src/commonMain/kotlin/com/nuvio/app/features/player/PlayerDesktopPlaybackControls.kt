package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** A choice or numeric stepper in the desktop player's native web overlay. Never send stream URLs. */
@Serializable
data class PlayerPlaybackControl(
    val event: String,
    val label: String,
    val value: Int,
    val choices: List<String> = emptyList(),
    val min: Int = 0,
    val max: Int = 0,
    val step: Int = 1,
    val reset: Int = 0,
    val unit: String = "",
)

@Composable
internal fun PlayerScreenRuntime.BindDesktopQuality() {
    LaunchedEffect(activeSourceUrl, activeSourceHeaders, activeSourceAudioUrl, activeTorrentInfoHash) {
        val url = activeSourceUrl
        val headers = activeSourceHeaders
        selectedPlayerQualityId = null
        activePlaybackSourceUrl = url
        // Begin playing the original master immediately. Keep mpv's automatic selection until
        // a user explicitly chooses a rendition. A failed inspection must not interrupt playback.
        val inspect = activeSourceAudioUrl.isNullOrBlank() && activeTorrentInfoHash == null &&
            (url.startsWith("https://", true) || url.startsWith("http://", true)) &&
            url.contains(".m3u8", ignoreCase = true)
        playerQualityState = PlayerQualitySelectionState(sourceUrl = url, isLoading = inspect)
        if (!inspect) return@LaunchedEffect
        val result = try {
            PlayerQualityResolver.resolve(url, headers)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            PlayerQualitySelectionState(sourceUrl = url)
        }
        if (activeSourceUrl == url && activeSourceHeaders == headers) {
            playerQualityState = result.copy(sourceUrl = url, recommendedVariantId = null)
        }
    }
}

@Composable
internal fun PlayerScreenRuntime.desktopPlaybackControls(): List<PlayerPlaybackControl> {
    val controller = playerController ?: return emptyList()
    val options = mutableListOf<PlayerPlaybackControl>()
    val settings = playerSettingsUiState
    val quality = playerQualityState
    if (quality.hasSelectableQualities && quality.sourceUrl == activeSourceUrl) {
        options += PlayerPlaybackControl(
            "quality", stringResource(Res.string.player_toolbar_button_quality),
            quality.variants.indexOfFirst { it.id == selectedPlayerQualityId } + 1,
            listOf(stringResource(Res.string.smart_streams_limit_auto)) + quality.variants.map { it.displayLabel },
        )
    }
    if (controller.supportsNightMode) {
        options += PlayerPlaybackControl(
            "nightMode", stringResource(Res.string.compose_player_night_mode), settings.nightMode.ordinal,
            listOf(
                stringResource(Res.string.settings_playback_night_mode_off),
                stringResource(Res.string.settings_playback_night_mode_light),
                stringResource(Res.string.settings_playback_night_mode_medium),
                stringResource(Res.string.settings_playback_night_mode_strong),
            ),
        )
    }
    if (controller.supportsAudioDelay) {
        options += PlayerPlaybackControl(
            "audioDelay", stringResource(Res.string.compose_player_audio_delay), audioDelayMs,
            min = AUDIO_DELAY_MIN_MS, max = AUDIO_DELAY_MAX_MS, step = 100, unit = " ms",
        )
    }
    if (controller.supportsAudioAmplification) {
        options += PlayerPlaybackControl(
            "audioGain", stringResource(Res.string.compose_player_audio_amplification), audioAmplificationDb,
            min = AUDIO_AMPLIFICATION_MIN_DB, max = AUDIO_AMPLIFICATION_MAX_DB, unit = " dB",
        )
    }
    if (controller.supportsDesktopVideoFilters) {
        options += PlayerPlaybackControl(
            "videoZoom", stringResource(Res.string.compose_player_resize_zoom), (videoZoom * 100).roundToInt(),
            min = (PlayerMinVideoZoom * 100).roundToInt(), max = (PlayerMaxVideoZoom * 100).roundToInt(),
            step = 5, reset = 100, unit = "%",
        )
        if (isAnimePlayback || settings.animeAllMedia) {
            val preset = when {
                settings.animePresetIndex in 1..3 -> settings.animePresetIndex
                settings.androidAnimeUpscaleEnabled || settings.androidAnimeLineSharpenEnabled -> 1
                else -> 0
            }
            options += PlayerPlaybackControl(
                "animePreset", stringResource(Res.string.player_anime4k_title), preset,
                listOf(
                    stringResource(Res.string.player_anime_preset_off),
                    stringResource(Res.string.player_anime_preset_fast),
                    stringResource(Res.string.player_anime_preset_soft),
                    stringResource(Res.string.player_anime_preset_sharp),
                ),
            )
        }
    }
    if (allowsSeekPreview && activeTorrentInfoHash == null && activeStream?.behaviorHints?.clearKeys.isNullOrEmpty()) {
        options += PlayerPlaybackControl(
            "seekPreview", stringResource(Res.string.settings_playback_seek_preview),
            if (settings.seekPreviewEnabled) 1 else 0,
            listOf(stringResource(Res.string.compose_action_off), stringResource(Res.string.compose_action_on)),
        )
    }
    return options
}

internal fun PlayerScreenRuntime.handleDesktopPlaybackControl(type: String, value: Double): Boolean {
    if (!value.isFinite()) return false
    val choice = value.toInt()
    when (type) {
        "quality" -> {
            val quality = playerQualityState
            if (quality.sourceUrl != activeSourceUrl || choice !in 0..quality.variants.size) return true
            val id = quality.variants.getOrNull(choice - 1)?.id
            if (id == selectedPlayerQualityId) return true
            // Reattaching mpv must keep the current party position and paused state.
            val wasPlaying = shouldPlay
            activeInitialPositionMs = if (isLiveSource) 0L else playbackSnapshot.positionMs.coerceAtLeast(0L)
            activeInitialProgressFraction = null
            initialSeekApplied = activeInitialPositionMs == 0L
            selectPlayerQuality(id)
            shouldPlay = wasPlaying
        }
        "nightMode" -> NightMode.entries.getOrNull(choice)?.let { setNightMode(it) }
        "audioDelay" -> setAudioDelay(choice)
        "audioGain" -> setAudioAmplification(choice)
        "videoZoom" -> pinchVideoZoom((choice / 100f) / rawVideoZoom)
        "animePreset" -> {
            if (choice !in 0..3) return true
            if (choice == 0) {
                PlayerSettingsRepository.setAndroidAnimeUpscaleEnabled(false)
                PlayerSettingsRepository.setAndroidAnimeLineSharpenEnabled(false)
            }
            PlayerSettingsRepository.setAnimePresetIndex(choice)
        }
        "seekPreview" -> PlayerSettingsRepository.setSeekPreviewEnabled(choice == 1)
        else -> return false
    }
    return true
}
