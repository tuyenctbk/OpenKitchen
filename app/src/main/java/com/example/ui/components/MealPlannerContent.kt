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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.MealPlanDateUtils
import com.example.data.local.MealPlanEntity
import com.example.data.local.MealSlot
import com.example.data.local.PlannerDayInfo
import com.example.data.model.Recipe

@Composable
fun MealPlannerContent(
    entries: List<MealPlanEntity>,
    weekOffset: Int,
    selectedDateKey: String,
    savedRecipes: List<Recipe>,
    suggestedRecipes: List<Recipe>,
    onSelectDate: (String) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onScheduleRecipe: (Recipe, String, MealSlot, Int) -> Unit,
    onUpdateServings: (Long, Int) -> Unit,
    onRemoveEntry: (Long) -> Unit,
    onClearWeek: (String, String) -> Unit,
    onAddEntriesToGrocery: (List<MealPlanEntity>) -> Unit,
    onOpenRecipe: (Recipe) -> Unit,
    onStartCooking: (Recipe) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekDays = remember(weekOffset) { MealPlanDateUtils.getWeekDays(weekOffset) }
    val weekRangeLabel = remember(weekDays) { MealPlanDateUtils.formatWeekRangeLabel(weekDays) }
    val weekStartKey = weekDays.firstOrNull()?.dateKey.orEmpty()
    val weekEndKey = weekDays.lastOrNull()?.dateKey.orEmpty()

    val entriesInWeek = remember(entries, weekStartKey, weekEndKey) {
        entries.filter { it.dateKey >= weekStartKey && it.dateKey <= weekEndKey }
    }
    val entriesByDate = remember(entriesInWeek) {
        entriesInWeek.groupBy { it.dateKey }
    }
    val effectiveDateKey = remember(selectedDateKey, weekDays) {
        if (weekDays.any { it.dateKey == selectedDateKey }) {
            selectedDateKey
        } else {
            weekDays.firstOrNull { it.isToday }?.dateKey ?: weekStartKey
        }
    }
    val selectedDayInfo = remember(weekDays, effectiveDateKey) {
        weekDays.firstOrNull { it.dateKey == effectiveDateKey } ?: weekDays.first()
    }
    val dayEntries = entriesByDate[effectiveDateKey].orEmpty()
    val dayCalories = remember(dayEntries) { dayEntries.sumOf { it.scaledCalories } }

    var activePickerSlot by remember { mutableStateOf<MealSlot?>(null) }
    var showClearWeekDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("meal_planner_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Week Navigation + 7-Day Strip Card
            item(key = "week_strip_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftWeek(-1) },
                                modifier = Modifier.tvFocusable(
                                    tag = "btn_planner_prev_week",
                                    shape = CircleShape,
                                    onClick = { onShiftWeek(-1) }
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.meal_plan_prev_week_desc),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = weekRangeLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (weekOffset != 0) {
                                        Surface(
                                            onClick = onJumpToToday,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 32.dp)
                                                .tvFocusable("btn_planner_today", shape = RoundedCornerShape(10.dp), onClick = onJumpToToday)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.meal_plan_today),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (entriesInWeek.isEmpty()) {
                                        stringResource(R.string.meal_plan_subtitle_empty)
                                    } else {
                                        stringResource(R.string.meal_plan_subtitle_count, entriesInWeek.size)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onShiftWeek(1) },
                                modifier = Modifier.tvFocusable(
                                    tag = "btn_planner_next_week",
                                    shape = CircleShape,
                                    onClick = { onShiftWeek(1) }
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.meal_plan_next_week_desc),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // 7-day strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekDays.forEach { day ->
                                val dayCount = entriesByDate[day.dateKey]?.size ?: 0
                                val isSelected = day.dateKey == effectiveDateKey
                                DayPill(
                                    day = day,
                                    plannedCount = dayCount,
                                    isSelected = isSelected,
                                    onClick = { onSelectDate(day.dateKey) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Grocery Sync Action Row (when week has planned meals)
            if (entriesInWeek.isNotEmpty()) {
                item(key = "grocery_sync_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onAddEntriesToGrocery(entriesInWeek) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable(
                                    tag = "btn_plan_week_to_grocery",
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = { onAddEntriesToGrocery(entriesInWeek) }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.meal_plan_add_week_grocery, entriesInWeek.size),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (dayEntries.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { onAddEntriesToGrocery(dayEntries) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable(
                                        tag = "btn_plan_day_to_grocery",
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = { onAddEntriesToGrocery(dayEntries) }
                                    )
                            ) {
                                Text(
                                    text = stringResource(R.string.meal_plan_add_day_grocery),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        IconButton(
                            onClick = { showClearWeekDialog = true },
                            modifier = Modifier.tvFocusable(
                                tag = "btn_plan_clear_week",
                                shape = CircleShape,
                                onClick = { showClearWeekDialog = true }
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = stringResource(R.string.meal_plan_clear_week),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Selected Day Heading
            item(key = "selected_day_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDayInfo.isToday) {
                            "${stringResource(R.string.meal_plan_today)} · ${selectedDayInfo.fullDateLabel}"
                        } else {
                            selectedDayInfo.fullDateLabel
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (dayCalories > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.meal_plan_kcal_day, dayCalories),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Breakfast, Lunch, Dinner Slots
            items(MealSlot.entries, key = { it.name }) { slot ->
                val slotEntries = dayEntries.filter { it.slot == slot }
                MealSlotSectionCard(
                    slot = slot,
                    entries = slotEntries,
                    onPlanSlot = { activePickerSlot = slot },
                    onOpenRecipe = { onOpenRecipe(it.toRecipe()) },
                    onStartCooking = { onStartCooking(it.toRecipe()) },
                    onUpdateServings = onUpdateServings,
                    onRemoveEntry = onRemoveEntry
                )
            }
        }
    }

    // Recipe Picker Bottom Sheet for a chosen MealSlot
    activePickerSlot?.let { slot ->
        MealPlanRecipePickerSheet(
            slot = slot,
            dayLabel = selectedDayInfo.fullDateLabel,
            savedRecipes = savedRecipes,
            suggestedRecipes = suggestedRecipes,
            onDismiss = { activePickerSlot = null },
            onSelectRecipe = { recipe ->
                onScheduleRecipe(recipe, effectiveDateKey, slot, recipe.baseServings)
                activePickerSlot = null
            }
        )
    }

    if (showClearWeekDialog) {
        AlertDialog(
            onDismissRequest = { showClearWeekDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.meal_plan_clear_week_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.meal_plan_clear_week_message,
                        entriesInWeek.size,
                        weekRangeLabel
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearWeekDialog = false
                        onClearWeek(weekStartKey, weekEndKey)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.meal_plan_clear_week))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearWeekDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun DayPill(
    day: PlannerDayInfo,
    plannedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            day.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "dayPillBg"
    )
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = if (!isSelected && day.isToday) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        } else {
            null
        },
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .tvFocusable(
                tag = "planner_day_${day.dateKey}",
                shape = RoundedCornerShape(14.dp),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = day.dayOfWeekShort.take(3),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor.copy(alpha = if (isSelected) 0.9f else 0.72f),
                maxLines = 1
            )
            Text(
                text = day.dayOfMonth.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            if (plannedCount > 0) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun MealSlotSectionCard(
    slot: MealSlot,
    entries: List<MealPlanEntity>,
    onPlanSlot: () -> Unit,
    onOpenRecipe: (MealPlanEntity) -> Unit,
    onStartCooking: (MealPlanEntity) -> Unit,
    onUpdateServings: (Long, Int) -> Unit,
    onRemoveEntry: (Long) -> Unit
) {
    val slotTitle = stringResource(mealSlotLabelRes(slot))
    val slotIcon = mealSlotIcon(slot)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_slot_card_${slot.name}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = slotIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = slotTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (entries.isNotEmpty()) {
                    TextButton(
                        onClick = onPlanSlot,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_add_another_${slot.name}",
                                shape = RoundedCornerShape(10.dp),
                                onClick = onPlanSlot
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.meal_plan_add_another),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                OutlinedButton(
                    onClick = onPlanSlot,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "btn_plan_slot_${slot.name}",
                            shape = RoundedCornerShape(14.dp),
                            onClick = onPlanSlot
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.meal_plan_add_slot, slotTitle),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                entries.forEach { entry ->
                    PlannedMealEntryRow(
                        entry = entry,
                        onOpen = { onOpenRecipe(entry) },
                        onCook = { onStartCooking(entry) },
                        onUpdateServings = { newServings -> onUpdateServings(entry.id, newServings) },
                        onRemove = { onRemoveEntry(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannedMealEntryRow(
    entry: MealPlanEntity,
    onOpen: () -> Unit,
    onCook: () -> Unit,
    onUpdateServings: (Int) -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .tvFocusable(
                tag = "planned_meal_${entry.id}",
                shape = RoundedCornerShape(14.dp),
                onClick = onOpen
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(entry.recipeThumbnailUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = entry.recipeName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.recipeName,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.recipeCategory.isNotBlank()) {
                        Text(
                            text = localizedCategoryName(entry.recipeCategory),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onCook,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_cook_planned_${entry.id}",
                        shape = CircleShape,
                        onClick = onCook
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.meal_plan_cook_desc, entry.recipeName),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_remove_planned_${entry.id}",
                        shape = CircleShape,
                        onClick = onRemove
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.meal_plan_remove_desc, entry.recipeName),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Inline serving stepper (directly drives grocery scaling)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.scaledCalories > 0) {
                    Text(
                        text = stringResource(R.string.calories_kcal_format, entry.scaledCalories),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { if (entry.plannedServings > 1) onUpdateServings(entry.plannedServings - 1) },
                        enabled = entry.plannedServings > 1,
                        modifier = Modifier.tvFocusable(
                            tag = "btn_planned_srv_minus_${entry.id}",
                            shape = CircleShape,
                            onClick = { if (entry.plannedServings > 1) onUpdateServings(entry.plannedServings - 1) }
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.decrease_portions_desc),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedContent(
                        targetState = entry.plannedServings,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "plannedServingsAnim"
                    ) { srv ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.meal_plan_servings_short, srv),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { if (entry.plannedServings < 16) onUpdateServings(entry.plannedServings + 1) },
                        enabled = entry.plannedServings < 16,
                        modifier = Modifier.tvFocusable(
                            tag = "btn_planned_srv_plus_${entry.id}",
                            shape = CircleShape,
                            onClick = { if (entry.plannedServings < 16) onUpdateServings(entry.plannedServings + 1) }
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.increase_portions_desc),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealPlanRecipePickerSheet(
    slot: MealSlot,
    dayLabel: String,
    savedRecipes: List<Recipe>,
    suggestedRecipes: List<Recipe>,
    onDismiss: () -> Unit,
    onSelectRecipe: (Recipe) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val slotTitle = stringResource(mealSlotLabelRes(slot))

    val filteredSaved = remember(savedRecipes, query) {
        if (query.isBlank()) savedRecipes else savedRecipes.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.area.contains(query, ignoreCase = true)
        }
    }
    val savedIds = remember(savedRecipes) { savedRecipes.map { it.id }.toSet() }
    val filteredSuggested = remember(suggestedRecipes, savedIds, query) {
        suggestedRecipes
            .filter { it.id !in savedIds }
            .distinctBy { it.id }
            .filter {
                query.isBlank() ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true) ||
                    it.area.contains(query, ignoreCase = true)
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.meal_plan_picker_title, "$slotTitle · $dayLabel"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.meal_plan_picker_search_hint),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.clear_search_desc)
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
                    .testTag("meal_plan_picker_search")
            )

            if (filteredSaved.isEmpty() && filteredSuggested.isEmpty()) {
                Text(
                    text = stringResource(R.string.meal_plan_picker_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredSaved.isNotEmpty()) {
                        item(key = "hdr_saved") {
                            Text(
                                text = stringResource(R.string.meal_plan_picker_saved_header),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(filteredSaved, key = { "saved_${it.id}" }) { recipe ->
                            PickerRecipeRow(recipe = recipe, onClick = { onSelectRecipe(recipe) })
                        }
                    }
                    if (filteredSuggested.isNotEmpty()) {
                        item(key = "hdr_discover") {
                            Text(
                                text = stringResource(R.string.meal_plan_picker_discover_header),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(filteredSuggested, key = { "sug_${it.id}" }) { recipe ->
                            PickerRecipeRow(recipe = recipe, onClick = { onSelectRecipe(recipe) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRecipeRow(
    recipe: Recipe,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .tvFocusable(tag = "picker_recipe_${recipe.id}", shape = RoundedCornerShape(14.dp), onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(recipe.thumbnailUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = recipe.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = localizedCategoryName(recipe.category),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

fun mealSlotLabelRes(slot: MealSlot): Int = when (slot) {
    MealSlot.BREAKFAST -> R.string.meal_slot_breakfast
    MealSlot.LUNCH -> R.string.meal_slot_lunch
    MealSlot.DINNER -> R.string.meal_slot_dinner
}

fun mealSlotIcon(slot: MealSlot): ImageVector = when (slot) {
    MealSlot.BREAKFAST -> Icons.Default.WbSunny
    MealSlot.LUNCH -> Icons.Default.WbTwilight
    MealSlot.DINNER -> Icons.Default.NightsStay
}
