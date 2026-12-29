package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.ImportedRecipeDao
import com.example.data.local.ImportedRecipeEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.ImportConfidence
import com.example.data.model.ImportedRecipeDraft
import com.example.data.model.IngredientItem
import com.example.data.model.Recipe
import com.example.data.model.RecipeImportParser
import com.example.data.model.RecipeImportSourceType
import com.example.ui.components.RecipeImportSheet
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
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
@Config(sdk = [34])
class RecipeImportTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun normalizeAndValidateUrl_acceptsPublicWebAndRejectsUnsafeHosts() {
        assertEquals(
            "https://cooking.example.com/pasta",
            RecipeImportParser.normalizeAndValidateUrl("https://cooking.example.com/pasta")
        )
        assertEquals(
            "http://recipes.example.org/soup",
            RecipeImportParser.normalizeAndValidateUrl("http://recipes.example.org/soup")
        )
        assertEquals(
            "https://example.com/tacos",
            RecipeImportParser.normalizeAndValidateUrl("example.com/tacos")
        )
        assertEquals(
            "https://fda.gov/recipe",
            RecipeImportParser.normalizeAndValidateUrl("https://fda.gov/recipe")
        )

        assertNull(RecipeImportParser.normalizeAndValidateUrl(""))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("file:///etc/passwd"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("javascript:alert(1)"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://localhost/recipe"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://127.0.0.1:8080/recipe"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://192.168.1.10/recipe"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://10.0.0.5/recipe"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://172.16.0.1/recipe"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://[fc00::1]/recipe"))
        assertNull(RecipeImportParser.normalizeAndValidateUrl("http://[fe80::1]/recipe"))
    }

    @Test
    fun parseHtml_extractsSchemaOrgJsonLdGraphRecipe() {
        val html = """
            <!doctype html>
            <html>
            <head>
              <script type="application/ld+json">
              {
                "@context": "https://schema.org",
                "@graph": [
                  { "@type": "WebPage", "name": "Blog" },
                  {
                    "@type": "Recipe",
                    "name": "Creamy Garlic Mushroom Risotto",
                    "image": { "@type": "ImageObject", "url": "https://cdn.example.com/risotto.jpg" },
                    "recipeCategory": "Vegetarian",
                    "recipeCuisine": "Italian",
                    "recipeYield": "4 servings",
                    "prepTime": "PT15M",
                    "totalTime": "PT1H15M",
                    "recipeIngredient": [
                      "1 1/2 cups arborio rice",
                      "400 g cremini mushrooms",
                      "2 tbsp butter"
                    ],
                    "recipeInstructions": [
                      { "@type": "HowToStep", "text": "Saute the mushrooms in butter until golden." },
                      { "@type": "HowToStep", "text": "Add arborio rice and simmer with warm broth." }
                    ],
                    "nutrition": {
                      "calories": "480 calories",
                      "proteinContent": "14 g",
                      "carbohydrateContent": "62 g",
                      "fatContent": "18 g"
                    }
                  }
                ]
              }
              </script>
            </head>
            <body></body>
            </html>
        """.trimIndent()

        val draft = RecipeImportParser.parseHtml(html, "https://www.example.com/risotto")
        assertNotNull(draft)
        draft!!
        assertEquals(RecipeImportSourceType.URL, draft.sourceType)
        assertEquals(ImportConfidence.HIGH, draft.confidence)
        assertEquals("example.com", draft.sourceDomain)
        assertEquals("Creamy Garlic Mushroom Risotto", draft.recipe.name)
        assertEquals("https://cdn.example.com/risotto.jpg", draft.recipe.thumbnailUrl)
        assertEquals(4, draft.recipe.baseServings)
        assertEquals(75, draft.recipe.prepTimeMinutes)
        assertEquals(3, draft.recipe.ingredients.size)
        assertEquals(2, draft.recipe.steps.size)
        assertEquals(480, draft.recipe.nutrition?.calories)
        assertEquals(14, draft.recipe.nutrition?.proteinGrams)
        assertEquals(62, draft.recipe.nutrition?.carbsGrams)
        assertEquals(18, draft.recipe.nutrition?.fatGrams)
    }

    @Test
    fun parseHtml_fallsBackToOpenGraphMetaAndTextWhenNoJsonLd() {
        val html = """
            <!doctype html>
            <html>
            <head>
              <meta property="og:title" content="Crispy Garlic Potatoes" />
              <meta property="og:image" content="https://cdn.example.com/potatoes.jpg" />
            </head>
            <body>
              <h1>Crispy Garlic Potatoes</h1>
              <p>Servings: 4</p>
              <p>Prep time: 25 min</p>
              <h2>Ingredients</h2>
              <ul>
                <li>2 lbs baby potatoes</li>
                <li>3 tbsp olive oil</li>
              </ul>
              <h2>Instructions</h2>
              <ol>
                <li>Toss potatoes with olive oil and salt.</li>
                <li>Roast at 425F for 25 minutes until crispy.</li>
              </ol>
            </body>
            </html>
        """.trimIndent()

        val draft = RecipeImportParser.parseHtml(html, "https://foodblog.example.org/potatoes")
        assertNotNull(draft)
        draft!!
        assertEquals(RecipeImportSourceType.URL, draft.sourceType)
        assertEquals(ImportConfidence.MEDIUM, draft.confidence)
        assertEquals("Crispy Garlic Potatoes", draft.recipe.name)
        assertEquals("https://cdn.example.com/potatoes.jpg", draft.recipe.thumbnailUrl)
        assertEquals(4, draft.recipe.baseServings)
        assertTrue(draft.recipe.ingredients.isNotEmpty())
        assertTrue(draft.recipe.steps.isNotEmpty())
    }

    @Test
    fun parsePlainText_andSplitIngredientLine_extractFullRecipe() {
        val rawText = """
            Smoky Chickpea Tacos
            Servings: 3
            Prep time: 20 minutes

            Ingredients:
            - 1 1/2 cups cooked chickpeas
            - 2 tbsp olive oil
            - 6 small corn tortillas

            Instructions:
            1. Toss chickpeas with smoked paprika and olive oil.
            2. Pan-sear for 8 minutes until crisp.
            3. Serve in warm tortillas.

            Notes:
            Add pickled onions for extra brightness.
        """.trimIndent()

        val draft = RecipeImportParser.parsePlainText(rawText)
        assertNotNull(draft)
        draft!!
        assertEquals(RecipeImportSourceType.TEXT, draft.sourceType)
        assertEquals("Smoky Chickpea Tacos", draft.recipe.name)
        assertEquals(3, draft.recipe.baseServings)
        assertEquals(20, draft.recipe.prepTimeMinutes)
        assertEquals(3, draft.recipe.ingredients.size)
        assertEquals(3, draft.recipe.steps.size)
        assertTrue(draft.recipe.userNotes.orEmpty().contains("pickled onions"))

        val split = RecipeImportParser.splitIngredientLine("1 1/2 cups rolled oats")
        assertEquals("1 1/2 cups", split.measure)
        assertEquals("rolled oats", split.name)
    }

    @Test
    fun localBackupV9_roundTripsImportedRecipesIdempotentlyAndReadsV8() = runBlocking {
        val srcRecipes = ImportTestRecipeDao()
        val srcGrocery = ImportTestGroceryDao()
        val srcImports = FakeImportedRecipeDao()

        val imported = Recipe(
            id = "custom_import_1",
            name = "Lemon Garlic Pasta",
            category = "Pasta",
            area = "Italian",
            instructions = "Boil pasta.\n\nToss with lemon garlic butter.",
            thumbnailUrl = "",
            tags = listOf("Imported"),
            youtubeUrl = null,
            sourceUrl = "https://example.com/lemon-pasta",
            ingredients = listOf(IngredientItem("Spaghetti", "400 g")),
            baseServings = 4,
            prepTimeMinutes = 20,
            difficulty = "Easy",
            isCustom = true
        )
        srcRecipes.insertSavedRecipe(SavedRecipeEntity.fromRecipe(imported))
        srcImports.insertImport(
            ImportedRecipeEntity(
                recipeId = imported.id,
                recipeName = imported.name,
                sourceType = RecipeImportSourceType.URL.name,
                sourceUrl = imported.sourceUrl,
                sourceDomain = "example.com",
                rawExcerpt = "Lemon Garlic Pasta",
                importedAt = 1_700_000_000_000L
            )
        )

        val json = LocalBackupManager.exportBackupJson(
            recipeDao = srcRecipes,
            groceryDao = srcGrocery,
            importedRecipeDao = srcImports
        )
        assertTrue(json.contains("\"version\": 11"))
        assertTrue(json.contains("\"importedRecipes\""))
        assertTrue(json.contains("example.com"))

        val dstRecipes = ImportTestRecipeDao()
        val dstGrocery = ImportTestGroceryDao()
        val dstImports = FakeImportedRecipeDao()

        val first = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            importedRecipeDao = dstImports
        ).getOrThrow()
        assertEquals(1, first.restoredImports)
        assertEquals(1, dstImports.getAllImportsSnapshot().size)

        val second = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            importedRecipeDao = dstImports
        ).getOrThrow()
        assertEquals(0, second.restoredImports)
        assertEquals(1, dstImports.getAllImportsSnapshot().size)

