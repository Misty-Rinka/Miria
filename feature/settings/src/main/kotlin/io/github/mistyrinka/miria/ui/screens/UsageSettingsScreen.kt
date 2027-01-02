package io.github.mistyrinka.miria.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderDashboards
import io.github.mistyrinka.miria.core.model.UsageSummary
import io.github.mistyrinka.miria.core.model.UsageTotals
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.text.NumberFormat

@Composable
fun UsageSettingsScreen(
    summary: UsageSummary,
    providers: List<ProviderConfig>,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))
        io.github.mistyrinka.miria.ui.components.MiriaBackButton(onClick = onBack)
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.drawer_usage),
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.usage_subtitle),
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText
        )
        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard(stringResource(R.string.usage_today), summary.today, Modifier.weight(1f))
                SummaryCard(stringResource(R.string.usage_7days), summary.last7Days, Modifier.weight(1f))
                SummaryCard(stringResource(R.string.usage_all), summary.allTime, Modifier.weight(1f))
            }

            if (summary.estimatedTokensSaved > 0 || summary.summarizationTotals.requests > 0) {
                TokenSaverUsageCard(summary = summary)
            }

            Text(
                text = stringResource(R.string.usage_breakdown),
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.SecondaryText,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
            if (summary.breakdown.isEmpty()) {
                Text(
                    text = stringResource(R.string.usage_empty),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            summary.breakdown.forEach { row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.CardMuted)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = row.providerName,
                            fontFamily = fontFamily,
                            fontSize = 15.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.BodyDark
                        )
                        Text(
                            text = stringResource(R.string.usage_tokens, fmt(row.totals.totalTokens)),
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.BodyDark
                        )
                    }
                    Text(
                        text = row.model + " · " + stringResource(R.string.usage_split, fmt(row.totals.promptTokens), fmt(row.totals.completionTokens)) +
                            " · " + stringResource(R.string.usage_requests, row.totals.requests),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }

            if (summary.allTime.requests > 0) {
                Text(
                    text = stringResource(R.string.usage_clear),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFFF9C9C) else Color(0xFFB3261E)),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(onClick = onClearHistory)
                        .padding(vertical = 6.dp, horizontal = 12.dp)
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.usage_balance_title),
                fontFamily = fontFamily,
                fontSize = 16.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = stringResource(R.string.usage_balance_desc),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.SecondaryText
            )
            if (providers.isEmpty()) {
                Text(
                    text = stringResource(R.string.usage_balance_none),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    color = MiriaColors.SecondaryText
                )
            }
            providers.forEach { p ->
                val url = ProviderDashboards.billingUrl(p)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.Card)
                        .border(1.dp, Color(0x16000000), RoundedCornerShape(16.dp))
                        .clickable(enabled = url.isNotBlank()) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p.displayName,
                            fontFamily = fontFamily,
                            fontSize = 15.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.BodyDark
                        )
                        Text(
                            text = if (url.isBlank()) stringResource(R.string.usage_balance_missing) else url.removePrefix("https://"),
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                    if (url.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.usage_balance_open),
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MiriaColors.BodyDark,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        MiriaSoftButton(
            text = stringResource(R.string.done),
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBottom + 20.dp)
        )
    }
}

@Composable
private fun SummaryCard(title: String, totals: UsageTotals, modifier: Modifier = Modifier) {
    val fontFamily = LocalMiriaFontFamily.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.SecondaryText
        )
        Text(
            text = fmt(totals.totalTokens),
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark
        )
        Text(
            text = stringResource(R.string.usage_input_short, fmt(totals.promptTokens)),
            fontFamily = fontFamily,
            fontSize = 10.5.sp,
            color = MiriaColors.SecondaryText
        )
        Text(
            text = stringResource(R.string.usage_output_short, fmt(totals.completionTokens)),
            fontFamily = fontFamily,
            fontSize = 10.5.sp,
            color = MiriaColors.SecondaryText
        )
        Text(
            text = stringResource(R.string.usage_requests, totals.requests),
            fontFamily = fontFamily,
            fontSize = 11.sp,
            color = MiriaColors.SecondaryText
        )
        if (totals.estimatedRequests > 0) {
            Text(
                text = stringResource(R.string.usage_estimated_note, totals.estimatedRequests),
                fontFamily = fontFamily,
                fontSize = 10.5.sp,
                color = MiriaColors.SecondaryText
            )
        }
    }
}

private fun fmt(n: Long): String = NumberFormat.getIntegerInstance().format(n)


@Composable
private fun TokenSaverUsageCard(
    summary: UsageSummary,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    val dark = io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current
    val accentColor = if (dark) Color(0xFF9BE3B5) else Color(0xFF216A3F)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.usage_token_saver_title),
            fontFamily = fontFamily,
            fontSize = 15.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.Card)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.usage_token_saver_saved_total),
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    color = MiriaColors.SecondaryText
                )
                Text(
                    text = fmt(summary.estimatedTokensSaved),
                    fontFamily = fontFamily,
                    fontSize = 19.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = accentColor
                )
                Text(
                    text = stringResource(R.string.usage_token_saver_saved_today, fmt(summary.todayTokensSaved)),
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    color = MiriaColors.SecondaryText
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.Card)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.usage_token_saver_summary_cost),
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    color = MiriaColors.SecondaryText
                )
                Text(
                    text = fmt(summary.summarizationTotals.totalTokens),
                    fontFamily = fontFamily,
                    fontSize = 19.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(
                        R.string.usage_token_saver_summary_detail,
                        fmt(summary.summarizationTotals.totalTokens),
                        summary.summarizationTotals.requests
                    ),
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    color = MiriaColors.SecondaryText
                )
            }
        }
        Text(
            text = stringResource(R.string.usage_token_saver_net_hint),
            fontFamily = fontFamily,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = MiriaColors.SecondaryText
        )
    }
}
