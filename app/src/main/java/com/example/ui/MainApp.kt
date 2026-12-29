package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CookingJournalStats
import com.example.data.local.CookingLogEntity
import com.example.data.local.GroceryItemEntity
import com.example.data.local.MealPlanEntity
import com.example.data.local.PantryItemEntity
import com.example.data.local.RecipeCollectionEntity
import com.example.data.local.RecipeCollectionItemEntity
import com.example.data.model.Recipe
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryRescueLogEntity
import com.example.data.model.PantryRescueEngine
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.ChefAssistantSheet
import com.example.ui.components.DietaryProfileSheet
import com.example.ui.components.PantryAlertSettingsSheet
import com.example.ui.components.RecipeImportSheet
import com.example.ui.components.tvFocusable
import com.example.ui.screens.CookModeScreen
import com.example.ui.screens.CookbookScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.GroceryListScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.screens.RecipeEditorScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.viewmodel.ChefAssistantTab
import com.example.ui.viewmodel.RecipeUiState
import com.example.ui.viewmodel.RecipeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppDestination {
    DISCOVER,
    SEARCH,
    GROCERY,
    COOKBOOK
}

private enum class AppScreenState {
    MAIN_TABS,
    RECIPE_DETAIL,
    RECIPE_EDITOR,
    COOK_MODE
}

