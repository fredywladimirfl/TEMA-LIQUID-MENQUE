package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.hardware.ZelloNotificationListenerService
import java.util.Locale

object ZelloHelpers {
    const val ZELLO_PACKAGE = "com.loudtalks"
    private const val ACTION_PTT_DOWN = "com.zello.ptt.down"
    private const val ACTION_PTT_UP = "com.zello.ptt.up"
    private const val EXTRA_STAY_HIDDEN = "com.zello.stayHidden"

    private val URGENT_KEYWORDS = listOf(
        "10-0", "10-1", "10-2", "10-3", "10-4", "10-12", "10-13",
        "emergencia", "alarma", "incendio", "fuego", "rescate", "sos", "urgente", "sismo",
    )

    fun isZelloInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getLaunchIntentForPackage(ZELLO_PACKAGE) != null
    }.getOrDefault(false)

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        val expected = ComponentName(context, ZelloNotificationListenerService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) || it.contains(ZelloNotificationListenerService::class.java.name) }
    }

    fun openNotificationListenerSettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    fun openZelloApp(context: Context): Boolean {
        val launch = runCatching {
            context.packageManager.getLaunchIntentForPackage(ZELLO_PACKAGE)
        }.getOrNull()
        if (launch != null) {
            return runCatching {
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
        // Fallback to Play Store listing if Zello is not installed
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$ZELLO_PACKAGE"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false) || IntentHelpers.openUrl(
            context,
            "https://play.google.com/store/apps/details?id=$ZELLO_PACKAGE",
        )
    }

    fun sendPttDown(context: Context) {
        sendPttBroadcast(context, ACTION_PTT_DOWN)
    }

    fun sendPttUp(context: Context) {
        sendPttBroadcast(context, ACTION_PTT_UP)
    }

    private fun sendPttBroadcast(context: Context, action: String) {
        runCatching {
            val intent = Intent(action).apply {
                setPackage(ZELLO_PACKAGE)
                putExtra(EXTRA_STAY_HIDDEN, true)
            }
            context.sendBroadcast(intent)
        }
    }

    fun shareTextToZello(context: Context, text: String): Boolean {
        val direct = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage(ZELLO_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(direct)
            true
        }.getOrDefault(false) || IntentHelpers.shareText(context, "Compartir en Zello", text)
    }

    fun matchesKeywordFilter(fullText: String, filterCsv: String): Boolean {
        val tokens = filterCsv
            .split(',', ';')
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val haystack = fullText.lowercase(Locale.ROOT)
        return tokens.any { haystack.contains(it) }
    }

    fun isUrgentDispatchText(fullText: String): Boolean {
        val haystack = fullText.lowercase(Locale.ROOT)
        return URGENT_KEYWORDS.any { haystack.contains(it) }
    }
}
