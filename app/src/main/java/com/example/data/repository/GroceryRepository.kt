package com.example.data.repository

import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.model.GroceryAisle
import com.example.data.model.GroceryLogic
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.data.model.Recipe
import kotlinx.coroutines.flow.Flow

class GroceryRepository(
    private val groceryDao: GroceryDao
) {
    val groceryItems: Flow<List<GroceryItemEntity>> = groceryDao.getAllItems()

    /**
     * Adds scaled ingredients from [recipe] into the local grocery list, automatically merging
     * matching unchecked ingredients (combining Metric/Imperial quantities) and classifying aisles.
     * Returns the number of ingredients added or merged.
     */
    suspend fun addRecipeIngredients(
        recipe: Recipe,
        ingredients: List<IngredientItem>,
        servingMultiplier: Float,
        targetSystem: MeasurementSystem
    ): Int {
        var addedCount = 0
        val now = System.currentTimeMillis()
        ingredients.forEachIndexed { idx, ingredient ->
            val cleanName = ingredient.name.trim()
            if (cleanName.isBlank()) return@forEachIndexed

            val normalizedKey = GroceryLogic.normalizeIngredientKey(cleanName)
            val scaledMeasure = if (ingredient.measure.isBlank()) {
                ""
            } else {
                MeasurementUnitConverter.formatMeasure(ingredient.measure, servingMultiplier, targetSystem)
            }

            val existing = groceryDao.findUncheckedByNormalizedKey(normalizedKey)
            if (existing != null) {
                val mergedMeasure = MeasurementUnitConverter.combineMeasures(
                    existingMeasure = existing.measureText,
                    incomingMeasure = scaledMeasure,
                    targetSystem = targetSystem
                )
                val mergedRecipes = GroceryLogic.mergeRecipeNames(existing.recipeName, recipe.name)
                groceryDao.updateItem(
                    existing.copy(
                        measureText = mergedMeasure,
                        recipeName = mergedRecipes,
                        addedAt = now + idx
                    )
                )
            } else {
                val aisle = GroceryLogic.classifyAisle(cleanName)
                groceryDao.insertItem(
                    GroceryItemEntity(
                        name = cleanName,
                        normalizedKey = normalizedKey,
                        measureText = scaledMeasure,
                        aisle = aisle.name,
                        recipeId = recipe.id,
                        recipeName = recipe.name,
                        isChecked = false,
                        addedAt = now + idx
                    )
                )
            }
            addedCount++
        }
        return addedCount
    }

    suspend fun addSingleIngredient(
        name: String,
        measure: String,
        recipeId: String? = null,
        recipeName: String? = null,
        targetSystem: MeasurementSystem
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return false
        val normalizedKey = GroceryLogic.normalizeIngredientKey(cleanName)
        val existing = groceryDao.findUncheckedByNormalizedKey(normalizedKey)
        if (existing != null) {
            val mergedMeasure = MeasurementUnitConverter.combineMeasures(
                existingMeasure = existing.measureText,
                incomingMeasure = measure.trim(),
                targetSystem = targetSystem
            )
            groceryDao.updateItem(
                existing.copy(
                    measureText = mergedMeasure,
                    recipeName = GroceryLogic.mergeRecipeNames(existing.recipeName, recipeName),
                    addedAt = System.currentTimeMillis()
                )
            )
        } else {
            groceryDao.insertItem(
                GroceryItemEntity(
                    name = cleanName,
                    normalizedKey = normalizedKey,
                    measureText = measure.trim(),
                    aisle = GroceryLogic.classifyAisle(cleanName).name,
                    recipeId = recipeId,
                    recipeName = recipeName,
                    isChecked = false,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
        return true
    }

    suspend fun addQuickCustomItem(
        rawInput: String,
        targetSystem: MeasurementSystem
    ): Boolean {
        val parsed = GroceryLogic.parseQuickAddInput(rawInput)
        if (parsed.name.isBlank()) return false
        val normalizedMeasure = if (parsed.measure.isBlank()) {
            ""
        } else {
            MeasurementUnitConverter.formatMeasure(parsed.measure, 1.0f, targetSystem)
        }
        return addSingleIngredient(
            name = parsed.name,
            measure = normalizedMeasure,
            recipeId = null,
            recipeName = null,
            targetSystem = targetSystem
        )
    }

    suspend fun toggleChecked(id: Long, currentlyChecked: Boolean) {
        groceryDao.setChecked(id, !currentlyChecked)
    }

    suspend fun deleteItem(id: Long) {
        groceryDao.deleteById(id)
    }

    suspend fun clearChecked() {
        groceryDao.deleteCheckedItems()
    }

    suspend fun clearAll() {
        groceryDao.deleteAllItems()
    }

    suspend fun getSnapshot(): List<GroceryItemEntity> {
        return groceryDao.getAllItemsSnapshot()
    }
}
