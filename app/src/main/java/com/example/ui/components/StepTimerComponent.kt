package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.Locale

@Composable
fun StepTimerComponent(
    timerEntry: CookTimerEntry,
    onSetDuration: (durationSeconds: Int, autoStart: Boolean) -> Unit,
    onAdjustSeconds: (deltaSeconds: Int) -> Unit,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onDismissFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSeconds = timerEntry.totalSeconds.coerceAtLeast(CookTimerFormatter.MIN_TIMER_SECONDS)
    val remainingSeconds = timerEntry.remainingSeconds.coerceIn(0, totalSeconds)
    val isRunning = timerEntry.isRunning
    val isFinished = timerEntry.isFinished

    var isEditorOpen by remember(timerEntry.key) { mutableStateOf(false) }
    var draftSeconds by remember(timerEntry.key, totalSeconds) {
        mutableIntStateOf(totalSeconds)
    }

    val rawProgress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(350),
        label = "timerProgress"
    )

    val timeFormatted = CookTimerFormatter.formatDuration(remainingSeconds)

    val timerBgColor by animateColorAsState(
        targetValue = when {
            isFinished -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            isRunning -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(300),
        label = "timerBg"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isRunning || isFinished) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        },
        animationSpec = tween(300),
        label = "timerBorder"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "timerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isFinished) 1.22f else if (isRunning) 1.12f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isFinished) 500 else 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timerIconPulse"
    )

    val toggleEditorAction = {
        if (!isEditorOpen) {
            draftSeconds = if (remainingSeconds > 0 && !isFinished && isRunning) {
                remainingSeconds
            } else {
                totalSeconds
            }
        }
        isEditorOpen = !isEditorOpen
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusable("timer_surface_${timerEntry.stepIndex}", shape = RoundedCornerShape(20.dp)),
        color = timerBgColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (isRunning || isFinished) 1.5.dp else 1.dp, borderColor)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideTimer = maxWidth >= 680.dp
            Column(
                modifier = Modifier.padding(if (isWideTimer) 14.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Header: Title, Countdown Readout (tap to customize), Set button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isFinished) Icons.Default.NotificationsActive else Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(if (isRunning || isFinished) pulseScale else 1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isFinished) stringResource(R.string.timer_complete_title) else timerEntry.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val setDesc = stringResource(R.string.timer_set_desc)
                    Text(
                        text = timeFormatted,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFinished || isRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = toggleEditorAction)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .semantics { contentDescription = setDesc }
                            .testTag("timer_readout")
                    )

                    OutlinedButton(
                        onClick = toggleEditorAction,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isEditorOpen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            }
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = setDesc }
                            .tvFocusable(
                                tag = "btn_set_timer",
                                shape = RoundedCornerShape(10.dp),
                                onClick = toggleEditorAction
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.timer_set),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Expandable Direct Countdown Setter (Presets + Custom Minutes/Seconds Steppers)
            AnimatedVisibility(
                visible = isEditorOpen,
                enter = fadeIn(tween(200)) + expandVertically(tween(240)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(200))
            ) {
                StepTimerEditorPanel(
                    draftSeconds = draftSeconds,
                    onDraftSecondsChange = { updated ->
                        draftSeconds = updated.coerceIn(
                            CookTimerFormatter.MIN_TIMER_SECONDS,
                            CookTimerFormatter.MAX_TIMER_SECONDS
                        )
                    },
                    onApplyOnly = {
                        onSetDuration(draftSeconds, false)
                        isEditorOpen = false
                    },
                    onApplyAndStart = {
                        onSetDuration(draftSeconds, true)
                        isEditorOpen = false
                    }
                )
            }

            Spacer(modifier = Modifier.height(if (isWideTimer) 10.dp else 14.dp))

            if (isWideTimer) {
                // Single unified horizontal control row on TV / wide tablets (no vertical clipping)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sub1mAction = { onAdjustSeconds(-60) }
                    OutlinedButton(
                        onClick = sub1mAction,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                            .tvFocusable("btn_sub_1min", shape = RoundedCornerShape(10.dp), onClick = sub1mAction)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_sub_1m),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val add1mAction = { onAdjustSeconds(60) }
                    OutlinedButton(
                        onClick = add1mAction,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                            .tvFocusable("btn_add_1min", shape = RoundedCornerShape(10.dp), onClick = add1mAction)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_add_1m),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val add5mAction = { onAdjustSeconds(300) }
                    OutlinedButton(
                        onClick = add5mAction,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                            .tvFocusable("btn_add_5min", shape = RoundedCornerShape(10.dp), onClick = add5mAction)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_add_5m),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (isFinished) {
                        OutlinedButton(
                            onClick = onDismissFinished,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable("btn_dismiss_timer", shape = RoundedCornerShape(12.dp), onClick = onDismissFinished)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.timer_dismiss),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusable("btn_reset_timer", shape = CircleShape, onClick = onReset)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.reset_timer_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onToggleStartPause,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_toggle_timer", shape = RoundedCornerShape(12.dp), onClick = onToggleStartPause)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isRunning) {
                                stringResource(R.string.pause_timer_desc)
                            } else {
                                stringResource(R.string.start_timer_desc)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isRunning -> stringResource(R.string.btn_pause)
                                isFinished -> stringResource(R.string.btn_restart)
                                else -> stringResource(R.string.btn_start)
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                // Row 1: Quick Adjust (-1m / +1m / +5m)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sub1mAction = { onAdjustSeconds(-60) }
                    OutlinedButton(
                        onClick = sub1mAction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_sub_1min", shape = RoundedCornerShape(10.dp), onClick = sub1mAction)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_sub_1m),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val add1mAction = { onAdjustSeconds(60) }
                    OutlinedButton(
                        onClick = add1mAction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_add_1min", shape = RoundedCornerShape(10.dp), onClick = add1mAction)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_add_1m),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val add5mAction = { onAdjustSeconds(300) }
                    OutlinedButton(
                        onClick = add5mAction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_add_5min", shape = RoundedCornerShape(10.dp), onClick = add5mAction)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_add_5m),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 2: Reset / Dismiss & Start / Pause / Restart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFinished) {
                        OutlinedButton(
                            onClick = onDismissFinished,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .tvFocusable("btn_dismiss_timer", shape = RoundedCornerShape(12.dp), onClick = onDismissFinished)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.timer_dismiss),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusable("btn_reset_timer", shape = CircleShape, onClick = onReset)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.reset_timer_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onToggleStartPause,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .tvFocusable("btn_toggle_timer", shape = RoundedCornerShape(12.dp), onClick = onToggleStartPause)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isRunning) {
                                stringResource(R.string.pause_timer_desc)
                            } else {
                                stringResource(R.string.start_timer_desc)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isRunning -> stringResource(R.string.btn_pause)
                                isFinished -> stringResource(R.string.btn_restart)
                                else -> stringResource(R.string.btn_start)
                            },
                            fontSize = 14.sp,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepTimerEditorPanel(
    draftSeconds: Int,
    onDraftSecondsChange: (Int) -> Unit,
    onApplyOnly: () -> Unit,
    onApplyAndStart: () -> Unit
) {
    val totalMinutes = draftSeconds / 60
    val remainderSeconds = draftSeconds % 60

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .testTag("timer_custom_editor")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Presets (1m, 3m, 5m, 10m, 15m, 30m)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CookTimerFormatter.QUICK_PRESETS_SECONDS.forEach { presetSec ->
                    val presetMins = presetSec / 60
                    val selected = draftSeconds == presetSec
                    FilterChip(
                        selected = selected,
                        onClick = { onDraftSecondsChange(presetSec) },
                        label = {
                            Text(
                                text = stringResource(R.string.timer_preset_format, presetMins),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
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
                            .tvFocusable(
                                tag = "btn_timer_preset_${presetMins}m",
                                shape = RoundedCornerShape(10.dp),
                                onClick = { onDraftSecondsChange(presetSec) }
                            )
                    )
                }
            }

            // Custom Minutes & Seconds Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DurationUnitStepper(
                    label = stringResource(R.string.timer_minutes_label),
                    valueText = String.format(Locale.US, "%02d", totalMinutes),
                    minusTag = "btn_timer_min_minus",
                    plusTag = "btn_timer_min_plus",
                    minusDesc = stringResource(R.string.timer_decrease_min_desc),
                    plusDesc = stringResource(R.string.timer_increase_min_desc),
                    onMinus = { onDraftSecondsChange(draftSeconds - 60) },
                    onPlus = { onDraftSecondsChange(draftSeconds + 60) },
                    modifier = Modifier.weight(1f)
                )

                DurationUnitStepper(
                    label = stringResource(R.string.timer_seconds_label),
                    valueText = String.format(Locale.US, "%02d", remainderSeconds),
                    minusTag = "btn_timer_sec_minus",
                    plusTag = "btn_timer_sec_plus",
                    minusDesc = stringResource(R.string.timer_decrease_sec_desc),
                    plusDesc = stringResource(R.string.timer_increase_sec_desc),
                    onMinus = { onDraftSecondsChange(draftSeconds - 15) },
                    onPlus = { onDraftSecondsChange(draftSeconds + 15) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Apply / Start Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onApplyOnly,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_apply_timer", shape = RoundedCornerShape(12.dp), onClick = onApplyOnly)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.timer_apply),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onApplyAndStart,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .tvFocusable("btn_apply_start_timer", shape = RoundedCornerShape(12.dp), onClick = onApplyAndStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.timer_apply_start),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationUnitStepper(
    label: String,
    valueText: String,
    minusTag: String,
    plusTag: String,
    minusDesc: String,
    plusDesc: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier
                        .size(48.dp)
                        .tvFocusable(minusTag, shape = CircleShape, onClick = onMinus)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = minusDesc,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = valueText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = onPlus,
                    modifier = Modifier
                        .size(48.dp)
                        .tvFocusable(plusTag, shape = CircleShape, onClick = onPlus)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = plusDesc,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
