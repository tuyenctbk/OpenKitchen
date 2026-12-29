package com.example.data.local

import com.example.data.model.GroceryLogic
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class BackupRestoreSummary(
    val restoredRecipes: Int,
    val restoredGroceryItems: Int,
    val restoredMealPlans: Int = 0,
    val restoredPantryItems: Int = 0,
    val restoredVoicePreferences: Boolean = false,
    val restoredCookingLogs: Int = 0,
    val restoredCollections: Int = 0,
    val restoredImports: Int = 0,
    val restoredDietaryProfile: Boolean = false,
    val restoredIngredientSwaps: Int = 0,
    val restoredPantryAlertPreferences: Boolean = false,
    val restoredPantryRescueLogs: Int = 0
)

/**
 * Privacy-first local JSON backup & restore for OpenKitchen.
 * Exports saved Cookbook recipes (including personal notes & nutrition), Grocery List items,
 * Weekly Meal Plan entries, Smart Pantry inventory, Hands-Free Voice preferences, Cooking Log
 * entries with ratings, Custom Recipe Collections, and Recipe Import history into a portable,
 * human-readable JSON document without requiring any user account or cloud server.
 */
object LocalBackupManager {

    const val BACKUP_FORMAT_VERSION = 11

    suspend fun exportBackupJson(
        recipeDao: RecipeDao,
        groceryDao: GroceryDao,
        mealPlanDao: MealPlanDao? = null,
        pantryDao: PantryDao? = null,
        voicePreferences: VoicePreferencesSnapshot? = null,
        cookingLogDao: CookingLogDao? = null,
        recipeCollectionDao: RecipeCollectionDao? = null,
        importedRecipeDao: ImportedRecipeDao? = null,
        dietaryDao: DietaryDao? = null,
        pantryRescueDao: PantryRescueDao? = null
    ): String {
        val savedRecipes = recipeDao.getAllSavedRecipes().first()
        val groceryItems = groceryDao.getAllItemsSnapshot()
        val mealPlans = mealPlanDao?.getAllEntriesSnapshot().orEmpty()
        val pantryItems = pantryDao?.getAllItemsSnapshot().orEmpty()
        val cookingLogs = cookingLogDao?.getAllLogsSnapshot().orEmpty()
        val collections = recipeCollectionDao?.getAllCollectionsSnapshot().orEmpty()
        val collectionMappings = recipeCollectionDao?.getAllMappingsSnapshot().orEmpty()
        val importedRecipes = importedRecipeDao?.getAllImportsSnapshot().orEmpty()
        val dietaryProfile = dietaryDao?.getProfileSnapshot()
        val appliedSwaps = dietaryDao?.getAllSwapsSnapshot().orEmpty()
        val pantryAlertPrefs = pantryRescueDao?.getPreferencesSnapshot()
        val pantryRescueLogs = pantryRescueDao?.getAllLogsSnapshot().orEmpty()
        return serializeBackup(
            savedRecipes = savedRecipes,
            groceryItems = groceryItems,
            mealPlanEntries = mealPlans,
            pantryItems = pantryItems,
            voicePreferences = voicePreferences,
            cookingLogs = cookingLogs,
            collections = collections,
            collectionMappings = collectionMappings,
            importedRecipes = importedRecipes,
            dietaryProfile = dietaryProfile,
            appliedSwaps = appliedSwaps,
            pantryAlertPreferences = pantryAlertPrefs,
            pantryRescueLogs = pantryRescueLogs
        )
    }

