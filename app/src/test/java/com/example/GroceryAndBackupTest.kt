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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.GroceryAisle
import com.example.data.model.GroceryGroupMode
import com.example.data.model.GroceryLogic
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.data.model.Recipe
import com.example.data.repository.GroceryRepository
import com.example.ui.screens.GroceryListScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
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
class GroceryAndBackupTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `combineMeasures consolidates compatible metric and imperial units, counts, and incompatible descriptors`() {
        // Mass: 200g + 8 oz (226.796g) = ~427 g in Metric
        val combinedMassMetric = MeasurementUnitConverter.combineMeasures("200g", "8 oz", MeasurementSystem.METRIC)
        assertEquals("427 g", combinedMassMetric)

        // Volume: 1 cup + 250 ml = ~487 ml in Metric
        val combinedVolMetric = MeasurementUnitConverter.combineMeasures("1 cup", "250 ml", MeasurementSystem.METRIC)
        assertEquals("487 ml", combinedVolMetric)

        // Volume in Imperial: 1 cup + 1 cup = 2 cups
        val combinedVolImperial = MeasurementUnitConverter.combineMeasures("1 cup", "1 cup", MeasurementSystem.IMPERIAL)
        assertEquals("2 cups", combinedVolImperial)

        // Matching non-convertible counts: 2 cloves + 3 cloves = 5 cloves
        val combinedCloves = MeasurementUnitConverter.combineMeasures("2 cloves", "3 cloves", MeasurementSystem.METRIC)
        assertEquals("5 cloves", combinedCloves)

        // Incompatible descriptors join cleanly without duplication
        val combinedMixed = MeasurementUnitConverter.combineMeasures("1 pinch", "200g", MeasurementSystem.METRIC)
        assertTrue(combinedMixed.contains("1 pinch"))
        assertTrue(combinedMixed.contains("200g"))
        assertTrue(combinedMixed.contains("+"))