        val legacyV8 = """{"app":"OpenKitchen","version":8,"savedRecipes":[],"groceryItems":[]}"""
        val legacyResult = LocalBackupManager.importBackupJson(
            jsonString = legacyV8,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            importedRecipeDao = dstImports
        )
        assertTrue(legacyResult.isSuccess)
    }

    @Test
    fun recipeImportSheet_parsesTextPreviewsTogglesGrocerySavesAndManagesHistory() {
        val sampleDraft = ImportedRecipeDraft(
            recipe = Recipe(
                id = "custom_preview_1",
                name = "Honey Mustard Salmon",
                category = "Seafood",
                area = "",
                instructions = "Brush salmon with honey mustard.\n\nBake for 14 minutes.",
                thumbnailUrl = "",
                tags = emptyList(),
                youtubeUrl = null,
                sourceUrl = "https://example.com/salmon",
                ingredients = listOf(IngredientItem("Salmon fillet", "2 fillets")),
                baseServings = 2,
                prepTimeMinutes = 20,
                difficulty = "Easy",
                isCustom = true
            ),
            sourceType = RecipeImportSourceType.TEXT,
            sourceUrl = null,
            sourceDomain = "Pasted Text",
            rawExcerpt = "Honey Mustard Salmon",
            confidence = ImportConfidence.MEDIUM
        )
        val historyItem = ImportedRecipeEntity(
            id = 42L,
            recipeId = "custom_old_1",
            recipeName = "Tomato Soup",
            sourceType = RecipeImportSourceType.URL.name,
            sourceUrl = "https://example.com/soup",
            sourceDomain = "example.com",
            rawExcerpt = "Tomato Soup"
        )

        var errorMessage by mutableStateOf<String?>(null)
        var previewDraft by mutableStateOf<ImportedRecipeDraft?>(null)
        var parsedText = ""
        var savedWithGrocery: Boolean? = null
        var deletedHistoryId: Long? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeImportSheet(
                    isImporting = false,
                    errorMessage = errorMessage,
                    previewDraft = previewDraft,
                    importHistory = listOf(historyItem),
                    addToGroceryDefault = false,
                    onDismiss = {},
                    onFetchUrl = { errorMessage = "Enter a valid public http or https link." },
                    onParseText = {
                        parsedText = it
                        previewDraft = sampleDraft
                    },
                    onClearError = { errorMessage = null },
                    onResetDraft = { previewDraft = null },
                    onSaveDraft = { _, addGrocery -> savedWithGrocery = addGrocery },
                    onEditDraft = {},
                    onOpenHistoryRecipe = {},
                    onDeleteHistoryItem = { deletedHistoryId = it }
                )
            }
        }

        // URL tab validation error banner
        composeTestRule.onNodeWithTag("input_import_url").performTextInput("javascript:alert(1)")
        composeTestRule.onNodeWithTag("btn_import_fetch_url").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_error_banner").assertIsDisplayed()

        // Switch to Paste Text tab and parse
        composeTestRule.onNodeWithTag("tab_import_text").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_import_text").performTextInput("Honey Mustard Salmon")
        composeTestRule.onNodeWithTag("btn_import_parse_text").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Honey Mustard Salmon", parsedText)

        // Preview card, toggle add-to-grocery, and save
        composeTestRule.onNodeWithTag("import_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_import_add_grocery").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_import_save_recipe").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, savedWithGrocery)

        // History row & delete action
        composeTestRule.onNodeWithTag("import_history_row_42").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_delete_import_42").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(42L, deletedHistoryId)
    }

    @Test
    fun recipeDetailScreen_showsImportedBadgeAndSourcePillForImportedRecipe() {
        val importedRecipe = Recipe(
            id = "custom_imp_99",
            name = "Garlic Butter Noodles",
            category = "Pasta",
            area = "Asian",
            instructions = "Cook noodles.\n\nToss with garlic butter.",
            thumbnailUrl = "",
            tags = emptyList(),
            youtubeUrl = null,
            sourceUrl = "https://example.com/garlic-noodles",
            ingredients = listOf(IngredientItem("Noodles", "200 g")),
            baseServings = 2,
            prepTimeMinutes = 15,
            difficulty = "Easy",
            isCustom = true
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = importedRecipe,
                    currentServings = 2,
                    isBookmarked = true,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("badge_detail_imported", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("btn_detail_open_source"))
        composeTestRule.onNodeWithTag("btn_detail_open_source").assertIsDisplayed()
    }

    private class FakeImportedRecipeDao : ImportedRecipeDao {
        private var nextId = 1L
        private val entries = MutableStateFlow<List<ImportedRecipeEntity>>(emptyList())

        override fun getAllImports(): Flow<List<ImportedRecipeEntity>> =
            entries.map { list -> list.sortedByDescending { it.importedAt } }

        override suspend fun getAllImportsSnapshot(): List<ImportedRecipeEntity> =
            entries.value.sortedByDescending { it.importedAt }

        override suspend fun insertImport(entity: ImportedRecipeEntity): Long {
            val id = if (entity.id == 0L) nextId++ else entity.id
            entries.value = entries.value.filterNot { it.id == id } + entity.copy(id = id)
            return id
        }

        override suspend fun insertImports(entities: List<ImportedRecipeEntity>) {
            entities.forEach { insertImport(it) }
        }

        override suspend fun deleteById(id: Long) {
            entries.value = entries.value.filterNot { it.id == id }
        }

        override suspend fun deleteByRecipeId(recipeId: String) {
            entries.value = entries.value.filterNot { it.recipeId == recipeId }
        }

        override suspend fun clearAll() {
            entries.value = emptyList()
        }
    }

    private class ImportTestRecipeDao : RecipeDao {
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

    private class ImportTestGroceryDao : GroceryDao {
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
