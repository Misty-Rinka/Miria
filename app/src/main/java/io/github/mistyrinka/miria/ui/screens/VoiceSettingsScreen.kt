package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.VoiceSettings
import io.github.mistyrinka.miria.core.model.VoiceSttEngine
import io.github.mistyrinka.miria.core.model.VoiceTtsEngine
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun VoiceSettingsScreen(
    settings: VoiceSettings,
    onUpdateSettings: ((VoiceSettings) -> VoiceSettings) -> Unit,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.voice_settings_title),
                fontFamily = font,
                fontSize = 20.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }
        Spacer(Modifier.height(16.dp))

        // On-device-only privacy + auto-read card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.voice_on_device_only_label),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.voice_on_device_only_desc),
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                Switch(
                    checked = settings.onDeviceOnlyPrivacy,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(onDeviceOnlyPrivacy = v) } }
                )
            }
            HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp, modifier = Modifier.padding(vertical = 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.voice_auto_read_label),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.voice_auto_read_desc),
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                Switch(
                    checked = settings.autoReadReplies,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoReadReplies = v) } }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // STT Engine
        SectionTitle(stringResource(R.string.voice_stt_engine_label))
        ChoiceCard(
            items = listOf(
                VoiceSttEngine.ON_DEVICE to stringResource(R.string.voice_stt_on_device),
                VoiceSttEngine.CLOUD_OPENAI to stringResource(R.string.voice_stt_cloud)
            ),
            selected = settings.sttEngine,
            onSelect = { eng -> onUpdateSettings { it.copy(sttEngine = eng) } }
        )

        Spacer(Modifier.height(14.dp))

        // TTS Engine
        SectionTitle(stringResource(R.string.voice_tts_engine_label))
        ChoiceCard(
            items = listOf(
                VoiceTtsEngine.ANDROID_TTS to stringResource(R.string.voice_tts_android),
                VoiceTtsEngine.CLOUD_OPENAI to stringResource(R.string.voice_tts_cloud)
            ),
            selected = settings.ttsEngine,
            onSelect = { eng -> onUpdateSettings { it.copy(ttsEngine = eng) } }
        )

        Spacer(Modifier.height(14.dp))

        // Language
        SectionTitle(stringResource(R.string.voice_language_label))
        ChoiceCard(
            items = listOf(
                "zh-TW" to "繁體中文 (zh-TW)",
                "zh-CN" to "简体中文 (zh-CN)",
                "en-US" to "English (en-US)",
                "ko-KR" to "한국어 (ko-KR)"
            ),
            selected = settings.languageTag,
            onSelect = { lang -> onUpdateSettings { it.copy(languageTag = lang) } }
        )

        Spacer(Modifier.height(14.dp))

        // Voice & Speed
        SectionTitle(stringResource(R.string.voice_speed_label))
        ChoiceCard(
            items = listOf(0.8f to "0.8x", 1.0f to "1.0x", 1.2f to "1.2x", 1.5f to "1.5x"),
            selected = settings.speechRate,
            onSelect = { spd -> onUpdateSettings { it.copy(speechRate = spd) } }
        )

        Spacer(Modifier.height(14.dp))

        SectionTitle(stringResource(R.string.voice_cloud_voice_label))
        ChoiceCard(
            items = listOf("alloy" to "Alloy", "nova" to "Nova", "shimmer" to "Shimmer", "echo" to "Echo"),
            selected = settings.cloudTtsVoice,
            onSelect = { v -> onUpdateSettings { it.copy(cloudTtsVoice = v) } }
        )

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontFamily = LocalMiriaFontFamily.current,
        fontSize = 13.sp,
        fontWeight = miriaWeight(FontWeight.Medium),
        color = MiriaColors.SecondaryText,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun <T> ChoiceCard(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val font = LocalMiriaFontFamily.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
    ) {
        items.forEachIndexed { idx, (value, label) ->
            if (idx > 0) HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
            val isSel = value == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(value) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = miriaWeight(if (isSel) FontWeight.SemiBold else FontWeight.Normal),
                    color = MiriaColors.BodyDark
                )
                if (isSel) {
                    Text(
                        text = stringResource(R.string.browser_selected),
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }
        }
    }
}
