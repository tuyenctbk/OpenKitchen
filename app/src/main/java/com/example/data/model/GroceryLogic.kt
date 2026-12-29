package com.example.data.model

import java.util.Locale

enum class GroceryAisle(val sortOrder: Int) {
    PRODUCE(0),
    MEAT_SEAFOOD(1),
    DAIRY_EGGS(2),
    BAKERY(3),
    PANTRY_GRAINS(4),
    SPICES_SAUCES(5),
    FROZEN_DRINKS(6),
    OTHER(7);

    companion object {
        fun fromStoredName(raw: String?): GroceryAisle {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
        }
    }
}

enum class GroceryGroupMode {
    BY_AISLE,
    BY_RECIPE
}

data class ParsedQuickGroceryInput(
    val name: String,
    val measure: String
)

object GroceryLogic {

    private val PRODUCE_KEYWORDS = listOf(
        "onion", "garlic", "tomato", "potato", "carrot", "celery", "pepper", "broccoli",
        "spinach", "lettuce", "kale", "cabbage", "mushroom", "zucchini", "courgette",
        "eggplant", "aubergine", "cucumber", "avocado", "lemon", "lime", "orange", "apple",
        "banana", "berry", "berries", "strawberry", "blueberry", "mango", "pineapple",
        "ginger", "cilantro", "coriander", "parsley", "basil", "mint", "thyme", "rosemary",
        "scallion", "spring onion", "shallot", "leek", "corn", "pea", "bean sprout", "chili",
        "chilli", "jalapeno", "salad", "beet", "radish", "squash", "pumpkin", "asparagus",
        "cauliflower", "green bean", "sweet potato", "chive", "dill", "sage", "fennel"
    )

    private val MEAT_SEAFOOD_KEYWORDS = listOf(
        "chicken", "beef", "pork", "lamb", "turkey", "duck", "bacon", "sausage", "ham",
        "steak", "mince", "ground", "veal", "chorizo", "salami", "prosciutto", "ribs",
        "salmon", "tuna", "shrimp", "prawn", "cod", "tilapia", "haddock", "trout", "crab",
        "lobster", "mussel", "clam", "oyster", "squid", "calamari", "anchovy", "sardine",
        "fish", "seafood", "mackerel", "scallop", "tofu", "tempeh"
    )

    private val DAIRY_EGGS_KEYWORDS = listOf(
        "milk", "cream", "butter", "cheese", "cheddar", "parmesan", "mozzarella", "feta",
        "ricotta", "mascarpone", "brie", "gouda", "yogurt", "yoghurt", "egg", "buttermilk",
        "sour cream", "creme fraiche", "ghee", "margarine", "paneer", "halloumi", "cottage cheese",
        "whipping cream", "heavy cream", "condensed milk", "evaporated milk"
    )

    private val BAKERY_KEYWORDS = listOf(
        "bread", "bun", "roll", "baguette", "ciabatta", "sourdough", "brioche", "pita",
        "pitta", "naan", "tortilla", "wrap", "bagel", "croissant", "muffin", "pastry",
        "puff pastry", "filo", "phyllo", "pizza dough", "breadcrumb", "panko", "crouton", "biscuit"
    )

    private val PANTRY_GRAINS_KEYWORDS = listOf(
        "flour", "sugar", "rice", "pasta", "spaghetti", "penne", "macaroni", "noodle",
        "ramen", "udon", "lasagne", "lasagna", "couscous", "quinoa", "oat", "barley",
        "lentil", "chickpea", "kidney bean", "black bean", "cannellini", "bean", "cornstarch",
        "cornflour", "baking powder", "baking soda", "bicarbonate", "yeast", "cocoa",
        "chocolate", "honey", "maple syrup", "syrup", "jam", "peanut butter", "almond",
        "walnut", "pecan", "cashew", "peanut", "pine nut", "pistachio", "sesame", "seed",
        "raisin", "sultana", "date", "coconut", "stock", "broth", "bouillon", "tomato paste",
        "tomato puree", "passata", "canned", "tinned", "tin", "oil", "olive oil", "vegetable oil",
        "coconut milk", "cereal", "polenta", "semolina", "tapioca"
    )

    private val SPICES_SAUCES_KEYWORDS = listOf(
        "salt", "black pepper", "peppercorn", "paprika", "cumin", "turmeric", "cinnamon",
        "nutmeg", "clove", "cardamom", "oregano", "curry", "garam masala", "chili powder",
        "cayenne", "bay leaf", "star anise", "vanilla", "vinegar", "soy sauce", "tamari",
        "worcestershire", "fish sauce", "oyster sauce", "hoisin", "teriyaki", "sriracha",
        "hot sauce", "tabasco", "ketchup", "mustard", "mayonnaise", "mayo", "pesto",
        "salsa", "chutney", "tahini", "miso", "harissa", "barbecue", "bbq", "seasoning",
        "spice", "herb", "saffron", "sumac", "za'atar", "allspice", "five spice", "mirin"
    )

