package com.example.data.model

import kotlin.math.roundToInt

/**
 * Structured nutritional breakdown for a single serving of a recipe,
 * parsed directly from API nutrition payloads when available.
 */
data class NutritionalBreakdown(
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val fiberGrams: Int? = null,
    val sugarGrams: Int? = null,
    val sodiumMg: Int? = null,
    val saturatedFatGrams: Int? = null,
    val caloriesDailyValuePercent: Int? = null,
    val caloricBreakdownProteinPercent: Float? = null,
    val caloricBreakdownCarbsPercent: Float? = null,
    val caloricBreakdownFatPercent: Float? = null,
    val servingWeightGrams: Int? = null
) {
    val proteinCalories: Int get() = proteinGrams * 4
    val carbsCalories: Int get() = carbsGrams * 4
    val fatCalories: Int get() = fatGrams * 9
    val totalMacroCalories: Int get() = (proteinCalories + carbsCalories + fatCalories).coerceAtLeast(1)

    val netCarbsGrams: Int?
        get() = fiberGrams?.let { (carbsGrams - it).coerceAtLeast(0) }

    val dailyCaloriePercent: Int
        get() = caloriesDailyValuePercent ?: ((calories.toFloat() / DEFAULT_DAILY_CALORIE_TARGET) * 100f).roundToInt()

    val proteinRatio: Float
        get() = normalizedCaloricBreakdown()?.first
            ?: (proteinCalories.toFloat() / totalMacroCalories).coerceIn(0f, 1f)

    val carbsRatio: Float
        get() = normalizedCaloricBreakdown()?.second
            ?: (carbsCalories.toFloat() / totalMacroCalories).coerceIn(0f, 1f)

    val fatRatio: Float
        get() = normalizedCaloricBreakdown()?.third
            ?: (fatCalories.toFloat() / totalMacroCalories).coerceIn(0f, 1f)

    private fun normalizedCaloricBreakdown(): Triple<Float, Float, Float>? {
        val p = caloricBreakdownProteinPercent ?: return null
        val c = caloricBreakdownCarbsPercent ?: return null
        val f = caloricBreakdownFatPercent ?: return null
        val sum = p + c + f
        if (sum <= 0f) return null
        return Triple(
            (p / sum).coerceIn(0f, 1f),
            (c / sum).coerceIn(0f, 1f),
            (f / sum).coerceIn(0f, 1f)
        )
    }

    fun scaleFor(multiplier: Float): NutritionalBreakdown {
        if (multiplier == 1.0f || multiplier <= 0f) return this
        return NutritionalBreakdown(
            calories = (calories * multiplier).roundToInt().coerceAtLeast(0),
            proteinGrams = (proteinGrams * multiplier).roundToInt().coerceAtLeast(0),
            carbsGrams = (carbsGrams * multiplier).roundToInt().coerceAtLeast(0),
            fatGrams = (fatGrams * multiplier).roundToInt().coerceAtLeast(0),
            fiberGrams = fiberGrams?.let { (it * multiplier).roundToInt().coerceAtLeast(0) },
            sugarGrams = sugarGrams?.let { (it * multiplier).roundToInt().coerceAtLeast(0) },
            sodiumMg = sodiumMg?.let { (it * multiplier).roundToInt().coerceAtLeast(0) },
            saturatedFatGrams = saturatedFatGrams?.let { (it * multiplier).roundToInt().coerceAtLeast(0) },
            caloriesDailyValuePercent = caloriesDailyValuePercent?.let { (it * multiplier).roundToInt().coerceAtLeast(0) },
            caloricBreakdownProteinPercent = caloricBreakdownProteinPercent,
            caloricBreakdownCarbsPercent = caloricBreakdownCarbsPercent,
            caloricBreakdownFatPercent = caloricBreakdownFatPercent,
            servingWeightGrams = servingWeightGrams?.let { (it * multiplier).roundToInt().coerceAtLeast(0) }
        )
    }

    companion object {
        private const val DEFAULT_DAILY_CALORIE_TARGET = 2000f

        /**
         * Parses nutritional breakdown from a Spoonacular API nutrition payload.
         * Falls back to structured nutrient values embedded in Spoonacular's summary text
         * only when the nutrition object is omitted. Returns null when no API nutrition data exists.
         */
        fun fromSpoonacular(
            dto: SpoonacularNutritionDto?,
            summaryHtml: String? = null
        ): NutritionalBreakdown? {
            if (dto != null && !dto.nutrients.isNullOrEmpty()) {
                val nutrients = dto.nutrients
                val caloriesDto = findNutrient(nutrients, "calories")
                val proteinDto = findNutrient(nutrients, "protein")
                val carbsDto = findNutrient(nutrients, "carbohydrates", "net carbohydrates")
                val fatDto = findNutrient(nutrients, "fat")
                val fiberDto = findNutrient(nutrients, "fiber")
                val sugarDto = findNutrient(nutrients, "sugar")
                val sodiumDto = findNutrient(nutrients, "sodium")
                val satFatDto = findNutrient(nutrients, "saturated fat")

                val calories = caloriesDto?.amount?.roundToInt()?.coerceAtLeast(0) ?: 0
                val protein = proteinDto?.toGrams() ?: 0
                val carbs = carbsDto?.toGrams() ?: 0
                val fat = fatDto?.toGrams() ?: 0

                if (calories > 0 || protein > 0 || carbs > 0 || fat > 0) {
                    val weightGrams = dto.weightPerServing?.let { weight ->
                        val amt = weight.amount ?: return@let null
                        if (amt <= 0) return@let null
                        when (weight.unit?.trim()?.lowercase()) {
                            "g", "grams", "gram", "ml", null, "" -> amt
                            else -> null
                        }
                    }

                    return NutritionalBreakdown(
                        calories = calories,
                        proteinGrams = protein,
                        carbsGrams = carbs,
                        fatGrams = fat,
                        fiberGrams = fiberDto?.toGrams(),
                        sugarGrams = sugarDto?.toGrams(),
                        sodiumMg = sodiumDto?.toMilligrams(),
                        saturatedFatGrams = satFatDto?.toGrams(),
                        caloriesDailyValuePercent = caloriesDto?.percentOfDailyNeeds?.roundToInt()?.coerceAtLeast(0),
                        caloricBreakdownProteinPercent = dto.caloricBreakdown?.percentProtein?.toFloat(),
                        caloricBreakdownCarbsPercent = dto.caloricBreakdown?.percentCarbs?.toFloat(),
                        caloricBreakdownFatPercent = dto.caloricBreakdown?.percentFat?.toFloat(),
                        servingWeightGrams = weightGrams
                    )
                }
            }

            if (!summaryHtml.isNullOrBlank()) {
                return parseFromSummaryText(summaryHtml)
            }

            return null
        }

        private fun findNutrient(
            nutrients: List<SpoonacularNutrientDto>,
            vararg names: String
        ): SpoonacularNutrientDto? {
            for (target in names) {
                val match = nutrients.firstOrNull { it.name?.trim().equals(target, ignoreCase = true) }
                if (match != null) return match
            }
            return null
        }

        private fun SpoonacularNutrientDto.toGrams(): Int? {
            val raw = amount ?: return null
            val grams = when (unit?.trim()?.lowercase()) {
                "mg" -> raw / 1000.0
                "kg" -> raw * 1000.0
                else -> raw
            }
            return grams.roundToInt().coerceAtLeast(0)
        }

        private fun SpoonacularNutrientDto.toMilligrams(): Int? {
            val raw = amount ?: return null
            val mg = when (unit?.trim()?.lowercase()) {
                "g" -> raw * 1000.0
                "µg", "ug", "mcg" -> raw / 1000.0
                else -> raw
            }
            return mg.roundToInt().coerceAtLeast(0)
        }

        private fun parseFromSummaryText(summaryHtml: String): NutritionalBreakdown? {
            val plain = summaryHtml.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ")
            val calories = Regex("""(\d+)\s*calories""", RegexOption.IGNORE_CASE)
                .find(plain)?.groupValues?.get(1)?.toIntOrNull()
            val protein = Regex("""(\d+)\s*g\s+of\s+protein""", RegexOption.IGNORE_CASE)
                .find(plain)?.groupValues?.get(1)?.toIntOrNull()
            val fat = Regex("""(\d+)\s*g\s+of\s+fat""", RegexOption.IGNORE_CASE)
                .find(plain)?.groupValues?.get(1)?.toIntOrNull()
            val carbs = Regex("""(\d+)\s*g\s+of\s+carbs?""", RegexOption.IGNORE_CASE)
                .find(plain)?.groupValues?.get(1)?.toIntOrNull()

            if (calories == null && protein == null && fat == null && carbs == null) {
                return null
            }

            val calVal = calories ?: 0
            val protVal = protein ?: 0
            val fatVal = fat ?: 0
            // Derive carbs from remaining calories only when calories + protein + fat are reported and carbs omitted
            val carbsVal = carbs ?: if (calVal > 0 && (protVal > 0 || fatVal > 0)) {
                ((calVal - (protVal * 4 + fatVal * 9)) / 4).coerceAtLeast(0)
            } else {
                0
            }

            if (calVal <= 0 && protVal <= 0 && carbsVal <= 0 && fatVal <= 0) return null

            return NutritionalBreakdown(
                calories = calVal,
                proteinGrams = protVal,
                carbsGrams = carbsVal,
                fatGrams = fatVal
            )
        }
    }
}
