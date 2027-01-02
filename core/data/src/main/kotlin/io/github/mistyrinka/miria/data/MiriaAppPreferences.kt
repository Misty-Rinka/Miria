package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ProviderConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.miriaAppDataStore by preferencesDataStore(name = "miria_app_prefs")

enum class ThemeMode {
    FOLLOW_SYSTEM, LIGHT, DARK;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        FOLLOW_SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun parse(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: FOLLOW_SYSTEM
    }
}

/** Synchronous mirror used to choose the correct theme before the first frame. */
class StartupThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("miria_startup_theme", Context.MODE_PRIVATE)

    fun hasValue(): Boolean = prefs.contains(KEY)

    fun read(): ThemeMode = ThemeMode.parse(prefs.getString(KEY, null))

    fun write(mode: ThemeMode, synchronous: Boolean = false) {
        if (hasValue() && prefs.getString(KEY, null) == mode.name) return
        val editor = prefs.edit().putString(KEY, mode.name)
        if (synchronous) editor.commit() else editor.apply()
    }

    companion object {
        private const val KEY = "theme_mode"
    }
}

data class MiriaAppSettings(
    val providers: List<ProviderConfig> = emptyList(),
    val defaultProviderId: String? = null,
    val demoModeEnabled: Boolean = true,
    val memoryStorageMode: MemoryStorageMode = MemoryStorageMode.ON_DEVICE,
    val autoMemoryExtraction: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    val customSystemPrompt: String = "",
    val tokenSaverEnabled: Boolean = false,
    val tokenSaverRecentTurns: Int = 6,
    val tokenSaverSummaryProviderId: String? = null,
    val tokenSaverSummaryModel: String? = null,
    val tokenSaverConversationOverrides: Map<String, Boolean> = emptyMap(),
    val acceptedPrivacyPolicyVersion: Int = 0,
    val acceptedPrivacyPolicyAtMs: Long = 0L,
    val acceptedStoreDisclaimerVersion: Int = 0,
    val acceptedStoreDisclaimerAtMs: Long = 0L
) {
    val activeProvider: ProviderConfig?
        get() = providers.firstOrNull { it.id == defaultProviderId } ?: providers.firstOrNull()

    fun isTokenSaverActiveFor(conversationId: String?): Boolean {
        if (conversationId != null && tokenSaverConversationOverrides.containsKey(conversationId)) {
            return tokenSaverConversationOverrides[conversationId] == true
        }
        return tokenSaverEnabled
    }
}

class MiriaAppPreferences(private val context: Context) {
    val startupTheme = StartupThemePreferences(context)

    val activeConversationStore: ActiveConversationStore =
        DataStoreActiveConversationStore(context.miriaAppDataStore)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val keyProviders = stringPreferencesKey("providers_json")
    private val keyDefaultProviderId = stringPreferencesKey("default_provider_id")
    private val keyDemoMode = booleanPreferencesKey("demo_mode_enabled")
    private val keyMemoryMode = stringPreferencesKey("memory_storage_mode")
    private val keyAutoMemory = booleanPreferencesKey("auto_memory_extraction")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_completed")
    private val keyThemeMode = stringPreferencesKey("theme_mode")
    private val keyCustomSystemPrompt = stringPreferencesKey("custom_system_prompt")
    private val keyTokenSaverEnabled = booleanPreferencesKey("token_saver_enabled")
    private val keyTokenSaverRecentTurns = intPreferencesKey("token_saver_recent_turns")
    private val keyTokenSaverSummaryProviderId = stringPreferencesKey("token_saver_summary_provider_id")
    private val keyTokenSaverSummaryModel = stringPreferencesKey("token_saver_summary_model")
    private val keyTokenSaverConvOverrides = stringPreferencesKey("token_saver_conv_overrides_json")
    private val keyPrivacyPolicyVersion = intPreferencesKey("accepted_privacy_policy_version")
    private val keyPrivacyPolicyAtMs = longPreferencesKey("accepted_privacy_policy_at_ms")
    private val keyStoreDisclaimerVersion = intPreferencesKey("accepted_store_disclaimer_version")
    private val keyStoreDisclaimerAtMs = longPreferencesKey("accepted_store_disclaimer_at_ms")

