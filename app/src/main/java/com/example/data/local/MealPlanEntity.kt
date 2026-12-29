package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.IngredientItem
import com.example.data.model.NutritionalBreakdown
import com.example.data.model.Recipe
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MealSlot(val sortOrder: Int) {
    BREAKFAST(0),
    LUNCH(1),
    DINNER(2);

    companion object {
        fun fromStoredName(raw: String?): MealSlot {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DINNER
        }
    }
}

enum class CookbookSection {
    SAVED,
    MEAL_PLAN,
    JOURNAL
}

data class PlannerDayInfo(
    val dateKey: String,
    val dayOfWeekShort: String,
    val dayOfMonth: Int,
    val fullDateLabel: String,
    val isToday: Boolean
)

object MealPlanDateUtils {

    private fun isoFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        return isoFormat().format(Date(nowMillis))
    }

    /**
     * Returns the 7 days (Monday through Sunday) for the week shifted by [weekOffset]
     * from the current week (0 = this week, 1 = next week, -1 = previous week).
     */
    fun getWeekDays(
        weekOffset: Int = 0,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<PlannerDayInfo> {
        val today = todayKey(nowMillis)
        val cal = Calendar.getInstance(locale).apply {
            timeInMillis = nowMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // Move to Monday of current week
            val dow = get(Calendar.DAY_OF_WEEK)
            val daysFromMonday = when (dow) {
                Calendar.SUNDAY -> 6
                else -> dow - Calendar.MONDAY
            }
            add(Calendar.DAY_OF_YEAR, -daysFromMonday + (weekOffset * 7))
        }

        val dayNameFmt = SimpleDateFormat("EEE", locale)
        val fullFmt = SimpleDateFormat("EEE, MMM d", locale)
        val iso = isoFormat()

        return List(7) {
            val date = cal.time
            val key = iso.format(date)
            val info = PlannerDayInfo(
                dateKey = key,
                dayOfWeekShort = dayNameFmt.format(date),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                fullDateLabel = fullFmt.format(date),
                isToday = key == today
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            info
        }
    }

    /**
     * Returns the next [count] days starting from today (used by quick-schedule picker in Recipe Detail).
     */
    fun getUpcomingDays(
        count: Int = 7,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<PlannerDayInfo> {
        val today = todayKey(nowMillis)
        val cal = Calendar.getInstance(locale).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayNameFmt = SimpleDateFormat("EEE", locale)
        val fullFmt = SimpleDateFormat("EEE, MMM d", locale)
        val iso = isoFormat()

        return List(count) {
            val date = cal.time
            val key = iso.format(date)
            val info = PlannerDayInfo(
                dateKey = key,
                dayOfWeekShort = dayNameFmt.format(date),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                fullDateLabel = fullFmt.format(date),
                isToday = key == today
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            info
        }
    }

    fun formatWeekRangeLabel(
        days: List<PlannerDayInfo>,
        locale: Locale = Locale.getDefault()
    ): String {
        if (days.isEmpty()) return ""
        val iso = isoFormat()
        val shortMonthDay = SimpleDateFormat("MMM d", locale)
        val startDate = runCatching { iso.parse(days.first().dateKey) }.getOrNull()
        val endDate = runCatching { iso.parse(days.last().dateKey) }.getOrNull()
        if (startDate == null || endDate == null) return "${days.first().dateKey} – ${days.last().dateKey}"
        return "${shortMonthDay.format(startDate)} – ${shortMonthDay.format(endDate)}"
    }
}

@Entity(tableName = "meal_plan_entries")
data class MealPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateKey: String,
    val mealSlot: String,
    val recipeId: String,
    val recipeName: String,
    val recipeThumbnailUrl: String,
    val recipeCategory: String,
    val recipeArea: String,
    val recipeInstructions: String,
    val ingredientsCsv: String,
    val measuresCsv: String,
    val baseServings: Int = 4,
    val plannedServings: Int = 4,
    val calories: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
) {
    val slot: MealSlot
        get() = MealSlot.fromStoredName(mealSlot)

    val servingMultiplier: Float
        get() = plannedServings.coerceAtLeast(1).toFloat() / baseServings.coerceAtLeast(1).toFloat()

    val scaledCalories: Int
        get() = if (calories > 0) (calories * servingMultiplier).toInt() else 0

    fun toRecipe(): Recipe {
        val ingList = ingredientsCsv.split("||").filter { it.isNotBlank() }
        val measList = measuresCsv.split("||")
        val ingredients = ingList.mapIndexed { index, name ->
            IngredientItem(name, measList.getOrElse(index) { "" })
        }
        val prepTime = when {
            ingredients.size > 12 -> 45
            ingredients.size > 7 -> 30
            else -> 20
        }
        val diff = when {
            ingredients.size > 10 || recipeInstructions.length > 800 -> "Advanced"
            ingredients.size > 5 -> "Intermediate"
            else -> "Easy"
        }
        return Recipe(
            id = recipeId,
            name = recipeName,
            category = recipeCategory,
            area = recipeArea,
            instructions = recipeInstructions,
            thumbnailUrl = recipeThumbnailUrl,
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = ingredients,
            baseServings = baseServings.coerceAtLeast(1),
            prepTimeMinutes = prepTime,
            difficulty = diff,
            nutrition = if (calories > 0) NutritionalBreakdown(calories = calories, proteinGrams = 0, carbsGrams = 0, fatGrams = 0) else null
        )
    }

    companion object {
        fun fromRecipe(
            recipe: Recipe,
            dateKey: String,
            slot: MealSlot,
            plannedServings: Int
        ): MealPlanEntity {
            return MealPlanEntity(
                dateKey = dateKey,
                mealSlot = slot.name,
                recipeId = recipe.id,
                recipeName = recipe.name,
                recipeThumbnailUrl = recipe.thumbnailUrl,
                recipeCategory = recipe.category,
                recipeArea = recipe.area,
                recipeInstructions = recipe.instructions,
                ingredientsCsv = recipe.ingredients.joinToString("||") { it.name },
                measuresCsv = recipe.ingredients.joinToString("||") { it.measure },
                baseServings = recipe.baseServings.coerceAtLeast(1),
                plannedServings = plannedServings.coerceIn(1, 16),
                calories = recipe.nutrition?.calories ?: 0,
                addedAt = System.currentTimeMillis()
            )
        }
    }
}
