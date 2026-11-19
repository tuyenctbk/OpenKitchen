package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.ai.ChefAssistantReply
import com.example.data.ai.ChefCulinaryEngine
import com.example.data.ai.ChefQuickTopic
import com.example.data.ai.ChefResponseSource
import com.example.data.local.RecipeDao
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import com.example.data.remote.GeminiByokApi
import com.example.data.remote.GeminiCallOutcome
import com.example.data.remote.GeminiContent
import com.example.data.remote.GeminiFailureReason
import com.example.data.remote.GeminiGenerateRequest
import com.example.data.remote.GeminiGenerationConfig
import com.example.data.remote.GeminiPart
import com.example.data.remote.TheMealDbApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

data class PantryMatchResult(
    val recipe: Recipe,
    val matchedIngredients: List<String>
)

class ChefAssistantRepository(
    private val theMealDbApi: TheMealDbApi,
    private val recipeDao: RecipeDao,
    private val context: Context,
    private val geminiApi: GeminiByokApi = GeminiByokApi.create()
) {

    suspend fun askChef(
        question: String,
        recipe: Recipe?,
        currentStepIndex: Int,
        measurementSystem: MeasurementSystem,
        byokApiKey: String,
        byokEnabled: Boolean,
        geminiModel: String
    ): ChefAssistantReply = withContext(Dispatchers.IO) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) {
            return@withContext ChefCulinaryEngine.answerOffline(
                context = context,
                question = context.getString(R.string.chef_default_question),
                recipe = recipe,
                currentStepIndex = currentStepIndex,
                measurementSystem = measurementSystem
            )
        }

        // Tier 2 (Optional User BYOK Gemini) when user configured a key and enabled it
        if (byokEnabled && byokApiKey.isNotBlank()) {
            when (val outcome = callGeminiByok(
                apiKey = byokApiKey,
                model = geminiModel,
                question = cleanQuestion,
                recipe = recipe,
                currentStepIndex = currentStepIndex,
                measurementSystem = measurementSystem
            )) {
                is GeminiCallOutcome.Success -> {
                    return@withContext ChefAssistantReply(
                        question = cleanQuestion,
                        answer = outcome.text,
                        source = ChefResponseSource.GEMINI_BYOK
                    )
                }
                is GeminiCallOutcome.Failure -> {
                    // Graceful automatic fallback to Tier 1 Built-In Smart Chef
                    return@withContext ChefCulinaryEngine.answerOffline(
                        context = context,
                        question = cleanQuestion,
                        recipe = recipe,
                        currentStepIndex = currentStepIndex,
                        measurementSystem = measurementSystem,
                        fallbackReason = outcome.reason
                    )
                }
            }
        }

        // Tier 1 (Default / $0 Cost / Offline Built-In Culinary Engine)
        ChefCulinaryEngine.answerOffline(
            context = context,
            question = cleanQuestion,
            recipe = recipe,
            currentStepIndex = currentStepIndex,
            measurementSystem = measurementSystem
        )
    }

    fun askQuickTopic(
        topic: ChefQuickTopic,
        recipe: Recipe?,
        currentStepIndex: Int,
        measurementSystem: MeasurementSystem
    ): ChefAssistantReply {
        return ChefCulinaryEngine.answerQuickTopic(
            context = context,
            topic = topic,
            recipe = recipe,
            currentStepIndex = currentStepIndex,
            measurementSystem = measurementSystem
        )
    }

    suspend fun verifyByokKey(apiKey: String, model: String): GeminiCallOutcome = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.length < 15) {
            return@withContext GeminiCallOutcome.Failure(GeminiFailureReason.INVALID_KEY)
        }
        callGeminiByok(
            apiKey = cleanedKey,
            model = model,
            question = "Reply with only: Ready to cook!",
            recipe = null,
            currentStepIndex = 0,
            measurementSystem = MeasurementSystem.METRIC
        )
    }

    private suspend fun callGeminiByok(
        apiKey: String,
        model: String,
        question: String,
        recipe: Recipe?,
        currentStepIndex: Int,
        measurementSystem: MeasurementSystem
    ): GeminiCallOutcome {
        return try {
            val response = geminiApi.generateContent(
                model = model.ifBlank { "gemini-2.5-flash" },
                apiKey = apiKey.trim(),
                body = GeminiGenerateRequest(
                    systemInstruction = GeminiContent(
                        parts = listOf(GeminiPart(ChefCulinaryEngine.buildGeminiSystemPrompt(measurementSystem)))
                    ),
                    contents = listOf(
                        GeminiContent(
                            role = "user",
                            parts = listOf(
                                GeminiPart(
                                    ChefCulinaryEngine.buildGeminiUserPrompt(
                                        question = question,
                                        recipe = recipe,
                                        currentStepIndex = currentStepIndex
                                    )
                                )
                            )
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(
                        temperature = 0.45,
                        maxOutputTokens = 450
                    )
                )
            )
            val replyText = response.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }
                ?.joinToString("\n")
                ?.trim()
                .orEmpty()

            if (replyText.isBlank()) {
                GeminiCallOutcome.Failure(GeminiFailureReason.EMPTY_RESPONSE)
            } else {
                GeminiCallOutcome.Success(replyText)
            }
        } catch (t: Throwable) {
            GeminiCallOutcome.Failure(
                reason = GeminiByokApi.classifyException(t),
                detail = t.message.orEmpty()
            )
        }
    }

    /**
     * Free Pantry Matcher ($0 AI cost): queries TheMealDB ingredient endpoints + local offline Cookbook,
     * ranking dishes by how many of the user's pantry ingredients appear in the recipe.
     */
    suspend fun matchRecipesFromPantry(rawIngredients: String): List<PantryMatchResult> = withContext(Dispatchers.IO) {
        val tokens = rawIngredients
            .split(",", ";", "\n")
            .map { it.trim().lowercase() }
            .filter { it.length >= 2 }
            .distinct()
            .take(3)

        if (tokens.isEmpty()) return@withContext emptyList()

        val scoreMap = LinkedHashMap<String, MutableSet<String>>()
        val candidateMeta = LinkedHashMap<String, Recipe>()

        coroutineScope {
            // Check local saved cookbook first (instant & offline)
            val savedRecipes = runCatching {
                recipeDao.getAllSavedRecipes().firstOrNull()?.map { it.toRecipe() } ?: emptyList()
            }.getOrDefault(emptyList())

            savedRecipes.forEach { recipe ->
                val matched = tokens.filter { token ->
                    recipe.ingredients.any { it.name.contains(token, ignoreCase = true) } ||
                        recipe.name.contains(token, ignoreCase = true)
                }
                if (matched.isNotEmpty()) {
                    candidateMeta[recipe.id] = recipe
                    scoreMap.getOrPut(recipe.id) { linkedSetOf() }.addAll(matched)
                }
            }

            // Query free TheMealDB ingredient filter API in parallel per ingredient token
            val perTokenResults = tokens.map { token ->
                async {
                    val meals = runCatching {
                        theMealDbApi.filterByIngredient(token.replace(" ", "_")).meals.orEmpty()
                    }.getOrDefault(emptyList())
                    token to meals.take(12)
                }
            }.awaitAll()

            perTokenResults.forEach { (token, meals) ->
                meals.forEach { meal ->
                    scoreMap.getOrPut(meal.idMeal) { linkedSetOf() }.add(token)
                }
            }

            // Hydrate top 8 ranked recipe IDs in parallel
            val topIds = scoreMap.entries
                .sortedByDescending { it.value.size }
                .take(8)
                .map { it.key }

            val hydrated = topIds.map { id ->
                async {
                    val existing = candidateMeta[id]
                    val full = existing ?: runCatching {
                        theMealDbApi.lookupById(id).meals?.firstOrNull()?.let { Recipe.fromDto(it) }
                    }.getOrNull()
                    full?.let { recipe ->
                        val matchedSet = scoreMap[id]?.toMutableSet() ?: mutableSetOf()
                        tokens.forEach { token ->
                            if (recipe.ingredients.any { it.name.contains(token, ignoreCase = true) }) {
                                matchedSet.add(token)
                            }
                        }
                        PantryMatchResult(recipe = recipe, matchedIngredients = matchedSet.toList())
                    }
                }
            }.awaitAll().filterNotNull()

            hydrated.sortedByDescending { it.matchedIngredients.size }
        }
    }
}
