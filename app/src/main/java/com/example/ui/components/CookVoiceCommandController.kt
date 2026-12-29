package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Structured cooking commands recognized from spoken voice input in Cook Mode.
 */
sealed interface CookVoiceCommand {
    data object NextStep : CookVoiceCommand
    data object PreviousStep : CookVoiceCommand
    data object RepeatStep : CookVoiceCommand
    data class JumpToStep(val stepNumber: Int) : CookVoiceCommand
    data object StartTimer : CookVoiceCommand
    data object PauseTimer : CookVoiceCommand
    data object ResetTimer : CookVoiceCommand
    data class AdjustTimer(val deltaSeconds: Int) : CookVoiceCommand
    data class SetTimer(val durationSeconds: Int) : CookVoiceCommand
    data object ShowIngredients : CookVoiceCommand
    data object HideIngredients : CookVoiceCommand
    data object OpenChefAssistant : CookVoiceCommand
    data object CompleteDish : CookVoiceCommand
    data object StopListening : CookVoiceCommand
}

enum class VoiceErrorReason {
    NONE,
    NO_MATCH,
    PERMISSION_DENIED,
    UNAVAILABLE,
    AUDIO_OR_NETWORK
}

/**
 * Pure-Kotlin voice command parser supporting natural kitchen phrasing for hands-free navigation,
 * step jumping, timer control, and ingredients review.
 */
object CookVoiceCommandParser {

    private val numberWords: Map<String, Int> = mapOf(
        "zero" to 0,
        "one" to 1,
        "two" to 2,
        "three" to 3,
        "four" to 4,
        "five" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "eleven" to 11,
        "twelve" to 12,
        "thirteen" to 13,
        "fourteen" to 14,
        "fifteen" to 15,
        "sixteen" to 16,
        "seventeen" to 17,
        "eighteen" to 18,
        "nineteen" to 19,
        "twenty" to 20,
        "twenty five" to 25,
        "thirty" to 30,
        "forty" to 40,
        "forty five" to 45,
        "fifty" to 50,
        "sixty" to 60,
        "ninety" to 90
    )

    private val stepNumberRegex = Regex("""\b(?:go to |jump to |open )?step\s+(\d+)\b""")
    private val setTimerRegex = Regex(
        """\b(?:set|start|create|make|put)?\s*(?:a\s+)?timer(?:\s+for)?\s+(\d+)\s*(hours?|hrs?|hr|minutes?|mins?|min|seconds?|secs?|sec)\b"""
    )
    private val adjustAddRegex = Regex(
        """\b(?:add|plus|give|more)\s+(\d+)\s*(hours?|hrs?|hr|minutes?|mins?|min|seconds?|secs?|sec)\b"""
    )
    private val adjustSubRegex = Regex(
        """\b(?:subtract|minus|remove|less|take off)\s+(\d+)\s*(hours?|hrs?|hr|minutes?|mins?|min|seconds?|secs?|sec)\b"""
    )

    fun parseBest(candidates: List<String>): Pair<String, CookVoiceCommand>? {
        for (candidate in candidates) {
            val trimmed = candidate.trim()
            if (trimmed.isBlank()) continue
            val parsed = parse(trimmed)
            if (parsed != null) {
                return trimmed to parsed
            }
        }
        return null
    }

