package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.VoiceSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.voiceDataStore by preferencesDataStore(name = "miria_voice")

class VoicePreferences(context: Context) {
    private val store = context.applicationContext.voiceDataStore
    private val key = stringPreferencesKey("voice_settings_json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settingsFlow: Flow<VoiceSettings> = store.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString<VoiceSettings>(raw) }.getOrNull()
        } ?: VoiceSettings()
    }

    suspend fun currentSettings(): VoiceSettings = settingsFlow.first()

    suspend fun update(transform: (VoiceSettings) -> VoiceSettings): VoiceSettings {
        var result = VoiceSettings()
        store.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<VoiceSettings>(raw) }.getOrNull()
            } ?: VoiceSettings()
            result = transform(current)
            prefs[key] = json.encodeToString(result)
        }
        return result
    }
}
