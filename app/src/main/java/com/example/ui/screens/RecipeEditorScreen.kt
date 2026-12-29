package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.RecipePhotoStorage
import com.example.data.model.IngredientItem
import com.example.data.model.NutritionalBreakdown
import com.example.data.model.Recipe
import com.example.ui.components.localizedCategoryName
import com.example.ui.components.localizedDifficultyName
import com.example.ui.components.tvFocusable
import kotlinx.coroutines.launch
import java.util.UUID

private val EDITOR_CATEGORIES = listOf(
    "Breakfast",
    "Vegetarian",
    "Vegan",
    "Pasta",
    "Seafood",
    "Chicken",
    "Beef",
    "Dessert",
    "Starter",
    "Side"
)

private val EDITOR_DIFFICULTIES = listOf("Easy", "Intermediate", "Advanced")

private data class EditableIngredient(
    val key: Long,
    val measure: String,
    val name: String
)

private data class EditableStep(
    val key: Long,
    val text: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeEditorScreen(
    existingRecipe: Recipe?,
    isCustomizingCopy: Boolean,
    onSave: (Recipe) -> Unit,
    onDelete: ((Recipe) -> Unit)?,
    onClose: () -> Unit,
    onPhotoImportFailed: () -> Unit,
    onOpenImportSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val isExistingCustom = existingRecipe != null && !isCustomizingCopy &&
        (existingRecipe.isCustom || Recipe.isCustomId(existingRecipe.id))

    val draftRecipeId = remember(existingRecipe?.id, isCustomizingCopy) {
        if (isExistingCustom) {
            existingRecipe!!.id
        } else {
            "${Recipe.CUSTOM_ID_PREFIX}${UUID.randomUUID()}"
        }
    }

    var nextRowKey by remember(draftRecipeId) { mutableIntStateOf(1000) }
    fun allocKey(): Long = (nextRowKey++).toLong()

    var name by remember(draftRecipeId) { mutableStateOf(existingRecipe?.name.orEmpty()) }
    var category by remember(draftRecipeId) {
        mutableStateOf(
            existingRecipe?.category?.takeIf { it.isNotBlank() && it != "General" } ?: "Pasta"
        )
    }
    var area by remember(draftRecipeId) {
        mutableStateOf(
            existingRecipe?.area?.takeIf { it.isNotBlank() && it != "International" }.orEmpty()
        )
    }
    var servings by remember(draftRecipeId) {
        mutableIntStateOf((existingRecipe?.baseServings ?: 4).coerceIn(1, 16))
    }
    var prepTimeMinutes by remember(draftRecipeId) {
        mutableIntStateOf((existingRecipe?.prepTimeMinutes ?: 30).coerceIn(5, 240))
    }
    var difficulty by remember(draftRecipeId) {
        val raw = existingRecipe?.difficulty.orEmpty()
        mutableStateOf(
            when {
                raw.equals("Medium", ignoreCase = true) -> "Intermediate"
                raw in EDITOR_DIFFICULTIES -> raw
                else -> "Easy"
            }
        )
    }
    var caloriesText by remember(draftRecipeId) {
        mutableStateOf(existingRecipe?.nutrition?.calories?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var thumbnailUrl by remember(draftRecipeId) {
        mutableStateOf(existingRecipe?.thumbnailUrl.orEmpty())
    }
    var userNotes by remember(draftRecipeId) {
        mutableStateOf(existingRecipe?.userNotes.orEmpty())
    }
    var isImportingPhoto by remember(draftRecipeId) { mutableStateOf(false) }

    val ingredients = remember(draftRecipeId) {
        mutableStateListOf<EditableIngredient>().apply {
            val source = existingRecipe?.ingredients.orEmpty()
            if (source.isNotEmpty()) {
                source.forEachIndexed { idx, item ->
                    add(EditableIngredient(idx.toLong() + 1L, item.measure, item.name))
                }
            } else {
                add(EditableIngredient(1L, "", ""))
                add(EditableIngredient(2L, "", ""))
            }
        }
    }

    val steps = remember(draftRecipeId) {
        mutableStateListOf<EditableStep>().apply {
            val source = existingRecipe?.takeIf { it.instructions.isNotBlank() }?.steps.orEmpty()
            if (source.isNotEmpty()) {
                source.forEachIndexed { idx, step ->
                    add(EditableStep(idx.toLong() + 1L, step.instruction))
                }
            } else {
                add(EditableStep(1L, ""))
            }
        }
    }

    val initialSnapshot = remember(draftRecipeId) {
        Triple(
            existingRecipe?.name.orEmpty(),
            existingRecipe?.ingredients?.map { "${it.measure}|${it.name}" }.orEmpty(),
            existingRecipe?.takeIf { it.instructions.isNotBlank() }?.steps?.map { it.instruction }.orEmpty()
        )
    }

    var nameError by remember { mutableStateOf(false) }
    var ingredientError by remember { mutableStateOf(false) }
    var stepError by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val hasChanges = name != initialSnapshot.first ||
        thumbnailUrl != existingRecipe?.thumbnailUrl.orEmpty() ||
        userNotes != existingRecipe?.userNotes.orEmpty() ||
        area != existingRecipe?.area?.takeIf { it != "International" }.orEmpty() ||
        ingredients.filter { it.name.isNotBlank() || it.measure.isNotBlank() }
            .map { "${it.measure}|${it.name}" } != initialSnapshot.second ||
        steps.filter { it.text.isNotBlank() }.map { it.text } != initialSnapshot.third

    val requestClose = {
        if (hasChanges) {
            showDiscardDialog = true
        } else {
            onClose()
        }
    }

    BackHandler(enabled = true) {
        requestClose()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri: Uri? ->
        if (pickedUri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isImportingPhoto = true
            val imported = RecipePhotoStorage.importPickedPhoto(context, pickedUri, draftRecipeId)
            isImportingPhoto = false
            if (imported != null) {
                thumbnailUrl = imported
            } else {
                onPhotoImportFailed()
            }
        }
    }

    val triggerSave = {
        val trimmedName = name.trim()
        val validIngredients = ingredients
            .filter { it.name.isNotBlank() }
            .map { IngredientItem(name = it.name.trim(), measure = it.measure.trim()) }
        val validSteps = steps
            .map { it.text.trim() }
            .filter { it.isNotBlank() }

        nameError = trimmedName.isEmpty()
        ingredientError = validIngredients.isEmpty()
        stepError = validSteps.isEmpty()

        if (!nameError && !ingredientError && !stepError) {
            val parsedCalories = caloriesText.trim().toIntOrNull()?.takeIf { it > 0 }
            val existingNutrition = existingRecipe?.nutrition
            val nutrition = when {
                parsedCalories != null && existingNutrition != null && existingNutrition.calories == parsedCalories -> existingNutrition
                parsedCalories != null && existingNutrition != null -> existingNutrition.copy(calories = parsedCalories)
                parsedCalories != null -> NutritionalBreakdown(
                    calories = parsedCalories,
                    proteinGrams = 0,
                    carbsGrams = 0,
                    fatGrams = 0
                )
                else -> null
            }

            val savedRecipe = Recipe(
                id = draftRecipeId,
                name = trimmedName,
                category = category,
                area = area.trim(),
                instructions = validSteps.joinToString("\n\n"),
                thumbnailUrl = thumbnailUrl.trim(),
                tags = existingRecipe?.tags.orEmpty(),
                youtubeUrl = existingRecipe?.youtubeUrl,
                sourceUrl = existingRecipe?.sourceUrl,
                ingredients = validIngredients,
                baseServings = servings.coerceIn(1, 16),
                prepTimeMinutes = prepTimeMinutes.coerceIn(5, 240),
                difficulty = difficulty,
                userNotes = userNotes.trim().takeIf { it.isNotBlank() },
                nutrition = nutrition,
                isCustom = true
            )
            onSave(savedRecipe)
        }
    }

    val screenTitle = when {
        isExistingCustom -> stringResource(R.string.editor_title_edit)
        isCustomizingCopy -> stringResource(R.string.editor_title_copy)
        else -> stringResource(R.string.editor_title_new)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = screenTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = requestClose,
                        modifier = Modifier.tvFocusable(
                            tag = "btn_editor_close",
                            shape = CircleShape,
                            onClick = requestClose
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_description),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = triggerSave,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_editor_save",
                                shape = RoundedCornerShape(12.dp),
                                onClick = triggerSave
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.editor_save_btn),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("recipe_editor_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Offline privacy hint
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.editor_saved_privately_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (!isExistingCustom && onOpenImportSheet != null) {
                    item {
                        OutlinedButton(
                            onClick = onOpenImportSheet,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable(
                                    tag = "btn_editor_import_recipe",
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = onOpenImportSheet
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_editor_import_recipe),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Zero-permission Photo Picker Card
                item {
                    PhotoSectionCard(
                        thumbnailUrl = thumbnailUrl,
                        recipeName = name,
                        isImporting = isImportingPhoto,
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemovePhoto = { thumbnailUrl = "" }
                    )
                }

                // Core Recipe Info
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    if (nameError && it.isNotBlank()) nameError = false
                                },
                                label = { Text(stringResource(R.string.editor_field_name_label)) },
                                placeholder = { Text(stringResource(R.string.editor_field_name_hint)) },
                                isError = nameError,
                                supportingText = if (nameError) {
                                    { Text(stringResource(R.string.editor_error_name_required)) }
                                } else null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_input_name")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.editor_field_category_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EDITOR_CATEGORIES.forEach { cat ->
                                        val selected = category.equals(cat, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = { category = cat },
                                            label = {
                                                Text(
                                                    text = localizedCategoryName(cat),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("editor_category_${cat.lowercase()}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = area,
                                onValueChange = { area = it },
                                label = { Text(stringResource(R.string.editor_field_cuisine_label)) },
                                placeholder = { Text(stringResource(R.string.editor_field_cuisine_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_input_cuisine")
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                EditorStepperField(
                                    label = stringResource(R.string.editor_field_servings_label),
                                    valueText = servings.toString(),
                                    decrementEnabled = servings > 1,
                                    incrementEnabled = servings < 16,
                                    onDecrement = { servings = (servings - 1).coerceAtLeast(1) },
                                    onIncrement = { servings = (servings + 1).coerceAtMost(16) },
                                    testTagPrefix = "editor_servings"
                                )

                                EditorStepperField(
                                    label = stringResource(R.string.editor_field_prep_time_label),
                                    valueText = stringResource(R.string.prep_time_minutes_format, prepTimeMinutes),
                                    decrementEnabled = prepTimeMinutes > 5,
                                    incrementEnabled = prepTimeMinutes < 240,
                                    onDecrement = { prepTimeMinutes = (prepTimeMinutes - 5).coerceAtLeast(5) },
                                    onIncrement = { prepTimeMinutes = (prepTimeMinutes + 5).coerceAtMost(240) },
                                    testTagPrefix = "editor_prep_time"
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.editor_field_difficulty_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EDITOR_DIFFICULTIES.forEach { diff ->
                                        val selected = difficulty.equals(diff, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = { difficulty = diff },
                                            label = {
                                                Text(
                                                    text = localizedDifficultyName(diff),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("editor_difficulty_${diff.lowercase()}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = caloriesText,
                                onValueChange = { raw ->
                                    caloriesText = raw.filter { it.isDigit() }.take(5)
                                },
                                label = { Text(stringResource(R.string.editor_field_calories_label)) },
                                placeholder = { Text(stringResource(R.string.editor_field_calories_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_input_calories")
                            )
                        }
                    }
                }

                // Dynamic Ingredients Editor
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (ingredientError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.editor_section_ingredients),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            AnimatedVisibility(visible = ingredientError, enter = fadeIn(), exit = fadeOut()) {
                                Text(
                                    text = stringResource(R.string.editor_error_ingredient_required),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            ingredients.forEachIndexed { idx, row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = row.measure,
                                        onValueChange = { updated ->
                                            ingredients[idx] = row.copy(measure = updated)
                                        },
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.editor_ingredient_measure_hint),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 13.sp
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(0.42f)
                                            .testTag("editor_ing_measure_$idx")
                                    )

                                    OutlinedTextField(
                                        value = row.name,
                                        onValueChange = { updated ->
                                            ingredients[idx] = row.copy(name = updated)
                                            if (ingredientError && updated.isNotBlank()) ingredientError = false
                                        },
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.editor_ingredient_name_hint),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 13.sp
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(0.58f)
                                            .testTag("editor_ing_name_$idx")
                                    )

                                    IconButton(
                                        onClick = {
                                            if (ingredients.size > 1) {
                                                ingredients.removeAt(idx)
                                            } else {
                                                ingredients[0] = row.copy(measure = "", name = "")
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .tvFocusable("editor_ing_remove_$idx", shape = CircleShape) {
                                                if (ingredients.size > 1) {
                                                    ingredients.removeAt(idx)
                                                } else {
                                                    ingredients[0] = row.copy(measure = "", name = "")
                                                }
                                            }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.editor_remove_ingredient_desc),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    ingredients.add(EditableIngredient(allocKey(), "", ""))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable("btn_editor_add_ingredient", shape = RoundedCornerShape(12.dp)) {
                                        ingredients.add(EditableIngredient(allocKey(), "", ""))
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.editor_add_ingredient),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Dynamic Steps Editor with Live Auto-Timer Detection
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (stepError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.editor_section_steps),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            AnimatedVisibility(visible = stepError, enter = fadeIn(), exit = fadeOut()) {
                                Text(
                                    text = stringResource(R.string.editor_error_step_required),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            steps.forEachIndexed { idx, row ->
                                val detectedMinutes = remember(row.text) {
                                    Recipe.extractTimerMinutes(row.text)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.editor_step_label, idx + 1),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                if (steps.size > 1) {
                                                    steps.removeAt(idx)
                                                } else {
                                                    steps[0] = row.copy(text = "")
                                                }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .tvFocusable("editor_step_remove_$idx", shape = CircleShape) {
                                                    if (steps.size > 1) {
                                                        steps.removeAt(idx)
                                                    } else {
                                                        steps[0] = row.copy(text = "")
                                                    }
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.editor_remove_step_desc),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = row.text,
                                        onValueChange = { updated ->
                                            steps[idx] = row.copy(text = updated)
                                            if (stepError && updated.isNotBlank()) stepError = false
                                        },
                                        placeholder = { Text(stringResource(R.string.editor_step_hint)) },
                                        minLines = 2,
                                        maxLines = 6,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("editor_step_input_$idx")
                                    )

                                    AnimatedVisibility(
                                        visible = detectedMinutes != null && detectedMinutes > 0,
                                        enter = fadeIn(),
                                        exit = fadeOut()
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("editor_step_timer_badge_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Timer,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.editor_step_timer_detected,
                                                        detectedMinutes ?: 0
                                                    ),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { steps.add(EditableStep(allocKey(), "")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .tvFocusable("btn_editor_add_step", shape = RoundedCornerShape(12.dp)) {
                                        steps.add(EditableStep(allocKey(), ""))
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.editor_add_step),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Personal Notes Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.editor_section_notes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedTextField(
                                value = userNotes,
                                onValueChange = { userNotes = it },
                                placeholder = { Text(stringResource(R.string.editor_notes_hint)) },
                                minLines = 2,
                                maxLines = 6,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_input_notes")
                            )
                        }
                    }
                }

                // Delete Recipe Action (only for existing custom recipes)
                if (isExistingCustom && onDelete != null) {
                    item {
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable("btn_editor_delete", shape = RoundedCornerShape(14.dp)) {
                                    showDeleteDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.editor_delete_recipe_btn),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onClose()
                    },
                    modifier = Modifier.testTag("btn_editor_confirm_discard")
                ) {
                    Text(
                        text = stringResource(R.string.editor_discard_confirm),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.editor_keep_editing))
                }
            }
        )
    }

    if (showDeleteDialog && existingRecipe != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.editor_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.editor_delete_confirm_message, existingRecipe.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(existingRecipe)
                    },
                    modifier = Modifier.testTag("btn_editor_confirm_delete")
                ) {
                    Text(
                        text = stringResource(R.string.editor_delete_recipe_btn),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun PhotoSectionCard(
    thumbnailUrl: String,
    recipeName: String,
    isImporting: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = recipeName.ifBlank { stringResource(R.string.editor_photo_add) },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = stringResource(R.string.editor_photo_add),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isImporting) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    enabled = !isImporting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_editor_pick_photo", shape = RoundedCornerShape(12.dp), onClick = onPickPhoto)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (thumbnailUrl.isNotBlank()) {
                            stringResource(R.string.editor_photo_change)
                        } else {
                            stringResource(R.string.editor_photo_add)
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (thumbnailUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRemovePhoto,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_editor_remove_photo", shape = RoundedCornerShape(12.dp), onClick = onRemovePhoto)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.editor_photo_remove),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorStepperField(
    label: String,
    valueText: String,
    decrementEnabled: Boolean,
    incrementEnabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = decrementEnabled,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_dec")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = stringResource(R.string.decrease_portions_desc),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("${testTagPrefix}_val")
                )
                IconButton(
                    onClick = onIncrement,
                    enabled = incrementEnabled,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_inc")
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