    fun parse(rawTranscript: String): CookVoiceCommand? {
        val cleaned = normalizeTranscript(rawTranscript)
        if (cleaned.isBlank()) return null

        // 1. Explicit stop listening
        if (containsAnyPhrase(
                cleaned,
                "stop listening",
                "mute mic",
                "mute microphone",
                "turn off voice",
                "voice off",
                "disable voice",
                "mic off",
                "cancel voice"
            )
        ) {
            return CookVoiceCommand.StopListening
        }

        // 2. Explicit timer duration: "set timer for 5 minutes", "timer 30 seconds"
        setTimerRegex.find(cleaned)?.let { match ->
            val value = match.groupValues[1].toIntOrNull() ?: return@let
            val seconds = toSeconds(value, match.groupValues[2])
            if (seconds in 1..(12 * 3600)) {
                return CookVoiceCommand.SetTimer(seconds)
            }
        }
        if (cleaned.contains("timer") && cleaned.contains("half a minute")) {
            return CookVoiceCommand.SetTimer(30)
        }

        // 3. Timer adjustments: "add 2 minutes", "minus 30 seconds"
        adjustAddRegex.find(cleaned)?.let { match ->
            val value = match.groupValues[1].toIntOrNull() ?: return@let
            val seconds = toSeconds(value, match.groupValues[2])
            if (seconds in 1..(4 * 3600)) {
                return CookVoiceCommand.AdjustTimer(seconds)
            }
        }
        adjustSubRegex.find(cleaned)?.let { match ->
            val value = match.groupValues[1].toIntOrNull() ?: return@let
            val seconds = toSeconds(value, match.groupValues[2])
            if (seconds in 1..(4 * 3600)) {
                return CookVoiceCommand.AdjustTimer(-seconds)
            }
        }
        if (cleaned.contains("add") && cleaned.contains("half a minute")) {
            return CookVoiceCommand.AdjustTimer(30)
        }

        // 4. Timer state commands
        if (containsAnyPhrase(cleaned, "reset timer", "restart timer", "clear timer")) {
            return CookVoiceCommand.ResetTimer
        }
        if (containsAnyPhrase(cleaned, "pause timer", "stop timer", "hold timer", "pause the timer", "stop the timer")) {
            return CookVoiceCommand.PauseTimer
        }
        if (containsAnyPhrase(
                cleaned,
                "start timer",
                "resume timer",
                "begin timer",
                "run timer",
                "continue timer",
                "start the timer",
                "resume the timer"
            )
        ) {
            return CookVoiceCommand.StartTimer
        }

        // 5. Jump to specific step number: "step 3", "go to step 2"
        stepNumberRegex.find(cleaned)?.let { match ->
            val stepNum = match.groupValues[1].toIntOrNull()
            if (stepNum != null && stepNum > 0) {
                return CookVoiceCommand.JumpToStep(stepNum)
            }
        }

        // 6. Ingredients drawer
        if (containsAnyPhrase(cleaned, "close ingredients", "hide ingredients", "dismiss ingredients", "back to step")) {
            return CookVoiceCommand.HideIngredients
        }
        if (containsAnyPhrase(cleaned, "ingredients", "ingredient list", "what do i need", "show ingredients", "open ingredients")) {
            return CookVoiceCommand.ShowIngredients
        }

        // 7. Sous-Chef assistant
        if (containsAnyPhrase(cleaned, "ask chef", "sous chef", "chef help", "open chef")) {
            return CookVoiceCommand.OpenChefAssistant
        }

        // 8. Complete dish
        if (containsAnyPhrase(cleaned, "complete dish", "finish cooking", "done cooking", "i am done", "im done")) {
            return CookVoiceCommand.CompleteDish
        }

        // 9. Step navigation & repeat
        if (containsAnyPhrase(
                cleaned,
                "previous",
                "prev",
                "go back",
                "step back",
                "last step",
                "prior step",
                "back"
            )
        ) {
            return CookVoiceCommand.PreviousStep
        }

        if (containsAnyPhrase(
                cleaned,
                "repeat",
                "read again",
                "read step",
                "read aloud",
                "say again",
                "say that again",
                "speak step"
            )
        ) {
            return CookVoiceCommand.RepeatStep
        }

        if (containsAnyPhrase(
                cleaned,
                "next",
                "continue",
                "forward",
                "proceed",
                "skip step",
                "go forward"
            )
        ) {
            return CookVoiceCommand.NextStep
        }

        return null
    }

