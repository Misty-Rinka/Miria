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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.AppControlSettings
import io.github.mistyrinka.miria.core.model.BrowserActivityEntry
import io.github.mistyrinka.miria.core.model.ControllableAppInfo
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun AppControlSettingsScreen(
    isFlavorSupported: Boolean,
    serviceConnected: Boolean,
    settings: AppControlSettings,
    availableApps: List<ControllableAppInfo>,
    sharedActivityLog: List<BrowserActivityEntry>,
    onOpenDisclosure: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onBack: () -> Unit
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
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_control_settings_title),
                fontFamily = font,
                fontSize = 20.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }
        Spacer(Modifier.height(16.dp))

        // Service connection & prominent disclosure card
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
                text = when {
                    !isFlavorSupported -> stringResource(R.string.app_control_play_flavor_note)
                    serviceConnected -> stringResource(R.string.app_control_status_connected)
                    else -> stringResource(R.string.app_control_status_disconnected)
                },
                fontFamily = font,
                fontSize = 14.5.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = MiriaColors.BodyDark
            )
            if (isFlavorSupported) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                        .clickable(onClick = onOpenDisclosure)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_control_open_disclosure_btn),
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = if (dark) Color(0xFF161920) else Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Master enable switch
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
                        text = stringResource(R.string.app_control_enable_label),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.app_control_blocked_apps_note),
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
                Switch(
                    checked = settings.enabled && isFlavorSupported,
                    enabled = isFlavorSupported,
                    onCheckedChange = onToggleEnabled
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Per-app allowlist (default empty)
        Text(
            text = stringResource(R.string.app_control_allowlist_title),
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
            availableApps.forEachIndexed { idx, app ->
                val checked = settings.allowedPackages.contains(app.packageName)
                if (idx > 0) HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = app.label,
                            fontFamily = font,
                            fontSize = 15.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = MiriaColors.BodyDark
                        )
                        Text(
                            text = app.packageName,
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            color = MiriaColors.SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = checked,
                        enabled = isFlavorSupported,
                        onCheckedChange = { onTogglePackage(app.packageName, it) }
                    )
                }
            }
        }

        if (sharedActivityLog.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_control_shared_log_title),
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
                sharedActivityLog.take(8).forEachIndexed { idx, entry ->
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
