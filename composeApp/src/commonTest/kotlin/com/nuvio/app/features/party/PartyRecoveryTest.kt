package com.nuvio.app.features.party

import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.sync.AppVisibility
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PartyRecoveryTest {
    @Test
    fun hostChecksInAtBothTransitionsAndThroughoutBackground() = runTest {
        val visibility = MutableStateFlow(AppVisibility.Foreground)
        val beats = mutableListOf<Pair<Long, Boolean>>()
        val job = backgroundScope.launch {
            watchPartyHeartbeats(visibility, hosting = { true }) { resumed ->
                beats += currentTime to resumed
            }
        }
        advanceTimeBy(2_000)
        visibility.value = AppVisibility.Background
        runCurrent()
        assertEquals(2_000L to false, beats.last())
        advanceTimeBy(9 * 60_000L + 1_000)
        assertTrue(beats.size >= 18)
        assertTrue(beats.zipWithNext().all { (a, b) -> b.first - a.first <= 30_000 })
        visibility.value = AppVisibility.Foreground
        runCurrent()
        assertEquals(currentTime to true, beats.last())
        assertEquals(1, beats.count { it.second })
        val count = beats.size
        job.cancel()
        advanceTimeBy(180_000)
        assertEquals(count, beats.size)
    }

    @Test
    fun suspendedOrOfflineJoinIsNotEvidenceOfExpiry() {
        for (error in listOf(null, "network", "rate_limited", "unavailable", "unknown")) {
            assertEquals(null, rejoinFailureEvent(error))
        }
        assertEquals(PartyEvent.Ended, rejoinFailureEvent("party_ended"))
        assertEquals(PartyEvent.Ended, rejoinFailureEvent("party_not_found"))
        assertEquals(PartyEvent.Removed, rejoinFailureEvent("removed"))
    }

    @Test
    fun authReloadKeepsTheRoomButARealAccountChangeEndsIt() {
        assertTrue(AuthState.Loading.keepsPartySession("a"))
        assertTrue(AuthState.Authenticated("a", null, false).keepsPartySession("a"))
        assertFalse(AuthState.Authenticated("b", null, false).keepsPartySession("a"))
        assertFalse(AuthState.Authenticated("a", null, true).keepsPartySession("a"))
        assertFalse(AuthState.Unauthenticated.keepsPartySession("a"))
    }
}