    private fun normalizeTranscript(raw: String): String {
        var text = raw.lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (text.isBlank()) return ""

        // Convert common indefinite articles before time units: "a minute" -> "1 minute"
        text = text
            .replace(Regex("""\b(?:a|an)\s+(minute|min|second|sec|hour|hr)\b"""), "1 $1")
            .replace("twenty five", "25")
            .replace("forty five", "45")

        val tokens = text.split(" ")
        val converted = tokens.mapIndexed { index, token ->
            val next = tokens.getOrNull(index + 1)
            val prev = tokens.getOrNull(index - 1)
            val isNumericContext =
                prev == "step" ||
                    prev == "add" ||
                    prev == "plus" ||
                    prev == "minus" ||
                    prev == "subtract" ||
                    prev == "for" ||
                    prev == "timer" ||
                    next in setOf("minute", "minutes", "min", "mins", "second", "seconds", "sec", "secs", "hour", "hours", "hr", "hrs")
            if (isNumericContext) {
                numberWords[token]?.toString() ?: token
            } else if (token != "to" && token != "for" && token != "too") {
                numberWords[token]?.toString() ?: token
            } else {
                token
            }
        }
        return converted.joinToString(" ")
    }

    private fun toSeconds(value: Int, unit: String): Int {
        return when {
            unit.startsWith("h") -> value * 3600
            unit.startsWith("m") -> value * 60
            else -> value
        }
    }

    private fun containsAnyPhrase(normalized: String, vararg phrases: String): Boolean {
        return phrases.any { phrase ->
            Regex("""\b${Regex.escape(phrase)}\b""").containsMatchIn(normalized)
        }
    }
}

/**
 * Abstraction over Android [SpeechRecognizer] so Cook Mode hands-free voice commands can be
 * driven reliably on real devices and verified deterministically in JVM/Robolectric tests.
 */
interface CookVoiceCommandController {
    val isAvailable: Boolean
    val isListening: Boolean
    val lastHeardTranscript: String?
    val lastMatchedCommand: CookVoiceCommand?
    val lastError: VoiceErrorReason
    var continuousMode: Boolean

    fun startListening()
    fun stopListening()
    fun setPausedForTts(paused: Boolean)
    fun setCommandListener(listener: (CookVoiceCommand) -> Unit)
    fun clearFeedback()
    fun release()
}

