package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import java.util.UUID

/**
 * Abstraction over Android [TextToSpeech] so Cook Mode voice playback can be controlled
 * cleanly in production and verified deterministically in JVM/Robolectric tests.
 */
interface CookTtsController {
    val isReady: Boolean
    val isAvailable: Boolean
    val isSpeaking: Boolean
    val speechRate: Float

    fun speak(text: String)
    fun stop()
    fun updateSpeechRate(rate: Float)
    fun shutdown()
}

@Stable
class AndroidCookTtsController(
    context: Context,
    initialRate: Float = 1.0f
) : CookTtsController {

    override var isReady by mutableStateOf(false)
        private set

    override var isAvailable by mutableStateOf(true)
        private set

    override var isSpeaking by mutableStateOf(false)
        private set

    override var speechRate by mutableFloatStateOf(initialRate)
        private set

    private var tts: TextToSpeech? = null
    private var pendingText: String? = null
    private var isShutdown = false

    init {
        val appContext = context.applicationContext
        try {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(appContext) { status ->
                if (isShutdown) {
                    runCatching { engine?.shutdown() }
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    val activeEngine = engine ?: return@TextToSpeech
                    configureEngine(activeEngine)
                    isReady = true
                    isAvailable = true
                    val queued = pendingText
                    pendingText = null
                    if (!queued.isNullOrBlank()) {
                        speakInternal(activeEngine, queued)
                    }
                } else {
                    isReady = false
                    isAvailable = false
                    pendingText = null
                }
            }
            tts = engine
        } catch (_: Throwable) {
            isReady = false
            isAvailable = false
        }
    }

    private fun configureEngine(engine: TextToSpeech) {
        runCatching {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val deviceLocale = Locale.getDefault()
            val availability = engine.isLanguageAvailable(deviceLocale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = deviceLocale
            } else if (engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = Locale.US
            }
            engine.setSpeechRate(speechRate)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isSpeaking = true
                }

                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isSpeaking = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    isSpeaking = false
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    isSpeaking = false
                }
            })
        }
    }

    override fun speak(text: String) {
        if (isShutdown || !isAvailable || text.isBlank()) return
        val activeEngine = tts
        if (!isReady || activeEngine == null) {
            pendingText = text
            return
        }
        speakInternal(activeEngine, text)
    }

    private fun speakInternal(engine: TextToSpeech, text: String) {
        val utteranceId = "cook_step_${UUID.randomUUID()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = runCatching {
            engine.setSpeechRate(speechRate)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        isSpeaking = result == TextToSpeech.SUCCESS
    }

    override fun stop() {
        pendingText = null
        isSpeaking = false
        runCatching { tts?.stop() }
    }

    override fun updateSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.6f, 1.5f)
        if (isReady) {
            runCatching { tts?.setSpeechRate(speechRate) }
        }
    }

    override fun shutdown() {
        if (isShutdown) return
        isShutdown = true
        pendingText = null
        isSpeaking = false
        runCatching {
            tts?.setOnUtteranceProgressListener(null)
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}

@Composable
fun rememberCookTtsController(
    initialRate: Float = 1.0f,
    customController: CookTtsController? = null
): CookTtsController {
    val context = LocalContext.current
    val controller = remember(customController) {
        customController ?: AndroidCookTtsController(context, initialRate)
    }

    DisposableEffect(controller) {
        onDispose {
            if (customController == null) {
                controller.shutdown()
            } else {
                controller.stop()
            }
        }
    }

    return controller
}
