package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MealListResponse(
    @Json(name = "meals") val meals: List<MealDto>?
)

@JsonClass(generateAdapter = true)
data class CategoryListResponse(
    @Json(name = "categories") val categories: List<CategoryDto>?
)

@JsonClass(generateAdapter = true)
data class CategoryDto(
    @Json(name = "idCategory") val idCategory: String,
    @Json(name = "strCategory") val strCategory: String,
    @Json(name = "strCategoryThumb") val strCategoryThumb: String?,
    @Json(name = "strCategoryDescription") val strCategoryDescription: String?
)

@JsonClass(generateAdapter = true)
data class MealDto(
    @Json(name = "idMeal") val idMeal: String,
    @Json(name = "strMeal") val strMeal: String,
    @Json(name = "strCategory") val strCategory: String? = null,
    @Json(name = "strArea") val strArea: String? = null,
    @Json(name = "strInstructions") val strInstructions: String? = null,
    @Json(name = "strMealThumb") val strMealThumb: String? = null,
    @Json(name = "strTags") val strTags: String? = null,
    @Json(name = "strYoutube") val strYoutube: String? = null,
    @Json(name = "strSource") val strSource: String? = null,
    @Json(name = "strIngredient1") val strIngredient1: String? = null,
    @Json(name = "strIngredient2") val strIngredient2: String? = null,
    @Json(name = "strIngredient3") val strIngredient3: String? = null,
    @Json(name = "strIngredient4") val strIngredient4: String? = null,
    @Json(name = "strIngredient5") val strIngredient5: String? = null,
    @Json(name = "strIngredient6") val strIngredient6: String? = null,
    @Json(name = "strIngredient7") val strIngredient7: String? = null,
    @Json(name = "strIngredient8") val strIngredient8: String? = null,
    @Json(name = "strIngredient9") val strIngredient9: String? = null,
    @Json(name = "strIngredient10") val strIngredient10: String? = null,
    @Json(name = "strIngredient11") val strIngredient11: String? = null,
    @Json(name = "strIngredient12") val strIngredient12: String? = null,
    @Json(name = "strIngredient13") val strIngredient13: String? = null,
    @Json(name = "strIngredient14") val strIngredient14: String? = null,
    @Json(name = "strIngredient15") val strIngredient15: String? = null,
    @Json(name = "strIngredient16") val strIngredient16: String? = null,
    @Json(name = "strIngredient17") val strIngredient17: String? = null,
    @Json(name = "strIngredient18") val strIngredient18: String? = null,
    @Json(name = "strIngredient19") val strIngredient19: String? = null,
    @Json(name = "strIngredient20") val strIngredient20: String? = null,
    @Json(name = "strMeasure1") val strMeasure1: String? = null,
    @Json(name = "strMeasure2") val strMeasure2: String? = null,
    @Json(name = "strMeasure3") val strMeasure3: String? = null,
    @Json(name = "strMeasure4") val strMeasure4: String? = null,
    @Json(name = "strMeasure5") val strMeasure5: String? = null,
    @Json(name = "strMeasure6") val strMeasure6: String? = null,
    @Json(name = "strMeasure7") val strMeasure7: String? = null,
    @Json(name = "strMeasure8") val strMeasure8: String? = null,
    @Json(name = "strMeasure9") val strMeasure9: String? = null,
    @Json(name = "strMeasure10") val strMeasure10: String? = null,
    @Json(name = "strMeasure11") val strMeasure11: String? = null,
    @Json(name = "strMeasure12") val strMeasure12: String? = null,
    @Json(name = "strMeasure13") val strMeasure13: String? = null,
    @Json(name = "strMeasure14") val strMeasure14: String? = null,
    @Json(name = "strMeasure15") val strMeasure15: String? = null,
    @Json(name = "strMeasure16") val strMeasure16: String? = null,
    @Json(name = "strMeasure17") val strMeasure17: String? = null,
    @Json(name = "strMeasure18") val strMeasure18: String? = null,
    @Json(name = "strMeasure19") val strMeasure19: String? = null,
    @Json(name = "strMeasure20") val strMeasure20: String? = null
)

