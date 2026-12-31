package com.nuvio.app.features.notifications

import java.awt.SystemTray
import java.awt.TrayIcon
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext

internal actual object EpisodeReleaseNotificationPlatform {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)
    private var scheduled: Job? = null

    private fun trayIcon(): TrayIcon? =
        if (SystemTray.isSupported()) SystemTray.getSystemTray().trayIcons.firstOrNull() else null

    actual suspend fun notificationsAuthorized(): Boolean = withContext(Dispatchers.Swing) { trayIcon() != null }
    actual suspend fun requestAuthorization(): Boolean = notificationsAuthorized()

    actual suspend fun scheduleEpisodeReleaseNotifications(
        requests: List<EpisodeReleaseNotificationRequest>,
    ) {
        withContext(Dispatchers.Swing) {
            scheduled?.cancel()
            scheduled = scope.launch {
                val byDate = requests.groupBy { it.releaseDateIso }.toSortedMap()
                for ((day, releases) in byDate) {
                    val date = runCatching { LocalDate.parse(day) }.getOrNull() ?: continue
                    val at = date.atTime(EpisodeReleaseNotificationHour, EpisodeReleaseNotificationMinute)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val remaining = at - System.currentTimeMillis()
                    if (remaining <= 0L) continue
                    delay(remaining)
                    releases.forEach { showTestNotification(it) }
                }
            }
        }
    }

    actual suspend fun clearScheduledEpisodeReleaseNotifications() {
        withContext(Dispatchers.Swing) {
            scheduled?.cancel()
            scheduled = null
        }
    }

    actual suspend fun showTestNotification(request: EpisodeReleaseNotificationRequest) {
        withContext(Dispatchers.Swing) {
            trayIcon()?.displayMessage(request.notificationTitle, request.notificationBody, TrayIcon.MessageType.INFO)
        }
    }
}
