package com.example.data.model

import androidx.annotation.StringRes
import com.example.R
import java.util.Locale

enum class DietaryPreference(@StringRes val labelRes: Int) {
    GLUTEN_FREE(R.string.diet_pref_gluten_free),
    DAIRY_FREE(R.string.diet_pref_dairy_free),
    NUT_FREE(R.string.diet_pref_nut_free),
    EGG_FREE(R.string.diet_pref_egg_free),
    SOY_FREE(R.string.diet_pref_soy_free),
    SHELLFISH_FREE(R.string.diet_pref_shellfish_free),
    SESAME_FREE(R.string.diet_pref_sesame_free),
    VEGAN(R.string.diet_pref_vegan),
    VEGETARIAN(R.string.diet_pref_vegetarian),
    LOW_SODIUM(R.string.diet_pref_low_sodium);

    companion object {
        fun parseCsv(csv: String): Set<DietaryPreference> {
            if (csv.isBlank()) return emptySet()
            return csv.split(',')
                .mapNotNull { token ->
                    val cleaned = token.trim()
                    entries.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }
                }
                .toSet()
        }

        fun toCsv(prefs: Set<DietaryPreference>): String =
            entries.filter { it in prefs }.joinToString(",") { it.name }
    }
}

data class UserDietaryProfile(
    val activePreferences: Set<DietaryPreference> = emptySet(),
    val customAvoidKeywords: List<String> = emptyList()
) {
    val isEmpty: Boolean
        get() = activePreferences.isEmpty() && customAvoidKeywords.isEmpty()
}

data class IngredientSwapOption(
    val substituteName: String,
    val ratioNote: String,
    val avoidsPreferences: Set<DietaryPreference>
)

data class IngredientMatchResult(
    val ingredientIndex: Int,
    val ingredientKey: String,
    val ingredientName: String,
    val flaggedPreferences: Set<DietaryPreference>,
    val flaggedCustomKeywords: List<String>,
    val suggestedSwaps: List<IngredientSwapOption>
)

data class DietaryAnalysis(
    val flaggedMatches: List<IngredientMatchResult>,
    val allFlaggedPreferences: Set<DietaryPreference>,
    val allFlaggedCustomKeywords: Set<String>
) {
    val isCompatible: Boolean
        get() = flaggedMatches.isEmpty()
    val conflictCount: Int
        get() = flaggedMatches.size
}

/**
 * Pure-Kotlin offline dietary allergen analyzer and smart ingredient substitution engine.
 * Evaluates recipe ingredients against a user's dietary/allergen profile and custom avoid keywords,
 * and filters suggested substitutes so no swap conflicts with the rest of the user's profile.
 */
object DietarySwapEngine {

    private data class SwapRule(
        val matchTokens: List<String>,
        val excludeTokens: List<String> = emptyList(),
        val conflictsWith: Set<DietaryPreference>,
        val swaps: List<IngredientSwapOption>
    )

