package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.FavoriteDao
import com.example.data.local.FavoriteEntity
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.MealPlanDao
import com.example.data.local.MealPlanEntity
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.IngredientItem
import com.example.data.model.NutritionalBreakdown
import com.example.data.model.Recipe
import com.example.data.remote.SpoonacularApi
import com.example.data.remote.TheMealDbApi
import com.example.data.repository.RecipeRepository
import com.example.ui.screens.CookbookScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.screens.RecipeEditorScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomRecipeEditorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `saved recipe entity round trip preserves custom recipe fields`() {
        val original = Recipe(
            id = "custom_family_pasta",
            name = "Grandma's Lemon Pasta",
            category = "Pasta",
            area = "Italian",
            instructions = "Boil pasta.\n\nSimmer sauce for 15 minutes.",
            thumbnailUrl = "file:///data/user/0/com.soloprono.openkitchen/files/custom_recipes/test.jpg",
            tags = listOf("family", "weeknight"),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(
                IngredientItem("Spaghetti", "400g"),
                IngredientItem("Lemon zest", "2 tbsp")
            ),
            baseServings = 6,
            prepTimeMinutes = 25,
            difficulty = "Easy",
            userNotes = "Add extra black pepper",
            nutrition = NutritionalBreakdown(calories = 480, proteinGrams = 14, carbsGrams = 72, fatGrams = 12),
            isCustom = true
        )

        val entity = SavedRecipeEntity.fromRecipe(original)
        val restored = entity.toRecipe()

        assertTrue(restored.isCustom)
        assertEquals("custom_family_pasta", restored.id)
        assertEquals("Grandma's Lemon Pasta", restored.name)
        assertEquals(6, restored.baseServings)
        assertEquals(25, restored.prepTimeMinutes)
        assertEquals("Easy", restored.difficulty)
        assertEquals("Add extra black pepper", restored.userNotes)
        assertEquals(480, restored.nutrition?.calories)
        assertEquals(2, restored.ingredients.size)
        assertEquals(2, restored.steps.size)
        assertEquals(900, restored.steps[1].timerSeconds)
    }

    @Test
    fun `local backup manager v3 preserves custom fields and imports legacy v2 json`() = runTest {
        val srcRecipes = EditorFakeRecipeDao()
        val srcGrocery = EditorFakeGroceryDao()
        val srcPlans = EditorFakeMealPlanDao()

        val customRecipe = Recipe(
            id = "custom_soup_01",
            name = "Winter Lentil Soup",
            category = "Vegetarian",
            area = "Home Style",
            instructions = "Saute onions.\n\nSimmer lentils for 30 minutes.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(IngredientItem("Red lentils", "1 cup")),
            baseServings = 3,
            prepTimeMinutes = 40,
            difficulty = "Intermediate",
            userNotes = "Serve with lemon",
            nutrition = NutritionalBreakdown(calories = 320, proteinGrams = 0, carbsGrams = 0, fatGrams = 0),
            isCustom = true
        )
        srcRecipes.insertSavedRecipe(SavedRecipeEntity.fromRecipe(customRecipe))

        val exportedJson = LocalBackupManager.exportBackupJson(srcRecipes, srcGrocery, srcPlans)
        assertTrue(exportedJson.contains("\"version\": 11"))
        assertTrue(exportedJson.contains("\"isCustom\": true"))
        assertTrue(exportedJson.contains("\"baseServings\": 3"))

        val dstRecipes = EditorFakeRecipeDao()
        val restoreResult = LocalBackupManager.importBackupJson(
            exportedJson,
            dstRecipes,
            EditorFakeGroceryDao(),
            EditorFakeMealPlanDao()
        )
        assertTrue(restoreResult.isSuccess)
        val restored = dstRecipes.getSavedRecipeById("custom_soup_01").firstOrNull()?.toRecipe()
        assertNotNull(restored)
        assertTrue(restored!!.isCustom)
        assertEquals(3, restored.baseServings)
        assertEquals(40, restored.prepTimeMinutes)
        assertEquals("Intermediate", restored.difficulty)
        assertEquals(320, restored.nutrition?.calories)

        // Legacy v2 payload without custom recipe columns must still import cleanly
        val legacyV2Json = """
            {
              "version": 2,
              "savedRecipes": [
                {
                  "idMeal": "52772",
                  "strMeal": "Teriyaki Chicken",
                  "strCategory": "Chicken",
                  "strArea": "Japanese",
                  "strInstructions": "Cook chicken.",
                  "strMealThumb": "",
                  "ingredientsCsv": "Chicken",
                  "measuresCsv": "500g"
                }
              ],
              "groceryItems": [],
              "mealPlanEntries": []
            }
        """.trimIndent()
        val legacyDst = EditorFakeRecipeDao()
        val legacyRes = LocalBackupManager.importBackupJson(
            legacyV2Json,
            legacyDst,
            EditorFakeGroceryDao(),
            EditorFakeMealPlanDao()
        )
        assertTrue(legacyRes.isSuccess)
        val legacyRecipe = legacyDst.getSavedRecipeById("52772").firstOrNull()?.toRecipe()
        assertNotNull(legacyRecipe)
        assertEquals(4, legacyRecipe!!.baseServings)
        assertEquals(false, legacyRecipe.isCustom)
    }

    @Test
    fun `repository saves loads offline and deletes custom recipes`() = runTest {
        val dao = EditorFakeRecipeDao()
        val favDao = EditorFakeFavoriteDao()
        val noNetworkMealDb = Proxy.newProxyInstance(
            TheMealDbApi::class.java.classLoader,
            arrayOf(TheMealDbApi::class.java)
        ) { _, method, _ ->
            throw AssertionError("Network call forbidden for custom recipes: ${method.name}")
        } as TheMealDbApi
        val noNetworkSpoonacular = Proxy.newProxyInstance(
            SpoonacularApi::class.java.classLoader,
            arrayOf(SpoonacularApi::class.java)
        ) { _, method, _ ->
            throw AssertionError("Network call forbidden for custom recipes: ${method.name}")
        } as SpoonacularApi

        val repository = RecipeRepository(
            api = noNetworkMealDb,
            spoonacularApi = noNetworkSpoonacular,
            dao = dao,
            favoriteDao = favDao
        )

        val recipe = Recipe(
            id = "custom_offline_01",
            name = "Offline Herb Omelette",
            category = "Breakfast",
            area = "",
            instructions = "Whisk eggs.\n\nCook for 4 minutes.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(IngredientItem("Eggs", "3")),
            baseServings = 1,
            prepTimeMinutes = 10,
            difficulty = "Easy",
            isCustom = true
        )

        repository.saveCustomRecipe(recipe)
        val loaded = repository.getRecipeById("custom_offline_01")
        assertNotNull(loaded)
        assertEquals("Offline Herb Omelette", loaded?.name)
        assertTrue(loaded?.isCustom == true)
        assertEquals(1, loaded?.baseServings)

        repository.deleteCustomRecipe(recipe)
        assertNull(dao.getSavedRecipeById("custom_offline_01").firstOrNull())
        assertNull(favDao.getFavoriteById("custom_offline_01").firstOrNull())
        assertNull(repository.getRecipeById("custom_offline_01"))
    }

    @Test
    fun `recipe editor validates empty inputs detects step timer and emits custom recipe`() {
        var savedRecipe: Recipe? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeEditorScreen(
                    existingRecipe = null,
                    isCustomizingCopy = false,
                    onSave = { savedRecipe = it },
                    onDelete = null,
                    onClose = {},
                    onPhotoImportFailed = {}
                )
            }
        }

        // Submitting empty form shows validation errors and does not save
        composeTestRule.onNodeWithTag("btn_editor_save").performClick()
        composeTestRule.waitForIdle()
        assertNull(savedRecipe)
        composeTestRule.onNodeWithText("Please enter a recipe name").assertIsDisplayed()

        // Fill name
        composeTestRule.onNodeWithTag("editor_input_name").performTextInput("Lemon Garlic Orzo")

        // Bump servings from 4 -> 5
        composeTestRule.onNodeWithTag("recipe_editor_list")
            .performScrollToNode(hasTestTag("editor_servings_inc"))
        composeTestRule.onNodeWithTag("editor_servings_inc").performClick()

        // Enter ingredient
        composeTestRule.onNodeWithTag("recipe_editor_list")
            .performScrollToNode(hasTestTag("editor_ing_name_0"))
        composeTestRule.onNodeWithTag("editor_ing_measure_0").performTextInput("2 cups")
        composeTestRule.onNodeWithTag("editor_ing_name_0").performTextInput("Orzo pasta")

        // Enter step with duration and verify live auto-timer chip
        composeTestRule.onNodeWithTag("recipe_editor_list")
            .performScrollToNode(hasTestTag("editor_step_input_0"))
        composeTestRule.onNodeWithTag("editor_step_input_0").performTextInput("Simmer gently for 15 mins")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_step_timer_badge_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Auto-timer: 15 min").assertIsDisplayed()

        // Save
        composeTestRule.onNodeWithTag("btn_editor_save").performClick()
        composeTestRule.waitForIdle()

        val result = savedRecipe
        assertNotNull(result)
        assertTrue(result!!.isCustom)
        assertTrue(result.id.startsWith(Recipe.CUSTOM_ID_PREFIX))
        assertEquals("Lemon Garlic Orzo", result.name)
        assertEquals(5, result.baseServings)
        assertEquals("2 cups", result.ingredients.first().measure)
        assertEquals("Orzo pasta", result.ingredients.first().name)
        assertEquals(900, result.steps.first().timerSeconds)
    }

    @Test
    fun `cookbook screen shows create button my recipe badge and edit callback`() {
        val customRecipe = Recipe(
            id = "custom_01",
            name = "My Chili",
            category = "Beef",
            area = "Tex-Mex",
            instructions = "Simmer beans and beef.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(IngredientItem("Beans", "2 cans")),
            isCustom = true
        )
        var createClicked = false
        var editedRecipe: Recipe? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                CookbookScreen(
                    savedRecipes = listOf(customRecipe),
                    onRecipeClick = {},
                    onStartCooking = {},
                    onRemoveRecipe = {},
                    onExploreClick = {},
                    onCreateRecipeClick = { createClicked = true },
                    onEditRecipeClick = { editedRecipe = it }
                )
            }
        }

        composeTestRule.onNodeWithText("My Recipe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_cookbook_create_recipe").performClick()
        composeTestRule.onNodeWithTag("btn_edit_saved_custom_01").performClick()

        assertTrue(createClicked)
        assertEquals("custom_01", editedRecipe?.id)
    }

    @Test
    fun `recipe detail screen shows edit for custom and customize copy for standard recipes`() {
        val customRecipe = Recipe(
            id = "custom_abc",
            name = "Custom Risotto",
            category = "Pasta",
            area = "Italian",
            instructions = "Stir broth slowly.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(IngredientItem("Arborio rice", "1 cup")),
            isCustom = true
        )
        var editClicks = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = customRecipe,
                    currentServings = 4,
                    isBookmarked = true,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {},
                    onEditRecipe = { editClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("btn_detail_edit_recipe"))
        composeTestRule.onNodeWithTag("btn_detail_edit_recipe").performClick()
        assertEquals(1, editClicks)
    }

    @Test
    fun `recipe detail screen shows customize copy for non custom recipe`() {
        val standardRecipe = Recipe(
            id = "52772",
            name = "Teriyaki Chicken",
            category = "Chicken",
            area = "Japanese",
            instructions = "Glaze chicken.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = null,
            ingredients = listOf(IngredientItem("Chicken", "500g")),
            isCustom = false
        )
        var copyClicks = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = standardRecipe,
                    currentServings = 4,
                    isBookmarked = false,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {},
                    onEditRecipe = { copyClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("btn_detail_customize_copy"))
        composeTestRule.onNodeWithTag("btn_detail_customize_copy").performClick()
        assertEquals(1, copyClicks)
    }

    private class EditorFakeRecipeDao : RecipeDao {
        private val saved = MutableStateFlow<List<SavedRecipeEntity>>(emptyList())

        override fun getAllSavedRecipes(): Flow<List<SavedRecipeEntity>> = saved
        override fun getSavedRecipeById(id: String): Flow<SavedRecipeEntity?> =
            saved.map { list -> list.firstOrNull { it.idMeal == id } }
        override fun isRecipeSaved(id: String): Flow<Boolean> =
            saved.map { list -> list.any { it.idMeal == id } }
        override suspend fun insertSavedRecipe(recipe: SavedRecipeEntity) {
            saved.value = saved.value.filterNot { it.idMeal == recipe.idMeal } + recipe
        }
        override suspend fun deleteSavedRecipeById(id: String) {
            saved.value = saved.value.filterNot { it.idMeal == id }
        }
        override suspend fun updateUserNotes(id: String, notes: String) {
            saved.value = saved.value.map { if (it.idMeal == id) it.copy(userNotes = notes) else it }
        }
    }

    private class EditorFakeFavoriteDao : FavoriteDao {
        private val favorites = MutableStateFlow<List<FavoriteEntity>>(emptyList())

        override fun getAllFavorites(): Flow<List<FavoriteEntity>> = favorites
        override fun getFavoriteById(id: String): Flow<FavoriteEntity?> =
            favorites.map { list -> list.firstOrNull { it.idMeal == id } }
        override fun isFavorite(id: String): Flow<Boolean> =
            favorites.map { list -> list.any { it.idMeal == id } }
        override suspend fun insertFavorite(favorite: FavoriteEntity) {
            favorites.value = favorites.value.filterNot { it.idMeal == favorite.idMeal } + favorite
        }
        override suspend fun deleteFavoriteById(id: String) {
            favorites.value = favorites.value.filterNot { it.idMeal == id }
        }
        override suspend fun updateFavoriteNotes(id: String, notes: String) {
            favorites.value = favorites.value.map { if (it.idMeal == id) it.copy(userNotes = notes) else it }
        }
    }

    private class EditorFakeGroceryDao : GroceryDao {
        private val items = MutableStateFlow<List<GroceryItemEntity>>(emptyList())
        override fun getAllItems(): Flow<List<GroceryItemEntity>> = items
        override suspend fun getAllItemsSnapshot(): List<GroceryItemEntity> = items.value
        override suspend fun findUncheckedByNormalizedKey(key: String): GroceryItemEntity? =
            items.value.firstOrNull { it.normalizedKey == key && !it.isChecked }
        override suspend fun insertItem(item: GroceryItemEntity): Long {
            val id = (items.value.maxOfOrNull { it.id } ?: 0L) + 1L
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

    private class EditorFakeMealPlanDao : MealPlanDao {
        private val entries = MutableStateFlow<List<MealPlanEntity>>(emptyList())
        override fun getAllEntries(): Flow<List<MealPlanEntity>> = entries
        override suspend fun getAllEntriesSnapshot(): List<MealPlanEntity> = entries.value
        override suspend fun insertEntry(entry: MealPlanEntity): Long {
            val id = (entries.value.maxOfOrNull { it.id } ?: 0L) + 1L
            entries.value = entries.value + entry.copy(id = id)
            return id
        }
        override suspend fun insertEntries(entries: List<MealPlanEntity>) {
            entries.forEach { insertEntry(it) }
        }
        override suspend fun updateServings(id: Long, servings: Int) {
            entries.value = entries.value.map { if (it.id == id) it.copy(plannedServings = servings) else it }
        }
        override suspend fun deleteById(id: Long) {
            entries.value = entries.value.filterNot { it.id == id }
        }
        override suspend fun deleteForDateRange(startDateKey: String, endDateKey: String) {
            entries.value = entries.value.filterNot { it.dateKey >= startDateKey && it.dateKey <= endDateKey }
        }
        override suspend fun deleteAllEntries() {
            entries.value = emptyList()
        }
    }
}