data class IngredientItem(
    val name: String,
    val measure: String
) {
    fun scaleMeasure(multiplier: Float): String {
        if (multiplier == 1.0f || measure.isBlank()) return measure
        val normalized = measure.trim()
            .replace("½", " 1/2")
            .replace("¼", " 1/4")
            .replace("¾", " 3/4")
            .replace("⅓", " 1/3")
            .replace("⅔", " 2/3")
            .replace("⅛", " 1/8")
            .trim()
            .replace(Regex("""\s+"""), " ")

        // Match mixed number ("1 1/2 cups"), fraction ("1/2 tsp"), or decimal/integer ("250g", "2.5 cups")
        val regex = Regex("""^(\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?)(.*)$""")
        val match = regex.find(normalized) ?: return measure
        val numStr = match.groupValues[1].trim()
        val unit = match.groupValues[2]

        val parsedVal = when {
            numStr.contains(" ") && numStr.contains("/") -> {
                val wholeAndFrac = numStr.split(" ")
                val whole = wholeAndFrac.getOrNull(0)?.toDoubleOrNull() ?: 0.0
                val fracParts = wholeAndFrac.getOrNull(1)?.split("/")
                val num = fracParts?.getOrNull(0)?.toDoubleOrNull() ?: 0.0
                val den = fracParts?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: 1.0
                whole + (num / den)
            }
            numStr.contains("/") -> {
                val parts = numStr.split("/")
                val numerator = parts.getOrNull(0)?.toDoubleOrNull() ?: 1.0
                val denominator = parts.getOrNull(1)?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: 1.0
                numerator / denominator
            }
            else -> numStr.toDoubleOrNull() ?: 1.0
        }

        val scaled = parsedVal * multiplier
        val rounded = kotlin.math.round(scaled * 10.0) / 10.0
        val formatted = if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", rounded)
        }
        return "$formatted$unit"
    }

    fun formatMeasure(multiplier: Float, system: MeasurementSystem): String {
        return MeasurementUnitConverter.formatMeasure(measure, multiplier, system)
    }
}

data class CookingStep(
    val stepNumber: Int,
    val instruction: String,
    val timerSeconds: Int? = null
)

