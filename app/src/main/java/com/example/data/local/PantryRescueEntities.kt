package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object PantryRescueOutcome {
    const val RESCUED = "RESCUED"
    const val DISCARDED = "DISCARDED"
}

@Entity(tableName = "pantry_alert_preferences")
data class PantryAlertPreferencesEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val warningWindowDays: Int = PantryDateUtils.EXPIRING_SOON_DAYS,
    val alertsEnabled: Boolean = true,
    val preferDietaryCompatible: Boolean = true,
    val dailyNotificationsEnabled: Boolean = false,
    val lastNotifiedDateKey: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1
        val WARNING_WINDOW_OPTIONS = listOf(1, 2, 3, 5, 7)
    }
}

@Entity(tableName = "pantry_rescue_logs")
data class PantryRescueLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val itemName: String,
    val normalizedKey: String,
    val aisle: String = "OTHER",
    val outcome: String = PantryRescueOutcome.RESCUED,
    val recipeId: String? = null,
    val recipeName: String? = null,
    val daysUntilExpiryAtAction: Int? = null,
    val loggedAt: Long = System.currentTimeMillis()
)
