package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.LocationFix
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GpsState(
    val active: Boolean = false,
    val fix: LocationFix? = null,
    val statusMessage: String = "GPS apagado. Actívalo para obtener coordenadas en vivo.",
)

class LiveLocationTracker(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _state = MutableStateFlow(GpsState())
    val state: StateFlow<GpsState> = _state.asStateFlow()

    private var listener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (!hasLocationPermission()) {
            _state.value = _state.value.copy(
                active = false,
                statusMessage = "Sin permiso de ubicación. Actívalo para ver tus coordenadas.",
            )
            return false
        }

        stopInternal()

        val hasGps = runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val hasNet = runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)

        if (!hasGps && !hasNet) {
            _state.value = _state.value.copy(
                active = false,
                statusMessage = "Activa la ubicación del teléfono (GPS) en Ajustes.",
            )
            return false
        }

        val bestLast = listOfNotNull(
            runCatching { locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
            runCatching { locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
        ).minByOrNull { it.accuracy }

        val initialFix = bestLast?.toLocationFix()

        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                _state.value = GpsState(
                    active = true,
                    fix = location.toLocationFix(),
                    statusMessage = "GPS en vivo (${location.provider?.uppercase() ?: "UBICACIÓN"}).",
                )
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) {
                _state.value = _state.value.copy(
                    statusMessage = "Proveedor de ubicación desactivado.",
                )
            }
        }

        listener = locationListener

        if (hasGps) {
            runCatching {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1f,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }
        }
        if (hasNet) {
            runCatching {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    3000L,
                    5f,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }
        }

        _state.value = GpsState(
            active = true,
            fix = initialFix,
            statusMessage = if (initialFix != null) "GPS en vivo (actualizando señal…)." else "Buscando señal GPS…",
        )
        return true
    }

    fun stop() {
        stopInternal()
        _state.value = _state.value.copy(
            active = false,
            statusMessage = "GPS apagado.",
        )
    }

    private fun stopInternal() {
        listener?.let { activeListener ->
            runCatching { locationManager.removeUpdates(activeListener) }
        }
        listener = null
    }

    private fun Location.toLocationFix() = LocationFix(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = accuracy,
        timestampMillis = time.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
}
