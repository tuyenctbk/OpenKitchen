package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Recipe
import com.example.ui.components.RecipeCard
import com.example.ui.components.RecipeCardSkeleton
import com.example.ui.components.categoryIconFor
import com.example.ui.components.localizedCategoryName
import com.example.ui.components.tvFocusable

data class CategoryFilterItem(
    val name: String,
    val icon: ImageVector,
    val labelRes: Int
)

val FILTER_CATEGORIES = listOf(
    CategoryFilterItem("Breakfast", categoryIconFor("Breakfast"), R.string.category_breakfast),
    CategoryFilterItem("Vegan", categoryIconFor("Vegan"), R.string.category_vegan),
    CategoryFilterItem("Quick Meals", categoryIconFor("Quick Meals"), R.string.category_quick_meals),
    CategoryFilterItem("Vegetarian", categoryIconFor("Vegetarian"), R.string.category_vegetarian),
    CategoryFilterItem("Pasta", categoryIconFor("Pasta"), R.string.category_pasta),
    CategoryFilterItem("Seafood", categoryIconFor("Seafood"), R.string.category_seafood),
    CategoryFilterItem("Dessert", categoryIconFor("Dessert"), R.string.category_dessert),
    CategoryFilterItem("Chicken", categoryIconFor("Chicken"), R.string.category_chicken),
    CategoryFilterItem("Beef", categoryIconFor("Beef"), R.string.category_beef)
)

data class TimeFilterItem(
    val minutes: Int?,
    val labelRes: Int
)

val TIME_FILTERS = listOf(
    TimeFilterItem(null, R.string.any_time),
    TimeFilterItem(15, R.string.max_time_15),
    TimeFilterItem(25, R.string.max_time_25),
    TimeFilterItem(35, R.string.max_time_35),
    TimeFilterItem(45, R.string.max_time_45)
)

data class DietFilterItem(
    val value: String?,
    val labelRes: Int
)

val DIET_FILTERS = listOf(
    DietFilterItem(null, R.string.all_diets),
    DietFilterItem("Vegan", R.string.diet_vegan),
    DietFilterItem("Vegetarian", R.string.diet_vegetarian),
    DietFilterItem("Gluten-Free", R.string.diet_gluten_free)
)

@Composable
fun CategoryFilterScreen(
    selectedCategory: String,
    selectedMaxTime: Int?,
    selectedDiet: String?,
    searchQuery: String,
    recipes: List<Recipe>,
    savedIds: Set<String>,
    isLoading: Boolean,
    onCategorySelected: (String) -> Unit,
    onMaxTimeSelected: (Int?) -> Unit,
    onDietSelected: (String?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    onBookmarkToggle: (Recipe) -> Unit,
    onClearFilters: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val localizedCategory = localizedCategoryName(selectedCategory)
    val hasActiveSubFilters = selectedMaxTime != null || selectedDiet != null || searchQuery.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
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
                        text = stringResource(R.string.category_filter_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.category_filter_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .wrapContentSize()
                        .defaultMinSize(minHeight = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        AnimatedContent(
                            targetState = recipes.size,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            },
                            label = "dishCountAnim"
                        ) { count ->
                            Text(
                                text = stringResource(R.string.dishes_count, count),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Search Bar for within filtered category
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = {
                Text(
                    text = stringResource(R.string.filter_in_category_placeholder, localizedCategory),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChanged("") },
                        modifier = Modifier.tvFocusable(
                            tag = "btn_filter_clear_search",
                            shape = CircleShape,
                            onClick = { onSearchQueryChanged("") }
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.clear_content_description),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .tvFocusable("filter_search_input", shape = RoundedCornerShape(20.dp))
        )

        // Main Categories Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FILTER_CATEGORIES.forEach { item ->
                val isSelected = selectedCategory.equals(item.name, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(item.name) },
                    label = {
                        Text(
                            text = stringResource(item.labelRes),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = if (isSelected) null else FilterChipDefaults.filterChipBorder(
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        enabled = true,
                        selected = false
                    ),
                    modifier = Modifier.tvFocusable(
                        tag = "category_chip_${item.name}",
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onCategorySelected(item.name) }
                    )
                )
            }
        }

        // Prep Time Sub-filters Row (clickable on both touch & TV D-pad)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = stringResource(R.string.prep_time_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )

            TIME_FILTERS.forEach { filterItem ->
                val isSelected = selectedMaxTime == filterItem.minutes
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    animationSpec = tween(200),
                    label = "timeChipBg"
                )
                val chipText by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(200),
                    label = "timeChipText"
                )

                Surface(
                    onClick = { onMaxTimeSelected(filterItem.minutes) },
                    color = chipBg,
                    shape = RoundedCornerShape(10.dp),
                    border = if (isSelected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    },
                    modifier = Modifier
                        .wrapContentSize()
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "time_chip_${filterItem.minutes ?: "any"}",
                            shape = RoundedCornerShape(10.dp),
                            onClick = { onMaxTimeSelected(filterItem.minutes) }
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(filterItem.labelRes),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = chipText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Diet Preference Sub-filters Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Eco,
                contentDescription = stringResource(R.string.all_diets),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )

            DIET_FILTERS.forEach { dietItem ->
                val isSelected = selectedDiet.equals(dietItem.value, ignoreCase = true) ||
                    (selectedDiet == null && dietItem.value == null)
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    animationSpec = tween(200),
                    label = "dietChipBg"
                )
                val chipText by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(200),
                    label = "dietChipText"
                )

                Surface(
                    onClick = { onDietSelected(dietItem.value) },
                    color = chipBg,
                    shape = RoundedCornerShape(10.dp),
                    border = if (isSelected) {
                        BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    },
                    modifier = Modifier
                        .wrapContentSize()
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "diet_chip_${dietItem.value ?: "all"}",
                            shape = RoundedCornerShape(10.dp),
                            onClick = { onDietSelected(dietItem.value) }
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(dietItem.labelRes),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = chipText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Recipes Grid or Shimmer Skeletons
        if (isLoading) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 250.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false
            ) {
                items(6) {
                    RecipeCardSkeleton(cardWidth = 260.dp, cardHeight = 210.dp)
                }
            }
        } else if (recipes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FilterAltOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.no_recipes_found_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.no_recipes_found_filter_desc, localizedCategory),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (hasActiveSubFilters) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onClearFilters,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable("btn_clear_filters", shape = RoundedCornerShape(14.dp), onClick = onClearFilters)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_clear_filters),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 250.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    RecipeCard(
                        recipe = recipe,
                        isBookmarked = savedIds.contains(recipe.id),
                        onClick = { onRecipeClick(recipe) },
                        onBookmarkToggle = { onBookmarkToggle(recipe) },
                        cardWidth = 260.dp,
                        cardHeight = 210.dp,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}
