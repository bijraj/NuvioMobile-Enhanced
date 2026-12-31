package com.nuvio.app.features.party

import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.sync.AppVisibility
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal fun AuthState.keepsPartySession(userId: String): Boolean = when (this) {
    AuthState.Loading -> true
    AuthState.Unauthenticated -> false
    is AuthState.Authenticated -> !isAnonymous && this.userId == userId
}

// Losing a network request while waking up does not mean that the room was closed.
internal fun rejoinFailureEvent(error: String?): PartyEvent? = when (error) {
    "removed" -> PartyEvent.Removed
    "party_not_found", "party_ended", "party_full" -> PartyEvent.Ended
    else -> null
}

internal suspend fun watchPartyHeartbeats(
    visibility: Flow<AppVisibility>,
    hosting: () -> Boolean,
    beat: suspend (resumed: Boolean) -> Unit,
) {
    var initial = true
    visibility.collectLatest { state ->
        val foreground = state == AppVisibility.Foreground
        // Opening a channel already sends one heartbeat. Check in again immediately
        // before possible suspension and on resume, even if a timer was frozen.
        val transition = !initial
        initial = false
        if (transition || !foreground) beat(foreground)
        while (currentCoroutineContext().isActive) {
            delay(if (hosting()) 30.seconds else 2.minutes)
            beat(false)
        }
    }
}
