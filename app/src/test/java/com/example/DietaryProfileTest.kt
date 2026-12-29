package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.DietaryDao
import com.example.data.local.DietaryProfileEntity
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.DietaryPreference
import com.example.data.model.DietarySwapEngine
import com.example.data.model.IngredientItem
import com.example.data.model.Recipe
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.DietaryProfileSheet
import com.example.ui.screens.CookModeScreen
import com.example.ui.screens.CookbookScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DietaryProfileTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun samplePastaRecipe(): Recipe = Recipe(
        id = "r_alfredo",
        name = "Creamy Garlic Pasta",
        category = "Pasta",
        area = "Italian",
        instructions = "1. Boil pasta.\n\n2. Melt butter with milk and parmesan.",
        thumbnailUrl = "",
        tags = emptyList(),
        youtubeUrl = null,
        sourceUrl = null,
        ingredients = listOf(
            IngredientItem("Spaghetti", "300 g"),
            IngredientItem("Whole milk", "1 cup"),
            IngredientItem("Fresh cilantro", "2 tbsp"),
            IngredientItem("Eggplant", "1 whole"),
            IngredientItem("Almond milk", "1/2 cup")
        ),
        baseServings = 4,
        prepTimeMinutes = 25,
        difficulty = "Easy"
    )

    @Test
    fun dietarySwapEngine_flagsConflictsHonorsGuardsAndFiltersSwapsAgainstProfile() {
        val recipe = samplePastaRecipe()
        val profile = UserDietaryProfile(
            activePreferences = setOf(
                DietaryPreference.GLUTEN_FREE,
                DietaryPreference.DAIRY_FREE,
                DietaryPreference.NUT_FREE,
                DietaryPreference.EGG_FREE
            ),
            customAvoidKeywords = listOf("cilantro")
        )

        val analysis = DietarySwapEngine.analyzeRecipe(recipe, profile)
        assertFalse(analysis.isCompatible)
        assertTrue(DietaryPreference.GLUTEN_FREE in analysis.allFlaggedPreferences)
        assertTrue(DietaryPreference.DAIRY_FREE in analysis.allFlaggedPreferences)
        assertTrue("cilantro" in analysis.allFlaggedCustomKeywords)
        // Negative guards: Eggplant must NOT trigger EGG_FREE; Almond milk must NOT trigger DAIRY_FREE
        assertFalse(DietaryPreference.EGG_FREE in analysis.allFlaggedPreferences)
        assertTrue(analysis.flaggedMatches.none { it.ingredientName == "Eggplant" })

        // Because NUT_FREE is active, milk substitutes must NOT suggest Almond milk
        val milkMatch = analysis.flaggedMatches.first { it.ingredientName == "Whole milk" }
        assertTrue(milkMatch.suggestedSwaps.isNotEmpty())
        assertTrue(milkMatch.suggestedSwaps.none { it.substituteName.contains("Almond", ignoreCase = true) })

        // Applying a safe swap resolves the conflict for that ingredient
        val resolved = DietarySwapEngine.analyzeRecipe(
            recipe = recipe,
            profile = profile,
            appliedSwapsByKey = mapOf(
                "spaghetti" to "Brown rice pasta",
                "whole milk" to "Oat milk"
            )
        )
        assertTrue(resolved.flaggedMatches.none { it.ingredientName == "Spaghetti" })
        assertTrue(resolved.flaggedMatches.none { it.ingredientName == "Whole milk" })
    }

    @Test
    fun localBackupV10_roundTripsDietaryProfileAndSwapsIdempotentlyAndReadsV9() = runBlocking {
        val srcRecipes = DietTestRecipeDao()
        val srcGrocery = DietTestGroceryDao()
        val srcDietary = FakeDietaryDao()

        srcDietary.upsertProfile(
            DietaryProfileEntity(
                activePreferencesCsv = "GLUTEN_FREE,DAIRY_FREE",
                customAvoidKeywordsCsv = "cilantro,mushrooms",
                updatedAt = 1_700_000_000_000L
            )
        )
        srcDietary.insertSwap(
            AppliedIngredientSwapEntity(
                recipeId = "r_alfredo",
                ingredientKey = "whole milk",
                originalName = "Whole milk",
                replacementName = "Oat milk",
                ratioNote = "1:1",
                createdAt = 1_700_000_001_000L
            )
        )

        val json = LocalBackupManager.exportBackupJson(
            recipeDao = srcRecipes,
            groceryDao = srcGrocery,
            dietaryDao = srcDietary
        )
        assertTrue(json.contains("\"version\": 11"))
        assertTrue(json.contains("\"dietaryProfile\""))
        assertTrue(json.contains("\"appliedIngredientSwaps\""))
        assertTrue(json.contains("Oat milk"))

        val dstRecipes = DietTestRecipeDao()
        val dstGrocery = DietTestGroceryDao()
        val dstDietary = FakeDietaryDao()

        val first = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            dietaryDao = dstDietary
        ).getOrThrow()
        assertTrue(first.restoredDietaryProfile)
        assertEquals(1, first.restoredIngredientSwaps)
        val restoredDomain = dstDietary.getProfileSnapshot()!!.toDomain()
        assertEquals(setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.DAIRY_FREE), restoredDomain.activePreferences)
        assertEquals(listOf("cilantro", "mushrooms"), restoredDomain.customAvoidKeywords)

        val second = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            dietaryDao = dstDietary
        ).getOrThrow()
        assertEquals(0, second.restoredIngredientSwaps)
        assertEquals(1, dstDietary.getAllSwapsSnapshot().size)

        val legacyV9 = """{"app":"OpenKitchen","version":9,"savedRecipes":[],"groceryItems":[],"importedRecipes":[]}"""
        val legacyResult = LocalBackupManager.importBackupJson(
            jsonString = legacyV9,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            dietaryDao = dstDietary
        )
        assertTrue(legacyResult.isSuccess)
    }

    @Test
    fun dietaryProfileSheet_togglesPreferencesAddsCustomKeywordAndSaves() {
        var savedProfile: UserDietaryProfile? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                DietaryProfileSheet(
                    currentProfile = UserDietaryProfile(),
                    onSave = { savedProfile = it },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("chip_diet_pref_GLUTEN_FREE").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("chip_diet_pref_DAIRY_FREE").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("input_custom_avoid").performScrollTo().performTextInput("cilantro")
        composeTestRule.onNodeWithTag("btn_add_custom_avoid").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_save_dietary_profile").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedProfile)
        assertEquals(
            setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.DAIRY_FREE),
            savedProfile!!.activePreferences
        )
        assertEquals(listOf("cilantro"), savedProfile!!.customAvoidKeywords)
    }

    @Test
    fun recipeDetailScreen_showsDietaryBannerAndAppliesSwap() {
        val recipe = samplePastaRecipe()
        val profile = UserDietaryProfile(activePreferences = setOf(DietaryPreference.DAIRY_FREE))
        var appliedPair: Pair<String, String>? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = recipe,
                    currentServings = 4,
                    isBookmarked = true,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {},
                    dietaryProfile = profile,
                    onOpenDietaryProfile = {},
                    onApplySwap = { orig, opt -> appliedPair = orig to opt.substituteName }
                )
            }
        }

        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("card_recipe_dietary_banner"))
        composeTestRule.onNodeWithTag("card_recipe_dietary_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_apply_swap_1_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Whole milk", appliedPair?.first)
        assertEquals("Oat milk", appliedPair?.second)
    }

    @Test
    fun cookModeScreen_showsDietarySwapsPillAndOpensSheet() {
        val recipe = samplePastaRecipe()
        val profile = UserDietaryProfile(activePreferences = setOf(DietaryPreference.DAIRY_FREE))

        composeTestRule.setContent {
            MyApplicationTheme {
                CookModeScreen(
                    recipe = recipe,
                    currentStepIndex = 0,
                    keepScreenOn = false,
                    servingMultiplier = 1f,
                    onStepChange = {},
                    onNextStep = {},
                    onPrevStep = {},
                    onToggleKeepScreenOn = {},
                    onExitCookMode = {},
                    dietaryProfile = profile,
                    onApplySwap = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("btn_cook_dietary_swaps").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sheet_cook_mode_swaps").assertIsDisplayed()
    }

    @Test
    fun cookbookScreen_showsAllergenBadgeOnConflictingRecipeCard() {
        val recipe = samplePastaRecipe()
        val profile = UserDietaryProfile(activePreferences = setOf(DietaryPreference.DAIRY_FREE))

        composeTestRule.setContent {
            MyApplicationTheme {
                CookbookScreen(
                    savedRecipes = listOf(recipe),
                    onRecipeClick = {},
                    onStartCooking = {},
                    onRemoveRecipe = {},
                    onExploreClick = {},
                    onOpenDietaryProfileClick = {},
                    dietaryProfile = profile
                )
            }
        }

        composeTestRule.onNodeWithTag("btn_cookbook_dietary_profile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_dietary_badge_r_alfredo", useUnmergedTree = true).assertIsDisplayed()
    }

    private class FakeDietaryDao : DietaryDao {
        private var nextId = 1L
        private val profile = MutableStateFlow<DietaryProfileEntity?>(null)
        private val swaps = MutableStateFlow<List<AppliedIngredientSwapEntity>>(emptyList())

        override fun getProfile(): Flow<DietaryProfileEntity?> = profile
        override suspend fun getProfileSnapshot(): DietaryProfileEntity? = profile.value
        override suspend fun upsertProfile(entity: DietaryProfileEntity) {
            profile.value = entity
        }
        override fun getAllSwaps(): Flow<List<AppliedIngredientSwapEntity>> = swaps
        override suspend fun getAllSwapsSnapshot(): List<AppliedIngredientSwapEntity> = swaps.value
        override suspend fun insertSwap(entity: AppliedIngredientSwapEntity): Long {
            val id = if (entity.id == 0L) nextId++ else entity.id
            swaps.value = swaps.value.filterNot { it.id == id } + entity.copy(id = id)
            return id
        }
        override suspend fun insertSwaps(entities: List<AppliedIngredientSwapEntity>) {
            entities.forEach { insertSwap(it) }
        }
        override suspend fun deleteSwap(recipeId: String, ingredientKey: String) {
            swaps.value = swaps.value.filterNot { it.recipeId == recipeId && it.ingredientKey == ingredientKey }
        }
        override suspend fun deleteSwapsForRecipe(recipeId: String) {
            swaps.value = swaps.value.filterNot { it.recipeId == recipeId }
        }
        override suspend fun clearAllSwaps() {
            swaps.value = emptyList()
        }
    }

    private class DietTestRecipeDao : RecipeDao {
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

    private class DietTestGroceryDao : GroceryDao {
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
