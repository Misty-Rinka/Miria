package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.proactiveDataStore by preferencesDataStore(name = "miria_proactive")

class ProactivePreferences(context: Context) {
    private val store = context.applicationContext.proactiveDataStore
    private val settingsKey = stringPreferencesKey("settings_json")
    private val lastQotdAnsweredDayKey = longPreferencesKey("last_qotd_answered_epoch_day")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settingsFlow: Flow<ProactiveSettings> = store.data.map { prefs ->
        prefs[settingsKey]?.let { raw ->
            runCatching { json.decodeFromString<ProactiveSettings>(raw) }.getOrNull()
        } ?: ProactiveSettings()
    }

    val lastQotdAnsweredDayFlow: Flow<Long?> = store.data.map { prefs ->
        prefs[lastQotdAnsweredDayKey]
    }

    suspend fun currentSettings(): ProactiveSettings = settingsFlow.first()

    suspend fun lastQotdAnsweredEpochDay(): Long? = lastQotdAnsweredDayFlow.first()

    suspend fun markQotdAnswered(epochDay: Long) {
        store.edit { it[lastQotdAnsweredDayKey] = epochDay }
    }

    suspend fun save(settings: ProactiveSettings) {
        store.edit { it[settingsKey] = json.encodeToString(settings) }
    }

    suspend fun update(transform: (ProactiveSettings) -> ProactiveSettings): ProactiveSettings {
        var updated = ProactiveSettings()
        store.edit { prefs ->
            val current = prefs[settingsKey]?.let { raw ->
                runCatching { json.decodeFromString<ProactiveSettings>(raw) }.getOrNull()
            } ?: ProactiveSettings()
            updated = transform(current)
            prefs[settingsKey] = json.encodeToString(updated)
        }
        return updated
    }

    suspend fun recordIgnored(type: ProactiveType): ProactiveSettings = update { cur ->
        ProactivePolicy.applyIgnoredFeedback(cur, type)
    }

    suspend fun recordEngaged(type: ProactiveType? = null): ProactiveSettings = update { cur ->
        ProactivePolicy.applyEngagedFeedback(cur, type)
    }

    suspend fun throttleType(type: ProactiveType): ProactiveSettings = update { cur ->
        cur.copy(throttledTypes = cur.throttledTypes + type)
    }

    suspend fun restoreTypeFrequency(type: ProactiveType): ProactiveSettings = update { cur ->
        cur.copy(
            throttledTypes = cur.throttledTypes - type,
            ignoredStreaks = cur.ignoredStreaks - type,
            checkinSuppressedUntilInteraction = if (type == ProactiveType.INACTIVITY_CHECKIN) false else cur.checkinSuppressedUntilInteraction
        )
    }
}
