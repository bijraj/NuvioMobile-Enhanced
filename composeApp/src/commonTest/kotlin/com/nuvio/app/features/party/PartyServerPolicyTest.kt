package com.nuvio.app.features.party

import com.nuvio.app.core.network.ServerCapabilities
import com.nuvio.app.core.network.ServerConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PartyServerPolicyTest {
    private val saved = ServerConfiguration(
        backendUrl = "https://media.example", publishableKey = "existing",
        capabilities = ServerCapabilities(true, true, false), isCustom = true,
    )
    private val upgraded = saved.copy(capabilities = saved.capabilities.copy(watchParty = true))

    @Test
    fun upgradeOnlyAppliesToTheSameCustomServer() {
        assertTrue(saved.acceptsPartyDiscovery(upgraded))
        assertFalse(saved.acceptsPartyDiscovery(saved))
        assertFalse(saved.acceptsPartyDiscovery(upgraded.copy(backendUrl = "https://other.example")))
        assertFalse(saved.acceptsPartyDiscovery(upgraded.copy(publishableKey = "different")))
        assertFalse(saved.acceptsPartyDiscovery(upgraded.copy(isCustom = false)))
    }

    @Test
    fun delayedWriteCannotEchoAnotherMemberOrPreviousTitle() {
        val mine = PartyPlayback(1, "local", false, 1500, at = 10, mediaKey = "movie|a||")
        assertEquals(mine, mine.forPersistence("local", "movie|a||"))
        assertNull(mine.copy(memberId = "guest").forPersistence("local", "movie|a||"))
        assertNull(mine.forPersistence("local", "movie|b||"))
    }

    @Test
    fun roomKeepsFileHintsWithoutSendingPrivateManifestUrls() {
        val hints = PartySource(filename = "test.mp4", addonId = "https://addon.example/user/manifest.json")
        val media = PartyMedia("movie", "a", "movie", source = hints)
        assertEquals(hints.copy(addonId = null), media.forPartyRoom().source)
        val safe = hints.copy(addonId = "org.example.provider")
        assertEquals(safe, media.copy(source = safe).forPartyRoom().source)
    }
}