        // Duplicate non-numeric descriptor stays clean
        assertEquals("to taste", MeasurementUnitConverter.combineMeasures("to taste", "to taste", MeasurementSystem.METRIC))
    }

    @Test
    fun `grocery logic classifies aisles, parses quick add input, and merges recipe names`() {
        assertEquals(GroceryAisle.PRODUCE, GroceryLogic.classifyAisle("Fresh Garlic"))
        assertEquals(GroceryAisle.MEAT_SEAFOOD, GroceryLogic.classifyAisle("Chicken Breast"))
        assertEquals(GroceryAisle.DAIRY_EGGS, GroceryLogic.classifyAisle("Whole Milk"))
        assertEquals(GroceryAisle.BAKERY, GroceryLogic.classifyAisle("Sourdough Bread"))
        assertEquals(GroceryAisle.PANTRY_GRAINS, GroceryLogic.classifyAisle("Basmati Rice"))
        assertEquals(GroceryAisle.PANTRY_GRAINS, GroceryLogic.classifyAisle("Extra Virgin Olive Oil"))
        assertEquals(GroceryAisle.SPICES_SAUCES, GroceryLogic.classifyAisle("Smoked Paprika"))
        assertEquals(GroceryAisle.FROZEN_DRINKS, GroceryLogic.classifyAisle("Frozen Peas"))

        val parsed1 = GroceryLogic.parseQuickAddInput("2 cups whole milk")
        assertEquals("2 cups", parsed1.measure)
        assertEquals("Whole milk", parsed1.name)

        val parsed2 = GroceryLogic.parseQuickAddInput("500g chicken breast")
        assertEquals("500 g", parsed2.measure)
        assertEquals("Chicken breast", parsed2.name)

        val parsed3 = GroceryLogic.parseQuickAddInput("Avocados")
        assertEquals("", parsed3.measure)
        assertEquals("Avocados", parsed3.name)

        assertEquals("garlic", GroceryLogic.normalizeIngredientKey("  Garlic!! "))
        assertEquals("Pasta • Risotto", GroceryLogic.mergeRecipeNames("Pasta", "Risotto"))
        assertEquals("Pasta", GroceryLogic.mergeRecipeNames("Pasta", "Pasta"))
    }

    @Test
    fun `grocery repository scales recipe ingredients and merges duplicates across recipes`() = runTest {
        val fakeDao = InMemoryGroceryDao()
        val repository = GroceryRepository(fakeDao)

        val recipeA = Recipe(
            id = "r1",
            name = "Garlic Pasta",
            category = "Pasta",
            area = "Italian",
            instructions = "Boil and toss.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Garlic", "2 cloves"),
                IngredientItem("Flour", "200g")
            ),
            baseServings = 2
        )

        val recipeB = Recipe(
            id = "r2",
            name = "Flatbread",
            category = "Side",
            area = "Mediterranean",
            instructions = "Mix and bake.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Garlic", "3 cloves"),
                IngredientItem("Flour", "8 oz")
            ),
            baseServings = 2
        )

        // Add recipeA at 2x servings (4 cloves garlic, 400g flour)
        val addedA = repository.addRecipeIngredients(recipeA, recipeA.ingredients, 2.0f, MeasurementSystem.METRIC)
        assertEquals(2, addedA)

        // Add recipeB at 1x servings -> merges Garlic (4 + 3 = 7 cloves) and Flour (400g + 8oz ≈ 627 g)
        val addedB = repository.addRecipeIngredients(recipeB, recipeB.ingredients, 1.0f, MeasurementSystem.METRIC)
        assertEquals(2, addedB)

        val items = fakeDao.getAllItemsSnapshot()
        assertEquals(2, items.size)

        val garlic = items.first { it.normalizedKey == "garlic" }
        assertEquals("7 cloves", garlic.measureText)
        assertEquals("Garlic Pasta • Flatbread", garlic.recipeName)
        assertEquals(GroceryAisle.PRODUCE.name, garlic.aisle)

        val flour = items.first { it.normalizedKey == "flour" }
        assertEquals("627 g", flour.measureText)
        assertEquals("Garlic Pasta • Flatbread", flour.recipeName)
        assertEquals(GroceryAisle.PANTRY_GRAINS.name, flour.aisle)
    }

    @Test
    fun `local backup manager exports and restores cookbook recipes and grocery items without duplicates`() = runTest {
        val sourceRecipeDao = InMemoryRecipeDao()
        val sourceGroceryDao = InMemoryGroceryDao()

        sourceRecipeDao.insertSavedRecipe(
            SavedRecipeEntity(
                idMeal = "52772",
                strMeal = "Teriyaki Chicken",
                strCategory = "Chicken",
                strArea = "Japanese",
                strMealThumb = "https://example.com/img.jpg",
                strInstructions = "1. Sear chicken.\n2. Glaze with sauce.",
                ingredientsCsv = "Chicken||Soy Sauce",
                measuresCsv = "500g||3 tbsp",
                strYoutube = null,
                strSource = "https://example.com",
                tagsCsv = "Dinner,Quick",
                userNotes = "Add toasted sesame seeds",
                calories = 480,
                proteinG = 38,
                carbsG = 28,
                fatG = 18,
                fiberG = 2,
                sodiumMg = 790
            )
        )
        sourceGroceryDao.insertItem(
            GroceryItemEntity(
                name = "Soy Sauce",
                normalizedKey = "soy sauce",
                measureText = "45 ml",
                aisle = GroceryAisle.SPICES_SAUCES.name,
                recipeId = "52772",
                recipeName = "Teriyaki Chicken",
                isChecked = false
            )
        )

        val exportedJson = LocalBackupManager.exportBackupJson(sourceRecipeDao, sourceGroceryDao)
        assertTrue(exportedJson.contains("OpenKitchen"))
        assertTrue(exportedJson.contains("Teriyaki Chicken"))
        assertTrue(exportedJson.contains("Add toasted sesame seeds"))

        // Import into fresh target DAOs
        val targetRecipeDao = InMemoryRecipeDao()
        val targetGroceryDao = InMemoryGroceryDao()
        val firstImport = LocalBackupManager.importBackupJson(exportedJson, targetRecipeDao, targetGroceryDao)
        assertTrue(firstImport.isSuccess)
        assertEquals(1, firstImport.getOrThrow().restoredRecipes)
        assertEquals(1, firstImport.getOrThrow().restoredGroceryItems)

        val restoredRecipes = targetRecipeDao.getAllSavedRecipes().first()
        assertEquals(1, restoredRecipes.size)
        assertEquals("Add toasted sesame seeds", restoredRecipes.first().userNotes)
        assertEquals(480, restoredRecipes.first().calories)

        val restoredGrocery = targetGroceryDao.getAllItemsSnapshot()
        assertEquals(1, restoredGrocery.size)
        assertEquals("Soy Sauce", restoredGrocery.first().name)

        // Re-importing the exact same backup must deduplicate grocery items
        val secondImport = LocalBackupManager.importBackupJson(exportedJson, targetRecipeDao, targetGroceryDao)
        assertTrue(secondImport.isSuccess)
        assertEquals(0, secondImport.getOrThrow().restoredGroceryItems)
        assertEquals(1, targetGroceryDao.getAllItemsSnapshot().size)
    }

    @Test
    fun `grocery list screen adds quick item, switches grouping, and converts units live`() {
        val initialItems = listOf(
            GroceryItemEntity(
                id = 1L,
                name = "Flour",
                normalizedKey = "flour",
                measureText = "200g",
                aisle = GroceryAisle.PANTRY_GRAINS.name,
                recipeId = "r1",
                recipeName = "Butter Pasta",
                isChecked = false
            ),
            GroceryItemEntity(
                id = 2L,
                name = "Garlic",
                normalizedKey = "garlic",
                measureText = "3 cloves",
                aisle = GroceryAisle.PRODUCE.name,
                recipeId = "r1",
                recipeName = "Butter Pasta",
                isChecked = false
            )
        )

        var addedQuickText = ""

        composeTestRule.setContent {
            var items by remember { mutableStateOf(initialItems) }
            var groupMode by remember { mutableStateOf(GroceryGroupMode.BY_AISLE) }
            var system by remember { mutableStateOf(MeasurementSystem.METRIC) }

            MyApplicationTheme {
                GroceryListScreen(
                    items = items,
                    groupMode = groupMode,
                    measurementSystem = system,
                    onGroupModeChange = { groupMode = it },
                    onMeasurementSystemChange = { system = it },
                    onAddQuickItem = { raw ->
                        addedQuickText = raw
                        val parsed = GroceryLogic.parseQuickAddInput(raw)
                        items = items + GroceryItemEntity(
                            id = 3L,
                            name = parsed.name,
                            normalizedKey = GroceryLogic.normalizeIngredientKey(parsed.name),
                            measureText = parsed.measure,
                            aisle = GroceryLogic.classifyAisle(parsed.name).name,
                            recipeId = null,
                            recipeName = null,
                            isChecked = false
                        )
                    },
                    onToggleChecked = { toggled ->
                        items = items.map { if (it.id == toggled.id) it.copy(isChecked = !it.isChecked) else it }
                    },
                    onDeleteItem = { id -> items = items.filterNot { it.id == id } },
                    onClearChecked = { items = items.filterNot { it.isChecked } },
                    onClearAll = { items = emptyList() },
                    onExportBackupClick = {},
                    onImportBackupClick = {},
                    onExploreRecipes = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val groceryList = composeTestRule.onNodeWithTag("grocery_list_column")

        // Default By Aisle shows aisle sections and Metric measure
        composeTestRule.onNodeWithTag("chip_group_aisle").assertIsSelected()
        composeTestRule.onNodeWithText("Produce").assertExists()
        groceryList.performScrollToNode(hasTestTag("grocery_item_1"))
        composeTestRule.onNodeWithText("200g").assertExists()

        // Toggle to Imperial -> 200g converts live to 7.1 oz
        composeTestRule.onNodeWithTag("btn_unit_imperial").performClick()
        composeTestRule.waitForIdle()
        groceryList.performScrollToNode(hasTestTag("grocery_item_1"))
        composeTestRule.onNodeWithText("7.1 oz").assertExists()

        // Switch grouping to By Recipe -> shows Butter Pasta section
        composeTestRule.onNodeWithTag("chip_group_recipe").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chip_group_recipe").assertIsSelected()
        composeTestRule.onNodeWithText("Butter Pasta").assertExists()

        // Quick-add a custom item
        composeTestRule.onNodeWithTag("grocery_quick_add_input").performTextInput("2 cups milk")
        composeTestRule.onNodeWithTag("btn_grocery_quick_add").performClick()
        composeTestRule.waitForIdle()
        assertEquals("2 cups milk", addedQuickText)
        groceryList.performScrollToNode(hasTestTag("grocery_item_3"))
        composeTestRule.onNodeWithText("Milk").assertExists()
    }

    @Test
    fun `recipe detail grocery pill reflects checked ingredients and in-list badge`() {
        val sampleRecipe = Recipe(
            id = "detail_grocery_1",
            name = "Simple Omelette",
            category = "Breakfast",
            area = "French",
            instructions = "1. Whisk eggs and cook in butter.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Eggs", "3"),
                IngredientItem("Butter", "1 tbsp")
            ),
            baseServings = 1
        )

        var addAllCalls = 0

        composeTestRule.setContent {
            var checked by remember { mutableStateOf(emptySet<Int>()) }
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = sampleRecipe,
                    currentServings = 1,
                    measurementSystem = MeasurementSystem.IMPERIAL,
                    isBookmarked = false,
                    userNotesDraft = "",
                    checkedIngredientIndices = checked,
                    groceryNormalizedKeys = setOf("butter"),
                    onToggleIngredientChecked = { idx ->
                        checked = if (idx in checked) checked - idx else checked + idx
                    },
                    onAddIngredientsToGrocery = { addAllCalls++ },
                    onServingsChange = {},
                    onMeasurementSystemChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        val detailList = composeTestRule.onNodeWithTag("recipe_detail_list")
        detailList.performScrollToNode(hasTestTag("btn_detail_add_to_grocery"))
        composeTestRule.onNodeWithText("Add all (2) to Grocery").assertExists()

        // Tap Add all to Grocery
        composeTestRule.onNodeWithTag("btn_detail_add_to_grocery").performClick()
        assertEquals(1, addAllCalls)

        // Butter shows "In list" badge
        detailList.performScrollToNode(hasTestTag("ingredient_item_1"))
        composeTestRule.onNodeWithText("In list").assertExists()

        // Checking first ingredient updates pill to "Add missing (1) to Grocery"
        detailList.performScrollToNode(hasTestTag("ingredient_item_0"))
        composeTestRule.onNodeWithTag("ingredient_item_0").performClick()
        composeTestRule.waitForIdle()

        detailList.performScrollToNode(hasTestTag("btn_detail_add_to_grocery"))
        composeTestRule.onNodeWithText("Add missing (1) to Grocery").assertExists()
        assertFalse(addAllCalls == 0)
    }

    private class InMemoryGroceryDao : GroceryDao {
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

    private class InMemoryRecipeDao : RecipeDao {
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
