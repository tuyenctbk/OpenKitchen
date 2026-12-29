package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.GrocerySection
import com.example.data.local.LocalBackupManager
import com.example.data.local.MealPlanDao
import com.example.data.local.MealPlanEntity
import com.example.data.local.MealSlot
import com.example.data.local.PantryDao
import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryExpiryStatus
import com.example.data.local.PantryFilter
import com.example.data.local.PantryItemEntity
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.GroceryGroupMode
import com.example.data.model.GroceryLogic
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import com.example.data.repository.GroceryRepository
import com.example.data.repository.MealPlanRepository
import com.example.data.repository.PantryRepository
import com.example.ui.screens.GroceryListScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PantryInventoryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pantryDateUtils_computesExpiryStatusesAccurately() {
        val now = 1_776_211_200_000L // Fixed deterministic timestamp (UTC noon-ish)
        val expiredKey = PantryDateUtils.plusDaysKey(-2, now)
        val todayKey = PantryDateUtils.todayKey(now)
        val soonKey = PantryDateUtils.plusDaysKey(3, now)
        val freshKey = PantryDateUtils.plusDaysKey(10, now)

        assertEquals(PantryExpiryStatus.NONE, PantryDateUtils.expiryStatus(null, now))
        assertEquals(PantryExpiryStatus.NONE, PantryDateUtils.expiryStatus("", now))
        assertEquals(PantryExpiryStatus.EXPIRED, PantryDateUtils.expiryStatus(expiredKey, now))
        assertEquals(PantryExpiryStatus.EXPIRING_SOON, PantryDateUtils.expiryStatus(todayKey, now))
        assertEquals(PantryExpiryStatus.EXPIRING_SOON, PantryDateUtils.expiryStatus(soonKey, now))
        assertEquals(PantryExpiryStatus.FRESH, PantryDateUtils.expiryStatus(freshKey, now))
    }

    @Test
    fun pantryRepository_moveCheckedGroceryToPantry_mergesDuplicatesAndClearsChecked() = runBlocking {
        val groceryDao = PantryTestGroceryDao()
        val pantryDao = PantryTestPantryDao()
        val groceryRepo = GroceryRepository(groceryDao)
        val pantryRepo = PantryRepository(pantryDao, groceryRepo)

        pantryDao.insertItem(
            PantryItemEntity(
                name = "Milk",
                normalizedKey = GroceryLogic.normalizeIngredientKey("Milk"),
                measureText = "1 cup",
                aisle = "DAIRY_EGGS",
                isLowStock = true
            )
        )

        val checkedMilk = GroceryItemEntity(
            id = groceryDao.insertItem(
                GroceryItemEntity(
                    name = "Milk",
                    normalizedKey = GroceryLogic.normalizeIngredientKey("Milk"),
                    measureText = "2 cup",
                    aisle = "DAIRY_EGGS",
                    isChecked = true
                )
            ),
            name = "Milk",
            normalizedKey = GroceryLogic.normalizeIngredientKey("Milk"),
            measureText = "2 cup",
            aisle = "DAIRY_EGGS",
            isChecked = true
        )
        val uncheckedBread = GroceryItemEntity(
            id = groceryDao.insertItem(
                GroceryItemEntity(
                    name = "Bread",
                    normalizedKey = GroceryLogic.normalizeIngredientKey("Bread"),
                    measureText = "1 loaf",
                    aisle = "BAKERY",
                    isChecked = false
                )
            ),
            name = "Bread",
            normalizedKey = GroceryLogic.normalizeIngredientKey("Bread"),
            measureText = "1 loaf",
            aisle = "BAKERY",
            isChecked = false
        )

        val moved = pantryRepo.moveCheckedGroceryToPantry(
            listOf(checkedMilk, uncheckedBread),
            MeasurementSystem.IMPERIAL
        )
        assertEquals(1, moved)

        val remainingGrocery = groceryDao.getAllItemsSnapshot()
        assertEquals(1, remainingGrocery.size)
        assertEquals("Bread", remainingGrocery.first().name)

        val pantrySnapshot = pantryDao.getAllItemsSnapshot()
        assertEquals(1, pantrySnapshot.size)
        assertFalse(pantrySnapshot.first().isLowStock)
        assertTrue(pantrySnapshot.first().measureText.contains("3"))
    }

    @Test
    fun pantryRepository_restockAndMealPlanSkipPantryItems() = runBlocking {
        val groceryDao = PantryTestGroceryDao()
        val pantryDao = PantryTestPantryDao()
        val mealPlanDao = PantryTestMealPlanDao()
        val groceryRepo = GroceryRepository(groceryDao)
        val pantryRepo = PantryRepository(pantryDao, groceryRepo)
        val mealPlanRepo = MealPlanRepository(mealPlanDao, groceryRepo)

        val pastaItem = PantryItemEntity(
            id = 1L,
            name = "Pasta",
            normalizedKey = GroceryLogic.normalizeIngredientKey("Pasta"),
            measureText = "500 g",
            aisle = "PANTRY_GRAINS"
        )
        pantryDao.insertItem(pastaItem)

        val plannedEntry = MealPlanEntity(
            dateKey = "2026-04-20",
            mealSlot = MealSlot.DINNER.name,
            recipeId = "r_pasta",
            recipeName = "Quick Tomato Pasta",
            recipeThumbnailUrl = "",
            recipeCategory = "Pasta",
            recipeArea = "Italian",
            recipeInstructions = "Boil pasta and mix with tomato sauce.",
            ingredientsCsv = "Pasta||Tomato Sauce",
            measuresCsv = "250 g||1 cup",
            baseServings = 2,
            plannedServings = 2,
            calories = 450
        )

        val addedCount = mealPlanRepo.addEntriesToGrocery(
            entries = listOf(plannedEntry),
            targetSystem = MeasurementSystem.METRIC,
            pantryNormalizedKeys = setOf(pastaItem.normalizedKey)
        )
        assertEquals(1, addedCount)
        assertEquals(1, groceryDao.getAllItemsSnapshot().size)
        assertEquals("Tomato Sauce", groceryDao.getAllItemsSnapshot().first().name)

        // Restocking Pasta manually must add it back to Grocery List
        assertTrue(pantryRepo.restockToGrocery(pastaItem, MeasurementSystem.METRIC))
        assertEquals(2, groceryDao.getAllItemsSnapshot().size)
    }

    @Test
    fun pantryRepository_matchRecipesRanksByCoverage() {
        val pantry = listOf(
            PantryItemEntity(name = "Eggs", normalizedKey = GroceryLogic.normalizeIngredientKey("Eggs")),
            PantryItemEntity(name = "Cheese", normalizedKey = GroceryLogic.normalizeIngredientKey("Cheese")),
            PantryItemEntity(name = "Spinach", normalizedKey = GroceryLogic.normalizeIngredientKey("Spinach"))
        )
        val omelet = Recipe(
            id = "1",
            name = "Cheese Omelet",
            category = "Breakfast",
            area = "French",
            instructions = "Cook eggs with cheese.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Eggs", "2"),
                IngredientItem("Cheese", "50g")
            )
        )
        val salad = Recipe(
            id = "2",
            name = "Spinach Salad",
            category = "Salad",
            area = "American",
            instructions = "Toss ingredients.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Spinach", "100g"),
                IngredientItem("Walnuts", "30g"),
                IngredientItem("Feta", "40g"),
                IngredientItem("Apple", "1")
            )
        )

        val matches = PantryRepository.matchRecipes(pantry, listOf(salad, omelet))
        assertEquals(2, matches.size)
        assertEquals("Cheese Omelet", matches.first().recipe.name)
        assertTrue(matches.first().isReadyToCook)
        assertEquals(1, matches.last().matchedCount)
        assertEquals(3, matches.last().missingIngredients.size)
    }

    @Test
    fun localBackupV4_roundTripsPantryItemsAndSupportsLegacyV3() = runBlocking {
        val srcRecipes = PantryTestRecipeDao()
        val srcGrocery = PantryTestGroceryDao()
        val srcPlans = PantryTestMealPlanDao()
        val srcPantry = PantryTestPantryDao()

        srcPantry.insertItem(
            PantryItemEntity(
                name = "Olive Oil",
                normalizedKey = GroceryLogic.normalizeIngredientKey("Olive Oil"),
                measureText = "500 ml",
                aisle = "SPICES_SAUCES",
                expiryDateKey = "2027-01-15",
                isLowStock = true
            )
        )

        val json = LocalBackupManager.exportBackupJson(srcRecipes, srcGrocery, srcPlans, srcPantry)
        assertTrue(json.contains("\"version\": 11"))
        assertTrue(json.contains("\"pantryItems\""))
        assertTrue(json.contains("Olive Oil"))

        val dstRecipes = PantryTestRecipeDao()
        val dstGrocery = PantryTestGroceryDao()
        val dstPlans = PantryTestMealPlanDao()
        val dstPantry = PantryTestPantryDao()

        val first = LocalBackupManager.importBackupJson(json, dstRecipes, dstGrocery, dstPlans, dstPantry)
        assertTrue(first.isSuccess)
        assertEquals(1, first.getOrThrow().restoredPantryItems)
        val restored = dstPantry.getAllItemsSnapshot().single()
        assertEquals("Olive Oil", restored.name)
        assertEquals("2027-01-15", restored.expiryDateKey)
        assertTrue(restored.isLowStock)

        // Duplicate import must not double-insert pantry items
        val second = LocalBackupManager.importBackupJson(json, dstRecipes, dstGrocery, dstPlans, dstPantry)
        assertTrue(second.isSuccess)
        assertEquals(0, second.getOrThrow().restoredPantryItems)

        // Legacy v3 JSON without pantryItems imports cleanly
        val legacyV3 = """
            {"app":"OpenKitchen","version":3,"savedRecipes":[],"groceryItems":[],"mealPlanEntries":[]}
        """.trimIndent()
        val legacyRes = LocalBackupManager.importBackupJson(legacyV3, dstRecipes, dstGrocery, dstPlans, dstPantry)
        assertTrue(legacyRes.isSuccess)
        assertEquals(0, legacyRes.getOrThrow().restoredPantryItems)
    }

    @Test
    fun groceryListScreen_switchesToPantryAndShowsMoveToPantry() {
        var selectedSection = GrocerySection.SHOPPING_LIST
        var movedClicked = false
        val checkedItem = GroceryItemEntity(
            id = 10L,
            name = "Garlic",
            normalizedKey = "garlic",
            measureText = "3 cloves",
            aisle = "PRODUCE",
            isChecked = true
        )
        val pantryItems = listOf(
            PantryItemEntity(
                id = 20L,
                name = "Rice",
                normalizedKey = "rice",
                measureText = "1 kg",
                aisle = "PANTRY_GRAINS",
                isLowStock = true
            )
        )

        composeRule.setContent {
            MyApplicationTheme {
                GroceryListScreen(
                    items = listOf(checkedItem),
                    groupMode = GroceryGroupMode.BY_AISLE,
                    measurementSystem = MeasurementSystem.METRIC,
                    onGroupModeChange = {},
                    onMeasurementSystemChange = {},
                    onAddQuickItem = {},
                    onToggleChecked = {},
                    onDeleteItem = {},
                    onClearChecked = {},
                    onClearAll = {},
                    onExportBackupClick = {},
                    onImportBackupClick = {},
                    onExploreRecipes = {},
                    activeSection = selectedSection,
                    onSectionChange = { selectedSection = it },
                    pantryItems = pantryItems,
                    pantryFilter = PantryFilter.ALL,
                    onMoveCheckedToPantry = { movedClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("btn_move_to_pantry").assertIsDisplayed().performClick()
        assertTrue(movedClicked)

        composeRule.onNodeWithTag("tab_grocery_pantry").assertIsDisplayed().performClick()
        assertEquals(GrocerySection.PANTRY, selectedSection)
    }

    @Test
    fun recipeDetailScreen_showsInPantryBadgeAndExcludesFromMissingCount() {
        val recipe = Recipe(
            id = "rec_pantry_1",
            name = "Garlic Egg Fried Rice",
            category = "Dinner",
            area = "Asian",
            instructions = "Fry garlic, rice, and eggs.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Rice", "2 cups"),
                IngredientItem("Eggs", "2"),
                IngredientItem("Soy Sauce", "2 tbsp")
            ),
            baseServings = 2
        )

        composeRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = recipe,
                    currentServings = 2,
                    measurementSystem = MeasurementSystem.METRIC,
                    isBookmarked = false,
                    userNotesDraft = "",
                    pantryNormalizedKeys = setOf("rice", "egg"),
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("badge_detail_pantry_summary"))
        composeRule.onNodeWithText("2/3 in Pantry").assertIsDisplayed()
        composeRule.onNodeWithText("Add missing (1) to Grocery").assertIsDisplayed()
    }
}

