package com.example.hardware

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.EmergencyRepository
import com.example.data.local.AppDatabase
import com.example.data.remote.NetworkModule
import com.example.util.ZelloHelpers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Listens exclusively to notifications posted by Zello (com.loudtalks), filters them
 * against the user's local keywords, persists matches in Room zello_alerts, and elevates
 * urgent emergency dispatches into a high-priority local notification.
 */
class ZelloNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBar = sbn ?: return
        if (statusBar.packageName != ZelloHelpers.ZELLO_PACKAGE) return
        if (statusBar.isOngoing) return

        val extras = statusBar.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val regularText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val message = bigText.ifEmpty { regularText }
        if (title.isEmpty() && message.isEmpty()) return

        val combined = "$title $subText $message"
        serviceScope.launch {
            val db = AppDatabase.getInstance(applicationContext)
            val repository = EmergencyRepository(
                dao = db.emergencyDao(),
                openMeteoApi = NetworkModule.openMeteoApi,
                usgsApi = NetworkModule.usgsApi,
            )
            val filterCsv = repository.getZelloFilterKeywordsOnce()
            if (!ZelloHelpers.matchesKeywordFilter(combined, filterCsv)) return@launch

            val isUrgent = ZelloHelpers.isUrgentDispatchText(combined)
            val channel = subText.ifEmpty { "Zello App" }
            val sender = title.ifEmpty { "Canal Zello" }
            val body = message.ifEmpty { title }

            repository.recordZelloAlert(
                source = "APP_NOTIF",
                channel = channel,
                sender = sender,
                message = body,
                isUrgent = isUrgent,
            )

            if (isUrgent) {
                EarthquakeNotifier(applicationContext).notifyZelloUrgentAlert(
                    channel = channel,
                    sender = sender,
                    message = body,
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
