package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ai.ChefAssistantReply
import com.example.data.ai.ChefQuickTopic
import com.example.data.ai.ChefResponseSource
import com.example.data.local.UnitPreferencesRepository
import com.example.data.model.Recipe
import com.example.data.remote.GeminiFailureReason
import com.example.data.repository.PantryMatchResult
import com.example.ui.viewmodel.ByokVerificationState
import com.example.ui.viewmodel.ChefAssistantTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChefAssistantSheet(
    activeTab: ChefAssistantTab,
    activeRecipe: Recipe?,
    chefQuestion: String,
    chefReply: ChefAssistantReply?,
    isChefLoading: Boolean,
    pantryQuery: String,
    pantryResults: List<PantryMatchResult>,
    hasSearchedPantry: Boolean,
    isPantrySearching: Boolean,
    byokApiKey: String,
    byokEnabled: Boolean,
    geminiModel: String,
    byokVerificationState: ByokVerificationState,
    onDismiss: () -> Unit,
    onSelectTab: (ChefAssistantTab) -> Unit,
    onQuestionChange: (String) -> Unit,
    onAskQuestion: (String) -> Unit,
    onQuickTopicClick: (ChefQuickTopic) -> Unit,
    onPantryQueryChange: (String) -> Unit,
    onSearchPantry: (String) -> Unit,
    onSelectPantryRecipe: (Recipe) -> Unit,
    onByokEnabledChange: (Boolean) -> Unit,
    onModelChange: (String) -> Unit,
    onSaveByokKey: (String) -> Unit,
    onVerifyByokKey: (String) -> Unit,
    onClearByokKey: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("chef_assistant_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.chef_ai_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeRecipe != null) {
                                stringResource(R.string.chef_ai_subtitle_context, activeRecipe.name)
                            } else {
                                stringResource(R.string.chef_ai_subtitle_general)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .tvFocusable("btn_close_chef_sheet", shape = CircleShape, onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_ingredients_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Engine Status Badge
            val usingByokNow = byokEnabled && byokApiKey.isNotBlank()
            Surface(
                color = if (usingByokNow) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (usingByokNow) Icons.Default.Key else Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (usingByokNow) {
                            stringResource(R.string.chef_ai_mode_byok_badge, geminiModel)
                        } else {
                            stringResource(R.string.chef_ai_mode_offline_badge)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Segmented Tabs (48.dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChefSheetTabButton(
                    label = stringResource(R.string.chef_ai_tab_ask),
                    selected = activeTab == ChefAssistantTab.ASK,
                    tag = "tab_chef_ask",
                    onClick = { onSelectTab(ChefAssistantTab.ASK) },
                    modifier = Modifier.weight(1f)
                )
                ChefSheetTabButton(
                    label = stringResource(R.string.chef_ai_tab_pantry),
                    selected = activeTab == ChefAssistantTab.PANTRY,
                    tag = "tab_chef_pantry",
                    onClick = { onSelectTab(ChefAssistantTab.PANTRY) },
                    modifier = Modifier.weight(1f)
                )
                ChefSheetTabButton(
                    label = stringResource(R.string.chef_ai_tab_settings),
                    selected = activeTab == ChefAssistantTab.SETTINGS,
                    tag = "tab_chef_settings",
                    onClick = { onSelectTab(ChefAssistantTab.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Tab Body (scrollable inside the sheet)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "chefSheetTabAnim"
                ) { tab ->
                    when (tab) {
                        ChefAssistantTab.ASK -> AskChefTabContent(
                            chefQuestion = chefQuestion,
                            chefReply = chefReply,
                            isChefLoading = isChefLoading,
                            onQuestionChange = onQuestionChange,
                            onAskQuestion = onAskQuestion,
                            onQuickTopicClick = onQuickTopicClick
                        )
                        ChefAssistantTab.PANTRY -> PantryMatchTabContent(
                            pantryQuery = pantryQuery,
                            pantryResults = pantryResults,
                            hasSearchedPantry = hasSearchedPantry,
                            isPantrySearching = isPantrySearching,
                            onPantryQueryChange = onPantryQueryChange,
                            onSearchPantry = onSearchPantry,
                            onSelectPantryRecipe = onSelectPantryRecipe
                        )
                        ChefAssistantTab.SETTINGS -> ByokSettingsTabContent(
                            byokApiKey = byokApiKey,
                            byokEnabled = byokEnabled,
                            geminiModel = geminiModel,
                            verificationState = byokVerificationState,
                            onByokEnabledChange = onByokEnabledChange,
                            onModelChange = onModelChange,
                            onSaveByokKey = onSaveByokKey,
                            onVerifyByokKey = onVerifyByokKey,
                            onClearByokKey = onClearByokKey
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChefSheetTabButton(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(180),
        label = "chefTabBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "chefTabContent"
    )

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .tvFocusable(tag = tag, shape = RoundedCornerShape(14.dp), onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskChefTabContent(
    chefQuestion: String,
    chefReply: ChefAssistantReply?,
    isChefLoading: Boolean,
    onQuestionChange: (String) -> Unit,
    onAskQuestion: (String) -> Unit,
    onQuickTopicClick: (ChefQuickTopic) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Culinary Chips (100% Free Offline instant helpers)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val topics = listOf(
                ChefQuickTopic.SUBSTITUTIONS to R.string.chef_ai_quick_swaps,
                ChefQuickTopic.MAKE_VEGAN to R.string.chef_ai_quick_vegan,
                ChefQuickTopic.MAKE_GLUTEN_FREE to R.string.chef_ai_quick_gf,
                ChefQuickTopic.PREP_AND_DONENESS to R.string.chef_ai_quick_temps,
                ChefQuickTopic.RESCUE_SEASONING to R.string.chef_ai_quick_rescue,
                ChefQuickTopic.OVEN_AND_UNITS to R.string.chef_ai_quick_units
            )
            topics.forEach { (topic, labelRes) ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickTopicClick(topic) },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("chip_quick_${topic.name}", shape = RoundedCornerShape(12.dp)) {
                            onQuickTopicClick(topic)
                        }
                )
            }
        }

        // Question Input + Send Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chefQuestion,
                onValueChange = onQuestionChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.chef_ai_question_placeholder),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onAskQuestion(chefQuestion) }),
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("input_chef_question")
            )

            Button(
                onClick = { onAskQuestion(chefQuestion) },
                enabled = !isChefLoading && chefQuestion.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 52.dp)
                    .tvFocusable("btn_ask_chef_submit", shape = RoundedCornerShape(16.dp)) {
                        onAskQuestion(chefQuestion)
                    }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.chef_ai_ask_btn),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Loading indicator or Response Card
        AnimatedVisibility(visible = isChefLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.chef_ai_thinking),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!isChefLoading && chefReply != null) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chef_reply_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Fallback warning notice if BYOK failed and gracefully fell back
                    chefReply.fallbackReason?.let { reason ->
                        val fallbackMsgRes = when (reason) {
                            GeminiFailureReason.INVALID_KEY -> R.string.chef_ai_fallback_invalid_key
                            GeminiFailureReason.QUOTA_EXCEEDED -> R.string.chef_ai_fallback_quota
                            GeminiFailureReason.NETWORK_UNAVAILABLE -> R.string.chef_ai_fallback_offline
                            else -> R.string.chef_ai_fallback_error
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(fallbackMsgRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = chefReply.question,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (chefReply.source == ChefResponseSource.GEMINI_BYOK) {
                                        R.string.chef_source_badge_byok
                                    } else {
                                        R.string.chef_source_badge_free
                                    }
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = chefReply.answer,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else if (!isChefLoading) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.chef_ai_empty_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PantryMatchTabContent(
    pantryQuery: String,
    pantryResults: List<PantryMatchResult>,
    hasSearchedPantry: Boolean,
    isPantrySearching: Boolean,
    onPantryQueryChange: (String) -> Unit,
    onSearchPantry: (String) -> Unit,
    onSelectPantryRecipe: (Recipe) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.chef_pantry_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = pantryQuery,
                onValueChange = onPantryQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.chef_pantry_placeholder),
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Kitchen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchPantry(pantryQuery) }),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("input_pantry_ingredients")
            )

            Button(
                onClick = { onSearchPantry(pantryQuery) },
                enabled = !isPantrySearching && pantryQuery.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 52.dp)
                    .tvFocusable("btn_pantry_search", shape = RoundedCornerShape(16.dp)) {
                        onSearchPantry(pantryQuery)
                    }
            ) {
                Text(
                    text = stringResource(R.string.chef_pantry_find_btn),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (isPantrySearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        } else if (hasSearchedPantry && pantryResults.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.chef_pantry_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            pantryResults.forEach { item ->
                Card(
                    onClick = { onSelectPantryRecipe(item.recipe) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusable(
                            tag = "pantry_match_${item.recipe.id}",
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onSelectPantryRecipe(item.recipe) }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(item.recipe.thumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = item.recipe.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.recipe.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.chef_pantry_matches_count,
                                    item.matchedIngredients.size,
                                    item.matchedIngredients.joinToString(", ")
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.prep_time_minutes_format, item.recipe.prepTimeMinutes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = stringResource(R.string.btn_view_details),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ByokSettingsTabContent(
    byokApiKey: String,
    byokEnabled: Boolean,
    geminiModel: String,
    verificationState: ByokVerificationState,
    onByokEnabledChange: (Boolean) -> Unit,
    onModelChange: (String) -> Unit,
    onSaveByokKey: (String) -> Unit,
    onVerifyByokKey: (String) -> Unit,
    onClearByokKey: () -> Unit
) {
    var keyDraft by remember(byokApiKey) { mutableStateOf(byokApiKey) }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(byokApiKey) {
        if (byokApiKey != keyDraft) {
            keyDraft = byokApiKey
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.chef_byok_heading),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        // Tier 1 Free Explanation
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.chef_byok_free_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.chef_byok_free_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Tier 2 BYOK Configuration Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.chef_byok_option_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.chef_byok_option_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onByokEnabledChange(!byokEnabled) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.chef_byok_enable_toggle),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = byokEnabled,
                        onCheckedChange = onByokEnabledChange,
                        modifier = Modifier.testTag("switch_byok_enabled")
                    )
                }

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text(stringResource(R.string.chef_byok_key_label)) },
                    placeholder = { Text(stringResource(R.string.chef_byok_key_placeholder)) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(R.string.chef_byok_show_key_desc)
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_byok_api_key")
                )

                // Model Selector
                Text(
                    text = stringResource(R.string.chef_byok_model_label),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val models = listOf(
                        UnitPreferencesRepository.DEFAULT_GEMINI_MODEL to R.string.chef_byok_model_flash,
                        UnitPreferencesRepository.LITE_GEMINI_MODEL to R.string.chef_byok_model_lite
                    )
                    models.forEach { (modelId, labelRes) ->
                        FilterChip(
                            selected = geminiModel == modelId,
                            onClick = { onModelChange(modelId) },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveByokKey(keyDraft) },
                        enabled = keyDraft.trim().isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_save_byok_key")
                    ) {
                        Text(
                            text = stringResource(R.string.chef_byok_save_btn),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = { onVerifyByokKey(keyDraft) },
                        enabled = keyDraft.trim().isNotEmpty() && verificationState != ByokVerificationState.Checking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_verify_byok_key")
                    ) {
                        if (verificationState == ByokVerificationState.Checking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = stringResource(R.string.chef_byok_verify_btn),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (byokApiKey.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                keyDraft = ""
                                onClearByokKey()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_clear_byok_key")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.chef_byok_clear_btn),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Verification / Save feedback
                val statusMessage: String? = when (verificationState) {
                    ByokVerificationState.Saved -> stringResource(R.string.chef_byok_status_saved)
                    ByokVerificationState.Cleared -> stringResource(R.string.chef_byok_status_cleared)
                    ByokVerificationState.Valid -> stringResource(R.string.chef_byok_status_valid)
                    is ByokVerificationState.Failed -> when (verificationState.reason) {
                        GeminiFailureReason.INVALID_KEY -> stringResource(R.string.chef_ai_fallback_invalid_key)
                        GeminiFailureReason.QUOTA_EXCEEDED -> stringResource(R.string.chef_ai_fallback_quota)
                        GeminiFailureReason.NETWORK_UNAVAILABLE -> stringResource(R.string.chef_ai_fallback_offline)
                        else -> stringResource(R.string.chef_ai_fallback_error)
                    }
                    else -> null
                }

                statusMessage?.let { msg ->
                    val isError = verificationState is ByokVerificationState.Failed
                    Surface(
                        color = if (isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isError) Icons.Default.Info else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.chef_byok_privacy_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
