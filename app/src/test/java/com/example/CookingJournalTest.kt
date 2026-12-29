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
import com.example.data.local.CookbookSection
import com.example.data.local.CookingJournalStats
import com.example.data.local.CookingLogDao
import com.example.data.local.CookingLogEntity
import com.example.data.local.GroceryDao
import com.example.data.local.GroceryItemEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.RecipeCollectionDao
import com.example.data.local.RecipeCollectionEntity
import com.example.data.local.RecipeCollectionItemEntity
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.IngredientItem
import com.example.data.model.Recipe
import com.example.data.repository.CookingJournalRepository
import com.example.ui.screens.CookModeScreen
import com.example.ui.screens.CookbookScreen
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
class CookingJournalTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleRecipe(id: String = "r_pasta", name: String = "Lemon Herb Pasta"): Recipe = Recipe(
        id = id,
        name = name,
        category = "Pasta",
        area = "Italian",
        instructions = "1. Boil salted water for 8 minutes.\n\n2. Toss pasta with lemon and herbs.",
        thumbnailUrl = "",
        tags = listOf("Quick"),
        youtubeUrl = null,
        sourceUrl = null,
        ingredients = listOf(
            IngredientItem("Linguine", "300 g"),
            IngredientItem("Lemon", "1 whole")
        ),
        baseServings = 2,
        prepTimeMinutes = 20,
        difficulty = "Easy"
    )

    @Test
    fun cookingJournalStats_computesTotalsAverageAndLatestRating() {
        val logs = listOf(
            CookingLogEntity(id = 1, recipeId = "r1", recipeName = "Pasta", rating = 5, cookedAt = 3000L),
            CookingLogEntity(id = 2, recipeId = "r1", recipeName = "Pasta", rating = 3, cookedAt = 1000L),
            CookingLogEntity(id = 3, recipeId = "r2", recipeName = "Tacos", rating = 4, cookedAt = 2000L),
            CookingLogEntity(id = 4, recipeId = "r3", recipeName = "Soup", rating = 0, cookedAt = 1500L)
        )
        val stats = CookingJournalStats.compute(logs)

        assertEquals(4, stats.totalCooks)
        assertEquals(3, stats.uniqueDishes)
        assertEquals(4.0f, stats.averageRating, 0.01f)
        assertEquals(5, stats.latestRatingByRecipe["r1"])
        assertEquals(4, stats.latestRatingByRecipe["r2"])
        assertNull(stats.latestRatingByRecipe["r3"])
        assertEquals(2, stats.cookCountByRecipe["r1"])
        assertEquals(1, stats.cookCountByRecipe["r2"])
    }

    @Test
    fun cookingJournalRepository_managesLogsCollectionsAndCascadesDelete() = runBlocking {
        val logDao = FakeCookingLogDao()
        val collectionDao = FakeRecipeCollectionDao()
        val repo = CookingJournalRepository(logDao, collectionDao)
        val pasta = sampleRecipe()

        val logId = repo.logCook(pasta, rating = 5, notes = "Extra basil!", servingsMade = 4)
        assertTrue(logId > 0)
        assertEquals(1, logDao.getAllLogsSnapshot().size)
        assertEquals("Extra basil!", logDao.getAllLogsSnapshot().first().notes)

        val colId = repo.createCollection("Weeknight Dinners")
        assertNotNull(colId)
        assertNull(repo.createCollection("  weeknight dinners "))

        repo.toggleRecipeInCollection(colId!!, pasta.id, currentlyInCollection = false)
        assertEquals(1, collectionDao.getAllMappingsSnapshot().size)

        repo.deleteCollection(colId)
        assertTrue(collectionDao.getAllCollectionsSnapshot().isEmpty())
        assertTrue(collectionDao.getAllMappingsSnapshot().isEmpty())
    }

    @Test
    fun localBackupV8_roundTripsCookingLogsAndCollectionsIdempotently() = runBlocking {
        val srcRecipes = JournalTestRecipeDao()
        val srcGrocery = JournalTestGroceryDao()
        val srcLogs = FakeCookingLogDao()
        val srcCollections = FakeRecipeCollectionDao()

        val pasta = sampleRecipe("r_pasta", "Lemon Herb Pasta")
        srcRecipes.insertSavedRecipe(SavedRecipeEntity.fromRecipe(pasta))
        srcLogs.insertLog(
            CookingLogEntity(
                recipeId = pasta.id,
                recipeName = pasta.name,
                rating = 5,
                notes = "Bright citrus flavor",
                servingsMade = 4,
                cookedAt = 1_700_000_000_000L
            )
        )
        val colId = srcCollections.insertCollection(
            RecipeCollectionEntity(name = "Quick Favorites", createdAt = 1_700_000_000_000L)
        )
        srcCollections.addRecipeToCollection(
            RecipeCollectionItemEntity(collectionId = colId, recipeId = pasta.id, addedAt = 1_700_000_001_000L)
        )

        val json = LocalBackupManager.exportBackupJson(
            recipeDao = srcRecipes,
            groceryDao = srcGrocery,
            cookingLogDao = srcLogs,
            recipeCollectionDao = srcCollections
        )

        assertTrue(json.contains("\"version\": 11"))
        assertTrue(json.contains("\"cookingLogs\""))
        assertTrue(json.contains("\"recipeCollections\""))
        assertTrue(json.contains("Quick Favorites"))
        assertTrue(json.contains("Bright citrus flavor"))

        val dstRecipes = JournalTestRecipeDao()
        val dstGrocery = JournalTestGroceryDao()
        val dstLogs = FakeCookingLogDao()
        val dstCollections = FakeRecipeCollectionDao()

        val firstImport = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            cookingLogDao = dstLogs,
            recipeCollectionDao = dstCollections
        ).getOrThrow()

        assertEquals(1, firstImport.restoredCookingLogs)
        assertEquals(1, firstImport.restoredCollections)
        assertEquals(1, dstLogs.getAllLogsSnapshot().size)
        assertEquals(1, dstCollections.getAllCollectionsSnapshot().size)
        assertEquals(1, dstCollections.getAllMappingsSnapshot().size)

        // Idempotent second import should not duplicate logs or collections
        val secondImport = LocalBackupManager.importBackupJson(
            jsonString = json,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            cookingLogDao = dstLogs,
            recipeCollectionDao = dstCollections
        ).getOrThrow()

        assertEquals(0, secondImport.restoredCookingLogs)
        assertEquals(0, secondImport.restoredCollections)
        assertEquals(1, dstLogs.getAllLogsSnapshot().size)
        assertEquals(1, dstCollections.getAllCollectionsSnapshot().size)

        // Backward compatibility with legacy v7 backup without cookingLogs/recipeCollections
        val legacyV7 = """{"app":"OpenKitchen","version":7,"savedRecipes":[],"groceryItems":[]}"""
        val legacyResult = LocalBackupManager.importBackupJson(
            jsonString = legacyV7,
            recipeDao = dstRecipes,
            groceryDao = dstGrocery,
            cookingLogDao = dstLogs,
            recipeCollectionDao = dstCollections
        )
        assertTrue(legacyResult.isSuccess)
    }

    @Test
    fun cookbookScreen_filtersByCollectionShowsRatingsAndSwitchesToJournal() {
        val pasta = sampleRecipe("r_pasta", "Lemon Herb Pasta")
        val soup = sampleRecipe("r_soup", "Tomato Basil Soup")
        val collection = RecipeCollectionEntity(id = 10L, name = "Weeknight", createdAt = 100L)
        val mappings = listOf(RecipeCollectionItemEntity(collectionId = 10L, recipeId = pasta.id))
        val logs = listOf(
            CookingLogEntity(
                id = 1L,
                recipeId = pasta.id,
                recipeName = pasta.name,
                rating = 5,
                notes = "Family favorite",
                servingsMade = 2,
                cookedAt = 1_700_000_000_000L
            )
        )

        var section by mutableStateOf(CookbookSection.SAVED)
        var selectedCollectionId by mutableStateOf<Long?>(null)
        var createdCollectionName: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                CookbookScreen(
                    savedRecipes = listOf(pasta, soup),
                    onRecipeClick = {},
                    onStartCooking = {},
                    onRemoveRecipe = {},
                    onExploreClick = {},
                    activeSection = section,
                    onSectionChange = { section = it },
                    cookingLogs = logs,
                    collections = listOf(collection),
                    collectionMappings = mappings,
                    selectedCollectionId = selectedCollectionId,
                    onSelectCollection = { selectedCollectionId = it },
                    onCreateCollection = { createdCollectionName = it }
                )
            }
        }

        // Saved rating badge is shown on cooked recipe card
        composeTestRule.onNodeWithTag("saved_rating_badge_r_pasta", useUnmergedTree = true).assertIsDisplayed()

        // Filter by collection "Weeknight"
        composeTestRule.onNodeWithTag("chip_collection_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(10L, selectedCollectionId)
        composeTestRule.onNodeWithTag("saved_recipe_card_r_pasta").assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_recipe_card_r_soup").assertDoesNotExist()

        // Open New Collection dialog and create one
        composeTestRule.onNodeWithTag("btn_cookbook_new_collection").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_create_collection").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_collection_name").performTextInput("Meal Prep")
        composeTestRule.onNodeWithTag("btn_confirm_create_collection").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Meal Prep", createdCollectionName)

        // Switch to Cooking Log (JOURNAL) tab
        composeTestRule.onNodeWithTag("tab_cookbook_journal").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CookbookSection.JOURNAL, section)
        composeTestRule.onNodeWithTag("journal_stats_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cooking_log_card_1").assertIsDisplayed()
    }

    @Test
    fun recipeDetailScreen_logsCookAndAssignsCollections() {
        val recipe = sampleRecipe()
        val collections = listOf(RecipeCollectionEntity(id = 7L, name = "Favorites"))
        var loggedRating = 0
        var loggedNotes = ""
        var toggledCollection: Pair<Long, Boolean>? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = recipe,
                    currentServings = 2,
                    isBookmarked = true,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {},
                    latestRating = 4,
                    cookCount = 2,
                    collections = collections,
                    assignedCollectionIds = emptySet(),
                    onLogCook = { rating, notes ->
                        loggedRating = rating
                        loggedNotes = notes
                    },
                    onToggleCollection = { id, assigned ->
                        toggledCollection = id to assigned
                    },
                    onCreateCollectionAndAssign = {}
                )
            }
        }

        // Scroll to Log Cook pill and open dialog
        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("btn_detail_log_cook"))
        composeTestRule.onNodeWithTag("btn_detail_log_cook").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dialog_log_cook").assertIsDisplayed()
        composeTestRule.onNodeWithTag("log_cook_star_5").performClick()
        composeTestRule.onNodeWithTag("input_log_cook_notes").performTextInput("Zesty and fresh")
        composeTestRule.onNodeWithTag("btn_confirm_log_cook").performClick()
        composeTestRule.waitForIdle()

        assertEquals(5, loggedRating)
        assertEquals("Zesty and fresh", loggedNotes)

        // Open Collections dialog and assign to Favorites
        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("btn_detail_collections"))
        composeTestRule.onNodeWithTag("btn_detail_collections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dialog_assign_collections").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assign_collection_row_7").performClick()
        composeTestRule.waitForIdle()
        assertEquals(7L to false, toggledCollection)
    }

    @Test
    fun cookModeScreen_completionDialogLogsRatingAndExits() {
        val recipe = sampleRecipe()
        var loggedRating = 0
        var loggedNotes = ""
        var exited = false

        composeTestRule.setContent {
            MyApplicationTheme {
                CookModeScreen(
                    recipe = recipe,
                    currentStepIndex = recipe.steps.lastIndex,
                    keepScreenOn = false,
                    servingMultiplier = 1f,
                    onStepChange = {},
                    onNextStep = {},
                    onPrevStep = {},
                    onToggleKeepScreenOn = {},
                    onExitCookMode = { exited = true },
                    onLogCook = { rating, notes ->
                        loggedRating = rating
                        loggedNotes = notes
                    }
                )
            }
        }

        // Tap Complete Dish on the last step
        composeTestRule.onNodeWithTag("btn_cook_next_step").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cook_complete_star_4").performClick()
        composeTestRule.onNodeWithTag("input_cook_complete_notes").performTextInput("Perfect al dente")
        composeTestRule.onNodeWithTag("btn_cook_complete_log_and_finish").performClick()
        composeTestRule.waitForIdle()

        assertEquals(4, loggedRating)
        assertEquals("Perfect al dente", loggedNotes)
        assertTrue(exited)
    }

    private class FakeCookingLogDao : CookingLogDao {
        private var nextId = 1L
        private val logs = MutableStateFlow<List<CookingLogEntity>>(emptyList())

        override fun getAllLogs(): Flow<List<CookingLogEntity>> =
            logs.map { list -> list.sortedByDescending { it.cookedAt } }

        override fun getLogsForRecipe(recipeId: String): Flow<List<CookingLogEntity>> =
            logs.map { list -> list.filter { it.recipeId == recipeId }.sortedByDescending { it.cookedAt } }

        override suspend fun getAllLogsSnapshot(): List<CookingLogEntity> =
            logs.value.sortedByDescending { it.cookedAt }

        override suspend fun insertLog(log: CookingLogEntity): Long {
            val id = if (log.id == 0L) nextId++ else log.id
            val entry = log.copy(id = id)
            logs.value = logs.value.filterNot { it.id == id } + entry
            return id
        }

        override suspend fun insertLogs(logs: List<CookingLogEntity>) {
            logs.forEach { insertLog(it) }
        }

        override suspend fun deleteLogById(id: Long) {
            logs.value = logs.value.filterNot { it.id == id }
        }

        override suspend fun clearAllLogs() {
            logs.value = emptyList()
        }
    }

    private class FakeRecipeCollectionDao : RecipeCollectionDao {
        private var nextId = 1L
        private val collections = MutableStateFlow<List<RecipeCollectionEntity>>(emptyList())
        private val mappings = MutableStateFlow<List<RecipeCollectionItemEntity>>(emptyList())

        override fun getAllCollections(): Flow<List<RecipeCollectionEntity>> = collections
        override suspend fun getAllCollectionsSnapshot(): List<RecipeCollectionEntity> = collections.value

        override suspend fun insertCollection(collection: RecipeCollectionEntity): Long {
            val id = if (collection.id == 0L) nextId++ else collection.id
            val entry = collection.copy(id = id)
            collections.value = collections.value.filterNot { it.id == id } + entry
            return id
        }

        override suspend fun renameCollection(id: Long, name: String) {
            collections.value = collections.value.map { if (it.id == id) it.copy(name = name) else it }
        }

        override suspend fun deleteCollectionById(id: Long) {
            collections.value = collections.value.filterNot { it.id == id }
        }

        override fun getAllMappings(): Flow<List<RecipeCollectionItemEntity>> = mappings
        override suspend fun getAllMappingsSnapshot(): List<RecipeCollectionItemEntity> = mappings.value

        override suspend fun addRecipeToCollection(item: RecipeCollectionItemEntity) {
            if (mappings.value.none { it.collectionId == item.collectionId && it.recipeId == item.recipeId }) {
                mappings.value = mappings.value + item
            }
        }

        override suspend fun addRecipesToCollections(items: List<RecipeCollectionItemEntity>) {
            items.forEach { addRecipeToCollection(it) }
        }

        override suspend fun removeRecipeFromCollection(collectionId: Long, recipeId: String) {
            mappings.value = mappings.value.filterNot { it.collectionId == collectionId && it.recipeId == recipeId }
        }

        override suspend fun deleteMappingsForCollection(collectionId: Long) {
            mappings.value = mappings.value.filterNot { it.collectionId == collectionId }
        }

        override suspend fun deleteMappingsForRecipe(recipeId: String) {
            mappings.value = mappings.value.filterNot { it.recipeId == recipeId }
        }
    }

    private class JournalTestRecipeDao : RecipeDao {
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

    private class JournalTestGroceryDao : GroceryDao {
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
