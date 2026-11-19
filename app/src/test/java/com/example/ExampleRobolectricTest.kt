package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UnitPreferencesRepository
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.ui.components.CookTimerManager
import com.example.ui.components.CookTtsController
import com.example.ui.screens.CookModeScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import java.util.Locale
import com.example.data.ai.ChefCulinaryEngine
import com.example.data.ai.ChefQuickTopic
import com.example.data.ai.ChefResponseSource
import com.example.data.local.RecipeDao
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.CategoryListResponse
import com.example.data.model.MealDto
import com.example.data.model.MealListResponse
import com.example.data.model.NutritionalBreakdown
import com.example.data.model.Recipe
import com.example.data.model.SpoonacularCaloricBreakdownDto
import com.example.data.model.SpoonacularNutrientDto
import com.example.data.model.SpoonacularNutritionDto
import com.example.data.model.SpoonacularRecipeDto
import com.example.data.model.SpoonacularWeightPerServingDto
import com.example.data.remote.GeminiByokApi
import com.example.data.remote.GeminiCandidate
import com.example.data.remote.GeminiContent
import com.example.data.remote.GeminiFailureReason
import com.example.data.remote.GeminiGenerateRequest
import com.example.data.remote.GeminiGenerateResponse
import com.example.data.remote.GeminiPart
import com.example.data.remote.TheMealDbApi
import com.example.data.repository.ChefAssistantRepository
import com.example.ui.components.ChefAssistantSheet
import com.example.ui.viewmodel.ByokVerificationState
import com.example.ui.viewmodel.ChefAssistantTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OpenKitchen", appName)
  }

  @Test
  fun `ingredient scaling scales quantities accurately`() {
    val ingredient = IngredientItem("Flour", "200g")
    val scaledDouble = ingredient.scaleMeasure(2.0f)
    assertEquals("400g", scaledDouble)

    val halfScale = ingredient.scaleMeasure(0.5f)
    assertEquals("100g", halfScale)

    val mixedFraction = IngredientItem("Milk", "1 1/2 cups")
    assertEquals("3 cups", mixedFraction.scaleMeasure(2.0f))

    val unicodeFraction = IngredientItem("Butter", "½ tbsp")
    assertEquals("1 tbsp", unicodeFraction.scaleMeasure(2.0f))
  }

  @Test
  fun `recipe parsing parses steps and timer minutes and hours correctly`() {
    val sampleInstructions = """
      1. Bring salted water to a boil and cook pasta for 10 minutes.
      2. Roast the beef slowly for 1 hour 30 minutes until tender.
      3. Rest for 1.5 hours before carving.
      4. Mix pasta with sauce and simmer for 5 mins before serving.
    """.trimIndent()
    val steps = Recipe.parseInstructions(sampleInstructions)
    assertTrue(steps.size >= 4)
    assertEquals(10 * 60, steps[0].timerSeconds)
    assertEquals(90 * 60, steps[1].timerSeconds)
    assertEquals(90 * 60, steps[2].timerSeconds)
    assertEquals(5 * 60, steps[3].timerSeconds)
  }

  @Test
  fun `nutritional breakdown parses Spoonacular API payload and scales accurately`() {
    val dto = SpoonacularRecipeDto(
      id = 716429L,
      title = "Pasta with Garlic, Scallions, Cauliflower & Breadcrumbs",
      readyInMinutes = 45,
      servings = 2,
      nutrition = SpoonacularNutritionDto(
        nutrients = listOf(
          SpoonacularNutrientDto("Calories", 584.46, "kcal", 29.22),
          SpoonacularNutrientDto("Protein", 19.2, "g", 38.4),
          SpoonacularNutrientDto("Carbohydrates", 83.7, "g", 27.9),
          SpoonacularNutrientDto("Fat", 19.83, "g", 30.5),
          SpoonacularNutrientDto("Fiber", 6.7, "g", 26.8),
          SpoonacularNutrientDto("Sodium", 0.45, "g", 19.5)
        ),
        caloricBreakdown = SpoonacularCaloricBreakdownDto(
          percentProtein = 13.0,
          percentFat = 30.0,
          percentCarbs = 57.0
        ),
        weightPerServing = SpoonacularWeightPerServingDto(320, "g")
      )
    )

    val recipe = dto.toRecipe("Pasta")
    val nutrition = recipe.nutrition
    assertNotNull(nutrition)
    assertEquals(584, nutrition!!.calories)
    assertEquals(19, nutrition.proteinGrams)
    assertEquals(84, nutrition.carbsGrams)
    assertEquals(20, nutrition.fatGrams)
    assertEquals(7, nutrition.fiberGrams)
    assertEquals(77, nutrition.netCarbsGrams)
    assertEquals(450, nutrition.sodiumMg) // converted from 0.45g -> 450mg
    assertEquals(29, nutrition.dailyCaloriePercent)
    assertEquals(320, nutrition.servingWeightGrams)
    assertEquals(0.13f, nutrition.proteinRatio, 0.01f)
    assertEquals(0.57f, nutrition.carbsRatio, 0.01f)
    assertEquals(0.30f, nutrition.fatRatio, 0.01f)

    val doubled = nutrition.scaleFor(2.0f)
    assertEquals(1168, doubled.calories)
    assertEquals(38, doubled.proteinGrams)
    assertEquals(900, doubled.sodiumMg)
    assertEquals(0.57f, doubled.carbsRatio, 0.01f)
  }

  @Test
  fun `nutritional breakdown parses summary fallback and stays null when unavailable`() {
    val fromSummary = NutritionalBreakdown.fromSpoonacular(
      dto = null,
      summaryHtml = "One serving contains <b>412 calories</b>, <b>25g of protein</b>, and <b>14g of fat</b>."
    )
    assertNotNull(fromSummary)
    assertEquals(412, fromSummary!!.calories)
    assertEquals(25, fromSummary.proteinGrams)
    assertEquals(14, fromSummary.fatGrams)
    assertNull(fromSummary.fiberGrams)
    assertNull(fromSummary.sodiumMg)

    // TheMealDB recipe without API nutrition must remain null (no fabricated estimates)
    val mealDbRecipe = Recipe.fromDto(
      MealDto(idMeal = "52772", strMeal = "Teriyaki Chicken", strCategory = "Chicken")
    )
    assertNull(mealDbRecipe.nutrition)
    assertNull(NutritionalBreakdown.fromSpoonacular(null, null))
  }

  @Test
  fun `measurement unit converter converts between metric and imperial accurately`() {
    // Mass conversions
    assertEquals("7.1 oz", MeasurementUnitConverter.formatMeasure("200g", 1.0f, MeasurementSystem.IMPERIAL))
    assertEquals("1.1 lb", MeasurementUnitConverter.formatMeasure("500g", 1.0f, MeasurementSystem.IMPERIAL))
    assertEquals("454 g", MeasurementUnitConverter.formatMeasure("1 lb", 1.0f, MeasurementSystem.METRIC))
    assertEquals("227 g", MeasurementUnitConverter.formatMeasure("8 oz", 1.0f, MeasurementSystem.METRIC))

    // Volume conversions with kitchen fractions & scaling
    assertEquals("237 ml", MeasurementUnitConverter.formatMeasure("1 cup", 1.0f, MeasurementSystem.METRIC))
    assertEquals("473 ml", MeasurementUnitConverter.formatMeasure("1 cup", 2.0f, MeasurementSystem.METRIC))
    assertEquals("½ cup", MeasurementUnitConverter.formatMeasure("120 ml", 1.0f, MeasurementSystem.IMPERIAL))
    assertEquals("2 tbsp", MeasurementUnitConverter.formatMeasure("30 ml", 1.0f, MeasurementSystem.IMPERIAL))
    assertEquals("1 tsp", MeasurementUnitConverter.formatMeasure("5 ml", 1.0f, MeasurementSystem.IMPERIAL))

    // Length conversions
    assertEquals("5.1 cm", MeasurementUnitConverter.formatMeasure("2 inches", 1.0f, MeasurementSystem.METRIC))
    assertEquals("2 in", MeasurementUnitConverter.formatMeasure("5 cm", 1.0f, MeasurementSystem.IMPERIAL))

    // Dual-unit strings prefer the active system
    assertEquals("400g", MeasurementUnitConverter.formatMeasure("400g / 14oz", 1.0f, MeasurementSystem.METRIC))
    assertEquals("14 oz", MeasurementUnitConverter.formatMeasure("400g / 14oz", 1.0f, MeasurementSystem.IMPERIAL))

    // Ranges and trailing prep notes
    assertEquals("237-473 ml", MeasurementUnitConverter.formatMeasure("1-2 cups", 1.0f, MeasurementSystem.METRIC))
    assertEquals("7.1 oz, diced", MeasurementUnitConverter.formatMeasure("200g, diced", 1.0f, MeasurementSystem.IMPERIAL))

    // Non-convertible culinary descriptions stay intact while numeric counts scale
    assertEquals("to taste", MeasurementUnitConverter.formatMeasure("to taste", 2.0f, MeasurementSystem.IMPERIAL))
    assertEquals("4 cloves", MeasurementUnitConverter.formatMeasure("2 cloves", 2.0f, MeasurementSystem.METRIC))
  }

  @Test
  fun `measurement system default respects locale and repository persists choice`() = runTest {
    assertEquals(MeasurementSystem.IMPERIAL, MeasurementSystem.defaultForLocale(Locale.US))
    assertEquals(MeasurementSystem.METRIC, MeasurementSystem.defaultForLocale(Locale.UK))
    assertEquals(MeasurementSystem.METRIC, MeasurementSystem.defaultForLocale(Locale.JAPAN))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UnitPreferencesRepository(context)
    prefsRepo.setMeasurementSystem(MeasurementSystem.IMPERIAL)
    assertEquals(MeasurementSystem.IMPERIAL, prefsRepo.measurementSystemFlow.first())

    prefsRepo.setMeasurementSystem(MeasurementSystem.METRIC)
    assertEquals(MeasurementSystem.METRIC, prefsRepo.measurementSystemFlow.first())
  }

  @Test
  fun `recipe detail screen toggles ingredient measurements between metric and imperial`() {
    val sampleRecipe = Recipe(
      id = "test_1",
      name = "Butter Pasta",
      category = "Pasta",
      area = "Italian",
      instructions = "1. Boil pasta for 10 minutes.",
      thumbnailUrl = "",
      tags = emptyList(),
      youtubeUrl = null,
      sourceUrl = null,
      ingredients = listOf(
        IngredientItem("Flour", "200g"),
        IngredientItem("Milk", "1 cup")
      ),
      baseServings = 2
    )

    var selectedSystem = MeasurementSystem.METRIC

    composeTestRule.setContent {
      val systemState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(selectedSystem)
      }
      MyApplicationTheme {
        RecipeDetailScreen(
          recipe = sampleRecipe,
          currentServings = 2,
          measurementSystem = systemState.value,
          isBookmarked = false,
          userNotesDraft = "",
          onServingsChange = {},
          onMeasurementSystemChange = {
            selectedSystem = it
            systemState.value = it
          },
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
    detailList.performScrollToNode(hasTestTag("btn_unit_metric"))
    composeTestRule.onNodeWithTag("btn_unit_metric").assertIsSelected()

    detailList.performScrollToNode(hasTestTag("ingredient_item_0"))
    composeTestRule.onNodeWithText("200g").assertExists()
    detailList.performScrollToNode(hasTestTag("ingredient_item_1"))
    composeTestRule.onNodeWithText("237 ml").assertExists()

    detailList.performScrollToNode(hasTestTag("btn_unit_imperial"))
    composeTestRule.onNodeWithTag("btn_unit_imperial").performClick()
    composeTestRule.waitForIdle()

    assertEquals(MeasurementSystem.IMPERIAL, selectedSystem)
    composeTestRule.onNodeWithTag("btn_unit_imperial").assertIsSelected()
    detailList.performScrollToNode(hasTestTag("ingredient_item_0"))
    composeTestRule.onNodeWithText("7.1 oz").assertExists()
    detailList.performScrollToNode(hasTestTag("ingredient_item_1"))
    composeTestRule.onNodeWithText("1 cup").assertExists()
  }

  @Test
  fun `tts preferences persist auto read and speech rate in datastore`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UnitPreferencesRepository(context)

    prefsRepo.setTtsAutoRead(true)
    prefsRepo.setTtsSpeechRate(1.2f)
    assertEquals(true, prefsRepo.ttsAutoReadFlow.first())
    assertEquals(1.2f, prefsRepo.ttsSpeechRateFlow.first(), 0.01f)

    prefsRepo.setTtsAutoRead(false)
    prefsRepo.setTtsSpeechRate(0.85f)
    assertEquals(false, prefsRepo.ttsAutoReadFlow.first())
    assertEquals(0.85f, prefsRepo.ttsSpeechRateFlow.first(), 0.01f)
  }

  @Test
  fun `cook mode tts reads steps aloud, supports auto read on step change, and cycles speed`() {
    val sampleRecipe = Recipe(
      id = "cook_tts_1",
      name = "Garlic Butter Pasta",
      category = "Pasta",
      area = "Italian",
      instructions = "1. Boil salted water for 8 minutes.\n2. Toss cooked pasta with garlic butter.",
      thumbnailUrl = "",
      tags = emptyList(),
      youtubeUrl = null,
      sourceUrl = null,
      ingredients = listOf(IngredientItem("Pasta", "200g")),
      baseServings = 2
    )

    val fakeTts = FakeCookTtsController()

    composeTestRule.setContent {
      var stepIndex by remember { mutableIntStateOf(0) }
      var autoRead by remember { mutableStateOf(false) }
      var speechRate by remember { mutableFloatStateOf(1.0f) }

      MyApplicationTheme {
        CookModeScreen(
          recipe = sampleRecipe,
          currentStepIndex = stepIndex,
          keepScreenOn = true,
          servingMultiplier = 1.0f,
          ttsAutoRead = autoRead,
          ttsSpeechRate = speechRate,
          onTtsAutoReadChange = { autoRead = it },
          onTtsSpeechRateChange = { speechRate = it },
          onStepChange = { stepIndex = it },
          onNextStep = { if (stepIndex < 1) stepIndex += 1 },
          onPrevStep = { if (stepIndex > 0) stepIndex -= 1 },
          onToggleKeepScreenOn = {},
          onExitCookMode = {},
          ttsController = fakeTts
        )
      }
    }

    composeTestRule.waitForIdle()
    assertTrue(fakeTts.spokenUtterances.isEmpty())

    // Manual Read Aloud -> Stop
    composeTestRule.onNodeWithTag("btn_cook_tts_play_pause").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, fakeTts.spokenUtterances.size)
    assertTrue(fakeTts.spokenUtterances.last().contains("Step 1 of 2"))
    assertTrue(fakeTts.spokenUtterances.last().contains("Boil salted water"))
    assertTrue(fakeTts.isSpeaking)

    composeTestRule.onNodeWithTag("btn_cook_tts_play_pause").performClick()
    composeTestRule.waitForIdle()
    assertEquals(false, fakeTts.isSpeaking)

    // Cycle Speed: 1.0x -> 1.2x -> 0.85x
    composeTestRule.onNodeWithText("1.0×").assertExists()
    composeTestRule.onNodeWithTag("btn_cook_tts_speed").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1.2×").assertExists()
    assertEquals(1.2f, fakeTts.speechRate, 0.01f)

    // Enable Auto-Read -> immediately speaks step 1, then advancing step automatically speaks step 2
    composeTestRule.onNodeWithTag("btn_cook_tts_auto_read").performClick()
    composeTestRule.waitForIdle()
    assertTrue(fakeTts.spokenUtterances.last().contains("Step 1 of 2"))

    composeTestRule.onNodeWithTag("btn_cook_next_step").performClick()
    composeTestRule.waitForIdle()
    assertTrue(fakeTts.spokenUtterances.last().contains("Step 2 of 2"))
    assertTrue(fakeTts.spokenUtterances.last().contains("Toss cooked pasta"))
  }

  @Test
  fun `cook mode tts shows unavailable banner gracefully when engine is missing`() {
    val sampleRecipe = Recipe(
      id = "cook_tts_2",
      name = "Simple Toast",
      category = "Breakfast",
      area = "American",
      instructions = "1. Toast bread for 2 minutes.",
      thumbnailUrl = "",
      tags = emptyList(),
      youtubeUrl = null,
      sourceUrl = null,
      ingredients = emptyList(),
      baseServings = 1
    )
    val unavailableTts = FakeCookTtsController(initialAvailable = false)

    composeTestRule.setContent {
      MyApplicationTheme {
        CookModeScreen(
          recipe = sampleRecipe,
          currentStepIndex = 0,
          keepScreenOn = true,
          servingMultiplier = 1.0f,
          onStepChange = {},
          onNextStep = {},
          onPrevStep = {},
          onToggleKeepScreenOn = {},
          onExitCookMode = {},
          ttsController = unavailableTts
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Voice guidance unavailable on this device").assertExists()
  }

  @Test
  fun `cook timer manager sets custom duration, adjusts time, ticks to completion, and dismisses`() {
    val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    try {
      val manager = CookTimerManager(testScope)
      val key = "recipe_1_0"

      manager.setDuration(
        key = key,
        recipeId = "recipe_1",
        stepIndex = 0,
        stepNumber = 1,
        label = "Step 1 Timer",
        durationSeconds = 90,
        autoStart = false
      )
      var entry = manager.timers.value[key]!!
      assertEquals(90, entry.totalSeconds)
      assertEquals(90, entry.remainingSeconds)
      assertEquals(false, entry.isRunning)

      // Adjust -1m -> 30s
      manager.adjustSeconds(
        key = key,
        recipeId = "recipe_1",
        stepIndex = 0,
        stepNumber = 1,
        label = "Step 1 Timer",
        defaultSeconds = 90,
        deltaSeconds = -60
      )
      entry = manager.timers.value[key]!!
      assertEquals(30, entry.remainingSeconds)

      // Set 12s and auto-start, then tick down to completion
      manager.setDuration(
        key = key,
        recipeId = "recipe_1",
        stepIndex = 0,
        stepNumber = 1,
        label = "Step 1 Timer",
        durationSeconds = 12,
        autoStart = true
      )
      assertEquals(true, manager.timers.value[key]!!.isRunning)

      repeat(12) { manager.tickOnce() }

      val doneEntry = manager.timers.value[key]!!
      assertEquals(0, doneEntry.remainingSeconds)
      assertEquals(false, doneEntry.isRunning)
      assertEquals(true, doneEntry.isFinished)

      // Dismiss restores total duration in idle state
      manager.dismiss(key)
      val dismissed = manager.timers.value[key]!!
      assertEquals(12, dismissed.remainingSeconds)
      assertEquals(false, dismissed.isFinished)
      assertEquals(false, dismissed.isRunning)
    } finally {
      testScope.cancel()
    }
  }

  @Test
  fun `cook mode screen allows setting custom step countdown and keeps active timers dock across steps`() {
    val sampleRecipe = Recipe(
      id = "cook_timer_ui_1",
      name = "Braised Chicken",
      category = "Chicken",
      area = "French",
      instructions = "1. Sear chicken thighs for 8 minutes.\n2. Simmer vegetables gently.",
      thumbnailUrl = "",
      tags = emptyList(),
      youtubeUrl = null,
      sourceUrl = null,
      ingredients = emptyList(),
      baseServings = 2
    )

    val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val timerManager = CookTimerManager(timerScope)
    val fakeTts = FakeCookTtsController()

    try {
      composeTestRule.setContent {
        var stepIndex by remember { mutableIntStateOf(0) }

        MyApplicationTheme {
          CookModeScreen(
            recipe = sampleRecipe,
            currentStepIndex = stepIndex,
            keepScreenOn = true,
            servingMultiplier = 1.0f,
            onStepChange = { stepIndex = it },
            onNextStep = { if (stepIndex < 1) stepIndex += 1 },
            onPrevStep = { if (stepIndex > 0) stepIndex -= 1 },
            onToggleKeepScreenOn = {},
            onExitCookMode = {},
            ttsController = fakeTts,
            timerManager = timerManager
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("08:00").assertExists()

      // Open custom countdown setter, select 10m preset + 15s, then Start Timer
      composeTestRule.onNodeWithTag("btn_set_timer").performScrollTo().performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("timer_custom_editor").assertExists()

      composeTestRule.onNodeWithTag("btn_timer_preset_10m").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("btn_timer_sec_plus").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("btn_apply_start_timer").performScrollTo().performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithText("10:15").assertExists()
      composeTestRule.onNodeWithTag("timer_custom_editor").assertDoesNotExist()

      // Move to step 2 -> Step 1 timer remains visible and running in the Active Timers Dock
      composeTestRule.onNodeWithTag("btn_cook_next_step").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("timer_dock_step_0").assertExists()

      // Tap the dock chip to jump back to Step 1
      composeTestRule.onNodeWithTag("timer_dock_step_0").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("10:15").assertExists()

      // Quick -1m adjustment reduces remaining time cleanly
      composeTestRule.onNodeWithTag("btn_sub_1min").performScrollTo().performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("09:15").assertExists()
    } finally {
      timerManager.stopAll()
      timerScope.cancel()
    }
  }

  private class FakeCookTtsController(
    initialAvailable: Boolean = true
  ) : CookTtsController {
    override var isReady: Boolean by mutableStateOf(initialAvailable)
    override var isAvailable: Boolean by mutableStateOf(initialAvailable)
    override var isSpeaking: Boolean by mutableStateOf(false)
    override var speechRate: Float by mutableFloatStateOf(1.0f)

    val spokenUtterances = mutableListOf<String>()

    override fun speak(text: String) {
      if (!isAvailable || text.isBlank()) return
      spokenUtterances.add(text)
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

  @Test
  fun `chef culinary engine answers offline substitutions, diet swaps, and respects measurement units`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sampleRecipe = Recipe(
      id = "chef_1",
      name = "Classic Carbonara",
      category = "Pasta",
      area = "Italian",
      instructions = "1. Boil spaghetti for 10 minutes.\n2. Toss with egg yolk and parmesan.",
      thumbnailUrl = "",
      tags = emptyList(),
      youtubeUrl = null,
      sourceUrl = null,
      ingredients = listOf(
        IngredientItem("Spaghetti", "300g"),
        IngredientItem("Egg Yolk", "3"),
        IngredientItem("Parmesan", "80g")
      ),
      baseServings = 2
    )

    val butterReply = ChefCulinaryEngine.answerOffline(
      context = context,
      question = "What can I use if I have no buttermilk?",
      recipe = sampleRecipe,
      measurementSystem = MeasurementSystem.IMPERIAL
    )
    assertEquals(ChefResponseSource.BUILT_IN_OFFLINE, butterReply.source)
    assertNull(butterReply.fallbackReason)
    assertTrue(butterReply.answer.contains("milk", ignoreCase = true))

    val veganReply = ChefCulinaryEngine.answerQuickTopic(context, ChefQuickTopic.MAKE_VEGAN, sampleRecipe)
    assertTrue(veganReply.answer.contains("Parmesan", ignoreCase = true))
    assertTrue(veganReply.answer.contains("nutritional yeast", ignoreCase = true))

    val gfReply = ChefCulinaryEngine.answerQuickTopic(context, ChefQuickTopic.MAKE_GLUTEN_FREE, sampleRecipe)
    assertTrue(gfReply.answer.contains("Spaghetti", ignoreCase = true))
    assertTrue(gfReply.answer.contains("chickpea pasta", ignoreCase = true))

    val metricTemps = ChefCulinaryEngine.answerQuickTopic(
      context = context,
      topic = ChefQuickTopic.PREP_AND_DONENESS,
      recipe = sampleRecipe,
      measurementSystem = MeasurementSystem.METRIC
    )
    assertTrue(metricTemps.answer.contains("74°C"))

    val imperialTemps = ChefCulinaryEngine.answerQuickTopic(
      context = context,
      topic = ChefQuickTopic.PREP_AND_DONENESS,
      recipe = sampleRecipe,
      measurementSystem = MeasurementSystem.IMPERIAL
    )
    assertTrue(imperialTemps.answer.contains("165°F"))
  }

  @Test
  fun `chef assistant repository uses BYOK when valid and falls back gracefully on invalid key quota or network errors`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val stubApi = StubTheMealDbApi()
    val stubDao = StubRecipeDao()

    // 1. Success path with BYOK enabled
    val successRepo = ChefAssistantRepository(
      theMealDbApi = stubApi,
      recipeDao = stubDao,
      context = context,
      geminiApi = object : GeminiByokApi {
        override suspend fun generateContent(
          model: String,
          apiKey: String,
          body: GeminiGenerateRequest
        ): GeminiGenerateResponse {
          return GeminiGenerateResponse(
            candidates = listOf(
              GeminiCandidate(GeminiContent(parts = listOf(GeminiPart("Swap butter 1:1 with olive oil."))))
            )
          )
        }
      }
    )
    val byokReply = successRepo.askChef(
      question = "Swap butter?",
      recipe = null,
      currentStepIndex = 0,
      measurementSystem = MeasurementSystem.METRIC,
      byokApiKey = "AIzaTestValidKey123456",
      byokEnabled = true,
      geminiModel = "gemini-2.5-flash"
    )
    assertEquals(ChefResponseSource.GEMINI_BYOK, byokReply.source)
    assertNull(byokReply.fallbackReason)
    assertEquals("Swap butter 1:1 with olive oil.", byokReply.answer)

    // 2. HTTP 401 -> fallback to BUILT_IN_OFFLINE with INVALID_KEY reason
    val invalidKeyRepo = ChefAssistantRepository(
      theMealDbApi = stubApi,
      recipeDao = stubDao,
      context = context,
      geminiApi = object : GeminiByokApi {
        override suspend fun generateContent(
          model: String,
          apiKey: String,
          body: GeminiGenerateRequest
        ): GeminiGenerateResponse {
          throw HttpException(Response.error<String>(401, "Unauthorized".toResponseBody("text/plain".toMediaType())))
        }
      }
    )
    val fallbackInvalid = invalidKeyRepo.askChef(
      question = "No eggs left",
      recipe = null,
      currentStepIndex = 0,
      measurementSystem = MeasurementSystem.METRIC,
      byokApiKey = "AIzaBadKey123456",
      byokEnabled = true,
      geminiModel = "gemini-2.5-flash"
    )
    assertEquals(ChefResponseSource.BUILT_IN_OFFLINE, fallbackInvalid.source)
    assertEquals(GeminiFailureReason.INVALID_KEY, fallbackInvalid.fallbackReason)
    assertTrue(fallbackInvalid.answer.contains("flaxseed", ignoreCase = true))

    // 3. HTTP 429 -> QUOTA_EXCEEDED fallback
    val quotaRepo = ChefAssistantRepository(
      theMealDbApi = stubApi,
      recipeDao = stubDao,
      context = context,
      geminiApi = object : GeminiByokApi {
        override suspend fun generateContent(
          model: String,
          apiKey: String,
          body: GeminiGenerateRequest
        ): GeminiGenerateResponse {
          throw HttpException(Response.error<String>(429, "Quota exceeded".toResponseBody("text/plain".toMediaType())))
        }
      }
    )
    val fallbackQuota = quotaRepo.askChef(
      question = "Sauce too salty",
      recipe = null,
      currentStepIndex = 0,
      measurementSystem = MeasurementSystem.METRIC,
      byokApiKey = "AIzaQuotaKey123456",
      byokEnabled = true,
      geminiModel = "gemini-2.5-flash"
    )
    assertEquals(ChefResponseSource.BUILT_IN_OFFLINE, fallbackQuota.source)
    assertEquals(GeminiFailureReason.QUOTA_EXCEEDED, fallbackQuota.fallbackReason)
    assertTrue(fallbackQuota.answer.contains("Dilute", ignoreCase = true))

    // 4. IOException -> NETWORK_UNAVAILABLE fallback
    val offlineRepo = ChefAssistantRepository(
      theMealDbApi = stubApi,
      recipeDao = stubDao,
      context = context,
      geminiApi = object : GeminiByokApi {
        override suspend fun generateContent(
          model: String,
          apiKey: String,
          body: GeminiGenerateRequest
        ): GeminiGenerateResponse {
          throw IOException("No network")
        }
      }
    )
    val fallbackNetwork = offlineRepo.askChef(
      question = "Oven conversion",
      recipe = null,
      currentStepIndex = 0,
      measurementSystem = MeasurementSystem.METRIC,
      byokApiKey = "AIzaNetKey123456",
      byokEnabled = true,
      geminiModel = "gemini-2.5-flash"
    )
    assertEquals(ChefResponseSource.BUILT_IN_OFFLINE, fallbackNetwork.source)
    assertEquals(GeminiFailureReason.NETWORK_UNAVAILABLE, fallbackNetwork.fallbackReason)
    assertTrue(fallbackNetwork.answer.contains("180°C"))
  }

  @Test
  fun `byok preferences persist api key, enabled toggle, and model in datastore`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = UnitPreferencesRepository(context)

    prefs.setGeminiApiKey("  AIzaSampleLocalKey999  ")
    prefs.setGeminiModel(UnitPreferencesRepository.LITE_GEMINI_MODEL)
    assertEquals("AIzaSampleLocalKey999", prefs.geminiApiKeyFlow.first())
    assertTrue(prefs.chefAiByokEnabledFlow.first())
    assertEquals(UnitPreferencesRepository.LITE_GEMINI_MODEL, prefs.geminiModelFlow.first())

    prefs.setChefAiByokEnabled(false)
    assertFalse(prefs.chefAiByokEnabledFlow.first())

    prefs.setGeminiApiKey("")
    assertEquals("", prefs.geminiApiKeyFlow.first())
  }

  @Test
  fun `chef assistant sheet switches tabs and answers offline quick topic`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var activeTab by mutableStateOf(ChefAssistantTab.ASK)
    var reply by mutableStateOf<com.example.data.ai.ChefAssistantReply?>(null)

    composeTestRule.setContent {
      MyApplicationTheme {
        ChefAssistantSheet(
          activeTab = activeTab,
          activeRecipe = null,
          chefQuestion = "",
          chefReply = reply,
          isChefLoading = false,
          pantryQuery = "",
          pantryResults = emptyList(),
          hasSearchedPantry = false,
          isPantrySearching = false,
          byokApiKey = "",
          byokEnabled = false,
          geminiModel = UnitPreferencesRepository.DEFAULT_GEMINI_MODEL,
          byokVerificationState = ByokVerificationState.Idle,
          onDismiss = {},
          onSelectTab = { activeTab = it },
          onQuestionChange = {},
          onAskQuestion = {},
          onQuickTopicClick = { topic ->
            reply = ChefCulinaryEngine.answerQuickTopic(context, topic, recipe = null)
          },
          onPantryQueryChange = {},
          onSearchPantry = {},
          onSelectPantryRecipe = {},
          onByokEnabledChange = {},
          onModelChange = {},
          onSaveByokKey = {},
          onVerifyByokKey = {},
          onClearByokKey = {}
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Built-In Chef (Free • Offline)").assertExists()

    // Tap quick substitutions chip
    composeTestRule.onNodeWithTag("chip_quick_SUBSTITUTIONS").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("chef_reply_card").assertExists()

    // Switch to Pantry Match tab
    composeTestRule.onNodeWithTag("tab_chef_pantry").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("input_pantry_ingredients").assertExists()

    // Switch to AI Mode tab
    composeTestRule.onNodeWithTag("tab_chef_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("input_byok_api_key").assertExists()
    composeTestRule.onNodeWithTag("btn_save_byok_key").assertExists()
  }

  private class StubTheMealDbApi : TheMealDbApi {
    override suspend fun searchByName(query: String) = MealListResponse(emptyList())
    override suspend fun lookupById(id: String) = MealListResponse(emptyList())
    override suspend fun getRandomMeal() = MealListResponse(emptyList())
    override suspend fun getCategories() = CategoryListResponse(emptyList())
    override suspend fun filterByCategory(category: String) = MealListResponse(emptyList())
    override suspend fun filterByArea(area: String) = MealListResponse(emptyList())
    override suspend fun filterByIngredient(ingredient: String) = MealListResponse(emptyList())
  }

  private class StubRecipeDao : RecipeDao {
    override fun getAllSavedRecipes(): Flow<List<SavedRecipeEntity>> = flowOf(emptyList())
    override fun getSavedRecipeById(id: String): Flow<SavedRecipeEntity?> = flowOf(null)
    override fun isRecipeSaved(id: String): Flow<Boolean> = flowOf(false)
    override suspend fun insertSavedRecipe(recipe: SavedRecipeEntity) {}
    override suspend fun deleteSavedRecipeById(id: String) {}
    override suspend fun updateUserNotes(id: String, notes: String) {}
  }
}
