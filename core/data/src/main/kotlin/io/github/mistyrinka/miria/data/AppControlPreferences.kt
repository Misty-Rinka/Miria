package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.AppControlSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.appControlDataStore by preferencesDataStore(name = "miria_app_control")

class AppControlPreferences(context: Context) {
    private val store = context.applicationContext.appControlDataStore
    private val key = stringPreferencesKey("app_control_settings_json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settingsFlow: Flow<AppControlSettings> = store.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString<AppControlSettings>(raw) }.getOrNull()
        } ?: AppControlSettings()
    }

    suspend fun currentSettings(): AppControlSettings = settingsFlow.first()

    suspend fun update(transform: (AppControlSettings) -> AppControlSettings): AppControlSettings {
        var result = AppControlSettings()
        store.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<AppControlSettings>(raw) }.getOrNull()
            } ?: AppControlSettings()
            result = transform(current)
            prefs[key] = json.encodeToString(result)
        }
        return result
    }
}