private class PantryTestRecipeDao : RecipeDao {
    private val map = LinkedHashMap<String, SavedRecipeEntity>()
    private val flow = MutableStateFlow<List<SavedRecipeEntity>>(emptyList())
    override fun getAllSavedRecipes(): Flow<List<SavedRecipeEntity>> = flow
    override fun getSavedRecipeById(id: String): Flow<SavedRecipeEntity?> = flow.map { list -> list.firstOrNull { it.idMeal == id } }
    override fun isRecipeSaved(id: String): Flow<Boolean> = flow.map { list -> list.any { it.idMeal == id } }
    override suspend fun insertSavedRecipe(recipe: SavedRecipeEntity) { map[recipe.idMeal] = recipe; flow.value = map.values.toList() }
    override suspend fun deleteSavedRecipeById(id: String) { map.remove(id); flow.value = map.values.toList() }
    override suspend fun updateUserNotes(id: String, notes: String) {
        val existing = map[id] ?: return
        map[id] = existing.copy(userNotes = notes)
        flow.value = map.values.toList()
    }
}

private class PantryTestGroceryDao : GroceryDao {
    private var nextId = 1L
    private val items = mutableListOf<GroceryItemEntity>()
    private val flow = MutableStateFlow<List<GroceryItemEntity>>(emptyList())
    override fun getAllItems(): Flow<List<GroceryItemEntity>> = flow
    override suspend fun getAllItemsSnapshot(): List<GroceryItemEntity> = items.toList()
    override suspend fun findUncheckedByNormalizedKey(key: String): GroceryItemEntity? =
        items.firstOrNull { !it.isChecked && it.normalizedKey == key }
    override suspend fun insertItem(item: GroceryItemEntity): Long {
        val assigned = if (item.id == 0L) item.copy(id = nextId++) else item
        items.add(assigned)
        flow.value = items.toList()
        return assigned.id
    }
    override suspend fun insertItems(items: List<GroceryItemEntity>) { items.forEach { insertItem(it) } }
    override suspend fun updateItem(item: GroceryItemEntity) {
        val idx = items.indexOfFirst { it.id == item.id }
        if (idx >= 0) items[idx] = item
        flow.value = items.toList()
    }
    override suspend fun setChecked(id: Long, checked: Boolean) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) items[idx] = items[idx].copy(isChecked = checked)
        flow.value = items.toList()
    }
    override suspend fun deleteById(id: Long) { items.removeAll { it.id == id }; flow.value = items.toList() }
    override suspend fun deleteCheckedItems() { items.removeAll { it.isChecked }; flow.value = items.toList() }
    override suspend fun deleteAllItems() { items.clear(); flow.value = emptyList() }
}

