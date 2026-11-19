package com.example.data.ai

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import com.example.data.remote.GeminiFailureReason

enum class ChefResponseSource {
    BUILT_IN_OFFLINE,
    GEMINI_BYOK
}

enum class ChefQuickTopic {
    SUBSTITUTIONS,
    MAKE_VEGAN,
    MAKE_GLUTEN_FREE,
    PREP_AND_DONENESS,
    RESCUE_SEASONING,
    OVEN_AND_UNITS
}

data class ChefAssistantReply(
    val question: String,
    val answer: String,
    val source: ChefResponseSource,
    val fallbackReason: GeminiFailureReason? = null
)

data class SubstitutionRule(
    val keywords: List<String>,
    @StringRes val labelRes: Int,
    val swapResIds: List<Int>
)

object ChefCulinaryEngine {

    private val substitutionRules = listOf(
        SubstitutionRule(
            keywords = listOf("egg", "eggs", "yolk", "egg white"),
            labelRes = R.string.chef_sub_label_eggs,
            swapResIds = listOf(
                R.string.chef_sub_swap_eggs_1,
                R.string.chef_sub_swap_eggs_2,
                R.string.chef_sub_swap_eggs_3
            )
        ),
        SubstitutionRule(
            keywords = listOf("butter", "unsalted butter", "salted butter"),
            labelRes = R.string.chef_sub_label_butter,
            swapResIds = listOf(
                R.string.chef_sub_swap_butter_1,
                R.string.chef_sub_swap_butter_2,
                R.string.chef_sub_swap_butter_3
            )
        ),
        SubstitutionRule(
            keywords = listOf("buttermilk"),
            labelRes = R.string.chef_sub_label_buttermilk,
            swapResIds = listOf(
                R.string.chef_sub_swap_buttermilk_1,
                R.string.chef_sub_swap_buttermilk_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("heavy cream", "double cream", "whipping cream", "cream"),
            labelRes = R.string.chef_sub_label_heavy_cream,
            swapResIds = listOf(
                R.string.chef_sub_swap_heavy_cream_1,
                R.string.chef_sub_swap_heavy_cream_2,
                R.string.chef_sub_swap_heavy_cream_3
            )
        ),
        SubstitutionRule(
            keywords = listOf("sour cream", "creme fraiche", "crème fraîche"),
            labelRes = R.string.chef_sub_label_sour_cream,
            swapResIds = listOf(
                R.string.chef_sub_swap_sour_cream_1,
                R.string.chef_sub_swap_sour_cream_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("milk", "whole milk"),
            labelRes = R.string.chef_sub_label_milk,
            swapResIds = listOf(
                R.string.chef_sub_swap_milk_1,
                R.string.chef_sub_swap_milk_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("parmesan", "parmigiano", "pecorino"),
            labelRes = R.string.chef_sub_label_parmesan,
            swapResIds = listOf(
                R.string.chef_sub_swap_parmesan_1,
                R.string.chef_sub_swap_parmesan_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("mozzarella", "cheddar", "cheese"),
            labelRes = R.string.chef_sub_label_cheese,
            swapResIds = listOf(
                R.string.chef_sub_swap_cheese_1,
                R.string.chef_sub_swap_cheese_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("ricotta", "mascarpone"),
            labelRes = R.string.chef_sub_label_ricotta,
            swapResIds = listOf(
                R.string.chef_sub_swap_ricotta_1,
                R.string.chef_sub_swap_ricotta_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("baking powder"),
            labelRes = R.string.chef_sub_label_baking_powder,
            swapResIds = listOf(
                R.string.chef_sub_swap_baking_powder_1,
                R.string.chef_sub_swap_baking_powder_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("baking soda", "bicarbonate"),
            labelRes = R.string.chef_sub_label_baking_soda,
            swapResIds = listOf(R.string.chef_sub_swap_baking_soda_1)
        ),
        SubstitutionRule(
            keywords = listOf("cornstarch", "corn starch", "cornflour"),
            labelRes = R.string.chef_sub_label_cornstarch,
            swapResIds = listOf(
                R.string.chef_sub_swap_cornstarch_1,
                R.string.chef_sub_swap_cornstarch_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("all-purpose flour", "plain flour", "flour"),
            labelRes = R.string.chef_sub_label_flour,
            swapResIds = listOf(
                R.string.chef_sub_swap_flour_1,
                R.string.chef_sub_swap_flour_2,
                R.string.chef_sub_swap_flour_3
            )
        ),
        SubstitutionRule(
            keywords = listOf("breadcrumb", "bread crumbs", "panko"),
            labelRes = R.string.chef_sub_label_breadcrumbs,
            swapResIds = listOf(
                R.string.chef_sub_swap_breadcrumbs_1,
                R.string.chef_sub_swap_breadcrumbs_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("shallot", "shallots"),
            labelRes = R.string.chef_sub_label_shallots,
            swapResIds = listOf(R.string.chef_sub_swap_shallots_1)
        ),
        SubstitutionRule(
            keywords = listOf("garlic", "garlic cloves"),
            labelRes = R.string.chef_sub_label_garlic,
            swapResIds = listOf(
                R.string.chef_sub_swap_garlic_1,
                R.string.chef_sub_swap_garlic_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("lemon juice", "lemon", "lime juice", "lime"),
            labelRes = R.string.chef_sub_label_citrus,
            swapResIds = listOf(
                R.string.chef_sub_swap_citrus_1,
                R.string.chef_sub_swap_citrus_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("white wine", "dry white wine"),
            labelRes = R.string.chef_sub_label_white_wine,
            swapResIds = listOf(R.string.chef_sub_swap_white_wine_1)
        ),
        SubstitutionRule(
            keywords = listOf("red wine"),
            labelRes = R.string.chef_sub_label_red_wine,
            swapResIds = listOf(R.string.chef_sub_swap_red_wine_1)
        ),
        SubstitutionRule(
            keywords = listOf("soy sauce", "tamari"),
            labelRes = R.string.chef_sub_label_soy_sauce,
            swapResIds = listOf(
                R.string.chef_sub_swap_soy_sauce_1,
                R.string.chef_sub_swap_soy_sauce_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("rice vinegar", "mirin"),
            labelRes = R.string.chef_sub_label_rice_vinegar,
            swapResIds = listOf(
                R.string.chef_sub_swap_rice_vinegar_1,
                R.string.chef_sub_swap_rice_vinegar_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("honey", "maple syrup"),
            labelRes = R.string.chef_sub_label_honey,
            swapResIds = listOf(
                R.string.chef_sub_swap_honey_1,
                R.string.chef_sub_swap_honey_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("brown sugar"),
            labelRes = R.string.chef_sub_label_brown_sugar,
            swapResIds = listOf(
                R.string.chef_sub_swap_brown_sugar_1,
                R.string.chef_sub_swap_brown_sugar_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("chicken stock", "chicken broth", "beef stock", "beef broth", "stock", "broth"),
            labelRes = R.string.chef_sub_label_stock,
            swapResIds = listOf(
                R.string.chef_sub_swap_stock_1,
                R.string.chef_sub_swap_stock_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("tomato paste", "tomato puree"),
            labelRes = R.string.chef_sub_label_tomato_paste,
            swapResIds = listOf(R.string.chef_sub_swap_tomato_paste_1)
        ),
        SubstitutionRule(
            keywords = listOf("ginger", "fresh ginger"),
            labelRes = R.string.chef_sub_label_ginger,
            swapResIds = listOf(
                R.string.chef_sub_swap_ginger_1,
                R.string.chef_sub_swap_ginger_2
            )
        ),
        SubstitutionRule(
            keywords = listOf("cilantro", "coriander"),
            labelRes = R.string.chef_sub_label_cilantro,
            swapResIds = listOf(R.string.chef_sub_swap_cilantro_1)
        ),
        SubstitutionRule(
            keywords = listOf("basil"),
            labelRes = R.string.chef_sub_label_basil,
            swapResIds = listOf(R.string.chef_sub_swap_basil_1)
        )
    )

    private val meatOrSeafoodKeywords = listOf(
        "beef", "chicken", "pork", "lamb", "bacon", "ham", "sausage", "prosciutto",
        "turkey", "duck", "veal", "fish", "salmon", "tuna", "prawn", "shrimp",
        "crab", "anchov", "mussel", "clam", "oyster", "squid", "cod", "haddock", "meat"
    )
    private val dairyOrEggKeywords = listOf(
        "milk", "cheese", "butter", "cream", "egg", "yogurt", "honey",
        "parmesan", "mozzarella", "cheddar", "ghee", "mayonnaise", "ricotta", "mascarpone"
    )
    private val glutenKeywords = listOf(
        "flour", "wheat", "pasta", "spaghetti", "penne", "macaroni", "noodle",
        "bread", "bun", "tortilla", "pastry", "cracker", "breadcrumb", "panko",
        "couscous", "barley", "soy sauce"
    )

    fun answerQuickTopic(
        context: Context,
        topic: ChefQuickTopic,
        recipe: Recipe?,
        currentStepIndex: Int = 0,
        measurementSystem: MeasurementSystem = MeasurementSystem.METRIC
    ): ChefAssistantReply {
        val question = context.getString(
            when (topic) {
                ChefQuickTopic.SUBSTITUTIONS -> R.string.chef_topic_q_substitutions
                ChefQuickTopic.MAKE_VEGAN -> R.string.chef_topic_q_vegan
                ChefQuickTopic.MAKE_GLUTEN_FREE -> R.string.chef_topic_q_gf
                ChefQuickTopic.PREP_AND_DONENESS -> R.string.chef_topic_q_temps
                ChefQuickTopic.RESCUE_SEASONING -> R.string.chef_topic_q_rescue
                ChefQuickTopic.OVEN_AND_UNITS -> R.string.chef_topic_q_units
            }
        )
        return ChefAssistantReply(
            question = question,
            answer = generateOfflineAnswer(context, question, recipe, currentStepIndex, measurementSystem, topic),
            source = ChefResponseSource.BUILT_IN_OFFLINE
        )
    }

    fun answerOffline(
        context: Context,
        question: String,
        recipe: Recipe?,
        currentStepIndex: Int = 0,
        measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
        fallbackReason: GeminiFailureReason? = null
    ): ChefAssistantReply {
        return ChefAssistantReply(
            question = question.trim(),
            answer = generateOfflineAnswer(context, question, recipe, currentStepIndex, measurementSystem, explicitTopic = null),
            source = ChefResponseSource.BUILT_IN_OFFLINE,
            fallbackReason = fallbackReason
        )
    }

    private fun generateOfflineAnswer(
        context: Context,
        question: String,
        recipe: Recipe?,
        currentStepIndex: Int,
        measurementSystem: MeasurementSystem,
        explicitTopic: ChefQuickTopic?
    ): String {
        val q = question.lowercase().trim()

        if (explicitTopic == ChefQuickTopic.MAKE_VEGAN || q.contains("vegan") || q.contains("dairy free") || q.contains("dairy-free") || q.contains("plant-based")) {
            return buildVeganAdaptation(context, recipe)
        }
        if (explicitTopic == ChefQuickTopic.MAKE_GLUTEN_FREE || q.contains("gluten") || q.contains("celiac")) {
            return buildGlutenFreeAdaptation(context, recipe)
        }
        if (explicitTopic == ChefQuickTopic.RESCUE_SEASONING ||
            q.contains("salty") || q.contains("spicy") || q.contains("sour") || q.contains("acid") ||
            q.contains("sweet") || q.contains("watery") || q.contains("thin") || q.contains("thick") || q.contains("bland")
        ) {
            return buildFlavorRescueGuide(context, q)
        }
        if (explicitTopic == ChefQuickTopic.OVEN_AND_UNITS ||
            q.contains("celsius") || q.contains("fahrenheit") || q.contains("oven") || q.contains("convert") ||
            q.contains("tbsp") || q.contains("tsp") || q.contains("oz") || q.contains("gram")
        ) {
            return buildConversionGuide(context, measurementSystem)
        }
        if (explicitTopic == ChefQuickTopic.PREP_AND_DONENESS ||
            q.contains("temp") || q.contains("done") || (q.contains("cook") && q.contains("long")) ||
            q.contains("safe") || q.contains("internal") || q.contains("step") || q.contains("how do i")
        ) {
            return buildDonenessAndStepTips(context, recipe, currentStepIndex, measurementSystem)
        }

        // Check specific ingredient mentioned in the user's question
        val matchedFromQuestion = substitutionRules.filter { rule ->
            rule.keywords.any { kw -> q.contains(kw) }
        }
        if (matchedFromQuestion.isNotEmpty()) {
            return buildString {
                matchedFromQuestion.take(3).forEachIndexed { idx, rule ->
                    if (idx > 0) append("\n\n")
                    append("• ${context.getString(rule.labelRes)}:\n")
                    rule.swapResIds.forEach { swapRes ->
                        append("  - ${context.getString(swapRes)}\n")
                    }
                }
            }.trim()
        }

        if (explicitTopic == ChefQuickTopic.SUBSTITUTIONS || q.contains("sub") || q.contains("replac") || q.contains("swap") || q.contains("out of") || q.contains("no ")) {
            return buildRecipeSubstitutions(context, recipe)
        }

        // Context-aware general culinary fallback combining dish swaps + current step advice
        return buildString {
            if (recipe != null) {
                append(context.getString(R.string.chef_guide_for_dish_header, recipe.name))
                append("\n\n")
                val swaps = findMatchingRulesForRecipe(recipe).take(3)
                if (swaps.isNotEmpty()) {
                    append(context.getString(R.string.chef_key_swaps_header))
                    append("\n")
                    swaps.forEach { rule ->
                        append("• ${context.getString(rule.labelRes)}: ${context.getString(rule.swapResIds.first())}\n")
                    }
                    append("\n")
                }
                val step = recipe.steps.getOrNull(currentStepIndex)
                if (step != null) {
                    append(context.getString(R.string.chef_step_cue_format, step.stepNumber))
                } else {
                    append(context.getString(R.string.chef_general_tip))
                }
            } else {
                append(context.getString(R.string.chef_welcome_offline))
            }
        }.trim()
    }

    private fun findMatchingRulesForRecipe(recipe: Recipe): List<SubstitutionRule> {
        return substitutionRules.filter { rule ->
            recipe.ingredients.any { ing ->
                val lower = ing.name.lowercase()
                rule.keywords.any { kw -> lower.contains(kw) }
            }
        }
    }

    private fun buildRecipeSubstitutions(context: Context, recipe: Recipe?): String {
        if (recipe == null) {
            return buildString {
                append(context.getString(R.string.chef_popular_pantry_swaps_header))
                append("\n")
                substitutionRules.take(5).forEach { rule ->
                    append("• ${context.getString(rule.labelRes)}: ${context.getString(rule.swapResIds.first())}\n")
                }
            }.trim()
        }
        val matches = findMatchingRulesForRecipe(recipe)
        if (matches.isEmpty()) {
            return buildString {
                append(context.getString(R.string.chef_for_dish_header, recipe.name))
                append("\n")
                append(context.getString(R.string.chef_generic_swap_herbs))
                append("\n")
                append(context.getString(R.string.chef_generic_swap_broths))
                append("\n")
                append(context.getString(R.string.chef_generic_swap_citrus))
            }.trim()
        }
        return buildString {
            append(context.getString(R.string.chef_best_swaps_for_dish_header, recipe.name))
            append("\n")
            matches.take(5).forEach { rule ->
                append("\n• ${context.getString(rule.labelRes)}:\n")
                rule.swapResIds.take(2).forEach { swapRes ->
                    append("  - ${context.getString(swapRes)}\n")
                }
            }
        }.trim()
    }

    private fun buildVeganAdaptation(context: Context, recipe: Recipe?): String {
        if (recipe == null) {
            return context.getString(R.string.chef_vegan_general)
        }
        val meats = recipe.ingredients.filter { ing ->
            meatOrSeafoodKeywords.any { kw -> ing.name.lowercase().contains(kw) }
        }
        val dairyEggs = recipe.ingredients.filter { ing ->
            dairyOrEggKeywords.any { kw -> ing.name.lowercase().contains(kw) }
        }
        if (meats.isEmpty() && dairyEggs.isEmpty()) {
            return context.getString(R.string.chef_vegan_already_plant_based, recipe.name)
        }
        return buildString {
            append(context.getString(R.string.chef_vegan_for_dish_header, recipe.name))
            append("\n")
            if (meats.isNotEmpty()) {
                append("\n")
                append(context.getString(R.string.chef_vegan_proteins_header))
                append("\n")
                meats.forEach { item ->
                    val replacementRes = when {
                        item.name.contains("chicken", true) -> R.string.chef_vegan_swap_chicken
                        item.name.contains("beef", true) || item.name.contains("pork", true) -> R.string.chef_vegan_swap_red_meat
                        item.name.contains("fish", true) || item.name.contains("salmon", true) || item.name.contains("shrimp", true) -> R.string.chef_vegan_swap_seafood
                        else -> R.string.chef_vegan_swap_meat_other
                    }
                    append("• ${item.name} -> ${context.getString(replacementRes)}\n")
                }
            }
            if (dairyEggs.isNotEmpty()) {
                append("\n")
                append(context.getString(R.string.chef_vegan_dairy_header))
                append("\n")
                dairyEggs.forEach { item ->
                    val lower = item.name.lowercase()
                    val replacementRes = when {
                        lower.contains("butter") -> R.string.chef_vegan_swap_butter
                        lower.contains("cream") -> R.string.chef_vegan_swap_cream
                        lower.contains("milk") -> R.string.chef_vegan_swap_milk
                        lower.contains("parmesan") -> R.string.chef_vegan_swap_parmesan
                        lower.contains("cheese") -> R.string.chef_vegan_swap_cheese
                        lower.contains("egg") -> R.string.chef_vegan_swap_egg
                        lower.contains("honey") -> R.string.chef_vegan_swap_honey
                        else -> R.string.chef_vegan_swap_dairy_other
                    }
                    append("• ${item.name} -> ${context.getString(replacementRes)}\n")
                }
            }
        }.trim()
    }

    private fun buildGlutenFreeAdaptation(context: Context, recipe: Recipe?): String {
        if (recipe == null) {
            return context.getString(R.string.chef_gf_general)
        }
        val glutenItems = recipe.ingredients.filter { ing ->
            glutenKeywords.any { kw -> ing.name.lowercase().contains(kw) }
        }
        if (glutenItems.isEmpty()) {
            return context.getString(R.string.chef_gf_none_found, recipe.name)
        }
        return buildString {
            append(context.getString(R.string.chef_gf_for_dish_header, recipe.name))
            append("\n\n")
            glutenItems.forEach { item ->
                val lower = item.name.lowercase()
                val swap = when {
                    lower.contains("soy sauce") -> context.getString(R.string.chef_gf_swap_soy)
                    lower.contains("pasta") || lower.contains("spaghetti") || lower.contains("penne") || lower.contains("noodle") ->
                        context.getString(R.string.chef_gf_swap_pasta)
                    lower.contains("breadcrumb") || lower.contains("panko") ->
                        context.getString(R.string.chef_gf_swap_breadcrumbs)
                    lower.contains("flour") ->
                        context.getString(R.string.chef_gf_swap_flour)
                    else -> context.getString(R.string.chef_gf_swap_generic, item.name)
                }
                append("• ${item.name} -> $swap\n")
            }
        }.trim()
    }

    private fun buildDonenessAndStepTips(
        context: Context,
        recipe: Recipe?,
        currentStepIndex: Int,
        measurementSystem: MeasurementSystem
    ): String {
        val temps = if (measurementSystem == MeasurementSystem.METRIC) {
            context.getString(R.string.chef_temps_metric)
        } else {
            context.getString(R.string.chef_temps_imperial)
        }

        if (recipe == null) return temps

        val step = recipe.steps.getOrNull(currentStepIndex)
        return buildString {
            if (step != null) {
                append(context.getString(R.string.chef_step_focus_header, step.stepNumber))
                append("\n")
                val lower = step.instruction.lowercase()
                val tipRes = when {
                    lower.contains("boil") || lower.contains("pasta") || lower.contains("simmer") ->
                        R.string.chef_step_tip_boil
                    lower.contains("bake") || lower.contains("roast") || lower.contains("oven") ->
                        R.string.chef_step_tip_bake
                    lower.contains("fry") || lower.contains("sear") || lower.contains("sauté") || lower.contains("brown") ->
                        R.string.chef_step_tip_sear
                    else ->
                        R.string.chef_step_tip_default
                }
                append(context.getString(tipRes))
                append("\n\n")
            }
            append(temps)
        }.trim()
    }

    private fun buildFlavorRescueGuide(context: Context, query: String): String {
        val resId = when {
            query.contains("salty") -> R.string.chef_rescue_salty
            query.contains("spicy") || query.contains("hot") -> R.string.chef_rescue_spicy
            query.contains("thin") || query.contains("watery") -> R.string.chef_rescue_thin
            query.contains("thick") -> R.string.chef_rescue_thick
            else -> R.string.chef_rescue_general
        }
        return context.getString(resId)
    }

    private fun buildConversionGuide(context: Context, system: MeasurementSystem): String {
        return buildString {
            append(context.getString(R.string.chef_conv_header))
            append("\n")
            append(context.getString(R.string.chef_conv_oven))
            append("\n")
            if (system == MeasurementSystem.METRIC) {
                append(context.getString(R.string.chef_conv_metric))
            } else {
                append(context.getString(R.string.chef_conv_imperial))
            }
        }.trim()
    }

    fun buildGeminiSystemPrompt(measurementSystem: MeasurementSystem): String {
        val unitName = if (measurementSystem == MeasurementSystem.METRIC) "Metric (grams, ml, °C)" else "Imperial (oz, cups, °F)"
        return """
            You are OpenKitchen Sous-Chef, a concise, practical culinary assistant inside a cooking app.
            - Respond in the language of the user's question (match their language naturally).
            - Prefer $unitName units when giving quantities or temperatures.
            - Be concise (3 to 6 short bullet points or 2 brief paragraphs) so it reads cleanly while cooking.
            - Never invent nutritional numbers or medical claims; focus on cooking technique, swaps, timing, and food safety.
        """.trimIndent()
    }

    fun buildGeminiUserPrompt(
        question: String,
        recipe: Recipe?,
        currentStepIndex: Int
    ): String = buildString {
        if (recipe != null) {
            append("Active Recipe: ${recipe.name} (${recipe.category}, ${recipe.area}, ~${recipe.prepTimeMinutes} min)\n")
            if (recipe.ingredients.isNotEmpty()) {
                append("Ingredients: ")
                append(recipe.ingredients.joinToString(", ") { "${it.measure} ${it.name}".trim() })
                append("\n")
            }
            recipe.steps.getOrNull(currentStepIndex)?.let { step ->
                append("Current Step (${step.stepNumber}/${recipe.steps.size}): ${step.instruction}\n")
            }
            append("\n")
        }
        append("Cook's question: $question")
    }
}
