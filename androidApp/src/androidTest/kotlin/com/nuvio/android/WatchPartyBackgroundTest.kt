package com.nuvio.android

import android.app.ActivityManager
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nuvio.app.MainActivity
import com.nuvio.app.features.party.ActiveParty
import com.nuvio.app.features.party.PartyMedia
import com.nuvio.app.features.party.PartyRepository
import com.nuvio.app.features.party.PartyUiState
import com.nuvio.app.features.party.WatchPartyHostService
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a clean full-build emulator. Only room membership is simulated. */
@RunWith(AndroidJUnit4::class)
class WatchPartyBackgroundTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Suppress("DEPRECATION")
    private fun hostingServiceActive(): Boolean =
        context.getSystemService(ActivityManager::class.java)!!.getRunningServices(100)
            .any { it.service.className == WatchPartyHostService::class.java.name && it.foreground }

    private fun holdingHostLock(): Boolean {
        val power = instrumentation.uiAutomation.executeShellCommand("dumpsys power")
        return ParcelFileDescriptor.AutoCloseInputStream(power).bufferedReader().useLines { lines ->
            lines.any { "PARTIAL_WAKE_LOCK" in it && "Nuvio:WatchPartyHost" in it }
        }
    }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 20_000
        while (SystemClock.elapsedRealtime() < deadline) {
            if (condition()) return
            SystemClock.sleep(250)
        }
        assertTrue(message, condition())
    }

    @Test
    fun hostCanSwitchAppsAndReturnWithoutLeakingTheService() {
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            // Drive the existing read-only state from the test APK only. No test hooks or
            // sign-in credentials are included in the distributable.
            @Suppress("UNCHECKED_CAST")
            val state = PartyRepository::class.java.getDeclaredField("_state")
                .apply { isAccessible = true }.get(PartyRepository) as MutableStateFlow<PartyUiState>
            check(state.value.party == null)
            val room = ActiveParty(
                id = "fixture", code = "ABC234", memberId = "host", hostMemberId = "host",
                members = emptyList(), presence = emptyMap(), media = PartyMedia("movie", "fixture", "movie"),
                maxMembers = 3, connected = true,
            )
            try {
                assertFalse(hostingServiceActive())
                state.value = PartyUiState(party = room)
                await("Hosting should start a foreground service") { hostingServiceActive() }
                assertFalse(holdingHostLock())
                scenario.moveToState(Lifecycle.State.CREATED)
                await("Minimizing should protect host check-ins") { holdingHostLock() }
                SystemClock.sleep(3_000)
                assertTrue(hostingServiceActive())
                assertTrue(state.value.party?.isHost == true)
                scenario.moveToState(Lifecycle.State.RESUMED)
                await("Returning should release the host wake lock") { !holdingHostLock() }
                assertTrue(hostingServiceActive())
                state.value = PartyUiState(party = room.copy(hostMemberId = "guest"))
                await("A guest should not run the host service") { !hostingServiceActive() }
            } finally {
                state.value = PartyUiState()
            }
        }
    }
}
