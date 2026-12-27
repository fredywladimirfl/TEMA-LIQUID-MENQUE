package com.example.hardware

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.EmergencyRepository
import com.example.data.local.AppDatabase
import com.example.data.remote.NetworkModule
import com.example.model.CHILE_CITIES
import com.example.model.computeFireRisk
import com.example.model.haversineKm
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Periodic background worker that monitors USGS Chile earthquakes and Open-Meteo wind / 30-30-30
 * conditions every 15 minutes when connectivity is available, firing local early-warning
 * notifications without keeping the UI or GPS active.
 */
class AlertMonitorWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val repository = EmergencyRepository(
            dao = db.emergencyDao(),
            openMeteoApi = NetworkModule.openMeteoApi,
            usgsApi = NetworkModule.usgsApi,
        )
        val notifier = EarthquakeNotifier(applicationContext)

        val quakeEnabled = repository.isQuakeAlertsEnabledOnce()
        val windEnabled = repository.isWindAlertsEnabledOnce()
        val now = System.currentTimeMillis()
        if (!quakeEnabled && !windEnabled) {
            repository.saveBgCheckResult(now, "Alertas pausadas")
            return Result.success()
        }

        val savedGps = repository.getLastSavedGpsOnce()
        val cityId = repository.getActiveCityId()
        val activeCity = CHILE_CITIES.firstOrNull { it.id == cityId } ?: CHILE_CITIES.first()

        val refLat = if (cityId == "gps" && savedGps != null) savedGps.latitude else activeCity.latitude
        val refLng = if (cityId == "gps" && savedGps != null) savedGps.longitude else activeCity.longitude
        val refLabel = if (cityId == "gps" && savedGps != null) "tu ubicación GPS" else activeCity.name
        val cacheKey = if (cityId == "gps" && savedGps != null) "gps" else activeCity.id

        var hadTransientFailure = false
        val summaryParts = mutableListOf<String>()

        if (quakeEnabled) {
            runCatching {
                val events = repository.fetchChileEarthquakes().map { ev ->
                    val dist = if (ev.latitude != null && ev.longitude != null) {
                        haversineKm(refLat, refLng, ev.latitude, ev.longitude)
                    } else {
                        null
                    }
                    ev.copy(distanceKm = dist)
                }
                val alreadyNotified = repository.getNotifiedQuakeIds()
                val recentCutoff = now - RECENT_QUAKE_WINDOW_MS
                val candidate = events
                    .filter { it.timeMillis >= recentCutoff && it.id !in alreadyNotified && EarthquakeNotifier.isSignificantEarthquake(it) }
                    .maxByOrNull { it.magnitude }

                if (candidate != null && notifier.notifyIfSignificant(candidate)) {
                    repository.markQuakeNotified(candidate.id)
                    val magStr = String.format(Locale.US, "%.1f", candidate.magnitude)
                    summaryParts.add("Alerta enviada: M $magStr")
                } else {
                    summaryParts.add("${events.size} sismos revisados")
                }
                com.example.widget.SeismicSosGlanceWidget.refreshAllWidgets(applicationContext)
            }.onFailure {
                hadTransientFailure = true
                summaryParts.add("Sin respuesta USGS")
            }
        }

        if (windEnabled) {
            runCatching {
                val weather = repository.fetchWeather(
                    cacheKey = cacheKey,
                    locationName = refLabel,
                    latitude = refLat,
                    longitude = refLng,
                )
                val risk = computeFireRisk(weather)
                val alertKey = "${weather.locationName}_${risk.name}_${weather.windKmh >= EarthquakeNotifier.WIND_ALERT_THRESHOLD_KMH}"
                val elapsed = now - repository.getLastWindAlertAt()
                val lastKey = repository.getLastWindAlertLevel()
                val cooldownPassed = elapsed >= WIND_ALERT_COOLDOWN_MS || lastKey != alertKey
                if (cooldownPassed && notifier.notifyWeatherRiskIfSignificant(weather, risk)) {
                    repository.setLastWindAlert(alertKey, now)
                    summaryParts.add("Aviso viento/30-30-30")
                } else {
                    summaryParts.add("Viento ${weather.windKmh} km/h")
                }
            }.onFailure {
                hadTransientFailure = true
                summaryParts.add("Sin respuesta clima")
            }
        }

        val status = summaryParts.joinToString(" · ").ifEmpty { "Revisión completada" }
        repository.saveBgCheckResult(now, status)

        return if (hadTransientFailure && runAttemptCount < 2) Result.retry() else Result.success()
    }

    companion object {
        private const val RECENT_QUAKE_WINDOW_MS = 6 * 60 * 60 * 1000L
        private const val WIND_ALERT_COOLDOWN_MS = 2 * 60 * 60 * 1000L
    }
}

object AlertScheduler {
    private const val PERIODIC_WORK_NAME = "liquid_emergencias_alert_monitor"
    private const val IMMEDIATE_WORK_NAME = "liquid_emergencias_alert_check_now"

    fun syncSchedule(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<AlertMonitorWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<AlertMonitorWorker>()
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
