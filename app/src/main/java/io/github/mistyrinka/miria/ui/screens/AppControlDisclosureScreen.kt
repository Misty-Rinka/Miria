package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun AppControlDisclosureScreen(
    onAcceptAndOpenSettings: () -> Unit,
    onDecline: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current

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
            MiriaBackButton(onClick = onDecline)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_control_disclosure_title),
                fontFamily = font,
                fontSize = 20.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MiriaColors.CardMuted)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.app_control_disclosure_heading),
                fontFamily = font,
                fontSize = 15.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = stringResource(R.string.app_control_disclosure_body),
                fontFamily = font,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = MiriaColors.BodyDark
            )
            Text(
                text = stringResource(R.string.app_control_disclosure_safeguards),
                fontFamily = font,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MiriaColors.SecondaryText
            )
        }

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                .clickable(onClick = onAcceptAndOpenSettings)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.app_control_disclosure_accept),
                fontFamily = font,
                fontSize = 14.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = if (dark) Color(0xFF161920) else Color.White
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                .clickable(onClick = onDecline)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.app_control_disclosure_decline),
                fontFamily = font,
                fontSize = 14.sp,
                color = MiriaColors.SecondaryText
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
