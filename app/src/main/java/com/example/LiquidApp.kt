package com.example

import android.app.Application
import com.example.data.EmergencyRepository
import com.example.data.local.AppDatabase
import com.example.data.remote.NetworkModule
import com.example.hardware.AlertScheduler
import com.example.hardware.AmbientAudioEngine
import com.example.hardware.CompassSensorManager
import com.example.hardware.EarthquakeNotifier
import com.example.hardware.EmergencySirenEngine
import com.example.hardware.FlashlightController
import com.example.hardware.LiveLocationTracker
import com.example.hardware.NetworkMonitor
import com.example.hardware.ZelloWorkClient

class AppContainer(val application: Application) {
    private val database by lazy { AppDatabase.getInstance(application) }

    val repository by lazy {
        EmergencyRepository(
            dao = database.emergencyDao(),
            openMeteoApi = NetworkModule.openMeteoApi,
            usgsApi = NetworkModule.usgsApi,
        )
    }

    val compassManager by lazy { CompassSensorManager(application) }
    val locationTracker by lazy { LiveLocationTracker(application) }
    val audioEngine by lazy { AmbientAudioEngine() }
    val flashlightController by lazy { FlashlightController(application) }
    val sirenEngine by lazy { EmergencySirenEngine() }
    val networkMonitor by lazy { NetworkMonitor(application) }
    val earthquakeNotifier by lazy { EarthquakeNotifier(application) }
    val zelloWorkClient by lazy { ZelloWorkClient(application, repository) }
}

class LiquidApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlertScheduler.syncSchedule(this, enabled = true)
    }
}
