package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

internal fun resolveDesktopAppLocale(
    languageCode: String,
    deviceLocale: Locale,
): Locale = if (languageCode.equals(AppLanguage.DEVICE.code, ignoreCase = true)) {
    deviceLocale
} else {
    Locale.forLanguageTag(languageCode)
}

internal actual object ThemeSettingsStorage {
    private const val selectedThemeKey = "selected_theme"
    private const val customThemeColorsKey = "custom_theme_colors"
    private const val amoledEnabledKey = "amoled_enabled"
    private const val liquidGlassNativeTabBarEnabledKey = "liquid_glass_native_tab_bar_enabled"
    private const val desktopNavigationLayoutKey = "desktop_navigation_layout"
    private const val selectedAppLanguageKey = "selected_app_language"
    private const val navBarStyleKey = "nav_bar_style"
    private const val navBarGlowEnabledKey = "nav_bar_glow_enabled"
    private val profileScopedSyncKeys = listOf(
        selectedThemeKey,
        customThemeColorsKey,
        amoledEnabledKey,
        liquidGlassNativeTabBarEnabledKey,
        desktopNavigationLayoutKey,
        navBarStyleKey,
        navBarGlowEnabledKey,
    )
    private val deviceLocale = Locale.getDefault()
    private val store = DesktopStorage.store("nuvio_theme_settings")

    actual fun loadSelectedTheme(profileId: Int): String? =
        store.getString(ProfileScopedKey.of(selectedThemeKey, profileId))

    actual fun saveSelectedTheme(themeName: String) {
        store.putString(ProfileScopedKey.of(selectedThemeKey), themeName)
    }

    actual fun loadCustomThemeColors(profileId: Int): String? =
        store.getString(ProfileScopedKey.of(customThemeColorsKey, profileId))

    actual fun saveCustomThemeColors(colors: String) {
        store.putString(ProfileScopedKey.of(customThemeColorsKey), colors)
    }

    actual fun loadAmoledEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of(amoledEnabledKey))

    actual fun saveAmoledEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(amoledEnabledKey), enabled)
    }

    actual fun loadLiquidGlassNativeTabBarEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of(liquidGlassNativeTabBarEnabledKey))

    actual fun saveLiquidGlassNativeTabBarEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(liquidGlassNativeTabBarEnabledKey), enabled)
    }

    actual fun loadDesktopNavigationLayout(): String? =
        store.getString(ProfileScopedKey.of(desktopNavigationLayoutKey))

    actual fun saveDesktopNavigationLayout(layoutName: String) {
        store.putString(ProfileScopedKey.of(desktopNavigationLayoutKey), layoutName)
    }

    actual fun loadSelectedAppLanguage(): String? =
        store.getString(selectedAppLanguageKey)
            ?: Locale.getDefault().toLanguageTag().takeIf { it.isNotBlank() }

    actual fun saveSelectedAppLanguage(languageCode: String) {
        store.putString(selectedAppLanguageKey, languageCode)
    }

    actual fun applySelectedAppLanguage(languageCode: String) {
        Locale.setDefault(resolveDesktopAppLocale(languageCode, deviceLocale))
    }

    actual fun loadNavBarStyle(): String? =
        store.getString(ProfileScopedKey.of(navBarStyleKey))

    actual fun saveNavBarStyle(styleKey: String) {
        store.putString(ProfileScopedKey.of(navBarStyleKey), styleKey)
    }

    actual fun loadNavBarGlowEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of(navBarGlowEnabledKey))

    actual fun saveNavBarGlowEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(navBarGlowEnabledKey), enabled)
    }

    actual fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadSelectedTheme()?.let { put(selectedThemeKey, encodeSyncString(it)) }
        loadCustomThemeColors()?.let { put(customThemeColorsKey, encodeSyncString(it)) }
        loadAmoledEnabled()?.let { put(amoledEnabledKey, encodeSyncBoolean(it)) }
        loadLiquidGlassNativeTabBarEnabled()?.let { put(liquidGlassNativeTabBarEnabledKey, encodeSyncBoolean(it)) }
        loadDesktopNavigationLayout()?.let { put(desktopNavigationLayoutKey, encodeSyncString(it)) }
        loadNavBarStyle()?.let { put(navBarStyleKey, encodeSyncString(it)) }
        loadNavBarGlowEnabled()?.let { put(navBarGlowEnabledKey, encodeSyncBoolean(it)) }
    }

    actual fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(profileScopedSyncKeys.map(ProfileScopedKey::of))
        payload.decodeSyncString(selectedThemeKey)?.let(::saveSelectedTheme)
        payload.decodeSyncString(customThemeColorsKey)?.let(::saveCustomThemeColors)
        payload.decodeSyncBoolean(amoledEnabledKey)?.let(::saveAmoledEnabled)
        payload.decodeSyncBoolean(liquidGlassNativeTabBarEnabledKey)?.let(::saveLiquidGlassNativeTabBarEnabled)
        payload.decodeSyncString(desktopNavigationLayoutKey)?.let(::saveDesktopNavigationLayout)
        payload.decodeSyncString(navBarStyleKey)?.let(::saveNavBarStyle)
        payload.decodeSyncBoolean(navBarGlowEnabledKey)?.let(::saveNavBarGlowEnabled)
        applySelectedAppLanguage(loadSelectedAppLanguage() ?: AppLanguage.ENGLISH.code)
    }

    actual fun isTabBarBehaviorDeviceLocal(): Boolean = true

    actual fun loadTabBarBehavior(): String? =
        store.getString(ProfileScopedKey.of("tab_bar_behavior"))

    actual fun saveTabBarBehavior(behaviorKey: String) =
        store.putString(ProfileScopedKey.of("tab_bar_behavior"), behaviorKey)

    actual fun loadDynamicArtworkBackgroundEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of("dynamic_artwork_background_enabled"))

    actual fun saveDynamicArtworkBackgroundEnabled(enabled: Boolean) =
        store.putBoolean(ProfileScopedKey.of("dynamic_artwork_background_enabled"), enabled)

    actual fun loadShowCatalogAccentEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of("show_catalog_accent_enabled"))

    actual fun saveShowCatalogAccentEnabled(enabled: Boolean) =
        store.putBoolean(ProfileScopedKey.of("show_catalog_accent_enabled"), enabled)

    actual fun loadNavBarPosition(): String? =
        store.getString(ProfileScopedKey.of("enhanced_local_nav_bar_position"))

    actual fun saveNavBarPosition(positionKey: String) =
        store.putString(ProfileScopedKey.of("enhanced_local_nav_bar_position"), positionKey)

    actual fun loadNavBarDefaultIconColorEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of("enhanced_local_nav_bar_default_icon_color_enabled"))

    actual fun saveNavBarDefaultIconColorEnabled(enabled: Boolean) =
        store.putBoolean(ProfileScopedKey.of("enhanced_local_nav_bar_default_icon_color_enabled"), enabled)

    actual fun loadNavBarDefaultIconColor(): String? =
        store.getString(ProfileScopedKey.of("enhanced_local_nav_bar_default_icon_color"))

    actual fun saveNavBarDefaultIconColor(color: String) =
        store.putString(ProfileScopedKey.of("enhanced_local_nav_bar_default_icon_color"), color)

    actual fun loadNavBarLiquidGlassBarEffects(): String? =
        store.getString(ProfileScopedKey.of("enhanced_local_nav_bar_liquid_glass_bar_effects"))

    actual fun saveNavBarLiquidGlassBarEffects(settings: String) =
        store.putString(ProfileScopedKey.of("enhanced_local_nav_bar_liquid_glass_bar_effects"), settings)

    actual fun loadNavBarLiquidGlassSelectionEffects(): String? =
        store.getString(ProfileScopedKey.of("enhanced_local_nav_bar_liquid_glass_selection_effects"))

    actual fun saveNavBarLiquidGlassSelectionEffects(settings: String) =
        store.putString(ProfileScopedKey.of("enhanced_local_nav_bar_liquid_glass_selection_effects"), settings)

    actual fun loadNavBarGlass(): String? =
        store.getString(ProfileScopedKey.of("enhanced_local_nav_bar_glass"))

    actual fun saveNavBarGlass(value: String) =
        store.putString(ProfileScopedKey.of("enhanced_local_nav_bar_glass"), value)

    actual fun loadLiquidGlassEffectsEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of("enhanced_local_liquid_glass_effects"))

    actual fun saveLiquidGlassEffectsEnabled(enabled: Boolean) =
        store.putBoolean(ProfileScopedKey.of("enhanced_local_liquid_glass_effects"), enabled)
}
