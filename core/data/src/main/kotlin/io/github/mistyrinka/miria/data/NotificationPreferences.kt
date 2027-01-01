package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.NotificationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.notificationDataStore by preferencesDataStore(name = "miria_notifications")

class NotificationPreferences(context: Context) {
    private val store = context.applicationContext.notificationDataStore
    private val key = stringPreferencesKey("notification_settings_json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settingsFlow: Flow<NotificationSettings> = store.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString<NotificationSettings>(raw) }.getOrNull()
        } ?: NotificationSettings()
    }

    suspend fun currentSettings(): NotificationSettings = settingsFlow.first()

    suspend fun update(transform: (NotificationSettings) -> NotificationSettings): NotificationSettings {
        var result = NotificationSettings()
        store.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<NotificationSettings>(raw) }.getOrNull()
            } ?: NotificationSettings()
            result = transform(current)
            prefs[key] = json.encodeToString(result)
        }
        return result
    }
}
