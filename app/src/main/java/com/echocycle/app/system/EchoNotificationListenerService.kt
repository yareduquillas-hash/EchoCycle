package com.echocycle.app.system

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.echocycle.app.model.ChannelType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class EchoNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pendingRotateJob: Job? = null

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.isOngoing) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val isOwnTestNotification = sbn.packageName == packageName &&
            notification.channelId == SystemToneApplier.TEST_CHANNEL_ID
        if (sbn.packageName == packageName && !isOwnTestNotification) return

        // Inspect Android's ranking to skip silent/muted notifications or channels.
        val ranking = Ranking()
        val hasRanking = currentRanking?.getRanking(sbn.key, ranking) == true
        if (hasRanking) {
            if (ranking.importance < NotificationManager.IMPORTANCE_DEFAULT) return
            if (ranking.channel != null && ranking.channel.sound == null) return
        }

        // Wait briefly so Android begins playing the current notification tone
        // before swapping the system default for the NEXT notification.
        if (pendingRotateJob?.isActive == true) return
        pendingRotateJob = scope.launch {
            delay(650L)
            RotationCoordinator.rotateAfterEvent(
                context = applicationContext,
                channelType = ChannelType.NOTIFICATION,
                triggerSource = if (isOwnTestNotification) "Prueba" else "Notificación"
            )
        }
    }

    override fun onDestroy() {
        pendingRotateJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