    private val FROZEN_DRINKS_KEYWORDS = listOf(
        "ice cream", "frozen", "gelato", "sorbet", "water", "sparkling", "soda", "juice",
        "coffee", "espresso", "tea", "wine", "beer", "cider", "brandy", "rum", "vodka",
        "sherry", "sake", "liqueur", "stock cube", "oat milk", "almond milk", "soy milk"
    )

    private val QUICK_LEADING_MEASURE_REGEX = Regex(
        """^(\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?)\s*(fl\.?\s*oz\.?|tbsp\.?|tablespoons?|tsp\.?|teaspoons?|cups?|pts?\.?|pints?|qts?\.?|quarts?|gal\.?|gallons?|ml\.?|milliliters?|millilitres?|cl\.?|dl\.?|l\.?|liters?|litres?|lbs?\.?|pounds?|oz\.?|ounces?|kgs?\.?|kilograms?|g\.?|grams?|mg\.?|cans?|tins?|jars?|bottles?|packs?|packets?|bunches?|cloves?|heads?|stalks?|slices?|pieces?|pcs?|bags?|boxes?|cartons?)?\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeIngredientKey(name: String): String {
        val cleaned = name
            .lowercase(Locale.US)
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return when {
            cleaned.endsWith("ies") && cleaned.length > 4 -> cleaned.dropLast(3) + "y"
            cleaned.endsWith("es") && cleaned.length > 4 && (
                cleaned.endsWith("tomatoes") || cleaned.endsWith("potatoes") || cleaned.endsWith("cloves")
                ) -> cleaned.dropLast(2)
            cleaned.endsWith("s") && cleaned.length > 3 && !cleaned.endsWith("ss") -> cleaned.dropLast(1)
            else -> cleaned
        }
    }

    fun classifyAisle(ingredientName: String): GroceryAisle {
        val lower = ingredientName.lowercase(Locale.US)
        // Check more specific sauces/spices first so "olive oil" / "tomato paste" / "garlic powder" map smartly
        if (lower.contains("powder") || lower.contains("sauce") || lower.contains("vinegar") || lower.contains("paste")) {
            return if (lower.contains("tomato paste") || lower.contains("tomato puree")) {
                GroceryAisle.PANTRY_GRAINS
            } else {
                GroceryAisle.SPICES_SAUCES
            }
        }
        if (lower.contains("frozen") || lower.contains("ice cream")) {
            return GroceryAisle.FROZEN_DRINKS
        }
        return when {
            DAIRY_EGGS_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.DAIRY_EGGS
            MEAT_SEAFOOD_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.MEAT_SEAFOOD
            BAKERY_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.BAKERY
            SPICES_SAUCES_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.SPICES_SAUCES
            PRODUCE_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.PRODUCE
            PANTRY_GRAINS_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.PANTRY_GRAINS
            FROZEN_DRINKS_KEYWORDS.any { containsWordOrPhrase(lower, it) } -> GroceryAisle.FROZEN_DRINKS
            else -> GroceryAisle.OTHER
        }
    }

    private fun containsWordOrPhrase(text: String, keyword: String): Boolean {
        val idx = text.indexOf(keyword)
        if (idx < 0) return false
        val beforeOk = idx == 0 || !text[idx - 1].isLetter()
        val afterIdx = idx + keyword.length
        val afterOk = afterIdx >= text.length || !text[afterIdx].isLetter() || text[afterIdx] == 's'
        return beforeOk && afterOk
    }

    /**
     * Parses free-form quick-add text like "200g Butter", "2 cups Milk", "3 Avocados", or "Olive Oil"
     * into display item name and optional measure text.
     */
    fun parseQuickAddInput(rawInput: String): ParsedQuickGroceryInput {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ParsedQuickGroceryInput("", "")

        val match = QUICK_LEADING_MEASURE_REGEX.find(trimmed)
        if (match != null) {
            val qty = match.groupValues[1].trim()
            val unit = match.groupValues[2].trim()
            val itemName = match.groupValues[3].trim()
            if (itemName.isNotBlank()) {
                val measure = if (unit.isBlank()) qty else "$qty $unit"
                val displayName = itemName.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
                return ParsedQuickGroceryInput(name = displayName, measure = measure)
            }
        }

        val displayName = trimmed.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        return ParsedQuickGroceryInput(name = displayName, measure = "")
    }

    fun mergeRecipeNames(existing: String?, incoming: String?): String? {
        val existingList = existing.orEmpty()
            .split("•")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val cleanIncoming = incoming?.trim().orEmpty()
        if (cleanIncoming.isBlank()) {
            return existingList.takeIf { it.isNotEmpty() }?.joinToString(" • ")
        }
        val combined = LinkedHashSet<String>()
        combined.addAll(existingList)
        combined.add(cleanIncoming)
        return combined.joinToString(" • ")
    }
}
