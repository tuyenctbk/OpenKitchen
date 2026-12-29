package com.example.data.repository

import com.example.data.local.GroceryItemEntity
import com.example.data.local.PantryDao
import com.example.data.local.PantryItemEntity
import com.example.data.model.GroceryLogic
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.data.model.Recipe
import kotlinx.coroutines.flow.Flow

data class PantryRecipeMatch(
    val recipe: Recipe,
    val matchedCount: Int,
    val totalCount: Int,
    val missingIngredients: List<IngredientItem>
) {
    val matchRatio: Float
        get() = if (totalCount == 0) 0f else matchedCount.toFloat() / totalCount.toFloat()

    val isReadyToCook: Boolean
        get() = totalCount > 0 && missingIngredients.isEmpty()
}

class PantryRepository(
    private val pantryDao: PantryDao,
    private val groceryRepository: GroceryRepository
) {
    val pantryItems: Flow<List<PantryItemEntity>> = pantryDao.getAllItems()

    suspend fun addQuickPantryItem(
        rawInput: String,
        targetSystem: MeasurementSystem,
        expiryDateKey: String? = null
    ): Boolean {
        val parsed = GroceryLogic.parseQuickAddInput(rawInput)
        if (parsed.name.isBlank()) return false
        val normalizedMeasure = if (parsed.measure.isBlank()) {
            ""
        } else {
            MeasurementUnitConverter.formatMeasure(parsed.measure, 1.0f, targetSystem)
        }
        return upsertPantryItem(
            name = parsed.name,
            measure = normalizedMeasure,
            targetSystem = targetSystem,
            expiryDateKey = expiryDateKey
        )
    }

    suspend fun upsertPantryItem(
        name: String,
        measure: String,
        targetSystem: MeasurementSystem,
        expiryDateKey: String? = null,
        aisleOverride: String? = null
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return false
        val now = System.currentTimeMillis()
        val normalizedKey = GroceryLogic.normalizeIngredientKey(cleanName)
        val existing = pantryDao.findByNormalizedKey(normalizedKey)
        if (existing != null) {
            val mergedMeasure = if (measure.isBlank()) {
                existing.measureText
            } else {
                MeasurementUnitConverter.combineMeasures(
                    existingMeasure = existing.measureText,
                    incomingMeasure = measure.trim(),
                    targetSystem = targetSystem
                )
            }
            pantryDao.updateItem(
                existing.copy(
                    measureText = mergedMeasure,
                    expiryDateKey = expiryDateKey ?: existing.expiryDateKey,
                    isLowStock = false,
                    updatedAt = now
                )
            )
        } else {
            pantryDao.insertItem(
                PantryItemEntity(
                    name = cleanName,
                    normalizedKey = normalizedKey,
                    measureText = measure.trim(),
                    aisle = aisleOverride ?: GroceryLogic.classifyAisle(cleanName).name,
                    expiryDateKey = expiryDateKey,
                    isLowStock = false,
                    addedAt = now,
                    updatedAt = now
                )
            )
        }
        return true
    }

    /**
     * Moves all checked grocery items into the Pantry (merging quantities by normalizedKey)
     * and clears them from the Shopping List. Returns the count of items moved.
     */
    suspend fun moveCheckedGroceryToPantry(
        groceryItems: List<GroceryItemEntity>,
        targetSystem: MeasurementSystem
    ): Int {
        val checkedItems = groceryItems.filter { it.isChecked }
        if (checkedItems.isEmpty()) return 0
        var moved = 0
        checkedItems.forEach { item ->
            val ok = upsertPantryItem(
                name = item.name,
                measure = item.measureText,
                targetSystem = targetSystem,
                aisleOverride = item.aisle
            )
            if (ok) {
                groceryRepository.deleteItem(item.id)
                moved++
            }
        }
        return moved
    }

    suspend fun restockToGrocery(
        item: PantryItemEntity,
        targetSystem: MeasurementSystem
    ): Boolean {
        return groceryRepository.addSingleIngredient(
            name = item.name,
            measure = item.measureText,
            recipeId = null,
            recipeName = null,
            targetSystem = targetSystem
        )
    }

    suspend fun toggleLowStock(id: Long, currentlyLow: Boolean) {
        pantryDao.setLowStock(id, !currentlyLow)
    }

    suspend fun setExpiryDate(id: Long, expiryDateKey: String?) {
        pantryDao.setExpiryDate(id, expiryDateKey)
    }

    suspend fun deleteItem(id: Long) {
        pantryDao.deleteById(id)
    }

    suspend fun clearAll() {
        pantryDao.deleteAllItems()
    }

    suspend fun getSnapshot(): List<PantryItemEntity> = pantryDao.getAllItemsSnapshot()

    companion object {
        /**
         * Pure offline matching engine: ranks [candidateRecipes] by what percentage of their
         * ingredients are currently present in [pantryItems]. Only includes recipes with at
         * least 1 matching ingredient (sorted by match ratio desc, then matched count desc).
         */
        fun matchRecipes(
            pantryItems: List<PantryItemEntity>,
            candidateRecipes: List<Recipe>,
            maxResults: Int = 10
        ): List<PantryRecipeMatch> {
            if (pantryItems.isEmpty() || candidateRecipes.isEmpty()) return emptyList()
            val pantryKeys = pantryItems.map { it.normalizedKey }.toSet()
            return candidateRecipes
                .distinctBy { it.id }
                .mapNotNull { recipe ->
                    val nonBlank = recipe.ingredients.filter { it.name.isNotBlank() }
                    if (nonBlank.isEmpty()) return@mapNotNull null
                    val missing = mutableListOf<IngredientItem>()
                    var matched = 0
                    nonBlank.forEach { ing ->
                        val key = GroceryLogic.normalizeIngredientKey(ing.name)
                        if (key in pantryKeys) {
                            matched++
                        } else {
                            missing.add(ing)
                        }
                    }
                    if (matched == 0) return@mapNotNull null
                    PantryRecipeMatch(
                        recipe = recipe,
                        matchedCount = matched,
                        totalCount = nonBlank.size,
                        missingIngredients = missing
                    )
                }
                .sortedWith(
                    compareByDescending<PantryRecipeMatch> { it.matchRatio }
                        .thenByDescending { it.matchedCount }
                        .thenBy { it.missingIngredients.size }
                )
                .take(maxResults)
        }
    }
}
