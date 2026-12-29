package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryFilter
import com.example.data.local.PantryItemEntity
import com.example.data.local.PantryRescueDao
import com.example.data.local.PantryRescueLogEntity
import com.example.data.local.PantryRescueOutcome
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.DietaryPreference
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.PantryRescueEngine
import com.example.data.model.Recipe
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.DiscoverPantryRescueBanner
import com.example.ui.components.PantryAlertSettingsSheet
import com.example.ui.components.PantryContent
import com.example.ui.screens.CookbookScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PantryRescueTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun spinachPastaRecipe(): Recipe = Recipe(
        id = "r_spinach_pasta",
        name = "Spinach Garlic Pasta",
        category = "Pasta",
        area = "Italian",
        instructions = "1. Cook pasta.\n\n2. Wilt spinach with garlic.",
        thumbnailUrl = "",
        tags = emptyList(),
        youtubeUrl = null,
        sourceUrl = null,
        ingredients = listOf(
            IngredientItem("Baby spinach", "100 g"),
            IngredientItem("Whole milk", "1 cup"),
            IngredientItem("Garlic", "2 cloves")
        ),
        baseServings = 2,
        prepTimeMinutes = 15,
        difficulty = "Easy"
    )

    private fun tomatoSoupRecipe(): Recipe = Recipe(
        id = "r_tomato_soup",
        name = "Roasted Tomato Soup",
        category = "Starter",
        area = "American",
        instructions = "1. Roast tomatoes.\n\n2. Blend smoothly.",
        thumbnailUrl = "",
        tags = emptyList(),
        youtubeUrl = null,
        sourceUrl = null,
        ingredients = listOf(
            IngredientItem("Roma tomatoes", "400 g"),
            IngredientItem("Garlic", "3 cloves")
        ),
        baseServings = 4,
        prepTimeMinutes = 30,
        difficulty = "Easy"
    )

    @Test
    fun rescueEngine_prioritizesExpiringMatchesMatchesTokensAndHonorsSwaps() {
        val now = System.currentTimeMillis()
        val pantry = listOf(
            PantryItemEntity(
                id = 1,
                name = "Fresh Spinach",
                normalizedKey = "fresh spinach",
                aisle = "PRODUCE",
                expiryDateKey = PantryDateUtils.plusDaysKey(1, now)
            ),
            PantryItemEntity(
                id = 2,
                name = "Tomatoes",
                normalizedKey = "tomatoes",
                aisle = "PRODUCE",
                expiryDateKey = PantryDateUtils.plusDaysKey(10, now)
            ),
            PantryItemEntity(
                id = 3,
                name = "Garlic",
                normalizedKey = "garlic",
                aisle = "PRODUCE",
                expiryDateKey = PantryDateUtils.plusDaysKey(20, now)
            ),
            PantryItemEntity(
                id = 4,
                name = "Oat milk",
                normalizedKey = "oat milk",
                aisle = "DAIRY",
                expiryDateKey = PantryDateUtils.plusDaysKey(5, now)
            )
        )

        val health = PantryRescueEngine.summarizeHealth(pantry, warningWindowDays = 2, nowMillis = now)
        assertEquals(1, health.expiringSoonItems.size)
        assertEquals("Fresh Spinach", health.expiringSoonItems.first().name)

        // Expanded window (5 days) includes Oat milk too
        val expanded = PantryRescueEngine.summarizeHealth(pantry, warningWindowDays = 5, nowMillis = now)
        assertEquals(2, expanded.expiringSoonItems.size)

        // Swapping Whole milk -> Oat milk makes Spinach Garlic Pasta 100% ready & DAIRY_FREE compatible
        val ranked = PantryRescueEngine.rankRescueRecipes(
            pantryItems = pantry,
            candidateRecipes = listOf(tomatoSoupRecipe(), spinachPastaRecipe()),
            warningWindowDays = 2,
            dietaryProfile = UserDietaryProfile(activePreferences = setOf(DietaryPreference.DAIRY_FREE)),
            swapsByRecipeId = mapOf("r_spinach_pasta" to mapOf("whole milk" to "Oat milk")),
            preferDietaryCompatible = true,
            nowMillis = now
        )
        assertEquals(2, ranked.size)
        assertEquals("r_spinach_pasta", ranked.first().recipe.id)
        assertTrue(ranked.first().hasExpiringMatch)
        assertTrue(ranked.first().isReadyToCook)
        assertTrue(ranked.first().isDietaryCompatible)

        // Waste stats calculation
        val stats = PantryRescueEngine.computeStats(
            logs = listOf(
                PantryRescueLogEntity(id = 1, itemName = "Spinach", normalizedKey = "spinach", outcome = PantryRescueOutcome.RESCUED, loggedAt = now),
                PantryRescueLogEntity(id = 2, itemName = "Milk", normalizedKey = "milk", outcome = PantryRescueOutcome.RESCUED, loggedAt = now),
                PantryRescueLogEntity(id = 3, itemName = "Lettuce", normalizedKey = "lettuce", outcome = PantryRescueOutcome.DISCARDED, loggedAt = now)
            ),
            nowMillis = now
        )
        assertEquals(2, stats.totalRescued)
        assertEquals(1, stats.totalDiscarded)
        assertEquals(66, stats.rescueRatePercent)
    }

    @Test
    fun localBackupV11_roundTripsPantryRescuePrefsAndLogsIdempotentlyAndReadsV10() = runBlocking {
        val srcRecipes = RescueTestRecipeDao()
        val srcGrocery = RescueTestGroceryDao()
        val srcRescue = FakePantryRescueDao()

        srcRescue.upsertPreferences(
            PantryAlertPreferencesEntity(
                warningWindowDays = 5,
                alertsEnabled = true,
                preferDietaryCompatible = false,
                dailyNotificationsEnabled = true,
                lastNotifiedDateKey = "2026-12-29",
                updatedAt = 1_700_000_000_000L
            )
        )
        srcRescue.insertLog(
            PantryRescueLogEntity(
                itemName = "Baby Spinach",
                normalizedKey = "baby spinach",
                aisle = "PRODUCE",
                outcome = PantryRescueOutcome.RESCUED,
                recipeId = "r_spinach_pasta",
                recipeName = "Spinach Garlic Pasta",
                daysUntilExpiryAtAction = 1,
                loggedAt = 1_700_000_001_000L
            )
        )

        val json = LocalBackupManager.exportBackupJson(
            recipeDao = srcRecipes,
            groceryDao = srcGrocery,
            pantryRescueDao = srcRescue
        )
        assertTrue(json.contains("\"version\": 11"))
        assertTrue(json.contains("\"pantryAlertPreferences\""))
        assertTrue(json.contains("\"pantryRescueLogs\""))
        assertTrue(json.contains("Baby Spinach"))

        val dstRecipes = RescueTestRecipeDao()
        val dstGrocery = RescueTestGroceryDao()
        val dstRescue = FakePantryRescueDao()

        val first = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            pantryRescueDao = dstRescue
        ).getOrThrow()
        assertTrue(first.restoredPantryAlertPreferences)
        assertEquals(1, first.restoredPantryRescueLogs)
        val restoredPrefs = dstRescue.getPreferencesSnapshot()!!
        assertEquals(5, restoredPrefs.warningWindowDays)
        assertEquals(false, restoredPrefs.preferDietaryCompatible)
        assertEquals(true, restoredPrefs.dailyNotificationsEnabled)

        val second = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            pantryRescueDao = dstRescue
        ).getOrThrow()
        assertEquals(0, second.restoredPantryRescueLogs)
        assertEquals(1, dstRescue.getAllLogsSnapshot().size)

        val legacyV10 = """{"app":"OpenKitchen","version":10,"savedRecipes":[],"groceryItems":[],"dietaryProfile":{"activePreferencesCsv":"","customAvoidKeywordsCsv":"","updatedAt":1}}"""
        val legacyResult = LocalBackupManager.importBackupJson(
            jsonString = legacyV10,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            pantryRescueDao = dstRescue
        )
        assertTrue(legacyResult.isSuccess)
    }

    @Test
    fun pantryAlertSettingsSheet_updatesWindowAndSaves() {
        var savedPrefs: PantryAlertPreferencesEntity? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                PantryAlertSettingsSheet(
                    currentPrefs = PantryAlertPreferencesEntity(warningWindowDays = 3),
                    stats = PantryRescueEngine.computeStats(
                        listOf(
                            PantryRescueLogEntity(id = 1, itemName = "Milk", normalizedKey = "milk", outcome = PantryRescueOutcome.RESCUED)
                        )
                    ),
                    recentLogs = listOf(
                        PantryRescueLogEntity(id = 1, itemName = "Milk", normalizedKey = "milk", outcome = PantryRescueOutcome.RESCUED)
                    ),
                    onSave = { savedPrefs = it },
                    onDeleteLog = {},
                    onClearLogs = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("chip_pantry_window_7").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_save_pantry_alerts").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPrefs)
        assertEquals(7, savedPrefs!!.warningWindowDays)
    }

    @Test
    fun pantryContent_showsRescueBannerAndMarksItemUsed() {
        val expiringItem = PantryItemEntity(
            id = 42,
            name = "Baby spinach",
            normalizedKey = "baby spinach",
            aisle = "PRODUCE",
            expiryDateKey = PantryDateUtils.plusDaysKey(1)
        )
        var rescuedId: Long? = null
        var openedSettings = false

        composeTestRule.setContent {
            MyApplicationTheme {
                PantryContent(
                    items = listOf(expiringItem),
                    activeFilter = PantryFilter.ALL,
                    measurementSystem = MeasurementSystem.METRIC,
                    candidateRecipes = listOf(spinachPastaRecipe()),
                    onFilterChange = {},
                    onAddQuickItem = {},
                    onToggleLowStock = {},
                    onUpdateExpiry = { _, _ -> },
                    onRestockToGrocery = {},
                    onDeleteItem = {},
                    onOpenRecipe = {},
                    onOpenChefPantryMatch = {},
                    onSwitchToShoppingList = {},
                    onMarkRescued = { rescuedId = it.id },
                    onOpenAlertSettings = { openedSettings = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("card_pantry_rescue_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_pantry_alert_settings").performClick()
        assertTrue(openedSettings)

        composeTestRule.onNodeWithTag("pantry_list_column")
            .performScrollToNode(hasTestTag("btn_pantry_rescue_42"))
        composeTestRule.onNodeWithTag("btn_pantry_rescue_42").performClick()
        composeTestRule.waitForIdle()
        assertEquals(42L, rescuedId)
    }

    @Test
    fun discoverRescueBanner_displaysUrgentItemsAndTopMatch() {
        val item = PantryItemEntity(
            id = 1,
            name = "Baby spinach",
            normalizedKey = "baby spinach",
            aisle = "PRODUCE",
            expiryDateKey = PantryDateUtils.plusDaysKey(1)
        )
        val health = PantryRescueEngine.summarizeHealth(listOf(item), warningWindowDays = 3)
        val topMatch = PantryRescueEngine.rankRescueRecipes(
            pantryItems = listOf(item),
            candidateRecipes = listOf(spinachPastaRecipe()),
            warningWindowDays = 3
        ).first()
        var openedRecipeId: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                DiscoverPantryRescueBanner(
                    healthSummary = health,
                    topMatch = topMatch,
                    alertsEnabled = true,
                    onOpenPantryExpiring = {},
                    onOpenRecipe = { openedRecipeId = it.id }
                )
            }
        }

        composeTestRule.onNodeWithTag("card_discover_pantry_rescue").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_discover_rescue_top_recipe").assertIsDisplayed().performClick()
        assertEquals("r_spinach_pasta", openedRecipeId)
    }

    @Test
    fun cookbookScreen_showsPantryRescueBadgeAndFilterChip() {
        val expiringSpinach = PantryItemEntity(
            id = 1,
            name = "Baby spinach",
            normalizedKey = "baby spinach",
            aisle = "PRODUCE",
            expiryDateKey = PantryDateUtils.plusDaysKey(1)
        )
        var filterToggledTo: Boolean? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                CookbookScreen(
                    savedRecipes = listOf(spinachPastaRecipe(), tomatoSoupRecipe()),
                    onRecipeClick = {},
                    onStartCooking = {},
                    onRemoveRecipe = {},
                    onExploreClick = {},
                    pantryItems = listOf(expiringSpinach),
                    pantryRescueOnly = false,
                    onTogglePantryRescueOnly = { filterToggledTo = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("chip_cookbook_pantry_rescue").assertIsDisplayed().performClick()
        assertEquals(true, filterToggledTo)
        composeTestRule.onNodeWithTag("saved_pantry_badge_r_spinach_pasta", useUnmergedTree = true).assertIsDisplayed()
    }

    private class FakePantryRescueDao : PantryRescueDao {
        private var nextId = 1L
        private val prefs = MutableStateFlow<PantryAlertPreferencesEntity?>(null)
        private val logs = MutableStateFlow<List<PantryRescueLogEntity>>(emptyList())

        override fun getPreferences(): Flow<PantryAlertPreferencesEntity?> = prefs
        override suspend fun getPreferencesSnapshot(): PantryAlertPreferencesEntity? = prefs.value
        override suspend fun upsertPreferences(entity: PantryAlertPreferencesEntity) {
            prefs.value = entity
        }
        override fun getAllLogs(): Flow<List<PantryRescueLogEntity>> = logs
        override suspend fun getAllLogsSnapshot(): List<PantryRescueLogEntity> = logs.value
        override suspend fun insertLog(entity: PantryRescueLogEntity): Long {
            val id = if (entity.id == 0L) nextId++ else entity.id
            logs.value = logs.value.filterNot { it.id == id } + entity.copy(id = id)
            return id
        }
        override suspend fun insertLogs(entities: List<PantryRescueLogEntity>) {
            entities.forEach { insertLog(it) }
        }
        override suspend fun deleteLogById(id: Long) {
            logs.value = logs.value.filterNot { it.id == id }
        }
        override suspend fun clearAllLogs() {
            logs.value = emptyList()
        }
    }

    private class RescueTestRecipeDao : RecipeDao {
        private val map = MutableStateFlow<Map<String, SavedRecipeEntity>>(emptyMap())
        override fun getAllSavedRecipes(): Flow<List<SavedRecipeEntity>> = map.map { it.values.toList() }
        override fun getSavedRecipeById(id: String): Flow<SavedRecipeEntity?> = map.map { it[id] }
        override fun isRecipeSaved(id: String): Flow<Boolean> = map.map { it.containsKey(id) }
        override suspend fun insertSavedRecipe(recipe: SavedRecipeEntity) {
            map.value = map.value + (recipe.idMeal to recipe)
        }
        override suspend fun deleteSavedRecipeById(id: String) {
            map.value = map.value - id
        }
        override suspend fun updateUserNotes(id: String, notes: String) {
            map.value[id]?.let { existing ->
                map.value = map.value + (id to existing.copy(userNotes = notes))
            }
        }
    }

    private class RescueTestGroceryDao : GroceryDao {
        private val items = MutableStateFlow<List<GroceryItemEntity>>(emptyList())
        private var nextId = 1L
        override fun getAllItems(): Flow<List<GroceryItemEntity>> = items
        override suspend fun getAllItemsSnapshot(): List<GroceryItemEntity> = items.value
        override suspend fun findUncheckedByNormalizedKey(key: String): GroceryItemEntity? =
            items.value.firstOrNull { !it.isChecked && it.normalizedKey == key }
        override suspend fun insertItem(item: GroceryItemEntity): Long {
            val id = nextId++
            items.value = items.value + item.copy(id = id)
            return id
        }
        override suspend fun insertItems(items: List<GroceryItemEntity>) {
            items.forEach { insertItem(it) }
        }
        override suspend fun updateItem(item: GroceryItemEntity) {
            items.value = items.value.map { if (it.id == item.id) item else it }
        }
        override suspend fun setChecked(id: Long, checked: Boolean) {
            items.value = items.value.map { if (it.id == id) it.copy(isChecked = checked) else it }
        }
        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun deleteCheckedItems() {
            items.value = items.value.filterNot { it.isChecked }
        }
        override suspend fun deleteAllItems() {
            items.value = emptyList()
        }
    }
}
