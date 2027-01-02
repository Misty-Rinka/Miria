package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun ConversationSummaryScreen(
    summaryText: String,
    summarizedCount: Int,
    recentTurns: Int,
    globalTokenSaverEnabled: Boolean,
    conversationOverride: Boolean?,
    onSetConversationOverride: (Boolean?) -> Unit,
    onSaveSummary: (String) -> Unit,
    onClearSummary: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    var draft by remember(summaryText) { mutableStateOf(summaryText) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))
        MiriaBackButton(onClick = onBack)
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.token_saver_summary_sheet_title),
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (summarizedCount > 0) {
                stringResource(R.string.token_saver_summary_meta, summarizedCount)
            } else {
                stringResource(R.string.token_saver_summary_empty, recentTurns)
            },
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = MiriaColors.SecondaryText
        )
        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Per-conversation override selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.token_saver_conv_override_label),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.SecondaryText
                )
                val globalStateLabel = stringResource(
                    if (globalTokenSaverEnabled) R.string.token_saver_state_on else R.string.token_saver_state_off
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OverrideChip(
                        label = stringResource(R.string.token_saver_conv_override_follow, globalStateLabel),
                        selected = conversationOverride == null,
                        onClick = { onSetConversationOverride(null) },
                        modifier = Modifier.weight(1f)
                    )
                    OverrideChip(
                        label = stringResource(R.string.token_saver_conv_override_on),
                        selected = conversationOverride == true,
                        onClick = { onSetConversationOverride(true) },
                        modifier = Modifier.weight(0.75f)
                    )
                    OverrideChip(
                        label = stringResource(R.string.token_saver_conv_override_off),
                        selected = conversationOverride == false,
                        onClick = { onSetConversationOverride(false) },
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }

            // Editable summary text area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = stringResource(R.string.token_saver_summary_edit_hint),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = MiriaColors.BodyDark
                    ),
                    cursorBrush = SolidColor(MiriaColors.BodyDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (summaryText.isNotBlank() || draft.isNotBlank()) {
                val dangerColor = if (dark) Color(0xFFFF9C9C) else Color(0xFFB3261E)
                Text(
                    text = stringResource(R.string.token_saver_summary_clear),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = dangerColor,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            draft = ""
                            onClearSummary()
                        }
                        .padding(vertical = 8.dp, horizontal = 14.dp)
                )
            }
        }

        MiriaSoftButton(
            text = stringResource(R.string.token_saver_summary_save),
            onClick = { onSaveSummary(draft.trim()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = navBottom + 20.dp)
        )
    }
}

@Composable
private fun OverrideChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val bg = when {
        selected && dark -> Color(0xFF3A4560)
        selected -> Color(0xFFE2E8F8)
        else -> MiriaColors.Card
    }
    val fg = when {
        selected && dark -> Color(0xFFF0F4FF)
        selected -> Color(0xFF1F2B46)
        else -> MiriaColors.BodyDark
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = fg,
            maxLines = 1
        )
    }
}
