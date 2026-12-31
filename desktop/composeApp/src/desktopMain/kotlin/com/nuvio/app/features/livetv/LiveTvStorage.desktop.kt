package com.nuvio.app.features.livetv

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal actual object LiveTvStorage {
    private val store = DesktopStorage.store("nuvio_live_tv")

    private fun read(key: String) = store.getString(ProfileScopedKey.of(key))
    private fun write(key: String, value: String) = store.putString(ProfileScopedKey.of(key), value)
    private fun fields(key: String): List<String> =
        read(key)?.let { runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull() }.orEmpty()

    actual fun loadPlaylistUrl(): String? = read("playlist_url")
    actual fun savePlaylistUrl(url: String) = write("playlist_url", url)
    actual fun loadPlaylistsBlob(): String? = read("playlists_blob")
    actual fun savePlaylistsBlob(blob: String) = write("playlists_blob", blob)
    actual fun loadFavoriteChannelIdsBlob(): String? = read("favorite_channel_ids_blob")
    actual fun saveFavoriteChannelIdsBlob(blob: String) = write("favorite_channel_ids_blob", blob)
    actual fun loadLastWatchedChannelId(): String? = read("last_watched_channel_id")
    actual fun saveLastWatchedChannelId(channelId: String) = write("last_watched_channel_id", channelId)
    actual fun loadRecentChannelIdsBlob(): String? = read("recent_channel_ids")
    actual fun saveRecentChannelIdsBlob(blob: String) = write("recent_channel_ids", blob)
    actual fun loadChannelViewMode(): String? = read("channel_view_mode")
    actual fun saveChannelViewMode(mode: String) = write("channel_view_mode", mode)
    actual fun loadToggledChannelGroupsBlob(): String? = read("toggled_channel_groups_blob")
    actual fun saveToggledChannelGroupsBlob(blob: String) = write("toggled_channel_groups_blob", blob)
    actual fun loadNavigationEnabled(): Boolean? = read("navigation_enabled")?.toBooleanStrictOrNull()
    actual fun saveNavigationEnabled(enabled: Boolean) = write("navigation_enabled", enabled.toString())
    actual fun loadEpgSourcesBlob(): String? = read("epg_sources_blob")
    actual fun saveEpgSourcesBlob(blob: String) = write("epg_sources_blob", blob)
    actual fun loadEpgAutoDetectEnabled(): Boolean? = read("epg_auto_detect_enabled")?.toBooleanStrictOrNull()
    actual fun saveEpgAutoDetectEnabled(enabled: Boolean) = write("epg_auto_detect_enabled", enabled.toString())
    actual fun loadSportsHubBlob(): String? = read("sports_hub_blob")
    actual fun saveSportsHubBlob(blob: String) = write("sports_hub_blob", blob)

    actual fun loadStalkerSettings(): LiveTvStalkerSettings {
        val values = fields("stalker_settings")
        if (values.size != 5) return LiveTvStalkerSettings()
        return LiveTvStalkerSettings(values[0], values[1], values[2], values[3], values[4].toBoolean())
    }

    actual fun saveStalkerSettings(settings: LiveTvStalkerSettings) {
        val values = with(settings) { listOf(portalUrl, macAddress, username, password, isEnabled.toString()) }
        write("stalker_settings", Json.encodeToString(values))
    }

    actual fun loadXtreamSettings(): LiveTvXtreamSettings {
        val values = fields("xtream_settings")
        if (values.size != 4) return LiveTvXtreamSettings()
        return LiveTvXtreamSettings(values[0], values[1], values[2], values[3].toBoolean())
    }

    actual fun saveXtreamSettings(settings: LiveTvXtreamSettings) {
        val values = with(settings) { listOf(serverUrl, username, password, isEnabled.toString()) }
        write("xtream_settings", Json.encodeToString(values))
    }

    // Compose observes LiveTvRepository directly. There is no separate native tab bar.
    actual fun publishNavigationVisibility(visible: Boolean, sportsHubOnly: Boolean) = Unit
}
