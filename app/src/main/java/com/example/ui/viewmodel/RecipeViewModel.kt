package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.ChefAssistantReply
import com.example.data.ai.ChefQuickTopic
import com.example.data.local.AppDatabase
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.CookbookSection
import com.example.data.local.CookingLogEntity
import com.example.data.local.GroceryItemEntity
import com.example.data.local.GrocerySection
import com.example.data.local.ImportedRecipeEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.MealPlanDateUtils
import com.example.data.local.MealPlanEntity
import com.example.data.local.MealSlot
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryFilter
import com.example.data.local.PantryItemEntity
import com.example.data.local.PantryRescueLogEntity
import com.example.data.local.PantryRescueOutcome
import com.example.data.local.RecipeCollectionEntity
import com.example.data.local.RecipeCollectionItemEntity
import com.example.data.local.UnitPreferencesRepository
import com.example.data.model.CategoryDto
import com.example.data.model.GroceryGroupMode
import com.example.data.model.GroceryLogic
import com.example.data.model.ImportedRecipeDraft
import com.example.data.model.IngredientItem
import com.example.data.model.IngredientSwapOption
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.data.model.PantryRescueEngine
import com.example.data.model.Recipe
import com.example.data.model.RecipeImportParser
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.PantryExpiryNotifier
import com.example.data.remote.GeminiCallOutcome
import com.example.data.remote.GeminiFailureReason
import com.example.data.remote.RecipeImportError
import com.example.data.remote.RecipeImportResult
import com.example.data.remote.RecipeUrlImporter
import com.example.data.remote.SpoonacularApi
import com.example.data.remote.TheMealDbApi
import com.example.data.repository.ChefAssistantRepository
import com.example.data.repository.CookingJournalRepository
import com.example.data.repository.DietaryRepository
import com.example.data.repository.GroceryRepository
import com.example.data.repository.MealPlanRepository
import com.example.data.repository.PantryMatchResult
import com.example.data.repository.PantryRescueRepository
import com.example.data.repository.PantryRepository
import com.example.data.repository.RecipeImportRepository
import com.example.data.repository.RecipeRepository
import com.example.ui.components.CookTimerManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ChefAssistantTab {
    ASK,
    PANTRY,
    SETTINGS
}

sealed interface ByokVerificationState {
    data object Idle : ByokVerificationState
    data object Checking : ByokVerificationState
    data object Valid : ByokVerificationState
    data object Saved : ByokVerificationState
    data object Cleared : ByokVerificationState
    data class Failed(val reason: GeminiFailureReason) : ByokVerificationState
}

data class SnackbarMessage(
    val resId: Int,
    val formatArgs: List<Any> = emptyList()
) {
    fun resolve(context: Context): String {
        return if (formatArgs.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *formatArgs.toTypedArray())
        }
    }
}

data class RecipeUiState(
    val featuredRecipes: List<Recipe> = emptyList(),
    val quickRecipes: List<Recipe> = emptyList(),
    val healthyRecipes: List<Recipe> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val selectedCategory: String = "Breakfast",
    val categoryRecipes: List<Recipe> = emptyList(),
    val activeRecipe: Recipe? = null,
    val activeServings: Int = 4,
    val measurementSystem: MeasurementSystem = MeasurementSystem.defaultForLocale(),
    val ttsAutoRead: Boolean = false,
    val ttsSpeechRate: Float = 1.0f,
    val voiceCommandsEnabled: Boolean = false,
    val voiceContinuousMode: Boolean = true,
    val activeCookStepIndex: Int = 0,
    val keepScreenOn: Boolean = true,
    // Unified Search & Filter state
    val searchQuery: String = "",
    val searchFilterCategory: String? = null,
    val filterMaxPrepMinutes: Int? = null,
    val filterDiet: String? = null,
    val searchFilterExpanded: Boolean = false,
    val searchResults: List<Recipe> = emptyList(),
    val isSearching: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isCategoryLoading: Boolean = false,
    val isSurpriseLoading: Boolean = false,
    val hasLoadError: Boolean = false,
    val userNotesDraft: String = "",
    // Shared ingredient checkoffs across Recipe Detail & Cook Mode (recipeId -> checked ingredient indices)
    val checkedIngredientsByRecipe: Map<String, Set<Int>> = emptyMap(),
    // Smart Grocery List & Pantry Inventory state
    val groceryGroupMode: GroceryGroupMode = GroceryGroupMode.BY_AISLE,
    val grocerySection: GrocerySection = GrocerySection.SHOPPING_LIST,
    val pantryFilter: PantryFilter = PantryFilter.ALL,
    // Cookbook, Weekly Meal Planner & Collections state
    val cookbookSection: CookbookSection = CookbookSection.SAVED,
    val selectedCollectionId: Long? = null,
    val plannerWeekOffset: Int = 0,
    val plannerSelectedDateKey: String = MealPlanDateUtils.todayKey(),
    // Personal Recipe Creator & Editor state
    val isRecipeEditorOpen: Boolean = false,
    val editingRecipe: Recipe? = null,
    val isCustomizingCopy: Boolean = false,
    // Recipe Import (URL / Pasted Text) state
    val isImportSheetOpen: Boolean = false,
    val isImportingRecipe: Boolean = false,
    val importErrorRes: Int? = null,
    val importErrorArg: String? = null,
    val pendingImportedDraft: ImportedRecipeDraft? = null,
    val importAddToGroceryDefault: Boolean = false,
    // Dietary & Allergen Profile sheet state
    val isDietarySheetOpen: Boolean = false,
    // Smart Pantry Rescue & Expiry Alerts state
    val isPantryAlertSheetOpen: Boolean = false,
    val cookbookPantryRescueOnly: Boolean = false,
    // Smart Sous-Chef & Pantry Match (Free Tier + Optional BYOK)
    val isChefSheetOpen: Boolean = false,
    val chefActiveTab: ChefAssistantTab = ChefAssistantTab.ASK,
    val chefQuestion: String = "",
    val chefReply: ChefAssistantReply? = null,
    val isChefLoading: Boolean = false,
    val pantryQuery: String = "",
    val pantryResults: List<PantryMatchResult> = emptyList(),
    val hasSearchedPantry: Boolean = false,
    val isPantrySearching: Boolean = false,
    val byokApiKey: String = "",
    val byokEnabled: Boolean = true,
    val geminiModel: String = UnitPreferencesRepository.DEFAULT_GEMINI_MODEL,
    val byokVerificationState: ByokVerificationState = ByokVerificationState.Idle
) {
    val activeFilterCount: Int
        get() = (if (searchFilterCategory != null) 1 else 0) +
            (if (filterMaxPrepMinutes != null) 1 else 0) +
            (if (filterDiet != null) 1 else 0)

    val hasActiveSearchOrFilters: Boolean
        get() = searchQuery.isNotBlank() || activeFilterCount > 0
}

class RecipeViewModel(application: Application) : AndroidViewModel(application) {

    private val database: AppDatabase = AppDatabase.getInstance(application)
    private val repository: RecipeRepository
    private val groceryRepository: GroceryRepository
    private val pantryRepository: PantryRepository
    private val mealPlanRepository: MealPlanRepository
    private val cookingJournalRepository: CookingJournalRepository
    private val recipeImportRepository: RecipeImportRepository
    private val dietaryRepository: DietaryRepository
    private val pantryRescueRepository: PantryRescueRepository
    private val recipeUrlImporter: RecipeUrlImporter = RecipeUrlImporter()
    private val chefRepository: ChefAssistantRepository
    private val unitPreferences: UnitPreferencesRepository
    private val spoonacularApiKey: String = runCatching {
        val field = BuildConfig::class.java.getField("SPOONACULAR_API_KEY")
        field.get(null) as? String ?: ""
    }.getOrDefault("")

