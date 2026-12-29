package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.local.VoicePreferencesSnapshot
import com.example.data.model.IngredientItem
import com.example.data.model.Recipe
import com.example.ui.components.CookTimerFormatter
import com.example.ui.components.CookTimerManager
import com.example.ui.components.CookTtsController
import com.example.ui.components.CookVoiceCommand
import com.example.ui.components.CookVoiceCommandController
import com.example.ui.components.CookVoiceCommandParser
import com.example.ui.components.VoiceErrorReason
import com.example.ui.screens.CookModeScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class VoiceCommandsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleVoiceRecipe(): Recipe = Recipe(
        id = "voice_pasta_1",
        name = "Garlic Butter Pasta",
        category = "Pasta",
        area = "Italian",
        instructions = "1. Boil salted water for 8 minutes.\n\n2. Saute garlic in butter for 2 minutes.\n\n3. Toss pasta with herbs and serve warm.",
        thumbnailUrl = "",
        tags = listOf("Quick"),
        youtubeUrl = null,
        sourceUrl = null,
        ingredients = listOf(
            IngredientItem("Spaghetti", "400 g"),
            IngredientItem("Garlic", "4 cloves"),
            IngredientItem("Butter", "3 tbsp")
        ),
        baseServings = 4,
        prepTimeMinutes = 20,
        difficulty = "Easy"
    )

    @Test
    fun parser_recognizesStepNavigationAndJumpCommands() {
        assertEquals(CookVoiceCommand.NextStep, CookVoiceCommandParser.parse("Next step"))
        assertEquals(CookVoiceCommand.NextStep, CookVoiceCommandParser.parse("continue"))
        assertEquals(CookVoiceCommand.PreviousStep, CookVoiceCommandParser.parse("go back"))
        assertEquals(CookVoiceCommand.PreviousStep, CookVoiceCommandParser.parse("Previous"))
        assertEquals(CookVoiceCommand.RepeatStep, CookVoiceCommandParser.parse("repeat that"))
        assertEquals(CookVoiceCommand.RepeatStep, CookVoiceCommandParser.parse("read step aloud"))
        assertEquals(CookVoiceCommand.JumpToStep(3), CookVoiceCommandParser.parse("go to step 3"))
        assertEquals(CookVoiceCommand.JumpToStep(2), CookVoiceCommandParser.parse("step two"))
    }

    @Test
    fun parser_recognizesTimerAndKitchenToolCommands() {
        assertEquals(CookVoiceCommand.StartTimer, CookVoiceCommandParser.parse("start timer"))
        assertEquals(CookVoiceCommand.PauseTimer, CookVoiceCommandParser.parse("pause the timer"))
        assertEquals(CookVoiceCommand.ResetTimer, CookVoiceCommandParser.parse("reset timer"))
        assertEquals(CookVoiceCommand.SetTimer(300), CookVoiceCommandParser.parse("set timer for 5 minutes"))
        assertEquals(CookVoiceCommand.SetTimer(90), CookVoiceCommandParser.parse("timer 90 seconds"))
        assertEquals(CookVoiceCommand.SetTimer(60), CookVoiceCommandParser.parse("set timer for a minute"))
        assertEquals(CookVoiceCommand.AdjustTimer(120), CookVoiceCommandParser.parse("add two minutes"))
        assertEquals(CookVoiceCommand.AdjustTimer(-30), CookVoiceCommandParser.parse("subtract 30 seconds"))
        assertEquals(CookVoiceCommand.ShowIngredients, CookVoiceCommandParser.parse("show ingredients"))
        assertEquals(CookVoiceCommand.HideIngredients, CookVoiceCommandParser.parse("close ingredients"))
        assertEquals(CookVoiceCommand.OpenChefAssistant, CookVoiceCommandParser.parse("ask chef"))
        assertEquals(CookVoiceCommand.CompleteDish, CookVoiceCommandParser.parse("finish cooking"))
        assertEquals(CookVoiceCommand.StopListening, CookVoiceCommandParser.parse("stop listening"))
    }

    @Test
    fun parser_returnsBestMatchFromHypothesesAndNullForChatter() {
        val best = CookVoiceCommandParser.parseBest(listOf("hmm maybe", "add 1 minute please"))
        assertNotNull(best)
        assertEquals(CookVoiceCommand.AdjustTimer(60), best!!.second)
        assertNull(CookVoiceCommandParser.parse("hello kitchen how is the weather"))
    }

    @Test
    fun localBackupV7_roundTripsVoicePreferencesAndSupportsLegacyV6() = runBlocking {
        val srcRecipes = VoiceTestRecipeDao()
        val srcGrocery = VoiceTestGroceryDao()
        val savedVoicePrefs = VoicePreferencesSnapshot(
            voiceCommandsEnabled = true,
            voiceContinuousMode = false,
            ttsAutoRead = true,
            ttsSpeechRate = 1.2f
        )

        val exportedJson = LocalBackupManager.exportBackupJson(
            recipeDao = srcRecipes,
            groceryDao = srcGrocery,
            voicePreferences = savedVoicePrefs
        )
        assertTrue(exportedJson.contains("\"version\": 11"))
        assertTrue(exportedJson.contains("\"voicePreferences\""))
        assertTrue(exportedJson.contains("\"voiceCommandsEnabled\": true"))

        var restoredPrefs: VoicePreferencesSnapshot? = null
        val restoreResult = LocalBackupManager.importBackupJson(
            jsonString = exportedJson,
            recipeDao = VoiceTestRecipeDao(),
            groceryDao = VoiceTestGroceryDao(),
            onRestoreVoicePreferences = { restoredPrefs = it }
        )
        assertTrue(restoreResult.isSuccess)
        assertTrue(restoreResult.getOrThrow().restoredVoicePreferences)
        assertEquals(savedVoicePrefs, restoredPrefs)

        // Legacy v6 backup without voicePreferences still imports cleanly
        val legacyV6Json = """
            {
              "app": "OpenKitchen",
              "version": 6,
              "savedRecipes": [],
              "groceryItems": []
            }
        """.trimIndent()
        var legacyCalled = false
        val legacyResult = LocalBackupManager.importBackupJson(
            jsonString = legacyV6Json,
            recipeDao = VoiceTestRecipeDao(),
            groceryDao = VoiceTestGroceryDao(),
            onRestoreVoicePreferences = { legacyCalled = true }
        )
        assertTrue(legacyResult.isSuccess)
        assertFalse(legacyResult.getOrThrow().restoredVoicePreferences)
        assertFalse(legacyCalled)
    }

    @Test
    fun cookMode_voiceCommandsControlStepsTimersAndGuideDialog() {
        val recipe = sampleVoiceRecipe()
        val fakeTts = FakeCookTtsController()
        val fakeVoice = FakeCookVoiceCommandController()
        val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val timerManager = CookTimerManager(timerScope)

        var currentStep by mutableIntStateOf(0)
        var voiceEnabled by mutableStateOf(false)
        var continuousMode by mutableStateOf(true)

        try {
            composeTestRule.setContent {
                MyApplicationTheme {
                    CookModeScreen(
                        recipe = recipe,
                        currentStepIndex = currentStep,
                        keepScreenOn = true,
                        servingMultiplier = 1f,
                        voiceCommandsEnabled = voiceEnabled,
                        voiceContinuousMode = continuousMode,
                        onVoiceCommandsEnabledChange = { voiceEnabled = it },
                        onVoiceContinuousModeChange = { continuousMode = it },
                        onStepChange = { currentStep = it },
                        onNextStep = { currentStep = (currentStep + 1).coerceAtMost(recipe.steps.lastIndex) },
                        onPrevStep = { currentStep = (currentStep - 1).coerceAtLeast(0) },
                        onToggleKeepScreenOn = {},
                        onExitCookMode = {},
                        ttsController = fakeTts,
                        voiceCommandController = fakeVoice,
                        timerManager = timerManager
                    )
                }
            }

            // Toggle hands-free voice button on
            composeTestRule.onNodeWithTag("btn_cook_voice_commands").assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()
            assertTrue(voiceEnabled)
            assertTrue(fakeVoice.isListening)
            composeTestRule.onNodeWithTag("voice_command_feedback_banner").assertIsDisplayed()

            // Dispatch spoken commands through the fake controller
            composeTestRule.runOnIdle {
                fakeVoice.simulateCommand(CookVoiceCommand.NextStep)
            }
            composeTestRule.waitForIdle()
            assertEquals(1, currentStep)

            composeTestRule.runOnIdle {
                fakeVoice.simulateCommand(CookVoiceCommand.JumpToStep(3))
            }
            composeTestRule.waitForIdle()
            assertEquals(2, currentStep)

            composeTestRule.runOnIdle {
                fakeVoice.simulateCommand(CookVoiceCommand.SetTimer(300))
            }
            composeTestRule.waitForIdle()
            val timerKey = CookTimerFormatter.stepTimerKey(recipe.id, 2)
            val createdTimer = timerManager.timers.value[timerKey]
            assertNotNull(createdTimer)
            assertEquals(300, createdTimer!!.totalSeconds)
            assertTrue(createdTimer.isRunning)

            // Open voice guide dialog and toggle continuous listening
            composeTestRule.onNodeWithTag("btn_cook_voice_help")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeTestRule.onNodeWithTag("voice_commands_guide_dialog").assertIsDisplayed()
            composeTestRule.onNodeWithTag("switch_voice_continuous_mode").performClick()
            composeTestRule.waitForIdle()
            assertFalse(continuousMode)
            composeTestRule.onNodeWithTag("btn_close_voice_guide").performClick()
            composeTestRule.waitForIdle()
        } finally {
            timerManager.stopAll()
            timerScope.cancel()
        }
    }

    @Test
    fun recipeDetail_handsFreeVoicePillTriggersCallback() {
        val recipe = sampleVoiceRecipe()
        var handsFreeLaunched = false

        composeTestRule.setContent {
            MyApplicationTheme {
                RecipeDetailScreen(
                    recipe = recipe,
                    currentServings = 4,
                    isBookmarked = false,
                    userNotesDraft = "",
                    onServingsChange = {},
                    onBookmarkToggle = {},
                    onStartCooking = {},
                    voiceCommandsEnabled = false,
                    onStartHandsFreeCook = { handsFreeLaunched = true },
                    onNotesDraftChange = {},
                    onSaveNotes = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("recipe_detail_list")
            .performScrollToNode(hasTestTag("btn_detail_hands_free_cook"))
        composeTestRule.onNodeWithTag("btn_detail_hands_free_cook")
            .assertIsDisplayed()
            .performClick()

        assertTrue(handsFreeLaunched)
    }
}

private class FakeCookTtsController : CookTtsController {
    override val isReady: Boolean = true
    override val isAvailable: Boolean = true
    override var isSpeaking: Boolean by mutableStateOf(false)
    override var speechRate: Float = 1.0f
    val spokenTexts = mutableListOf<String>()

    override fun speak(text: String) {
        spokenTexts.add(text)
        isSpeaking = true
    }

    override fun stop() {
        isSpeaking = false
    }

    override fun updateSpeechRate(rate: Float) {
        speechRate = rate
    }

    override fun shutdown() {
        isSpeaking = false
    }
}

private class FakeCookVoiceCommandController : CookVoiceCommandController {
    override var isAvailable: Boolean = true
    override var isListening: Boolean by mutableStateOf(false)
    override var lastHeardTranscript: String? by mutableStateOf(null)
    override var lastMatchedCommand: CookVoiceCommand? by mutableStateOf(null)
    override var lastError: VoiceErrorReason by mutableStateOf(VoiceErrorReason.NONE)
    override var continuousMode: Boolean by mutableStateOf(true)
    var pausedForTts: Boolean = false
        private set

    private var listener: (CookVoiceCommand) -> Unit = {}

    override fun startListening() {
        isListening = true
    }

    override fun stopListening() {
        isListening = false
    }

    override fun setPausedForTts(paused: Boolean) {
        pausedForTts = paused
    }

    override fun setCommandListener(listener: (CookVoiceCommand) -> Unit) {
        this.listener = listener
    }

    override fun clearFeedback() {
        lastHeardTranscript = null
        lastMatchedCommand = null
        lastError = VoiceErrorReason.NONE
    }

    override fun release() {
        isListening = false
    }

    fun simulateCommand(command: CookVoiceCommand) {
        lastMatchedCommand = command
        listener(command)
    }
}

private class VoiceTestRecipeDao : RecipeDao {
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
    override suspend fun updateUserNotes(id: String, notes: String) = Unit
}

private class VoiceTestGroceryDao : GroceryDao {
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
