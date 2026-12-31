package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.ui.PosterCardStyleRepository
import com.nuvio.app.features.details.MetaScreenBackgroundMode
import kotlinx.coroutines.runBlocking
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.settings_appearance_dynamic_artwork_background
import org.jetbrains.compose.resources.getString
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeBackgroundSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun heroBackgroundDefaultsToNormalAndRestoresSavedModes() {
        val store = DesktopStorage.store("nuvio_poster_card_style")
        val key = ProfileScopedKey.of("poster_card_style")
        val original = store.getString(key)
        val repository = PosterCardStyleRepository
        try {
            store.remove(key)
            repository.onProfileChanged()
            assertEquals(MetaScreenBackgroundMode.Normal, repository.uiState.value.homeBackgroundMode)
            for (mode in listOf(MetaScreenBackgroundMode.DominantColor, MetaScreenBackgroundMode.Cinematic)) {
                repository.setHomeBackgroundMode(mode)
                store.clearInMemory()
                repository.onProfileChanged()
                assertEquals(mode, repository.uiState.value.homeBackgroundMode)
            }
        } finally {
            store.putString(key, original)
            repository.onProfileChanged()
        }
    }

    @Test
    fun layoutSettingsTogglePersistsDynamicArtworkPreference() {
        ThemeSettingsRepository.ensureLoaded()
        val original = ThemeSettingsRepository.dynamicArtworkBackgroundEnabled.value
        val title = runBlocking { getString(Res.string.settings_appearance_dynamic_artwork_background) }
        try {
            compose.setContent {
                NuvioTheme {
                    LazyColumn {
                        layoutSettingsContent(
                            isTablet = true,
                            liquidGlassNativeTabBarSupported = false,
                            onHomescreenClick = {},
                            onMetaScreenClick = {},
                            onStreamsClick = {},
                            onContinueWatchingClick = {},
                            onPosterCustomizationClick = {},
                            onHoverPreviewClick = {},
                        )
                    }
                }
            }
            for (enabled in listOf(!original, original)) {
                compose.onNodeWithText(title).performScrollTo().performClick()
                compose.runOnIdle {
                    assertEquals(enabled, ThemeSettingsRepository.dynamicArtworkBackgroundEnabled.value)
                    assertEquals(enabled, ThemeSettingsStorage.loadDynamicArtworkBackgroundEnabled())
                }
            }
        } finally {
            ThemeSettingsRepository.setDynamicArtworkBackground(original)
        }
    }
}
