package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.CookbookSection
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.MealPlanDao
import com.example.data.local.MealPlanDateUtils
import com.example.data.local.MealPlanEntity
import com.example.data.local.MealSlot
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.NutritionalBreakdown
import com.example.data.model.Recipe
import com.example.data.repository.GroceryRepository
import com.example.data.repository.MealPlanRepository
import com.example.ui.screens.CookbookScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MealPlannerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `meal plan date utils computes monday-sunday week ranges and shifts offsets accurately`() {
        // Fixed Wednesday, 2026-04-15 12:00 local time
        val cal = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.APRIL, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fixedNow = cal.timeInMillis

        val thisWeek = MealPlanDateUtils.getWeekDays(weekOffset = 0, locale = Locale.US, nowMillis = fixedNow)
        assertEquals(7, thisWeek.size)
        assertEquals("2026-04-13", thisWeek.first().dateKey) // Monday
        assertEquals("2026-04-19", thisWeek.last().dateKey)  // Sunday
        assertEquals(1, thisWeek.count { it.isToday })
        assertTrue(thisWeek[2].isToday) // Wednesday Apr 15

        val nextWeek = MealPlanDateUtils.getWeekDays(weekOffset = 1, locale = Locale.US, nowMillis = fixedNow)
        assertEquals("2026-04-20", nextWeek.first().dateKey)
        assertEquals("2026-04-26", nextWeek.last().dateKey)
        assertEquals(0, nextWeek.count { it.isToday })

        val rangeLabel = MealPlanDateUtils.formatWeekRangeLabel(thisWeek, Locale.US)
        assertEquals("Apr 13 – Apr 19", rangeLabel)

        val upcoming = MealPlanDateUtils.getUpcomingDays(count = 5, locale = Locale.US, nowMillis = fixedNow)
        assertEquals(5, upcoming.size)
        assertEquals("2026-04-15", upcoming.first().dateKey)
        assertTrue(upcoming.first().isToday)
        assertEquals("2026-04-19", upcoming.last().dateKey)
    }

    @Test
    fun `meal plan repository schedules meals, updates servings, and consolidates scaled ingredients into grocery list`() = runTest {
        val mealPlanDao = FakeMealPlanDao()
        val groceryDao = FakeGroceryDao()
        val groceryRepository = GroceryRepository(groceryDao)
        val mealPlanRepository = MealPlanRepository(mealPlanDao, groceryRepository)

        val pastaRecipe = Recipe(
            id = "mp_1",
            name = "Garlic Butter Pasta",
            category = "Pasta",
            area = "Italian",
            instructions = "Boil pasta and toss with garlic butter.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Garlic", "2 cloves"),
                IngredientItem("Butter", "100g")
            ),
            baseServings = 2,
            nutrition = NutritionalBreakdown(calories = 420, proteinGrams = 12, carbsGrams = 56, fatGrams = 16)
        )
        val soupRecipe = Recipe(
            id = "mp_2",
            name = "Roasted Garlic Soup",
            category = "Starter",
            area = "French",
            instructions = "Simmer garlic in broth.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Garlic", "3 cloves"),
                IngredientItem("Butter", "2 oz")
            ),
            baseServings = 2
        )

        val firstId = mealPlanRepository.scheduleRecipe(pastaRecipe, "2026-04-15", MealSlot.DINNER, plannedServings = 2)
        mealPlanRepository.scheduleRecipe(soupRecipe, "2026-04-16", MealSlot.LUNCH, plannedServings = 2)

        // Scale first meal from 2 -> 4 servings (2x multiplier: 4 cloves garlic, 200g butter)
        mealPlanRepository.updatePlannedServings(firstId, 4)

        val scheduled = mealPlanDao.getAllEntriesSnapshot()
        assertEquals(2, scheduled.size)
        assertEquals(4, scheduled.first { it.id == firstId }.plannedServings)
        assertEquals(840, scheduled.first { it.id == firstId }.scaledCalories)

        val processedCount = mealPlanRepository.addEntriesToGrocery(scheduled, MeasurementSystem.METRIC)
        assertEquals(4, processedCount)

        val groceryItems = groceryDao.getAllItemsSnapshot()
        assertEquals(2, groceryItems.size)
        val garlic = groceryItems.first { it.normalizedKey == "garlic" }
        assertEquals("7 cloves", garlic.measureText)
        assertEquals("Garlic Butter Pasta • Roasted Garlic Soup", garlic.recipeName)

        val butter = groceryItems.first { it.normalizedKey == "butter" }
        // 200g + 2 oz (~56.7g) = 257 g
        assertEquals("257 g", butter.measureText)
    }

    @Test
    fun `local backup manager v2 exports and restores meal plan entries with deduplication`() = runTest {
        val srcRecipes = FakeRecipeDao()
        val srcGrocery = FakeGroceryDao()
        val srcPlans = FakeMealPlanDao()

        srcPlans.insertEntry(
            MealPlanEntity(
                dateKey = "2026-04-15",
                mealSlot = MealSlot.DINNER.name,
                recipeId = "mp_99",
                recipeName = "Lemon Salmon",
                recipeThumbnailUrl = "https://example.com/salmon.jpg",
                recipeCategory = "Seafood",
                recipeArea = "Mediterranean",
                recipeInstructions = "Roast salmon with lemon.",
                ingredientsCsv = "Salmon||Lemon",
                measuresCsv = "400g||1",
                baseServings = 2,
                plannedServings = 4,
                calories = 510
            )
        )

        val json = LocalBackupManager.exportBackupJson(srcRecipes, srcGrocery, srcPlans)
        assertTrue(json.contains("\"version\": 11"))
        assertTrue(json.contains("\"mealPlanEntries\""))
        assertTrue(json.contains("Lemon Salmon"))

        val dstRecipes = FakeRecipeDao()
        val dstGrocery = FakeGroceryDao()
        val dstPlans = FakeMealPlanDao()

        val firstRestore = LocalBackupManager.importBackupJson(json, dstRecipes, dstGrocery, dstPlans)
        assertTrue(firstRestore.isSuccess)
        assertEquals(1, firstRestore.getOrThrow().restoredMealPlans)
        val restored = dstPlans.getAllEntriesSnapshot()
        assertEquals(1, restored.size)
        assertEquals("Lemon Salmon", restored.first().recipeName)
        assertEquals(4, restored.first().plannedServings)
        assertEquals("2026-04-15", restored.first().dateKey)

        // Re-importing same backup must not create duplicate meal plans
        val secondRestore = LocalBackupManager.importBackupJson(json, dstRecipes, dstGrocery, dstPlans)
        assertTrue(secondRestore.isSuccess)
        assertEquals(0, secondRestore.getOrThrow().restoredMealPlans)
        assertEquals(1, dstPlans.getAllEntriesSnapshot().size)
    }

    @Test
    fun `cookbook screen switches to meal plan, adjusts planned servings, and sends week to grocery`() {
        val todayKey = MealPlanDateUtils.todayKey()
        val plannedMeal = MealPlanEntity(
            id = 42L,
            dateKey = todayKey,
            mealSlot = MealSlot.DINNER.name,
            recipeId = "r_salmon",
            recipeName = "Herb Crusted Salmon",
            recipeThumbnailUrl = "",
            recipeCategory = "Seafood",
            recipeArea = "British",
            recipeInstructions = "Bake salmon.",
            ingredientsCsv = "Salmon||Dill",
            measuresCsv = "400g||2 tbsp",
            baseServings = 2,
            plannedServings = 2,
            calories = 450
        )

        var groceryAddedEntriesCount = 0

        composeTestRule.setContent {
            var activeSection by remember { mutableStateOf(CookbookSection.SAVED) }
            var entries by remember { mutableStateOf(listOf(plannedMeal)) }

            MyApplicationTheme {
                CookbookScreen(
                    savedRecipes = emptyList(),
                    onRecipeClick = {},
                    onStartCooking = {},
                    onRemoveRecipe = {},
                    onExploreClick = {},
                    activeSection = activeSection,
                    onSectionChange = { activeSection = it },
                    mealPlanEntries = entries,
                    plannerWeekOffset = 0,
                    plannerSelectedDateKey = todayKey,
                    onUpdatePlannedServings = { id, newSrv ->
                        entries = entries.map { if (it.id == id) it.copy(plannedServings = newSrv) else it }
                    },
                    onAddMealPlanToGrocery = { list -> groceryAddedEntriesCount = list.size }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_cookbook_saved").assertIsSelected()

        // Switch to Meal Plan tab inside Cookbook
        composeTestRule.onNodeWithTag("tab_cookbook_meal_plan").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_cookbook_meal_plan").assertIsSelected()

        val plannerList = composeTestRule.onNodeWithTag("meal_planner_list")
        plannerList.performScrollToNode(hasTestTag("meal_slot_card_DINNER"))
        composeTestRule.onNodeWithText("Herb Crusted Salmon").assertExists()
        composeTestRule.onNodeWithText("2 srv").assertExists()

        // Increment planned servings inline from 2 -> 3
        composeTestRule.onNodeWithTag("btn_planned_srv_plus_42").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("3 srv").assertExists()

        // Scroll back up to "Add week to Grocery" button and click
        plannerList.performScrollToNode(hasTestTag("btn_plan_week_to_grocery"))
        composeTestRule.onNodeWithTag("btn_plan_week_to_grocery").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, groceryAddedEntriesCount)
    }

    @Test
    fun `recipe detail plan meal button opens schedule sheet and confirms meal plan`() {
        val sampleRecipe = Recipe(
            id = "detail_plan_1",
            name = "Shakshuka",
            category = "Vegetarian",
            area = "Middle Eastern",
            instructions = "Simmer tomatoes and poach eggs.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(IngredientItem("Eggs", "4"), IngredientItem("Tomatoes", "400g")),
            baseServings = 2
        )

        var scheduledDate = ""
        var scheduledSlot: MealSlot? = null
        var scheduledServings = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = sampleRecipe,
                    currentServings = 3,
                    measurementSystem = MeasurementSystem.METRIC,
                    isBookmarked = false,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onMeasurementSystemChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onScheduleMeal = { dateKey, slot, srv ->
                        scheduledDate = dateKey
                        scheduledSlot = slot
                        scheduledServings = srv
                    },
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val detailList = composeTestRule.onNodeWithTag("recipe_detail_list")
        detailList.performScrollToNode(hasTestTag("btn_detail_plan_meal"))
        composeTestRule.onNodeWithTag("btn_detail_plan_meal").performClick()
        composeTestRule.waitForIdle()

        // Select Lunch slot and increment servings from 3 -> 4
        composeTestRule.onNodeWithTag("plan_sheet_slot_LUNCH").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("plan_sheet_srv_plus").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_confirm_plan_meal").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(MealPlanDateUtils.todayKey(), scheduledDate)
        assertEquals(MealSlot.LUNCH, scheduledSlot)
        assertEquals(4, scheduledServings)
    }

    private class FakeMealPlanDao : MealPlanDao {
        private var nextId = 1L
        private val state = MutableStateFlow<List<MealPlanEntity>>(emptyList())

        override fun getAllEntries(): Flow<List<MealPlanEntity>> = state

        override suspend fun getAllEntriesSnapshot(): List<MealPlanEntity> = state.value

        override suspend fun insertEntry(entry: MealPlanEntity): Long {
            val id = if (entry.id == 0L) nextId++ else entry.id
            val stored = entry.copy(id = id)
            state.value = state.value.filterNot { it.id == id } + stored
            return id
        }

        override suspend fun insertEntries(entries: List<MealPlanEntity>) {
            entries.forEach { insertEntry(it) }
        }

        override suspend fun updateServings(id: Long, servings: Int) {
            state.value = state.value.map { if (it.id == id) it.copy(plannedServings = servings) else it }
        }

        override suspend fun deleteById(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteForDateRange(startDateKey: String, endDateKey: String) {
            state.value = state.value.filterNot { it.dateKey >= startDateKey && it.dateKey <= endDateKey }
        }

        override suspend fun deleteAllEntries() {
            state.value = emptyList()
        }
    }

    private class FakeGroceryDao : GroceryDao {
        private var nextId = 1L
        private val state = MutableStateFlow<List<GroceryItemEntity>>(emptyList())

        override fun getAllItems(): Flow<List<GroceryItemEntity>> = state

        override suspend fun getAllItemsSnapshot(): List<GroceryItemEntity> = state.value

        override suspend fun findUncheckedByNormalizedKey(key: String): GroceryItemEntity? =
            state.value.firstOrNull { it.normalizedKey == key && !it.isChecked }

        override suspend fun insertItem(item: GroceryItemEntity): Long {
            val id = if (item.id == 0L) nextId++ else item.id
            val stored = item.copy(id = id)
            state.value = state.value.filterNot { it.id == id } + stored
            return id
        }

        override suspend fun insertItems(items: List<GroceryItemEntity>) {
            items.forEach { insertItem(it) }
        }

        override suspend fun updateItem(item: GroceryItemEntity) {
            state.value = state.value.map { if (it.id == item.id) item else it }
        }

        override suspend fun setChecked(id: Long, checked: Boolean) {
            state.value = state.value.map { if (it.id == id) it.copy(isChecked = checked) else it }
        }

        override suspend fun deleteById(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteCheckedItems() {
            state.value = state.value.filterNot { it.isChecked }
        }

        override suspend fun deleteAllItems() {
            state.value = emptyList()
        }
    }

    private class FakeRecipeDao : RecipeDao {
        private val state = MutableStateFlow<List<SavedRecipeEntity>>(emptyList())

        override fun getAllSavedRecipes(): Flow<List<SavedRecipeEntity>> = state

        override fun getSavedRecipeById(id: String): Flow<SavedRecipeEntity?> =
            state.map { list -> list.firstOrNull { it.idMeal == id } }

        override fun isRecipeSaved(id: String): Flow<Boolean> =
            state.map { list -> list.any { it.idMeal == id } }

        override suspend fun insertSavedRecipe(recipe: SavedRecipeEntity) {
            state.value = state.value.filterNot { it.idMeal == recipe.idMeal } + recipe
        }

        override suspend fun deleteSavedRecipeById(id: String) {
            state.value = state.value.filterNot { it.idMeal == id }
        }

        override suspend fun updateUserNotes(id: String, notes: String) {
            state.value = state.value.map { if (it.idMeal == id) it.copy(userNotes = notes) else it }
        }
    }
}