@Composable
fun MainApp(viewModel: RecipeViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedRecipes by viewModel.savedRecipes.collectAsStateWithLifecycle()
    val groceryItems by viewModel.groceryItems.collectAsStateWithLifecycle()
    val pantryItems by viewModel.pantryItems.collectAsStateWithLifecycle()
    val mealPlanEntries by viewModel.mealPlanEntries.collectAsStateWithLifecycle()
    val cookingLogs by viewModel.cookingLogs.collectAsStateWithLifecycle()
    val recipeCollections by viewModel.recipeCollections.collectAsStateWithLifecycle()
    val collectionMappings by viewModel.collectionMappings.collectAsStateWithLifecycle()
    val importHistory by viewModel.importHistory.collectAsStateWithLifecycle()
    val dietaryProfile by viewModel.dietaryProfile.collectAsStateWithLifecycle()
    val appliedIngredientSwaps by viewModel.appliedIngredientSwaps.collectAsStateWithLifecycle()
    val pantryAlertPreferences by viewModel.pantryAlertPreferences.collectAsStateWithLifecycle()
    val pantryRescueLogs by viewModel.pantryRescueLogs.collectAsStateWithLifecycle()
    val journalStats = remember(cookingLogs) { CookingJournalStats.compute(cookingLogs) }

    LaunchedEffect(pantryItems, pantryAlertPreferences.alertsEnabled, pantryAlertPreferences.dailyNotificationsEnabled, pantryAlertPreferences.warningWindowDays) {
        viewModel.maybeSendExpiryNotification()
    }
    val savedRecipeIds = remember(savedRecipes) { savedRecipes.map { it.id }.toSet() }
    val uncheckedGroceryCount = remember(groceryItems) { groceryItems.count { !it.isChecked } }
    val uncheckedGroceryKeys = remember(groceryItems) {
        groceryItems.asSequence().filter { !it.isChecked }.map { it.normalizedKey }.toSet()
    }
    val pantryNormalizedKeys = remember(pantryItems) {
        pantryItems.asSequence().map { it.normalizedKey }.toSet()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { snackbarMessage ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = snackbarMessage.resolve(context),
                duration = SnackbarDuration.Short
            )
        }
    }

    // Zero-permission Android SAF launchers for optional local JSON backup & restore
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val json = viewModel.exportLocalBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("OutputStream unavailable")
                }.isSuccess
            }
            viewModel.notifyBackupExportResult(success)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val json = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    }
                }.getOrNull()
            }
            if (json.isNullOrBlank()) {
                viewModel.importLocalBackupJson("")
            } else {
                viewModel.importLocalBackupJson(json)
            }
        }
    }

    val launchExportBackup: () -> Unit = {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        exportBackupLauncher.launch("openkitchen-backup-$stamp.json")
    }
    val launchImportBackup: () -> Unit = {
        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    var currentDestination by remember { mutableStateOf(AppDestination.DISCOVER) }
    var isInCookMode by remember { mutableStateOf(false) }

    LaunchedEffect(state.activeRecipe) {
        if (state.activeRecipe == null) {
            isInCookMode = false
        }
    }

    // Back handling: RecipeEditor handles its own back; otherwise CookMode -> Detail -> Secondary Tab -> Discover
    BackHandler(enabled = !state.isRecipeEditorOpen && (isInCookMode || state.activeRecipe != null)) {
        if (isInCookMode) {
            isInCookMode = false
        } else if (state.activeRecipe != null) {
            viewModel.clearActiveRecipe()
        }
    }
    BackHandler(enabled = !state.isRecipeEditorOpen && !isInCookMode && state.activeRecipe == null && currentDestination != AppDestination.DISCOVER) {
        currentDestination = AppDestination.DISCOVER
    }

    val screenState = when {
        state.isRecipeEditorOpen -> AppScreenState.RECIPE_EDITOR
        isInCookMode && state.activeRecipe != null -> AppScreenState.COOK_MODE
        state.activeRecipe != null -> AppScreenState.RECIPE_DETAIL
        else -> AppScreenState.MAIN_TABS
    }

    AnimatedContent(
        targetState = screenState,
        transitionSpec = {
            when {
                targetState == AppScreenState.COOK_MODE || targetState == AppScreenState.RECIPE_EDITOR -> {
                    (slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(300)))
                        .togetherWith(fadeOut(tween(220)))
                }
                initialState == AppScreenState.COOK_MODE || initialState == AppScreenState.RECIPE_EDITOR -> {
                    fadeIn(tween(240))
                        .togetherWith(
                            slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(260))
                        )
                }
                targetState == AppScreenState.RECIPE_DETAIL -> {
                    (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(260)))
                        .togetherWith(fadeOut(tween(180)))
                }
                else -> {
                    fadeIn(tween(240))
                        .togetherWith(
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(220))
                        )
                }
            }
        },
        label = "mainScreenTransition"
    ) { activeScreen ->
        when (activeScreen) {
            AppScreenState.RECIPE_EDITOR -> {
                RecipeEditorScreen(
                    existingRecipe = state.editingRecipe,
                    isCustomizingCopy = state.isCustomizingCopy,
                    onSave = { saved ->
                        viewModel.saveCustomRecipe(saved, openAfterSave = true)
                    },
                    onDelete = { toDelete ->
                        viewModel.deleteCustomRecipe(toDelete)
                    },
                    onClose = { viewModel.closeRecipeEditor() },
                    onPhotoImportFailed = { viewModel.notifyPhotoImportFailed() },
                    onOpenImportSheet = {
                        viewModel.closeRecipeEditor()
                        viewModel.openImportRecipeSheet(addToGroceryDefault = false)
                    }
                )
            }
            AppScreenState.COOK_MODE -> {
                val recipe = state.activeRecipe
                if (recipe != null) {
                    val checkedIndices = state.checkedIngredientsByRecipe[recipe.id].orEmpty()
                    CookModeScreen(
                        recipe = recipe,
                        currentStepIndex = state.activeCookStepIndex,
                        keepScreenOn = state.keepScreenOn,
                        servingMultiplier = state.activeServings.toFloat() / recipe.baseServings.coerceAtLeast(1).toFloat(),
                        measurementSystem = state.measurementSystem,
                        ttsAutoRead = state.ttsAutoRead,
                        ttsSpeechRate = state.ttsSpeechRate,
                        voiceCommandsEnabled = state.voiceCommandsEnabled,
                        voiceContinuousMode = state.voiceContinuousMode,
                        checkedIngredientIndices = checkedIndices,
                        pantryNormalizedKeys = pantryNormalizedKeys,
                        onToggleIngredientChecked = { idx -> viewModel.toggleIngredientChecked(recipe.id, idx) },
                        onAddMissingToGrocery = {
                            viewModel.addRecipeIngredientsToGrocery(
                                recipe = recipe,
                                servings = state.activeServings,
                                onlyUnchecked = true
                            )
                        },
                        onMeasurementSystemChange = { viewModel.setMeasurementSystem(it) },
                        onTtsAutoReadChange = { viewModel.setTtsAutoRead(it) },
                        onTtsSpeechRateChange = { viewModel.setTtsSpeechRate(it) },
                        onVoiceCommandsEnabledChange = { viewModel.setVoiceCommandsEnabled(it) },
                        onVoiceContinuousModeChange = { viewModel.setVoiceContinuousMode(it) },
                        onStepChange = { viewModel.setCookStep(it) },
                        onNextStep = { viewModel.nextCookStep() },
                        onPrevStep = { viewModel.prevCookStep() },
                        onToggleKeepScreenOn = { viewModel.toggleKeepScreenOn() },
                        onExitCookMode = { isInCookMode = false },
                        onOpenChefAssistant = { viewModel.openChefAssistant(ChefAssistantTab.ASK) },
                        onLogCook = { rating, notes ->
                            viewModel.logRecipeCook(
                                recipe = recipe,
                                rating = rating,
                                notes = notes,
                                servingsMade = state.activeServings
                            )
                        },
                        dietaryProfile = dietaryProfile,
                        appliedSwaps = remember(appliedIngredientSwaps, recipe.id) {
                            appliedIngredientSwaps.filter { it.recipeId == recipe.id }
                        },
                        onApplySwap = { origName, swap ->
                            viewModel.applyIngredientSwap(recipe.id, origName, swap)
                        },
                        onRevertSwap = { origName ->
                            viewModel.revertIngredientSwap(recipe.id, origName)
                        },
                        timerManager = viewModel.cookTimerManager
                    )
                }
            }
            AppScreenState.RECIPE_DETAIL -> {
                val recipe = state.activeRecipe
                if (recipe != null) {
                    val checkedIndices = state.checkedIngredientsByRecipe[recipe.id].orEmpty()
                    RecipeDetailScreen(
                        recipe = recipe,
                        currentServings = state.activeServings,
                        measurementSystem = state.measurementSystem,
                        isBookmarked = savedRecipeIds.contains(recipe.id),
                        userNotesDraft = state.userNotesDraft,
                        checkedIngredientIndices = checkedIndices,
                        groceryNormalizedKeys = uncheckedGroceryKeys,
                        pantryNormalizedKeys = pantryNormalizedKeys,
                        onToggleIngredientChecked = { idx -> viewModel.toggleIngredientChecked(recipe.id, idx) },
                        onAddIngredientsToGrocery = {
                            viewModel.addRecipeIngredientsToGrocery(
                                recipe = recipe,
                                servings = state.activeServings,
                                onlyUnchecked = true
                            )
                        },
                        onAddSingleIngredientToGrocery = { ingredient ->
                            viewModel.addSingleRecipeIngredientToGrocery(
                                recipe = recipe,
                                ingredient = ingredient,
                                servings = state.activeServings
                            )
                        },
                        onServingsChange = { viewModel.updateServings(it) },
                        onMeasurementSystemChange = { viewModel.setMeasurementSystem(it) },
                        onBookmarkToggle = { viewModel.toggleBookmark(recipe) },
                        onStartCooking = { isInCookMode = true },
                        onStartCookingAtStep = { stepIdx ->
                            viewModel.setCookStep(stepIdx)
                            isInCookMode = true
                        },
                        voiceCommandsEnabled = state.voiceCommandsEnabled,
                        onStartHandsFreeCook = {
                            viewModel.setVoiceCommandsEnabled(true)
                            isInCookMode = true
                        },
                        onNotesDraftChange = { viewModel.updateNotesDraft(it) },
                        onSaveNotes = { viewModel.saveNotes() },
                        onBack = { viewModel.clearActiveRecipe() },
                        onOpenChefAssistant = { viewModel.openChefAssistant(ChefAssistantTab.ASK) },
                        onScheduleMeal = { dateKey, slot, servings ->
                            viewModel.scheduleRecipeForMealPlan(
                                recipe = recipe,
                                dateKey = dateKey,
                                slot = slot,
                                servings = servings
                            )
                        },
                        onEditRecipe = { viewModel.openEditRecipeEditor(recipe) },
                        onDeleteCustomRecipe = if (recipe.isCustom) {
                            { viewModel.deleteCustomRecipe(recipe) }
                        } else null,
                        latestRating = journalStats.latestRatingByRecipe[recipe.id] ?: 0,
                        cookCount = journalStats.cookCountByRecipe[recipe.id] ?: 0,
                        collections = recipeCollections,
                        assignedCollectionIds = remember(collectionMappings, recipe.id) {
                            collectionMappings.asSequence()
                                .filter { it.recipeId == recipe.id }
                                .map { it.collectionId }
                                .toSet()
                        },
                        onLogCook = { rating, notes ->
                            viewModel.logRecipeCook(
                                recipe = recipe,
                                rating = rating,
                                notes = notes,
                                servingsMade = state.activeServings
                            )
                        },
                        onToggleCollection = { collectionId, currentlyAssigned ->
                            viewModel.toggleRecipeInCollection(collectionId, recipe, currentlyAssigned)
                        },
                        onCreateCollectionAndAssign = { name ->
                            if (!savedRecipeIds.contains(recipe.id)) {
                                viewModel.toggleBookmark(recipe)
                            }
                            viewModel.createRecipeCollection(name, autoAssignRecipeId = recipe.id)
                        },
                        dietaryProfile = dietaryProfile,
                        appliedSwaps = remember(appliedIngredientSwaps, recipe.id) {
                            appliedIngredientSwaps.filter { it.recipeId == recipe.id }
                        },
                        onOpenDietaryProfile = { viewModel.openDietaryProfileSheet() },
                        onApplySwap = { origName, swap ->
                            viewModel.applyIngredientSwap(recipe.id, origName, swap)
                        },
                        onRevertSwap = { origName ->
                            viewModel.revertIngredientSwap(recipe.id, origName)
                        },
                        snackbarHostState = snackbarHostState
                    )
                }
            }
            AppScreenState.MAIN_TABS -> {
                MainTabsContainer(
                    currentDestination = currentDestination,
                    onDestinationChange = { currentDestination = it },
                    state = state,
                    savedRecipes = savedRecipes,
                    savedRecipeIds = savedRecipeIds,
                    groceryItems = groceryItems,
                    pantryItems = pantryItems,
                    mealPlanEntries = mealPlanEntries,
                    cookingLogs = cookingLogs,
                    recipeCollections = recipeCollections,
                    collectionMappings = collectionMappings,
                    dietaryProfile = dietaryProfile,
                    appliedIngredientSwaps = appliedIngredientSwaps,
                    pantryAlertPreferences = pantryAlertPreferences,
                    pantryRescueLogs = pantryRescueLogs,
                    uncheckedGroceryCount = uncheckedGroceryCount,
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onExportBackupClick = launchExportBackup,
                    onImportBackupClick = launchImportBackup,
                    onStartCooking = {
                        viewModel.openRecipe(it)
                        isInCookMode = true
                    }
                )
            }
        }
    }

    if (state.isChefSheetOpen) {
        ChefAssistantSheet(
            activeTab = state.chefActiveTab,
            activeRecipe = state.activeRecipe,
            chefQuestion = state.chefQuestion,
            chefReply = state.chefReply,
            isChefLoading = state.isChefLoading,
            pantryQuery = state.pantryQuery,
            pantryResults = state.pantryResults,
            hasSearchedPantry = state.hasSearchedPantry,
            isPantrySearching = state.isPantrySearching,
            byokApiKey = state.byokApiKey,
            byokEnabled = state.byokEnabled,
            geminiModel = state.geminiModel,
            byokVerificationState = state.byokVerificationState,
            onDismiss = { viewModel.closeChefAssistant() },
            onSelectTab = { viewModel.setChefAssistantTab(it) },
            onQuestionChange = { viewModel.updateChefQuestion(it) },
            onAskQuestion = { viewModel.askChefQuestion(it) },
            onQuickTopicClick = { viewModel.askChefQuickTopic(it) },
            onPantryQueryChange = { viewModel.updatePantryQuery(it) },
            onSearchPantry = { viewModel.searchPantry(it) },
            onSelectPantryRecipe = { selectedRecipe ->
                viewModel.closeChefAssistant()
                isInCookMode = false
                viewModel.openRecipe(selectedRecipe)
            },
            onByokEnabledChange = { viewModel.setChefAiByokEnabled(it) },
            onModelChange = { viewModel.setGeminiModel(it) },
            onSaveByokKey = { viewModel.saveGeminiByokKey(it) },
            onVerifyByokKey = { viewModel.verifyGeminiByokKey(it) },
            onClearByokKey = { viewModel.clearGeminiByokKey() }
        )
    }

    if (state.isImportSheetOpen) {
        val importErrorMessage = state.importErrorRes?.let { resId ->
            val arg = state.importErrorArg
            if (arg != null) {
                stringResource(resId, arg)
            } else {
                stringResource(resId)
            }
        }
        RecipeImportSheet(
            isImporting = state.isImportingRecipe,
            errorMessage = importErrorMessage,
            previewDraft = state.pendingImportedDraft,
            importHistory = importHistory,
            addToGroceryDefault = state.importAddToGroceryDefault,
            onDismiss = { viewModel.closeImportRecipeSheet() },
            onFetchUrl = { viewModel.importRecipeFromUrl(it) },
            onParseText = { viewModel.importRecipeFromText(it) },
            onClearError = { viewModel.clearImportError() },
            onResetDraft = { viewModel.resetImportDraft() },
            onSaveDraft = { draft, addToGrocery ->
                viewModel.saveImportedRecipe(
                    draft = draft,
                    addIngredientsToGrocery = addToGrocery,
                    openAfterSave = true
                )
            },
            onEditDraft = { viewModel.editImportedDraftInEditor(it) },
            onOpenHistoryRecipe = { viewModel.openRecipeFromImportHistory(it) },
            onDeleteHistoryItem = { viewModel.deleteImportHistoryItem(it) }
        )
    }

    if (state.isDietarySheetOpen) {
        DietaryProfileSheet(
            currentProfile = dietaryProfile,
            onSave = { viewModel.saveDietaryProfile(it) },
            onDismiss = { viewModel.closeDietaryProfileSheet() }
        )
    }

    if (state.isPantryAlertSheetOpen) {
        val rescueStats = remember(pantryRescueLogs) {
            PantryRescueEngine.computeStats(pantryRescueLogs)
        }
        PantryAlertSettingsSheet(
            currentPrefs = pantryAlertPreferences,
            stats = rescueStats,
            recentLogs = pantryRescueLogs,
            onSave = { viewModel.savePantryAlertPreferences(it) },
            onDeleteLog = { viewModel.deletePantryRescueLog(it) },
            onClearLogs = { viewModel.clearPantryRescueLogs() },
            onDismiss = { viewModel.closePantryAlertSettings() }
        )
    }
}

