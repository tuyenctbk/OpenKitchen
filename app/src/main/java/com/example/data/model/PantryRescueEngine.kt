package com.example.data.model

import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryExpiryStatus
import com.example.data.local.PantryItemEntity
import com.example.data.local.PantryRescueLogEntity
import com.example.data.local.PantryRescueOutcome
import java.util.Locale

data class PantryRescueMatch(
    val recipe: Recipe,
    val matchedCount: Int,
    val totalCount: Int,
    val matchPercent: Int,
    val missingIngredients: List<IngredientItem>,
    val expiringMatchedItems: List<PantryItemEntity>,
    val isDietaryCompatible: Boolean,
    val rescueScore: Double
) {
    val isReadyToCook: Boolean
        get() = totalCount > 0 && missingIngredients.isEmpty()

    val expiringMatchCount: Int
        get() = expiringMatchedItems.size

    val hasExpiringMatch: Boolean
        get() = expiringMatchedItems.isNotEmpty()
}

data class PantryHealthSummary(
    val expiredItems: List<PantryItemEntity>,
    val expiringSoonItems: List<PantryItemEntity>,
    val totalItemCount: Int,
    val lowStockCount: Int,
    val warningWindowDays: Int
) {
    val urgentItems: List<PantryItemEntity>
        get() = expiredItems + expiringSoonItems

    val urgentCount: Int
        get() = expiredItems.size + expiringSoonItems.size

    val hasUrgentAlerts: Boolean
        get() = urgentCount > 0
}

data class PantryRescueStats(
    val totalRescued: Int = 0,
    val totalDiscarded: Int = 0,
    val rescuedLast30Days: Int = 0,
    val rescueRatePercent: Int = 0
) {
    val totalLogged: Int
        get() = totalRescued + totalDiscarded
}

/**
 * Pure-Kotlin offline engine for smart pantry rescue matching, expiry health summaries,
 * and waste-reduction statistics.
 *
 * Uses normalized key equality plus whole-token overlap so pantry items like "Chicken Breast"
 * match recipe ingredients like "Chicken", and "Roma Tomatoes" match "Tomatoes". Also honors
 * applied dietary swaps and optionally boosts recipes compatible with the active dietary profile.
 */
object PantryRescueEngine {

    private const val THIRTY_DAYS_MS = 30L * 86_400_000L

    private val NOISE_TOKENS = setOf(
        "fresh", "dried", "ground", "chopped", "diced", "sliced", "minced",
        "grated", "shredded", "crushed", "whole", "large", "small", "medium",
        "organic", "raw", "cooked", "frozen", "canned", "extra", "virgin",
        "boneless", "skinless", "unsalted", "salted", "low", "sodium", "fat",
        "free", "light", "dark", "sweet", "unsweetened", "optional", "to",
        "taste", "for", "of", "and", "or", "in", "with"
    )

    fun summarizeHealth(
        pantryItems: List<PantryItemEntity>,
        warningWindowDays: Int = PantryDateUtils.EXPIRING_SOON_DAYS,
        nowMillis: Long = System.currentTimeMillis()
    ): PantryHealthSummary {
        val window = warningWindowDays.coerceIn(1, 14)
        val expired = mutableListOf<PantryItemEntity>()
        val expiringSoon = mutableListOf<PantryItemEntity>()
        var lowStock = 0

        pantryItems.forEach { item ->
            if (item.isLowStock) lowStock++
            when (PantryDateUtils.expiryStatus(item.expiryDateKey, nowMillis, window)) {
                PantryExpiryStatus.EXPIRED -> expired.add(item)
                PantryExpiryStatus.EXPIRING_SOON -> expiringSoon.add(item)
                else -> Unit
            }
        }

        val expiredSorted = expired.sortedBy { PantryDateUtils.daysUntilExpiry(it.expiryDateKey, nowMillis) ?: 0 }
        val soonSorted = expiringSoon.sortedBy { PantryDateUtils.daysUntilExpiry(it.expiryDateKey, nowMillis) ?: Int.MAX_VALUE }

        return PantryHealthSummary(
            expiredItems = expiredSorted,
            expiringSoonItems = soonSorted,
            totalItemCount = pantryItems.size,
            lowStockCount = lowStock,
            warningWindowDays = window
        )
    }

