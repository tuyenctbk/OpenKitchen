package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.IngredientItem
import com.example.data.model.NutritionalBreakdown
import com.example.data.model.Recipe

@Entity(tableName = "saved_recipes")
data class SavedRecipeEntity(
    @PrimaryKey
    val idMeal: String,
    val strMeal: String,
    val strCategory: String,
    val strArea: String,
    val strMealThumb: String,
    val strInstructions: String,
    val ingredientsCsv: String,
    val measuresCsv: String,
    val strYoutube: String?,
    val strSource: String?,
    val tagsCsv: String,
    val userNotes: String = "",
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val fiberG: Int = 0,
    val sodiumMg: Int = 0,
    val savedAt: Long = System.currentTimeMillis(),
    val isCustom: Boolean = false,
    val baseServings: Int = 4,
    val prepTimeMinutes: Int = 0,
    val difficulty: String = ""
) {
    fun toRecipe(): Recipe {
        val ingList = ingredientsCsv.split("||").filter { it.isNotBlank() }
        val measList = measuresCsv.split("||")
        val ingredients = ingList.mapIndexed { index, name ->
            IngredientItem(name, measList.getOrElse(index) { "" })
        }
        val tagList = tagsCsv.split(",").filter { it.isNotBlank() }

        val prepTime = if (prepTimeMinutes > 0) {
            prepTimeMinutes
        } else {
            when {
                ingredients.size > 12 -> 45
                ingredients.size > 7 -> 30
                else -> 20
            }
        }
        val diff = if (difficulty.isNotBlank()) {
            difficulty
        } else {
            when {
                ingredients.size > 10 || strInstructions.length > 800 -> "Advanced"
                ingredients.size > 5 -> "Intermediate"
                else -> "Easy"
            }
        }

        val nutrition = if (calories > 0 || proteinG > 0 || carbsG > 0 || fatG > 0) {
            NutritionalBreakdown(
                calories = calories,
                proteinGrams = proteinG,
                carbsGrams = carbsG,
                fatGrams = fatG,
                fiberGrams = fiberG.takeIf { it > 0 },
                sodiumMg = sodiumMg.takeIf { it > 0 }
            )
        } else {
            null
        }

        return Recipe(
            id = idMeal,
            name = strMeal,
            category = strCategory,
            area = strArea,
            instructions = strInstructions,
            thumbnailUrl = strMealThumb,
            tags = tagList,
            youtubeUrl = strYoutube,
            sourceUrl = strSource,
            ingredients = ingredients,
            baseServings = baseServings.coerceAtLeast(1),
            prepTimeMinutes = prepTime,
            difficulty = diff,
            userNotes = userNotes.ifBlank { null },
            nutrition = nutrition,
            isCustom = isCustom || Recipe.isCustomId(idMeal)
        )
    }

    companion object {
        fun fromRecipe(recipe: Recipe, notes: String = ""): SavedRecipeEntity {
            return SavedRecipeEntity(
                idMeal = recipe.id,
                strMeal = recipe.name,
                strCategory = recipe.category,
                strArea = recipe.area,
                strMealThumb = recipe.thumbnailUrl,
                strInstructions = recipe.instructions,
                ingredientsCsv = recipe.ingredients.joinToString("||") { it.name },
                measuresCsv = recipe.ingredients.joinToString("||") { it.measure },
                strYoutube = recipe.youtubeUrl,
                strSource = recipe.sourceUrl,
                tagsCsv = recipe.tags.joinToString(","),
                userNotes = notes.ifBlank { recipe.userNotes.orEmpty() },
                calories = recipe.nutrition?.calories ?: 0,
                proteinG = recipe.nutrition?.proteinGrams ?: 0,
                carbsG = recipe.nutrition?.carbsGrams ?: 0,
                fatG = recipe.nutrition?.fatGrams ?: 0,
                fiberG = recipe.nutrition?.fiberGrams ?: 0,
                sodiumMg = recipe.nutrition?.sodiumMg ?: 0,
                savedAt = System.currentTimeMillis(),
                isCustom = recipe.isCustom || Recipe.isCustomId(recipe.id),
                baseServings = recipe.baseServings.coerceAtLeast(1),
                prepTimeMinutes = recipe.prepTimeMinutes.coerceAtLeast(0),
                difficulty = recipe.difficulty
            )
        }
    }
}
