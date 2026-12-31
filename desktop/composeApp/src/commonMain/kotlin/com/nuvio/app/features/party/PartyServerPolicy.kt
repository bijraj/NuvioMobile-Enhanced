package com.nuvio.app.features.party

import com.nuvio.app.core.network.ServerConfiguration

internal fun ServerConfiguration.acceptsPartyDiscovery(fresh: ServerConfiguration): Boolean =
    isCustom && fresh.isCustom && fresh.capabilities.watchParty &&
        backendUrl == fresh.backendUrl && publishableKey == fresh.publishableKey

internal fun PartyPlayback.forPersistence(localId: String, currentKey: String): PartyPlayback? =
    takeIf { memberId == localId && mediaKey == currentKey }

// Some providers store their private manifest URL in addonId. Preserve simple
// matching identifiers and file hints without disclosing URLs to the room.
private val publicAddonId = Regex("[A-Za-z0-9._-]{1,160}")

internal fun PartyMedia.forPartyRoom(): PartyMedia {
    val hints = source ?: return this
    val id = hints.addonId ?: return this
    return if (publicAddonId.matches(id)) this else copy(source = hints.copy(addonId = null))
}