    fun computeStats(
        logs: List<PantryRescueLogEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): PantryRescueStats {
        if (logs.isEmpty()) return PantryRescueStats()
        val cutoff = nowMillis - THIRTY_DAYS_MS
        var rescued = 0
        var discarded = 0
        var rescuedRecent = 0
        logs.forEach { log ->
            when (log.outcome) {
                PantryRescueOutcome.RESCUED -> {
                    rescued++
                    if (log.loggedAt >= cutoff) rescuedRecent++
                }
                PantryRescueOutcome.DISCARDED -> discarded++
            }
        }
        val total = rescued + discarded
        val rate = if (total == 0) 0 else ((rescued.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        return PantryRescueStats(
            totalRescued = rescued,
            totalDiscarded = discarded,
            rescuedLast30Days = rescuedRecent,
            rescueRatePercent = rate
        )
    }

    fun rankRescueRecipes(
        pantryItems: List<PantryItemEntity>,
        candidateRecipes: List<Recipe>,
        warningWindowDays: Int = PantryDateUtils.EXPIRING_SOON_DAYS,
        dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
        swapsByRecipeId: Map<String, Map<String, String>> = emptyMap(),
        preferDietaryCompatible: Boolean = true,
        maxResults: Int = 12,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PantryRescueMatch> {
        if (pantryItems.isEmpty() || candidateRecipes.isEmpty()) return emptyList()

        val activePantry = pantryItems.filter { !it.isLowStock }.ifEmpty { pantryItems }
        val health = summarizeHealth(activePantry, warningWindowDays, nowMillis)
        val urgentIds = health.urgentItems.map { it.id }.toSet()

        val indexedPantry = activePantry.map { item ->
            IndexedPantryItem(
                item = item,
                key = item.normalizedKey.ifBlank { GroceryLogic.normalizeIngredientKey(item.name) },
                tokens = significantTokens(item.name),
                isUrgent = item.id in urgentIds,
                isExpired = PantryDateUtils.expiryStatus(item.expiryDateKey, nowMillis, warningWindowDays) == PantryExpiryStatus.EXPIRED
            )
        }

        return candidateRecipes
            .distinctBy { it.id }
            .mapNotNull { recipe ->
                val nonBlank = recipe.ingredients.filter { it.name.isNotBlank() }
                if (nonBlank.isEmpty()) return@mapNotNull null

                val recipeSwaps = swapsByRecipeId[recipe.id].orEmpty()
                val missing = mutableListOf<IngredientItem>()
                val matchedExpiring = linkedMapOf<Long, PantryItemEntity>()
                var matchedCount = 0
                var hasExpiredMatch = false

                nonBlank.forEach { ing ->
                    val origKey = GroceryLogic.normalizeIngredientKey(ing.name)
                    val effectiveName = recipeSwaps[origKey] ?: ing.name
                    val effectiveKey = GroceryLogic.normalizeIngredientKey(effectiveName)
                    val ingTokens = significantTokens(effectiveName)

                    val matchedEntry = indexedPantry.firstOrNull { p ->
                        matchesIngredient(p.key, p.tokens, effectiveKey, ingTokens)
                    }
                    if (matchedEntry != null) {
                        matchedCount++
                        if (matchedEntry.isUrgent) {
                            matchedExpiring[matchedEntry.item.id] = matchedEntry.item
                            if (matchedEntry.isExpired) hasExpiredMatch = true
                        }
                    } else {
                        missing.add(ing)
                    }
                }

                if (matchedCount == 0) return@mapNotNull null

                val matchRatio = matchedCount.toDouble() / nonBlank.size.toDouble()
                val matchPercent = (matchRatio * 100.0).toInt().coerceIn(1, 100)
                val isDietaryOk = if (dietaryProfile.isEmpty) {
                    true
                } else {
                    DietarySwapEngine.analyzeRecipe(recipe, dietaryProfile, recipeSwaps).isCompatible
                }

                // Weight expiring rescue matches strongly so urgent items bubble straight to the top
                val score = (matchedExpiring.size * 100.0) +
                    (if (hasExpiredMatch) 40.0 else 0.0) +
                    (if (missing.isEmpty()) 60.0 else 0.0) +
                    (matchRatio * 50.0) +
                    (matchedCount * 2.0) +
                    (if (preferDietaryCompatible && isDietaryOk && !dietaryProfile.isEmpty) 15.0 else 0.0)

                PantryRescueMatch(
                    recipe = recipe,
                    matchedCount = matchedCount,
                    totalCount = nonBlank.size,
                    matchPercent = matchPercent,
                    missingIngredients = missing,
                    expiringMatchedItems = matchedExpiring.values.toList(),
                    isDietaryCompatible = isDietaryOk,
                    rescueScore = score
                )
            }
            .sortedWith(
                compareByDescending<PantryRescueMatch> { it.rescueScore }
                    .thenByDescending { it.expiringMatchCount }
                    .thenByDescending { it.matchPercent }
                    .thenBy { it.missingIngredients.size }
            )
            .take(maxResults)
    }

    private data class IndexedPantryItem(
        val item: PantryItemEntity,
        val key: String,
        val tokens: Set<String>,
        val isUrgent: Boolean,
        val isExpired: Boolean
    )

    private fun matchesIngredient(
        pantryKey: String,
        pantryTokens: Set<String>,
        ingredientKey: String,
        ingredientTokens: Set<String>
    ): Boolean {
        if (pantryKey.isNotBlank() && pantryKey == ingredientKey) return true
        if (pantryTokens.isEmpty() || ingredientTokens.isEmpty()) return false
        // All significant tokens of the shorter side must appear in the other side
        val smaller = if (pantryTokens.size <= ingredientTokens.size) pantryTokens else ingredientTokens
        val larger = if (pantryTokens.size <= ingredientTokens.size) ingredientTokens else pantryTokens
        if (smaller.all { token -> token.length >= 3 && token in larger }) return true
        return false
    }

    internal fun significantTokens(raw: String): Set<String> {
        return raw.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .mapNotNull { rawToken ->
                val t = rawToken.trim()
                if (t.length < 2 || t in NOISE_TOKENS) null else singularize(t)
            }
            .toSet()
    }

    private fun singularize(word: String): String {
        return when {
            word.length > 4 && word.endsWith("ies") -> word.dropLast(3) + "y"
            word.length > 4 && word.endsWith("oes") -> word.dropLast(2)
            word.length > 3 && word.endsWith("es") &&
                (word.endsWith("ches") || word.endsWith("shes") || word.endsWith("sses") || word.endsWith("xes")) -> word.dropLast(2)
            word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
            else -> word
        }
    }
}