    val settingsFlow: Flow<MiriaAppSettings> = context.miriaAppDataStore.data.map { prefs ->
        val providers = prefs[keyProviders]?.let { raw ->
            try {
                json.decodeFromString<List<ProviderConfig>>(raw)
            } catch (_: Exception) {
                emptyList()
            }
        } ?: emptyList()

        val memMode = prefs[keyMemoryMode]?.let { m ->
            MemoryStorageMode.entries.firstOrNull { it.name == m }
        } ?: MemoryStorageMode.ON_DEVICE

        val convOverrides = prefs[keyTokenSaverConvOverrides]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, Boolean>>(raw) }.getOrDefault(emptyMap())
        } ?: emptyMap()

        MiriaAppSettings(
            providers = providers,
            defaultProviderId = prefs[keyDefaultProviderId],
            demoModeEnabled = prefs[keyDemoMode] ?: providers.isEmpty(),
            memoryStorageMode = memMode,
            autoMemoryExtraction = prefs[keyAutoMemory] ?: true,
            onboardingCompleted = prefs[keyOnboardingDone] ?: false,
            themeMode = ThemeMode.parse(prefs[keyThemeMode]),
            customSystemPrompt = prefs[keyCustomSystemPrompt].orEmpty(),
            tokenSaverEnabled = prefs[keyTokenSaverEnabled] ?: false,
            tokenSaverRecentTurns = (prefs[keyTokenSaverRecentTurns] ?: 6).coerceIn(2, 12),
            tokenSaverSummaryProviderId = prefs[keyTokenSaverSummaryProviderId]?.takeIf { it.isNotBlank() },
            tokenSaverSummaryModel = prefs[keyTokenSaverSummaryModel]?.takeIf { it.isNotBlank() },
            tokenSaverConversationOverrides = convOverrides,
            acceptedPrivacyPolicyVersion = prefs[keyPrivacyPolicyVersion] ?: 0,
            acceptedPrivacyPolicyAtMs = prefs[keyPrivacyPolicyAtMs] ?: 0L,
            acceptedStoreDisclaimerVersion = prefs[keyStoreDisclaimerVersion] ?: 0,
            acceptedStoreDisclaimerAtMs = prefs[keyStoreDisclaimerAtMs] ?: 0L
        )
    }

    suspend fun currentSettings(): MiriaAppSettings = settingsFlow.first()

    suspend fun upsertProvider(config: ProviderConfig, setAsDefault: Boolean = false) {
        context.miriaAppDataStore.edit { prefs ->
            val current = prefs[keyProviders]?.let {
                try { json.decodeFromString<List<ProviderConfig>>(it) } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            val updated = current.filterNot { it.id == config.id } + config
            prefs[keyProviders] = json.encodeToString(updated)
            if (setAsDefault || prefs[keyDefaultProviderId].isNullOrBlank()) {
                prefs[keyDefaultProviderId] = config.id
            }
            if (updated.isNotEmpty()) {
                prefs[keyDemoMode] = false
            }
        }
    }

    suspend fun deleteProvider(id: String) {
        context.miriaAppDataStore.edit { prefs ->
            val current = prefs[keyProviders]?.let {
                try { json.decodeFromString<List<ProviderConfig>>(it) } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            val updated = current.filterNot { it.id == id }
            prefs[keyProviders] = json.encodeToString(updated)
            if (prefs[keyDefaultProviderId] == id) {
                prefs[keyDefaultProviderId] = updated.firstOrNull()?.id ?: ""
            }
            if (prefs[keyTokenSaverSummaryProviderId] == id) {
                prefs.remove(keyTokenSaverSummaryProviderId)
                prefs.remove(keyTokenSaverSummaryModel)
            }
        }
    }

    suspend fun setDefaultProvider(id: String) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyDefaultProviderId] = id
            prefs[keyDemoMode] = false
        }
    }

    suspend fun selectProviderModel(providerId: String, model: String) {
        context.miriaAppDataStore.edit { prefs ->
            val current = prefs[keyProviders]?.let {
                try { json.decodeFromString<List<ProviderConfig>>(it) } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            val provider = current.firstOrNull { it.id == providerId }
            if (provider != null && model in io.github.mistyrinka.miria.core.model.providerModels(provider)) {
                val updated = current.map {
                    if (it.id == providerId) it.copy(
                        modelName = model,
                        enabledModels = io.github.mistyrinka.miria.core.model.providerModels(it)
                    ) else it
                }
                prefs[keyProviders] = json.encodeToString(updated)
                prefs[keyDefaultProviderId] = providerId
                prefs[keyDemoMode] = false
            }
        }
    }

    suspend fun setDemoModeEnabled(enabled: Boolean) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyDemoMode] = enabled
        }
    }

    suspend fun setMemoryStorageMode(mode: MemoryStorageMode) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyMemoryMode] = mode.name
        }
    }

    suspend fun setAutoMemoryExtraction(enabled: Boolean) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyAutoMemory] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyOnboardingDone] = completed
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyThemeMode] = mode.name
        }
    }

    suspend fun setCustomSystemPrompt(prompt: String) {
        context.miriaAppDataStore.edit { prefs ->
            if (prompt.isBlank()) prefs.remove(keyCustomSystemPrompt)
            else prefs[keyCustomSystemPrompt] = prompt.trim()
        }
    }

    suspend fun setTokenSaverEnabled(enabled: Boolean) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyTokenSaverEnabled] = enabled
        }
    }

    suspend fun setTokenSaverRecentTurns(turns: Int) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyTokenSaverRecentTurns] = turns.coerceIn(2, 12)
        }
    }

    suspend fun setTokenSaverSummaryModel(providerId: String?, model: String?) {
        context.miriaAppDataStore.edit { prefs ->
            if (providerId.isNullOrBlank() || model.isNullOrBlank()) {
                prefs.remove(keyTokenSaverSummaryProviderId)
                prefs.remove(keyTokenSaverSummaryModel)
            } else {
                prefs[keyTokenSaverSummaryProviderId] = providerId
                prefs[keyTokenSaverSummaryModel] = model
            }
        }
    }

    suspend fun setTokenSaverConversationOverride(conversationId: String, enabled: Boolean?) {
        context.miriaAppDataStore.edit { prefs ->
            val current = prefs[keyTokenSaverConvOverrides]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, Boolean>>(raw) }.getOrDefault(emptyMap())
            }?.toMutableMap() ?: mutableMapOf()
            if (enabled == null) current.remove(conversationId) else current[conversationId] = enabled
            prefs[keyTokenSaverConvOverrides] = json.encodeToString(current)
        }
    }

    suspend fun acceptPrivacyPolicy(
        version: Int = ConsentGate.CURRENT_PRIVACY_POLICY_VERSION,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyPrivacyPolicyVersion] = version
            prefs[keyPrivacyPolicyAtMs] = timestampMs
        }
    }

    suspend fun withdrawPrivacyConsent() {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyPrivacyPolicyVersion] = 0
            prefs.remove(keyPrivacyPolicyAtMs)
        }
    }

    suspend fun acceptStoreDisclaimer(
        version: Int = ConsentGate.CURRENT_STORE_DISCLAIMER_VERSION,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        context.miriaAppDataStore.edit { prefs ->
            prefs[keyStoreDisclaimerVersion] = version
            prefs[keyStoreDisclaimerAtMs] = timestampMs
        }
    }
}
