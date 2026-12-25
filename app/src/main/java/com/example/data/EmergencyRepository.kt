package com.example.data

import com.example.data.local.AppPreferenceEntity
import com.example.data.local.CachedEarthquakeEntity
import com.example.data.local.CachedWeatherEntity
import com.example.data.local.EmergencyDao
import com.example.data.local.FireStationStatusEntity
import com.example.data.local.QuickNoteEntity
import com.example.data.local.RadioCodeLogEntity
import com.example.data.local.SosContactEntity
import com.example.data.local.ZelloAlertEntity
import com.example.data.remote.OpenMeteoApi
import com.example.data.remote.UsgsEarthquakeApi
import com.example.model.AppThemeMode
import com.example.model.EarthquakeEvent
import com.example.model.EmergencyContact
import com.example.model.FIRE_STATIONS
import com.example.model.HourlyForecast
import com.example.model.LocationFix
import com.example.model.StationStatus
import com.example.model.WeatherSnapshot
import com.example.model.weatherCodeToSpanish
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class EmergencyRepository(
    private val dao: EmergencyDao,
    private val openMeteoApi: OpenMeteoApi,
    private val usgsApi: UsgsEarthquakeApi,
) {
    private val weatherAdapter = NetworkModule.moshi
        .adapter(WeatherSnapshot::class.java)

    val quickNoteText: Flow<String> = dao.observeNote().map { it?.content.orEmpty() }

    val stationStatuses: Flow<Map<String, StationStatus>> = dao.observeStationStatuses().map { rows ->
        val mapped = rows.associate { it.stationId to StationStatus.fromStored(it.status) }
        FIRE_STATIONS.associate { station ->
            station.id to (mapped[station.id] ?: StationStatus.OPERATIVO)
        }
    }

    val radioLogs: Flow<List<RadioCodeLogEntity>> = dao.observeRadioLogs()

    val zelloAlerts: Flow<List<ZelloAlertEntity>> = dao.observeZelloAlerts()

    val sosContacts: Flow<List<EmergencyContact>> = dao.observeSosContacts().map { rows ->
        rows.map { row ->
            EmergencyContact(
                id = row.id,
                name = row.name,
                phone = row.phone,
                isPrimary = row.isPrimary,
            )
        }
    }

    val quakeAlertsEnabled: Flow<Boolean> = dao.observePreferences().map { rows ->
        val raw = rows.firstOrNull { it.key == KEY_QUAKE_ALERTS }?.value
        raw?.toBooleanStrictOrNull() ?: true
    }

    val windAlertsEnabled: Flow<Boolean> = dao.observePreferences().map { rows ->
        val raw = rows.firstOrNull { it.key == KEY_WIND_ALERTS }?.value
        raw?.toBooleanStrictOrNull() ?: true
    }

    val themeMode: Flow<AppThemeMode> = dao.observePreferences().map { rows ->
        AppThemeMode.fromStored(rows.firstOrNull { it.key == KEY_THEME_MODE }?.value)
    }

    val lastBgCheckInfo: Flow<Pair<Long, String>> = dao.observePreferences().map { rows ->
        val map = rows.associate { it.key to it.value }
        val ts = map[KEY_LAST_BG_CHECK_AT]?.toLongOrNull() ?: 0L
        val status = map[KEY_LAST_BG_CHECK_STATUS].orEmpty()
        ts to status
    }

    val zelloFilterKeywords: Flow<String> = dao.observePreferences().map { rows ->
        rows.firstOrNull { it.key == KEY_ZELLO_FILTER }?.value.orEmpty()
    }

    val zelloWorkConfig: Flow<Triple<String, String, String>> = dao.observePreferences().map { rows ->
        val map = rows.associate { it.key to it.value }
        Triple(
            map[KEY_ZELLO_WORK_NETWORK].orEmpty(),
            map[KEY_ZELLO_WORK_CHANNEL].orEmpty(),
            map[KEY_ZELLO_WORK_USERNAME].orEmpty(),
        )
    }

    val lastSavedGps: Flow<LocationFix?> = dao.observePreferences().map { rows ->
        val map = rows.associate { it.key to it.value }
        val lat = map[KEY_LAST_LAT]?.toDoubleOrNull()
        val lng = map[KEY_LAST_LNG]?.toDoubleOrNull()
        val acc = map[KEY_LAST_ACC]?.toFloatOrNull() ?: 50f
        val time = map[KEY_LAST_TIME]?.toLongOrNull() ?: 0L
        if (lat != null && lng != null) {
            LocationFix(lat, lng, acc, time, isLastKnownCache = true)
        } else {
            null
        }
    }

    suspend fun ensureDefaultStations() {
        val now = System.currentTimeMillis()
        dao.insertInitialStations(
            FIRE_STATIONS.map {
                FireStationStatusEntity(
                    stationId = it.id,
                    status = StationStatus.OPERATIVO.name,
                    updatedAtMillis = now,
                )
            },
        )
    }

    suspend fun saveQuickNote(content: String) {
        dao.upsertNote(
            QuickNoteEntity(
                id = QuickNoteEntity.SINGLETON_NOTE_ID,
                content = content.take(4000),
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setStationStatus(stationId: String, status: StationStatus) {
        dao.upsertStationStatus(
            FireStationStatusEntity(
                stationId = stationId,
                status = status.name,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun addRadioLog(code: String, description: String, address: String) {
        dao.insertRadioLog(
            RadioCodeLogEntity(
                code = code,
                description = description.trim().take(300),
                address = address.trim().take(300),
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteRadioLog(id: Long) {
        dao.deleteRadioLogById(id)
    }

    suspend fun recordZelloAlert(
        source: String,
        channel: String,
        sender: String,
        message: String,
        isUrgent: Boolean,
    ) {
        dao.insertZelloAlert(
            ZelloAlertEntity(
                source = source.take(24),
                channel = channel.trim().take(80),
                sender = sender.trim().take(80),
                message = message.trim().take(600),
                isUrgent = isUrgent,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clearZelloAlerts() {
        dao.clearZelloAlerts()
    }

    suspend fun getZelloFilterKeywordsOnce(): String =
        dao.getPreference(KEY_ZELLO_FILTER).orEmpty()

    suspend fun setZelloFilterKeywords(csv: String) {
        dao.setPreference(AppPreferenceEntity(KEY_ZELLO_FILTER, csv.trim().take(300)))
    }

    suspend fun saveZelloWorkConfig(network: String, channel: String, username: String) {
        dao.setPreference(AppPreferenceEntity(KEY_ZELLO_WORK_NETWORK, network.trim().take(160)))
        dao.setPreference(AppPreferenceEntity(KEY_ZELLO_WORK_CHANNEL, channel.trim().take(120)))
        dao.setPreference(AppPreferenceEntity(KEY_ZELLO_WORK_USERNAME, username.trim().take(120)))
    }

    suspend fun migrateLegacySosContactIfNeeded() {
        if (dao.countSosContacts() > 0) return
        val legacyPhone = dao.getPreference(KEY_CONTACT_PHONE).orEmpty().trim()
        val legacyName = dao.getPreference(KEY_CONTACT_NAME).orEmpty().trim()
        if (legacyPhone.filter { it.isDigit() }.length >= 7) {
            dao.insertSosContact(
                SosContactEntity(
                    name = legacyName.ifEmpty { "Contacto principal" }.take(60),
                    phone = legacyPhone.take(24),
                    isPrimary = true,
                    createdAtMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun addSosContact(name: String, phone: String): Boolean {
        val cleanPhone = phone.trim().take(24)
        if (cleanPhone.filter { it.isDigit() }.length < 7) return false
        val cleanName = name.trim().ifEmpty { "Contacto SOS" }.take(60)
        val existingCount = dao.countSosContacts()
        dao.insertSosContact(
            SosContactEntity(
                name = cleanName,
                phone = cleanPhone,
                isPrimary = existingCount == 0,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
        return true
    }

    suspend fun removeSosContact(id: Long) {
        val before = dao.getSosContactsOnce()
        val removed = before.firstOrNull { it.id == id }
        dao.deleteSosContactById(id)
        if (removed?.isPrimary == true) {
            val next = dao.getSosContactsOnce().firstOrNull()
            if (next != null) {
                dao.setPrimarySosContact(next.id)
            }
        }
    }

    suspend fun setPrimarySosContact(id: Long) {
        dao.setPrimarySosContact(id)
    }

    suspend fun setQuakeAlertsEnabled(enabled: Boolean) {
        dao.setPreference(AppPreferenceEntity(KEY_QUAKE_ALERTS, enabled.toString()))
    }

    suspend fun isQuakeAlertsEnabledOnce(): Boolean =
        dao.getPreference(KEY_QUAKE_ALERTS)?.toBooleanStrictOrNull() ?: true

    suspend fun setWindAlertsEnabled(enabled: Boolean) {
        dao.setPreference(AppPreferenceEntity(KEY_WIND_ALERTS, enabled.toString()))
    }

    suspend fun isWindAlertsEnabledOnce(): Boolean =
        dao.getPreference(KEY_WIND_ALERTS)?.toBooleanStrictOrNull() ?: true

    suspend fun setThemeMode(mode: AppThemeMode) {
        dao.setPreference(AppPreferenceEntity(KEY_THEME_MODE, mode.name))
    }

    suspend fun getActiveCityId(): String =
        dao.getPreference(KEY_ACTIVE_CITY_ID).takeUnless { it.isNullOrBlank() } ?: "tome"

    suspend fun setActiveCityId(cityId: String) {
        dao.setPreference(AppPreferenceEntity(KEY_ACTIVE_CITY_ID, cityId))
    }

    suspend fun getNotifiedQuakeIds(): Set<String> {
        val raw = dao.getPreference(KEY_NOTIFIED_QUAKE_IDS).orEmpty()
        val legacy = dao.getPreference(KEY_LAST_NOTIFIED_QUAKE)
        return buildSet {
            raw.split(',').filter { it.isNotBlank() }.forEach { add(it) }
            if (!legacy.isNullOrBlank()) add(legacy)
        }
    }

    suspend fun markQuakeNotified(id: String) {
        val updated = (getNotifiedQuakeIds() + id).toList().takeLast(20)
        dao.setPreference(AppPreferenceEntity(KEY_NOTIFIED_QUAKE_IDS, updated.joinToString(",")))
        dao.setPreference(AppPreferenceEntity(KEY_LAST_NOTIFIED_QUAKE, id))
    }

    suspend fun getLastNotifiedQuakeId(): String? = dao.getPreference(KEY_LAST_NOTIFIED_QUAKE)

    suspend fun setLastNotifiedQuakeId(id: String) {
        markQuakeNotified(id)
    }

    suspend fun saveBgCheckResult(timestampMillis: Long, status: String) {
        dao.setPreference(AppPreferenceEntity(KEY_LAST_BG_CHECK_AT, timestampMillis.toString()))
        dao.setPreference(AppPreferenceEntity(KEY_LAST_BG_CHECK_STATUS, status.take(120)))
    }

    suspend fun getLastWindAlertAt(): Long =
        dao.getPreference(KEY_LAST_WIND_ALERT_AT)?.toLongOrNull() ?: 0L

    suspend fun getLastWindAlertLevel(): String? = dao.getPreference(KEY_LAST_WIND_ALERT_LEVEL)

    suspend fun setLastWindAlert(levelKey: String, timestampMillis: Long) {
        dao.setPreference(AppPreferenceEntity(KEY_LAST_WIND_ALERT_LEVEL, levelKey))
        dao.setPreference(AppPreferenceEntity(KEY_LAST_WIND_ALERT_AT, timestampMillis.toString()))
    }

    suspend fun getLastSavedGpsOnce(): LocationFix? {
        val lat = dao.getPreference(KEY_LAST_LAT)?.toDoubleOrNull() ?: return null
        val lng = dao.getPreference(KEY_LAST_LNG)?.toDoubleOrNull() ?: return null
        val acc = dao.getPreference(KEY_LAST_ACC)?.toFloatOrNull() ?: 50f
        val time = dao.getPreference(KEY_LAST_TIME)?.toLongOrNull() ?: 0L
        return LocationFix(lat, lng, acc, time, isLastKnownCache = true)
    }

    suspend fun saveLastGps(fix: LocationFix) {
        dao.setPreference(AppPreferenceEntity(KEY_LAST_LAT, fix.latitude.toString()))
        dao.setPreference(AppPreferenceEntity(KEY_LAST_LNG, fix.longitude.toString()))
        dao.setPreference(AppPreferenceEntity(KEY_LAST_ACC, fix.accuracyMeters.toString()))
        dao.setPreference(AppPreferenceEntity(KEY_LAST_TIME, fix.timestampMillis.toString()))
    }

    suspend fun getCachedWeather(cacheKey: String): WeatherSnapshot? {
        val row = dao.getCachedWeather(cacheKey) ?: dao.getCachedWeather(KEY_LATEST_WEATHER) ?: return null
        return runCatching {
            weatherAdapter.fromJson(row.payloadJson)?.copy(isFromCache = true)
        }.getOrNull()
    }

    suspend fun fetchWeather(
        cacheKey: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
    ): WeatherSnapshot {
        val response = openMeteoApi.getForecast(latitude = latitude, longitude = longitude)
        val current = response.current ?: error("Respuesta meteorológica incompleta")
        val temp = (current.temperature ?: 0.0).roundToInt()
        val code = current.weatherCode ?: 0
        val maxTemp = (response.daily?.maxTemps?.firstOrNull() ?: current.temperature ?: 0.0).roundToInt()
        val minTemp = (response.daily?.minTemps?.firstOrNull() ?: current.temperature ?: 0.0).roundToInt()

        val hourlyList = buildHourlySlice(
            times = response.hourly?.time.orEmpty(),
            temps = response.hourly?.temperatures.orEmpty(),
            codes = response.hourly?.weatherCodes.orEmpty(),
            fallbackTemp = temp,
            fallbackCode = code,
        )

        val snapshot = WeatherSnapshot(
            locationName = locationName,
            tempC = temp,
            conditionLabel = weatherCodeToSpanish(code),
            weatherCode = code,
            windKmh = (current.windSpeed ?: 0.0).roundToInt(),
            humidityPct = current.humidity ?: 0,
            maxTempC = maxTemp,
            minTempC = minTemp,
            hourly = hourlyList,
            updatedAtMillis = System.currentTimeMillis(),
            isFromCache = false,
        )

        runCatching {
            val json = weatherAdapter.toJson(snapshot)
            dao.upsertCachedWeather(CachedWeatherEntity(cacheKey, json, snapshot.updatedAtMillis))
            dao.upsertCachedWeather(CachedWeatherEntity(KEY_LATEST_WEATHER, json, snapshot.updatedAtMillis))
        }

        return snapshot
    }

    suspend fun getCachedEarthquakes(): List<EarthquakeEvent> =
        dao.getCachedEarthquakes().map { row ->
            EarthquakeEvent(
                id = row.id,
                magnitude = row.magnitude,
                place = row.place,
                depthKm = row.depthKm,
                timeMillis = row.timeMillis,
                detailUrl = row.detailUrl,
                latitude = row.latitude,
                longitude = row.longitude,
                isFromCache = true,
            )
        }

    suspend fun fetchChileEarthquakes(): List<EarthquakeEvent> {
        val response = usgsApi.getRecentChileEarthquakes()
        val events = response.features.mapNotNull { feature ->
            val props = feature.properties ?: return@mapNotNull null
            val mag = props.mag ?: return@mapNotNull null
            val time = props.time ?: return@mapNotNull null
            val coords = feature.geometry?.coordinates.orEmpty()
            val lon = coords.getOrNull(0)
            val lat = coords.getOrNull(1)
            val depth = coords.getOrNull(2) ?: 0.0
            EarthquakeEvent(
                id = feature.id,
                magnitude = mag,
                place = props.place?.trim().takeUnless { it.isNullOrEmpty() } ?: "Chile",
                depthKm = depth.coerceAtLeast(0.0),
                timeMillis = time,
                detailUrl = props.url,
                latitude = lat,
                longitude = lon,
                isFromCache = false,
            )
        }

        if (events.isNotEmpty()) {
            runCatching {
                dao.replaceCachedEarthquakes(
                    events.map {
                        CachedEarthquakeEntity(
                            id = it.id,
                            magnitude = it.magnitude,
                            place = it.place,
                            depthKm = it.depthKm,
                            timeMillis = it.timeMillis,
                            detailUrl = it.detailUrl,
                            latitude = it.latitude,
                            longitude = it.longitude,
                        )
                    },
                )
            }
        }

        return events
    }

    private fun buildHourlySlice(
        times: List<String>,
        temps: List<Double>,
        codes: List<Int>,
        fallbackTemp: Int,
        fallbackCode: Int,
    ): List<HourlyForecast> {
        if (times.isEmpty() || temps.isEmpty()) return emptyList()
        val nowHourPrefix = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
            timeZone = com.example.util.TimeFormatters.chileTimeZone
        }.format(Date())
        val startIdx = times.indexOfFirst { it >= nowHourPrefix }.takeIf { it >= 0 } ?: 0
        return (0 until 6).mapNotNull { offset ->
            val idx = startIdx + offset
            if (idx >= times.size) return@mapNotNull null
            val hourPart = times[idx].substringAfter('T', "").take(5)
            val label = if (offset == 0) "Ahora" else hourPart.ifEmpty { "+${offset}h" }
            HourlyForecast(
                label = label,
                tempC = (temps.getOrNull(idx) ?: fallbackTemp.toDouble()).roundToInt(),
                weatherCode = codes.getOrNull(idx) ?: fallbackCode,
            )
        }
    }

    companion object {
        private const val KEY_LATEST_WEATHER = "__latest__"
        private const val KEY_CONTACT_NAME = "emergency_contact_name"
        private const val KEY_CONTACT_PHONE = "emergency_contact_phone"
        private const val KEY_QUAKE_ALERTS = "quake_alerts_enabled"
        private const val KEY_WIND_ALERTS = "wind_alerts_enabled"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_ACTIVE_CITY_ID = "active_city_id"
        private const val KEY_LAST_NOTIFIED_QUAKE = "last_notified_quake_id"
        private const val KEY_NOTIFIED_QUAKE_IDS = "notified_quake_ids"
        private const val KEY_LAST_BG_CHECK_AT = "last_bg_check_at"
        private const val KEY_LAST_BG_CHECK_STATUS = "last_bg_check_status"
        private const val KEY_LAST_WIND_ALERT_AT = "last_wind_alert_at"
        private const val KEY_LAST_WIND_ALERT_LEVEL = "last_wind_alert_level"
        private const val KEY_LAST_LAT = "last_gps_lat"
        private const val KEY_LAST_LNG = "last_gps_lng"
        private const val KEY_LAST_ACC = "last_gps_acc"
        private const val KEY_LAST_TIME = "last_gps_time"
        private const val KEY_ZELLO_FILTER = "zello_filter_keywords"
        private const val KEY_ZELLO_WORK_NETWORK = "zello_work_network"
        private const val KEY_ZELLO_WORK_CHANNEL = "zello_work_channel"
        private const val KEY_ZELLO_WORK_USERNAME = "zello_work_username"
    }
}
