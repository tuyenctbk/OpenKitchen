package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.CookbookSection
import com.example.data.local.CookingJournalStats
import com.example.data.local.CookingLogEntity
import com.example.data.local.MealPlanDateUtils
import com.example.data.local.MealPlanEntity
import com.example.data.local.MealSlot
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryItemEntity
import com.example.data.local.RecipeCollectionEntity
import com.example.data.local.RecipeCollectionItemEntity
import com.example.data.model.DietarySwapEngine
import com.example.data.model.PantryRescueEngine
import com.example.data.model.PantryRescueMatch
import com.example.data.model.Recipe
import com.example.data.model.UserDietaryProfile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.ui.components.CollectionFilterRow
import com.example.ui.components.CookingJournalContent
import com.example.ui.components.CreateCollectionDialog
import com.example.ui.components.MealPlannerContent
import com.example.ui.components.RecipeRatingSummaryBadge
import com.example.ui.components.localizedAreaName
import com.example.ui.components.localizedCategoryName
import com.example.ui.components.tvFocusable
import androidx.compose.ui.platform.testTag

@Composable
fun CookbookScreen(
    savedRecipes: List<Recipe>,
    onRecipeClick: (Recipe) -> Unit,
    onStartCooking: (Recipe) -> Unit,
    onRemoveRecipe: (Recipe) -> Unit,
    onExploreClick: () -> Unit,
    onExportBackupClick: (() -> Unit)? = null,
    onImportBackupClick: (() -> Unit)? = null,
    onImportRecipeClick: (() -> Unit)? = null,
    onOpenDietaryProfileClick: (() -> Unit)? = null,
    dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
    appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
    pantryItems: List<PantryItemEntity> = emptyList(),
    pantryAlertPreferences: PantryAlertPreferencesEntity = PantryAlertPreferencesEntity(),
    pantryRescueOnly: Boolean = false,
    onTogglePantryRescueOnly: (Boolean) -> Unit = {},
    activeSection: CookbookSection = CookbookSection.SAVED,
    onSectionChange: (CookbookSection) -> Unit = {},
    mealPlanEntries: List<MealPlanEntity> = emptyList(),
    plannerWeekOffset: Int = 0,
    plannerSelectedDateKey: String = MealPlanDateUtils.todayKey(),
    suggestedRecipes: List<Recipe> = emptyList(),
    onSelectPlannerDate: (String) -> Unit = {},
    onShiftPlannerWeek: (Int) -> Unit = {},
    onJumpPlannerToToday: () -> Unit = {},
    onScheduleRecipe: (Recipe, String, MealSlot, Int) -> Unit = { _, _, _, _ -> },
    onUpdatePlannedServings: (Long, Int) -> Unit = { _, _ -> },
    onRemovePlannedMeal: (Long) -> Unit = {},
    onClearPlannedWeek: (String, String) -> Unit = { _, _ -> },
    onAddMealPlanToGrocery: (List<MealPlanEntity>) -> Unit = {},
    onCreateRecipeClick: (() -> Unit)? = null,
    onEditRecipeClick: ((Recipe) -> Unit)? = null,
    cookingLogs: List<CookingLogEntity> = emptyList(),
    collections: List<RecipeCollectionEntity> = emptyList(),
    collectionMappings: List<RecipeCollectionItemEntity> = emptyList(),
    selectedCollectionId: Long? = null,
    onSelectCollection: (Long?) -> Unit = {},
    onCreateCollection: (String) -> Unit = {},
    onDeleteCollection: (Long) -> Unit = {},
    onOpenLogRecipe: (CookingLogEntity) -> Unit = {},
    onDeleteLog: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weekDays = remember(plannerWeekOffset) { MealPlanDateUtils.getWeekDays(plannerWeekOffset) }
    val weekStartKey = weekDays.firstOrNull()?.dateKey.orEmpty()
    val weekEndKey = weekDays.lastOrNull()?.dateKey.orEmpty()
    val plannedThisWeekCount = remember(mealPlanEntries, weekStartKey, weekEndKey) {
        mealPlanEntries.count { it.dateKey >= weekStartKey && it.dateKey <= weekEndKey }
    }
    val journalStats = remember(cookingLogs) { CookingJournalStats.compute(cookingLogs) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Persistent Cookbook Header + Saved / Meal Plan / Log Segmented Switch
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CookbookHeaderRow(
                activeSection = activeSection,
                savedCount = savedRecipes.size,
                plannedWeekCount = plannedThisWeekCount,
                logsCount = cookingLogs.size,
                onExportBackupClick = onExportBackupClick,
                onImportBackupClick = onImportBackupClick,
                onImportRecipeClick = onImportRecipeClick,
                onOpenDietaryProfileClick = onOpenDietaryProfileClick
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                CookbookSectionSwitcher(
                    activeSection = activeSection,
                    savedCount = savedRecipes.size,
                    plannedWeekCount = plannedThisWeekCount,
                    logsCount = cookingLogs.size,
                    onSectionChange = onSectionChange,
                    modifier = Modifier.widthIn(max = 520.dp)
                )
            }
        }

        AnimatedContent(
            targetState = activeSection,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "cookbookSectionTransition",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { section ->
            when (section) {
                CookbookSection.SAVED -> {
                    SavedRecipesContent(
                        savedRecipes = savedRecipes,
                        collections = collections,
                        collectionMappings = collectionMappings,
                        selectedCollectionId = selectedCollectionId,
                        journalStats = journalStats,
                        onSelectCollection = onSelectCollection,
                        onCreateCollection = onCreateCollection,
                        onDeleteCollection = onDeleteCollection,
                        onRecipeClick = onRecipeClick,
                        onStartCooking = onStartCooking,
                        onRemoveRecipe = onRemoveRecipe,
                        onExploreClick = onExploreClick,
                        onImportBackupClick = onImportBackupClick,
                        onImportRecipeClick = onImportRecipeClick,
                        dietaryProfile = dietaryProfile,
                        appliedSwaps = appliedSwaps,
                        pantryItems = pantryItems,
                        pantryAlertPreferences = pantryAlertPreferences,
                        pantryRescueOnly = pantryRescueOnly,
                        onTogglePantryRescueOnly = onTogglePantryRescueOnly,
                        onCreateRecipeClick = onCreateRecipeClick,
                        onEditRecipeClick = onEditRecipeClick
                    )
                }
                CookbookSection.MEAL_PLAN -> {
                    MealPlannerContent(
                        entries = mealPlanEntries,
                        weekOffset = plannerWeekOffset,
                        selectedDateKey = plannerSelectedDateKey,
                        savedRecipes = savedRecipes,
                        suggestedRecipes = suggestedRecipes,
                        onSelectDate = onSelectPlannerDate,
                        onShiftWeek = onShiftPlannerWeek,
                        onJumpToToday = onJumpPlannerToToday,
                        onScheduleRecipe = onScheduleRecipe,
                        onUpdateServings = onUpdatePlannedServings,
                        onRemoveEntry = onRemovePlannedMeal,
                        onClearWeek = onClearPlannedWeek,
                        onAddEntriesToGrocery = onAddMealPlanToGrocery,
                        onOpenRecipe = onRecipeClick,
                        onStartCooking = onStartCooking
                    )
                }
                CookbookSection.JOURNAL -> {
                    CookingJournalContent(
                        logs = cookingLogs,
                        onOpenLogRecipe = onOpenLogRecipe,
                        onDeleteLog = onDeleteLog,
                        onExploreClick = onExploreClick
                    )
                }
            }
        }
    }

    if (activeSection == CookbookSection.SAVED && savedRecipes.isNotEmpty() && onCreateRecipeClick != null) {
        ExtendedFloatingActionButton(
            onClick = onCreateRecipeClick,
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.cookbook_create_recipe),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .tvFocusable(
                    tag = "btn_cookbook_create_recipe",
                    shape = RoundedCornerShape(16.dp),
                    onClick = onCreateRecipeClick
                )
        )
    }
    }
}

