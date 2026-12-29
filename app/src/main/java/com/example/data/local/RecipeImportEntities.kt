package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "imported_recipes")
data class ImportedRecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: String,
    val recipeName: String,
    val sourceType: String, // "URL" or "TEXT"
    val sourceUrl: String?,
    val sourceDomain: String,
    val rawExcerpt: String,
    val importedAt: Long = System.currentTimeMillis()
)
