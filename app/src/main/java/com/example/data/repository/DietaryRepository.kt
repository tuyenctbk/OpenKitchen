package com.example.data.repository

import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.DietaryDao
import com.example.data.local.DietaryProfileEntity
import com.example.data.model.GroceryLogic
import com.example.data.model.IngredientSwapOption
import com.example.data.model.UserDietaryProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DietaryRepository(private val dietaryDao: DietaryDao) {

    val activeProfile: Flow<UserDietaryProfile> = dietaryDao.getProfile()
        .map { it?.toDomain() ?: UserDietaryProfile() }

    val allSwaps: Flow<List<AppliedIngredientSwapEntity>> = dietaryDao.getAllSwaps()

    suspend fun saveProfile(profile: UserDietaryProfile) {
        dietaryDao.upsertProfile(DietaryProfileEntity.fromDomain(profile))
    }

    suspend fun applySwap(
        recipeId: String,
        originalIngredientName: String,
        swap: IngredientSwapOption
    ) {
        val key = GroceryLogic.normalizeIngredientKey(originalIngredientName)
        dietaryDao.deleteSwap(recipeId, key)
        dietaryDao.insertSwap(
            AppliedIngredientSwapEntity(
                recipeId = recipeId,
                ingredientKey = key,
                originalName = originalIngredientName,
                replacementName = swap.substituteName,
                ratioNote = swap.ratioNote,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun revertSwap(recipeId: String, originalIngredientName: String) {
        val key = GroceryLogic.normalizeIngredientKey(originalIngredientName)
        dietaryDao.deleteSwap(recipeId, key)
    }

    suspend fun deleteSwapsForRecipe(recipeId: String) {
        dietaryDao.deleteSwapsForRecipe(recipeId)
    }
}
