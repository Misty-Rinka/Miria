package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.agent.ContextBuilder
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors

@Composable
fun AdvancedSettingsScreen(
    customPrompt: String,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val default = ContextBuilder.DEFAULT_SYSTEM_PROMPT
    val effective = customPrompt.ifBlank { default }
    var draft by rememberSaveable(customPrompt) { mutableStateOf(effective) }
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (dark) Color(0xFF10131B) else Color(0xFFF7F8FC))
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        io.github.mistyrinka.miria.ui.components.MiriaBackButton(onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.advanced_title), color = MiriaColors.BodyDark, fontFamily = font, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.advanced_subtitle), color = MiriaColors.SecondaryText, fontFamily = font, fontSize = 14.5.sp)
        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.system_prompt_title), color = MiriaColors.BodyDark, fontFamily = font, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(
                        when {
                            draft.trim() != effective.trim() -> R.string.system_prompt_unsaved
                            customPrompt.isNotBlank() -> R.string.system_prompt_custom
                            else -> R.string.system_prompt_default
                        }
                    ),
                    color = MiriaColors.SecondaryText, fontFamily = font, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 3.dp, start = 8.dp)
                )
            }
            Text(stringResource(R.string.system_prompt_desc), color = MiriaColors.SecondaryText, fontFamily = font, fontSize = 14.sp)
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 12000) draft = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp),
                minLines = 10,
                shape = RoundedCornerShape(18.dp),
                textStyle = TextStyle(color = MiriaColors.BodyDark, fontFamily = font, fontSize = 14.5.sp, lineHeight = 21.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MiriaColors.CardMuted,
                    unfocusedContainerColor = MiriaColors.CardMuted,
                    focusedBorderColor = MiriaColors.SecondaryText,
                    unfocusedBorderColor = MiriaColors.Hairline,
                    cursorColor = MiriaColors.BodyDark
                )
            )
            TextButton(
                onClick = {
                    draft = default
                    onReset()
                },
                enabled = customPrompt.isNotBlank() || draft != default
            ) {
                Text(stringResource(R.string.system_prompt_reset), fontFamily = font,
                    color = if (customPrompt.isNotBlank() || draft != default) MiriaColors.BodyDark else MiriaColors.SecondaryText)
            }
        }
        Spacer(Modifier.height(12.dp))
        MiriaSoftButton(
            text = stringResource(R.string.save),
            enabled = draft.isNotBlank() && draft.trim() != effective.trim(),
            onClick = {
                if (draft.trim() == default.trim()) onReset() else onSave(draft.trim())
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
    }
}