    private val _uiState = MutableStateFlow(RecipeUiState())
    val uiState: StateFlow<RecipeUiState> = _uiState.asStateFlow()

    val cookTimerManager = CookTimerManager(viewModelScope)

    private val _snackbarEvents = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarMessage> = _snackbarEvents.asSharedFlow()

    private var initialLoadJob: Job? = null
    private var categoryJob: Job? = null
    private var searchJob: Job? = null
    private var openRecipeJob: Job? = null
    private var surpriseJob: Job? = null
    private var chefJob: Job? = null
    private var pantryJob: Job? = null
    private var verifyKeyJob: Job? = null
    private var importJob: Job? = null
    private var pendingImportForEditor: ImportedRecipeDraft? = null

    init {
        val api = TheMealDbApi.create()
        val spoonApi = SpoonacularApi.create()
        repository = RecipeRepository(api, spoonApi, database.recipeDao(), database.favoriteDao())
        groceryRepository = GroceryRepository(database.groceryDao())
        pantryRepository = PantryRepository(database.pantryDao(), groceryRepository)
        mealPlanRepository = MealPlanRepository(database.mealPlanDao(), groceryRepository)
        cookingJournalRepository = CookingJournalRepository(database.cookingLogDao(), database.recipeCollectionDao())
        recipeImportRepository = RecipeImportRepository(database.importedRecipeDao())
        dietaryRepository = DietaryRepository(database.dietaryDao())
        pantryRescueRepository = PantryRescueRepository(database.pantryRescueDao())
        chefRepository = ChefAssistantRepository(api, database.recipeDao(), application)
        unitPreferences = UnitPreferencesRepository(application)
        viewModelScope.launch {
            unitPreferences.measurementSystemFlow.collect { savedSystem ->
                _uiState.update { it.copy(measurementSystem = savedSystem) }
            }
        }
        viewModelScope.launch {
            unitPreferences.ttsAutoReadFlow.collect { autoRead ->
                _uiState.update { it.copy(ttsAutoRead = autoRead) }
            }
        }
        viewModelScope.launch {
            unitPreferences.ttsSpeechRateFlow.collect { rate ->
                _uiState.update { it.copy(ttsSpeechRate = rate) }
            }
        }
        viewModelScope.launch {
            unitPreferences.voiceCommandsEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(voiceCommandsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            unitPreferences.voiceContinuousModeFlow.collect { continuous ->
                _uiState.update { it.copy(voiceContinuousMode = continuous) }
            }
        }
        viewModelScope.launch {
            unitPreferences.geminiApiKeyFlow.collect { key ->
                _uiState.update { it.copy(byokApiKey = key) }
            }
        }
        viewModelScope.launch {
            unitPreferences.chefAiByokEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(byokEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            unitPreferences.geminiModelFlow.collect { model ->
                _uiState.update { it.copy(geminiModel = model) }
            }
        }
        loadInitialData(forceRefresh = false)
    }

    val savedRecipes: StateFlow<List<Recipe>> = repository.savedRecipes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteRecipes: StateFlow<List<Recipe>> = repository.favoriteRecipes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val groceryItems: StateFlow<List<GroceryItemEntity>> = groceryRepository.groceryItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val pantryItems: StateFlow<List<PantryItemEntity>> = pantryRepository.pantryItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val mealPlanEntries: StateFlow<List<MealPlanEntity>> = mealPlanRepository.mealPlanEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val cookingLogs: StateFlow<List<CookingLogEntity>> = cookingJournalRepository.cookingLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val recipeCollections: StateFlow<List<RecipeCollectionEntity>> = cookingJournalRepository.collections
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val collectionMappings: StateFlow<List<RecipeCollectionItemEntity>> = cookingJournalRepository.collectionMappings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val importHistory: StateFlow<List<ImportedRecipeEntity>> = recipeImportRepository.importHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val dietaryProfile: StateFlow<UserDietaryProfile> = dietaryRepository.activeProfile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserDietaryProfile()
        )

    val appliedIngredientSwaps: StateFlow<List<AppliedIngredientSwapEntity>> = dietaryRepository.allSwaps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val pantryAlertPreferences: StateFlow<PantryAlertPreferencesEntity> = pantryRescueRepository.alertPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PantryAlertPreferencesEntity()
        )

