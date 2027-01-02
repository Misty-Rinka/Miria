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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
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

enum class PrivacyPolicyMode {
    FIRST_LAUNCH,
    SETTINGS_VIEW
}

@Composable
fun PrivacyConsentScreen(
    policyVersion: Int,
    mode: PrivacyPolicyMode = PrivacyPolicyMode.FIRST_LAUNCH,
    onAgree: () -> Unit = {},
    onCloseApp: () -> Unit = {},
    onOpenHostedPolicy: () -> Unit = {},
    onWithdrawConsent: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val borderCol = if (dark) Color(0xFF3E4455) else Color(0x16000000)
    val dangerCol = if (dark) Color(0xFFFF9C9C) else Color(0xFFB3261E)

    var showDisagreeNotice by remember { mutableStateOf(false) }
    var showWithdrawConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))

        if (mode == PrivacyPolicyMode.SETTINGS_VIEW) {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.height(16.dp))
        } else {
            Spacer(Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.privacy_policy_title),
                fontFamily = fontFamily,
                fontSize = 24.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                letterSpacing = (-0.5f).sp,
                color = MiriaColors.BodyDark
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(MiriaColors.ChipUnselected)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.privacy_policy_version_label, policyVersion),
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.SecondaryText
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.privacy_policy_subtitle),
            fontFamily = fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MiriaColors.SecondaryText
        )

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Key points summary card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, borderCol, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.privacy_policy_summary_title),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(R.string.privacy_policy_summary_body),
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MiriaColors.BodyDark
                )
            }

            // Hosted link row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenHostedPolicy)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.privacy_policy_open_hosted),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MiriaColors.SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Full Privacy Policy card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, borderCol, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.privacy_policy_full_title),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(R.string.privacy_policy_full_body),
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.5.sp,
                    color = MiriaColors.SecondaryText
                )
            }

            if (mode == PrivacyPolicyMode.FIRST_LAUNCH && showDisagreeNotice) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(dangerCol.copy(alpha = 0.10f))
                        .border(1.dp, dangerCol.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_disagree_notice),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp,
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.privacy_policy_close_app),
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = dangerCol,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onCloseApp)
                            .padding(vertical = 4.dp)
                    )
                }
            }

            if (mode == PrivacyPolicyMode.SETTINGS_VIEW) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.CardMuted)
                        .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_withdraw),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = dangerCol
                    )
                    Text(
                        text = stringResource(R.string.privacy_policy_withdraw_desc),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MiriaColors.SecondaryText
                    )
                    if (!showWithdrawConfirm) {
                        Text(
                            text = stringResource(R.string.privacy_policy_withdraw),
                            fontFamily = fontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = dangerCol,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showWithdrawConfirm = true }
                                .padding(vertical = 4.dp)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.privacy_policy_withdraw_confirm),
                            fontFamily = fontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = dangerCol,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(dangerCol.copy(alpha = 0.14f))
                                .clickable(onClick = onWithdrawConsent)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        if (mode == PrivacyPolicyMode.FIRST_LAUNCH) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = navBottom + 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MiriaSoftButton(
                    text = stringResource(R.string.privacy_policy_agree),
                    onClick = onAgree,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.privacy_policy_disagree),
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDisagreeNotice = true }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            Spacer(Modifier.height(navBottom + 16.dp))
        }
    }
}
