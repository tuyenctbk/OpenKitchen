package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.ChefAssistantReply
import com.example.data.ai.ChefQuickTopic
import com.example.data.local.AppDatabase
import com.example.data.local.UnitPreferencesRepository
import com.example.data.model.CategoryDto
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import com.example.data.remote.GeminiCallOutcome
import com.example.data.remote.GeminiFailureReason
import com.example.data.remote.SpoonacularApi
import com.example.data.remote.TheMealDbApi
import com.example.data.repository.ChefAssistantRepository
import com.example.data.repository.PantryMatchResult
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
    val activeCookStepIndex: Int = 0,
    val keepScreenOn: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<Recipe> = emptyList(),
    val isSearching: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isCategoryLoading: Boolean = false,
    val isSurpriseLoading: Boolean = false,
    val hasLoadError: Boolean = false,
    val userNotesDraft: String = "",
    // Category-based filter screen state
    val filterCategory: String = "Breakfast",
    val filterMaxPrepMinutes: Int? = null,
    val filterDiet: String? = null,
    val filterSearchQuery: String = "",
    val filterRecipes: List<Recipe> = emptyList(),
    val isFilterLoading: Boolean = false,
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
)

class RecipeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RecipeRepository
    private val chefRepository: ChefAssistantRepository
    private val unitPreferences: UnitPreferencesRepository
    private val spoonacularApiKey: String = runCatching {
        val field = BuildConfig::class.java.getField("SPOONACULAR_API_KEY")
        field.get(null) as? String ?: ""
    }.getOrDefault("")

    private val _uiState = MutableStateFlow(RecipeUiState())
    val uiState: StateFlow<RecipeUiState> = _uiState.asStateFlow()

    val cookTimerManager = CookTimerManager(viewModelScope)

    private val _snackbarEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<Int> = _snackbarEvents.asSharedFlow()

    private var initialLoadJob: Job? = null
    private var categoryJob: Job? = null
    private var searchJob: Job? = null
    private var filterJob: Job? = null
    private var openRecipeJob: Job? = null
    private var surpriseJob: Job? = null
    private var chefJob: Job? = null
    private var pantryJob: Job? = null
    private var verifyKeyJob: Job? = null

    init {
        val db = AppDatabase.getInstance(application)
        val api = TheMealDbApi.create()
        val spoonApi = SpoonacularApi.create()
        repository = RecipeRepository(api, spoonApi, db.recipeDao(), db.favoriteDao())
        chefRepository = ChefAssistantRepository(api, db.recipeDao(), application)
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

            // Load selected category once and seed filter screen from the same cache
            val activeCat = _uiState.value.selectedCategory
            selectCategory(activeCat, forceRefresh = forceRefresh)
            if (_uiState.value.filterRecipes.isEmpty() || forceRefresh) {
                loadFilteredRecipes(
                    category = _uiState.value.filterCategory,
                    maxPrep = _uiState.value.filterMaxPrepMinutes,
                    diet = _uiState.value.filterDiet,
                    query = _uiState.value.filterSearchQuery,
                    forceRefresh = forceRefresh
                )
            }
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
        // Show recipe immediately for zero-latency navigation
        val clampedStep = startStepIndex.coerceIn(0, (recipe.steps.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                activeRecipe = recipe,
                activeServings = recipe.baseServings,
                activeCookStepIndex = clampedStep,
                userNotesDraft = recipe.userNotes.orEmpty()
            )
        }
        // Hydrate saved userNotes or full details in background if needed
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

    fun toggleBookmark(recipe: Recipe) {
        viewModelScope.launch {
            val notes = if (_uiState.value.activeRecipe?.id == recipe.id) {
                _uiState.value.userNotesDraft
            } else {
                recipe.userNotes.orEmpty()
            }
            val nowSaved = repository.toggleSave(recipe, notes)
            _snackbarEvents.tryEmit(
                if (nowSaved) R.string.snackbar_saved_cookbook else R.string.snackbar_removed_cookbook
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
            _snackbarEvents.tryEmit(R.string.snackbar_notes_saved)
        }
    }

    fun onSearchQueryChanged(query: String, immediate: Boolean = false) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()

        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }

        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            if (!immediate) {
                delay(300L)
            }
            val results = repository.searchRecipes(query)
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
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
                _snackbarEvents.tryEmit(R.string.snackbar_surprise_error)
            }
        }
    }

    // Category-based filter actions
    fun setFilterCategory(category: String) {
        _uiState.update { it.copy(filterCategory = category) }
        loadFilteredRecipes(
            category = category,
            maxPrep = _uiState.value.filterMaxPrepMinutes,
            diet = _uiState.value.filterDiet,
            query = _uiState.value.filterSearchQuery
        )
    }

    fun setFilterMaxPrepMinutes(minutes: Int?) {
        _uiState.update { it.copy(filterMaxPrepMinutes = minutes) }
        loadFilteredRecipes(
            category = _uiState.value.filterCategory,
            maxPrep = minutes,
            diet = _uiState.value.filterDiet,
            query = _uiState.value.filterSearchQuery
        )
    }

    fun setFilterDiet(diet: String?) {
        _uiState.update { it.copy(filterDiet = diet) }
        loadFilteredRecipes(
            category = _uiState.value.filterCategory,
            maxPrep = _uiState.value.filterMaxPrepMinutes,
            diet = diet,
            query = _uiState.value.filterSearchQuery
        )
    }

    fun setFilterSearchQuery(query: String) {
        _uiState.update { it.copy(filterSearchQuery = query) }
        loadFilteredRecipes(
            category = _uiState.value.filterCategory,
            maxPrep = _uiState.value.filterMaxPrepMinutes,
            diet = _uiState.value.filterDiet,
            query = query,
            debounceMs = if (query.isBlank()) 0L else 250L
        )
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                filterMaxPrepMinutes = null,
                filterDiet = null,
                filterSearchQuery = ""
            )
        }
        loadFilteredRecipes(
            category = _uiState.value.filterCategory,
            maxPrep = null,
            diet = null,
            query = ""
        )
    }

    fun loadFilteredRecipes(
        category: String,
        maxPrep: Int?,
        diet: String?,
        query: String,
        forceRefresh: Boolean = false,
        debounceMs: Long = 0L
    ) {
        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            _uiState.update { it.copy(isFilterLoading = true) }
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            val results = repository.getCategoryFilteredRecipes(
                category = category,
                maxReadyTime = maxPrep,
                diet = diet,
                query = query.ifBlank { null },
                spoonacularApiKey = spoonacularApiKey,
                forceRefresh = forceRefresh
            )
            _uiState.update {
                it.copy(
                    filterRecipes = results,
                    isFilterLoading = false
                )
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
