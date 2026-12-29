package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "cooking_logs")
data class CookingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: String,
    val recipeName: String,
    val recipeThumbnailUrl: String = "",
    val recipeCategory: String = "",
    val rating: Int = 0,
    val notes: String = "",
    val servingsMade: Int = 4,
    val cookedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recipe_collections")
data class RecipeCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recipe_collection_items",
    primaryKeys = ["collectionId", "recipeId"]
)
data class RecipeCollectionItemEntity(
    val collectionId: Long,
    val recipeId: String,
    val addedAt: Long = System.currentTimeMillis()
)

data class CookingJournalStats(
    val totalCooks: Int = 0,
    val uniqueDishes: Int = 0,
    val averageRating: Float = 0f,
    val latestRatingByRecipe: Map<String, Int> = emptyMap(),
    val cookCountByRecipe: Map<String, Int> = emptyMap()
) {
    companion object {
        fun compute(logs: List<CookingLogEntity>): CookingJournalStats {
            if (logs.isEmpty()) return CookingJournalStats()
            val sortedNewestFirst = logs.sortedByDescending { it.cookedAt }
            val uniqueDishes = sortedNewestFirst.map { it.recipeId }.toSet().size
            val ratedLogs = sortedNewestFirst.filter { it.rating in 1..5 }
            val avgRating = if (ratedLogs.isNotEmpty()) {
                ratedLogs.sumOf { it.rating }.toFloat() / ratedLogs.size.toFloat()
            } else {
                0f
            }

            val latestRatings = mutableMapOf<String, Int>()
            val counts = mutableMapOf<String, Int>()
            for (log in sortedNewestFirst) {
                counts[log.recipeId] = (counts[log.recipeId] ?: 0) + 1
                if (log.rating in 1..5 && !latestRatings.containsKey(log.recipeId)) {
                    latestRatings[log.recipeId] = log.rating
                }
            }
            return CookingJournalStats(
                totalCooks = sortedNewestFirst.size,
                uniqueDishes = uniqueDishes,
                averageRating = avgRating,
                latestRatingByRecipe = latestRatings,
                cookCountByRecipe = counts
            )
        }

        fun formatCookedDate(timestampMillis: Long, locale: Locale = Locale.getDefault()): String {
            return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(timestampMillis))
        }
    }
}