    private val RULES: List<SwapRule> = listOf(
        // Soy sauce / tamari (must check before generic soy/wheat)
        SwapRule(
            matchTokens = listOf("soy sauce", "shoyu"),
            conflictsWith = setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Coconut aminos", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM)),
                IngredientSwapOption("Gluten-free tamari", "1:1", setOf(DietaryPreference.GLUTEN_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("tamari"),
            conflictsWith = setOf(DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Coconut aminos", "1:1", setOf(DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM, DietaryPreference.GLUTEN_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("fish sauce"),
            conflictsWith = setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Coconut aminos", "1:1 + pinch of salt", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM)),
                IngredientSwapOption("Tamari + lime juice", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("oyster sauce"),
            conflictsWith = setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.LOW_SODIUM, DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE),
            swaps = listOf(
                IngredientSwapOption("Mushroom stir-fry sauce", "1:1", setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN)),
                IngredientSwapOption("Coconut aminos", "1:1", setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM))
            )
        ),
        // Dairy
        SwapRule(
            matchTokens = listOf("butter", "unsalted butter", "salted butter", "ghee"),
            excludeTokens = listOf("peanut butter", "almond butter", "cashew butter", "sunflower butter", "seed butter", "apple butter", "cocoa butter", "butternut", "vegan butter", "plant butter", "dairy-free butter"),
            conflictsWith = setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Olive oil", "3/4 volume", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Vegan butter", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN)),
                IngredientSwapOption("Refined coconut oil", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("heavy cream", "double cream", "whipping cream", "single cream", "light cream", "cream"),
            excludeTokens = listOf("coconut cream", "oat cream", "cream of tartar", "ice cream", "dairy-free cream", "soy cream", "cashew cream"),
            conflictsWith = setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Full-fat coconut cream", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Oat cream", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Silken tofu blended smooth", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("milk", "whole milk", "skim milk", "buttermilk", "evaporated milk", "condensed milk"),
            excludeTokens = listOf("oat milk", "almond milk", "soy milk", "coconut milk", "rice milk", "hemp milk", "cashew milk", "pea milk", "dairy-free milk", "plant milk"),
            conflictsWith = setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Oat milk", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Soy milk", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE)),
                IngredientSwapOption("Almond milk", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("parmesan", "parmigiano", "pecorino"),
            excludeTokens = listOf("vegan parmesan"),
            conflictsWith = setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Nutritional yeast", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM)),
                IngredientSwapOption("Vegan parmesan", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN))
            )
        ),
        SwapRule(
            matchTokens = listOf("cheese", "cheddar", "mozzarella", "feta", "ricotta", "goat cheese", "cream cheese", "mascarpone", "gruyere", "brie"),
            excludeTokens = listOf("vegan cheese", "dairy-free cheese", "plant-based cheese", "plant cheese", "nutritional yeast"),
            conflictsWith = setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Plant-based cheese", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN)),
                IngredientSwapOption("Nutritional yeast", "1/3 volume", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM)),
                IngredientSwapOption("Mashed avocado", "1:1 for creamy dishes", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("yogurt", "greek yogurt", "sour cream", "creme fraiche"),
            excludeTokens = listOf("coconut yogurt", "soy yogurt", "oat yogurt", "vegan yogurt", "dairy-free yogurt"),
            conflictsWith = setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Unsweetened coconut yogurt", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Soy yogurt", "1:1", setOf(DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE))
            )
        ),
        // Gluten
        SwapRule(
            matchTokens = listOf("flour", "all-purpose flour", "wheat flour", "bread flour", "self-rising flour", "plain flour", "pastry flour"),
            excludeTokens = listOf("gluten-free flour", "almond flour", "rice flour", "oat flour", "coconut flour", "chickpea flour", "tapioca flour", "buckwheat flour", "corn flour"),
            conflictsWith = setOf(DietaryPreference.GLUTEN_FREE),
            swaps = listOf(
                IngredientSwapOption("1:1 gluten-free flour blend", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE)),
                IngredientSwapOption("Rice flour", "7/8 volume", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE)),
                IngredientSwapOption("Almond flour", "1:1 in baking", setOf(DietaryPreference.GLUTEN_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("pasta", "spaghetti", "penne", "linguine", "fettuccine", "rigatoni", "macaroni", "fusilli", "orzo", "noodles", "lasagna", "tagliatelle", "couscous"),
            excludeTokens = listOf("rice noodles", "glass noodles", "gluten-free pasta", "brown rice pasta", "rice pasta", "lentil pasta", "quinoa pasta", "corn pasta", "chickpea pasta", "zucchini noodles", "soba 100% buckwheat"),
            conflictsWith = setOf(DietaryPreference.GLUTEN_FREE),
            swaps = listOf(
                IngredientSwapOption("Brown rice pasta", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Chickpea pasta", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Rice noodles", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("breadcrumbs", "bread crumbs", "panko"),
            excludeTokens = listOf("gluten-free breadcrumbs", "gluten-free panko"),
            conflictsWith = setOf(DietaryPreference.GLUTEN_FREE),
            swaps = listOf(
                IngredientSwapOption("Gluten-free panko", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE)),
                IngredientSwapOption("Crushed gluten-free oats", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("bread", "baguette", "sourdough", "brioche", "tortilla", "naan", "pita", "bun", "roll"),
            excludeTokens = listOf("gluten-free bread", "corn tortilla", "gluten-free tortilla", "rice paper"),
            conflictsWith = setOf(DietaryPreference.GLUTEN_FREE),
            swaps = listOf(
                IngredientSwapOption("Gluten-free bread", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE)),
                IngredientSwapOption("Corn tortillas", "1:1 for wraps", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("wheat", "barley", "rye", "farro", "spelt", "bulgur", "semolina"),
            excludeTokens = listOf("buckwheat"),
            conflictsWith = setOf(DietaryPreference.GLUTEN_FREE),
            swaps = listOf(
                IngredientSwapOption("Quinoa", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Brown rice", "1:1", setOf(DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        // Eggs
        SwapRule(
            matchTokens = listOf("mayonnaise", "mayo"),
            excludeTokens = listOf("vegan mayo", "egg-free mayo", "plant mayo"),
            conflictsWith = setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Mashed ripe avocado", "1:1", setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Egg-free vegan mayo", "1:1", setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("egg", "eggs", "egg yolk", "egg white", "egg whites", "egg yolks"),
            excludeTokens = listOf("eggplant", "egg-free", "flax egg", "chia egg", "egg noodles"),
            conflictsWith = setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Flax egg (1 tbsp ground flax + 3 tbsp water)", "1 per egg", setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE, DietaryPreference.NUT_FREE, DietaryPreference.GLUTEN_FREE)),
                IngredientSwapOption("Unsweetened applesauce", "1/4 cup per egg", setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE)),
                IngredientSwapOption("Mashed banana", "1/4 cup per egg", setOf(DietaryPreference.EGG_FREE, DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE))
            )
        ),
        // Nuts
        SwapRule(
            matchTokens = listOf("peanut", "peanuts", "peanut butter"),
            excludeTokens = listOf("peanut-free"),
            conflictsWith = setOf(DietaryPreference.NUT_FREE),
            swaps = listOf(
                IngredientSwapOption("Sunflower seed butter", "1:1", setOf(DietaryPreference.NUT_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Roasted pumpkin seeds", "1:1 for crunch", setOf(DietaryPreference.NUT_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("almond", "almonds", "walnut", "walnuts", "cashew", "cashews", "pecan", "pecans", "hazelnut", "hazelnuts", "pistachio", "pistachios", "pine nut", "pine nuts", "macadamia", "brazil nut"),
            excludeTokens = listOf("nut-free"),
            conflictsWith = setOf(DietaryPreference.NUT_FREE),
            swaps = listOf(
                IngredientSwapOption("Roasted sunflower seeds", "1:1", setOf(DietaryPreference.NUT_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE)),
                IngredientSwapOption("Toasted pumpkin seeds (pepitas)", "1:1", setOf(DietaryPreference.NUT_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE))
            )
        ),
        // Soy
        SwapRule(
            matchTokens = listOf("tofu", "tempeh", "edamame", "miso", "soybean", "soybeans", "soy milk"),
            conflictsWith = setOf(DietaryPreference.SOY_FREE),
            swaps = listOf(
                IngredientSwapOption("Chickpeas", "1:1", setOf(DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN)),
                IngredientSwapOption("Cannellini beans", "1:1", setOf(DietaryPreference.SOY_FREE, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN))
            )
        ),
        // Shellfish
        SwapRule(
            matchTokens = listOf("shrimp", "prawn", "prawns", "crab", "lobster", "scallop", "scallops", "mussel", "mussels", "clam", "clams", "oyster", "oysters", "calamari", "squid", "crawfish"),
            excludeTokens = listOf("oyster mushroom", "oyster sauce"),
            conflictsWith = setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN),
            swaps = listOf(
                IngredientSwapOption("Hearts of palm", "1:1", setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("King oyster mushrooms", "1:1", setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("White fish fillet", "1:1", setOf(DietaryPreference.SHELLFISH_FREE, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        // Sesame
        SwapRule(
            matchTokens = listOf("sesame", "sesame oil", "sesame seeds", "tahini"),
            excludeTokens = listOf("sesame-free"),
            conflictsWith = setOf(DietaryPreference.SESAME_FREE),
            swaps = listOf(
                IngredientSwapOption("Sunflower seed butter", "1:1 for tahini", setOf(DietaryPreference.SESAME_FREE, DietaryPreference.NUT_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.GLUTEN_FREE)),
                IngredientSwapOption("Extra-virgin olive oil", "1:1 for sesame oil", setOf(DietaryPreference.SESAME_FREE, DietaryPreference.NUT_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.GLUTEN_FREE))
            )
        ),
        // Animal products / meat
        SwapRule(
            matchTokens = listOf("honey"),
            conflictsWith = setOf(DietaryPreference.VEGAN),
            swaps = listOf(
                IngredientSwapOption("Pure maple syrup", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Agave nectar", "3/4 volume", setOf(DietaryPreference.VEGAN, DietaryPreference.DAIRY_FREE, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("gelatin"),
            conflictsWith = setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN),
            swaps = listOf(
                IngredientSwapOption("Agar-agar powder", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("chicken", "chicken breast", "chicken thigh", "turkey"),
            excludeTokens = listOf("vegan chicken", "plant-based chicken", "chicken broth", "chicken stock"),
            conflictsWith = setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN),
            swaps = listOf(
                IngredientSwapOption("Firm tofu (pressed)", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE)),
                IngredientSwapOption("Chickpeas", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Roasted cauliflower florets", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("beef", "ground beef", "steak", "pork", "lamb", "veal", "sausage", "bacon", "prosciutto", "ham", "pancetta"),
            excludeTokens = listOf("vegan", "plant-based", "beef broth", "beef stock"),
            conflictsWith = setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Brown or green lentils", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM)),
                IngredientSwapOption("Chopped portobello mushrooms", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM)),
                IngredientSwapOption("Black beans", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM))
            )
        ),
        SwapRule(
            matchTokens = listOf("salmon", "tuna", "cod", "tilapia", "trout", "sardine", "anchovy", "anchovies", "mackerel", "halibut", "fish"),
            excludeTokens = listOf("fish sauce", "vegan fish"),
            conflictsWith = setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN),
            swaps = listOf(
                IngredientSwapOption("Hearts of palm", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Extra-firm tofu with nori", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE))
            )
        ),
        SwapRule(
            matchTokens = listOf("broth", "stock", "bouillon", "chicken broth", "beef broth", "chicken stock", "beef stock"),
            excludeTokens = listOf("low-sodium", "unsalted", "vegetable broth", "vegetable stock"),
            conflictsWith = setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Low-sodium vegetable broth", "1:1", setOf(DietaryPreference.VEGAN, DietaryPreference.VEGETARIAN, DietaryPreference.GLUTEN_FREE, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE, DietaryPreference.LOW_SODIUM))
            )
        ),
        // High-sodium pantry items
        SwapRule(
            matchTokens = listOf("salt", "sea salt", "kosher salt", "table salt"),
            excludeTokens = listOf("unsalted", "salt-free", "low-sodium"),
            conflictsWith = setOf(DietaryPreference.LOW_SODIUM),
            swaps = listOf(
                IngredientSwapOption("Fresh lemon juice + herbs", "1:1 flavor boost", setOf(DietaryPreference.LOW_SODIUM, DietaryPreference.GLUTEN_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE)),
                IngredientSwapOption("Salt-free herb seasoning", "1:1", setOf(DietaryPreference.LOW_SODIUM, DietaryPreference.GLUTEN_FREE, DietaryPreference.DAIRY_FREE, DietaryPreference.VEGAN, DietaryPreference.NUT_FREE, DietaryPreference.SOY_FREE))
            )
        )
    )

    fun analyzeRecipe(
        recipe: Recipe,
        profile: UserDietaryProfile,
        appliedSwapsByKey: Map<String, String> = emptyMap()
    ): DietaryAnalysis {
        if (profile.isEmpty) {
            return DietaryAnalysis(emptyList(), emptySet(), emptySet())
        }
        val matches = mutableListOf<IngredientMatchResult>()
        val allPrefs = mutableSetOf<DietaryPreference>()
        val allCustom = mutableSetOf<String>()

        recipe.ingredients.forEachIndexed { idx, item ->
            val key = GroceryLogic.normalizeIngredientKey(item.name)
            // If user already swapped this ingredient, analyze the replacement name instead
            val effectiveName = appliedSwapsByKey[key] ?: item.name
            val lower = effectiveName.lowercase(Locale.ROOT)

            val flaggedPrefs = mutableSetOf<DietaryPreference>()
            val candidateSwaps = mutableListOf<IngredientSwapOption>()

            for (rule in RULES) {
                val activeConflict = rule.conflictsWith.intersect(profile.activePreferences)
                if (activeConflict.isEmpty()) continue
                if (rule.excludeTokens.any { lower.contains(it) }) continue
                if (rule.matchTokens.any { containsToken(lower, it) }) {
                    // Special guard: vegetable broth shouldn't flag vegan/vegetarian
                    if ((lower.contains("vegetable broth") || lower.contains("vegetable stock")) &&
                        activeConflict.all { it == DietaryPreference.VEGAN || it == DietaryPreference.VEGETARIAN }
                    ) {
                        continue
                    }
                    flaggedPrefs.addAll(activeConflict)
                    candidateSwaps.addAll(rule.swaps)
                }
            }

            val flaggedCustom = profile.customAvoidKeywords
                .map { it.trim() }
                .filter { kw -> kw.isNotBlank() && lower.contains(kw.lowercase(Locale.ROOT)) }

            if (flaggedPrefs.isNotEmpty() || flaggedCustom.isNotEmpty()) {
                val safeSwaps = candidateSwaps
                    .distinctBy { it.substituteName.lowercase(Locale.ROOT) }
                    .filter { swap ->
                        val subLower = swap.substituteName.lowercase(Locale.ROOT)
                        val avoidsAllCustom = profile.customAvoidKeywords.none { kw ->
                            kw.isNotBlank() && subLower.contains(kw.lowercase(Locale.ROOT))
                        }
                        val conflictsWithActive = profile.activePreferences.any { pref ->
                            if (pref in swap.avoidsPreferences) return@any false
                            RULES.any { r ->
                                pref in r.conflictsWith &&
                                    r.excludeTokens.none { subLower.contains(it) } &&
                                    r.matchTokens.any { containsToken(subLower, it) }
                            }
                        }
                        avoidsAllCustom && !conflictsWithActive
                    }
                    .take(3)

                allPrefs.addAll(flaggedPrefs)
                allCustom.addAll(flaggedCustom)
                matches.add(
                    IngredientMatchResult(
                        ingredientIndex = idx,
                        ingredientKey = key,
                        ingredientName = item.name,
                        flaggedPreferences = flaggedPrefs,
                        flaggedCustomKeywords = flaggedCustom,
                        suggestedSwaps = safeSwaps
                    )
                )
            }
        }

        return DietaryAnalysis(
            flaggedMatches = matches,
            allFlaggedPreferences = allPrefs,
            allFlaggedCustomKeywords = allCustom
        )
    }

    private fun containsToken(text: String, token: String): Boolean {
        val pattern = Regex("(^|[^a-z0-9])${Regex.escape(token)}([^a-z0-9]|$)")
        return pattern.containsMatchIn(text)
    }
}
