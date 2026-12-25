package com.example.widget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.hardware.EarthquakeNotifier
import com.example.hardware.FlashlightController
import com.example.hardware.TorchMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service driving the rear camera LED strobe / SOS Morse beacon when started from
 * the home screen widget, keeping the emergency light running even when the app is closed or
 * the screen locks, with a persistent notification and one-tap stop control.
 */
class EmergencyFlashlightService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var patternJob: Job? = null
    private var cameraManager: CameraManager? = null
    private var rearTorchCameraId: String? = null

    override fun onCreate() {
        super.onCreate()
        cameraManager = getSystemService(CameraManager::class.java)
        rearTorchCameraId = findRearTorchCameraId()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_STOP
        if (action == ACTION_STOP) {
            stopBeaconAndSelf()
            return START_NOT_STICKY
        }

        val targetMode = when (action) {
            ACTION_START_BLINK -> TorchMode.BLINK
            ACTION_START_SOS -> TorchMode.SOS_MORSE
            else -> {
                stopBeaconAndSelf()
                return START_NOT_STICKY
            }
        }

        if (rearTorchCameraId == null) {
            EmergencyWidgetState.setTorchMode(this, TorchMode.OFF)
            serviceScope.launch { EmergencyWidgetState.refreshAllWidgets(this@EmergencyFlashlightService) }
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat(buildNotification(targetMode))
        startPattern(targetMode)
        return START_STICKY
    }

    private fun startPattern(mode: TorchMode) {
        patternJob?.cancel()
        EmergencyWidgetState.setTorchMode(this, mode)
        serviceScope.launch { EmergencyWidgetState.refreshAllWidgets(this@EmergencyFlashlightService) }

        patternJob = serviceScope.launch {
            if (mode == TorchMode.BLINK) {
                var lit = true
                val halfPeriod = FlashlightController.blinkHalfPeriodMs(WIDGET_STROBE_HZ)
                while (isActive) {
                    setTorch(lit)
                    delay(halfPeriod)
                    lit = !lit
                }
            } else {
                val sequence = FlashlightController.buildSosMorseSequence()
                while (isActive) {
                    for (step in sequence) {
                        if (!isActive) break
                        setTorch(step.lit)
                        delay(step.durationMs)
                    }
                }
            }
            setTorch(false)
        }
    }

    private fun stopBeaconAndSelf() {
        patternJob?.cancel()
        patternJob = null
        setTorch(false)
        EmergencyWidgetState.setTorchMode(this, TorchMode.OFF)
        serviceScope.launch { EmergencyWidgetState.refreshAllWidgets(this@EmergencyFlashlightService) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun setTorch(enabled: Boolean) {
        val camId = rearTorchCameraId ?: return
        runCatching { cameraManager?.setTorchMode(camId, enabled) }
    }

    private fun findRearTorchCameraId(): String? = runCatching {
        cameraManager?.cameraIdList?.firstOrNull { id ->
            val chars = cameraManager?.getCameraCharacteristics(id) ?: return@firstOrNull false
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && (lensFacing == CameraCharacteristics.LENS_FACING_BACK || lensFacing == null)
        }
    }.getOrNull()

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Baliza y linterna de emergencia",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Indica cuando la linterna estroboscópica o SOS Morse está activa desde el widget."
                    setSound(null, null)
                    enableVibration(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(mode: TorchMode): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EarthquakeNotifier.EXTRA_OPEN_TAB, EarthquakeNotifier.TAB_EMERGENCY)
        }
        val openPending = PendingIntent.getActivity(
            this,
            301,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, EmergencyFlashlightService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            302,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (mode == TorchMode.SOS_MORSE) {
            "SOS Morse activo en flash"
        } else {
            "Linterna estroboscópica activa"
        }
        val text = if (mode == TorchMode.SOS_MORSE) {
            "Transmitiendo · · ·  — — —  · · · en segundo plano."
        } else {
            "Baliza de emergencia (${WIDGET_STROBE_HZ.toInt()} Hz) encendida."
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alert_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "Detener", stopPending)
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        patternJob?.cancel()
        patternJob = null
        setTorch(false)
        EmergencyWidgetState.setTorchMode(this, TorchMode.OFF)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "emergency_beacon_channel"
        private const val NOTIFICATION_ID = 4102
        const val WIDGET_STROBE_HZ = 3.0f

        const val ACTION_START_BLINK = "com.example.widget.ACTION_START_BLINK"
        const val ACTION_START_SOS = "com.example.widget.ACTION_START_SOS"
        const val ACTION_STOP = "com.example.widget.ACTION_STOP"

        fun startOrToggle(context: Context, requested: TorchMode) {
            val current = EmergencyWidgetState.getTorchMode(context)
            val next = EmergencyWidgetState.nextModeOnToggle(current, requested)
            if (next == TorchMode.OFF) {
                stop(context)
            } else {
                val intent = Intent(context, EmergencyFlashlightService::class.java).apply {
                    action = if (next == TorchMode.SOS_MORSE) ACTION_START_SOS else ACTION_START_BLINK
                }
                runCatching {
                    ContextCompat.startForegroundService(context, intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, EmergencyFlashlightService::class.java))
            }
            EmergencyWidgetState.setTorchMode(context, TorchMode.OFF)
        }
    }
}