@Composable
private fun CookbookNavIcon(
    selected: Boolean,
    savedCount: Int
) {
    BadgedBox(
        badge = {
            if (savedCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = if (savedCount > 99) "99+" else savedCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        Icon(
            imageVector = if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
            contentDescription = stringResource(R.string.nav_cookbook)
        )
    }
}

@Composable
private fun GroceryNavIcon(
    selected: Boolean,
    remainingCount: Int
) {
    BadgedBox(
        badge = {
            if (remainingCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = if (remainingCount > 99) "99+" else remainingCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        Icon(
            imageVector = if (selected) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
            contentDescription = stringResource(R.string.nav_grocery)
        )
    }
}

@Composable
private fun MainTabsContainer(
    currentDestination: AppDestination,
    onDestinationChange: (AppDestination) -> Unit,
    state: RecipeUiState,
    savedRecipes: List<Recipe>,
    savedRecipeIds: Set<String>,
    groceryItems: List<GroceryItemEntity>,
    pantryItems: List<PantryItemEntity>,
    mealPlanEntries: List<MealPlanEntity>,
    cookingLogs: List<CookingLogEntity>,
    recipeCollections: List<RecipeCollectionEntity>,
    collectionMappings: List<RecipeCollectionItemEntity>,
    dietaryProfile: UserDietaryProfile,
    appliedIngredientSwaps: List<AppliedIngredientSwapEntity>,
    pantryAlertPreferences: PantryAlertPreferencesEntity,
    pantryRescueLogs: List<PantryRescueLogEntity>,
    uncheckedGroceryCount: Int,
    viewModel: RecipeViewModel,
    snackbarHostState: SnackbarHostState,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onStartCooking: (Recipe) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            // TV / Large Tablet / Foldable Layout with Edge-to-Edge Safe Insets + Side Navigation Rail
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        header = {
                            Column(
                                modifier = Modifier.padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                            shape = CircleShape
                                        )
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_launcher_foreground_art),
                                        contentDescription = stringResource(R.string.kitchen_open_title),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.nav_rail_open_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRailItem(
                            selected = currentDestination == AppDestination.DISCOVER,
                            onClick = { onDestinationChange(AppDestination.DISCOVER) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.DISCOVER) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = stringResource(R.string.nav_home)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_home)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .tvFocusable(
                                    tag = "rail_nav_discover",
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.03f,
                                    focusedBorderWidth = 2.dp,
                                    unfocusedBorderWidth = 0.dp,
                                    onClick = { onDestinationChange(AppDestination.DISCOVER) }
                                )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        NavigationRailItem(
                            selected = currentDestination == AppDestination.SEARCH,
                            onClick = { onDestinationChange(AppDestination.SEARCH) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.SEARCH) Icons.Filled.Search else Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.nav_search)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_search)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .tvFocusable(
                                    tag = "rail_nav_search",
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.03f,
                                    focusedBorderWidth = 2.dp,
                                    unfocusedBorderWidth = 0.dp,
                                    onClick = { onDestinationChange(AppDestination.SEARCH) }
                                )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        NavigationRailItem(
                            selected = currentDestination == AppDestination.GROCERY,
                            onClick = { onDestinationChange(AppDestination.GROCERY) },
                            icon = {
                                GroceryNavIcon(
                                    selected = currentDestination == AppDestination.GROCERY,
                                    remainingCount = uncheckedGroceryCount
                                )
                            },
                            label = { Text(stringResource(R.string.nav_grocery)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .tvFocusable(
                                    tag = "rail_nav_grocery",
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.03f,
                                    focusedBorderWidth = 2.dp,
                                    unfocusedBorderWidth = 0.dp,
                                    onClick = { onDestinationChange(AppDestination.GROCERY) }
                                )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        NavigationRailItem(
                            selected = currentDestination == AppDestination.COOKBOOK,
                            onClick = { onDestinationChange(AppDestination.COOKBOOK) },
                            icon = {
                                CookbookNavIcon(
                                    selected = currentDestination == AppDestination.COOKBOOK,
                                    savedCount = savedRecipes.size
                                )
                            },
                            label = { Text(stringResource(R.string.nav_cookbook)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .tvFocusable(
                                    tag = "rail_nav_cookbook",
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.03f,
                                    focusedBorderWidth = 2.dp,
                                    unfocusedBorderWidth = 0.dp,
                                    onClick = { onDestinationChange(AppDestination.COOKBOOK) }
                                )
                        )
                    }

                    // Subtle vertical divider separating TV rail and main canvas
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    )

                    // Main screen area with animated crossfade
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        AnimatedDestinationContent(
                            destination = currentDestination,
                            state = state,
                            savedRecipes = savedRecipes,
                            savedRecipeIds = savedRecipeIds,
                            groceryItems = groceryItems,
                            pantryItems = pantryItems,
                            mealPlanEntries = mealPlanEntries,
                            cookingLogs = cookingLogs,
                            recipeCollections = recipeCollections,
                            collectionMappings = collectionMappings,
                            dietaryProfile = dietaryProfile,
                            appliedIngredientSwaps = appliedIngredientSwaps,
                            pantryAlertPreferences = pantryAlertPreferences,
                            pantryRescueLogs = pantryRescueLogs,
                            viewModel = viewModel,
                            onDestinationChange = onDestinationChange,
                            onExportBackupClick = onExportBackupClick,
                            onImportBackupClick = onImportBackupClick,
                            onStartCooking = onStartCooking
                        )
                    }
                }
            }
        } else {
            // Mobile Layout with Bottom Navigation Bar + SnackbarHost
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        tonalElevation = 0.dp,
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        NavigationBarItem(
                            selected = currentDestination == AppDestination.DISCOVER,
                            onClick = { onDestinationChange(AppDestination.DISCOVER) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.DISCOVER) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = stringResource(R.string.nav_home)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_home),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_discover")
                        )

                        NavigationBarItem(
                            selected = currentDestination == AppDestination.SEARCH,
                            onClick = { onDestinationChange(AppDestination.SEARCH) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.SEARCH) Icons.Filled.Search else Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.nav_search)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_search),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_search")
                        )

                        NavigationBarItem(
                            selected = currentDestination == AppDestination.GROCERY,
                            onClick = { onDestinationChange(AppDestination.GROCERY) },
                            icon = {
                                GroceryNavIcon(
                                    selected = currentDestination == AppDestination.GROCERY,
                                    remainingCount = uncheckedGroceryCount
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_grocery),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_grocery")
                        )

                        NavigationBarItem(
                            selected = currentDestination == AppDestination.COOKBOOK,
                            onClick = { onDestinationChange(AppDestination.COOKBOOK) },
                            icon = {
                                CookbookNavIcon(
                                    selected = currentDestination == AppDestination.COOKBOOK,
                                    savedCount = savedRecipes.size
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_cookbook),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_cookbook")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedDestinationContent(
                        destination = currentDestination,
                        state = state,
                        savedRecipes = savedRecipes,
                        savedRecipeIds = savedRecipeIds,
                        groceryItems = groceryItems,
                        pantryItems = pantryItems,
                        mealPlanEntries = mealPlanEntries,
                        cookingLogs = cookingLogs,
                        recipeCollections = recipeCollections,
                        collectionMappings = collectionMappings,
                        dietaryProfile = dietaryProfile,
                        appliedIngredientSwaps = appliedIngredientSwaps,
                        pantryAlertPreferences = pantryAlertPreferences,
                        pantryRescueLogs = pantryRescueLogs,
                        viewModel = viewModel,
                        onDestinationChange = onDestinationChange,
                        onExportBackupClick = onExportBackupClick,
                        onImportBackupClick = onImportBackupClick,
                        onStartCooking = onStartCooking
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedDestinationContent(
    destination: AppDestination,
    state: RecipeUiState,
    savedRecipes: List<Recipe>,
    savedRecipeIds: Set<String>,
    groceryItems: List<GroceryItemEntity>,
    pantryItems: List<PantryItemEntity>,
    mealPlanEntries: List<MealPlanEntity>,
    cookingLogs: List<CookingLogEntity>,
    recipeCollections: List<RecipeCollectionEntity>,
    collectionMappings: List<RecipeCollectionItemEntity>,
    dietaryProfile: UserDietaryProfile,
    appliedIngredientSwaps: List<AppliedIngredientSwapEntity>,
    pantryAlertPreferences: PantryAlertPreferencesEntity,
    pantryRescueLogs: List<PantryRescueLogEntity>,
    viewModel: RecipeViewModel,
    onDestinationChange: (AppDestination) -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onStartCooking: (Recipe) -> Unit
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            (fadeIn(animationSpec = tween(240)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(240))) togetherWith
                fadeOut(animationSpec = tween(150))
        },
        label = "destinationTransition"
    ) { dest ->
        when (dest) {
            AppDestination.DISCOVER -> {
                DiscoverScreen(
                    state = state,
                    savedRecipeIds = savedRecipeIds,
                    onRecipeClick = { viewModel.openRecipe(it) },
                    onStartCooking = onStartCooking,
                    onCategorySelect = { viewModel.selectCategory(it) },
                    onOpenFilterScreen = {
                        viewModel.openSearchWithCategory(state.selectedCategory)
                        onDestinationChange(AppDestination.SEARCH)
                    },
                    onBookmarkToggle = { viewModel.toggleBookmark(it) },
                    onSurpriseMe = { viewModel.loadRandomRecipe() },
                    onRefresh = { viewModel.refreshDiscover() },
                    onOpenCookbook = { onDestinationChange(AppDestination.COOKBOOK) },
                    onSearchClick = { onDestinationChange(AppDestination.SEARCH) },
                    onOpenChefAssistant = { viewModel.openChefAssistant(ChefAssistantTab.ASK) },
                    onOpenPantryMatch = { viewModel.openChefAssistant(ChefAssistantTab.PANTRY) },
                    pantryItems = pantryItems,
                    pantryAlertPreferences = pantryAlertPreferences,
                    savedRecipesForRescue = savedRecipes,
                    dietaryProfile = dietaryProfile,
                    appliedSwaps = appliedIngredientSwaps,
                    onOpenPantryExpiring = {
                        viewModel.openPantryExpiringView()
                        onDestinationChange(AppDestination.GROCERY)
                    }
                )
            }
            AppDestination.SEARCH -> {
                SearchScreen(
                    searchQuery = state.searchQuery,
                    selectedCategory = state.searchFilterCategory,
                    selectedMaxTime = state.filterMaxPrepMinutes,
                    selectedDiet = state.filterDiet,
                    isFilterExpanded = state.searchFilterExpanded,
                    searchResults = state.searchResults,
                    isSearching = state.isSearching,
                    savedIds = savedRecipeIds,
                    onQueryChange = { viewModel.onSearchQueryChanged(it) },
                    onCategorySelected = { viewModel.setSearchFilterCategory(it) },
                    onMaxTimeSelected = { viewModel.setFilterMaxPrepMinutes(it) },
                    onDietSelected = { viewModel.setFilterDiet(it) },
                    onToggleFilterExpanded = { viewModel.toggleSearchFilterExpanded() },
                    onClearFilters = { viewModel.clearSearchFilters() },
                    onRecipeClick = { viewModel.openRecipe(it) },
                    onBookmarkToggle = { viewModel.toggleBookmark(it) }
                )
            }
            AppDestination.GROCERY -> {
                val candidateRecipesForPantry = remember(
                    savedRecipes,
                    state.featuredRecipes,
                    state.quickRecipes,
                    state.categoryRecipes
                ) {
                    (savedRecipes + state.featuredRecipes + state.quickRecipes + state.categoryRecipes)
                        .distinctBy { it.id }
                }
                GroceryListScreen(
                    items = groceryItems,
                    groupMode = state.groceryGroupMode,
                    measurementSystem = state.measurementSystem,
                    onGroupModeChange = { viewModel.setGroceryGroupMode(it) },
                    onMeasurementSystemChange = { viewModel.setMeasurementSystem(it) },
                    onAddQuickItem = { viewModel.addQuickGroceryItem(it) },
                    onToggleChecked = { viewModel.toggleGroceryItemChecked(it) },
                    onDeleteItem = { viewModel.deleteGroceryItem(it) },
                    onClearChecked = { viewModel.clearCheckedGroceryItems() },
                    onClearAll = { viewModel.clearAllGroceryItems() },
                    onExportBackupClick = onExportBackupClick,
                    onImportBackupClick = onImportBackupClick,
                    onExploreRecipes = { onDestinationChange(AppDestination.DISCOVER) },
                    onImportRecipeClick = { viewModel.openImportRecipeSheet(addToGroceryDefault = true) },
                    activeSection = state.grocerySection,
                    onSectionChange = { viewModel.setGrocerySection(it) },
                    pantryItems = pantryItems,
                    pantryFilter = state.pantryFilter,
                    candidateRecipesForPantry = candidateRecipesForPantry,
                    onPantryFilterChange = { viewModel.setPantryFilter(it) },
                    onAddQuickPantryItem = { viewModel.addQuickPantryItem(it) },
                    onTogglePantryLowStock = { viewModel.togglePantryLowStock(it) },
                    onUpdatePantryExpiry = { id, dateKey -> viewModel.updatePantryExpiry(id, dateKey) },
                    onRestockPantryItem = { viewModel.restockPantryItemToGrocery(it) },
                    onDeletePantryItem = { viewModel.deletePantryItem(it) },
                    onClearAllPantry = { viewModel.clearAllPantryItems() },
                    onMoveCheckedToPantry = { viewModel.moveCheckedGroceryToPantry() },
                    onOpenRecipeFromPantry = { viewModel.openRecipe(it) },
                    onOpenChefPantryMatch = { viewModel.openChefPantryFromInventory() },
                    pantryAlertPreferences = pantryAlertPreferences,
                    pantryRescueLogs = pantryRescueLogs,
                    dietaryProfile = dietaryProfile,
                    appliedSwaps = appliedIngredientSwaps,
                    onMarkPantryRescued = { viewModel.markPantryItemRescued(it) },
                    onDiscardPantryItem = { viewModel.discardPantryItem(it) },
                    onOpenPantryAlertSettings = { viewModel.openPantryAlertSettings() }
                )
            }
            AppDestination.COOKBOOK -> {
                val suggestedForPlanner = remember(state.featuredRecipes, state.quickRecipes, state.categoryRecipes) {
                    (state.featuredRecipes + state.quickRecipes + state.categoryRecipes).distinctBy { it.id }
                }
                CookbookScreen(
                    savedRecipes = savedRecipes,
                    onRecipeClick = { viewModel.openRecipe(it) },
                    onStartCooking = onStartCooking,
                    onRemoveRecipe = { viewModel.toggleBookmark(it) },
                    onExploreClick = { onDestinationChange(AppDestination.DISCOVER) },
                    onExportBackupClick = onExportBackupClick,
                    onImportBackupClick = onImportBackupClick,
                    onImportRecipeClick = { viewModel.openImportRecipeSheet(addToGroceryDefault = false) },
                    onOpenDietaryProfileClick = { viewModel.openDietaryProfileSheet() },
                    dietaryProfile = dietaryProfile,
                    appliedSwaps = appliedIngredientSwaps,
                    pantryItems = pantryItems,
                    pantryAlertPreferences = pantryAlertPreferences,
                    pantryRescueOnly = state.cookbookPantryRescueOnly,
                    onTogglePantryRescueOnly = { viewModel.setCookbookPantryRescueOnly(it) },
                    activeSection = state.cookbookSection,
                    onSectionChange = { viewModel.setCookbookSection(it) },
                    mealPlanEntries = mealPlanEntries,
                    plannerWeekOffset = state.plannerWeekOffset,
                    plannerSelectedDateKey = state.plannerSelectedDateKey,
                    suggestedRecipes = suggestedForPlanner,
                    onSelectPlannerDate = { viewModel.selectPlannerDate(it) },
                    onShiftPlannerWeek = { viewModel.shiftPlannerWeek(it) },
                    onJumpPlannerToToday = { viewModel.jumpPlannerToToday() },
                    onScheduleRecipe = { recipe, dateKey, slot, servings ->
                        viewModel.scheduleRecipeForMealPlan(recipe, dateKey, slot, servings)
                    },
                    onUpdatePlannedServings = { id, srv -> viewModel.updatePlannedMealServings(id, srv) },
                    onRemovePlannedMeal = { id -> viewModel.removePlannedMeal(id) },
                    onClearPlannedWeek = { start, end -> viewModel.clearPlannedMealsForWeek(start, end) },
                    onAddMealPlanToGrocery = { entries -> viewModel.addMealPlanEntriesToGrocery(entries) },
                    onCreateRecipeClick = { viewModel.openNewRecipeEditor() },
                    onEditRecipeClick = { viewModel.openEditRecipeEditor(it) },
                    cookingLogs = cookingLogs,
                    collections = recipeCollections,
                    collectionMappings = collectionMappings,
                    selectedCollectionId = state.selectedCollectionId,
                    onSelectCollection = { viewModel.selectCollection(it) },
                    onCreateCollection = { viewModel.createRecipeCollection(it) },
                    onDeleteCollection = { viewModel.deleteRecipeCollection(it) },
                    onOpenLogRecipe = { viewModel.openRecipeFromLog(it) },
                    onDeleteLog = { viewModel.deleteCookingLog(it) }
                )
            }
        }
    }
}
