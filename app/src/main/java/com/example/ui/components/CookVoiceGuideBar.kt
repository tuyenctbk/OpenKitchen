package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import kotlin.math.abs

@Composable
fun CookVoiceGuideBar(
    isAvailable: Boolean,
    isSpeaking: Boolean,
    autoReadEnabled: Boolean,
    speechRate: Float,
    onToggleSpeak: () -> Unit,
    onToggleAutoRead: () -> Unit,
    onCycleSpeed: () -> Unit,
    voiceCommandsAvailable: Boolean = true,
    voiceCommandsEnabled: Boolean = false,
    isVoiceListening: Boolean = false,
    voiceContinuousMode: Boolean = true,
    voiceStatusText: String? = null,
    voiceErrorReason: VoiceErrorReason = VoiceErrorReason.NONE,
    onToggleVoiceCommands: (() -> Unit)? = null,
    onToggleVoiceContinuousMode: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showVoiceGuideDialog by remember { mutableStateOf(false) }

    val voiceActive = voiceCommandsEnabled || isVoiceListening
    val containerColor by animateColorAsState(
        targetValue = when {
            isVoiceListening -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            isSpeaking -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        animationSpec = tween(240),
        label = "voiceBarContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isVoiceListening -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
            isSpeaking || autoReadEnabled || voiceCommandsEnabled -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        },
        animationSpec = tween(240),
        label = "voiceBarBorder"
    )

    val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
    val speakIconScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeaking) 1.18f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ttsIconScale"
    )
    val micIconScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isVoiceListening) 1.22f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(620),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micIconScale"
    )

    val bannerMessage = when {
        !voiceStatusText.isNullOrBlank() -> voiceStatusText
        voiceErrorReason == VoiceErrorReason.PERMISSION_DENIED -> stringResource(R.string.voice_cmd_status_permission_needed)
        voiceErrorReason == VoiceErrorReason.UNAVAILABLE -> stringResource(R.string.voice_cmd_status_unavailable)
        voiceErrorReason == VoiceErrorReason.AUDIO_OR_NETWORK -> stringResource(R.string.voice_cmd_status_error)
        isVoiceListening -> stringResource(R.string.voice_cmd_status_listening)
        else -> null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!isAvailable) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.tts_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isAvailable || (onToggleVoiceCommands != null && voiceCommandsAvailable)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isAvailable) {
                        val speakDesc = if (isSpeaking) {
                            stringResource(R.string.tts_stop_speaking_desc)
                        } else {
                            stringResource(R.string.tts_speak_step_desc)
                        }

                        // Read Aloud / Stop Button
                        Button(
                            onClick = onToggleSpeak,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSpeaking) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                contentColor = if (isSpeaking) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .semantics { contentDescription = speakDesc }
                                .tvFocusable(
                                    tag = "btn_cook_tts_play_pause",
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = onToggleSpeak
                                )
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(if (isSpeaking) speakIconScale else 1.0f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AnimatedContent(
                                targetState = isSpeaking,
                                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                                label = "ttsPlayStopLabel"
                            ) { speaking ->
                                Text(
                                    text = if (speaking) {
                                        stringResource(R.string.tts_stop)
                                    } else {
                                        stringResource(R.string.tts_listen)
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Hands-Free Voice Commands Microphone Button
                    if (onToggleVoiceCommands != null) {
                        val voiceDesc = stringResource(R.string.voice_cmd_btn_desc)
                        FilterChip(
                            selected = voiceActive,
                            onClick = onToggleVoiceCommands,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (!voiceCommandsAvailable) {
                                        Icons.Default.MicOff
                                    } else {
                                        Icons.Default.Mic
                                    },
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .scale(if (isVoiceListening) micIconScale else 1.0f)
                                )
                            },
                            label = {
                                Text(
                                    text = if (isVoiceListening || voiceCommandsEnabled) {
                                        stringResource(R.string.voice_cmd_btn_listening)
                                    } else {
                                        stringResource(R.string.voice_cmd_btn_ready)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                iconColor = MaterialTheme.colorScheme.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = voiceActive,
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .semantics { contentDescription = voiceDesc }
                                .tvFocusable(
                                    tag = "btn_cook_voice_commands",
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = onToggleVoiceCommands
                                )
                        )
                    }

                    if (isAvailable) {
                        // Auto-Read Hands-Free Toggle Chip
                        val autoReadDesc = stringResource(R.string.tts_auto_read_desc)
                        FilterChip(
                            selected = autoReadEnabled,
                            onClick = onToggleAutoRead,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSpeaking && autoReadEnabled) {
                                        Icons.Default.GraphicEq
                                    } else {
                                        Icons.Default.RecordVoiceOver
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.tts_auto_read),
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
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = autoReadEnabled,
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .semantics { contentDescription = autoReadDesc }
                                .tvFocusable(
                                    tag = "btn_cook_tts_auto_read",
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = onToggleAutoRead
                                )
                        )

                        // Speech Speed Pill (0.85x / 1.0x / 1.2x)
                        val speedLabel = formatSpeedLabel(speechRate)
                        val speedDesc = stringResource(R.string.tts_speed_desc)
                        OutlinedButton(
                            onClick = onCycleSpeed,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .semantics { contentDescription = speedDesc }
                                .tvFocusable(
                                    tag = "btn_cook_tts_speed",
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = onCycleSpeed
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.tts_speed_format, speedLabel),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Voice Commands Cheat Sheet & Settings Trigger
                    if (onToggleVoiceCommands != null) {
                        val helpDesc = stringResource(R.string.voice_cmd_help_desc)
                        IconButton(
                            onClick = { showVoiceGuideDialog = true },
                            modifier = Modifier.tvFocusable(
                                tag = "btn_cook_voice_help",
                                shape = CircleShape,
                                onClick = { showVoiceGuideDialog = true }
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = helpDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Live Voice Feedback / Status Strip
            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
            ) {
                val message = bannerMessage.orEmpty()
                val isErrorBanner = voiceErrorReason == VoiceErrorReason.PERMISSION_DENIED ||
                    voiceErrorReason == VoiceErrorReason.UNAVAILABLE ||
                    voiceErrorReason == VoiceErrorReason.AUDIO_OR_NETWORK
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("voice_command_feedback_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isErrorBanner) Icons.Default.MicOff else Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (isErrorBanner) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                            modifier = Modifier
                                .size(16.dp)
                                .scale(if (isVoiceListening && !isErrorBanner) micIconScale else 1.0f)
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isErrorBanner) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showVoiceGuideDialog) {
        VoiceCommandsGuideDialog(
            continuousMode = voiceContinuousMode,
            onContinuousModeChange = onToggleVoiceContinuousMode,
            onDismiss = { showVoiceGuideDialog = false }
        )
    }
}

@Composable
private fun VoiceCommandsGuideDialog(
    continuousMode: Boolean,
    onContinuousModeChange: ((Boolean) -> Unit)?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("voice_commands_guide_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.voice_cmd_guide_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.voice_cmd_guide_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (onContinuousModeChange != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.voice_cmd_continuous_label),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.voice_cmd_continuous_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = continuousMode,
                                onCheckedChange = onContinuousModeChange,
                                modifier = Modifier.testTag("switch_voice_continuous_mode")
                            )
                        }
                    }
                }

                VoiceCommandGroupCard(
                    title = stringResource(R.string.voice_cmd_group_navigation),
                    examples = stringResource(R.string.voice_cmd_examples_navigation)
                )
                VoiceCommandGroupCard(
                    title = stringResource(R.string.voice_cmd_group_timers),
                    examples = stringResource(R.string.voice_cmd_examples_timers)
                )
                VoiceCommandGroupCard(
                    title = stringResource(R.string.voice_cmd_group_tools),
                    examples = stringResource(R.string.voice_cmd_examples_tools)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_close_voice_guide")
            ) {
                Text(
                    text = stringResource(R.string.voice_cmd_close_guide),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun VoiceCommandGroupCard(
    title: String,
    examples: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = examples,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatSpeedLabel(rate: Float): String {
    return when {
        abs(rate - 0.85f) < 0.05f -> "0.85"
        abs(rate - 1.2f) < 0.05f -> "1.2"
        else -> "1.0"
    }
}

fun nextCookSpeechRate(currentRate: Float): Float {
    return when {
        currentRate < 0.95f -> 1.0f
        currentRate < 1.1f -> 1.2f
        else -> 0.85f
    }
}
