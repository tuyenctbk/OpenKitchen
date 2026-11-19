package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun ActiveCookTimersBar(
    timers: List<CookTimerEntry>,
    currentStepIndex: Int,
    onJumpToStep: (Int) -> Unit,
    onDismissFinished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Show timers running or paused-midway on other steps, plus any finished timers
    val dockTimers = timers
        .filter { timer ->
            timer.isFinished ||
                (timer.stepIndex != currentStepIndex &&
                    (timer.isRunning || timer.remainingSeconds < timer.totalSeconds))
        }
        .sortedBy { it.stepIndex }

    AnimatedVisibility(
        visible = dockTimers.isNotEmpty(),
        enter = fadeIn(tween(220)) + expandVertically(tween(240)),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(200)),
        modifier = modifier
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "dockTimerPulse")
        val finishedPulse by infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.16f,
            animationSpec = infiniteRepeatable(
                animation = tween(550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dockPulseScale"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockTimers.forEach { timer ->
                val jumpDesc = stringResource(R.string.timer_jump_to_step_desc, timer.stepNumber)
                val pillLabel = if (timer.isFinished) {
                    stringResource(R.string.timer_dock_done_format, timer.stepNumber)
                } else {
                    stringResource(
                        R.string.timer_dock_step_format,
                        timer.stepNumber,
                        CookTimerFormatter.formatDuration(timer.remainingSeconds)
                    )
                }

                val containerColor = when {
                    timer.isFinished -> MaterialTheme.colorScheme.primaryContainer
                    timer.isRunning -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val contentColor = when {
                    timer.isFinished -> MaterialTheme.colorScheme.onPrimaryContainer
                    timer.isRunning -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val borderColor = if (timer.isFinished || timer.isRunning) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                }

                val pillShape = RoundedCornerShape(50)
                val jumpAction = { onJumpToStep(timer.stepIndex) }

                Surface(
                    color = containerColor,
                    shape = pillShape,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(pillShape)
                        .clickable(onClick = jumpAction)
                        .semantics { contentDescription = jumpDesc }
                        .tvFocusable(
                            tag = "timer_dock_step_${timer.stepIndex}",
                            shape = pillShape,
                            onClick = jumpAction
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 12.dp,
                            end = if (timer.isFinished) 4.dp else 12.dp,
                            top = 6.dp,
                            bottom = 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                timer.isFinished -> Icons.Default.NotificationsActive
                                timer.isRunning -> Icons.Default.Timer
                                else -> Icons.Default.Pause
                            },
                            contentDescription = null,
                            tint = if (timer.isFinished) MaterialTheme.colorScheme.primary else contentColor,
                            modifier = Modifier
                                .size(16.dp)
                                .scale(if (timer.isFinished) finishedPulse else 1.0f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pillLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (timer.isFinished) {
                            IconButton(
                                onClick = { onDismissFinished(timer.key) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusable(
                                        tag = "btn_dock_dismiss_${timer.stepIndex}",
                                        shape = CircleShape,
                                        onClick = { onDismissFinished(timer.key) }
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.timer_dismiss),
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
