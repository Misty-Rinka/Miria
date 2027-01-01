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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.BrowserActivityEntry
import io.github.mistyrinka.miria.core.model.BrowserConfirmationStrictness
import io.github.mistyrinka.miria.core.model.BrowserSearchEngine
import io.github.mistyrinka.miria.core.model.BrowserSettings
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun BrowserSettingsScreen(
    settings: BrowserSettings,
    activityLog: List<BrowserActivityEntry>,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onClearBrowsingData: () -> Unit,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    var clearedBanner by remember { mutableStateOf(false) }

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
                text = stringResource(R.string.browser_settings_title),
                fontFamily = font,
                fontSize = 20.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }
        Spacer(Modifier.height(16.dp))

        // Enable toggle card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.browser_enable_label),
                        fontFamily = font,
                        fontSize = 15.5.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.browser_enable_desc),
                        fontFamily = font,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(enabled = enabled) } }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Default search engine
        Text(
            text = stringResource(R.string.browser_search_engine_label),
            fontFamily = font,
            fontSize = 13.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
        ) {
            BrowserSearchEngine.entries.forEachIndexed { idx, engine ->
                val selected = settings.searchEngine == engine
                if (idx > 0) HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateSettings { it.copy(searchEngine = engine) } }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = engine.displayName,
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Normal),
                        color = MiriaColors.BodyDark
                    )
                    if (selected) {
                        Text(
                            text = stringResource(R.string.browser_selected),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Confirmation strictness
        Text(
            text = stringResource(R.string.browser_strictness_label),
            fontFamily = font,
            fontSize = 13.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
        ) {
            val items = listOf(
                Triple(BrowserConfirmationStrictness.STANDARD, R.string.browser_strictness_standard, R.string.browser_strictness_standard_desc),
                Triple(BrowserConfirmationStrictness.STRICT, R.string.browser_strictness_strict, R.string.browser_strictness_strict_desc),
                Triple(BrowserConfirmationStrictness.HIGH_RISK_ONLY, R.string.browser_strictness_high_risk, R.string.browser_strictness_high_risk_desc)
            )
            items.forEachIndexed { idx, (mode, titleRes, descRes) ->
                val selected = settings.confirmationStrictness == mode
                if (idx > 0) HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateSettings { it.copy(confirmationStrictness = mode) } }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = stringResource(titleRes),
                            fontFamily = font,
                            fontSize = 15.sp,
                            fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Normal),
                            color = MiriaColors.BodyDark
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(descRes),
                            fontFamily = font,
                            fontSize = 12.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                    if (selected) {
                        Text(
                            text = stringResource(R.string.browser_selected),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Privacy & isolated cookies + clear data
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.browser_privacy_note),
                fontFamily = font,
                fontSize = 12.5.sp,
                color = MiriaColors.SecondaryText
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (dark) Color(0xFF3A2424) else Color(0xFFFDEEEE))
                    .clickable {
                        onClearBrowsingData()
                        clearedBanner = true
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (clearedBanner) stringResource(R.string.browser_data_cleared) else stringResource(R.string.browser_clear_data),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = if (dark) Color(0xFFFFB4AB) else Color(0xFF9E2A2B)
                )
            }
        }

        if (activityLog.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.browser_activity_log_title),
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = MiriaColors.SecondaryText,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
            ) {
                activityLog.take(8).forEachIndexed { idx, entry ->
                    if (idx > 0) HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "${entry.action}  ${entry.detail}",
                            fontFamily = font,
                            fontSize = 13.5.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = MiriaColors.BodyDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.url.isNotBlank()) {
                            Text(
                                text = entry.url,
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                color = MiriaColors.SecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}
