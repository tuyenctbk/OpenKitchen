package com.example.data.repository

import com.example.data.local.FavoriteDao
import com.example.data.local.FavoriteEntity
import com.example.data.local.RecipeDao
import com.example.data.local.RecipePhotoStorage
import com.example.data.local.SavedRecipeEntity
import com.example.data.model.CategoryDto
import com.example.data.model.Recipe
import com.example.data.remote.SpoonacularApi
import com.example.data.remote.TheMealDbApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class RecipeRepository(
    private val api: TheMealDbApi,
    private val spoonacularApi: SpoonacularApi,
    private val dao: RecipeDao,
    private val favoriteDao: FavoriteDao
) {
    // In-memory session caches to prevent redundant API bursts and enable instant transitions
    @Volatile
    private var categoriesCache: List<CategoryDto>? = null

    @Volatile
    private var featuredCache: List<Recipe>? = null

    private val categoryRecipesCache = ConcurrentHashMap<String, List<Recipe>>()
    private val recipeByIdCache = ConcurrentHashMap<String, Recipe>()

    val savedRecipes: Flow<List<Recipe>> = dao.getAllSavedRecipes().map { list ->
        list.map { it.toRecipe() }
    }

    val favoriteRecipes: Flow<List<Recipe>> = favoriteDao.getAllFavorites().map { list ->
        list.map { it.toRecipe() }
    }

    fun isRecipeSaved(id: String): Flow<Boolean> = dao.isRecipeSaved(id)

    fun isRecipeFavorite(id: String): Flow<Boolean> = favoriteDao.isFavorite(id)

    /**
     * Toggles save/favorite status. Returns true if saved, false if removed.
     */
    suspend fun toggleFavorite(recipe: Recipe, notes: String = ""): Boolean = withContext(Dispatchers.IO) {
        val isSaved = (dao.isRecipeSaved(recipe.id).firstOrNull() ?: false) ||
            (favoriteDao.isFavorite(recipe.id).firstOrNull() ?: false)
        if (isSaved) {
            favoriteDao.deleteFavoriteById(recipe.id)
            dao.deleteSavedRecipeById(recipe.id)
            false
        } else {
            favoriteDao.insertFavorite(FavoriteEntity.fromRecipe(recipe, notes))
            dao.insertSavedRecipe(SavedRecipeEntity.fromRecipe(recipe, notes))
            true
        }
    }

    /**
     * Saves notes for a recipe. If the recipe is not yet bookmarked in Room,
     * automatically bookmarks it so user notes are never silently discarded.
     */
    suspend fun saveNotesForRecipe(recipe: Recipe, notes: String) = withContext(Dispatchers.IO) {
        val isSaved = dao.isRecipeSaved(recipe.id).firstOrNull() ?: false
        val isFav = favoriteDao.isFavorite(recipe.id).firstOrNull() ?: false
        if (isSaved || isFav) {
            dao.updateUserNotes(recipe.id, notes)
            favoriteDao.updateFavoriteNotes(recipe.id, notes)
            if (!isSaved) {
                dao.insertSavedRecipe(SavedRecipeEntity.fromRecipe(recipe, notes))
            }
            if (!isFav) {
                favoriteDao.insertFavorite(FavoriteEntity.fromRecipe(recipe, notes))
            }
        } else {
            dao.insertSavedRecipe(SavedRecipeEntity.fromRecipe(recipe, notes))
            favoriteDao.insertFavorite(FavoriteEntity.fromRecipe(recipe, notes))
        }
    }

    suspend fun getCategories(forceRefresh: Boolean = false): List<CategoryDto> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            categoriesCache?.let { return@withContext it }
        }
        try {
            val response = api.getCategories()
            val apiCategories = response.categories ?: emptyList()
            if (apiCategories.isEmpty()) return@withContext categoriesCache ?: emptyList()
            val priorityOrder = listOf(
                "Breakfast", "Vegan", "Quick Meals", "Starter", "Vegetarian",
                "Pasta", "Seafood", "Dessert", "Chicken", "Beef"
            )
            val sorted = apiCategories.sortedBy { cat ->
                val idx = priorityOrder.indexOfFirst { it.equals(cat.strCategory, ignoreCase = true) }
                if (idx != -1) idx else 100
            }
            categoriesCache = sorted
            sorted
        } catch (_: Exception) {
            categoriesCache ?: emptyList()
        }
    }

    suspend fun getFeaturedRecipes(forceRefresh: Boolean = false): List<Recipe> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            featuredCache?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        }
        try {
            val recipes = coroutineScope {
                val pastaDeferred = async { fetchFullRecipesForCategory("Pasta", 4) }
                val seafoodDeferred = async { fetchFullRecipesForCategory("Seafood", 4) }
                val vegetarianDeferred = async { fetchFullRecipesForCategory("Vegetarian", 4) }

                val pasta = pastaDeferred.await()
                val seafood = seafoodDeferred.await()
                val veg = vegetarianDeferred.await()

                // Interleave for rich visual variety across featured/quick/healthy carousels
                val combined = mutableListOf<Recipe>()
                val maxSize = maxOf(pasta.size, seafood.size, veg.size)
                for (i in 0 until maxSize) {
                    pasta.getOrNull(i)?.let { combined.add(it) }
                    seafood.getOrNull(i)?.let { combined.add(it) }
                    veg.getOrNull(i)?.let { combined.add(it) }
                }
                combined.distinctBy { it.id }
            }
            if (recipes.isNotEmpty()) {
                featuredCache = recipes
            }
            recipes
        } catch (_: Exception) {
            featuredCache ?: emptyList()
        }
    }

    /**
     * Searches across TheMealDB titles, matching categories (e.g. "Seafood", "Vegan", "Quick Meals"),
     * ingredient fallback, AND local offline Cookbook recipes.
     */
    suspend fun searchRecipes(query: String): List<Recipe> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        val knownCategories = setOf(
            "breakfast", "vegan", "quick meals", "vegetarian",
            "pasta", "seafood", "dessert", "chicken", "beef", "starter", "side", "pork", "lamb"
        )

        coroutineScope {
            val nameDeferred = async {
                try {
                    api.searchByName(trimmed).meals?.map { Recipe.fromDto(it) } ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
            }

            val categoryDeferred = async {
                if (trimmed.lowercase() in knownCategories) {
                    getRecipesByCategory(trimmed)
                } else {
                    emptyList()
                }
            }

            val localDeferred = async {
                try {
                    dao.getAllSavedRecipes().firstOrNull()
                        ?.map { it.toRecipe() }
                        ?.filter { recipe ->
                            recipe.name.contains(trimmed, ignoreCase = true) ||
                                recipe.category.contains(trimmed, ignoreCase = true) ||
                                recipe.ingredients.any { it.name.contains(trimmed, ignoreCase = true) }
                        } ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
            }

            val nameResults = nameDeferred.await()
            val catResults = categoryDeferred.await()
            val localResults = localDeferred.await()

            var combined = (nameResults + catResults + localResults).distinctBy { it.id }

            // If title/category search found very few matches, try ingredient search as smart fallback
            if (combined.size < 3 && trimmed.length >= 3) {
                val byIngredient = try {
                    val ingResponse = api.filterByIngredient(trimmed.replace(" ", "_"))
                    val ingMeals = ingResponse.meals?.take(8) ?: emptyList()
                    ingMeals.map { meal ->
                        async {
                            recipeByIdCache[meal.idMeal] ?: try {
                                api.lookupById(meal.idMeal).meals?.firstOrNull()?.let { Recipe.fromDto(it) }
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.awaitAll().filterNotNull()
                } catch (_: Exception) {
                    emptyList()
                }
                combined = (combined + byIngredient).distinctBy { it.id }
            }

            combined.forEach { if (it.ingredients.isNotEmpty()) recipeByIdCache[it.id] = it }
            combined
        }
    }

    suspend fun getRecipesByCategory(category: String, forceRefresh: Boolean = false): List<Recipe> = withContext(Dispatchers.IO) {
        val cacheKey = category.trim().lowercase()
        if (!forceRefresh) {
            categoryRecipesCache[cacheKey]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        }
        try {
            val apiCategory = when (cacheKey) {
                "quick meals" -> "Starter"
                else -> category.trim()
            }
            val recipes = fetchFullRecipesForCategory(apiCategory, 10)
            if (recipes.isNotEmpty()) {
                categoryRecipesCache[cacheKey] = recipes
            }
            recipes
        } catch (_: Exception) {
            categoryRecipesCache[cacheKey] ?: emptyList()
        }
    }

    private suspend fun fetchFullRecipesForCategory(category: String, limit: Int): List<Recipe> = coroutineScope {
        try {
            val response = api.filterByCategory(category)
            val meals = response.meals?.take(limit) ?: emptyList()
            if (meals.isEmpty()) return@coroutineScope emptyList<Recipe>()

            meals.map { m ->
                async {
                    val cached = recipeByIdCache[m.idMeal]
                    if (cached != null && cached.ingredients.isNotEmpty()) {
                        return@async cached
                    }
                    try {
                        val full = api.lookupById(m.idMeal).meals?.firstOrNull()?.let { Recipe.fromDto(it) }
                        if (full != null) {
                            recipeByIdCache[full.id] = full
                            full
                        } else {
                            fallbackPartialRecipe(m.idMeal, m.strMeal, category, m.strMealThumb.orEmpty())
                        }
                    } catch (_: Exception) {
                        fallbackPartialRecipe(m.idMeal, m.strMeal, category, m.strMealThumb.orEmpty())
                    }
                }
            }.awaitAll()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fallbackPartialRecipe(
        id: String,
        name: String,
        category: String,
        thumbnailUrl: String
    ): Recipe = Recipe(
        id = id,
        name = name,
        category = category,
        area = "",
        instructions = "",
        thumbnailUrl = thumbnailUrl,
        tags = listOf(category),
        youtubeUrl = null,
        sourceUrl = null,
        ingredients = emptyList(),
        baseServings = 4,
        prepTimeMinutes = 25,
        difficulty = "Intermediate"
    )

    /**
     * Category-based filter with Spoonacular API integration and cached MealDB dynamic fallback.
     * Supports category, maxReadyTime, diet (Vegan, Vegetarian, Gluten-Free), and inline text query.
     */
    suspend fun getCategoryFilteredRecipes(
        category: String,
        maxReadyTime: Int? = null,
        diet: String? = null,
        query: String? = null,
        spoonacularApiKey: String = "",
        forceRefresh: Boolean = false
    ): List<Recipe> = withContext(Dispatchers.IO) {
        if (spoonacularApiKey.isNotBlank()) {
            try {
                val spoonacularType = when (category.lowercase()) {
                    "breakfast" -> "breakfast"
                    "dessert" -> "dessert"
                    "pasta" -> "main course"
                    else -> null
                }
                val spoonacularDiet = when {
                    category.equals("vegan", ignoreCase = true) -> "vegan"
                    category.equals("vegetarian", ignoreCase = true) -> "vegetarian"
                    !diet.isNullOrBlank() -> diet.lowercase()
                    else -> null
                }
                val spoonacularTime = maxReadyTime ?: if (category.equals("quick meals", ignoreCase = true)) 25 else null

                val spoonResponse = spoonacularApi.complexSearch(
                    query = query,
                    type = spoonacularType,
                    diet = spoonacularDiet,
                    maxReadyTime = spoonacularTime,
                    number = 15,
                    apiKey = spoonacularApiKey
                )

                if (spoonResponse.results.isNotEmpty()) {
                    val mapped = spoonResponse.results.map { it.toRecipe(category) }
                    mapped.forEach { if (it.ingredients.isNotEmpty()) recipeByIdCache[it.id] = it }
                    return@withContext mapped
                }
            } catch (_: Exception) {
                // Silently fallback to MealDB
            }
        }

        val baseList = getRecipesByCategory(category, forceRefresh = forceRefresh)
        var filtered = baseList

        if (maxReadyTime != null) {
            filtered = filtered.filter { it.prepTimeMinutes <= maxReadyTime }
        }

        if (!diet.isNullOrBlank()) {
            filtered = applyDietFilter(filtered, diet)
        }

        if (!query.isNullOrBlank()) {
            val q = query.trim()
            filtered = filtered.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.area.contains(q, ignoreCase = true) ||
                    it.ingredients.any { ing -> ing.name.contains(q, ignoreCase = true) }
            }
        }

        filtered
    }

    private fun applyDietFilter(recipes: List<Recipe>, diet: String): List<Recipe> {
        val meatKeywords = listOf("beef", "chicken", "pork", "lamb", "bacon", "ham", "sausage", "prosciutto", "turkey", "duck", "veal", "fish", "salmon", "tuna", "prawn", "shrimp", "crab", "anchov", "mussel", "clam", "oyster", "squid", "cod", "haddock")
        val animalByproducts = listOf("milk", "cheese", "butter", "cream", "egg", "yogurt", "honey", "parmesan", "mozzarella", "cheddar", "ghee", "mayonnaise")
        val glutenKeywords = listOf("flour", "wheat", "pasta", "spaghetti", "penne", "macaroni", "noodle", "bread", "bun", "tortilla", "pastry", "cracker", "breadcrumb", "couscous", "barley", "soy sauce")

        return when (diet.lowercase()) {
            "vegan" -> recipes.filter { r ->
                r.category.equals("Vegan", ignoreCase = true) ||
                    r.tags.any { it.contains("vegan", ignoreCase = true) } ||
                    (r.ingredients.isNotEmpty() && r.ingredients.none { ing ->
                        val lower = ing.name.lowercase()
                        meatKeywords.any { lower.contains(it) } || animalByproducts.any { lower.contains(it) }
                    })
            }
            "vegetarian" -> recipes.filter { r ->
                r.category.equals("Vegetarian", ignoreCase = true) ||
                    r.category.equals("Vegan", ignoreCase = true) ||
                    r.tags.any { it.contains("veg", ignoreCase = true) } ||
                    (r.ingredients.isNotEmpty() && r.ingredients.none { ing ->
                        val lower = ing.name.lowercase()
                        meatKeywords.any { lower.contains(it) }
                    })
            }
            "gluten-free" -> recipes.filter { r ->
                r.tags.any { it.contains("gluten", ignoreCase = true) } ||
                    (r.ingredients.isNotEmpty() && r.ingredients.none { ing ->
                        val lower = ing.name.lowercase()
                        glutenKeywords.any { lower.contains(it) }
                    })
            }
            else -> recipes
        }
    }

    suspend fun getRecipeById(id: String, spoonacularApiKey: String = ""): Recipe? = withContext(Dispatchers.IO) {
        // 1. Check local saved DB first so personal user notes and custom recipes are preserved
        val saved = dao.getSavedRecipeById(id).firstOrNull()?.toRecipe()
            ?: favoriteDao.getFavoriteById(id).firstOrNull()?.toRecipe()

        // Custom family recipes live strictly on device — never call remote APIs
        if (Recipe.isCustomId(id)) {
            return@withContext saved ?: recipeByIdCache[id]
        }

        // 2. Check in-memory cache
        val cached = recipeByIdCache[id]

        // If this is a Spoonacular recipe, hydrate full info & API nutrition if not yet populated
        if (id.startsWith("sp_")) {
            val numericId = id.removePrefix("sp_").toLongOrNull()
            val bestLocal = saved ?: cached
            if (bestLocal != null && bestLocal.nutrition != null && bestLocal.ingredients.isNotEmpty()) {
                return@withContext bestLocal
            }
            if (numericId != null && spoonacularApiKey.isNotBlank()) {
                try {
                    val fetched = spoonacularApi.getRecipeInformation(
                        id = numericId,
                        includeNutrition = true,
                        apiKey = spoonacularApiKey
                    ).toRecipe(bestLocal?.category.orEmpty())
                    val merged = fetched.copy(userNotes = saved?.userNotes ?: fetched.userNotes)
                    recipeByIdCache[merged.id] = merged
                    return@withContext merged
                } catch (_: Exception) {
                    // Fall back to saved/cached version
                }
            }
            return@withContext bestLocal
        }

        if (saved != null) return@withContext saved

        if (cached != null && cached.ingredients.isNotEmpty()) {
            return@withContext cached
        }

        // 3. Query TheMealDB API
        try {
            val response = api.lookupById(id)
            val fetched = response.meals?.firstOrNull()?.let { Recipe.fromDto(it) }
            if (fetched != null) {
                recipeByIdCache[fetched.id] = fetched
            }
            fetched
        } catch (_: Exception) {
            cached
        }
    }

    suspend fun getRandomRecipe(): Recipe? = withContext(Dispatchers.IO) {
        try {
            val response = api.getRandomMeal()
            val recipe = response.meals?.firstOrNull()?.let { Recipe.fromDto(it) }
            if (recipe != null) {
                recipeByIdCache[recipe.id] = recipe
            }
            recipe
        } catch (_: Exception) {
            featuredCache?.randomOrNull()
        }
    }

    suspend fun toggleSave(recipe: Recipe, notes: String = ""): Boolean = withContext(Dispatchers.IO) {
        toggleFavorite(recipe, notes)
    }

    suspend fun updateNotes(recipe: Recipe, notes: String) = withContext(Dispatchers.IO) {
        saveNotesForRecipe(recipe, notes)
    }

    suspend fun saveCustomRecipe(recipe: Recipe, previousThumbnailUrl: String? = null) = withContext(Dispatchers.IO) {
        val normalized = recipe.copy(isCustom = true)
        val notes = normalized.userNotes.orEmpty()
        dao.insertSavedRecipe(SavedRecipeEntity.fromRecipe(normalized, notes))
        favoriteDao.insertFavorite(FavoriteEntity.fromRecipe(normalized, notes))
        recipeByIdCache[normalized.id] = normalized
        if (!previousThumbnailUrl.isNullOrBlank() && previousThumbnailUrl != normalized.thumbnailUrl) {
            RecipePhotoStorage.deletePhotoIfLocal(previousThumbnailUrl)
        }
    }

    suspend fun deleteCustomRecipe(recipe: Recipe) = withContext(Dispatchers.IO) {
        dao.deleteSavedRecipeById(recipe.id)
        favoriteDao.deleteFavoriteById(recipe.id)
        recipeByIdCache.remove(recipe.id)
        RecipePhotoStorage.deletePhotoIfLocal(recipe.thumbnailUrl)
    }
}