    fun serializeBackup(
        savedRecipes: List<SavedRecipeEntity>,
        groceryItems: List<GroceryItemEntity>,
        mealPlanEntries: List<MealPlanEntity> = emptyList(),
        pantryItems: List<PantryItemEntity> = emptyList(),
        voicePreferences: VoicePreferencesSnapshot? = null,
        cookingLogs: List<CookingLogEntity> = emptyList(),
        collections: List<RecipeCollectionEntity> = emptyList(),
        collectionMappings: List<RecipeCollectionItemEntity> = emptyList(),
        importedRecipes: List<ImportedRecipeEntity> = emptyList(),
        dietaryProfile: DietaryProfileEntity? = null,
        appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
        pantryAlertPreferences: PantryAlertPreferencesEntity? = null,
        pantryRescueLogs: List<PantryRescueLogEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "OpenKitchen")
        root.put("version", BACKUP_FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val recipesArr = JSONArray()
        savedRecipes.forEach { entity ->
            recipesArr.put(
                JSONObject().apply {
                    put("idMeal", entity.idMeal)
                    put("strMeal", entity.strMeal)
                    put("strCategory", entity.strCategory)
                    put("strArea", entity.strArea)
                    put("strMealThumb", entity.strMealThumb)
                    put("strInstructions", entity.strInstructions)
                    put("ingredientsCsv", entity.ingredientsCsv)
                    put("measuresCsv", entity.measuresCsv)
                    put("strYoutube", entity.strYoutube ?: JSONObject.NULL)
                    put("strSource", entity.strSource ?: JSONObject.NULL)
                    put("tagsCsv", entity.tagsCsv)
                    put("userNotes", entity.userNotes)
                    put("calories", entity.calories)
                    put("proteinG", entity.proteinG)
                    put("carbsG", entity.carbsG)
                    put("fatG", entity.fatG)
                    put("fiberG", entity.fiberG)
                    put("sodiumMg", entity.sodiumMg)
                    put("savedAt", entity.savedAt)
                    put("isCustom", entity.isCustom)
                    put("baseServings", entity.baseServings)
                    put("prepTimeMinutes", entity.prepTimeMinutes)
                    put("difficulty", entity.difficulty)
                }
            )
        }
        root.put("savedRecipes", recipesArr)

        val groceryArr = JSONArray()
        groceryItems.forEach { item ->
            groceryArr.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("normalizedKey", item.normalizedKey)
                    put("measureText", item.measureText)
                    put("aisle", item.aisle)
                    put("recipeId", item.recipeId ?: JSONObject.NULL)
                    put("recipeName", item.recipeName ?: JSONObject.NULL)
                    put("isChecked", item.isChecked)
                    put("addedAt", item.addedAt)
                }
            )
        }
        root.put("groceryItems", groceryArr)

        val mealPlanArr = JSONArray()
        mealPlanEntries.forEach { entry ->
            mealPlanArr.put(
                JSONObject().apply {
                    put("dateKey", entry.dateKey)
                    put("mealSlot", entry.mealSlot)
                    put("recipeId", entry.recipeId)
                    put("recipeName", entry.recipeName)
                    put("recipeThumbnailUrl", entry.recipeThumbnailUrl)
                    put("recipeCategory", entry.recipeCategory)
                    put("recipeArea", entry.recipeArea)
                    put("recipeInstructions", entry.recipeInstructions)
                    put("ingredientsCsv", entry.ingredientsCsv)
                    put("measuresCsv", entry.measuresCsv)
                    put("baseServings", entry.baseServings)
                    put("plannedServings", entry.plannedServings)
                    put("calories", entry.calories)
                    put("addedAt", entry.addedAt)
                }
            )
        }
        root.put("mealPlanEntries", mealPlanArr)

        val pantryArr = JSONArray()
        pantryItems.forEach { item ->
            pantryArr.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("normalizedKey", item.normalizedKey)
                    put("measureText", item.measureText)
                    put("aisle", item.aisle)
                    put("expiryDateKey", item.expiryDateKey ?: JSONObject.NULL)
                    put("isLowStock", item.isLowStock)
                    put("addedAt", item.addedAt)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        root.put("pantryItems", pantryArr)

        if (voicePreferences != null) {
            root.put(
                "voicePreferences",
                JSONObject().apply {
                    put("voiceCommandsEnabled", voicePreferences.voiceCommandsEnabled)
                    put("voiceContinuousMode", voicePreferences.voiceContinuousMode)
                    put("ttsAutoRead", voicePreferences.ttsAutoRead)
                    put("ttsSpeechRate", voicePreferences.ttsSpeechRate.toDouble())
                }
            )
        }

        val logsArr = JSONArray()
        cookingLogs.forEach { log ->
            logsArr.put(
                JSONObject().apply {
                    put("recipeId", log.recipeId)
                    put("recipeName", log.recipeName)
                    put("recipeThumbnailUrl", log.recipeThumbnailUrl)
                    put("recipeCategory", log.recipeCategory)
                    put("rating", log.rating)
                    put("notes", log.notes)
                    put("servingsMade", log.servingsMade)
                    put("cookedAt", log.cookedAt)
                }
            )
        }
        root.put("cookingLogs", logsArr)

        val mappingsByCollection = collectionMappings.groupBy { it.collectionId }
        val collectionsArr = JSONArray()
        collections.forEach { col ->
            val recipeIdsArr = JSONArray()
            mappingsByCollection[col.id].orEmpty().forEach { mapping ->
                recipeIdsArr.put(mapping.recipeId)
            }
            collectionsArr.put(
                JSONObject().apply {
                    put("name", col.name)
                    put("createdAt", col.createdAt)
                    put("recipeIds", recipeIdsArr)
                }
            )
        }
        root.put("recipeCollections", collectionsArr)

        val importsArr = JSONArray()
        importedRecipes.forEach { entry ->
            importsArr.put(
                JSONObject().apply {
                    put("recipeId", entry.recipeId)
                    put("recipeName", entry.recipeName)
                    put("sourceType", entry.sourceType)
                    put("sourceUrl", entry.sourceUrl ?: JSONObject.NULL)
                    put("sourceDomain", entry.sourceDomain)
                    put("rawExcerpt", entry.rawExcerpt)
                    put("importedAt", entry.importedAt)
                }
            )
        }
        root.put("importedRecipes", importsArr)

        if (dietaryProfile != null) {
            root.put(
                "dietaryProfile",
                JSONObject().apply {
                    put("activePreferencesCsv", dietaryProfile.activePreferencesCsv)
                    put("customAvoidKeywordsCsv", dietaryProfile.customAvoidKeywordsCsv)
                    put("updatedAt", dietaryProfile.updatedAt)
                }
            )
        }

        val swapsArr = JSONArray()
        appliedSwaps.forEach { swap ->
            swapsArr.put(
                JSONObject().apply {
                    put("recipeId", swap.recipeId)
                    put("ingredientKey", swap.ingredientKey)
                    put("originalName", swap.originalName)
                    put("replacementName", swap.replacementName)
                    put("ratioNote", swap.ratioNote)
                    put("createdAt", swap.createdAt)
                }
            )
        }
        root.put("appliedIngredientSwaps", swapsArr)

        if (pantryAlertPreferences != null) {
            root.put(
                "pantryAlertPreferences",
                JSONObject().apply {
                    put("warningWindowDays", pantryAlertPreferences.warningWindowDays)
                    put("alertsEnabled", pantryAlertPreferences.alertsEnabled)
                    put("preferDietaryCompatible", pantryAlertPreferences.preferDietaryCompatible)
                    put("dailyNotificationsEnabled", pantryAlertPreferences.dailyNotificationsEnabled)
                    put("lastNotifiedDateKey", pantryAlertPreferences.lastNotifiedDateKey ?: JSONObject.NULL)
                    put("updatedAt", pantryAlertPreferences.updatedAt)
                }
            )
        }

        val rescueArr = JSONArray()
        pantryRescueLogs.forEach { log ->
            rescueArr.put(
                JSONObject().apply {
                    put("itemName", log.itemName)
                    put("normalizedKey", log.normalizedKey)
                    put("aisle", log.aisle)
                    put("outcome", log.outcome)
                    put("recipeId", log.recipeId ?: JSONObject.NULL)
                    put("recipeName", log.recipeName ?: JSONObject.NULL)
                    put("daysUntilExpiryAtAction", log.daysUntilExpiryAtAction ?: JSONObject.NULL)
                    put("loggedAt", log.loggedAt)
                }
            )
        }
        root.put("pantryRescueLogs", rescueArr)

        return root.toString(2)
    }

    suspend fun importBackupJson(
        jsonString: String,
        recipeDao: RecipeDao,
        groceryDao: GroceryDao,
        mealPlanDao: MealPlanDao? = null,
        pantryDao: PantryDao? = null,
        onRestoreVoicePreferences: (suspend (VoicePreferencesSnapshot) -> Unit)? = null,
        cookingLogDao: CookingLogDao? = null,
        recipeCollectionDao: RecipeCollectionDao? = null,
        importedRecipeDao: ImportedRecipeDao? = null,
        dietaryDao: DietaryDao? = null,
        pantryRescueDao: PantryRescueDao? = null
    ): Result<BackupRestoreSummary> {
        return runCatching {
            val root = JSONObject(jsonString)
            val appName = root.optString("app", "")
            require(
                appName == "OpenKitchen" ||
                    root.has("savedRecipes") ||
                    root.has("groceryItems") ||
                    root.has("mealPlanEntries") ||
                    root.has("pantryItems") ||
                    root.has("voicePreferences") ||
                    root.has("cookingLogs") ||
                    root.has("recipeCollections") ||
                    root.has("importedRecipes") ||
                    root.has("dietaryProfile") ||
                    root.has("appliedIngredientSwaps") ||
                    root.has("pantryAlertPreferences") ||
                    root.has("pantryRescueLogs")
            ) {
                "Invalid backup format"
            }

            var recipesCount = 0
            val recipesArr = root.optJSONArray("savedRecipes")
            if (recipesArr != null) {
                for (i in 0 until recipesArr.length()) {
                    val obj = recipesArr.optJSONObject(i) ?: continue
                    val idMeal = obj.optString("idMeal", "").trim()
                    val strMeal = obj.optString("strMeal", "").trim()
                    if (idMeal.isBlank() || strMeal.isBlank()) continue
                    recipeDao.insertSavedRecipe(
                        SavedRecipeEntity(
                            idMeal = idMeal,
                            strMeal = strMeal,
                            strCategory = obj.optString("strCategory", ""),
                            strArea = obj.optString("strArea", ""),
                            strMealThumb = obj.optString("strMealThumb", ""),
                            strInstructions = obj.optString("strInstructions", ""),
                            ingredientsCsv = obj.optString("ingredientsCsv", ""),
                            measuresCsv = obj.optString("measuresCsv", ""),
                            strYoutube = obj.optString("strYoutube").takeIf { it.isNotBlank() && it != "null" },
                            strSource = obj.optString("strSource").takeIf { it.isNotBlank() && it != "null" },
                            tagsCsv = obj.optString("tagsCsv", ""),
                            userNotes = obj.optString("userNotes", ""),
                            calories = obj.optInt("calories", 0),
                            proteinG = obj.optInt("proteinG", 0),
                            carbsG = obj.optInt("carbsG", 0),
                            fatG = obj.optInt("fatG", 0),
                            fiberG = obj.optInt("fiberG", 0),
                            sodiumMg = obj.optInt("sodiumMg", 0),
                            savedAt = obj.optLong("savedAt", System.currentTimeMillis()),
                            isCustom = obj.optBoolean("isCustom", idMeal.startsWith("custom_")),
                            baseServings = obj.optInt("baseServings", 4).coerceAtLeast(1),
                            prepTimeMinutes = obj.optInt("prepTimeMinutes", 0).coerceAtLeast(0),
                            difficulty = obj.optString("difficulty", "")
                        )
                    )
                    recipesCount++
                }
            }

            var groceryCount = 0
            val existingItems = groceryDao.getAllItemsSnapshot()
            val existingKeys = existingItems.map { "${it.normalizedKey}|${it.isChecked}|${it.measureText}" }.toMutableSet()
            val groceryArr = root.optJSONArray("groceryItems")
            if (groceryArr != null) {
                val toInsert = mutableListOf<GroceryItemEntity>()
                for (i in 0 until groceryArr.length()) {
                    val obj = groceryArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val normKey = obj.optString("normalizedKey", "").ifBlank {
                        GroceryLogic.normalizeIngredientKey(name)
                    }
                    val measureText = obj.optString("measureText", "")
                    val isChecked = obj.optBoolean("isChecked", false)
                    val dedupeSig = "$normKey|$isChecked|$measureText"
                    if (dedupeSig in existingKeys) continue
                    existingKeys.add(dedupeSig)
                    toInsert.add(
                        GroceryItemEntity(
                            name = name,
                            normalizedKey = normKey,
                            measureText = measureText,
                            aisle = obj.optString("aisle", GroceryLogic.classifyAisle(name).name),
                            recipeId = obj.optString("recipeId").takeIf { it.isNotBlank() && it != "null" },
                            recipeName = obj.optString("recipeName").takeIf { it.isNotBlank() && it != "null" },
                            isChecked = isChecked,
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                    groceryCount++
                }
                if (toInsert.isNotEmpty()) {
                    groceryDao.insertItems(toInsert)
                }
            }

            var mealPlanCount = 0
            val mealPlanArr = root.optJSONArray("mealPlanEntries")
            if (mealPlanDao != null && mealPlanArr != null) {
                val existingPlans = mealPlanDao.getAllEntriesSnapshot()
                val existingPlanKeys = existingPlans
                    .map { "${it.dateKey}|${it.mealSlot}|${it.recipeId}|${it.plannedServings}" }
                    .toMutableSet()
                val toInsertPlans = mutableListOf<MealPlanEntity>()
                for (i in 0 until mealPlanArr.length()) {
                    val obj = mealPlanArr.optJSONObject(i) ?: continue
                    val dateKey = obj.optString("dateKey", "").trim()
                    val recipeId = obj.optString("recipeId", "").trim()
                    val recipeName = obj.optString("recipeName", "").trim()
                    if (dateKey.isBlank() || recipeId.isBlank() || recipeName.isBlank()) continue
                    val mealSlot = MealSlot.fromStoredName(obj.optString("mealSlot", "DINNER")).name
                    val plannedServings = obj.optInt("plannedServings", 4).coerceIn(1, 16)
                    val dedupeSig = "$dateKey|$mealSlot|$recipeId|$plannedServings"
                    if (dedupeSig in existingPlanKeys) continue
                    existingPlanKeys.add(dedupeSig)
                    toInsertPlans.add(
                        MealPlanEntity(
                            dateKey = dateKey,
                            mealSlot = mealSlot,
                            recipeId = recipeId,
                            recipeName = recipeName,
                            recipeThumbnailUrl = obj.optString("recipeThumbnailUrl", ""),
                            recipeCategory = obj.optString("recipeCategory", ""),
                            recipeArea = obj.optString("recipeArea", ""),
                            recipeInstructions = obj.optString("recipeInstructions", ""),
                            ingredientsCsv = obj.optString("ingredientsCsv", ""),
                            measuresCsv = obj.optString("measuresCsv", ""),
                            baseServings = obj.optInt("baseServings", 4).coerceAtLeast(1),
                            plannedServings = plannedServings,
                            calories = obj.optInt("calories", 0),
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                    mealPlanCount++
                }
                if (toInsertPlans.isNotEmpty()) {
                    mealPlanDao.insertEntries(toInsertPlans)
                }
            }

            var pantryCount = 0
            val pantryArr = root.optJSONArray("pantryItems")
            if (pantryDao != null && pantryArr != null) {
                val existingPantry = pantryDao.getAllItemsSnapshot()
                val existingPantryKeys = existingPantry.map { it.normalizedKey }.toMutableSet()
                val toInsertPantry = mutableListOf<PantryItemEntity>()
                for (i in 0 until pantryArr.length()) {
                    val obj = pantryArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val normKey = obj.optString("normalizedKey", "").ifBlank {
                        GroceryLogic.normalizeIngredientKey(name)
                    }
                    if (normKey in existingPantryKeys) continue
                    existingPantryKeys.add(normKey)
                    val expiryRaw = obj.optString("expiryDateKey", "")
                        .takeIf { it.isNotBlank() && it != "null" }
                    toInsertPantry.add(
                        PantryItemEntity(
                            name = name,
                            normalizedKey = normKey,
                            measureText = obj.optString("measureText", ""),
                            aisle = obj.optString("aisle", GroceryLogic.classifyAisle(name).name),
                            expiryDateKey = expiryRaw,
                            isLowStock = obj.optBoolean("isLowStock", false),
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    pantryCount++
                }
                if (toInsertPantry.isNotEmpty()) {
                    pantryDao.insertItems(toInsertPantry)
                }
            }

            var restoredVoicePrefs = false
            val voiceObj = root.optJSONObject("voicePreferences")
            if (voiceObj != null && onRestoreVoicePreferences != null) {
                val snapshot = VoicePreferencesSnapshot(
                    voiceCommandsEnabled = voiceObj.optBoolean("voiceCommandsEnabled", false),
                    voiceContinuousMode = voiceObj.optBoolean("voiceContinuousMode", true),
                    ttsAutoRead = voiceObj.optBoolean("ttsAutoRead", false),
                    ttsSpeechRate = voiceObj.optDouble("ttsSpeechRate", 1.0)
                        .toFloat()
                        .coerceIn(0.75f, 1.5f)
                )
                onRestoreVoicePreferences(snapshot)
                restoredVoicePrefs = true
            }

            var restoredLogsCount = 0
            val logsArr = root.optJSONArray("cookingLogs")
            if (cookingLogDao != null && logsArr != null) {
                val existingLogs = cookingLogDao.getAllLogsSnapshot()
                val existingLogSigs = existingLogs
                    .map { "${it.recipeId}|${it.cookedAt}|${it.rating}" }
                    .toMutableSet()
                val toInsertLogs = mutableListOf<CookingLogEntity>()
                for (i in 0 until logsArr.length()) {
                    val obj = logsArr.optJSONObject(i) ?: continue
                    val recipeId = obj.optString("recipeId", "").trim()
                    val recipeName = obj.optString("recipeName", "").trim()
                    if (recipeId.isBlank() || recipeName.isBlank()) continue
                    val cookedAt = obj.optLong("cookedAt", System.currentTimeMillis())
                    val rating = obj.optInt("rating", 0).coerceIn(0, 5)
                    val sig = "$recipeId|$cookedAt|$rating"
                    if (sig in existingLogSigs) continue
                    existingLogSigs.add(sig)
                    toInsertLogs.add(
                        CookingLogEntity(
                            recipeId = recipeId,
                            recipeName = recipeName,
                            recipeThumbnailUrl = obj.optString("recipeThumbnailUrl", ""),
                            recipeCategory = obj.optString("recipeCategory", ""),
                            rating = rating,
                            notes = obj.optString("notes", ""),
                            servingsMade = obj.optInt("servingsMade", 4).coerceIn(1, 16),
                            cookedAt = cookedAt
                        )
                    )
                    restoredLogsCount++
                }
                if (toInsertLogs.isNotEmpty()) {
                    cookingLogDao.insertLogs(toInsertLogs)
                }
            }

            var restoredCollectionsCount = 0
            val collectionsArr = root.optJSONArray("recipeCollections")
            if (recipeCollectionDao != null && collectionsArr != null) {
                val existingCols = recipeCollectionDao.getAllCollectionsSnapshot()
                val colIdByLowerName = existingCols.associate { it.name.lowercase() to it.id }.toMutableMap()
                val toInsertMappings = mutableListOf<RecipeCollectionItemEntity>()
                for (i in 0 until collectionsArr.length()) {
                    val obj = collectionsArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val lower = name.lowercase()
                    val colId = colIdByLowerName[lower] ?: run {
                        val createdId = recipeCollectionDao.insertCollection(
                            RecipeCollectionEntity(
                                name = name,
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                        colIdByLowerName[lower] = createdId
                        restoredCollectionsCount++
                        createdId
                    }
                    val recipeIdsArr = obj.optJSONArray("recipeIds")
                    if (recipeIdsArr != null) {
                        for (j in 0 until recipeIdsArr.length()) {
                            val rId = recipeIdsArr.optString(j, "").trim()
                            if (rId.isNotBlank()) {
                                toInsertMappings.add(
                                    RecipeCollectionItemEntity(
                                        collectionId = colId,
                                        recipeId = rId
                                    )
                                )
                            }
                        }
                    }
                }
                if (toInsertMappings.isNotEmpty()) {
                    recipeCollectionDao.addRecipesToCollections(toInsertMappings)
                }
            }

            var restoredImportsCount = 0
            val importsArr = root.optJSONArray("importedRecipes")
            if (importedRecipeDao != null && importsArr != null) {
                val existingImports = importedRecipeDao.getAllImportsSnapshot()
                val existingSigs = existingImports
                    .map { "${it.recipeId}|${it.sourceUrl.orEmpty()}|${it.importedAt}" }
                    .toMutableSet()
                val toInsertImports = mutableListOf<ImportedRecipeEntity>()
                for (i in 0 until importsArr.length()) {
                    val obj = importsArr.optJSONObject(i) ?: continue
                    val recipeId = obj.optString("recipeId", "").trim()
                    val recipeName = obj.optString("recipeName", "").trim()
                    if (recipeId.isBlank() || recipeName.isBlank()) continue
                    val sourceUrl = obj.optString("sourceUrl").takeIf { it.isNotBlank() && it != "null" }
                    val importedAt = obj.optLong("importedAt", System.currentTimeMillis())
                    val sig = "$recipeId|${sourceUrl.orEmpty()}|$importedAt"
                    if (sig in existingSigs) continue
                    existingSigs.add(sig)
                    toInsertImports.add(
                        ImportedRecipeEntity(
                            recipeId = recipeId,
                            recipeName = recipeName,
                            sourceType = obj.optString("sourceType", "TEXT"),
                            sourceUrl = sourceUrl,
                            sourceDomain = obj.optString("sourceDomain", ""),
                            rawExcerpt = obj.optString("rawExcerpt", ""),
                            importedAt = importedAt
                        )
                    )
                    restoredImportsCount++
                }
                if (toInsertImports.isNotEmpty()) {
                    importedRecipeDao.insertImports(toInsertImports)
                }
            }

            var restoredDietaryProfile = false
            val dietaryObj = root.optJSONObject("dietaryProfile")
            if (dietaryDao != null && dietaryObj != null) {
                dietaryDao.upsertProfile(
                    DietaryProfileEntity(
                        id = DietaryProfileEntity.SINGLETON_ID,
                        activePreferencesCsv = dietaryObj.optString("activePreferencesCsv", ""),
                        customAvoidKeywordsCsv = dietaryObj.optString("customAvoidKeywordsCsv", ""),
                        updatedAt = dietaryObj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                restoredDietaryProfile = true
            }

            var restoredSwapsCount = 0
            val swapsArr = root.optJSONArray("appliedIngredientSwaps")
            if (dietaryDao != null && swapsArr != null) {
                val existingSwaps = dietaryDao.getAllSwapsSnapshot()
                val existingSwapSigs = existingSwaps
                    .map { "${it.recipeId}|${it.ingredientKey}|${it.replacementName}" }
                    .toMutableSet()
                val toInsertSwaps = mutableListOf<AppliedIngredientSwapEntity>()
                for (i in 0 until swapsArr.length()) {
                    val obj = swapsArr.optJSONObject(i) ?: continue
                    val recipeId = obj.optString("recipeId", "").trim()
                    val ingredientKey = obj.optString("ingredientKey", "").trim()
                    val replacementName = obj.optString("replacementName", "").trim()
                    if (recipeId.isBlank() || ingredientKey.isBlank() || replacementName.isBlank()) continue
                    val sig = "$recipeId|$ingredientKey|$replacementName"
                    if (sig in existingSwapSigs) continue
                    existingSwapSigs.add(sig)
                    toInsertSwaps.add(
                        AppliedIngredientSwapEntity(
                            recipeId = recipeId,
                            ingredientKey = ingredientKey,
                            originalName = obj.optString("originalName", ingredientKey),
                            replacementName = replacementName,
                            ratioNote = obj.optString("ratioNote", "1:1"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    restoredSwapsCount++
                }
                if (toInsertSwaps.isNotEmpty()) {
                    dietaryDao.insertSwaps(toInsertSwaps)
                }
            }

            var restoredPantryAlertPrefs = false
            val alertObj = root.optJSONObject("pantryAlertPreferences")
            if (pantryRescueDao != null && alertObj != null) {
                val lastDate = alertObj.optString("lastNotifiedDateKey", "")
                    .takeIf { it.isNotBlank() && it != "null" }
                pantryRescueDao.upsertPreferences(
                    PantryAlertPreferencesEntity(
                        id = PantryAlertPreferencesEntity.SINGLETON_ID,
                        warningWindowDays = alertObj.optInt("warningWindowDays", PantryDateUtils.EXPIRING_SOON_DAYS).coerceIn(1, 14),
                        alertsEnabled = alertObj.optBoolean("alertsEnabled", true),
                        preferDietaryCompatible = alertObj.optBoolean("preferDietaryCompatible", true),
                        dailyNotificationsEnabled = alertObj.optBoolean("dailyNotificationsEnabled", false),
                        lastNotifiedDateKey = lastDate,
                        updatedAt = alertObj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                restoredPantryAlertPrefs = true
            }

            var restoredRescueLogsCount = 0
            val rescueArr = root.optJSONArray("pantryRescueLogs")
            if (pantryRescueDao != null && rescueArr != null) {
                val existingRescue = pantryRescueDao.getAllLogsSnapshot()
                val existingSigs = existingRescue
                    .map { "${it.normalizedKey}|${it.outcome}|${it.loggedAt}" }
                    .toMutableSet()
                val toInsertRescue = mutableListOf<PantryRescueLogEntity>()
                for (i in 0 until rescueArr.length()) {
                    val obj = rescueArr.optJSONObject(i) ?: continue
                    val itemName = obj.optString("itemName", "").trim()
                    if (itemName.isBlank()) continue
                    val normKey = obj.optString("normalizedKey", "").ifBlank {
                        GroceryLogic.normalizeIngredientKey(itemName)
                    }
                    val outcome = obj.optString("outcome", PantryRescueOutcome.RESCUED)
                        .takeIf { it == PantryRescueOutcome.RESCUED || it == PantryRescueOutcome.DISCARDED }
                        ?: PantryRescueOutcome.RESCUED
                    val loggedAt = obj.optLong("loggedAt", System.currentTimeMillis())
                    val sig = "$normKey|$outcome|$loggedAt"
                    if (sig in existingSigs) continue
                    existingSigs.add(sig)
                    val daysAtAction = if (obj.has("daysUntilExpiryAtAction") && !obj.isNull("daysUntilExpiryAtAction")) {
                        obj.optInt("daysUntilExpiryAtAction")
                    } else null
                    toInsertRescue.add(
                        PantryRescueLogEntity(
                            itemName = itemName,
                            normalizedKey = normKey,
                            aisle = obj.optString("aisle", GroceryLogic.classifyAisle(itemName).name),
                            outcome = outcome,
                            recipeId = obj.optString("recipeId").takeIf { it.isNotBlank() && it != "null" },
                            recipeName = obj.optString("recipeName").takeIf { it.isNotBlank() && it != "null" },
                            daysUntilExpiryAtAction = daysAtAction,
                            loggedAt = loggedAt
                        )
                    )
                    restoredRescueLogsCount++
                }
                if (toInsertRescue.isNotEmpty()) {
                    pantryRescueDao.insertLogs(toInsertRescue)
                }
            }

            BackupRestoreSummary(
                restoredRecipes = recipesCount,
                restoredGroceryItems = groceryCount,
                restoredMealPlans = mealPlanCount,
                restoredPantryItems = pantryCount,
                restoredVoicePreferences = restoredVoicePrefs,
                restoredCookingLogs = restoredLogsCount,
                restoredCollections = restoredCollectionsCount,
                restoredImports = restoredImportsCount,
                restoredDietaryProfile = restoredDietaryProfile,
                restoredIngredientSwaps = restoredSwapsCount,
                restoredPantryAlertPreferences = restoredPantryAlertPrefs,
                restoredPantryRescueLogs = restoredRescueLogsCount
            )
        }
    }
}
