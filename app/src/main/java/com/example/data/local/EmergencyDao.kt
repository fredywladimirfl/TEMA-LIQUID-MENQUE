package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface EmergencyDao {
    @Query("SELECT * FROM quick_notes WHERE id = :id LIMIT 1")
    fun observeNote(id: Int = QuickNoteEntity.SINGLETON_NOTE_ID): Flow<QuickNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: QuickNoteEntity)

    @Query("SELECT * FROM fire_station_status")
    fun observeStationStatuses(): Flow<List<FireStationStatusEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStationStatus(entity: FireStationStatusEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialStations(entities: List<FireStationStatusEntity>)

    @Query("SELECT * FROM radio_code_logs ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeRadioLogs(): Flow<List<RadioCodeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRadioLog(entity: RadioCodeLogEntity): Long

    @Query("DELETE FROM radio_code_logs WHERE id = :id")
    suspend fun deleteRadioLogById(id: Long)

    // Weather cache
    @Query("SELECT * FROM cached_weather WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getCachedWeather(cacheKey: String): CachedWeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedWeather(entity: CachedWeatherEntity)

    // Earthquake cache
    @Query("SELECT * FROM cached_earthquakes ORDER BY timeMillis DESC LIMIT 15")
    suspend fun getCachedEarthquakes(): List<CachedEarthquakeEntity>

    @Query("DELETE FROM cached_earthquakes")
    suspend fun clearCachedEarthquakes()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedEarthquakes(entities: List<CachedEarthquakeEntity>)

    @Transaction
    suspend fun replaceCachedEarthquakes(entities: List<CachedEarthquakeEntity>) {
        clearCachedEarthquakes()
        insertCachedEarthquakes(entities)
    }

    // Preferences
    @Query("SELECT * FROM app_preferences")
    fun observePreferences(): Flow<List<AppPreferenceEntity>>

    @Query("SELECT value FROM app_preferences WHERE `key` = :key LIMIT 1")
    suspend fun getPreference(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setPreference(entity: AppPreferenceEntity)

    // Multiple SOS contacts
    @Query("SELECT * FROM sos_contacts ORDER BY isPrimary DESC, createdAtMillis ASC")
    fun observeSosContacts(): Flow<List<SosContactEntity>>

    @Query("SELECT * FROM sos_contacts ORDER BY isPrimary DESC, createdAtMillis ASC")
    suspend fun getSosContactsOnce(): List<SosContactEntity>

    @Query("SELECT COUNT(*) FROM sos_contacts")
    suspend fun countSosContacts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSosContact(entity: SosContactEntity): Long

    @Query("DELETE FROM sos_contacts WHERE id = :id")
    suspend fun deleteSosContactById(id: Long)

    @Query("UPDATE sos_contacts SET isPrimary = 0")
    suspend fun clearPrimarySosFlags()

    @Query("UPDATE sos_contacts SET isPrimary = 1 WHERE id = :id")
    suspend fun markSosPrimary(id: Long)

    @Transaction
    suspend fun setPrimarySosContact(id: Long) {
        clearPrimarySosFlags()
        markSosPrimary(id)
    }

    // Zello alerts log
    @Query("SELECT * FROM zello_alerts ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeZelloAlerts(): Flow<List<ZelloAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZelloAlert(entity: ZelloAlertEntity): Long

    @Query("DELETE FROM zello_alerts")
    suspend fun clearZelloAlerts()
}
