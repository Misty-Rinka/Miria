package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.miriaFontDataStore by preferencesDataStore(name = "miria_font_prefs")

/**
 * 5 static MiSans weight levels shifting the whole app type scale relative to the spec baseline,
 * plus Follow System respecting Android's Configuration.fontWeightAdjustment (API 31+).
 */
enum class MiriaFontWeightSetting(
    val key: String,
    val labelZh: String,
    val labelEn: String,
    val stepOffset: Int
) {
    FOLLOW_SYSTEM("follow_system", "跟隨系統", "Follow System", 0),
    LIGHT("light", "細", "Light", -2),
    REGULAR("regular", "標準", "Regular", -1),
    MEDIUM("medium", "適中", "Medium", 0),
    SEMIBOLD("semibold", "偏粗", "Semibold", 1),
    BOLD("bold", "粗體", "Bold", 2);

    companion object {
        val ManualLevels: List<MiriaFontWeightSetting> = listOf(LIGHT, REGULAR, MEDIUM, SEMIBOLD, BOLD)

        fun fromKey(key: String?): MiriaFontWeightSetting =
            entries.firstOrNull { it.key == key } ?: FOLLOW_SYSTEM
    }
}

class MiriaFontPreferences(private val context: Context) {
    private val weightKey = stringPreferencesKey("font_weight_setting")

    val fontWeightSettingFlow: Flow<MiriaFontWeightSetting> =
        context.miriaFontDataStore.data.map { prefs ->
            MiriaFontWeightSetting.fromKey(prefs[weightKey])
        }

    suspend fun setFontWeightSetting(setting: MiriaFontWeightSetting) {
        context.miriaFontDataStore.edit { prefs ->
            prefs[weightKey] = setting.key
        }
    }
}
