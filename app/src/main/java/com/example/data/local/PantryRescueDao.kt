package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryRescueDao {
    @Query("SELECT * FROM pantry_alert_preferences WHERE id = 1 LIMIT 1")
    fun getPreferences(): Flow<PantryAlertPreferencesEntity?>

    @Query("SELECT * FROM pantry_alert_preferences WHERE id = 1 LIMIT 1")
    suspend fun getPreferencesSnapshot(): PantryAlertPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(entity: PantryAlertPreferencesEntity)

    @Query("SELECT * FROM pantry_rescue_logs ORDER BY loggedAt DESC")
    fun getAllLogs(): Flow<List<PantryRescueLogEntity>>

    @Query("SELECT * FROM pantry_rescue_logs ORDER BY loggedAt DESC")
    suspend fun getAllLogsSnapshot(): List<PantryRescueLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(entity: PantryRescueLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(entities: List<PantryRescueLogEntity>)

    @Query("DELETE FROM pantry_rescue_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM pantry_rescue_logs")
    suspend fun clearAllLogs()
}
