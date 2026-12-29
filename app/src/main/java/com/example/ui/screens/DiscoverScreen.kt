package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Recipe
import com.example.ui.components.HeroBannerSkeleton
import com.example.ui.components.LocalIsTvDevice
import com.example.ui.components.RecipeCard
import com.example.ui.components.RecipeCarouselSkeletonRow
import com.example.ui.components.categoryIconFor
import com.example.ui.components.isTvDevice
import com.example.ui.components.localizedCategoryName
import androidx.compose.runtime.remember
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryItemEntity
import com.example.data.model.PantryRescueEngine
import com.example.data.model.UserDietaryProfile
import com.example.ui.components.DiscoverPantryRescueBanner
import com.example.ui.components.localizedDifficultyName
import com.example.ui.components.tvFocusable
import com.example.ui.theme.PolishGoldAccent
import com.example.ui.theme.PolishHeroCardDark
import com.example.ui.viewmodel.RecipeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    state: RecipeUiState,
    savedRecipeIds: Set<String>,
    onRecipeClick: (Recipe) -> Unit,
    onStartCooking: (Recipe) -> Unit,
    onCategorySelect: (String) -> Unit,
    onBookmarkToggle: (Recipe) -> Unit,
    onSurpriseMe: () -> Unit,
    onRefresh: () -> Unit = {},
    onOpenCookbook: (() -> Unit)? = null,
    onSearchClick: (() -> Unit)? = null,
    onOpenFilterScreen: (() -> Unit)? = null,
    onOpenChefAssistant: () -> Unit = {},
    onOpenPantryMatch: () -> Unit = {},
    pantryItems: List<PantryItemEntity> = emptyList(),
    pantryAlertPreferences: PantryAlertPreferencesEntity = PantryAlertPreferencesEntity(),
    savedRecipesForRescue: List<Recipe> = emptyList(),
    dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
    appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
    onOpenPantryExpiring: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val heroRecipe = state.featuredRecipes.firstOrNull()
    val pantryHealth = remember(pantryItems, pantryAlertPreferences.warningWindowDays) {
        PantryRescueEngine.summarizeHealth(pantryItems, pantryAlertPreferences.warningWindowDays)
    }
    val topRescueMatch = remember(
        pantryItems,
        savedRecipesForRescue,
        state.featuredRecipes,
        state.quickRecipes,
        pantryAlertPreferences,
        dietaryProfile,
        appliedSwaps
    ) {
        if (pantryItems.isEmpty()) {
            null
        } else {
            val candidates = (savedRecipesForRescue + state.featuredRecipes + state.quickRecipes).distinctBy { it.id }
            val swapsMap = appliedSwaps.groupBy { it.recipeId }
                .mapValues { (_, list) -> list.associate { it.ingredientKey to it.replacementName } }
            PantryRescueEngine.rankRescueRecipes(
                pantryItems = pantryItems,
                candidateRecipes = candidates,
                warningWindowDays = pantryAlertPreferences.warningWindowDays,
                dietaryProfile = dietaryProfile,
                swapsByRecipeId = swapsMap,
                preferDietaryCompatible = pantryAlertPreferences.preferDietaryCompatible,
                maxResults = 1
            ).firstOrNull()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 600.dp

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 20.dp)
            ) {
                // Top Header
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 16.dp,
                                vertical = if (isWide) 8.dp else 12.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 14.dp)
                    ) {
                    // Title and Surprise Dish Quick Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.kitchen_open_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.home_headline),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onOpenChefAssistant,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusable(
                                        tag = "btn_header_chef_ai",
                                        shape = CircleShape,
                                        onClick = onOpenChefAssistant
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = stringResource(R.string.chef_ai_open_desc),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onSurpriseMe,
                                enabled = !state.isSurpriseLoading,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusable(
                                        tag = "btn_header_surprise",
                                        shape = CircleShape,
                                        onClick = onSurpriseMe
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (state.isSurpriseLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Casino,
                                            contentDescription = stringResource(R.string.btn_surprise_dish),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Clickable Pill Search Bar (works on touch + TV D-pad)
                            Surface(
                                onClick = { onSearchClick?.invoke() },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(28.dp),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .tvFocusable(
                                        tag = "search_bar_pill",
                                        shape = RoundedCornerShape(28.dp),
                                        onClick = onSearchClick
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.nav_search),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.search_placeholder),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Smart Sous-Chef & Pantry Match Entry Banner
                            Surface(
                                onClick = onOpenPantryMatch,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(54.dp)
                                    .tvFocusable(
                                        tag = "card_discover_chef_pantry",
                                        shape = RoundedCornerShape(20.dp),
                                        onClick = onOpenPantryMatch
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.discover_pantry_chef_card_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(R.string.discover_pantry_chef_card_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = stringResource(R.string.chef_ai_open_desc),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Clickable Pill Search Bar (works on touch + TV D-pad)
                        Surface(
                            onClick = { onSearchClick?.invoke() },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .tvFocusable(
                                    tag = "search_bar_pill",
                                    shape = RoundedCornerShape(28.dp),
                                    onClick = onSearchClick
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = stringResource(R.string.nav_search),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Smart Sous-Chef & Pantry Match Entry Banner
                        Surface(
                            onClick = onOpenPantryMatch,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .tvFocusable(
                                    tag = "card_discover_chef_pantry",
                                    shape = RoundedCornerShape(20.dp),
                                    onClick = onOpenPantryMatch
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.discover_pantry_chef_card_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.discover_pantry_chef_card_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = stringResource(R.string.chef_ai_open_desc),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Smart Pantry Rescue & Expiry Alert Banner (hidden when no pantry items/alerts)
                    DiscoverPantryRescueBanner(
                        healthSummary = pantryHealth,
                        topMatch = topRescueMatch,
                        alertsEnabled = pantryAlertPreferences.alertsEnabled,
                        onOpenPantryExpiring = onOpenPantryExpiring,
                        onOpenRecipe = onRecipeClick
                    )
                }
            }

            // Category & Dietary Preference Filter System
            if (state.categories.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.browse_category_diet_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = stringResource(R.string.browse_category_diet_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (onOpenFilterScreen != null) {
                                Surface(
                                    onClick = onOpenFilterScreen,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .wrapContentSize()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .tvFocusable(
                                            tag = "btn_open_full_filter",
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = onOpenFilterScreen
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterAlt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.all_filters),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.categories.forEach { category ->
                                val isSelected = category.strCategory.equals(state.selectedCategory, ignoreCase = true)
                                val categoryIcon = categoryIconFor(category.strCategory)
                                val displayName = localizedCategoryName(category.strCategory)

                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onCategorySelect(category.strCategory) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = categoryIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = displayName,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    border = if (isSelected) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.tvFocusable(
                                        tag = "chip_cat_${category.strCategory}",
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = { onCategorySelect(category.strCategory) }
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Hero Spotlight Card, Shimmer Skeleton, or Offline/Retry Card
            item {
                when {
                    heroRecipe != null -> {
                        FeaturedHeroBanner(
                            recipe = heroRecipe,
                            isSurpriseLoading = state.isSurpriseLoading,
                            onViewRecipe = { onRecipeClick(heroRecipe) },
                            onStartCooking = { onStartCooking(heroRecipe) },
                            onSurpriseMe = onSurpriseMe,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                    state.isLoading -> {
                        HeroBannerSkeleton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                    else -> {
                        OfflineRetryBanner(
                            onRetry = onRefresh,
                            onOpenCookbook = onOpenCookbook,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // Section 1: Selected Category Showcase (with smooth crossfade on category change)
            item {
                val localizedSelected = localizedCategoryName(state.selectedCategory)
                AnimatedContent(
                    targetState = Triple(localizedSelected, state.isCategoryLoading, state.categoryRecipes),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                    },
                    label = "categoryCarouselAnim"
                ) { (catTitle, loading, list) ->
                    RecipeCarouselSection(
                        title = stringResource(R.string.popular_in_category, catTitle),
                        subtitle = stringResource(R.string.popular_in_category_subtitle),
                        recipes = list,
                        savedIds = savedRecipeIds,
                        isLoading = loading,
                        onRecipeClick = onRecipeClick,
                        onBookmarkToggle = onBookmarkToggle
                    )
                }
            }

            // Section 2: Quick Weeknight Dinners (<= 25 mins)
            if (state.quickRecipes.isNotEmpty() || state.isLoading) {
                item {
                    RecipeCarouselSection(
                        title = stringResource(R.string.quick_easy_dinners_title),
                        subtitle = stringResource(R.string.quick_easy_dinners_subtitle),
                        recipes = state.quickRecipes,
                        savedIds = savedRecipeIds,
                        isLoading = state.isLoading,
                        onRecipeClick = onRecipeClick,
                        onBookmarkToggle = onBookmarkToggle
                    )
                }
            }

            // Section 3: Healthy & Fresh
            if (state.healthyRecipes.isNotEmpty() || state.isLoading) {
                item {
                    RecipeCarouselSection(
                        title = stringResource(R.string.healthy_fresh_title),
                        subtitle = stringResource(R.string.healthy_fresh_subtitle),
                        recipes = state.healthyRecipes,
                        savedIds = savedRecipeIds,
                        isLoading = state.isLoading,
                        onRecipeClick = onRecipeClick,
                        onBookmarkToggle = onBookmarkToggle
                    )
                }
            }

            // Section 4: All Featured Spotlight
            if (state.featuredRecipes.isNotEmpty() || state.isLoading) {
                item {
                    RecipeCarouselSection(
                        title = stringResource(R.string.recent_finds_title),
                        subtitle = stringResource(R.string.recent_finds_subtitle),
                        recipes = state.featuredRecipes,
                        savedIds = savedRecipeIds,
                        isLoading = state.isLoading,
                        onRecipeClick = onRecipeClick,
                        onBookmarkToggle = onBookmarkToggle
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun OfflineRetryBanner(
    onRetry: () -> Unit,
    onOpenCookbook: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.offline_recipes_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.offline_recipes_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_offline_retry", shape = RoundedCornerShape(14.dp), onClick = onRetry)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_retry),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (onOpenCookbook != null) {
                    OutlinedButton(
                        onClick = onOpenCookbook,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_offline_cookbook", shape = RoundedCornerShape(14.dp), onClick = onOpenCookbook)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.nav_cookbook),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeaturedHeroBanner(
    recipe: Recipe,
    isSurpriseLoading: Boolean = false,
    onViewRecipe: () -> Unit,
    onStartCooking: () -> Unit,
    onSurpriseMe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = LocalIsTvDevice.current || context.isTvDevice()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isTv) 286.dp else 308.dp)
            .clickable(enabled = !isTv, onClick = onViewRecipe),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = PolishHeroCardDark),
        border = BorderStroke(1.dp, PolishGoldAccent.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Hero Image
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(recipe.thumbnailUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = recipe.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Warm Espresso Cinematic Gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x33140A06),
                                Color(0x661E100A),
                                Color(0xF0140A06)
                            )
                        )
                    )
            )

            // Top-left Frosted Glass Tag: "DAILY SPECIAL"
            Surface(
                color = Color(0x52140A06),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PolishGoldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.daily_special_tag),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PolishGoldAccent,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            // Content at Bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 25.sp,
                        lineHeight = 31.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Meta row with warm gold accents
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = PolishGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.prep_time_minutes_format, recipe.prepTimeMinutes),
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = PolishGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = localizedDifficultyName(recipe.difficulty),
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = "•",
                        color = Color.White.copy(alpha = 0.5f)
                    )

                    Text(
                        text = localizedCategoryName(recipe.category),
                        color = PolishGoldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStartCooking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_hero_start_cooking",
                                shape = RoundedCornerShape(14.dp),
                                onClick = onStartCooking
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_start_cooking),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Button(
                        onClick = onViewRecipe,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xCC2C160E),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_hero_view_recipe",
                                shape = RoundedCornerShape(14.dp),
                                onClick = onViewRecipe
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_view_details),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = onSurpriseMe,
                        enabled = !isSurpriseLoading,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_hero_surprise",
                                shape = RoundedCornerShape(14.dp),
                                onClick = onSurpriseMe
                            )
                    ) {
                        if (isSurpriseLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Casino,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_surprise_dish),
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecipeCarouselSection(
    title: String,
    subtitle: String,
    recipes: List<Recipe>,
    savedIds: Set<String>,
    onRecipeClick: (Recipe) -> Unit,
    onBookmarkToggle: (Recipe) -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            RecipeCarouselSkeletonRow(itemCount = 4)
        } else if (recipes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_recipes_in_section),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    RecipeCard(
                        recipe = recipe,
                        isBookmarked = savedIds.contains(recipe.id),
                        onClick = { onRecipeClick(recipe) },
                        onBookmarkToggle = { onBookmarkToggle(recipe) }
                    )
                }
            }
        }
    }
}
