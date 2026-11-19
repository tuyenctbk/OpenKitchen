package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

data class CookTimerEntry(
    val key: String,
    val recipeId: String,
    val stepIndex: Int,
    val stepNumber: Int,
    val label: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false
) {
    val hasBeenCustomizedOrStarted: Boolean
        get() = isRunning || isFinished || remainingSeconds != totalSeconds
}

object CookTimerFormatter {
    const val MIN_TIMER_SECONDS = 10
    const val MAX_TIMER_SECONDS = 180 * 60 // 3 hours
    val QUICK_PRESETS_SECONDS = listOf(60, 180, 300, 600, 900, 1800)

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun stepTimerKey(recipeId: String, stepIndex: Int): String = "${recipeId}_$stepIndex"
}

/**
 * Coordinates countdown timers across all steps in a recipe so timers continue running
 * when the chef navigates between steps in Cook Mode.
 */
class CookTimerManager(
    private val scope: CoroutineScope
) {
    private val _timers = MutableStateFlow<Map<String, CookTimerEntry>>(emptyMap())
    val timers: StateFlow<Map<String, CookTimerEntry>> = _timers.asStateFlow()

    private val _finishedEvents = MutableSharedFlow<CookTimerEntry>(extraBufferCapacity = 8)
    val finishedEvents: SharedFlow<CookTimerEntry> = _finishedEvents.asSharedFlow()

    private var tickerJob: Job? = null

    fun ensureTimer(
        key: String,
        recipeId: String,
        stepIndex: Int,
        stepNumber: Int,
        label: String,
        defaultSeconds: Int
    ): CookTimerEntry {
        val normalizedDefault = defaultSeconds
            .coerceIn(CookTimerFormatter.MIN_TIMER_SECONDS, CookTimerFormatter.MAX_TIMER_SECONDS)
        val existing = _timers.value[key]
        if (existing != null) return existing
        return CookTimerEntry(
            key = key,
            recipeId = recipeId,
            stepIndex = stepIndex,
            stepNumber = stepNumber,
            label = label,
            totalSeconds = normalizedDefault,
            remainingSeconds = normalizedDefault
        )
    }

    fun setDuration(
        key: String,
        recipeId: String,
        stepIndex: Int,
        stepNumber: Int,
        label: String,
        durationSeconds: Int,
        autoStart: Boolean = false
    ) {
        val clamped = durationSeconds
            .coerceIn(CookTimerFormatter.MIN_TIMER_SECONDS, CookTimerFormatter.MAX_TIMER_SECONDS)
        _timers.update { current ->
            val updated = CookTimerEntry(
                key = key,
                recipeId = recipeId,
                stepIndex = stepIndex,
                stepNumber = stepNumber,
                label = label,
                totalSeconds = clamped,
                remainingSeconds = clamped,
                isRunning = autoStart,
                isFinished = false
            )
            current + (key to updated)
        }
        syncTickerState()
    }

    fun adjustSeconds(
        key: String,
        recipeId: String,
        stepIndex: Int,
        stepNumber: Int,
        label: String,
        defaultSeconds: Int,
        deltaSeconds: Int
    ) {
        _timers.update { current ->
            val base = current[key] ?: ensureTimer(
                key = key,
                recipeId = recipeId,
                stepIndex = stepIndex,
                stepNumber = stepNumber,
                label = label,
                defaultSeconds = defaultSeconds
            )
            val newRemaining = (base.remainingSeconds + deltaSeconds)
                .coerceIn(CookTimerFormatter.MIN_TIMER_SECONDS, CookTimerFormatter.MAX_TIMER_SECONDS)
            val newTotal = if (deltaSeconds > 0 || newRemaining > base.totalSeconds) {
                (base.totalSeconds + deltaSeconds)
                    .coerceAtLeast(newRemaining)
                    .coerceAtMost(CookTimerFormatter.MAX_TIMER_SECONDS)
            } else {
                // Keep total at least equal to remaining, or reduce when idle & adjusted below total
                if (!base.isRunning && !base.isFinished && base.remainingSeconds == base.totalSeconds) {
                    newRemaining
                } else {
                    base.totalSeconds.coerceAtLeast(newRemaining)
                }
            }
            val updated = base.copy(
                label = label,
                totalSeconds = newTotal,
                remainingSeconds = newRemaining,
                isFinished = false
            )
            current + (key to updated)
        }
        syncTickerState()
    }

    fun toggleStartPause(
        key: String,
        recipeId: String,
        stepIndex: Int,
        stepNumber: Int,
        label: String,
        defaultSeconds: Int
    ) {
        _timers.update { current ->
            val base = current[key] ?: ensureTimer(
                key = key,
                recipeId = recipeId,
                stepIndex = stepIndex,
                stepNumber = stepNumber,
                label = label,
                defaultSeconds = defaultSeconds
            )
            val updated = if (base.isFinished || base.remainingSeconds <= 0) {
                base.copy(
                    label = label,
                    remainingSeconds = base.totalSeconds.coerceAtLeast(CookTimerFormatter.MIN_TIMER_SECONDS),
                    isRunning = true,
                    isFinished = false
                )
            } else {
                base.copy(
                    label = label,
                    isRunning = !base.isRunning,
                    isFinished = false
                )
            }
            current + (key to updated)
        }
        syncTickerState()
    }

    fun reset(
        key: String,
        recipeId: String,
        stepIndex: Int,
        stepNumber: Int,
        label: String,
        defaultSeconds: Int
    ) {
        _timers.update { current ->
            val base = current[key] ?: ensureTimer(
                key = key,
                recipeId = recipeId,
                stepIndex = stepIndex,
                stepNumber = stepNumber,
                label = label,
                defaultSeconds = defaultSeconds
            )
            val updated = base.copy(
                label = label,
                remainingSeconds = base.totalSeconds,
                isRunning = false,
                isFinished = false
            )
            current + (key to updated)
        }
        syncTickerState()
    }

    fun dismiss(key: String) {
        _timers.update { current ->
            val base = current[key] ?: return@update current
            current + (key to base.copy(
                remainingSeconds = base.totalSeconds,
                isRunning = false,
                isFinished = false
            ))
        }
        syncTickerState()
    }

    fun clearForRecipe(recipeId: String) {
        _timers.update { current ->
            current.filterValues { it.recipeId != recipeId }
        }
        syncTickerState()
    }

    fun stopAll() {
        tickerJob?.cancel()
        tickerJob = null
        _timers.update { current ->
            current.mapValues { (_, entry) -> entry.copy(isRunning = false) }
        }
    }

    /**
     * Advances all active countdowns by one second. Exposed cleanly for deterministic JVM unit tests.
     */
    fun tickOnce() {
        val completed = mutableListOf<CookTimerEntry>()
        _timers.update { current ->
            var changed = false
            val next = current.mapValues { (_, entry) ->
                if (!entry.isRunning) {
                    entry
                } else {
                    changed = true
                    val nextRemaining = (entry.remainingSeconds - 1).coerceAtLeast(0)
                    if (nextRemaining == 0) {
                        val doneEntry = entry.copy(
                            remainingSeconds = 0,
                            isRunning = false,
                            isFinished = true
                        )
                        completed.add(doneEntry)
                        doneEntry
                    } else {
                        entry.copy(remainingSeconds = nextRemaining)
                    }
                }
            }
            if (changed) next else current
        }
        completed.forEach { _finishedEvents.tryEmit(it) }
        syncTickerState()
    }

    private fun syncTickerState() {
        val hasRunning = _timers.value.values.any { it.isRunning }
        if (hasRunning && (tickerJob == null || tickerJob?.isActive != true)) {
            tickerJob = scope.launch {
                while (isActive && _timers.value.values.any { it.isRunning }) {
                    delay(1000L)
                    tickOnce()
                }
                tickerJob = null
            }
        } else if (!hasRunning) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }
}

@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
fun triggerCookTimerAlert(context: Context) {
    // 1. Haptic vibration pattern
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            val vibrator = vibratorManager?.defaultVibrator
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 220, 110, 220, 110, 320), -1))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(400)
        }
    } catch (_: Exception) {
    }

    // 2. Audible kitchen chime using default notification sound (safe fallback to ToneGenerator)
    try {
        val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val ringtone = if (alertUri != null) RingtoneManager.getRingtone(context, alertUri) else null
        if (ringtone != null) {
            ringtone.play()
        } else {
            val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 80)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
        }
    } catch (_: Exception) {
    }
}
