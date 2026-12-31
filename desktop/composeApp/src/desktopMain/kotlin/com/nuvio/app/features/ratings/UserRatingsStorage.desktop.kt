package com.nuvio.app.features.ratings

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object UserRatingsStorage {
    private val store = DesktopStorage.store("nuvio_user_ratings")

    actual fun loadDisabledProviders(profileId: Int): String? =
        store.getString(ProfileScopedKey.of("disabled_providers", profileId))

    actual fun saveDisabledProviders(profileId: Int, value: String) =
        store.putString(ProfileScopedKey.of("disabled_providers", profileId), value)

    actual fun loadInAppRatingEnabled(profileId: Int): Boolean? =
        store.getBoolean(ProfileScopedKey.of("in_app_rating_enabled", profileId))

    actual fun saveInAppRatingEnabled(profileId: Int, enabled: Boolean) =
        store.putBoolean(ProfileScopedKey.of("in_app_rating_enabled", profileId), enabled)
}
