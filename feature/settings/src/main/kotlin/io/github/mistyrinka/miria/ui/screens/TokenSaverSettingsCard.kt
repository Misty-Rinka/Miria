package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.availableModels
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TokenSaverSettingsCard(
    enabled: Boolean,
    recentTurns: Int,
    providers: List<ProviderConfig>,
    summaryProviderId: String?,
    summaryModel: String?,
    onToggleEnabled: (Boolean) -> Unit,
    onChangeRecentTurns: (Int) -> Unit,
    onSelectSummaryModel: (providerId: String?, model: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val borderCol = if (dark) Color(0xFF3E4455) else Color(0x16000000)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, borderCol, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.token_saver_title),
                    fontFamily = fontFamily,
                    fontSize = 16.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.token_saver_desc),
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MiriaColors.SecondaryText
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled
            )
        }

        if (enabled) {
            // Recent turns stepper (2..12)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.Card)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.token_saver_recent_turns_label),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MiriaColors.ChipUnselected)
                            .clickable(enabled = recentTurns > 2) {
                                onChangeRecentTurns((recentTurns - 1).coerceIn(2, 12))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease turns",
                            tint = if (recentTurns > 2) MiriaColors.BodyDark else MiriaColors.SecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.token_saver_recent_turns_value, recentTurns.coerceIn(2, 12)),
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MiriaColors.ChipUnselected)
                            .clickable(enabled = recentTurns < 12) {
                                onChangeRecentTurns((recentTurns + 1).coerceIn(2, 12))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase turns",
                            tint = if (recentTurns < 12) MiriaColors.BodyDark else MiriaColors.SecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Optional summary model picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.token_saver_summary_model_label),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.SecondaryText
                )
                val isDefaultSelected = summaryProviderId.isNullOrBlank() || summaryModel.isNullOrBlank()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModelChoicePill(
                        label = stringResource(R.string.token_saver_summary_model_default),
                        selected = isDefaultSelected,
                        onClick = { onSelectSummaryModel(null, null) }
                    )
                    providers.forEach { provider ->
                        provider.availableModels().forEach { model ->
                            val selected = summaryProviderId == provider.id && summaryModel == model
                            ModelChoicePill(
                                label = "${provider.displayName} · $model",
                                selected = selected,
                                onClick = { onSelectSummaryModel(provider.id, model) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val bg = when {
        selected && dark -> Color(0xFF3A4560)
        selected -> Color(0xFFE2E8F8)
        else -> MiriaColors.ChipUnselected
    }
    val fg = when {
        selected && dark -> Color(0xFFF0F4FF)
        selected -> Color(0xFF1F2B46)
        else -> MiriaColors.BodyDark
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = fg
        )
    }
}
