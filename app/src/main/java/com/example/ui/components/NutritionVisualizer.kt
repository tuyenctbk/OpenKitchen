package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NutritionalBreakdown
import com.example.ui.theme.MacroCarbsBgDark
import com.example.ui.theme.MacroCarbsBgLight
import com.example.ui.theme.MacroCarbsDark
import com.example.ui.theme.MacroCarbsLight
import com.example.ui.theme.MacroFatBgDark
import com.example.ui.theme.MacroFatBgLight
import com.example.ui.theme.MacroFatDark
import com.example.ui.theme.MacroFatLight
import com.example.ui.theme.MacroProteinBgDark
import com.example.ui.theme.MacroProteinBgLight
import com.example.ui.theme.MacroProteinDark
import com.example.ui.theme.MacroProteinLight
import kotlin.math.roundToInt

@Composable
fun NutritionVisualizer(
    nutrition: NutritionalBreakdown,
    servings: Int = 4,
    modifier: Modifier = Modifier
) {
    var showTotalRecipe by remember { mutableStateOf(false) }

    val activeNutrition = if (showTotalRecipe) {
        nutrition.scaleFor(servings.coerceAtLeast(1).toFloat())
    } else {
        nutrition
    }

    // Theme-aware high-contrast macro colors for Light, Dark, and Android TV
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val proteinColor = if (isDarkSurface) MacroProteinDark else MacroProteinLight
    val proteinBg = if (isDarkSurface) MacroProteinBgDark else MacroProteinBgLight
    val carbsColor = if (isDarkSurface) MacroCarbsDark else MacroCarbsLight
    val carbsBg = if (isDarkSurface) MacroCarbsBgDark else MacroCarbsBgLight
    val fatColor = if (isDarkSurface) MacroFatDark else MacroFatLight
    val fatBg = if (isDarkSurface) MacroFatBgDark else MacroFatBgLight

    val dailyCaloriePercent = activeNutrition.dailyCaloriePercent

    val baseSubtitle = if (showTotalRecipe) {
        stringResource(R.string.total_dish_servings_format, servings)
    } else {
        stringResource(R.string.estimated_per_serving)
    }
    val subtitleText = activeNutrition.servingWeightGrams?.let { weight ->
        "$baseSubtitle • ${stringResource(R.string.grams_format, weight)}"
    } ?: baseSubtitle

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                RoundedCornerShape(22.dp)
            )
            .tvFocusable("nutrition_visualizer_card", shape = RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header Row: Title & Scope Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.nutritional_breakdown_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Per-serving vs Whole dish Chip Toggle
                FilterChip(
                    selected = showTotalRecipe,
                    onClick = { showTotalRecipe = !showTotalRecipe },
                    label = {
                        Text(
                            text = if (showTotalRecipe) {
                                stringResource(R.string.whole_dish)
                            } else {
                                stringResource(R.string.per_serving)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = showTotalRecipe,
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.tvFocusable(
                        tag = "btn_toggle_nutrition_scope",
                        shape = RoundedCornerShape(12.dp),
                        onClick = { showTotalRecipe = !showTotalRecipe }
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Calorie Metric & Daily Value Indicator
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = stringResource(R.string.calories_desc),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            AnimatedContent(
                                targetState = activeNutrition.calories,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInVertically(tween(260)) { dir * it / 2 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutVertically(tween(220)) { -dir * it / 2 } + fadeOut(tween(180)))
                                },
                                label = "calAnim"
                            ) { cal ->
                                Text(
                                    text = stringResource(R.string.calories_kcal_format, cal),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = if (showTotalRecipe) {
                                    stringResource(R.string.entire_recipe_energy)
                                } else {
                                    stringResource(R.string.energy_per_serving)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Daily Value Pill
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.daily_value_format, dailyCaloriePercent),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Visual Macro Ratio Distribution Stacked Bar
            Text(
                text = stringResource(R.string.macronutrient_ratio_title),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Animated Stacked Bar
            val protRatio by animateFloatAsState(
                targetValue = activeNutrition.proteinRatio.coerceAtLeast(0.001f),
                animationSpec = tween(450),
                label = "protRatio"
            )
            val carbRatio by animateFloatAsState(
                targetValue = activeNutrition.carbsRatio.coerceAtLeast(0.001f),
                animationSpec = tween(450),
                label = "carbRatio"
            )
            val fatRatio by animateFloatAsState(
                targetValue = activeNutrition.fatRatio.coerceAtLeast(0.001f),
                animationSpec = tween(450),
                label = "fatRatio"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(modifier = Modifier.matchParentSize()) {
                    if (activeNutrition.proteinRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(protRatio)
                                .fillMaxHeight()
                                .background(proteinColor)
                        )
                    }
                    if (activeNutrition.carbsRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(carbRatio)
                                .fillMaxHeight()
                                .background(carbsColor)
                        )
                    }
                    if (activeNutrition.fatRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(fatRatio)
                                .fillMaxHeight()
                                .background(fatColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3 Macro Cards: Protein, Carbs, Fat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroCard(
                    name = stringResource(R.string.macro_protein),
                    grams = activeNutrition.proteinGrams,
                    calories = activeNutrition.proteinCalories,
                    percent = (activeNutrition.proteinRatio * 100f).roundToInt(),
                    accentColor = proteinColor,
                    bgColor = proteinBg,
                    modifier = Modifier.weight(1f)
                )

                MacroCard(
                    name = stringResource(R.string.macro_carbs),
                    grams = activeNutrition.carbsGrams,
                    calories = activeNutrition.carbsCalories,
                    percent = (activeNutrition.carbsRatio * 100f).roundToInt(),
                    accentColor = carbsColor,
                    bgColor = carbsBg,
                    modifier = Modifier.weight(1f)
                )

                MacroCard(
                    name = stringResource(R.string.macro_fat),
                    grams = activeNutrition.fatGrams,
                    calories = activeNutrition.fatCalories,
                    percent = (activeNutrition.fatRatio * 100f).roundToInt(),
                    accentColor = fatColor,
                    bgColor = fatBg,
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional Micronutrient Badges: rendered only for metrics actually provided by the API
            val microItems = buildList {
                activeNutrition.fiberGrams?.let { fiber ->
                    add(stringResource(R.string.dietary_fiber) to stringResource(R.string.grams_format, fiber))
                }
                activeNutrition.netCarbsGrams?.let { netCarbs ->
                    add(stringResource(R.string.net_carbs) to stringResource(R.string.grams_format, netCarbs))
                }
                activeNutrition.sodiumMg?.let { sodium ->
                    add(stringResource(R.string.sodium) to stringResource(R.string.milligrams_format, sodium))
                }
            }

            if (microItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    microItems.forEach { (label, value) ->
                        MicroNutrientPill(
                            label = label,
                            value = value,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroCard(
    name: String,
    grams: Int,
    calories: Int,
    percent: Int,
    accentColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.grams_format, grams),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.macro_percent_cal_format, percent, calories),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MicroNutrientPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