private class PantryTestMealPlanDao : MealPlanDao {
    private var nextId = 1L
    private val items = mutableListOf<MealPlanEntity>()
    private val flow = MutableStateFlow<List<MealPlanEntity>>(emptyList())
    override fun getAllEntries(): Flow<List<MealPlanEntity>> = flow
    override suspend fun getAllEntriesSnapshot(): List<MealPlanEntity> = items.toList()
    override suspend fun insertEntry(entry: MealPlanEntity): Long {
        val assigned = if (entry.id == 0L) entry.copy(id = nextId++) else entry
        items.add(assigned)
        flow.value = items.toList()
        return assigned.id
    }
    override suspend fun insertEntries(entries: List<MealPlanEntity>) { entries.forEach { insertEntry(it) } }
    override suspend fun updateServings(id: Long, servings: Int) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) items[idx] = items[idx].copy(plannedServings = servings)
        flow.value = items.toList()
    }
    override suspend fun deleteById(id: Long) { items.removeAll { it.id == id }; flow.value = items.toList() }
    override suspend fun deleteForDateRange(startDateKey: String, endDateKey: String) {
        items.removeAll { it.dateKey in startDateKey..endDateKey }
        flow.value = items.toList()
    }
    override suspend fun deleteAllEntries() { items.clear(); flow.value = emptyList() }
}

