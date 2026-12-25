package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.hardware.TorchMode

/**
 * Lightweight SharedPreferences-backed state shared between EmergencyGlanceWidget and
 * EmergencyFlashlightService so widget taps reflect live strobe / SOS status without blocking
 * BroadcastReceiver execution on Room initialization.
 */
object EmergencyWidgetState {
    private const val PREFS_NAME = "emergency_widget_prefs"
    private const val KEY_TORCH_MODE = "active_torch_mode"

    fun getTorchMode(context: Context): TorchMode {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TORCH_MODE, TorchMode.OFF.name)
        return runCatching { TorchMode.valueOf(raw ?: TorchMode.OFF.name) }
            .getOrDefault(TorchMode.OFF)
    }

    fun setTorchMode(context: Context, mode: TorchMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TORCH_MODE, mode.name)
            .apply()
    }

    fun nextModeOnToggle(current: TorchMode, requested: TorchMode): TorchMode =
        if (current == requested) TorchMode.OFF else requested

    suspend fun refreshAllWidgets(context: Context) {
        runCatching {
            EmergencyGlanceWidget().updateAll(context.applicationContext)
        }
    }
}
