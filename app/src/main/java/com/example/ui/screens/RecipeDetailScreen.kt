package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.GroceryLogic
import com.example.data.local.MealSlot
import com.example.data.local.RecipeCollectionEntity
import com.example.data.model.IngredientItem
import com.example.data.model.MeasurementSystem
import com.example.data.model.Recipe
import com.example.data.model.RecipeImportParser
import androidx.compose.foundation.layout.defaultMinSize
import com.example.ui.components.AssignCollectionsDialog
import com.example.ui.components.LogCookDialog
import com.example.ui.components.MeasurementUnitToggle
import com.example.ui.components.NutritionVisualizer
import com.example.ui.components.PlanMealBottomSheet
import com.example.ui.components.RecipeRatingSummaryBadge
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.model.DietarySwapEngine
import com.example.data.model.IngredientSwapOption
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.RecipeDietaryBanner
import com.example.ui.components.ServingScaler
import com.example.ui.components.LocalIsTvDevice
import com.example.ui.components.isTvDevice
import com.example.ui.components.localizedAreaName
import com.example.ui.components.localizedCategoryName
import com.example.ui.components.localizedDifficultyName
import com.example.ui.components.tvFocusable
import com.example.ui.theme.PolishGoldAccent
import com.example.ui.theme.PolishHeroCardDark

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    currentServings: Int,
    measurementSystem: MeasurementSystem = MeasurementSystem.defaultForLocale(),
    isBookmarked: Boolean,
    userNotesDraft: String,
    checkedIngredientIndices: Set<Int>? = null,
    groceryNormalizedKeys: Set<String> = emptySet(),
    pantryNormalizedKeys: Set<String> = emptySet(),
    onToggleIngredientChecked: ((Int) -> Unit)? = null,
    onAddIngredientsToGrocery: () -> Unit = {},
    onAddSingleIngredientToGrocery: (IngredientItem) -> Unit = {},
    onServingsChange: (Int) -> Unit,
    onMeasurementSystemChange: (MeasurementSystem) -> Unit = {},
    onBookmarkToggle: () -> Unit,
    onStartCooking: () -> Unit,
    onStartCookingAtStep: (Int) -> Unit = { onStartCooking() },
    voiceCommandsEnabled: Boolean = false,
    onStartHandsFreeCook: (() -> Unit)? = null,
    onNotesDraftChange: (String) -> Unit,
    onSaveNotes: () -> Unit,
    onBack: () -> Unit,
    onOpenChefAssistant: () -> Unit = {},
    onScheduleMeal: ((dateKey: String, slot: MealSlot, servings: Int) -> Unit)? = null,
    onEditRecipe: (() -> Unit)? = null,
    onDeleteCustomRecipe: (() -> Unit)? = null,
    latestRating: Int = 0,
    cookCount: Int = 0,
    collections: List<RecipeCollectionEntity> = emptyList(),
    assignedCollectionIds: Set<Long> = emptySet(),
    onLogCook: ((rating: Int, notes: String) -> Unit)? = null,
    onToggleCollection: ((collectionId: Long, currentlyAssigned: Boolean) -> Unit)? = null,
    onCreateCollectionAndAssign: ((String) -> Unit)? = null,
    dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
    appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
    onOpenDietaryProfile: (() -> Unit)? = null,
    onApplySwap: ((originalIngredientName: String, swap: IngredientSwapOption) -> Unit)? = null,
    onRevertSwap: ((originalIngredientName: String) -> Unit)? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val servingMultiplier = currentServings.toFloat() / recipe.baseServings.coerceAtLeast(1).toFloat()
    val localCheckedIngredients = remember(recipe.id) { mutableStateListOf<Int>() }
    val activeCheckedSet: Set<Int> = checkedIngredientIndices ?: localCheckedIngredients.toSet()
    val handleToggleIngredient: (Int) -> Unit = { idx ->
        if (onToggleIngredientChecked != null) {
            onToggleIngredientChecked(idx)
        } else {
            if (localCheckedIngredients.contains(idx)) localCheckedIngredients.remove(idx) else localCheckedIngredients.add(idx)
        }
    }
    var isEditingNotes by remember(recipe.id) { mutableStateOf(false) }
    var showPlanMealSheet by remember(recipe.id) { mutableStateOf(false) }
    var showDeleteCustomDialog by remember(recipe.id) { mutableStateOf(false) }
    var showLogCookDialog by remember(recipe.id) { mutableStateOf(false) }
    var showAssignCollectionsDialog by remember(recipe.id) { mutableStateOf(false) }

    val shareTitle = stringResource(R.string.share_recipe_desc)
    val shareTemplate = stringResource(R.string.share_recipe_template, recipe.name, recipe.prepTimeMinutes)

    val bookmarkScale by animateFloatAsState(
        targetValue = if (isBookmarked) 1.18f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "detailBookmarkScale"
    )
    val bookmarkTint by animateColorAsState(
        targetValue = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(200),
        label = "detailBookmarkTint"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = recipe.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.tvFocusable("btn_detail_back", shape = CircleShape, onClick = onBack)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_description),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenChefAssistant,
                        modifier = Modifier.tvFocusable("btn_detail_chef_ai", shape = CircleShape, onClick = onOpenChefAssistant)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.chef_ai_open_desc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!recipe.youtubeUrl.isNullOrBlank()) {
                        val openVideoAction = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(recipe.youtubeUrl))
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        }
                        IconButton(
                            onClick = openVideoAction,
                            modifier = Modifier.tvFocusable("btn_youtube_video", shape = CircleShape, onClick = openVideoAction)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircleFilled,
                                contentDescription = stringResource(R.string.watch_video_tutorial_desc),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val shareAction = {
                        try {
                            val link = recipe.sourceUrl ?: recipe.youtubeUrl
                            val shareText = if (!link.isNullOrBlank()) "$shareTemplate\n$link" else shareTemplate
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                        } catch (_: Exception) {}
                    }
                    IconButton(
                        onClick = shareAction,
                        modifier = Modifier.tvFocusable("btn_detail_share", shape = CircleShape, onClick = shareAction)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = shareTitle,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val bookmarkAction = {
                        if (recipe.isCustom && isBookmarked && onDeleteCustomRecipe != null) {
                            showDeleteCustomDialog = true
                        } else {
                            onBookmarkToggle()
                        }
                    }
                    IconButton(
                        onClick = bookmarkAction,
                        modifier = Modifier.tvFocusable("btn_detail_bookmark", shape = CircleShape, onClick = bookmarkAction)
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) {
                                stringResource(R.string.saved_to_cookbook_desc)
                            } else {
                                stringResource(R.string.save_to_cookbook_desc)
                            },
                            tint = bookmarkTint,
                            modifier = Modifier.scale(bookmarkScale)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onStartCooking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .tvFocusable("btn_start_cooking_bottom", shape = RoundedCornerShape(16.dp), onClick = onStartCooking)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_start_cooking_caps),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("recipe_detail_list"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Hero Image with scrollable badges
            item {
                val isTvHero = LocalIsTvDevice.current || context.isTvDevice()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTvHero) 200.dp else 280.dp)
                        .background(PolishHeroCardDark)
                ) {
                    if (recipe.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(recipe.thumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = recipe.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestaurantMenu,
                                contentDescription = recipe.name,
                                tint = PolishGoldAccent.copy(alpha = 0.55f),
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }

                    // Cinematic Gradient overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0x55140A06),
                                        Color(0xEE1E100A)
                                    ),
                                    startY = 50f
                                )
                            )
                    )

                    // Horizontally scrollable badges row (never clips on narrow screens)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (recipe.isCustom) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cookbook_badge_my_recipe).uppercase(),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (recipe.isCustom && !recipe.sourceUrl.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("badge_detail_imported")
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_imported_recipe).uppercase(),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = localizedCategoryName(recipe.category).uppercase(),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Surface(
                            color = Color(0xAA1E100A),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = PolishGoldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.prep_time_minutes_format, recipe.prepTimeMinutes),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            color = Color(0xAA1E100A),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = null,
                                    tint = PolishGoldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = localizedDifficultyName(recipe.difficulty),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (recipe.nutrition != null && recipe.nutrition.calories > 0) {
                            Surface(
                                color = Color(0xAA1E100A),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = stringResource(R.string.calories_desc),
                                        tint = PolishGoldAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.calories_kcal_format, recipe.nutrition.calories),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (recipe.area.isNotBlank()) {
                            Surface(
                                color = Color(0xAA1E100A),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = localizedAreaName(recipe.area),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Recipe Title & Tags
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (latestRating > 0 || cookCount > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        RecipeRatingSummaryBadge(
                            rating = latestRating,
                            cookCount = cookCount,
                            modifier = Modifier.testTag("detail_rating_badge")
                        )
                    }

                    if (recipe.tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            recipe.tags.forEach { tag ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = "#$tag",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Visual Nutritional Breakdown (displayed only when available from API)
            recipe.nutrition?.let { nutritionData ->
                item {
                    NutritionVisualizer(
                        nutrition = nutritionData,
                        servings = currentServings,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (onOpenDietaryProfile != null || !dietaryProfile.isEmpty || appliedSwaps.isNotEmpty()) {
                item {
                    val swapsByKey = remember(appliedSwaps) {
                        appliedSwaps.associate { it.ingredientKey to it.replacementName }
                    }
                    val dietaryAnalysis = remember(recipe, dietaryProfile, swapsByKey) {
                        DietarySwapEngine.analyzeRecipe(recipe, dietaryProfile, swapsByKey)
                    }
                    RecipeDietaryBanner(
                        profile = dietaryProfile,
                        analysis = dietaryAnalysis,
                        appliedSwaps = appliedSwaps,
                        onConfigureProfile = { onOpenDietaryProfile?.invoke() },
                        onApplySwap = { originalName, swap -> onApplySwap?.invoke(originalName, swap) },
                        onRevertSwap = { originalName -> onRevertSwap?.invoke(originalName) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Ingredients header + Serving Scaler & Imperial/Metric Unit Toggle
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.ingredients_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (activeCheckedSet.isNotEmpty()) {
                                stringResource(
                                    R.string.ingredients_checked_progress,
                                    activeCheckedSet.size,
                                    recipe.ingredients.size
                                )
                            } else {
                                stringResource(R.string.ingredients_subtitle, recipe.ingredients.size)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeCheckedSet.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ServingScaler(
                            currentServings = currentServings,
                            onServingsChange = onServingsChange
                        )

                        MeasurementUnitToggle(
                            selectedSystem = measurementSystem,
                            onSystemChange = onMeasurementSystemChange
                        )

                        Surface(
                            onClick = onOpenChefAssistant,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable("btn_detail_chef_swaps", shape = RoundedCornerShape(20.dp), onClick = onOpenChefAssistant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.btn_ask_chef_pill),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (onStartHandsFreeCook != null) {
                            val handsFreeDesc = stringResource(R.string.btn_detail_hands_free_cook_desc)
                            Surface(
                                onClick = onStartHandsFreeCook,
                                color = if (voiceCommandsEnabled) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (voiceCommandsEnabled) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                                    }
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .semantics { contentDescription = handsFreeDesc }
                                    .tvFocusable(
                                        tag = "btn_detail_hands_free_cook",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = onStartHandsFreeCook
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = if (voiceCommandsEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.btn_detail_hands_free_cook),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (voiceCommandsEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (onScheduleMeal != null) {
                            Surface(
                                onClick = { showPlanMealSheet = true },
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable(
                                        tag = "btn_detail_plan_meal",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = { showPlanMealSheet = true }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.btn_plan_meal_pill),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (onEditRecipe != null) {
                            val isCustom = recipe.isCustom
                            val pillTag = if (isCustom) "btn_detail_edit_recipe" else "btn_detail_customize_copy"
                            val pillLabel = if (isCustom) {
                                stringResource(R.string.btn_detail_edit_recipe)
                            } else {
                                stringResource(R.string.btn_detail_customize_copy)
                            }
                            Surface(
                                onClick = onEditRecipe,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable(
                                        tag = pillTag,
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = onEditRecipe
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCustom) Icons.Default.Edit else Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = pillLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        val validSourceUrl = remember(recipe.sourceUrl) {
                            RecipeImportParser.normalizeAndValidateUrl(recipe.sourceUrl.orEmpty())
                        }
                        if (validSourceUrl != null) {
                            val openSourceDesc = stringResource(R.string.btn_detail_open_source_desc)
                            val openSourceAction: () -> Unit = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(validSourceUrl)))
                                } catch (_: Exception) {}
                            }
                            Surface(
                                onClick = openSourceAction,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .semantics { contentDescription = openSourceDesc }
                                    .tvFocusable(
                                        tag = "btn_detail_open_source",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = openSourceAction
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInBrowser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.btn_detail_open_source),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (onLogCook != null) {
                            Surface(
                                onClick = { showLogCookDialog = true },
                                color = PolishGoldAccent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, PolishGoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable(
                                        tag = "btn_detail_log_cook",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = { showLogCookDialog = true }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = PolishGoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.btn_detail_log_cook),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (onToggleCollection != null) {
                            val collectionPillLabel = if (assignedCollectionIds.isNotEmpty()) {
                                stringResource(R.string.btn_detail_collections_count, assignedCollectionIds.size)
                            } else {
                                stringResource(R.string.btn_detail_collections)
                            }
                            Surface(
                                onClick = { showAssignCollectionsDialog = true },
                                color = if (assignedCollectionIds.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (assignedCollectionIds.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    }
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable(
                                        tag = "btn_detail_collections",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = { showAssignCollectionsDialog = true }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = if (assignedCollectionIds.isNotEmpty()) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = collectionPillLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (assignedCollectionIds.isNotEmpty()) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (recipe.ingredients.isNotEmpty()) {
                            val inPantryCount = remember(recipe.ingredients, pantryNormalizedKeys) {
                                recipe.ingredients.count {
                                    GroceryLogic.normalizeIngredientKey(it.name) in pantryNormalizedKeys
                                }
                            }
                            val missingCount = remember(recipe.ingredients, activeCheckedSet, pantryNormalizedKeys) {
                                recipe.ingredients.indices.count { idx ->
                                    idx !in activeCheckedSet &&
                                        GroceryLogic.normalizeIngredientKey(recipe.ingredients[idx].name) !in pantryNormalizedKeys
                                }
                            }
                            val allReady = missingCount == 0
                            val groceryPillLabel = when {
                                allReady -> stringResource(R.string.btn_all_ingredients_ready)
                                activeCheckedSet.isNotEmpty() || inPantryCount > 0 -> stringResource(R.string.btn_add_missing_to_grocery, missingCount)
                                else -> stringResource(R.string.btn_add_all_to_grocery, recipe.ingredients.size)
                            }
                            if (inPantryCount > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("badge_detail_pantry_summary")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.detail_pantry_progress_format,
                                                inPantryCount,
                                                recipe.ingredients.size
                                            ),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = onAddIngredientsToGrocery,
                                enabled = !allReady,
                                color = if (allReady) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (allReady) {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    }
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable(
                                        tag = "btn_detail_add_to_grocery",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = { if (!allReady) onAddIngredientsToGrocery() }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (allReady) Icons.Default.Check else Icons.Default.ShoppingCart,
                                        contentDescription = null,
                                        tint = if (allReady) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = groceryPillLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (allReady) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ingredients checklist with smooth color feedback, live unit conversion, and grocery list status
            itemsIndexed(recipe.ingredients) { index, item ->
                val isChecked = activeCheckedSet.contains(index)
                val normalizedKey = remember(item.name) { GroceryLogic.normalizeIngredientKey(item.name) }
                val appliedSwap = remember(appliedSwaps, normalizedKey) {
                    appliedSwaps.firstOrNull { it.ingredientKey == normalizedKey }
                }
                val displayName = appliedSwap?.replacementName ?: item.name
                val displayKey = remember(displayName) { GroceryLogic.normalizeIngredientKey(displayName) }
                val isInGroceryList = displayKey in groceryNormalizedKeys || normalizedKey in groceryNormalizedKeys
                val isInPantry = displayKey in pantryNormalizedKeys || normalizedKey in pantryNormalizedKeys
                val scaledMeasure = remember(item.measure, servingMultiplier, measurementSystem) {
                    item.formatMeasure(servingMultiplier, measurementSystem)
                }
                val cardBg by animateColorAsState(
                    targetValue = if (isChecked) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    animationSpec = tween(200),
                    label = "ingredientBg"
                )
                val toggleCheck: () -> Unit = { handleToggleIngredient(index) }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(
                            width = 1.dp,
                            color = if (isChecked) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = toggleCheck)
                        .tvFocusable("ingredient_item_$index", shape = RoundedCornerShape(14.dp), onClick = toggleCheck),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { handleToggleIngredient(index) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                checkmarkColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (isChecked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (appliedSwap != null && !isChecked) {
                                Text(
                                    text = stringResource(R.string.dietary_swapped_from, appliedSwap.originalName),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if ((isInPantry || isInGroceryList) && !isChecked) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isInPantry) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.badge_in_pantry),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (isInGroceryList) {
                                        Text(
                                            text = stringResource(R.string.badge_in_grocery_list),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        if (scaledMeasure.isNotBlank()) {
                            Surface(
                                color = if (isChecked) Color.Transparent else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                AnimatedContent(
                                    targetState = scaledMeasure,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    },
                                    label = "ingredientMeasureAnim"
                                ) { measureText ->
                                    Text(
                                        text = measureText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isChecked) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (!isChecked) {
                            val addSingleAction = { onAddSingleIngredientToGrocery(item) }
                            IconButton(
                                onClick = addSingleAction,
                                modifier = Modifier.tvFocusable(
                                    tag = "btn_add_single_grocery_$index",
                                    shape = CircleShape,
                                    onClick = addSingleAction
                                )
                            ) {
                                Icon(
                                    imageVector = if (isInGroceryList) Icons.Default.ShoppingCart else Icons.Default.AddShoppingCart,
                                    contentDescription = stringResource(R.string.btn_add_single_grocery_desc, item.name),
                                    tint = if (isInGroceryList) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Chef's Personal Notes Section (tappable card body + AnimatedVisibility)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(
                            width = 1.dp,
                            color = if (isEditingNotes) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(enabled = !isEditingNotes) { isEditingNotes = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.personal_notes_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            val toggleNotesAction = {
                                if (isEditingNotes) {
                                    onSaveNotes()
                                    isEditingNotes = false
                                } else {
                                    isEditingNotes = true
                                }
                            }
                            IconButton(
                                onClick = toggleNotesAction,
                                modifier = Modifier.tvFocusable(
                                    tag = "btn_edit_notes_toggle",
                                    shape = CircleShape,
                                    onClick = toggleNotesAction
                                )
                            ) {
                                Icon(
                                    imageVector = if (isEditingNotes) Icons.Default.Check else Icons.Default.EditNote,
                                    contentDescription = if (isEditingNotes) {
                                        stringResource(R.string.save_notes_desc)
                                    } else {
                                        stringResource(R.string.edit_notes_desc)
                                    },
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isEditingNotes,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = userNotesDraft,
                                    onValueChange = onNotesDraftChange,
                                    placeholder = { Text(stringResource(R.string.notes_placeholder)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val saveNotesAction = {
                                    onSaveNotes()
                                    isEditingNotes = false
                                }
                                Button(
                                    onClick = saveNotesAction,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .tvFocusable("btn_save_notes", shape = RoundedCornerShape(10.dp), onClick = saveNotesAction)
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_save_notes),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = !isEditingNotes,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(120))
                        ) {
                            Text(
                                text = if (userNotesDraft.isNotBlank()) {
                                    userNotesDraft
                                } else {
                                    stringResource(R.string.notes_empty_text)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (userNotesDraft.isNotBlank()) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }

            // Steps overview header
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.step_by_step_instructions_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.steps_count, recipe.steps.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.tap_step_to_cook_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tappable step cards that jump straight into Cook Mode at that step
            itemsIndexed(recipe.steps) { index, step ->
                val jumpToStepAction = { onStartCookingAtStep(index) }
                Card(
                    onClick = jumpToStepAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .tvFocusable("step_overview_$index", shape = RoundedCornerShape(16.dp), onClick = jumpToStepAction),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${step.stepNumber}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.instruction.ifBlank { stringResource(R.string.default_cook_instruction) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 22.sp
                            )

                            if (step.timerSeconds != null && step.timerSeconds > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.timer_min_format, step.timerSeconds / 60),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.btn_start_cooking),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showPlanMealSheet && onScheduleMeal != null) {
        PlanMealBottomSheet(
            recipe = recipe,
            initialServings = currentServings,
            onDismiss = { showPlanMealSheet = false },
            onConfirmPlan = { dateKey, slot, servings ->
                showPlanMealSheet = false
                onScheduleMeal(dateKey, slot, servings)
            }
        )
    }

    if (showDeleteCustomDialog && onDeleteCustomRecipe != null) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomDialog = false },
            title = { Text(stringResource(R.string.editor_delete_confirm_title)) },
            text = { Text(stringResource(R.string.editor_delete_confirm_message, recipe.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteCustomDialog = false
                        onDeleteCustomRecipe()
                    },
                    modifier = Modifier.testTag("btn_detail_confirm_delete")
                ) {
                    Text(
                        text = stringResource(R.string.editor_delete_recipe_btn),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (showLogCookDialog && onLogCook != null) {
        LogCookDialog(
            recipeName = recipe.name,
            initialRating = if (latestRating in 1..5) latestRating else 5,
            onConfirm = { rating, notes ->
                showLogCookDialog = false
                onLogCook(rating, notes)
            },
            onDismiss = { showLogCookDialog = false }
        )
    }

    if (showAssignCollectionsDialog && onToggleCollection != null) {
        AssignCollectionsDialog(
            recipeName = recipe.name,
            collections = collections,
            assignedCollectionIds = assignedCollectionIds,
            onToggleCollection = onToggleCollection,
            onCreateCollection = { name -> onCreateCollectionAndAssign?.invoke(name) },
            onDismiss = { showAssignCollectionsDialog = false }
        )
    }
}
