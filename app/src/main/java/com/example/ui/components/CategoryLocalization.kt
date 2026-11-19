package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.R

@Composable
fun localizedCategoryName(category: String): String {
    return when (category.trim().lowercase()) {
        "breakfast" -> stringResource(R.string.category_breakfast)
        "vegan" -> stringResource(R.string.category_vegan)
        "quick meals" -> stringResource(R.string.category_quick_meals)
        "vegetarian" -> stringResource(R.string.category_vegetarian)
        "pasta" -> stringResource(R.string.category_pasta)
        "seafood" -> stringResource(R.string.category_seafood)
        "dessert" -> stringResource(R.string.category_dessert)
        "chicken" -> stringResource(R.string.category_chicken)
        "beef" -> stringResource(R.string.category_beef)
        "general" -> stringResource(R.string.category_general)
        "main course" -> stringResource(R.string.category_main_course)
        "popular" -> stringResource(R.string.category_popular)
        "starter" -> stringResource(R.string.category_starter)
        "side" -> stringResource(R.string.category_side)
        "pork" -> stringResource(R.string.category_pork)
        "lamb" -> stringResource(R.string.category_lamb)
        else -> category
    }
}

@Composable
fun localizedAreaName(area: String): String {
    return when (area.trim().lowercase()) {
        "international" -> stringResource(R.string.area_international)
        else -> area
    }
}

@Composable
fun localizedDifficultyName(difficulty: String): String {
    return when (difficulty.trim().lowercase()) {
        "easy" -> stringResource(R.string.difficulty_easy)
        "intermediate", "medium" -> stringResource(R.string.difficulty_intermediate)
        "advanced", "hard" -> stringResource(R.string.difficulty_advanced)
        else -> difficulty
    }
}

fun categoryIconFor(category: String): ImageVector {
    return when (category.trim().lowercase()) {
        "breakfast" -> Icons.Default.WbSunny
        "vegan" -> Icons.Default.Spa
        "quick meals" -> Icons.Default.Bolt
        "vegetarian" -> Icons.Default.Eco
        "pasta" -> Icons.Default.LocalDining
        "seafood" -> Icons.Default.SetMeal
        "dessert" -> Icons.Default.Cake
        else -> Icons.Default.Restaurant
    }
}
