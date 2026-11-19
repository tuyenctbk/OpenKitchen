package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MeasurementSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.unitPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "openkitchen_unit_preferences"
)

class UnitPreferencesRepository(private val context: Context) {

    private object Keys {
        val MEASUREMENT_SYSTEM = stringPreferencesKey("measurement_system")
        val TTS_AUTO_READ = booleanPreferencesKey("tts_auto_read")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val GEMINI_BYOK_API_KEY = stringPreferencesKey("gemini_byok_api_key")
        val CHEF_AI_BYOK_ENABLED = booleanPreferencesKey("chef_ai_byok_enabled")
        val GEMINI_BYOK_MODEL = stringPreferencesKey("gemini_byok_model")
    }

    val measurementSystemFlow: Flow<MeasurementSystem> = context.unitPreferencesDataStore.data
        .map { prefs ->
            when (prefs[Keys.MEASUREMENT_SYSTEM]) {
                MeasurementSystem.METRIC.name -> MeasurementSystem.METRIC
                MeasurementSystem.IMPERIAL.name -> MeasurementSystem.IMPERIAL
                else -> MeasurementSystem.defaultForLocale()
            }
        }

    val ttsAutoReadFlow: Flow<Boolean> = context.unitPreferencesDataStore.data
        .map { prefs -> prefs[Keys.TTS_AUTO_READ] ?: false }

    val ttsSpeechRateFlow: Flow<Float> = context.unitPreferencesDataStore.data
        .map { prefs -> (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.75f, 1.5f) }

    val geminiApiKeyFlow: Flow<String> = context.unitPreferencesDataStore.data
        .map { prefs -> prefs[Keys.GEMINI_BYOK_API_KEY]?.trim().orEmpty() }

    val chefAiByokEnabledFlow: Flow<Boolean> = context.unitPreferencesDataStore.data
        .map { prefs -> prefs[Keys.CHEF_AI_BYOK_ENABLED] ?: true }

    val geminiModelFlow: Flow<String> = context.unitPreferencesDataStore.data
        .map { prefs ->
            prefs[Keys.GEMINI_BYOK_MODEL]?.takeIf { it.isNotBlank() } ?: DEFAULT_GEMINI_MODEL
        }

    suspend fun setMeasurementSystem(system: MeasurementSystem) {
        context.unitPreferencesDataStore.edit { prefs ->
            prefs[Keys.MEASUREMENT_SYSTEM] = system.name
        }
    }

    suspend fun setTtsAutoRead(enabled: Boolean) {
        context.unitPreferencesDataStore.edit { prefs ->
            prefs[Keys.TTS_AUTO_READ] = enabled
        }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.unitPreferencesDataStore.edit { prefs ->
            prefs[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.75f, 1.5f)
        }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        context.unitPreferencesDataStore.edit { prefs ->
            if (cleaned.isEmpty()) {
                prefs.remove(Keys.GEMINI_BYOK_API_KEY)
            } else {
                prefs[Keys.GEMINI_BYOK_API_KEY] = cleaned
                prefs[Keys.CHEF_AI_BYOK_ENABLED] = true
            }
        }
    }

    suspend fun setChefAiByokEnabled(enabled: Boolean) {
        context.unitPreferencesDataStore.edit { prefs ->
            prefs[Keys.CHEF_AI_BYOK_ENABLED] = enabled
        }
    }

    suspend fun setGeminiModel(model: String) {
        val cleaned = model.trim().ifBlank { DEFAULT_GEMINI_MODEL }
        context.unitPreferencesDataStore.edit { prefs ->
            prefs[Keys.GEMINI_BYOK_MODEL] = cleaned
        }
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val LITE_GEMINI_MODEL = "gemini-2.5-flash-lite"
    }
}