private class PantryTestPantryDao : PantryDao {
    private var nextId = 1L
    private val items = mutableListOf<PantryItemEntity>()
    private val flow = MutableStateFlow<List<PantryItemEntity>>(emptyList())
    override fun getAllItems(): Flow<List<PantryItemEntity>> = flow
    override suspend fun getAllItemsSnapshot(): List<PantryItemEntity> = items.toList()
    override suspend fun findByNormalizedKey(key: String): PantryItemEntity? =
        items.firstOrNull { it.normalizedKey == key }
    override suspend fun insertItem(item: PantryItemEntity): Long {
        val assigned = if (item.id == 0L) item.copy(id = nextId++) else item
        items.removeAll { it.id == assigned.id }
        items.add(assigned)
        flow.value = items.toList()
        return assigned.id
    }
    override suspend fun insertItems(items: List<PantryItemEntity>) { items.forEach { insertItem(it) } }
    override suspend fun updateItem(item: PantryItemEntity) {
        val idx = items.indexOfFirst { it.id == item.id }
        if (idx >= 0) items[idx] = item
        flow.value = items.toList()
    }
    override suspend fun setLowStock(id: Long, isLowStock: Boolean, updatedAt: Long) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) items[idx] = items[idx].copy(isLowStock = isLowStock, updatedAt = updatedAt)
        flow.value = items.toList()
    }
    override suspend fun setExpiryDate(id: Long, expiryDateKey: String?, updatedAt: Long) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) items[idx] = items[idx].copy(expiryDateKey = expiryDateKey, updatedAt = updatedAt)
        flow.value = items.toList()
    }
    override suspend fun deleteById(id: Long) { items.removeAll { it.id == id }; flow.value = items.toList() }
    override suspend fun deleteAllItems() { items.clear(); flow.value = emptyList() }
}
