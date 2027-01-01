package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import io.github.mistyrinka.miria.core.model.AppControlRiskCategory
import io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun AppControlOverlayIndicator(
    statusLine: String,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val pillBg = if (dark) Color(0xEE1A1E2A) else Color(0xEE1D222D)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(pillBg)
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable(onClick = onStop)
            .padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(Color(0xFF8AB4F8)),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(3.dp).clip(CircleShape).background(Color(0xFF141821)))
                Box(Modifier.size(3.dp).clip(CircleShape).background(Color(0xFF141821)))
            }
        }
        Text(
            text = statusLine,
            fontFamily = font,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xFF9E2A2B))
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = stringResource(R.string.app_control_stop_now),
                fontFamily = font,
                fontSize = 11.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@Composable
fun AppControlConfirmationCard(
    pending: PendingAppControlConfirmation,
    onApprove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val riskLabel = when (pending.category) {
        AppControlRiskCategory.SEND_MESSAGE -> stringResource(R.string.app_control_risk_send)
        AppControlRiskCategory.POST_PUBLISH -> stringResource(R.string.app_control_risk_post)
        AppControlRiskCategory.PAYMENT_PURCHASE -> stringResource(R.string.app_control_risk_payment)
        AppControlRiskCategory.DELETE_DATA -> stringResource(R.string.app_control_risk_delete)
        AppControlRiskCategory.CHANGE_SETTINGS -> stringResource(R.string.app_control_risk_settings)
        AppControlRiskCategory.PLACE_CALL -> stringResource(R.string.app_control_risk_call)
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
                text = stringResource(R.string.app_control_confirm_title),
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

        if (pending.packageName.isNotBlank()) {
            Text(
                text = pending.packageName,
                fontFamily = font,
                fontSize = 12.sp,
                color = MiriaColors.SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = stringResource(R.string.app_control_confirm_note),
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
