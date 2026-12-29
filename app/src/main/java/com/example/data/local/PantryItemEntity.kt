package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class GrocerySection {
    SHOPPING_LIST,
    PANTRY
}

enum class PantryFilter {
    ALL,
    EXPIRING_SOON,
    LOW_STOCK
}

enum class PantryExpiryStatus {
    NONE,
    FRESH,
    EXPIRING_SOON,
    EXPIRED
}

@Entity(tableName = "pantry_items")
data class PantryItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val normalizedKey: String,
    val measureText: String = "",
    val aisle: String = "OTHER",
    val expiryDateKey: String? = null,
    val isLowStock: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object PantryDateUtils {
    private const val DATE_FORMAT_PATTERN = "yyyy-MM-dd"
    const val EXPIRING_SOON_DAYS = 3

    private fun dateFormat(): SimpleDateFormat =
        SimpleDateFormat(DATE_FORMAT_PATTERN, Locale.US).apply {
            isLenient = false
        }

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        dateFormat().format(Date(nowMillis))

    fun plusDaysKey(days: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, days)
        }
        return dateFormat().format(cal.time)
    }

    /**
     * Returns whole calendar days from today (based on [nowMillis]) until [expiryDateKey].
     * Negative values indicate already expired; 0 means expires today.
     * Returns null if [expiryDateKey] is blank or unparseable.
     */
    fun daysUntilExpiry(
        expiryDateKey: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): Int? {
        val key = expiryDateKey?.trim().orEmpty()
        if (key.isBlank()) return null
        val parsed = runCatching { dateFormat().parse(key) }.getOrNull() ?: return null
        val today = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = target.timeInMillis - today.timeInMillis
        return Math.round(diffMs / 86_400_000.0).toInt()
    }

    fun expiryStatus(
        expiryDateKey: String?,
        nowMillis: Long = System.currentTimeMillis(),
        warningWindowDays: Int = EXPIRING_SOON_DAYS
    ): PantryExpiryStatus {
        val days = daysUntilExpiry(expiryDateKey, nowMillis) ?: return PantryExpiryStatus.NONE
        val window = warningWindowDays.coerceIn(1, 14)
        return when {
            days < 0 -> PantryExpiryStatus.EXPIRED
            days <= window -> PantryExpiryStatus.EXPIRING_SOON
            else -> PantryExpiryStatus.FRESH
        }
    }

    fun formatShortDate(expiryDateKey: String?, locale: Locale = Locale.getDefault()): String {
        val key = expiryDateKey?.trim().orEmpty()
        if (key.isBlank()) return ""
        val parsed = runCatching { dateFormat().parse(key) }.getOrNull() ?: return key
        return SimpleDateFormat("MMM d", locale).format(parsed)
    }
}
