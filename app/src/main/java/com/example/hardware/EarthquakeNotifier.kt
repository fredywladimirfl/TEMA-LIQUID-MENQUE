package com.example.hardware

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.EarthquakeEvent
import com.example.model.FireRiskLevel
import com.example.model.WeatherSnapshot
import java.util.Locale
import kotlin.math.roundToInt

class EarthquakeNotifier(context: Context) {
    private val appContext = context.applicationContext

    init {
        ensureChannels()
    }

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun notifyIfSignificant(event: EarthquakeEvent): Boolean {
        if (!isSignificantEarthquake(event) || !hasNotificationPermission()) return false

        ensureChannels()

        val magStr = String.format(Locale.US, "%.1f", event.magnitude)
        val distancePart = event.distanceKm?.let { " · a ${it.roundToInt()} km" }.orEmpty()
        val depthPart = "${event.depthKm.roundToInt()} km prof."

        val notification = NotificationCompat.Builder(appContext, CHANNEL_SEISMIC_ID)
            .setSmallIcon(R.drawable.ic_alert_notification)
            .setContentTitle("Alerta sísmica M $magStr$distancePart")
            .setContentText("${event.place} ($depthPart)")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "${event.place} · Profundidad: $depthPart. Toca para ver ubicación, contactos SOS y reportes.",
                ),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent(event.id.hashCode(), TAB_EMERGENCY))
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(event.id.hashCode(), notification)
            true
        }.getOrDefault(false)
    }

    fun sendTestSeismicNotification(): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()

        val notification = NotificationCompat.Builder(appContext, CHANNEL_SEISMIC_ID)
            .setSmallIcon(R.drawable.ic_alert_notification)
            .setContentTitle("Prueba de alerta temprana")
            .setContentText("El monitoreo sísmico en segundo plano (WorkManager) está activo y listo.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent(NOTIFICATION_TEST_ID, TAB_EMERGENCY))
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_TEST_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun notifyWeatherRiskIfSignificant(
        snapshot: WeatherSnapshot,
        risk: FireRiskLevel,
    ): Boolean {
        val highWind = snapshot.windKmh >= WIND_ALERT_THRESHOLD_KMH
        val elevatedFire = risk == FireRiskLevel.ALTO || risk == FireRiskLevel.EXTREMO
        if ((!highWind && !elevatedFire) || !hasNotificationPermission()) return false

        ensureChannels()

        val title = when {
            risk == FireRiskLevel.EXTREMO -> "Riesgo EXTREMO de incendio · ${snapshot.locationName}"
            risk == FireRiskLevel.ALTO -> "Riesgo ALTO de incendio · ${snapshot.locationName}"
            else -> "Alerta de viento fuerte · ${snapshot.locationName}"
        }
        val text = "Viento ${snapshot.windKmh} km/h · Humedad ${snapshot.humidityPct}% · Temp ${snapshot.tempC}°C (regla 30-30-30)."

        val notification = NotificationCompat.Builder(appContext, CHANNEL_WIND_ID)
            .setSmallIcon(R.drawable.ic_alert_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent(NOTIFICATION_WIND_ID, TAB_HOME))
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_WIND_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun notifyZelloUrgentAlert(
        channel: String,
        sender: String,
        message: String,
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()

        val title = "Alerta Zello · ${channel.ifBlank { "Canal" }}"
        val content = "${sender.ifBlank { "Despacho" }}: $message"
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ZELLO_ID)
            .setSmallIcon(R.drawable.ic_alert_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(createOpenAppIntent(System.currentTimeMillis().toInt(), TAB_LOG))
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ZELLO_ID, notification)
            true
        }.getOrDefault(false)
    }

    private fun createOpenAppIntent(requestCode: Int, targetTab: String): PendingIntent {
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, targetTab)
        }
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_SEISMIC_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_SEISMIC_ID,
                        "Alertas sísmicas",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Notificaciones automáticas ante sismos fuertes o cercanos en Chile."
                    },
                )
            }
            if (manager.getNotificationChannel(CHANNEL_WIND_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_WIND_ID,
                        "Alertas de viento y riesgo forestal",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Avisos automáticos cuando el viento supera 30 km/h o hay riesgo 30-30-30 alto/extremo."
                    },
                )
            }
            if (manager.getNotificationChannel(CHANNEL_ZELLO_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ZELLO_ID,
                        "Alertas de despacho Zello",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Alertas urgentes detectadas desde Zello app o Zello Work."
                    },
                )
            }
        }
    }

    companion object {
        const val WIND_ALERT_THRESHOLD_KMH = 30
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_EMERGENCY = "emergency"
        const val TAB_HOME = "home"
        const val TAB_LOG = "log"
        private const val CHANNEL_SEISMIC_ID = "seismic_alerts"
        private const val CHANNEL_WIND_ID = "wind_fire_alerts"
        private const val CHANNEL_ZELLO_ID = "zello_alerts"
        private const val NOTIFICATION_WIND_ID = 13202
        private const val NOTIFICATION_TEST_ID = 13203
        private const val NOTIFICATION_ZELLO_ID = 13204

        fun isSignificantEarthquake(event: EarthquakeEvent): Boolean =
            event.magnitude >= 4.5 ||
                (event.magnitude >= 3.8 && (event.distanceKm ?: Double.MAX_VALUE) <= 150.0)
    }
}
