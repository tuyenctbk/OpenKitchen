package com.example.data.repository

import com.example.data.local.MealPlanDao
import com.example.data.local.MealPlanEntity
import com.example.data.local.MealSlot
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import kotlinx.coroutines.flow.Flow

class MealPlanRepository(
    private val mealPlanDao: MealPlanDao,
    private val groceryRepository: GroceryRepository
) {
    val mealPlanEntries: Flow<List<MealPlanEntity>> = mealPlanDao.getAllEntries()

    suspend fun scheduleRecipe(
        recipe: Recipe,
        dateKey: String,
        slot: MealSlot,
        plannedServings: Int
    ): Long {
        val entity = MealPlanEntity.fromRecipe(
            recipe = recipe,
            dateKey = dateKey,
            slot = slot,
            plannedServings = plannedServings
        )
        return mealPlanDao.insertEntry(entity)
    }

    suspend fun updatePlannedServings(entryId: Long, servings: Int) {
        mealPlanDao.updateServings(entryId, servings.coerceIn(1, 16))
    }

    suspend fun removeEntry(entryId: Long) {
        mealPlanDao.deleteById(entryId)
    }

    suspend fun clearDateRange(startDateKey: String, endDateKey: String) {
        mealPlanDao.deleteForDateRange(startDateKey, endDateKey)
    }

    /**
     * Adds all scaled ingredients from [entries] into the Smart Grocery List,
     * automatically consolidating duplicate items and converting units to [targetSystem].
     * Skips any ingredient whose normalized key appears in [pantryNormalizedKeys].
     * Returns total number of ingredient additions processed.
     */
    suspend fun addEntriesToGrocery(
        entries: List<MealPlanEntity>,
        targetSystem: MeasurementSystem,
        pantryNormalizedKeys: Set<String> = emptySet()
    ): Int {
        var totalAdded = 0
        entries.forEach { entry ->
            val recipe = entry.toRecipe()
            val ingredientsToAdd = if (pantryNormalizedKeys.isEmpty()) {
                recipe.ingredients
            } else {
                recipe.ingredients.filter { ing ->
                    com.example.data.model.GroceryLogic.normalizeIngredientKey(ing.name) !in pantryNormalizedKeys
                }
            }
            if (ingredientsToAdd.isNotEmpty()) {
                totalAdded += groceryRepository.addRecipeIngredients(
                    recipe = recipe,
                    ingredients = ingredientsToAdd,
                    servingMultiplier = entry.servingMultiplier,
                    targetSystem = targetSystem
                )
            }
        }
        return totalAdded
    }
}