data class Recipe(
    val id: String,
    val name: String,
    val category: String,
    val area: String,
    val instructions: String,
    val thumbnailUrl: String,
    val tags: List<String>,
    val youtubeUrl: String?,
    val sourceUrl: String?,
    val ingredients: List<IngredientItem>,
    val baseServings: Int = 4,
    val prepTimeMinutes: Int = 30,
    val difficulty: String = "Medium",
    val userNotes: String? = null,
    val nutrition: NutritionalBreakdown? = null,
    val isCustom: Boolean = false
) {
    val steps: List<CookingStep> by lazy {
        parseInstructions(instructions)
    }

    companion object {
        const val CUSTOM_ID_PREFIX = "custom_"

        fun isCustomId(id: String): Boolean = id.startsWith(CUSTOM_ID_PREFIX)

        fun parseInstructions(raw: String): List<CookingStep> {
            if (raw.isBlank()) {
                return listOf(CookingStep(1, ""))
            }
            // Split by step headers or newlines or double periods
            val rawSteps = raw
                .split(Regex("""(?:\r?\n\s*\r?\n)|(?:STEP\s+\d+:?)|(?:\d+\.\s+)"""))
                .map { it.trim() }
                .filter { it.length > 5 }

            val list = if (rawSteps.isEmpty()) {
                raw.split(Regex("""(?<=[.!?])\s+""")).map { it.trim() }.filter { it.isNotBlank() }
            } else rawSteps

            val finalList = if (list.isEmpty()) {
                listOf(raw.trim())
            } else list

            return finalList.mapIndexed { index, text ->
                // Detect timer hint e.g., "cook for 10 minutes" or "bake 25 mins"
                val timerMinutes = extractTimerMinutes(text)
                CookingStep(
                    stepNumber = index + 1,
                    instruction = text,
                    timerSeconds = timerMinutes?.times(60)
                )
            }
        }

        internal fun extractTimerMinutes(text: String): Int? {
            // Match combined "1 hour 30 minutes" / "1 hr 15 mins"
            val hourMinRegex = Regex(
                """(\d+)\s*(?:hrs?|hours?)\s*(?:and\s+)?(\d+)\s*(?:mins?|minutes?)""",
                RegexOption.IGNORE_CASE
            )
            hourMinRegex.find(text)?.let { match ->
                val hrs = match.groupValues[1].toIntOrNull() ?: 0
                val mins = match.groupValues[2].toIntOrNull() ?: 0
                val total = hrs * 60 + mins
                if (total > 0) return total
            }

            // Match minutes e.g., "10-15 minutes", "20 mins", "5 min"
            val minRegex = Regex(
                """(\d+)\s*(?:-|to|–)?\s*(\d+)?\s*(?:mins?|minutes?)\b""",
                RegexOption.IGNORE_CASE
            )
            minRegex.find(text)?.let { match ->
                val min = match.groupValues[1].toIntOrNull()
                val max = match.groupValues.getOrNull(2)?.toIntOrNull()
                val chosen = max ?: min
                if (chosen != null && chosen > 0) return chosen
            }

            // Match hours e.g., "1 hour", "1.5 hours", "1-2 hrs"
            val hourRegex = Regex(
                """(\d+(?:\.\d+)?)\s*(?:-|to|–)?\s*(\d+(?:\.\d+)?)?\s*(?:hrs?|hours?)\b""",
                RegexOption.IGNORE_CASE
            )
            hourRegex.find(text)?.let { match ->
                val minHrs = match.groupValues[1].toDoubleOrNull()
                val maxHrs = match.groupValues.getOrNull(2)?.toDoubleOrNull()
                val chosenHrs = maxHrs ?: minHrs
                val mins = chosenHrs?.let { kotlin.math.round(it * 60.0).toInt() }
                if (mins != null && mins > 0) return mins
            }

            return null
        }

        fun fromDto(dto: MealDto): Recipe {
            val ingredientsList = mutableListOf<IngredientItem>()
            val pairs = listOf(
                dto.strIngredient1 to dto.strMeasure1,
                dto.strIngredient2 to dto.strMeasure2,
                dto.strIngredient3 to dto.strMeasure3,
                dto.strIngredient4 to dto.strMeasure4,
                dto.strIngredient5 to dto.strMeasure5,
                dto.strIngredient6 to dto.strMeasure6,
                dto.strIngredient7 to dto.strMeasure7,
                dto.strIngredient8 to dto.strMeasure8,
                dto.strIngredient9 to dto.strMeasure9,
                dto.strIngredient10 to dto.strMeasure10,
                dto.strIngredient11 to dto.strMeasure11,
                dto.strIngredient12 to dto.strMeasure12,
                dto.strIngredient13 to dto.strMeasure13,
                dto.strIngredient14 to dto.strMeasure14,
                dto.strIngredient15 to dto.strMeasure15,
                dto.strIngredient16 to dto.strMeasure16,
                dto.strIngredient17 to dto.strMeasure17,
                dto.strIngredient18 to dto.strMeasure18,
                dto.strIngredient19 to dto.strMeasure19,
                dto.strIngredient20 to dto.strMeasure20
            )
            for ((ing, measure) in pairs) {
                if (!ing.isNullOrBlank()) {
                    ingredientsList.add(IngredientItem(ing.trim(), measure?.trim().orEmpty()))
                }
            }

            val tagsList = dto.strTags?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()

            // Estimate prep time based on ingredient count and text length
            val prepTime = when {
                ingredientsList.size > 12 -> 45
                ingredientsList.size > 7 -> 30
                else -> 20
            }

            val difficulty = when {
                ingredientsList.size > 10 || (dto.strInstructions?.length ?: 0) > 800 -> "Advanced"
                ingredientsList.size > 5 -> "Intermediate"
                else -> "Easy"
            }

            return Recipe(
                id = dto.idMeal,
                name = dto.strMeal,
                category = dto.strCategory ?: "General",
                area = dto.strArea ?: "International",
                instructions = dto.strInstructions.orEmpty(),
                thumbnailUrl = dto.strMealThumb.orEmpty(),
                tags = tagsList,
                youtubeUrl = dto.strYoutube?.takeIf { it.isNotBlank() },
                sourceUrl = dto.strSource?.takeIf { it.isNotBlank() },
                ingredients = ingredientsList,
                baseServings = 4,
                prepTimeMinutes = prepTime,
                difficulty = difficulty
            )
        }
    }
}
