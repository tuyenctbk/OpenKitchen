package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DietaryPreference
import com.example.data.model.UserDietaryProfile

@Entity(tableName = "dietary_profile")
data class DietaryProfileEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val activePreferencesCsv: String = "",
    val customAvoidKeywordsCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): UserDietaryProfile {
        val prefs = DietaryPreference.parseCsv(activePreferencesCsv)
        val keywords = customAvoidKeywordsCsv
            .split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        return UserDietaryProfile(
            activePreferences = prefs,
            customAvoidKeywords = keywords
        )
    }

    companion object {
        const val SINGLETON_ID = 1

        fun fromDomain(profile: UserDietaryProfile): DietaryProfileEntity {
            val cleanedKeywords = profile.customAvoidKeywords
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
            return DietaryProfileEntity(
                id = SINGLETON_ID,
                activePreferencesCsv = DietaryPreference.toCsv(profile.activePreferences),
                customAvoidKeywordsCsv = cleanedKeywords.joinToString(","),
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}

@Entity(tableName = "applied_ingredient_swaps")
data class AppliedIngredientSwapEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: String,
    val ingredientKey: String,
    val originalName: String,
    val replacementName: String,
    val ratioNote: String,
    val createdAt: Long = System.currentTimeMillis()
)
