package io.github.mistyrinka.miria.data

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.languageDataStore by preferencesDataStore(name = "miria_language_prefs")

enum class MiriaLanguageOption(
    val languageTag: String,
    val nativeLabel: String,
    val englishHint: String
) {
    FOLLOW_SYSTEM("", "Follow system", "System default"),
    ENGLISH("en", "English", "English"),
    TRADITIONAL_CHINESE("zh-TW", "繁體中文", "Traditional Chinese"),
    SIMPLIFIED_CHINESE("zh-CN", "简体中文", "Simplified Chinese"),
    KOREAN("ko", "한국어", "Korean");

    companion object {
        fun fromTag(tag: String?): MiriaLanguageOption {
            if (tag.isNullOrBlank()) return FOLLOW_SYSTEM
            val norm = tag.replace('_', '-').lowercase(Locale.ROOT)
            return when {
                norm.startsWith("zh-tw") || norm.startsWith("zh-hant") || norm.startsWith("zh-hk") ->
                    TRADITIONAL_CHINESE
                norm.startsWith("zh-cn") || norm.startsWith("zh-hans") || norm == "zh" ->
                    SIMPLIFIED_CHINESE
                norm.startsWith("ko") -> KOREAN
                norm.startsWith("en") -> ENGLISH
                else -> FOLLOW_SYSTEM
            }
        }
    }
}

class MiriaLanguagePreferences(private val context: Context) {
    private val keyLanguageTag = stringPreferencesKey("language_tag")

    val languageOptionFlow: Flow<MiriaLanguageOption> =
        context.languageDataStore.data.map { prefs ->
            MiriaLanguageOption.fromTag(prefs[keyLanguageTag])
        }

    suspend fun setLanguageOption(option: MiriaLanguageOption) {
        context.languageDataStore.edit { prefs ->
            prefs[keyLanguageTag] = option.languageTag
        }
        applyAppLocale(option)
    }

    companion object {
        fun applyAppLocale(option: MiriaLanguageOption) {
            val locales = if (option.languageTag.isEmpty()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(option.languageTag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }

        fun currentAppLocaleOption(): MiriaLanguageOption {
            val locales = AppCompatDelegate.getApplicationLocales()
            return if (locales.isEmpty) {
                MiriaLanguageOption.FOLLOW_SYSTEM
            } else {
                MiriaLanguageOption.fromTag(locales.toLanguageTags())
            }
        }

        fun createLocalizedContext(baseContext: Context, option: MiriaLanguageOption): Context {
            if (option == MiriaLanguageOption.FOLLOW_SYSTEM) return baseContext
            val locale = Locale.forLanguageTag(option.languageTag)
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            return try { baseContext.createConfigurationContext(config) ?: baseContext } catch (_: Throwable) { baseContext }
        }
    }
}
