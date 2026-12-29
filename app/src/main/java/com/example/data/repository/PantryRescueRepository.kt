package com.example.data.repository

import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryItemEntity
import com.example.data.local.PantryRescueDao
import com.example.data.local.PantryRescueLogEntity
import com.example.data.local.PantryRescueOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PantryRescueRepository(
    private val dao: PantryRescueDao
) {
    val alertPreferences: Flow<PantryAlertPreferencesEntity> = dao.getPreferences()
        .map { it ?: PantryAlertPreferencesEntity() }

    val rescueLogs: Flow<List<PantryRescueLogEntity>> = dao.getAllLogs()

    suspend fun savePreferences(prefs: PantryAlertPreferencesEntity) {
        dao.upsertPreferences(
            prefs.copy(
                id = PantryAlertPreferencesEntity.SINGLETON_ID,
                warningWindowDays = prefs.warningWindowDays.coerceIn(1, 14),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markNotifiedToday(dateKey: String = PantryDateUtils.todayKey()) {
        val current = dao.getPreferencesSnapshot() ?: PantryAlertPreferencesEntity()
        dao.upsertPreferences(
            current.copy(
                id = PantryAlertPreferencesEntity.SINGLETON_ID,
                lastNotifiedDateKey = dateKey,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun logItemOutcome(
        item: PantryItemEntity,
        outcome: String,
        recipeId: String? = null,
        recipeName: String? = null
    ) {
        val daysLeft = PantryDateUtils.daysUntilExpiry(item.expiryDateKey)
        dao.insertLog(
            PantryRescueLogEntity(
                itemName = item.name,
                normalizedKey = item.normalizedKey,
                aisle = item.aisle,
                outcome = outcome,
                recipeId = recipeId,
                recipeName = recipeName,
                daysUntilExpiryAtAction = daysLeft,
                loggedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun logBatchRescued(
        items: List<PantryItemEntity>,
        recipeId: String? = null,
        recipeName: String? = null
    ) {
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = items.map { item ->
            PantryRescueLogEntity(
                itemName = item.name,
                normalizedKey = item.normalizedKey,
                aisle = item.aisle,
                outcome = PantryRescueOutcome.RESCUED,
                recipeId = recipeId,
                recipeName = recipeName,
                daysUntilExpiryAtAction = PantryDateUtils.daysUntilExpiry(item.expiryDateKey, now),
                loggedAt = now
            )
        }
        dao.insertLogs(entities)
    }

    suspend fun deleteLog(id: Long) {
        dao.deleteLogById(id)
    }

    suspend fun clearAllLogs() {
        dao.clearAllLogs()
    }
}
