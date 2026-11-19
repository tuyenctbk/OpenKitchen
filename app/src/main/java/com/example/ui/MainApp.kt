package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Recipe
import com.example.ui.components.ChefAssistantSheet
import com.example.ui.components.tvFocusable
import com.example.ui.screens.CategoryFilterScreen
import com.example.ui.screens.CookModeScreen
import com.example.ui.screens.CookbookScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.viewmodel.ChefAssistantTab
import com.example.ui.viewmodel.RecipeUiState
import com.example.ui.viewmodel.RecipeViewModel

enum class AppDestination {
    DISCOVER,
    FILTER,
    SEARCH,
    COOKBOOK
}

private enum class AppScreenState {
    MAIN_TABS,
    RECIPE_DETAIL,
    COOK_MODE
}

@Composable
fun MainApp(viewModel: RecipeViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedRecipes by viewModel.savedRecipes.collectAsStateWithLifecycle()
    val savedRecipeIds = remember(savedRecipes) { savedRecipes.map { it.id }.toSet() }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { messageResId ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = context.getString(messageResId),
                duration = SnackbarDuration.Short
            )
        }
    }

    var currentDestination by remember { mutableStateOf(AppDestination.DISCOVER) }
    var isInCookMode by remember { mutableStateOf(false) }

    LaunchedEffect(state.activeRecipe) {
        if (state.activeRecipe == null) {
            isInCookMode = false
        }
    }

    // Back handling: CookMode -> Detail -> Secondary Tab -> Discover
    BackHandler(enabled = isInCookMode || state.activeRecipe != null) {
        if (isInCookMode) {
            isInCookMode = false
        } else if (state.activeRecipe != null) {
            viewModel.clearActiveRecipe()
        }
    }
    BackHandler(enabled = !isInCookMode && state.activeRecipe == null && currentDestination != AppDestination.DISCOVER) {
        currentDestination = AppDestination.DISCOVER
    }

    val screenState = when {
        isInCookMode && state.activeRecipe != null -> AppScreenState.COOK_MODE
        state.activeRecipe != null -> AppScreenState.RECIPE_DETAIL
        else -> AppScreenState.MAIN_TABS
    }

    AnimatedContent(
        targetState = screenState,
        transitionSpec = {
            when {
                targetState == AppScreenState.COOK_MODE -> {
                    (slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(300)))
                        .togetherWith(fadeOut(tween(220)))
                }
                initialState == AppScreenState.COOK_MODE -> {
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
            AppScreenState.COOK_MODE -> {
                val recipe = state.activeRecipe
                if (recipe != null) {
                    CookModeScreen(
                        recipe = recipe,
                        currentStepIndex = state.activeCookStepIndex,
                        keepScreenOn = state.keepScreenOn,
                        servingMultiplier = state.activeServings.toFloat() / recipe.baseServings.coerceAtLeast(1).toFloat(),
                        measurementSystem = state.measurementSystem,
                        ttsAutoRead = state.ttsAutoRead,
                        ttsSpeechRate = state.ttsSpeechRate,
                        onMeasurementSystemChange = { viewModel.setMeasurementSystem(it) },
                        onTtsAutoReadChange = { viewModel.setTtsAutoRead(it) },
                        onTtsSpeechRateChange = { viewModel.setTtsSpeechRate(it) },
                        onStepChange = { viewModel.setCookStep(it) },
                        onNextStep = { viewModel.nextCookStep() },
                        onPrevStep = { viewModel.prevCookStep() },
                        onToggleKeepScreenOn = { viewModel.toggleKeepScreenOn() },
                        onExitCookMode = { isInCookMode = false },
                        onOpenChefAssistant = { viewModel.openChefAssistant(ChefAssistantTab.ASK) },
                        timerManager = viewModel.cookTimerManager
                    )
                }
            }
            AppScreenState.RECIPE_DETAIL -> {
                val recipe = state.activeRecipe
                if (recipe != null) {
                    RecipeDetailScreen(
                        recipe = recipe,
                        currentServings = state.activeServings,
                        measurementSystem = state.measurementSystem,
                        isBookmarked = savedRecipeIds.contains(recipe.id),
                        userNotesDraft = state.userNotesDraft,
                        onServingsChange = { viewModel.updateServings(it) },
                        onMeasurementSystemChange = { viewModel.setMeasurementSystem(it) },
                        onBookmarkToggle = { viewModel.toggleBookmark(recipe) },
                        onStartCooking = { isInCookMode = true },
                        onStartCookingAtStep = { stepIdx ->
                            viewModel.setCookStep(stepIdx)
                            isInCookMode = true
                        },
                        onNotesDraftChange = { viewModel.updateNotesDraft(it) },
                        onSaveNotes = { viewModel.saveNotes() },
                        onBack = { viewModel.clearActiveRecipe() },
                        onOpenChefAssistant = { viewModel.openChefAssistant(ChefAssistantTab.ASK) },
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
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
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
private fun MainTabsContainer(
    currentDestination: AppDestination,
    onDestinationChange: (AppDestination) -> Unit,
    state: RecipeUiState,
    savedRecipes: List<Recipe>,
    savedRecipeIds: Set<String>,
    viewModel: RecipeViewModel,
    snackbarHostState: SnackbarHostState,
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
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Restaurant,
                                            contentDescription = stringResource(R.string.kitchen_open_title),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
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
                            modifier = Modifier.tvFocusable(
                                tag = "rail_nav_discover",
                                shape = RoundedCornerShape(12.dp),
                                unfocusedBorderWidth = 0.dp,
                                onClick = { onDestinationChange(AppDestination.DISCOVER) }
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        NavigationRailItem(
                            selected = currentDestination == AppDestination.FILTER,
                            onClick = { onDestinationChange(AppDestination.FILTER) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.FILTER) Icons.Filled.FilterAlt else Icons.Outlined.FilterAlt,
                                    contentDescription = stringResource(R.string.nav_filter)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_filter_short)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.tvFocusable(
                                tag = "rail_nav_filter",
                                shape = RoundedCornerShape(12.dp),
                                unfocusedBorderWidth = 0.dp,
                                onClick = { onDestinationChange(AppDestination.FILTER) }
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
                            modifier = Modifier.tvFocusable(
                                tag = "rail_nav_search",
                                shape = RoundedCornerShape(12.dp),
                                unfocusedBorderWidth = 0.dp,
                                onClick = { onDestinationChange(AppDestination.SEARCH) }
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
                            modifier = Modifier.tvFocusable(
                                tag = "rail_nav_cookbook",
                                shape = RoundedCornerShape(12.dp),
                                unfocusedBorderWidth = 0.dp,
                                onClick = { onDestinationChange(AppDestination.COOKBOOK) }
                            )
                        )
                    }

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
                            viewModel = viewModel,
                            onDestinationChange = onDestinationChange,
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
                            selected = currentDestination == AppDestination.FILTER,
                            onClick = { onDestinationChange(AppDestination.FILTER) },
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.FILTER) Icons.Filled.FilterAlt else Icons.Outlined.FilterAlt,
                                    contentDescription = stringResource(R.string.nav_filter)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_filter_short),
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
                            modifier = Modifier.testTag("nav_filter")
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
                        viewModel = viewModel,
                        onDestinationChange = onDestinationChange,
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
    viewModel: RecipeViewModel,
    onDestinationChange: (AppDestination) -> Unit,
    onStartCooking: (Recipe) -> Unit
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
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
                        viewModel.setFilterCategory(state.selectedCategory)
                        onDestinationChange(AppDestination.FILTER)
                    },
                    onBookmarkToggle = { viewModel.toggleBookmark(it) },
                    onSurpriseMe = { viewModel.loadRandomRecipe() },
                    onRefresh = { viewModel.refreshDiscover() },
                    onOpenCookbook = { onDestinationChange(AppDestination.COOKBOOK) },
                    onSearchClick = { onDestinationChange(AppDestination.SEARCH) },
                    onOpenChefAssistant = { viewModel.openChefAssistant(ChefAssistantTab.ASK) },
                    onOpenPantryMatch = { viewModel.openChefAssistant(ChefAssistantTab.PANTRY) }
                )
            }
            AppDestination.FILTER -> {
                CategoryFilterScreen(
                    selectedCategory = state.filterCategory,
                    selectedMaxTime = state.filterMaxPrepMinutes,
                    selectedDiet = state.filterDiet,
                    searchQuery = state.filterSearchQuery,
                    recipes = state.filterRecipes,
                    savedIds = savedRecipeIds,
                    isLoading = state.isFilterLoading,
                    onCategorySelected = { viewModel.setFilterCategory(it) },
                    onMaxTimeSelected = { viewModel.setFilterMaxPrepMinutes(it) },
                    onDietSelected = { viewModel.setFilterDiet(it) },
                    onSearchQueryChanged = { viewModel.setFilterSearchQuery(it) },
                    onRecipeClick = { viewModel.openRecipe(it) },
                    onBookmarkToggle = { viewModel.toggleBookmark(it) },
                    onClearFilters = { viewModel.clearFilters() }
                )
            }
            AppDestination.SEARCH -> {
                SearchScreen(
                    searchQuery = state.searchQuery,
                    searchResults = state.searchResults,
                    isSearching = state.isSearching,
                    savedIds = savedRecipeIds,
                    onQueryChange = { viewModel.onSearchQueryChanged(it) },
                    onSuggestionClick = { viewModel.onSearchQueryChanged(it, immediate = true) },
                    onRecipeClick = { viewModel.openRecipe(it) },
                    onBookmarkToggle = { viewModel.toggleBookmark(it) }
                )
            }
            AppDestination.COOKBOOK -> {
                CookbookScreen(
                    savedRecipes = savedRecipes,
                    onRecipeClick = { viewModel.openRecipe(it) },
                    onStartCooking = onStartCooking,
                    onRemoveRecipe = { viewModel.toggleBookmark(it) },
                    onExploreClick = { onDestinationChange(AppDestination.DISCOVER) }
                )
            }
        }
    }
}
