package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.AppliedIngredientSwapEntity
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryExpiryStatus
import com.example.data.local.PantryFilter
import com.example.data.local.PantryItemEntity
import com.example.data.local.PantryRescueLogEntity
import com.example.data.model.GroceryAisle
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.data.model.PantryRescueEngine
import com.example.data.model.PantryRescueMatch
import com.example.data.model.Recipe
import com.example.data.model.UserDietaryProfile
import com.example.ui.screens.aisleIcon
import com.example.ui.screens.aisleLabelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantryContent(
    items: List<PantryItemEntity>,
    activeFilter: PantryFilter,
    measurementSystem: MeasurementSystem,
    candidateRecipes: List<Recipe>,
    onFilterChange: (PantryFilter) -> Unit,
    onAddQuickItem: (String) -> Unit,
    onToggleLowStock: (PantryItemEntity) -> Unit,
    onUpdateExpiry: (Long, String?) -> Unit,
    onRestockToGrocery: (PantryItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onOpenRecipe: (Recipe) -> Unit,
    onOpenChefPantryMatch: () -> Unit,
    onSwitchToShoppingList: () -> Unit,
    alertPreferences: PantryAlertPreferencesEntity = PantryAlertPreferencesEntity(),
    rescueLogs: List<PantryRescueLogEntity> = emptyList(),
    dietaryProfile: UserDietaryProfile = UserDietaryProfile(),
    appliedSwaps: List<AppliedIngredientSwapEntity> = emptyList(),
    onMarkRescued: (PantryItemEntity) -> Unit = { onDeleteItem(it.id) },
    onDiscardItem: (PantryItemEntity) -> Unit = { onDeleteItem(it.id) },
    onOpenAlertSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var quickAddText by rememberSaveable { mutableStateOf("") }
    var expiryEditingItem by remember { mutableStateOf<PantryItemEntity?>(null) }

    val warningWindow = alertPreferences.warningWindowDays
    val healthSummary = remember(items, warningWindow) {
        PantryRescueEngine.summarizeHealth(items, warningWindow)
    }
    val rescueStats = remember(rescueLogs) {
        PantryRescueEngine.computeStats(rescueLogs)
    }
    val expiringCount = healthSummary.urgentCount
    val lowStockCount = healthSummary.lowStockCount

    val filteredItems = remember(items, activeFilter, warningWindow) {
        when (activeFilter) {
            PantryFilter.ALL -> items
            PantryFilter.EXPIRING_SOON -> items.filter {
                val status = PantryDateUtils.expiryStatus(it.expiryDateKey, warningWindowDays = warningWindow)
                status == PantryExpiryStatus.EXPIRED || status == PantryExpiryStatus.EXPIRING_SOON
            }
            PantryFilter.LOW_STOCK -> items.filter { it.isLowStock }
        }
    }

    val groupedByAisle = remember(filteredItems, warningWindow) {
        filteredItems
            .groupBy { GroceryAisle.fromStoredName(it.aisle) }
            .entries
            .sortedBy { it.key.sortOrder }
            .map { (aisle, aisleItems) ->
                aisle to aisleItems.sortedWith(
                    compareByDescending<PantryItemEntity> {
                        PantryDateUtils.expiryStatus(it.expiryDateKey, warningWindowDays = warningWindow) == PantryExpiryStatus.EXPIRED
                    }.thenByDescending {
                        PantryDateUtils.expiryStatus(it.expiryDateKey, warningWindowDays = warningWindow) == PantryExpiryStatus.EXPIRING_SOON
                    }.thenByDescending { it.isLowStock }
                        .thenBy { it.name.lowercase() }
                )
            }
    }

    val swapsByRecipeId = remember(appliedSwaps) {
        appliedSwaps.groupBy { it.recipeId }
            .mapValues { (_, list) -> list.associate { it.ingredientKey to it.replacementName } }
    }

    val recipeMatches = remember(
        items,
        candidateRecipes,
        warningWindow,
        dietaryProfile,
        swapsByRecipeId,
        alertPreferences.preferDietaryCompatible
    ) {
        PantryRescueEngine.rankRescueRecipes(
            pantryItems = items,
            candidateRecipes = candidateRecipes,
            warningWindowDays = warningWindow,
            dietaryProfile = dietaryProfile,
            swapsByRecipeId = swapsByRecipeId,
            preferDietaryCompatible = alertPreferences.preferDietaryCompatible,
            maxResults = 10
        )
    }

    val submitQuickAdd: () -> Unit = {
        val cleaned = quickAddText.trim()
        if (cleaned.isNotBlank()) {
            cleaned.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { part ->
                onAddQuickItem(part)
            }
            quickAddText = ""
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Quick Add Pantry Input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickAddText,
                onValueChange = { quickAddText = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.pantry_quick_add_placeholder),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitQuickAdd() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pantry_quick_add_input")
            )

            Surface(
                onClick = submitQuickAdd,
                enabled = quickAddText.isNotBlank(),
                color = if (quickAddText.isNotBlank()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusable("btn_pantry_quick_add", shape = CircleShape, onClick = submitQuickAdd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.pantry_quick_add_desc),
                        tint = if (quickAddText.isNotBlank()) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (items.isNotEmpty()) {
            // Filter Chips Row
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeFilter == PantryFilter.ALL,
                    onClick = { onFilterChange(PantryFilter.ALL) },
                    label = {
                        Text(
                            text = stringResource(R.string.pantry_filter_all, items.size),
                            fontSize = 12.sp,
                            fontWeight = if (activeFilter == PantryFilter.ALL) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.tvFocusable(
                        tag = "chip_pantry_all",
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onFilterChange(PantryFilter.ALL) }
                    )
                )

                FilterChip(
                    selected = activeFilter == PantryFilter.EXPIRING_SOON,
                    onClick = { onFilterChange(PantryFilter.EXPIRING_SOON) },
                    label = {
                        Text(
                            text = stringResource(R.string.pantry_filter_expiring, expiringCount),
                            fontSize = 12.sp,
                            fontWeight = if (activeFilter == PantryFilter.EXPIRING_SOON) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.tvFocusable(
                        tag = "chip_pantry_expiring",
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onFilterChange(PantryFilter.EXPIRING_SOON) }
                    )
                )

                FilterChip(
                    selected = activeFilter == PantryFilter.LOW_STOCK,
                    onClick = { onFilterChange(PantryFilter.LOW_STOCK) },
                    label = {
                        Text(
                            text = stringResource(R.string.pantry_filter_low_stock, lowStockCount),
                            fontSize = 12.sp,
                            fontWeight = if (activeFilter == PantryFilter.LOW_STOCK) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier.tvFocusable(
                        tag = "chip_pantry_low_stock",
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onFilterChange(PantryFilter.LOW_STOCK) }
                    )
                )
            }
        }

        if (items.isEmpty()) {
            // Friendly Empty State
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Kitchen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.pantry_empty_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.pantry_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onSwitchToShoppingList,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_pantry_go_shopping", shape = RoundedCornerShape(16.dp), onClick = onSwitchToShoppingList)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pantry_empty_cta),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("pantry_list_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Smart Pantry Rescue Alert Summary Header
                if (activeFilter == PantryFilter.ALL && (onOpenAlertSettings != null || healthSummary.hasUrgentAlerts || rescueStats.totalLogged > 0)) {
                    item(key = "pantry_rescue_summary") {
                        PantryRescueSummaryCard(
                            healthSummary = healthSummary,
                            stats = rescueStats,
                            alertsEnabled = alertPreferences.alertsEnabled,
                            onViewExpiring = { onFilterChange(PantryFilter.EXPIRING_SOON) },
                            onOpenSettings = { onOpenAlertSettings?.invoke() }
                        )
                    }
                }

                // Offline "What can I cook?" Smart Rescue Recipe Match Section
                if (activeFilter == PantryFilter.ALL) {
                    item(key = "pantry_cook_matches") {
                        PantryRecipeMatchCard(
                            matches = recipeMatches,
                            onOpenRecipe = onOpenRecipe,
                            onOpenChefPantryMatch = onOpenChefPantryMatch
                        )
                    }
                }

                if (filteredItems.isEmpty()) {
                    item(key = "pantry_filter_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (activeFilter == PantryFilter.EXPIRING_SOON) {
                                            R.string.pantry_no_expiring
                                        } else {
                                            R.string.pantry_no_low_stock
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    groupedByAisle.forEach { (aisle, aisleItems) ->
                        item(key = "pantry_header_${aisle.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = aisleIcon(aisle),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = context.getString(aisleLabelRes(aisle)),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = aisleItems.size.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        items(aisleItems, key = { "pantry_${it.id}" }) { pantryItem ->
                            PantryItemCard(
                                item = pantryItem,
                                measurementSystem = measurementSystem,
                                warningWindowDays = warningWindow,
                                onEditExpiry = { expiryEditingItem = pantryItem },
                                onToggleLowStock = { onToggleLowStock(pantryItem) },
                                onRestock = { onRestockToGrocery(pantryItem) },
                                onMarkRescued = { onMarkRescued(pantryItem) },
                                onDiscard = { onDiscardItem(pantryItem) },
                                onDelete = { onDeleteItem(pantryItem.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    expiryEditingItem?.let { targetItem ->
        PantryExpiryPickerDialog(
            item = targetItem,
            onSelectExpiry = { dateKey ->
                onUpdateExpiry(targetItem.id, dateKey)
                expiryEditingItem = null
            },
            onDismiss = { expiryEditingItem = null }
        )
    }
}

@Composable
private fun PantryRecipeMatchCard(
    matches: List<PantryRescueMatch>,
    onOpenRecipe: (Recipe) -> Unit,
    onOpenChefPantryMatch: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.pantry_what_to_cook_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(
                    onClick = onOpenChefPantryMatch,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "btn_pantry_open_match_sheet",
                            shape = RoundedCornerShape(10.dp),
                            onClick = onOpenChefPantryMatch
                        )
                ) {
                    Text(
                        text = stringResource(R.string.pantry_find_more_cta),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (matches.isEmpty()) {
                Text(
                    text = stringResource(R.string.pantry_no_matches_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(matches, key = { "match_${it.recipe.id}" }) { match ->
                        Card(
                            onClick = { onOpenRecipe(match.recipe) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .width(156.dp)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .tvFocusable(
                                    tag = "pantry_match_card_${match.recipe.id}",
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = { onOpenRecipe(match.recipe) }
                                )
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (match.recipe.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(match.recipe.thumbnailUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = match.recipe.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Restaurant,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = when {
                                            match.hasExpiringMatch -> MaterialTheme.colorScheme.errorContainer
                                            match.isReadyToCook -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.tertiaryContainer
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = if (match.hasExpiringMatch) {
                                                stringResource(
                                                    R.string.pantry_rescue_match_badge,
                                                    match.expiringMatchCount
                                                )
                                            } else {
                                                stringResource(
                                                    R.string.pantry_match_percent_format,
                                                    match.matchedCount,
                                                    match.totalCount,
                                                    match.matchPercent
                                                )
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                match.hasExpiringMatch -> MaterialTheme.colorScheme.onErrorContainer
                                                match.isReadyToCook -> MaterialTheme.colorScheme.onPrimary
                                                else -> MaterialTheme.colorScheme.onTertiaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = match.recipe.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (match.hasExpiringMatch) {
                                        Text(
                                            text = stringResource(
                                                R.string.pantry_rescue_uses_format,
                                                match.expiringMatchedItems.take(2).joinToString(", ") { it.name }
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantryItemCard(
    item: PantryItemEntity,
    measurementSystem: MeasurementSystem,
    warningWindowDays: Int = PantryDateUtils.EXPIRING_SOON_DAYS,
    onEditExpiry: () -> Unit,
    onToggleLowStock: () -> Unit,
    onRestock: () -> Unit,
    onMarkRescued: () -> Unit,
    onDiscard: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedMeasure = remember(item.measureText, measurementSystem) {
        if (item.measureText.isBlank()) {
            ""
        } else {
            MeasurementUnitConverter.formatMeasure(item.measureText, 1.0f, measurementSystem)
        }
    }
    val expiryStatus = remember(item.expiryDateKey, warningWindowDays) {
        PantryDateUtils.expiryStatus(item.expiryDateKey, warningWindowDays = warningWindowDays)
    }
    val daysLeft = remember(item.expiryDateKey) { PantryDateUtils.daysUntilExpiry(item.expiryDateKey) }

    val cardBg by animateColorAsState(
        targetValue = when {
            expiryStatus == PantryExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            item.isLowStock -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "pantryCardBg"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = when {
                    expiryStatus == PantryExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                    item.isLowStock -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                },
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (formattedMeasure.isNotBlank()) {
                        AnimatedContent(
                            targetState = formattedMeasure,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "pantryMeasureAnim"
                        ) { measure ->
                            Text(
                                text = measure,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRestock,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_pantry_restock_${item.id}",
                        shape = CircleShape,
                        onClick = onRestock
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AddShoppingCart,
                        contentDescription = stringResource(R.string.pantry_restock_desc, item.name),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = if (expiryStatus == PantryExpiryStatus.EXPIRED) onDiscard else onDelete,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_pantry_delete_${item.id}",
                        shape = CircleShape,
                        onClick = if (expiryStatus == PantryExpiryStatus.EXPIRED) onDiscard else onDelete
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.pantry_delete_item_desc, item.name),
                        tint = if (expiryStatus == PantryExpiryStatus.EXPIRED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Expiry Date Pill (48dp touch target)
                val expiryLabel = when {
                    daysLeft == null -> stringResource(R.string.pantry_set_expiry)
                    daysLeft < 0 -> stringResource(R.string.pantry_expired_label)
                    daysLeft == 0 -> stringResource(R.string.pantry_expires_today)
                    else -> stringResource(R.string.pantry_expires_in_days, daysLeft)
                }
                val expiryContainer = when (expiryStatus) {
                    PantryExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer
                    PantryExpiryStatus.EXPIRING_SOON -> MaterialTheme.colorScheme.tertiaryContainer
                    PantryExpiryStatus.FRESH -> MaterialTheme.colorScheme.secondaryContainer
                    PantryExpiryStatus.NONE -> MaterialTheme.colorScheme.surfaceVariant
                }
                val expiryContent = when (expiryStatus) {
                    PantryExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.onErrorContainer
                    PantryExpiryStatus.EXPIRING_SOON -> MaterialTheme.colorScheme.onTertiaryContainer
                    PantryExpiryStatus.FRESH -> MaterialTheme.colorScheme.onSecondaryContainer
                    PantryExpiryStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    onClick = onEditExpiry,
                    color = expiryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "btn_pantry_expiry_${item.id}",
                            shape = RoundedCornerShape(10.dp),
                            onClick = onEditExpiry
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = expiryContent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = expiryLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = expiryContent,
                            maxLines = 1
                        )
                    }
                }

                // Low Stock Toggle Pill (48dp touch target)
                Surface(
                    onClick = onToggleLowStock,
                    color = if (item.isLowStock) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "btn_pantry_low_stock_${item.id}",
                            shape = RoundedCornerShape(10.dp),
                            onClick = onToggleLowStock
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (item.isLowStock) {
                                MaterialTheme.colorScheme.onTertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(
                                if (item.isLowStock) R.string.pantry_low_stock_active else R.string.pantry_mark_low_stock
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isLowStock) {
                                MaterialTheme.colorScheme.onTertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }

                // Mark Used / Rescued Pill (48dp touch target)
                Surface(
                    onClick = onMarkRescued,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "btn_pantry_rescue_${item.id}",
                            shape = RoundedCornerShape(10.dp),
                            onClick = onMarkRescued
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.pantry_mark_used_label),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PantryExpiryPickerDialog(
    item: PantryItemEntity,
    onSelectExpiry: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val presetDays = remember { listOf(1, 3, 7, 14, 30) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.pantry_expiry_dialog_title, item.name),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presetDays.forEach { days ->
                    val dateKey = remember(days) { PantryDateUtils.plusDaysKey(days) }
                    val formattedDate = remember(dateKey) { PantryDateUtils.formatShortDate(dateKey) }
                    val isSelected = item.expiryDateKey == dateKey
                    OutlinedButton(
                        onClick = { onSelectExpiry(dateKey) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pantry_expiry_preset_format, days, formattedDate),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                if (item.expiryDateKey != null) {
                    TextButton(
                        onClick = { onSelectExpiry(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pantry_clear_expiry),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Custom day offset stepper
                var customDays by remember { mutableStateOf((PantryDateUtils.daysUntilExpiry(item.expiryDateKey) ?: 5).coerceIn(1, 365)) }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (customDays > 1) customDays-- },
                            modifier = Modifier.testTag("btn_expiry_custom_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = stringResource(R.string.pantry_expiry_custom_minus_desc)
                            )
                        }
                        TextButton(
                            onClick = { onSelectExpiry(PantryDateUtils.plusDaysKey(customDays)) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_expiry_custom_apply")
                        ) {
                            Text(
                                text = stringResource(R.string.pantry_expiry_custom_apply, customDays),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { if (customDays < 365) customDays++ },
                            modifier = Modifier.testTag("btn_expiry_custom_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.pantry_expiry_custom_plus_desc)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
