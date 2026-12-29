package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Egg
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MoveToInbox
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GroceryItemEntity
import com.example.data.local.GrocerySection
import com.example.data.local.PantryDateUtils
import com.example.data.local.PantryExpiryStatus
import com.example.data.local.PantryFilter
import com.example.data.local.PantryItemEntity
import com.example.data.model.GroceryAisle
import com.example.data.model.GroceryGroupMode
import com.example.data.model.MeasurementSystem
import com.example.data.model.MeasurementUnitConverter
import com.example.data.model.Recipe
import com.example.ui.components.MeasurementUnitToggle
import com.example.ui.components.PantryContent
import com.example.ui.components.tvFocusable

private data class GroceryGroupSection(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val items: List<GroceryItemEntity>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroceryListScreen(
    items: List<GroceryItemEntity>,
    groupMode: GroceryGroupMode,
    measurementSystem: MeasurementSystem,
    onGroupModeChange: (GroceryGroupMode) -> Unit,
    onMeasurementSystemChange: (MeasurementSystem) -> Unit,
    onAddQuickItem: (String) -> Unit,
    onToggleChecked: (GroceryItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearChecked: () -> Unit,
    onClearAll: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onExploreRecipes: () -> Unit,
    onImportRecipeClick: (() -> Unit)? = null,
    activeSection: GrocerySection = GrocerySection.SHOPPING_LIST,
    onSectionChange: (GrocerySection) -> Unit = {},
    pantryItems: List<PantryItemEntity> = emptyList(),
    pantryFilter: PantryFilter = PantryFilter.ALL,
    candidateRecipesForPantry: List<Recipe> = emptyList(),
    onPantryFilterChange: (PantryFilter) -> Unit = {},
    onAddQuickPantryItem: (String) -> Unit = {},
    onTogglePantryLowStock: (PantryItemEntity) -> Unit = {},
    onUpdatePantryExpiry: (Long, String?) -> Unit = { _, _ -> },
    onRestockPantryItem: (PantryItemEntity) -> Unit = {},
    onDeletePantryItem: (Long) -> Unit = {},
    onClearAllPantry: () -> Unit = {},
    onMoveCheckedToPantry: () -> Unit = {},
    onOpenRecipeFromPantry: (Recipe) -> Unit = {},
    onOpenChefPantryMatch: () -> Unit = {},
    pantryAlertPreferences: com.example.data.local.PantryAlertPreferencesEntity = com.example.data.local.PantryAlertPreferencesEntity(),
    pantryRescueLogs: List<com.example.data.local.PantryRescueLogEntity> = emptyList(),
    dietaryProfile: com.example.data.model.UserDietaryProfile = com.example.data.model.UserDietaryProfile(),
    appliedSwaps: List<com.example.data.local.AppliedIngredientSwapEntity> = emptyList(),
    onMarkPantryRescued: (PantryItemEntity) -> Unit = { onDeletePantryItem(it.id) },
    onDiscardPantryItem: (PantryItemEntity) -> Unit = { onDeletePantryItem(it.id) },
    onOpenPantryAlertSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var quickAddText by rememberSaveable { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showClearPantryDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(groupMode) {
        if (items.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val totalCount = items.size
    val checkedCount = remember(items) { items.count { it.isChecked } }
    val remainingCount = totalCount - checkedCount
    val pantryAttentionCount = remember(pantryItems) {
        pantryItems.count {
            val status = PantryDateUtils.expiryStatus(it.expiryDateKey)
            status == PantryExpiryStatus.EXPIRED || status == PantryExpiryStatus.EXPIRING_SOON || it.isLowStock
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (totalCount > 0) checkedCount.toFloat() / totalCount.toFloat() else 0f,
        animationSpec = tween(320),
        label = "groceryProgress"
    )

    val personalItemsLabel = stringResource(R.string.grocery_personal_items)
    val groupedSections = remember(items, groupMode, personalItemsLabel) {
        buildGrocerySections(items, groupMode, context, personalItemsLabel)
    }

    val submitQuickAdd: () -> Unit = {
        val cleaned = quickAddText.trim()
        if (cleaned.isNotBlank()) {
            onAddQuickItem(cleaned)
            quickAddText = ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (activeSection == GrocerySection.PANTRY) R.string.pantry_title else R.string.grocery_title
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (activeSection == GrocerySection.PANTRY) {
                            when {
                                pantryItems.isEmpty() -> stringResource(R.string.pantry_subtitle_empty)
                                pantryAttentionCount > 0 -> stringResource(
                                    R.string.pantry_subtitle_attention,
                                    pantryItems.size,
                                    pantryAttentionCount
                                )
                                else -> stringResource(R.string.pantry_subtitle_count, pantryItems.size)
                            }
                        } else {
                            when {
                                totalCount == 0 -> stringResource(R.string.grocery_subtitle_empty)
                                remainingCount == 0 -> stringResource(R.string.grocery_subtitle_all_done)
                                else -> stringResource(R.string.grocery_subtitle_remaining, remainingCount)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (activeSection == GrocerySection.SHOPPING_LIST && totalCount > 0 && remainingCount == 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeSection == GrocerySection.SHOPPING_LIST && totalCount > 0) {
                        val shareAction = {
                            shareGroceryChecklist(context, items, measurementSystem)
                        }
                        IconButton(
                            onClick = shareAction,
                            modifier = Modifier.tvFocusable(
                                tag = "btn_grocery_share",
                                shape = CircleShape,
                                onClick = shareAction
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.grocery_share_checklist),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.tvFocusable(
                                tag = "btn_grocery_more",
                                shape = CircleShape,
                                onClick = { showOverflowMenu = true }
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.grocery_more_options_desc),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (activeSection == GrocerySection.SHOPPING_LIST) {
                                if (onImportRecipeClick != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.grocery_import_recipe_to_list)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Link, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onImportRecipeClick()
                                        },
                                        modifier = Modifier.testTag("btn_grocery_import_recipe")
                                    )
                                }
                                if (totalCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.grocery_share_checklist)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Share, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            shareGroceryChecklist(context, items, measurementSystem)
                                        }
                                    )
                                }
                                if (checkedCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.grocery_move_to_pantry)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.MoveToInbox, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onMoveCheckedToPantry()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.grocery_clear_checked)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.DeleteSweep, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onClearChecked()
                                        }
                                    )
                                }
                                if (totalCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.grocery_clear_all)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showClearAllDialog = true
                                        }
                                    )
                                    HorizontalDivider()
                                }
                            } else if (pantryItems.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.pantry_clear_all)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showClearPantryDialog = true
                                    }
                                )
                                HorizontalDivider()
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.backup_export_json)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Upload, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onExportBackupClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.backup_import_json)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onImportBackupClick()
                                }
                            )
                        }
                    }
                }
            }

            // Segmented Switcher: Shopping List | Pantry
            GrocerySectionSwitcher(
                activeSection = activeSection,
                groceryCount = remainingCount,
                pantryCount = pantryItems.size,
                onSectionChange = onSectionChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            AnimatedContent(
                targetState = activeSection,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "grocerySectionTransition",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { section ->
                if (section == GrocerySection.PANTRY) {
                    PantryContent(
                        items = pantryItems,
                        activeFilter = pantryFilter,
                        measurementSystem = measurementSystem,
                        candidateRecipes = candidateRecipesForPantry,
                        onFilterChange = onPantryFilterChange,
                        onAddQuickItem = onAddQuickPantryItem,
                        onToggleLowStock = onTogglePantryLowStock,
                        onUpdateExpiry = onUpdatePantryExpiry,
                        onRestockToGrocery = onRestockPantryItem,
                        onDeleteItem = onDeletePantryItem,
                        onOpenRecipe = onOpenRecipeFromPantry,
                        onOpenChefPantryMatch = onOpenChefPantryMatch,
                        onSwitchToShoppingList = { onSectionChange(GrocerySection.SHOPPING_LIST) },
                        alertPreferences = pantryAlertPreferences,
                        rescueLogs = pantryRescueLogs,
                        dietaryProfile = dietaryProfile,
                        appliedSwaps = appliedSwaps,
                        onMarkRescued = onMarkPantryRescued,
                        onDiscardItem = onDiscardPantryItem,
                        onOpenAlertSettings = onOpenPantryAlertSettings
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
            // Quick Add Bar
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
                            text = stringResource(R.string.grocery_quick_add_placeholder),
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
                        .testTag("grocery_quick_add_input")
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
                        .tvFocusable("btn_grocery_quick_add", shape = CircleShape, onClick = submitQuickAdd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.grocery_quick_add_desc),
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

            // Controls Row: Grouping toggle (By Aisle / By Recipe) + Metric/Imperial Unit Toggle
            if (totalCount > 0) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = groupMode == GroceryGroupMode.BY_AISLE,
                        onClick = { onGroupModeChange(GroceryGroupMode.BY_AISLE) },
                        label = {
                            Text(
                                text = stringResource(R.string.grocery_group_by_aisle),
                                fontSize = 12.sp,
                                fontWeight = if (groupMode == GroceryGroupMode.BY_AISLE) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.tvFocusable(
                            tag = "chip_group_aisle",
                            shape = RoundedCornerShape(14.dp),
                            onClick = { onGroupModeChange(GroceryGroupMode.BY_AISLE) }
                        )
                    )

                    FilterChip(
                        selected = groupMode == GroceryGroupMode.BY_RECIPE,
                        onClick = { onGroupModeChange(GroceryGroupMode.BY_RECIPE) },
                        label = {
                            Text(
                                text = stringResource(R.string.grocery_group_by_recipe),
                                fontSize = 12.sp,
                                fontWeight = if (groupMode == GroceryGroupMode.BY_RECIPE) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.tvFocusable(
                            tag = "chip_group_recipe",
                            shape = RoundedCornerShape(14.dp),
                            onClick = { onGroupModeChange(GroceryGroupMode.BY_RECIPE) }
                        )
                    )

                    MeasurementUnitToggle(
                        selectedSystem = measurementSystem,
                        onSystemChange = onMeasurementSystemChange
                    )
                }

                // Shopping Progress Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.grocery_progress_format, checkedCount, totalCount),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        AnimatedVisibility(visible = checkedCount > 0) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TextButton(
                                    onClick = onMoveCheckedToPantry,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .tvFocusable("btn_move_to_pantry", shape = RoundedCornerShape(10.dp), onClick = onMoveCheckedToPantry)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoveToInbox,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.grocery_move_to_pantry),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                TextButton(
                                    onClick = onClearChecked,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .tvFocusable("btn_clear_checked_grocery", shape = RoundedCornerShape(10.dp), onClick = onClearChecked)
                                ) {
                                    Text(
                                        text = stringResource(R.string.grocery_clear_checked),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Content: Empty State or Grouped Checklist
            if (totalCount == 0) {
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.grocery_empty_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(R.string.grocery_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onExploreRecipes,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable("btn_grocery_explore_recipes", shape = RoundedCornerShape(16.dp), onClick = onExploreRecipes)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.grocery_empty_cta),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("grocery_list_column"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedSections.forEach { section ->
                        item(key = "header_${section.key}") {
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
                                            imageVector = section.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = section.title,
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
                                        text = section.items.size.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        items(section.items, key = { it.id }) { groceryItem ->
                            GroceryItemCard(
                                item = groceryItem,
                                measurementSystem = measurementSystem,
                                showRecipeSource = groupMode == GroceryGroupMode.BY_AISLE,
                                onToggleChecked = { onToggleChecked(groceryItem) },
                                onDelete = { onDeleteItem(groceryItem.id) },
                                modifier = Modifier.animateItem()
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

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.grocery_clear_all_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.grocery_clear_all_message, totalCount))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.grocery_clear_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (showClearPantryDialog) {
        AlertDialog(
            onDismissRequest = { showClearPantryDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.pantry_clear_all_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.pantry_clear_all_message, pantryItems.size))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearPantryDialog = false
                        onClearAllPantry()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.pantry_clear_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPantryDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun GrocerySectionSwitcher(
    activeSection: GrocerySection,
    groceryCount: Int,
    pantryCount: Int,
    onSectionChange: (GrocerySection) -> Unit,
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
            val listSelected = activeSection == GrocerySection.SHOPPING_LIST
            Surface(
                onClick = { onSectionChange(GrocerySection.SHOPPING_LIST) },
                color = if (listSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .semantics { selected = listSelected }
                    .tvFocusable(
                        tag = "tab_grocery_shopping_list",
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSectionChange(GrocerySection.SHOPPING_LIST) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = if (listSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (groceryCount > 0) {
                            "${stringResource(R.string.grocery_tab_list)} ($groceryCount)"
                        } else {
                            stringResource(R.string.grocery_tab_list)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (listSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val pantrySelected = activeSection == GrocerySection.PANTRY
            Surface(
                onClick = { onSectionChange(GrocerySection.PANTRY) },
                color = if (pantrySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .semantics { selected = pantrySelected }
                    .tvFocusable(
                        tag = "tab_grocery_pantry",
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onSectionChange(GrocerySection.PANTRY) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Kitchen,
                        contentDescription = null,
                        tint = if (pantrySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pantryCount > 0) {
                            "${stringResource(R.string.grocery_tab_pantry)} ($pantryCount)"
                        } else {
                            stringResource(R.string.grocery_tab_pantry)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (pantrySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GroceryItemCard(
    item: GroceryItemEntity,
    measurementSystem: MeasurementSystem,
    showRecipeSource: Boolean,
    onToggleChecked: () -> Unit,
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
    val cardBg by animateColorAsState(
        targetValue = if (item.isChecked) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "groceryCardBg"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (item.isChecked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onToggleChecked)
            .tvFocusable("grocery_item_${item.id}", shape = RoundedCornerShape(14.dp), onClick = onToggleChecked),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = { onToggleChecked() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary
                )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (item.isChecked) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (showRecipeSource && !item.recipeName.isNullOrBlank()) {
                    Text(
                        text = item.recipeName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (formattedMeasure.isNotBlank()) {
                Surface(
                    color = if (item.isChecked) Color.Transparent else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(end = 2.dp)
                ) {
                    AnimatedContent(
                        targetState = formattedMeasure,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "groceryMeasureAnim"
                    ) { measureText ->
                        Text(
                            text = measureText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isChecked) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.tvFocusable(
                    tag = "btn_delete_grocery_${item.id}",
                    shape = CircleShape,
                    onClick = onDelete
                )
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.grocery_delete_item_desc, item.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun buildGrocerySections(
    items: List<GroceryItemEntity>,
    groupMode: GroceryGroupMode,
    context: Context,
    personalItemsLabel: String
): List<GroceryGroupSection> {
    if (items.isEmpty()) return emptyList()
    return when (groupMode) {
        GroceryGroupMode.BY_AISLE -> {
            items.groupBy { GroceryAisle.fromStoredName(it.aisle) }
                .entries
                .sortedBy { it.key.sortOrder }
                .map { (aisle, groupItems) ->
                    GroceryGroupSection(
                        key = aisle.name,
                        title = context.getString(aisleLabelRes(aisle)),
                        icon = aisleIcon(aisle),
                        items = groupItems.sortedWith(compareBy<GroceryItemEntity> { it.isChecked }.thenByDescending { it.addedAt })
                    )
                }
        }
        GroceryGroupMode.BY_RECIPE -> {
            items.groupBy { it.recipeName?.takeIf { name -> name.isNotBlank() } ?: personalItemsLabel }
                .entries
                .sortedBy { if (it.key == personalItemsLabel) 1 else 0 }
                .map { (recipeTitle, groupItems) ->
                    GroceryGroupSection(
                        key = "recipe_$recipeTitle",
                        title = recipeTitle,
                        icon = if (recipeTitle == personalItemsLabel) Icons.Default.ShoppingBag else Icons.Default.Restaurant,
                        items = groupItems.sortedWith(compareBy<GroceryItemEntity> { it.isChecked }.thenByDescending { it.addedAt })
                    )
                }
        }
    }
}

internal fun aisleLabelRes(aisle: GroceryAisle): Int = when (aisle) {
    GroceryAisle.PRODUCE -> R.string.aisle_produce
    GroceryAisle.MEAT_SEAFOOD -> R.string.aisle_meat_seafood
    GroceryAisle.DAIRY_EGGS -> R.string.aisle_dairy_eggs
    GroceryAisle.BAKERY -> R.string.aisle_bakery
    GroceryAisle.PANTRY_GRAINS -> R.string.aisle_pantry_grains
    GroceryAisle.SPICES_SAUCES -> R.string.aisle_spices_sauces
    GroceryAisle.FROZEN_DRINKS -> R.string.aisle_frozen_drinks
    GroceryAisle.OTHER -> R.string.aisle_other
}

internal fun aisleIcon(aisle: GroceryAisle): ImageVector = when (aisle) {
    GroceryAisle.PRODUCE -> Icons.Default.Eco
    GroceryAisle.MEAT_SEAFOOD -> Icons.Default.SetMeal
    GroceryAisle.DAIRY_EGGS -> Icons.Default.Egg
    GroceryAisle.BAKERY -> Icons.Default.BakeryDining
    GroceryAisle.PANTRY_GRAINS -> Icons.Default.Inventory2
    GroceryAisle.SPICES_SAUCES -> Icons.Default.Spa
    GroceryAisle.FROZEN_DRINKS -> Icons.Default.AcUnit
    GroceryAisle.OTHER -> Icons.Default.ShoppingBag
}

private fun shareGroceryChecklist(
    context: Context,
    items: List<GroceryItemEntity>,
    measurementSystem: MeasurementSystem
) {
    val header = context.getString(R.string.grocery_share_header)
    val grouped = items.groupBy { GroceryAisle.fromStoredName(it.aisle) }
        .entries
        .sortedBy { it.key.sortOrder }

    val body = buildString {
        appendLine(header)
        appendLine()
        grouped.forEach { (aisle, groupItems) ->
            appendLine("${context.getString(aisleLabelRes(aisle))}:")
            groupItems.forEach { item ->
                val mark = if (item.isChecked) "[x]" else "[ ]"
                val measure = if (item.measureText.isBlank()) {
                    ""
                } else {
                    " - ${MeasurementUnitConverter.formatMeasure(item.measureText, 1.0f, measurementSystem)}"
                }
                appendLine("$mark ${item.name}$measure")
            }
            appendLine()
        }
    }.trim()

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.grocery_share_subject))
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.grocery_share_checklist)))
}
