package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quick_notes")
data class QuickNoteEntity(
    @PrimaryKey val id: Int = SINGLETON_NOTE_ID,
    val content: String,
    val updatedAtMillis: Long,
) {
    companion object {
        const val SINGLETON_NOTE_ID = 1
    }
}

@Entity(tableName = "fire_station_status")
data class FireStationStatusEntity(
    @PrimaryKey val stationId: String,
    val status: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "radio_code_logs")
data class RadioCodeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val description: String,
    val address: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "cached_earthquakes")
data class CachedEarthquakeEntity(
    @PrimaryKey val id: String,
    val magnitude: Double,
    val place: String,
    val depthKm: Double,
    val timeMillis: Long,
    val detailUrl: String?,
    val latitude: Double?,
    val longitude: Double?,
)

@Entity(tableName = "app_preferences")
data class AppPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "sos_contacts")
data class SosContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val isPrimary: Boolean = false,
    val createdAtMillis: Long,
)

@Entity(tableName = "zello_alerts")
data class ZelloAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: String, // "APP_NOTIF" or "WORK_WS"
    val channel: String,
    val sender: String,
    val message: String,
    val isUrgent: Boolean,
    val createdAtMillis: Long,
)