    val pantryRescueLogs: StateFlow<List<PantryRescueLogEntity>> = pantryRescueRepository.rescueLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun loadInitialData(forceRefresh: Boolean = false) {
        initialLoadJob?.cancel()
        initialLoadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !forceRefresh && it.featuredRecipes.isEmpty(),
                    isRefreshing = forceRefresh,
                    hasLoadError = false
                )
            }
            val categories = repository.getCategories(forceRefresh = forceRefresh)
            val featured = repository.getFeaturedRecipes(forceRefresh = forceRefresh)

            val quick = featured.filter { it.prepTimeMinutes <= 25 }
            val healthy = featured.filter {
                it.category.equals("Vegetarian", true) ||
                    it.category.equals("Seafood", true) ||
                    it.category.equals("Vegan", true) ||
                    it.tags.any { tag -> tag.contains("Veg", true) || tag.contains("Healthy", true) }
            }

            _uiState.update {
                it.copy(
                    categories = categories,
                    featuredRecipes = featured,
                    quickRecipes = if (quick.isNotEmpty()) quick else featured.take(4),
                    healthyRecipes = if (healthy.isNotEmpty()) healthy else featured.takeLast(4),
                    isLoading = false,
                    isRefreshing = false,
                    hasLoadError = featured.isEmpty()
                )
            }

            val activeCat = _uiState.value.selectedCategory
            selectCategory(activeCat, forceRefresh = forceRefresh)
        }
    }

    fun refreshDiscover() {
        loadInitialData(forceRefresh = true)
    }

    fun selectCategory(category: String, forceRefresh: Boolean = false) {
        categoryJob?.cancel()
        categoryJob = viewModelScope.launch {
            _uiState.update { it.copy(selectedCategory = category, isCategoryLoading = true) }
            val recipes = repository.getCategoryFilteredRecipes(
                category = category,
                spoonacularApiKey = spoonacularApiKey,
                forceRefresh = forceRefresh
            )
            _uiState.update { it.copy(categoryRecipes = recipes, isCategoryLoading = false) }
        }
    }

    fun openRecipe(recipe: Recipe, startStepIndex: Int = 0) {
        openRecipeJob?.cancel()
        val clampedStep = startStepIndex.coerceIn(0, (recipe.steps.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                activeRecipe = recipe,
                activeServings = recipe.baseServings,
                activeCookStepIndex = clampedStep,
                userNotesDraft = recipe.userNotes.orEmpty()
            )
        }
        openRecipeJob = viewModelScope.launch {
            val fullRecipe = repository.getRecipeById(recipe.id, spoonacularApiKey) ?: return@launch
            _uiState.update { state ->
                if (state.activeRecipe?.id != recipe.id) return@update state
                val updatedStep = state.activeCookStepIndex.coerceIn(0, (fullRecipe.steps.size - 1).coerceAtLeast(0))
                state.copy(
                    activeRecipe = fullRecipe,
                    activeCookStepIndex = updatedStep,
                    userNotesDraft = if (state.userNotesDraft.isBlank()) fullRecipe.userNotes.orEmpty() else state.userNotesDraft
                )
            }
        }
    }

    fun clearActiveRecipe() {
        openRecipeJob?.cancel()
        _uiState.value.activeRecipe?.id?.let { cookTimerManager.clearForRecipe(it) }
        _uiState.update { it.copy(activeRecipe = null, activeCookStepIndex = 0) }
    }

    fun updateServings(newServings: Int) {
        if (newServings in 1..16) {
            _uiState.update { it.copy(activeServings = newServings) }
        }
    }

    fun setMeasurementSystem(system: MeasurementSystem) {
        if (_uiState.value.measurementSystem == system) return
        _uiState.update { it.copy(measurementSystem = system) }
        viewModelScope.launch {
            unitPreferences.setMeasurementSystem(system)
        }
    }

    fun toggleMeasurementSystem() {
        val next = if (_uiState.value.measurementSystem == MeasurementSystem.METRIC) {
            MeasurementSystem.IMPERIAL
        } else {
            MeasurementSystem.METRIC
        }
        setMeasurementSystem(next)
    }

    fun setTtsAutoRead(enabled: Boolean) {
        if (_uiState.value.ttsAutoRead == enabled) return
        _uiState.update { it.copy(ttsAutoRead = enabled) }
        viewModelScope.launch {
            unitPreferences.setTtsAutoRead(enabled)
        }
    }

    fun setTtsSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.5f)
        if (_uiState.value.ttsSpeechRate == clamped) return
        _uiState.update { it.copy(ttsSpeechRate = clamped) }
        viewModelScope.launch {
            unitPreferences.setTtsSpeechRate(clamped)
        }
    }

    fun setVoiceCommandsEnabled(enabled: Boolean) {
        if (_uiState.value.voiceCommandsEnabled == enabled) return
        _uiState.update { it.copy(voiceCommandsEnabled = enabled) }
        viewModelScope.launch {
            unitPreferences.setVoiceCommandsEnabled(enabled)
        }
    }

    fun setVoiceContinuousMode(enabled: Boolean) {
        if (_uiState.value.voiceContinuousMode == enabled) return
        _uiState.update { it.copy(voiceContinuousMode = enabled) }
        viewModelScope.launch {
            unitPreferences.setVoiceContinuousMode(enabled)
        }
    }

    fun setCookStep(index: Int) {
        val totalSteps = _uiState.value.activeRecipe?.steps?.size ?: 1
        if (index in 0 until totalSteps) {
            _uiState.update { it.copy(activeCookStepIndex = index) }
        }
    }

    fun nextCookStep() {
        val current = _uiState.value.activeCookStepIndex
        val total = _uiState.value.activeRecipe?.steps?.size ?: 1
        if (current < total - 1) {
            _uiState.update { it.copy(activeCookStepIndex = current + 1) }
        }
    }

    fun prevCookStep() {
        val current = _uiState.value.activeCookStepIndex
        if (current > 0) {
            _uiState.update { it.copy(activeCookStepIndex = current - 1) }
        }
    }

    fun toggleKeepScreenOn() {
        _uiState.update { it.copy(keepScreenOn = !it.keepScreenOn) }
    }

    fun toggleIngredientChecked(recipeId: String, ingredientIndex: Int) {
        _uiState.update { state ->
            val current = state.checkedIngredientsByRecipe[recipeId].orEmpty()
            val updated = if (ingredientIndex in current) current - ingredientIndex else current + ingredientIndex
            state.copy(
                checkedIngredientsByRecipe = state.checkedIngredientsByRecipe + (recipeId to updated)
            )
        }
    }

    fun toggleBookmark(recipe: Recipe) {
        viewModelScope.launch {
            val notes = if (_uiState.value.activeRecipe?.id == recipe.id) {
                _uiState.value.userNotesDraft
            } else {
                recipe.userNotes.orEmpty()
            }
            val nowSaved = repository.toggleSave(recipe, notes)
            _snackbarEvents.tryEmit(
                SnackbarMessage(if (nowSaved) R.string.snackbar_saved_cookbook else R.string.snackbar_removed_cookbook)
            )
        }
    }

    fun updateNotesDraft(notes: String) {
        _uiState.update { it.copy(userNotesDraft = notes) }
    }

    fun saveNotes() {
        val recipe = _uiState.value.activeRecipe ?: return
        val notes = _uiState.value.userNotesDraft.trim()
        viewModelScope.launch {
            repository.updateNotes(recipe, notes)
            _uiState.update {
                it.copy(
                    activeRecipe = recipe.copy(userNotes = notes.ifBlank { null }),
                    userNotesDraft = notes
                )
            }
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_notes_saved))
        }
    }

    // Unified Search + Filter Actions
    fun onSearchQueryChanged(query: String, immediate: Boolean = false) {
        _uiState.update { it.copy(searchQuery = query) }
        runUnifiedSearch(debounceMs = if (immediate || query.isBlank()) 0L else 280L)
    }

    fun setSearchFilterCategory(category: String?, expandFilters: Boolean? = null) {
        _uiState.update {
            it.copy(
                searchFilterCategory = category,
                searchFilterExpanded = expandFilters ?: it.searchFilterExpanded
            )
        }
        runUnifiedSearch(debounceMs = 0L)
    }

    fun setFilterMaxPrepMinutes(minutes: Int?) {
        _uiState.update { it.copy(filterMaxPrepMinutes = minutes) }
        runUnifiedSearch(debounceMs = 0L)
    }

    fun setFilterDiet(diet: String?) {
        _uiState.update { it.copy(filterDiet = diet) }
        runUnifiedSearch(debounceMs = 0L)
    }

    fun toggleSearchFilterExpanded() {
        _uiState.update { it.copy(searchFilterExpanded = !it.searchFilterExpanded) }
    }

    fun clearSearchFilters() {
        _uiState.update {
            it.copy(
                searchFilterCategory = null,
                filterMaxPrepMinutes = null,
                filterDiet = null
            )
        }
        runUnifiedSearch(debounceMs = 0L)
    }

    fun openSearchWithCategory(category: String) {
        _uiState.update {
            it.copy(
                searchFilterCategory = category,
                searchFilterExpanded = true
            )
        }
        runUnifiedSearch(debounceMs = 0L)
    }

    private fun runUnifiedSearch(debounceMs: Long) {
        searchJob?.cancel()
        val snapshot = _uiState.value
        val query = snapshot.searchQuery.trim()
        val category = snapshot.searchFilterCategory
        val maxPrep = snapshot.filterMaxPrepMinutes
        val diet = snapshot.filterDiet

        if (query.isBlank() && category == null && maxPrep == null && diet == null) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }

        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            if (debounceMs > 0L) {
                delay(debounceMs)
            }

            val results = when {
                category != null -> {
                    repository.getCategoryFilteredRecipes(
                        category = category,
                        maxReadyTime = maxPrep,
                        diet = diet,
                        query = query.ifBlank { null },
                        spoonacularApiKey = spoonacularApiKey
                    )
                }
                query.isNotBlank() -> {
                    val raw = repository.searchRecipes(query)
                    applyClientSubFilters(raw, maxPrep, diet)
                }
                else -> {
                    // Time or Diet selected without specific category
                    val seedCategory = when {
                        diet.equals("Vegan", ignoreCase = true) -> "Vegan"
                        diet.equals("Vegetarian", ignoreCase = true) -> "Vegetarian"
                        maxPrep != null -> "Quick Meals"
                        else -> "Breakfast"
                    }
                    repository.getCategoryFilteredRecipes(
                        category = seedCategory,
                        maxReadyTime = maxPrep,
                        diet = diet,
                        query = null,
                        spoonacularApiKey = spoonacularApiKey
                    )
                }
            }

            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    private fun applyClientSubFilters(
        recipes: List<Recipe>,
        maxPrep: Int?,
        diet: String?
    ): List<Recipe> {
        var filtered = recipes
        if (maxPrep != null) {
            filtered = filtered.filter { it.prepTimeMinutes <= maxPrep }
        }
        if (!diet.isNullOrBlank()) {
            filtered = filtered.filter { recipe ->
                when (diet.lowercase()) {
                    "vegan" -> recipe.category.equals("Vegan", true) ||
                        recipe.tags.any { it.contains("vegan", true) }
                    "vegetarian" -> recipe.category.equals("Vegetarian", true) ||
                        recipe.category.equals("Vegan", true) ||
                        recipe.tags.any { it.contains("veg", true) }
                    "gluten-free" -> recipe.tags.any { it.contains("gluten", true) } ||
                        recipe.ingredients.none {
                            it.name.contains("flour", true) ||
                                it.name.contains("pasta", true) ||
                                it.name.contains("bread", true) ||
                                it.name.contains("wheat", true)
                        }
                    else -> true
                }
            }
        }
        return filtered
    }

    fun loadRandomRecipe() {
        if (_uiState.value.isSurpriseLoading) return
        surpriseJob?.cancel()
        surpriseJob = viewModelScope.launch {
            _uiState.update { it.copy(isSurpriseLoading = true) }
            val random = repository.getRandomRecipe()
            _uiState.update { it.copy(isSurpriseLoading = false) }
            if (random != null) {
                openRecipe(random)
            } else {
                _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_surprise_error))
            }
        }
    }

    // Smart Grocery List Actions
    fun setGroceryGroupMode(mode: GroceryGroupMode) {
        _uiState.update { it.copy(groceryGroupMode = mode) }
    }

    fun addRecipeIngredientsToGrocery(
        recipe: Recipe,
        servings: Int = _uiState.value.activeServings,
        onlyUnchecked: Boolean = true
    ) {
        val checkedIndices = _uiState.value.checkedIngredientsByRecipe[recipe.id].orEmpty()
        val pantryKeys = if (onlyUnchecked) {
            pantryItems.value.map { it.normalizedKey }.toSet()
        } else {
            emptySet()
        }
        val recipeSwapsByKey = appliedIngredientSwaps.value
            .asSequence()
            .filter { it.recipeId == recipe.id }
            .associate { it.ingredientKey to it.replacementName }
        val resolvedIngredients = recipe.ingredients.map { ingredient ->
            val key = GroceryLogic.normalizeIngredientKey(ingredient.name)
            val replacement = recipeSwapsByKey[key]
            if (replacement != null) ingredient.copy(name = replacement) else ingredient
        }
        val ingredientsToAdd = if (onlyUnchecked && (checkedIndices.isNotEmpty() || pantryKeys.isNotEmpty())) {
            resolvedIngredients.filterIndexed { index, ingredient ->
                index !in checkedIndices &&
                    GroceryLogic.normalizeIngredientKey(ingredient.name) !in pantryKeys
            }
        } else {
            resolvedIngredients
        }
        if (ingredientsToAdd.isEmpty()) {
            if (onlyUnchecked && pantryKeys.isNotEmpty()) {
                _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_all_ingredients_in_pantry))
            }
            return
        }

        val multiplier = servings.toFloat() / recipe.baseServings.coerceAtLeast(1).toFloat()
        val system = _uiState.value.measurementSystem
        viewModelScope.launch {
            val count = groceryRepository.addRecipeIngredients(
                recipe = recipe,
                ingredients = ingredientsToAdd,
                servingMultiplier = multiplier,
                targetSystem = system
            )
            if (count > 0) {
                _snackbarEvents.tryEmit(
                    SnackbarMessage(R.string.snackbar_added_to_grocery, listOf(count))
                )
            }
        }
    }

    fun addSingleRecipeIngredientToGrocery(
        recipe: Recipe,
        ingredient: IngredientItem,
        servings: Int = _uiState.value.activeServings
    ) {
        val multiplier = servings.toFloat() / recipe.baseServings.coerceAtLeast(1).toFloat()
        val system = _uiState.value.measurementSystem
        val scaledMeasure = if (ingredient.measure.isBlank()) {
            ""
        } else {
            MeasurementUnitConverter.formatMeasure(ingredient.measure, multiplier, system)
        }
        viewModelScope.launch {
            val added = groceryRepository.addSingleIngredient(
                name = ingredient.name,
                measure = scaledMeasure,
                recipeId = recipe.id,
                recipeName = recipe.name,
                targetSystem = system
            )
            if (added) {
                _snackbarEvents.tryEmit(
                    SnackbarMessage(R.string.snackbar_added_single_grocery, listOf(ingredient.name))
                )
            }
        }
    }

    fun addQuickGroceryItem(rawInput: String) {
        val system = _uiState.value.measurementSystem
        viewModelScope.launch {
            groceryRepository.addQuickCustomItem(rawInput, system)
        }
    }

    fun toggleGroceryItemChecked(item: GroceryItemEntity) {
        viewModelScope.launch {
            groceryRepository.toggleChecked(item.id, item.isChecked)
        }
    }

    fun deleteGroceryItem(itemId: Long) {
        viewModelScope.launch {
            groceryRepository.deleteItem(itemId)
        }
    }

    fun clearCheckedGroceryItems() {
        viewModelScope.launch {
            groceryRepository.clearChecked()
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_grocery_cleared_checked))
        }
    }

    fun clearAllGroceryItems() {
        viewModelScope.launch {
            groceryRepository.clearAll()
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_grocery_cleared_all))
        }
    }

    // Smart Pantry Inventory Actions
    fun setGrocerySection(section: GrocerySection) {
        _uiState.update { it.copy(grocerySection = section) }
    }

    fun setPantryFilter(filter: PantryFilter) {
        _uiState.update { it.copy(pantryFilter = filter) }
    }

    fun addQuickPantryItem(rawInput: String, expiryDateKey: String? = null) {
        val system = _uiState.value.measurementSystem
        viewModelScope.launch {
            val added = pantryRepository.addQuickPantryItem(rawInput, system, expiryDateKey)
            if (added) {
                _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_pantry_item_added))
            }
        }
    }

    fun togglePantryLowStock(item: PantryItemEntity) {
        viewModelScope.launch {
            pantryRepository.toggleLowStock(item.id, item.isLowStock)
        }
    }

    fun updatePantryExpiry(itemId: Long, expiryDateKey: String?) {
        viewModelScope.launch {
            pantryRepository.setExpiryDate(itemId, expiryDateKey)
        }
    }

    fun deletePantryItem(itemId: Long) {
        viewModelScope.launch {
            pantryRepository.deleteItem(itemId)
        }
    }

    fun markPantryItemRescued(
        item: PantryItemEntity,
        recipeId: String? = null,
        recipeName: String? = null
    ) {
        viewModelScope.launch {
            pantryRescueRepository.logItemOutcome(
                item = item,
                outcome = PantryRescueOutcome.RESCUED,
                recipeId = recipeId,
                recipeName = recipeName
            )
            pantryRepository.deleteItem(item.id)
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_pantry_item_rescued, listOf(item.name))
            )
        }
    }

    fun discardPantryItem(item: PantryItemEntity) {
        viewModelScope.launch {
            pantryRescueRepository.logItemOutcome(
                item = item,
                outcome = PantryRescueOutcome.DISCARDED
            )
            pantryRepository.deleteItem(item.id)
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_pantry_item_discarded, listOf(item.name))
            )
        }
    }

    fun openPantryAlertSettings() {
        _uiState.update { it.copy(isPantryAlertSheetOpen = true) }
    }

    fun closePantryAlertSettings() {
        _uiState.update { it.copy(isPantryAlertSheetOpen = false) }
    }

    fun setCookbookPantryRescueOnly(enabled: Boolean) {
        _uiState.update { it.copy(cookbookPantryRescueOnly = enabled) }
    }

    fun savePantryAlertPreferences(prefs: PantryAlertPreferencesEntity) {
        viewModelScope.launch {
            pantryRescueRepository.savePreferences(prefs)
            _uiState.update { it.copy(isPantryAlertSheetOpen = false) }
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_pantry_alerts_saved))
            if (prefs.alertsEnabled && prefs.dailyNotificationsEnabled) {
                maybeSendExpiryNotification(forceCheck = true, prefsOverride = prefs)
            }
        }
    }

    fun deletePantryRescueLog(logId: Long) {
        viewModelScope.launch {
            pantryRescueRepository.deleteLog(logId)
        }
    }

    fun clearPantryRescueLogs() {
        viewModelScope.launch {
            pantryRescueRepository.clearAllLogs()
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_pantry_rescue_logs_cleared))
        }
    }

    fun maybeSendExpiryNotification(
        forceCheck: Boolean = false,
        prefsOverride: PantryAlertPreferencesEntity? = null
    ) {
        val prefs = prefsOverride ?: pantryAlertPreferences.value
        if (!prefs.alertsEnabled || !prefs.dailyNotificationsEnabled) return
        val today = PantryDateUtils.todayKey()
        if (!forceCheck && prefs.lastNotifiedDateKey == today) return
        val items = pantryItems.value
        if (items.isEmpty()) return
        val summary = PantryRescueEngine.summarizeHealth(items, prefs.warningWindowDays)
        if (!summary.hasUrgentAlerts) return
        val sent = PantryExpiryNotifier.maybeNotifyExpiring(getApplication(), summary)
        if (sent) {
            viewModelScope.launch {
                pantryRescueRepository.markNotifiedToday(today)
            }
        }
    }

    fun openPantryExpiringView() {
        _uiState.update {
            it.copy(
                grocerySection = GrocerySection.PANTRY,
                pantryFilter = PantryFilter.EXPIRING_SOON
            )
        }
    }

    fun clearAllPantryItems() {
        viewModelScope.launch {
            pantryRepository.clearAll()
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_pantry_cleared_all))
        }
    }

    fun moveCheckedGroceryToPantry() {
        val currentGrocery = groceryItems.value
        val system = _uiState.value.measurementSystem
        viewModelScope.launch {
            val moved = pantryRepository.moveCheckedGroceryToPantry(currentGrocery, system)
            if (moved > 0) {
                _snackbarEvents.tryEmit(
                    SnackbarMessage(R.string.snackbar_moved_to_pantry, listOf(moved))
                )
            }
        }
    }

    fun restockPantryItemToGrocery(item: PantryItemEntity) {
        val system = _uiState.value.measurementSystem
        viewModelScope.launch {
            val added = pantryRepository.restockToGrocery(item, system)
            if (added) {
                _snackbarEvents.tryEmit(
                    SnackbarMessage(R.string.snackbar_pantry_restocked, listOf(item.name))
                )
            }
        }
    }

    fun openChefPantryFromInventory() {
        val query = pantryItems.value
            .filter { !it.isLowStock }
            .ifEmpty { pantryItems.value }
            .take(8)
            .joinToString(", ") { it.name }
        _uiState.update {
            it.copy(
                isChefSheetOpen = true,
                chefActiveTab = ChefAssistantTab.PANTRY,
                pantryQuery = query,
                byokVerificationState = ByokVerificationState.Idle
            )
        }
        if (query.isNotBlank()) {
            searchPantry(query)
        }
    }

    // Weekly Meal Planner Actions
    fun setCookbookSection(section: CookbookSection) {
        _uiState.update { it.copy(cookbookSection = section) }
    }

    fun selectPlannerDate(dateKey: String) {
        _uiState.update { it.copy(plannerSelectedDateKey = dateKey) }
    }

    fun shiftPlannerWeek(delta: Int) {
        _uiState.update { state ->
            val newOffset = (state.plannerWeekOffset + delta).coerceIn(-4, 12)
            val weekDays = MealPlanDateUtils.getWeekDays(newOffset)
            val targetDate = weekDays.firstOrNull { it.isToday }?.dateKey ?: weekDays.first().dateKey
            state.copy(
                plannerWeekOffset = newOffset,
                plannerSelectedDateKey = targetDate
            )
        }
    }

    fun jumpPlannerToToday() {
        _uiState.update {
            it.copy(
                plannerWeekOffset = 0,
                plannerSelectedDateKey = MealPlanDateUtils.todayKey()
            )
        }
    }

    fun scheduleRecipeForMealPlan(
        recipe: Recipe,
        dateKey: String,
        slot: MealSlot,
        servings: Int = recipe.baseServings
    ) {
        viewModelScope.launch {
            // Hydrate full recipe details (ingredients/instructions) if the recipe came from a lightweight summary card
            val hydrated = if (recipe.ingredients.isEmpty()) {
                repository.getRecipeById(recipe.id, spoonacularApiKey) ?: recipe
            } else {
                recipe
            }
            mealPlanRepository.scheduleRecipe(
                recipe = hydrated,
                dateKey = dateKey,
                slot = slot,
                plannedServings = servings
            )
            val slotLabel = when (slot) {
                MealSlot.BREAKFAST -> getApplication<Application>().getString(R.string.meal_slot_breakfast)
                MealSlot.LUNCH -> getApplication<Application>().getString(R.string.meal_slot_lunch)
                MealSlot.DINNER -> getApplication<Application>().getString(R.string.meal_slot_dinner)
            }
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_meal_planned, listOf(hydrated.name, slotLabel))
            )
        }
    }

    fun updatePlannedMealServings(entryId: Long, servings: Int) {
        viewModelScope.launch {
            mealPlanRepository.updatePlannedServings(entryId, servings)
        }
    }

    fun removePlannedMeal(entryId: Long) {
        viewModelScope.launch {
            mealPlanRepository.removeEntry(entryId)
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_meal_removed))
        }
    }

    fun clearPlannedMealsForWeek(startDateKey: String, endDateKey: String) {
        viewModelScope.launch {
            mealPlanRepository.clearDateRange(startDateKey, endDateKey)
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_meal_plan_week_cleared))
        }
    }

    fun addMealPlanEntriesToGrocery(entries: List<MealPlanEntity>) {
        if (entries.isEmpty()) {
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_meal_plan_no_ingredients))
            return
        }
        val system = _uiState.value.measurementSystem
        val pantryKeys = pantryItems.value.map { it.normalizedKey }.toSet()
        viewModelScope.launch {
            val count = mealPlanRepository.addEntriesToGrocery(entries, system, pantryKeys)
            if (count > 0) {
                _snackbarEvents.tryEmit(
                    SnackbarMessage(R.string.snackbar_meal_plan_sent_grocery, listOf(count))
                )
            } else if (pantryKeys.isNotEmpty()) {
                _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_all_ingredients_in_pantry))
            } else {
                _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_meal_plan_no_ingredients))
            }
        }
    }

    // Personal Recipe Creator & Editor Actions
    fun openNewRecipeEditor() {
        pendingImportForEditor = null
        _uiState.update {
            it.copy(
                isRecipeEditorOpen = true,
                editingRecipe = null,
                isCustomizingCopy = false
            )
        }
    }

    fun openEditRecipeEditor(recipe: Recipe) {
        pendingImportForEditor = null
        val customizingCopy = !recipe.isCustom && !Recipe.isCustomId(recipe.id)
        _uiState.update {
            it.copy(
                isRecipeEditorOpen = true,
                editingRecipe = recipe,
                isCustomizingCopy = customizingCopy
            )
        }
    }

    fun closeRecipeEditor() {
        pendingImportForEditor = null
        _uiState.update {
            it.copy(
                isRecipeEditorOpen = false,
                editingRecipe = null,
                isCustomizingCopy = false
            )
        }
    }

    fun saveCustomRecipe(recipe: Recipe, openAfterSave: Boolean = true) {
        val snapshot = _uiState.value
        val previous = snapshot.editingRecipe
        val isExistingUpdate = previous != null && !snapshot.isCustomizingCopy && previous.id == recipe.id
        val normalized = recipe.copy(isCustom = true)
        val draftFromImport = pendingImportForEditor
        pendingImportForEditor = null

        viewModelScope.launch {
            repository.saveCustomRecipe(
                recipe = normalized,
                previousThumbnailUrl = if (isExistingUpdate) previous?.thumbnailUrl else null
            )
            if (draftFromImport != null && !isExistingUpdate) {
                recipeImportRepository.recordImport(
                    draft = draftFromImport,
                    savedRecipeId = normalized.id,
                    savedRecipeName = normalized.name
                )
            }
            _uiState.update { state ->
                val shouldActivate = openAfterSave || state.activeRecipe?.id == normalized.id
                state.copy(
                    isRecipeEditorOpen = false,
                    editingRecipe = null,
                    isCustomizingCopy = false,
                    cookbookSection = if (!openAfterSave) CookbookSection.SAVED else state.cookbookSection,
                    activeRecipe = if (shouldActivate) normalized else state.activeRecipe,
                    activeServings = if (shouldActivate) normalized.baseServings else state.activeServings,
                    userNotesDraft = if (shouldActivate) normalized.userNotes.orEmpty() else state.userNotesDraft,
                    activeCookStepIndex = if (shouldActivate) 0 else state.activeCookStepIndex
                )
            }
            _snackbarEvents.tryEmit(
                SnackbarMessage(
                    if (isExistingUpdate) R.string.snackbar_custom_recipe_updated else R.string.snackbar_custom_recipe_created,
                    listOf(normalized.name)
                )
            )
        }
    }

    fun deleteCustomRecipe(recipe: Recipe) {
        viewModelScope.launch {
            repository.deleteCustomRecipe(recipe)
            cookingJournalRepository.removeRecipeFromAllCollections(recipe.id)
            recipeImportRepository.deleteForRecipe(recipe.id)
            dietaryRepository.deleteSwapsForRecipe(recipe.id)
            cookTimerManager.clearForRecipe(recipe.id)
            _uiState.update { state ->
                val deletingActive = state.activeRecipe?.id == recipe.id
                state.copy(
                    isRecipeEditorOpen = false,
                    editingRecipe = null,
                    isCustomizingCopy = false,
                    activeRecipe = if (deletingActive) null else state.activeRecipe,
                    activeCookStepIndex = if (deletingActive) 0 else state.activeCookStepIndex
                )
            }
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_custom_recipe_deleted, listOf(recipe.name))
            )
        }
    }

    // Cooking Log, Star Ratings & Custom Collections Actions
    fun selectCollection(collectionId: Long?) {
        _uiState.update { it.copy(selectedCollectionId = collectionId) }
    }

    fun createRecipeCollection(name: String, autoAssignRecipeId: String? = null) {
        val cleaned = name.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            val newId = cookingJournalRepository.createCollection(cleaned)
            if (newId != null) {
                if (autoAssignRecipeId != null) {
                    cookingJournalRepository.toggleRecipeInCollection(newId, autoAssignRecipeId, currentlyInCollection = false)
                }
                _snackbarEvents.tryEmit(
                    SnackbarMessage(R.string.snackbar_collection_created, listOf(cleaned))
                )
            }
        }
    }

    fun deleteRecipeCollection(collectionId: Long) {
        viewModelScope.launch {
            cookingJournalRepository.deleteCollection(collectionId)
            _uiState.update { state ->
                if (state.selectedCollectionId == collectionId) {
                    state.copy(selectedCollectionId = null)
                } else state
            }
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_collection_deleted))
        }
    }

    fun toggleRecipeInCollection(collectionId: Long, recipe: Recipe, currentlyInCollection: Boolean) {
        viewModelScope.launch {
            // Ensure recipe is saved in Cookbook when adding to a collection so filtering shows it
            if (!currentlyInCollection) {
                val alreadySaved = savedRecipes.value.any { it.id == recipe.id }
                if (!alreadySaved) {
                    repository.toggleSave(recipe, recipe.userNotes.orEmpty())
                }
            }
            cookingJournalRepository.toggleRecipeInCollection(collectionId, recipe.id, currentlyInCollection)
        }
    }

    fun logRecipeCook(
        recipe: Recipe,
        rating: Int,
        notes: String = "",
        servingsMade: Int = _uiState.value.activeServings
    ) {
        viewModelScope.launch {
            cookingJournalRepository.logCook(
                recipe = recipe,
                rating = rating,
                notes = notes,
                servingsMade = servingsMade
            )
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_cook_logged, listOf(recipe.name))
            )
        }
    }

    fun deleteCookingLog(logId: Long) {
        viewModelScope.launch {
            cookingJournalRepository.deleteLog(logId)
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_cook_log_deleted))
        }
    }

    fun openRecipeFromLog(log: CookingLogEntity) {
        val localMatch = savedRecipes.value.firstOrNull { it.id == log.recipeId }
            ?: _uiState.value.featuredRecipes.firstOrNull { it.id == log.recipeId }
            ?: _uiState.value.quickRecipes.firstOrNull { it.id == log.recipeId }
        if (localMatch != null) {
            openRecipe(localMatch)
            return
        }
        viewModelScope.launch {
            val fetched = repository.getRecipeById(log.recipeId, spoonacularApiKey)
            if (fetched != null) {
                openRecipe(fetched)
            }
        }
    }

    fun notifyPhotoImportFailed() {
        _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_photo_import_failed))
    }

    // Recipe Import (URL or Pasted Text) Actions
    fun openImportRecipeSheet(addToGroceryDefault: Boolean = false) {
        _uiState.update {
            it.copy(
                isImportSheetOpen = true,
                isImportingRecipe = false,
                importErrorRes = null,
                importErrorArg = null,
                pendingImportedDraft = null,
                importAddToGroceryDefault = addToGroceryDefault
            )
        }
    }

    fun closeImportRecipeSheet() {
        importJob?.cancel()
        _uiState.update {
            it.copy(
                isImportSheetOpen = false,
                isImportingRecipe = false,
                importErrorRes = null,
                importErrorArg = null,
                pendingImportedDraft = null
            )
        }
    }

    fun clearImportError() {
        _uiState.update { it.copy(importErrorRes = null, importErrorArg = null) }
    }

    fun resetImportDraft() {
        _uiState.update {
            it.copy(
                pendingImportedDraft = null,
                importErrorRes = null,
                importErrorArg = null
            )
        }
    }

    fun importRecipeFromUrl(rawUrl: String) {
        importJob?.cancel()
        _uiState.update {
            it.copy(
                isImportingRecipe = true,
                importErrorRes = null,
                importErrorArg = null,
                pendingImportedDraft = null
            )
        }
        importJob = viewModelScope.launch {
            val defaultTitle = getApplication<Application>().getString(R.string.import_default_recipe_title)
            when (val result = recipeUrlImporter.fetchAndParse(rawUrl, defaultTitle = defaultTitle)) {
                is RecipeImportResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isImportingRecipe = false,
                            pendingImportedDraft = result.draft,
                            importErrorRes = null,
                            importErrorArg = null
                        )
                    }
                }
                is RecipeImportResult.Failure -> {
                    val (errRes, errArg) = when (val err = result.error) {
                        RecipeImportError.EmptyInput -> R.string.import_error_empty_url to null
                        RecipeImportError.InvalidUrl -> R.string.import_error_invalid_url to null
                        is RecipeImportError.HttpError -> R.string.import_error_http to err.code.toString()
                        RecipeImportError.NetworkError -> R.string.import_error_network to null
                        RecipeImportError.NoRecipeFound -> R.string.import_error_no_recipe to null
                    }
                    _uiState.update {
                        it.copy(
                            isImportingRecipe = false,
                            importErrorRes = errRes,
                            importErrorArg = errArg
                        )
                    }
                }
            }
        }
    }

    fun importRecipeFromText(rawText: String) {
        if (rawText.isBlank()) {
            _uiState.update {
                it.copy(importErrorRes = R.string.import_error_empty_text, importErrorArg = null)
            }
            return
        }
        val defaultTitle = getApplication<Application>().getString(R.string.import_default_recipe_title)
        val parsed = RecipeImportParser.parsePlainText(rawText, defaultTitle = defaultTitle)
        if (parsed == null) {
            _uiState.update {
                it.copy(importErrorRes = R.string.import_error_no_recipe, importErrorArg = null)
            }
        } else {
            _uiState.update {
                it.copy(
                    pendingImportedDraft = parsed,
                    importErrorRes = null,
                    importErrorArg = null
                )
            }
        }
    }

    fun saveImportedRecipe(
        draft: ImportedRecipeDraft,
        addIngredientsToGrocery: Boolean = false,
        openAfterSave: Boolean = true
    ) {
        val normalized = draft.recipe.copy(isCustom = true)
        viewModelScope.launch {
            repository.saveCustomRecipe(recipe = normalized)
            recipeImportRepository.recordImport(
                draft = draft,
                savedRecipeId = normalized.id,
                savedRecipeName = normalized.name
            )
            if (addIngredientsToGrocery && normalized.ingredients.isNotEmpty()) {
                groceryRepository.addRecipeIngredients(
                    recipe = normalized,
                    ingredients = normalized.ingredients,
                    servingMultiplier = 1f,
                    targetSystem = _uiState.value.measurementSystem
                )
            }
            _uiState.update { state ->
                state.copy(
                    isImportSheetOpen = false,
                    isImportingRecipe = false,
                    pendingImportedDraft = null,
                    importErrorRes = null,
                    importErrorArg = null,
                    cookbookSection = if (openAfterSave) state.cookbookSection else CookbookSection.SAVED,
                    activeRecipe = if (openAfterSave) normalized else state.activeRecipe,
                    activeServings = if (openAfterSave) normalized.baseServings else state.activeServings,
                    userNotesDraft = if (openAfterSave) normalized.userNotes.orEmpty() else state.userNotesDraft,
                    activeCookStepIndex = if (openAfterSave) 0 else state.activeCookStepIndex
                )
            }
            _snackbarEvents.tryEmit(
                SnackbarMessage(
                    if (addIngredientsToGrocery) {
                        R.string.snackbar_recipe_imported_with_grocery
                    } else {
                        R.string.snackbar_recipe_imported
                    },
                    listOf(normalized.name)
                )
            )
        }
    }

    fun editImportedDraftInEditor(draft: ImportedRecipeDraft) {
        pendingImportForEditor = draft
        _uiState.update {
            it.copy(
                isImportSheetOpen = false,
                isImportingRecipe = false,
                pendingImportedDraft = null,
                importErrorRes = null,
                importErrorArg = null,
                isRecipeEditorOpen = true,
                editingRecipe = draft.recipe,
                isCustomizingCopy = true
            )
        }
    }

    fun openRecipeFromImportHistory(entry: ImportedRecipeEntity) {
        val localMatch = savedRecipes.value.firstOrNull { it.id == entry.recipeId }
        if (localMatch != null) {
            closeImportRecipeSheet()
            openRecipe(localMatch)
        }
    }

    fun deleteImportHistoryItem(id: Long) {
        viewModelScope.launch {
            recipeImportRepository.deleteImport(id)
        }
    }

    // Dietary & Allergen Profile + Smart Ingredient Swaps
    fun openDietaryProfileSheet() {
        _uiState.update { it.copy(isDietarySheetOpen = true) }
    }

    fun closeDietaryProfileSheet() {
        _uiState.update { it.copy(isDietarySheetOpen = false) }
    }

    fun saveDietaryProfile(profile: UserDietaryProfile) {
        viewModelScope.launch {
            dietaryRepository.saveProfile(profile)
            _uiState.update { it.copy(isDietarySheetOpen = false) }
            _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_dietary_profile_saved))
        }
    }

    fun applyIngredientSwap(
        recipeId: String,
        originalIngredientName: String,
        swap: IngredientSwapOption
    ) {
        viewModelScope.launch {
            dietaryRepository.applySwap(recipeId, originalIngredientName, swap)
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_ingredient_swapped, listOf(swap.substituteName))
            )
        }
    }

    fun revertIngredientSwap(recipeId: String, originalIngredientName: String) {
        viewModelScope.launch {
            dietaryRepository.revertSwap(recipeId, originalIngredientName)
            _snackbarEvents.tryEmit(
                SnackbarMessage(R.string.snackbar_ingredient_swap_reverted, listOf(originalIngredientName))
            )
        }
    }

    // Local Offline JSON Backup & Restore (v11: Recipes + Groceries + Meal Plan + Pantry + Voice + Journal + Imports + Dietary + Pantry Rescue)
    suspend fun exportLocalBackupJson(): String {
        val voiceSnapshot = unitPreferences.getVoicePreferencesSnapshot()
        return LocalBackupManager.exportBackupJson(
            recipeDao = database.recipeDao(),
            groceryDao = database.groceryDao(),
            mealPlanDao = database.mealPlanDao(),
            pantryDao = database.pantryDao(),
            voicePreferences = voiceSnapshot,
            cookingLogDao = database.cookingLogDao(),
            recipeCollectionDao = database.recipeCollectionDao(),
            importedRecipeDao = database.importedRecipeDao(),
            dietaryDao = database.dietaryDao(),
            pantryRescueDao = database.pantryRescueDao()
        )
    }

    fun notifyBackupExportResult(success: Boolean) {
        _snackbarEvents.tryEmit(
            SnackbarMessage(
                if (success) R.string.snackbar_backup_exported else R.string.snackbar_backup_export_failed
            )
        )
    }

    fun importLocalBackupJson(jsonString: String) {
        viewModelScope.launch {
            val result = LocalBackupManager.importBackupJson(
                jsonString = jsonString,
                recipeDao = database.recipeDao(),
                groceryDao = database.groceryDao(),
                mealPlanDao = database.mealPlanDao(),
                pantryDao = database.pantryDao(),
                onRestoreVoicePreferences = { snapshot ->
                    unitPreferences.restoreVoicePreferences(snapshot)
                },
                cookingLogDao = database.cookingLogDao(),
                recipeCollectionDao = database.recipeCollectionDao(),
                importedRecipeDao = database.importedRecipeDao(),
                dietaryDao = database.dietaryDao(),
                pantryRescueDao = database.pantryRescueDao()
            )
            result.onSuccess { summary ->
                when {
                    summary.restoredPantryItems > 0 -> {
                        _snackbarEvents.tryEmit(
                            SnackbarMessage(
                                R.string.snackbar_backup_restored_v4,
                                listOf(
                                    summary.restoredRecipes,
                                    summary.restoredGroceryItems,
                                    summary.restoredMealPlans,
                                    summary.restoredPantryItems
                                )
                            )
                        )
                    }
                    summary.restoredMealPlans > 0 -> {
                        _snackbarEvents.tryEmit(
                            SnackbarMessage(
                                R.string.snackbar_backup_restored_with_plans,
                                listOf(summary.restoredRecipes, summary.restoredGroceryItems, summary.restoredMealPlans)
                            )
                        )
                    }
                    else -> {
                        _snackbarEvents.tryEmit(
                            SnackbarMessage(
                                R.string.snackbar_backup_restored,
                                listOf(summary.restoredRecipes, summary.restoredGroceryItems)
                            )
                        )
                    }
                }
            }.onFailure {
                _snackbarEvents.tryEmit(SnackbarMessage(R.string.snackbar_backup_import_failed))
            }
        }
    }

    // Smart Sous-Chef Assistant & Free Pantry Match Actions
    fun openChefAssistant(tab: ChefAssistantTab = ChefAssistantTab.ASK) {
        _uiState.update {
            it.copy(
                isChefSheetOpen = true,
                chefActiveTab = tab,
                byokVerificationState = ByokVerificationState.Idle
            )
        }
    }

    fun closeChefAssistant() {
        _uiState.update { it.copy(isChefSheetOpen = false) }
    }

    fun setChefAssistantTab(tab: ChefAssistantTab) {
        _uiState.update { it.copy(chefActiveTab = tab) }
    }

    fun updateChefQuestion(question: String) {
        _uiState.update { it.copy(chefQuestion = question) }
    }

    fun askChefQuestion(question: String = _uiState.value.chefQuestion) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) return
        chefJob?.cancel()
        chefJob = viewModelScope.launch {
            val snapshot = _uiState.value
            _uiState.update { it.copy(isChefLoading = true, chefQuestion = cleanQuestion) }
            val reply = chefRepository.askChef(
                question = cleanQuestion,
                recipe = snapshot.activeRecipe,
                currentStepIndex = snapshot.activeCookStepIndex,
                measurementSystem = snapshot.measurementSystem,
                byokApiKey = snapshot.byokApiKey,
                byokEnabled = snapshot.byokEnabled,
                geminiModel = snapshot.geminiModel
            )
            _uiState.update {
                it.copy(
                    isChefLoading = false,
                    chefReply = reply
                )
            }
        }
    }

    fun askChefQuickTopic(topic: ChefQuickTopic) {
        chefJob?.cancel()
        val snapshot = _uiState.value
        val quickReply = chefRepository.askQuickTopic(
            topic = topic,
            recipe = snapshot.activeRecipe,
            currentStepIndex = snapshot.activeCookStepIndex,
            measurementSystem = snapshot.measurementSystem
        )
        _uiState.update {
            it.copy(
                isChefLoading = false,
                chefQuestion = quickReply.question,
                chefReply = quickReply
            )
        }
    }

    fun updatePantryQuery(query: String) {
        _uiState.update { it.copy(pantryQuery = query) }
    }

    fun searchPantry(query: String = _uiState.value.pantryQuery) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _uiState.update {
                it.copy(
                    pantryQuery = "",
                    pantryResults = emptyList(),
                    hasSearchedPantry = false,
                    isPantrySearching = false
                )
            }
            return
        }
        pantryJob?.cancel()
        pantryJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    pantryQuery = clean,
                    isPantrySearching = true,
                    hasSearchedPantry = true
                )
            }
            val matches = chefRepository.matchRecipesFromPantry(clean)
            _uiState.update {
                it.copy(
                    pantryResults = matches,
                    isPantrySearching = false
                )
            }
        }
    }

    fun saveGeminiByokKey(apiKey: String) {
        viewModelScope.launch {
            unitPreferences.setGeminiApiKey(apiKey)
            val cleaned = apiKey.trim()
            _uiState.update {
                it.copy(
                    byokApiKey = cleaned,
                    byokEnabled = if (cleaned.isNotEmpty()) true else it.byokEnabled,
                    byokVerificationState = if (cleaned.isEmpty()) {
                        ByokVerificationState.Cleared
                    } else {
                        ByokVerificationState.Saved
                    }
                )
            }
        }
    }

    fun clearGeminiByokKey() {
        verifyKeyJob?.cancel()
        viewModelScope.launch {
            unitPreferences.setGeminiApiKey("")
            unitPreferences.setChefAiByokEnabled(false)
            _uiState.update {
                it.copy(
                    byokApiKey = "",
                    byokEnabled = false,
                    byokVerificationState = ByokVerificationState.Cleared
                )
            }
        }
    }

    fun setChefAiByokEnabled(enabled: Boolean) {
        _uiState.update { it.copy(byokEnabled = enabled) }
        viewModelScope.launch {
            unitPreferences.setChefAiByokEnabled(enabled)
        }
    }

    fun setGeminiModel(model: String) {
        _uiState.update { it.copy(geminiModel = model) }
        viewModelScope.launch {
            unitPreferences.setGeminiModel(model)
        }
    }

    fun verifyGeminiByokKey(apiKey: String) {
        verifyKeyJob?.cancel()
        verifyKeyJob = viewModelScope.launch {
            _uiState.update { it.copy(byokVerificationState = ByokVerificationState.Checking) }
            val model = _uiState.value.geminiModel
            when (val outcome = chefRepository.verifyByokKey(apiKey, model)) {
                is GeminiCallOutcome.Success -> {
                    unitPreferences.setGeminiApiKey(apiKey)
                    _uiState.update {
                        it.copy(
                            byokApiKey = apiKey.trim(),
                            byokEnabled = true,
                            byokVerificationState = ByokVerificationState.Valid
                        )
                    }
                }
                is GeminiCallOutcome.Failure -> {
                    _uiState.update {
                        it.copy(byokVerificationState = ByokVerificationState.Failed(outcome.reason))
                    }
                }
            }
        }
    }
}
