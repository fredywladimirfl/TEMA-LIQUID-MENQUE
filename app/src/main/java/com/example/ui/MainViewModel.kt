package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.EmergencyRepository
import com.example.data.local.RadioCodeLogEntity
import com.example.data.local.ZelloAlertEntity
import com.example.hardware.AlertScheduler
import com.example.hardware.AmbientAudioEngine
import com.example.hardware.AudioPlayerState
import com.example.hardware.CompassSensorManager
import com.example.hardware.CompassState
import com.example.hardware.EarthquakeNotifier
import com.example.hardware.EmergencySirenEngine
import com.example.hardware.FlashlightController
import com.example.hardware.FlashlightState
import com.example.hardware.GpsState
import com.example.hardware.LiveLocationTracker
import com.example.hardware.NetworkMonitor
import com.example.hardware.SirenState
import com.example.hardware.ZelloWorkClient
import com.example.hardware.ZelloWorkState
import com.example.model.AppThemeMode
import com.example.model.CHILE_CITIES
import com.example.model.CityOption
import com.example.model.EarthquakeEvent
import com.example.model.EmergencyContact
import com.example.model.LoadState
import com.example.model.LocationFix
import com.example.model.StationStatus
import com.example.model.WeatherSnapshot
import com.example.model.computeFireRisk
import com.example.model.haversineKm
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(
    private val appContext: android.content.Context,
    private val repository: EmergencyRepository,
    private val compassManager: CompassSensorManager,
    private val locationTracker: LiveLocationTracker,
    private val audioEngine: AmbientAudioEngine,
    private val flashlightController: FlashlightController,
    private val sirenEngine: EmergencySirenEngine,
    private val networkMonitor: NetworkMonitor,
    private val earthquakeNotifier: EarthquakeNotifier,
    private val zelloWorkClient: ZelloWorkClient,
) : ViewModel() {

    val compassState: StateFlow<CompassState> = compassManager.state
    val gpsState: StateFlow<GpsState> = locationTracker.state
    val audioState: StateFlow<AudioPlayerState> = audioEngine.state
    val flashlightState: StateFlow<FlashlightState> = flashlightController.state
    val sirenState: StateFlow<SirenState> = sirenEngine.state
    val zelloWorkState: StateFlow<ZelloWorkState> = zelloWorkClient.state

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isCurrentlyOnline())

    val quickNote: StateFlow<String> = repository.quickNoteText
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val stationStatuses: StateFlow<Map<String, StationStatus>> = repository.stationStatuses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val radioLogs: StateFlow<List<RadioCodeLogEntity>> = repository.radioLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val zelloAlerts: StateFlow<List<ZelloAlertEntity>> = repository.zelloAlerts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val zelloFilterKeywords: StateFlow<String> = repository.zelloFilterKeywords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val zelloWorkConfig: StateFlow<Triple<String, String, String>> = repository.zelloWorkConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple("", "", ""))

    val sosContacts: StateFlow<List<EmergencyContact>> = repository.sosContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quakeAlertsEnabled: StateFlow<Boolean> = repository.quakeAlertsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val windAlertsEnabled: StateFlow<Boolean> = repository.windAlertsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val themeMode: StateFlow<AppThemeMode> = repository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppThemeMode.AUTO)

    val lastBgCheckInfo: StateFlow<Pair<Long, String>> = repository.lastBgCheckInfo
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L to "")

    val lastSavedGps: StateFlow<LocationFix?> = repository.lastSavedGps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val effectiveFix: StateFlow<LocationFix?> = combine(gpsState, lastSavedGps) { live, cached ->
        live.fix ?: cached
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedCityId = MutableStateFlow(CHILE_CITIES.first().id)
    val selectedCityId: StateFlow<String> = _selectedCityId.asStateFlow()

    private val _weatherState = MutableStateFlow<LoadState<WeatherSnapshot>>(LoadState.Loading)
    val weatherState: StateFlow<LoadState<WeatherSnapshot>> = _weatherState.asStateFlow()

    private val _quakeState = MutableStateFlow<LoadState<List<EarthquakeEvent>>>(LoadState.Loading)
    val quakeState: StateFlow<LoadState<List<EarthquakeEvent>>> = _quakeState.asStateFlow()

    private val _noteStatus = MutableStateFlow("Auto-guardado local activo.")
    val noteStatus: StateFlow<String> = _noteStatus.asStateFlow()

    private var lastWeatherCacheKey = CHILE_CITIES.first().id
    private var lastWeatherLat = CHILE_CITIES.first().latitude
    private var lastWeatherLng = CHILE_CITIES.first().longitude
    private var lastWeatherLabel = CHILE_CITIES.first().name
    private var lastWeatherFetchedAt = 0L
    private var gpsAutoStopJob: Job? = null
    private var previousOnlineState: Boolean? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultStations()
            repository.migrateLegacySosContactIfNeeded()
            val savedCityId = repository.getActiveCityId()
            val savedCity = CHILE_CITIES.firstOrNull { it.id == savedCityId }
            if (savedCity != null) {
                _selectedCityId.value = savedCity.id
                lastWeatherCacheKey = savedCity.id
                lastWeatherLabel = savedCity.name
                lastWeatherLat = savedCity.latitude
                lastWeatherLng = savedCity.longitude
            }
        }
        // Persist live GPS fixes automatically for offline SOS readiness
        viewModelScope.launch {
            gpsState.collectLatest { state ->
                val fix = state.fix
                if (fix != null && !fix.isLastKnownCache) {
                    repository.saveLastGps(fix)
                }
            }
        }
        // Keep compass magnetic declination updated with the best available location fix
        viewModelScope.launch {
            effectiveFix.collectLatest { fix ->
                compassManager.updateLocation(fix)
            }
        }
        // Re-sync automatically when network returns after an outage
        viewModelScope.launch {
            networkMonitor.isOnlineFlow
                .distinctUntilChanged()
                .collectLatest { online ->
                    val wasOffline = previousOnlineState == false
                    previousOnlineState = online
                    if (online && wasOffline) {
                        loadWeather(lastWeatherCacheKey, lastWeatherLabel, lastWeatherLat, lastWeatherLng)
                        refreshEarthquakes()
                    }
                }
        }
        startWeatherPolling()
        startQuakePolling()
    }

    fun hasLocationPermission(): Boolean = locationTracker.hasLocationPermission()

    fun hasFineLocationPermission(): Boolean = locationTracker.hasFineLocationPermission()

    fun isSystemLocationEnabled(): Boolean = locationTracker.isSystemLocationEnabled()

    suspend fun acquireFixForSos(timeoutMs: Long = 3500L): LocationFix? =
        locationTracker.awaitFixForSos(timeoutMs = timeoutMs, fallback = effectiveFix.value)

    fun hasNotificationPermission(): Boolean = earthquakeNotifier.hasNotificationPermission()

    fun referenceLocationLabel(): String =
        if (effectiveFix.value != null) "tu GPS" else lastWeatherLabel

    fun selectCity(city: CityOption) {
        _selectedCityId.value = city.id
        lastWeatherCacheKey = city.id
        lastWeatherLabel = city.name
        lastWeatherLat = city.latitude
        lastWeatherLng = city.longitude
        viewModelScope.launch { repository.setActiveCityId(city.id) }
        loadWeather(city.id, city.name, city.latitude, city.longitude)
        // Recompute distances on existing quakes immediately
        recomputeQuakeDistances()
    }

    fun refreshWeather() {
        loadWeather(lastWeatherCacheKey, lastWeatherLabel, lastWeatherLat, lastWeatherLng)
    }

    fun loadWeatherFromCurrentGps(): Boolean {
        val fix = effectiveFix.value ?: return false
        _selectedCityId.value = "gps"
        lastWeatherCacheKey = "gps"
        lastWeatherLabel = "Mi ubicación GPS"
        lastWeatherLat = fix.latitude
        lastWeatherLng = fix.longitude
        viewModelScope.launch { repository.setActiveCityId("gps") }
        loadWeather("gps", lastWeatherLabel, lastWeatherLat, lastWeatherLng)
        recomputeQuakeDistances()
        return true
    }

    private fun startWeatherPolling() {
        viewModelScope.launch {
            while (isActive) {
                loadWeather(lastWeatherCacheKey, lastWeatherLabel, lastWeatherLat, lastWeatherLng)
                delay(15 * 60 * 1000L)
            }
        }
    }

    private fun loadWeather(cacheKey: String, label: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            // Show cached forecast immediately while refreshing live
            if (_weatherState.value !is LoadState.Success) {
                val cached = repository.getCachedWeather(cacheKey)
                if (cached != null) {
                    _weatherState.value = LoadState.Success(cached)
                } else {
                    _weatherState.value = LoadState.Loading
                }
            }

            runCatching {
                repository.fetchWeather(cacheKey, label, lat, lng)
            }.onSuccess { snapshot ->
                lastWeatherFetchedAt = snapshot.updatedAtMillis
                _weatherState.value = LoadState.Success(snapshot)
                maybeNotifyWindRisk(snapshot)
            }.onFailure { err ->
                val cached = repository.getCachedWeather(cacheKey)
                if (cached != null) {
                    _weatherState.value = LoadState.Success(cached)
                } else {
                    _weatherState.value = LoadState.Error(
                        err.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "No se pudo consultar Open-Meteo. Revisa tu conexión.",
                    )
                }
            }
        }
    }

    fun refreshEarthquakes() {
        viewModelScope.launch {
            if (_quakeState.value !is LoadState.Success) {
                val cached = repository.getCachedEarthquakes()
                if (cached.isNotEmpty()) {
                    _quakeState.value = LoadState.Success(withDistances(cached))
                } else {
                    _quakeState.value = LoadState.Loading
                }
            }

            runCatching {
                repository.fetchChileEarthquakes()
            }.onSuccess { rawEvents ->
                val events = withDistances(rawEvents)
                _quakeState.value = LoadState.Success(events)
                maybeNotifyQuake(events.firstOrNull())
                com.example.widget.SeismicSosGlanceWidget.refreshAllWidgets(appContext)
            }.onFailure { err ->
                val cached = repository.getCachedEarthquakes()
                if (cached.isNotEmpty()) {
                    _quakeState.value = LoadState.Success(withDistances(cached))
                } else {
                    _quakeState.value = LoadState.Error(
                        err.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "No se pudo consultar el servicio sísmico de USGS.",
                    )
                }
            }
        }
    }

    private fun startQuakePolling() {
        viewModelScope.launch {
            while (isActive) {
                refreshEarthquakes()
                delay(5 * 60 * 1000L)
            }
        }
    }

    private fun withDistances(events: List<EarthquakeEvent>): List<EarthquakeEvent> {
        val refLat = effectiveFix.value?.latitude ?: lastWeatherLat
        val refLng = effectiveFix.value?.longitude ?: lastWeatherLng
        return events.map { ev ->
            val dist = if (ev.latitude != null && ev.longitude != null) {
                haversineKm(refLat, refLng, ev.latitude, ev.longitude)
            } else {
                null
            }
            ev.copy(distanceKm = dist)
        }
    }

    private fun recomputeQuakeDistances() {
        val current = _quakeState.value
        if (current is LoadState.Success) {
            _quakeState.value = LoadState.Success(withDistances(current.data))
        }
    }

    private suspend fun maybeNotifyQuake(latest: EarthquakeEvent?) {
        if (latest == null || !quakeAlertsEnabled.value) return
        val notifiedIds = repository.getNotifiedQuakeIds()
        if (latest.id in notifiedIds) return
        val notified = earthquakeNotifier.notifyIfSignificant(latest)
        if (notified) {
            repository.markQuakeNotified(latest.id)
        }
    }

    fun runImmediateAlertCheck() {
        AlertScheduler.triggerImmediateCheck(appContext)
    }

    fun sendTestAlertNotification(): Boolean = earthquakeNotifier.sendTestSeismicNotification()

    private suspend fun maybeNotifyWindRisk(snapshot: WeatherSnapshot) {
        if (!windAlertsEnabled.value) return
        val risk = computeFireRisk(snapshot)
        val alertKey = "${snapshot.locationName}_${risk.name}_${snapshot.windKmh >= EarthquakeNotifier.WIND_ALERT_THRESHOLD_KMH}"
        val now = System.currentTimeMillis()
        val elapsed = now - repository.getLastWindAlertAt()
        val lastKey = repository.getLastWindAlertLevel()
        if (elapsed >= 2 * 60 * 60 * 1000L || lastKey != alertKey) {
            if (earthquakeNotifier.notifyWeatherRiskIfSignificant(snapshot, risk)) {
                repository.setLastWindAlert(alertKey, now)
            }
        }
    }

    fun setQuakeAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setQuakeAlertsEnabled(enabled)
            AlertScheduler.syncSchedule(appContext, enabled || windAlertsEnabled.value)
        }
    }

    fun setWindAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWindAlertsEnabled(enabled)
            AlertScheduler.syncSchedule(appContext, enabled || quakeAlertsEnabled.value)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun onAppEnteredBackground() {
        stopCompassIfActive()
        // Grace period of 90s before stopping GPS to save battery during prolonged outages
        if (gpsState.value.active) {
            gpsAutoStopJob?.cancel()
            gpsAutoStopJob = viewModelScope.launch {
                delay(90_000L)
                locationTracker.stop()
            }
        }
    }

    fun onAppEnteredForeground() {
        gpsAutoStopJob?.cancel()
        gpsAutoStopJob = null
        // Auto-refresh weather if data is older than 10 minutes
        val stale = (System.currentTimeMillis() - lastWeatherFetchedAt) > 10 * 60 * 1000L
        if (stale && networkMonitor.isCurrentlyOnline()) {
            refreshWeather()
        }
    }

    fun ensureGpsStartedIfPermitted() {
        if (!gpsState.value.active && locationTracker.hasLocationPermission()) {
            locationTracker.start()
        }
    }

    fun toggleCompass() {
        if (compassState.value.active) compassManager.stop() else compassManager.start()
    }

    fun startCompassIfNeeded() {
        if (!compassState.value.active) compassManager.start()
    }

    fun toggleCompassNorthMode() = compassManager.toggleNorthReference()

    fun toggleCompassBearingLock() = compassManager.toggleBearingLock()

    fun stopCompassIfActive() {
        if (compassState.value.active) compassManager.stop()
    }

    fun startGps(): Boolean = locationTracker.start()

    fun stopGps() = locationTracker.stop()

    fun togglePlayPause() = audioEngine.togglePlayPause()

    fun nextTrack() = audioEngine.nextTrack()

    fun previousTrack() = audioEngine.previousTrack()

    fun selectTrack(index: Int) = audioEngine.selectTrack(index, autoPlay = true)

    fun setVolume(volume: Float) = audioEngine.setVolume(volume)

    fun toggleFlashlightSteady() = flashlightController.toggleSteady()

    fun toggleFlashlightBlink() = flashlightController.toggleBlink()

    fun setFlashlightBlinkHz(hz: Float) = flashlightController.setBlinkHz(hz)

    fun toggleFlashlightSos() = flashlightController.toggleSosMorse()

    fun turnOffFlashlight() = flashlightController.setMode(com.example.hardware.TorchMode.OFF)

    fun toggleSiren() = sirenEngine.toggleSiren()

    fun toggleWhistle() = sirenEngine.toggleWhistle()

    fun stopSiren() = sirenEngine.setMode(com.example.hardware.SirenMode.OFF)

    fun setSirenVolume(volume: Float) = sirenEngine.setVolume(volume)

    fun saveNote(content: String) {
        viewModelScope.launch {
            repository.saveQuickNote(content)
            _noteStatus.value = "Guardado automático en el dispositivo."
        }
    }

    fun addSosContact(name: String, phone: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val added = repository.addSosContact(name, phone)
            onResult(added)
        }
    }

    fun removeSosContact(id: Long) {
        viewModelScope.launch {
            repository.removeSosContact(id)
        }
    }

    fun setPrimarySosContact(id: Long) {
        viewModelScope.launch {
            repository.setPrimarySosContact(id)
        }
    }

    fun cycleStation(stationId: String) {
        val current = stationStatuses.value[stationId] ?: StationStatus.OPERATIVO
        viewModelScope.launch {
            repository.setStationStatus(stationId, current.next())
        }
    }

    fun registerRadioCode(code: String, description: String, address: String) {
        viewModelScope.launch {
            repository.addRadioLog(code, description, address)
        }
    }

    fun deleteRadioLog(id: Long) {
        viewModelScope.launch {
            repository.deleteRadioLog(id)
        }
    }

    fun setZelloFilterKeywords(csv: String) {
        viewModelScope.launch {
            repository.setZelloFilterKeywords(csv)
        }
    }

    fun clearZelloAlerts() {
        viewModelScope.launch {
            repository.clearZelloAlerts()
        }
    }

    fun connectZelloWork(
        networkOrUrl: String,
        channel: String,
        username: String,
        passwordOrToken: String,
        useAuthToken: Boolean,
    ) {
        viewModelScope.launch {
            repository.saveZelloWorkConfig(networkOrUrl, channel, username)
        }
        zelloWorkClient.connect(
            networkOrUrl = networkOrUrl,
            channel = channel,
            username = username,
            passwordOrToken = passwordOrToken,
            useAuthToken = useAuthToken,
        )
    }

    fun disconnectZelloWork() {
        zelloWorkClient.disconnect()
    }

    fun sendZelloWorkMessage(text: String): Boolean = zelloWorkClient.sendChannelMessage(text)

    override fun onCleared() {
        gpsAutoStopJob?.cancel()
        compassManager.stop()
        locationTracker.stop()
        audioEngine.release()
        flashlightController.release()
        sirenEngine.release()
        zelloWorkClient.disconnect()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                appContext = container.application.applicationContext,
                repository = container.repository,
                compassManager = container.compassManager,
                locationTracker = container.locationTracker,
                audioEngine = container.audioEngine,
                flashlightController = container.flashlightController,
                sirenEngine = container.sirenEngine,
                networkMonitor = container.networkMonitor,
                earthquakeNotifier = container.earthquakeNotifier,
                zelloWorkClient = container.zelloWorkClient,
            ) as T
        }
    }
}
