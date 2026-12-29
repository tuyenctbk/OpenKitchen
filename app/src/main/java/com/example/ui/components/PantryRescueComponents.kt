package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PantryAlertPreferencesEntity
import com.example.data.local.PantryRescueLogEntity
import com.example.data.local.PantryRescueOutcome
import com.example.data.model.PantryHealthSummary
import com.example.data.model.PantryRescueMatch
import com.example.data.model.PantryRescueStats
import com.example.data.model.Recipe

@Composable
fun PantryRescueSummaryCard(
    healthSummary: PantryHealthSummary,
    stats: PantryRescueStats,
    alertsEnabled: Boolean,
    onViewExpiring: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasExpired = healthSummary.expiredItems.isNotEmpty()
    val hasSoon = healthSummary.expiringSoonItems.isNotEmpty()
    val showUrgent = alertsEnabled && (hasExpired || hasSoon)

    val containerColor by animateColorAsState(
        targetValue = when {
            showUrgent && hasExpired -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
            showUrgent && hasSoon -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)
            else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        },
        animationSpec = tween(260),
        label = "pantry_rescue_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            showUrgent && hasExpired -> MaterialTheme.colorScheme.onErrorContainer
            showUrgent && hasSoon -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = tween(260),
        label = "pantry_rescue_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            showUrgent && hasExpired -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            showUrgent && hasSoon -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        },
        animationSpec = tween(260),
        label = "pantry_rescue_border"
    )

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("card_pantry_rescue_summary")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showUrgent) Icons.Default.WarningAmber else Icons.Default.Eco,
                            contentDescription = null,
                            tint = if (showUrgent && hasExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            showUrgent && hasExpired -> stringResource(
                                R.string.pantry_rescue_urgent_expired_title,
                                healthSummary.expiredItems.size
                            )
                            showUrgent -> stringResource(
                                R.string.pantry_rescue_urgent_soon_title,
                                healthSummary.expiringSoonItems.size,
                                healthSummary.warningWindowDays
                            )
                            else -> stringResource(R.string.pantry_rescue_all_fresh_title)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (stats.totalLogged > 0) {
                            stringResource(
                                R.string.pantry_rescue_stats_inline,
                                stats.totalRescued,
                                stats.rescueRatePercent
                            )
                        } else {
                            stringResource(
                                R.string.pantry_rescue_window_hint,
                                healthSummary.warningWindowDays
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.tvFocusable(
                        tag = "btn_pantry_alert_settings",
                        shape = CircleShape,
                        onClick = onOpenSettings
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.pantry_alert_settings_desc),
                        tint = contentColor
                    )
                }
            }

            if (showUrgent) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val previewNames = healthSummary.urgentItems.take(3).joinToString(", ") { it.name }
                    Text(
                        text = previewNames,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onViewExpiring,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable(
                                tag = "btn_pantry_filter_urgent",
                                shape = RoundedCornerShape(10.dp),
                                onClick = onViewExpiring
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pantry_rescue_use_first_cta),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiscoverPantryRescueBanner(
    healthSummary: PantryHealthSummary,
    topMatch: PantryRescueMatch?,
    alertsEnabled: Boolean,
    onOpenPantryExpiring: () -> Unit,
    onOpenRecipe: (Recipe) -> Unit,
    modifier: Modifier = Modifier
) {
    val showUrgent = alertsEnabled && healthSummary.hasUrgentAlerts
    if (!showUrgent && topMatch == null) return

    val hasExpired = healthSummary.expiredItems.isNotEmpty()
    val containerColor by animateColorAsState(
        targetValue = when {
            showUrgent && hasExpired -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
            showUrgent -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)
            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
        },
        animationSpec = tween(260),
        label = "discover_rescue_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            showUrgent && hasExpired -> MaterialTheme.colorScheme.onErrorContainer
            showUrgent -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(260),
        label = "discover_rescue_fg"
    )

    Surface(
        onClick = onOpenPantryExpiring,
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.16f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .tvFocusable(
                tag = "card_discover_pantry_rescue",
                shape = RoundedCornerShape(20.dp),
                onClick = onOpenPantryExpiring
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showUrgent) Icons.Default.Schedule else Icons.Default.Eco,
                            contentDescription = null,
                            tint = if (showUrgent && hasExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showUrgent) {
                            stringResource(R.string.discover_pantry_rescue_title, healthSummary.urgentCount)
                        } else {
                            stringResource(R.string.discover_pantry_ready_title)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (showUrgent) {
                        healthSummary.urgentItems.take(3).joinToString(", ") { it.name }
                    } else {
                        stringResource(
                            R.string.discover_pantry_ready_subtitle,
                            topMatch!!.matchPercent,
                            topMatch.recipe.name
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = stringResource(R.string.pantry_rescue_use_first_cta),
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (topMatch != null) {
                Surface(
                    onClick = { onOpenRecipe(topMatch.recipe) },
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable(
                            tag = "btn_discover_rescue_top_recipe",
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onOpenRecipe(topMatch.recipe) }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.discover_pantry_top_match_cta,
                                topMatch.recipe.name,
                                topMatch.matchPercent
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PantryAlertSettingsSheet(
    currentPrefs: PantryAlertPreferencesEntity,
    stats: PantryRescueStats,
    recentLogs: List<PantryRescueLogEntity>,
    onSave: (PantryAlertPreferencesEntity) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var alertsEnabled by remember(currentPrefs) { mutableStateOf(currentPrefs.alertsEnabled) }
    var warningDays by remember(currentPrefs) { mutableIntStateOf(currentPrefs.warningWindowDays) }
    var preferDietary by remember(currentPrefs) { mutableStateOf(currentPrefs.preferDietaryCompatible) }
    var dailyNotif by remember(currentPrefs) { mutableStateOf(currentPrefs.dailyNotificationsEnabled) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        dailyNotif = granted
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("sheet_pantry_alert_settings")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (dailyNotif) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pantry_alert_sheet_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.pantry_alert_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Waste-saved stats card
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RescueStatColumn(
                        value = stats.totalRescued.toString(),
                        label = stringResource(R.string.pantry_stat_rescued)
                    )
                    RescueStatColumn(
                        value = stats.totalDiscarded.toString(),
                        label = stringResource(R.string.pantry_stat_discarded)
                    )
                    RescueStatColumn(
                        value = "${stats.rescueRatePercent}%",
                        label = stringResource(R.string.pantry_stat_rate)
                    )
                }
            }

            // In-app alerts switch
            SettingToggleRow(
                title = stringResource(R.string.pantry_alert_enable_inapp),
                subtitle = stringResource(R.string.pantry_alert_enable_inapp_desc),
                checked = alertsEnabled,
                onCheckedChange = { alertsEnabled = it },
                testTag = "switch_pantry_alerts_enabled"
            )

            // Warning window selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.pantry_alert_window_label),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PantryAlertPreferencesEntity.WARNING_WINDOW_OPTIONS.forEach { days ->
                        val selected = warningDays == days
                        FilterChip(
                            selected = selected,
                            onClick = { warningDays = days },
                            label = {
                                Text(
                                    text = stringResource(R.string.pantry_alert_window_days_format, days),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("chip_pantry_window_$days")
                        )
                    }
                }
            }

            // Prioritize dietary-compatible rescue recipes
            SettingToggleRow(
                title = stringResource(R.string.pantry_alert_prefer_dietary),
                subtitle = stringResource(R.string.pantry_alert_prefer_dietary_desc),
                checked = preferDietary,
                onCheckedChange = { preferDietary = it },
                testTag = "switch_pantry_prefer_dietary"
            )

            // Opt-in daily local expiry notification
            SettingToggleRow(
                title = stringResource(R.string.pantry_alert_daily_notif),
                subtitle = stringResource(R.string.pantry_alert_daily_notif_desc),
                checked = dailyNotif,
                onCheckedChange = { wantEnabled ->
                    if (!wantEnabled) {
                        dailyNotif = false
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !PantryExpiryNotifier.hasNotificationPermission(context)
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        dailyNotif = true
                    }
                },
                testTag = "switch_pantry_daily_notif"
            )

            if (recentLogs.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.pantry_rescue_history_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onClearLogs,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_clear_pantry_rescue_logs")
                    ) {
                        Text(
                            text = stringResource(R.string.pantry_rescue_clear_history),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentLogs.take(6).forEach { log ->
                        val isRescued = log.outcome == PantryRescueOutcome.RESCUED
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRescued) Icons.Default.Eco else Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = if (isRescued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.itemName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            if (isRescued) R.string.pantry_log_outcome_rescued
                                            else R.string.pantry_log_outcome_discarded
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isRescued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteLog(log.id) },
                                    modifier = Modifier.testTag("btn_delete_rescue_log_${log.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = stringResource(R.string.pantry_delete_item_desc, log.itemName),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(
                        currentPrefs.copy(
                            warningWindowDays = warningDays,
                            alertsEnabled = alertsEnabled,
                            preferDietaryCompatible = preferDietary,
                            dailyNotificationsEnabled = dailyNotif
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_pantry_alerts")
            ) {
                Text(
                    text = stringResource(R.string.pantry_alert_save_btn),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RescueStatColumn(
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