@Stable
class AndroidCookVoiceCommandController(
    context: Context,
    initialContinuousMode: Boolean = true,
    onCommandRecognized: (CookVoiceCommand) -> Unit = {}
) : CookVoiceCommandController {

    private var commandListener: (CookVoiceCommand) -> Unit = onCommandRecognized
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    override var isAvailable by mutableStateOf(checkAvailability(appContext))
        private set

    override var isListening by mutableStateOf(false)
        private set

    override var lastHeardTranscript by mutableStateOf<String?>(null)
        private set

    override var lastMatchedCommand by mutableStateOf<CookVoiceCommand?>(null)
        private set

    override var lastError by mutableStateOf(VoiceErrorReason.NONE)
        private set

    override var continuousMode by mutableStateOf(initialContinuousMode)

    private var speechRecognizer: SpeechRecognizer? = null
    private var shouldBeActive = false
    private var pausedForTts = false
    private var isReleased = false

    private val restartRunnable = Runnable {
        if (!isReleased && shouldBeActive && !pausedForTts && !isListening) {
            beginListeningSessionOnMain()
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            isListening = true
            lastError = VoiceErrorReason.NONE
        }

        override fun onBeginningOfSpeech() {
            isListening = true
        }

        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            isListening = false
        }

        override fun onError(error: Int) {
            isListening = false
            if (isReleased) return

            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    shouldBeActive = false
                    lastError = VoiceErrorReason.PERMISSION_DENIED
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    if (shouldBeActive && continuousMode && !pausedForTts) {
                        scheduleRestart(450L)
                    } else if (!continuousMode) {
                        shouldBeActive = false
                        lastError = VoiceErrorReason.NO_MATCH
                    }
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    runCatching { speechRecognizer?.cancel() }
                    if (shouldBeActive && !pausedForTts) {
                        scheduleRestart(650L)
                    }
                }
                SpeechRecognizer.ERROR_CLIENT -> {
                    // Expected when cancelling for TTS or stopping manually
                }
                else -> {
                    lastError = VoiceErrorReason.AUDIO_OR_NETWORK
                    if (shouldBeActive && continuousMode && !pausedForTts) {
                        scheduleRestart(1200L)
                    } else {
                        shouldBeActive = false
                    }
                }
            }
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            if (isReleased) return

            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val best = CookVoiceCommandParser.parseBest(matches)
            if (best != null) {
                val (matchedText, command) = best
                lastHeardTranscript = matchedText
                lastMatchedCommand = command
                lastError = VoiceErrorReason.NONE
                if (command == CookVoiceCommand.StopListening) {
                    shouldBeActive = false
                }
                commandListener(command)
            } else if (matches.isNotEmpty()) {
                lastHeardTranscript = matches.first()
                lastMatchedCommand = null
                lastError = VoiceErrorReason.NO_MATCH
            }

            if (shouldBeActive && continuousMode && !pausedForTts) {
                scheduleRestart(650L)
            } else if (!continuousMode) {
                shouldBeActive = false
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
            if (!partial.isNullOrBlank()) {
                lastHeardTranscript = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    override fun startListening() {
        if (isReleased) return
        if (!isAvailable) {
            isAvailable = checkAvailability(appContext)
            if (!isAvailable) {
                lastError = VoiceErrorReason.UNAVAILABLE
                return
            }
        }
        shouldBeActive = true
        lastError = VoiceErrorReason.NONE
        if (!pausedForTts) {
            runOnMain { beginListeningSessionOnMain() }
        }
    }

    override fun stopListening() {
        shouldBeActive = false
        mainHandler.removeCallbacks(restartRunnable)
        runOnMain {
            isListening = false
            runCatching { speechRecognizer?.cancel() }
        }
    }

    override fun setPausedForTts(paused: Boolean) {
        if (pausedForTts == paused) return
        pausedForTts = paused
        mainHandler.removeCallbacks(restartRunnable)
        if (paused) {
            runOnMain {
                isListening = false
                runCatching { speechRecognizer?.cancel() }
            }
        } else if (shouldBeActive && !isReleased) {
            scheduleRestart(350L)
        }
    }

    override fun setCommandListener(listener: (CookVoiceCommand) -> Unit) {
        commandListener = listener
    }

    override fun clearFeedback() {
        lastHeardTranscript = null
        lastMatchedCommand = null
        lastError = VoiceErrorReason.NONE
    }

    override fun release() {
        if (isReleased) return
        isReleased = true
        shouldBeActive = false
        mainHandler.removeCallbacks(restartRunnable)
        runOnMain {
            isListening = false
            runCatching {
                speechRecognizer?.setRecognitionListener(null)
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun beginListeningSessionOnMain() {
        if (isReleased || !shouldBeActive || pausedForTts) return
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(recognitionListener)
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            speechRecognizer?.startListening(intent)
            isListening = true
        } catch (_: Throwable) {
            isListening = false
            shouldBeActive = false
            isAvailable = false
            lastError = VoiceErrorReason.UNAVAILABLE
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        private fun checkAvailability(context: Context): Boolean {
            return runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        }
    }
}

@Composable
fun rememberCookVoiceCommandController(
    continuousMode: Boolean,
    onCommandRecognized: (CookVoiceCommand) -> Unit,
    customController: CookVoiceCommandController? = null
): CookVoiceCommandController {
    val context = LocalContext.current
    val currentOnCommand by rememberUpdatedState(onCommandRecognized)

    val controller = remember(customController) {
        customController ?: AndroidCookVoiceCommandController(
            context = context,
            initialContinuousMode = continuousMode,
            onCommandRecognized = { cmd -> currentOnCommand(cmd) }
        )
    }

    DisposableEffect(controller) {
        controller.setCommandListener { cmd -> currentOnCommand(cmd) }
        onDispose { }
    }

    DisposableEffect(controller, continuousMode) {
        controller.continuousMode = continuousMode
        onDispose { }
    }

    DisposableEffect(controller) {
        onDispose {
            if (customController == null) {
                controller.release()
            } else {
                controller.stopListening()
            }
        }
    }

    return controller
}