@Composable
private fun CookbookSectionSwitcher(
    activeSection: CookbookSection,
    savedCount: Int,
    plannedWeekCount: Int,
    logsCount: Int,
    onSectionChange: (CookbookSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val savedSelected = activeSection == CookbookSection.SAVED
            Surface(
                onClick = { onSectionChange(CookbookSection.SAVED) },
                color = if (savedSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .semantics { selected = savedSelected }
                    .tvFocusable(
                        tag = "tab_cookbook_saved",
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSectionChange(CookbookSection.SAVED) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = if (savedSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (savedCount > 0) {
                            "${stringResource(R.string.cookbook_tab_saved)} ($savedCount)"
                        } else {
                            stringResource(R.string.cookbook_tab_saved)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (savedSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val planSelected = activeSection == CookbookSection.MEAL_PLAN
            Surface(
                onClick = { onSectionChange(CookbookSection.MEAL_PLAN) },
                color = if (planSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .semantics { selected = planSelected }
                    .tvFocusable(
                        tag = "tab_cookbook_meal_plan",
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSectionChange(CookbookSection.MEAL_PLAN) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = if (planSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (plannedWeekCount > 0) {
                            "${stringResource(R.string.cookbook_tab_meal_plan)} ($plannedWeekCount)"
                        } else {
                            stringResource(R.string.cookbook_tab_meal_plan)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (planSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val journalSelected = activeSection == CookbookSection.JOURNAL
            Surface(
                onClick = { onSectionChange(CookbookSection.JOURNAL) },
                color = if (journalSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .semantics { selected = journalSelected }
                    .tvFocusable(
                        tag = "tab_cookbook_journal",
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSectionChange(CookbookSection.JOURNAL) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = if (journalSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (logsCount > 0) {
                            "${stringResource(R.string.cookbook_tab_journal)} ($logsCount)"
                        } else {
                            stringResource(R.string.cookbook_tab_journal)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (journalSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedRecipesContent(
    savedRecipes: List<Recipe>,
    collections: List<RecipeCollectionEntity>,
    collectionMappings: List<RecipeCollectionItemEntity>,
    selectedCollectionId: Long?,
    journalStats: CookingJournalStats,
    onSelectCollection: (Long?) -> Unit,
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    onStartCooking: (Recipe) -> Unit,
    onRemoveRecipe: (Recipe) -> Unit,
    onExploreClick: () -> Unit,
    onImportBackupClick: (() -> Unit)?,
    onImportRecipeClick: (() -> Unit)? = null,
    dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
    appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
    pantryItems: List<PantryItemEntity> = emptyList(),
    pantryAlertPreferences: PantryAlertPreferencesEntity = PantryAlertPreferencesEntity(),
    pantryRescueOnly: Boolean = false,
    onTogglePantryRescueOnly: (Boolean) -> Unit = {},
    onCreateRecipeClick: (() -> Unit)? = null,
    onEditRecipeClick: ((Recipe) -> Unit)? = null
) {
    var showCreateCollectionDialog by remember { mutableStateOf(false) }

    if (savedRecipes.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.cookbook_empty_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.cookbook_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onExploreClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_empty_explore", shape = RoundedCornerShape(14.dp), onClick = onExploreClick)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_explore_recipes),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (onCreateRecipeClick != null) {
                    OutlinedButton(
                        onClick = onCreateRecipeClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_empty_create_recipe", shape = RoundedCornerShape(14.dp), onClick = onCreateRecipeClick)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cookbook_create_recipe),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (onImportRecipeClick != null) {
                    OutlinedButton(
                        onClick = onImportRecipeClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_empty_import_recipe", shape = RoundedCornerShape(14.dp), onClick = onImportRecipeClick)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cookbook_import_recipe),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (onImportBackupClick != null) {
                    OutlinedButton(
                        onClick = onImportBackupClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_empty_restore_backup", shape = RoundedCornerShape(14.dp), onClick = onImportBackupClick)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.backup_import_json),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    } else {
        val savedRecipeIds = remember(savedRecipes) { savedRecipes.map { it.id }.toSet() }
        val swapsByRecipeId = remember(appliedSwaps) {
            appliedSwaps.groupBy { it.recipeId }
                .mapValues { (_, list) -> list.associate { it.ingredientKey to it.replacementName } }
        }
        val rescueByRecipeId = remember(
            savedRecipes,
            pantryItems,
            pantryAlertPreferences.warningWindowDays,
            dietaryProfile,
            swapsByRecipeId,
            pantryAlertPreferences.preferDietaryCompatible
        ) {
            if (pantryItems.isEmpty()) {
                emptyMap()
            } else {
                PantryRescueEngine.rankRescueRecipes(
                    pantryItems = pantryItems,
                    candidateRecipes = savedRecipes,
                    warningWindowDays = pantryAlertPreferences.warningWindowDays,
                    dietaryProfile = dietaryProfile,
                    swapsByRecipeId = swapsByRecipeId,
                    preferDietaryCompatible = pantryAlertPreferences.preferDietaryCompatible,
                    maxResults = savedRecipes.size.coerceAtLeast(1)
                ).associateBy { it.recipe.id }
            }
        }
        val filteredRecipes = remember(savedRecipes, collectionMappings, selectedCollectionId, pantryRescueOnly, rescueByRecipeId) {
            val byCollection = if (selectedCollectionId == null) {
                savedRecipes
            } else {
                val allowedIds = collectionMappings
                    .asSequence()
                    .filter { it.collectionId == selectedCollectionId }
                    .map { it.recipeId }
                    .toSet()
                savedRecipes.filter { it.id in allowedIds }
            }
            if (!pantryRescueOnly) {
                byCollection
            } else {
                byCollection
                    .filter { it.id in rescueByRecipeId }
                    .sortedByDescending { rescueByRecipeId[it.id]?.rescueScore ?: 0.0 }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            CollectionFilterRow(
                collections = collections,
                collectionMappings = collectionMappings,
                totalSavedCount = savedRecipes.size,
                savedRecipeIds = savedRecipeIds,
                selectedCollectionId = selectedCollectionId,
                onSelectCollection = onSelectCollection,
                onCreateCollectionClick = { showCreateCollectionDialog = true },
                onDeleteCollection = onDeleteCollection
            )

            if (pantryItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = pantryRescueOnly,
                        onClick = { onTogglePantryRescueOnly(!pantryRescueOnly) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(
                                    R.string.cookbook_filter_pantry_rescue,
                                    rescueByRecipeId.size
                                ),
                                fontSize = 12.sp,
                                fontWeight = if (pantryRescueOnly) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("chip_cookbook_pantry_rescue")
                    )
                }
            }

            if (filteredRecipes.isEmpty()) {
                val selectedCollectionName = collections.firstOrNull { it.id == selectedCollectionId }?.name.orEmpty()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                        .testTag("collection_empty_filtered_state"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.collection_empty_filtered, selectedCollectionName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val isWideScreen = maxWidth >= 600.dp

                    if (isWideScreen) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 340.dp),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredRecipes, key = { it.id }) { recipe ->
                                val conflictCount = remember(recipe, dietaryProfile, appliedSwaps) {
                                    if (dietaryProfile.isEmpty) 0 else {
                                        val rSwaps = appliedSwaps.filter { it.recipeId == recipe.id }
                                            .associate { it.ingredientKey to it.replacementName }
                                        DietarySwapEngine.analyzeRecipe(recipe, dietaryProfile, rSwaps).conflictCount
                                    }
                                }
                                SavedRecipeCard(
                                    recipe = recipe,
                                    onClick = { onRecipeClick(recipe) },
                                    onStartCooking = { onStartCooking(recipe) },
                                    onRemove = { onRemoveRecipe(recipe) },
                                    onEdit = if (recipe.isCustom && onEditRecipeClick != null) {
                                        { onEditRecipeClick(recipe) }
                                    } else null,
                                    latestRating = journalStats.latestRatingByRecipe[recipe.id] ?: 0,
                                    cookCount = journalStats.cookCountByRecipe[recipe.id] ?: 0,
                                    dietaryConflictCount = conflictCount,
                                    pantryMatch = rescueByRecipeId[recipe.id],
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filteredRecipes, key = { it.id }) { recipe ->
                                val conflictCount = remember(recipe, dietaryProfile, appliedSwaps) {
                                    if (dietaryProfile.isEmpty) 0 else {
                                        val rSwaps = appliedSwaps.filter { it.recipeId == recipe.id }
                                            .associate { it.ingredientKey to it.replacementName }
                                        DietarySwapEngine.analyzeRecipe(recipe, dietaryProfile, rSwaps).conflictCount
                                    }
                                }
                                SavedRecipeCard(
                                    recipe = recipe,
                                    onClick = { onRecipeClick(recipe) },
                                    onStartCooking = { onStartCooking(recipe) },
                                    onRemove = { onRemoveRecipe(recipe) },
                                    onEdit = if (recipe.isCustom && onEditRecipeClick != null) {
                                        { onEditRecipeClick(recipe) }
                                    } else null,
                                    latestRating = journalStats.latestRatingByRecipe[recipe.id] ?: 0,
                                    cookCount = journalStats.cookCountByRecipe[recipe.id] ?: 0,
                                    dietaryConflictCount = conflictCount,
                                    pantryMatch = rescueByRecipeId[recipe.id],
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCollectionDialog) {
        CreateCollectionDialog(
            onCreate = onCreateCollection,
            onDismiss = { showCreateCollectionDialog = false }
        )
    }
}

@Composable
private fun CookbookHeaderRow(
    activeSection: CookbookSection,
    savedCount: Int,
    plannedWeekCount: Int,
    logsCount: Int,
    onExportBackupClick: (() -> Unit)?,
    onImportBackupClick: (() -> Unit)?,
    onImportRecipeClick: (() -> Unit)?,
    onOpenDietaryProfileClick: (() -> Unit)?
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when (activeSection) {
                    CookbookSection.SAVED -> stringResource(R.string.cookbook_header_title)
                    CookbookSection.MEAL_PLAN -> stringResource(R.string.meal_plan_title)
                    CookbookSection.JOURNAL -> stringResource(R.string.journal_header_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when (activeSection) {
                    CookbookSection.SAVED -> stringResource(R.string.cookbook_header_subtitle, savedCount)
                    CookbookSection.MEAL_PLAN -> if (plannedWeekCount > 0) {
                        stringResource(R.string.meal_plan_subtitle_count, plannedWeekCount)
                    } else {
                        stringResource(R.string.meal_plan_subtitle_empty)
                    }
                    CookbookSection.JOURNAL -> if (logsCount > 0) {
                        stringResource(R.string.journal_header_subtitle_count, logsCount)
                    } else {
                        stringResource(R.string.journal_header_subtitle_empty)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onOpenDietaryProfileClick != null) {
                IconButton(
                    onClick = onOpenDietaryProfileClick,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_cookbook_dietary_profile",
                        shape = CircleShape,
                        onClick = onOpenDietaryProfileClick
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = stringResource(R.string.cookbook_dietary_profile_desc),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (onImportRecipeClick != null) {
                IconButton(
                    onClick = onImportRecipeClick,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_cookbook_import_recipe",
                        shape = CircleShape,
                        onClick = onImportRecipeClick
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = stringResource(R.string.cookbook_import_recipe_desc),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (onExportBackupClick != null || onImportBackupClick != null || onImportRecipeClick != null || onOpenDietaryProfileClick != null) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.tvFocusable(
                            tag = "btn_cookbook_backup_menu",
                            shape = CircleShape,
                            onClick = { menuExpanded = true }
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.backup_menu_desc),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (onOpenDietaryProfileClick != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.cookbook_dietary_profile)) },
                                leadingIcon = { Icon(Icons.Default.HealthAndSafety, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenDietaryProfileClick()
                                },
                                modifier = Modifier.testTag("btn_cookbook_menu_dietary")
                            )
                        }
                        if (onImportRecipeClick != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.cookbook_import_recipe)) },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onImportRecipeClick()
                                }
                            )
                        }
                        if (onExportBackupClick != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.backup_export_json)) },
                                leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onExportBackupClick()
                                }
                            )
                        }
                        if (onImportBackupClick != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.backup_import_json)) },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onImportBackupClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedRecipeCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onStartCooking: () -> Unit,
    onRemove: () -> Unit,
    onEdit: (() -> Unit)? = null,
    latestRating: Int = 0,
    cookCount: Int = 0,
    dietaryConflictCount: Int = 0,
    pantryMatch: PantryRescueMatch? = null,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .tvFocusable(
                tag = "saved_recipe_card_${recipe.id}",
                shape = RoundedCornerShape(20.dp),
                focusedScale = 1.03f,
                focusedBorderWidth = 3.5.dp,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail with graceful placeholder for custom recipes without a photo
                if (recipe.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(recipe.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = recipe.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = recipe.name,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Info
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = localizedCategoryName(recipe.category).uppercase(),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (recipe.isCustom) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cookbook_badge_my_recipe),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (recipe.area.isNotBlank()) {
                                    stringResource(R.string.prep_time_and_area, recipe.prepTimeMinutes, localizedAreaName(recipe.area))
                                } else {
                                    stringResource(R.string.prep_time_minutes_format, recipe.prepTimeMinutes)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (latestRating > 0 || cookCount > 0) {
                            RecipeRatingSummaryBadge(
                                rating = latestRating,
                                cookCount = cookCount,
                                modifier = Modifier.testTag("saved_rating_badge_${recipe.id}")
                            )
                        }
                        if (dietaryConflictCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("saved_dietary_badge_${recipe.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.saved_dietary_conflict_badge, dietaryConflictCount),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        if (pantryMatch != null && (pantryMatch.hasExpiringMatch || pantryMatch.isReadyToCook)) {
                            Surface(
                                color = if (pantryMatch.hasExpiringMatch) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("saved_pantry_badge_${recipe.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Eco,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = if (pantryMatch.hasExpiringMatch) {
                                            stringResource(R.string.pantry_rescue_match_badge, pantryMatch.expiringMatchCount)
                                        } else {
                                            stringResource(R.string.cookbook_pantry_ready_badge)
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pantryMatch.hasExpiringMatch) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (onEdit != null) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusable("btn_edit_saved_${recipe.id}", shape = CircleShape, onClick = onEdit)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.cookbook_edit_recipe_desc, recipe.name),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    // Delete button with accessible 48dp target
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusable("btn_remove_saved_${recipe.id}", shape = CircleShape, onClick = onRemove)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkRemove,
                            contentDescription = stringResource(R.string.remove_from_cookbook_desc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // User notes highlight if any
            if (!recipe.userNotes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = recipe.userNotes,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onClick,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_view_saved_${recipe.id}", shape = RoundedCornerShape(12.dp), onClick = onClick)
                ) {
                    Text(
                        text = stringResource(R.string.btn_view_details),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onStartCooking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_cook_saved_${recipe.id}", shape = RoundedCornerShape(12.dp), onClick = onStartCooking)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_cook),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
