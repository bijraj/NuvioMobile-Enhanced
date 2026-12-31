package com.nuvio.app.features.party

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.nuvio.app.R
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.sync.AppForegroundMonitor
import com.nuvio.app.core.sync.AppVisibility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Hosting belongs to the room, even when the player is paused or its view has been disposed. */
class WatchPartyHostService : Service() {
    private enum class HostState { Ended, Visible, Playing, Idle }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitoring: Job? = null
    private var hostId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val member = PartyRepository.state.value.hostMemberId()
        if (intent?.action?.startsWith(LEAVE_PREFIX) == true) {
            // A delayed notification action must never leave a different room.
            if (member != null && intent.action == LEAVE_PREFIX + member) PartyRepository.leave()
            if (hostId == null) stopSelf(startId)
            return START_NOT_STICKY
        }
        if (member != null && member == hostId && monitoring?.isActive == true) return START_NOT_STICKY

        // Even a delayed start after a quick Leave must meet the foreground-service deadline.
        runCatching {
            startForeground(NOTIFICATION_ID, notification(member))
        }.onFailure {
            Log.w(TAG, "Unable to promote Watch Party host service", it)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (member == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        hostId = member
        monitoring?.cancel()
        monitoring = scope.launch {
            combine(PartyRepository.state, PartyRepository.playback, AppForegroundMonitor.events()) { state, playback, visibility ->
                when {
                    state.hostMemberId() != member -> HostState.Ended
                    visibility == AppVisibility.Foreground -> HostState.Visible
                    state.party?.connected == true && playback?.paused == false -> HostState.Playing
                    else -> HostState.Idle
                }
            }.distinctUntilChanged().collectLatest { state ->
                when (state) {
                    HostState.Ended -> stopSelf()
                    HostState.Visible -> Unit
                    HostState.Playing, HostState.Idle -> keepHostAwake(idle = state == HostState.Idle)
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun keepHostAwake(idle: Boolean) {
        // A foreground service alone does not keep the CPU awake during screen-off pauses.
        val power = getSystemService(PowerManager::class.java) ?: return
        val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Nuvio:WatchPartyHost")
        lock.setReferenceCounted(false)
        try {
            // Do not renew indefinitely if the host walks away while paused or offline.
            if (idle) {
                lock.acquire(IDLE_GRACE_MS)
                delay(IDLE_GRACE_MS)
            } else {
                while (currentCoroutineContext().isActive) {
                    lock.acquire(3 * 60_000L)
                    delay(2 * 60_000L)
                }
            }
        } finally {
            if (lock.isHeld) lock.release()
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (hostId != null && PartyRepository.state.value.hostMemberId() == hostId) PartyRepository.leave()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun notification(member: String?): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL, getString(R.string.party_host_channel), NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
            Notification.Builder(this, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            builder.setContentIntent(PendingIntent.getActivity(this, NOTIFICATION_ID, launch, flags))
        }
        if (member != null) {
            val leave = Intent(this, WatchPartyHostService::class.java).setAction(LEAVE_PREFIX + member)
            val action = PendingIntent.getService(this, NOTIFICATION_ID, leave, flags)
            builder.addAction(Notification.Action.Builder(null, getString(R.string.party_host_leave), action).build())
        }
        return builder.setSmallIcon(R.drawable.ic_notification_small)
            .setContentTitle(getString(R.string.party_host_title))
            .setContentText(getString(R.string.party_host_text))
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "NuvioPartyHost"
        private const val CHANNEL = "nuvio_party_host"
        private const val NOTIFICATION_ID = 0x4E56
        private const val IDLE_GRACE_MS = 15 * 60_000L
        private const val LEAVE_PREFIX = "com.nuvio.app.party.LEAVE."

        private fun PartyUiState.hostMemberId() = party?.takeIf { it.isHost }?.memberId

        internal fun observe(activity: ComponentActivity) {
            if (!AppFeaturePolicy.mediaPlaybackForegroundServiceEnabled) return
            // Start while visible. If Android rejects a start during an app switch, retry on return.
            activity.lifecycleScope.launch {
                activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    PartyRepository.state.map { it.hostMemberId() }.distinctUntilChanged().collect { member ->
                        if (member == null) return@collect
                        runCatching {
                            ContextCompat.startForegroundService(activity, Intent(activity, WatchPartyHostService::class.java))
                        }.onFailure { Log.w(TAG, "Unable to start Watch Party host service", it) }
                    }
                }
            }
        }
    }
}
