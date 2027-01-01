package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.mistyrinka.miria.core.model.BrowserRiskCategory
import io.github.mistyrinka.miria.core.model.PendingBrowserConfirmation
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun BrowserConfirmationCard(
    pending: PendingBrowserConfirmation,
    onApprove: () -> Unit,
    onTakeOver: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val riskLabel = when (pending.category) {
        BrowserRiskCategory.FORM_SUBMIT -> stringResource(R.string.browser_risk_form)
        BrowserRiskCategory.LOGIN -> stringResource(R.string.browser_risk_login)
        BrowserRiskCategory.PAYMENT -> stringResource(R.string.browser_risk_payment)
        BrowserRiskCategory.MESSAGE_POST -> stringResource(R.string.browser_risk_message)
        BrowserRiskCategory.DOWNLOAD -> stringResource(R.string.browser_risk_download)
    }

    val badgeBg = if (dark) Color(0xFF3A2D24) else Color(0xFFFFF3E6)
    val badgeFg = if (dark) Color(0xFFFFC085) else Color(0xFF9C4E12)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.Card)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.browser_confirm_title),
                fontFamily = font,
                fontSize = 14.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = riskLabel,
                fontFamily = font,
                fontSize = 11.5.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = badgeFg,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeBg)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }

        Text(
            text = pending.targetDescription,
            fontFamily = font,
            fontSize = 14.5.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.BodyDark,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (pending.url.isNotBlank()) {
            Text(
                text = pending.url,
                fontFamily = font,
                fontSize = 12.sp,
                color = MiriaColors.SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = stringResource(R.string.browser_confirm_note),
            fontFamily = font,
            fontSize = 12.sp,
            color = MiriaColors.SecondaryText
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    fontFamily = font,
                    fontSize = 13.sp,
                    color = MiriaColors.SecondaryText
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                    .clickable(onClick = onTakeOver)
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.browser_take_over),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
            }
            if (pending.category != BrowserRiskCategory.LOGIN) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                        .clickable(onClick = onApprove)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.browser_confirm_allow),
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = if (dark) Color(0xFF161920) else Color.White
                    )
                }
            }
        }
    }
}
