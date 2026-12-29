package com.example.data.repository

import com.example.data.local.CookingLogDao
import com.example.data.local.CookingLogEntity
import com.example.data.local.RecipeCollectionDao
import com.example.data.local.RecipeCollectionEntity
import com.example.data.local.RecipeCollectionItemEntity
import com.example.data.model.Recipe
import kotlinx.coroutines.flow.Flow

class CookingJournalRepository(
    private val cookingLogDao: CookingLogDao,
    private val collectionDao: RecipeCollectionDao
) {
    val cookingLogs: Flow<List<CookingLogEntity>> = cookingLogDao.getAllLogs()
    val collections: Flow<List<RecipeCollectionEntity>> = collectionDao.getAllCollections()
    val collectionMappings: Flow<List<RecipeCollectionItemEntity>> = collectionDao.getAllMappings()

    suspend fun logCook(
        recipe: Recipe,
        rating: Int,
        notes: String = "",
        servingsMade: Int = recipe.baseServings,
        cookedAt: Long = System.currentTimeMillis()
    ): Long {
        val entry = CookingLogEntity(
            recipeId = recipe.id,
            recipeName = recipe.name,
            recipeThumbnailUrl = recipe.thumbnailUrl,
            recipeCategory = recipe.category,
            rating = rating.coerceIn(0, 5),
            notes = notes.trim(),
            servingsMade = servingsMade.coerceIn(1, 16),
            cookedAt = cookedAt
        )
        return cookingLogDao.insertLog(entry)
    }

    suspend fun deleteLog(logId: Long) {
        cookingLogDao.deleteLogById(logId)
    }

    suspend fun createCollection(rawName: String): Long? {
        val cleaned = rawName.trim()
        if (cleaned.isBlank()) return null
        val existing = collectionDao.getAllCollectionsSnapshot()
        if (existing.any { it.name.equals(cleaned, ignoreCase = true) }) {
            return null
        }
        return collectionDao.insertCollection(
            RecipeCollectionEntity(name = cleaned)
        )
    }

    suspend fun deleteCollection(collectionId: Long) {
        collectionDao.deleteMappingsForCollection(collectionId)
        collectionDao.deleteCollectionById(collectionId)
    }

    suspend fun toggleRecipeInCollection(
        collectionId: Long,
        recipeId: String,
        currentlyInCollection: Boolean
    ): Boolean {
        return if (currentlyInCollection) {
            collectionDao.removeRecipeFromCollection(collectionId, recipeId)
            false
        } else {
            collectionDao.addRecipeToCollection(
                RecipeCollectionItemEntity(
                    collectionId = collectionId,
                    recipeId = recipeId
                )
            )
            true
        }
    }

    suspend fun removeRecipeFromAllCollections(recipeId: String) {
        collectionDao.deleteMappingsForRecipe(recipeId)
    }
}
