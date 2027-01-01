package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.model.MiriaScreen
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors

@Composable
fun SettingsScreen(
    onSelect: (MiriaScreen) -> Unit,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val groups = listOf(
        listOf(
            Triple(MiriaScreen.ModelsSettings, R.string.drawer_models, Icons.Outlined.AutoAwesome),
            Triple(MiriaScreen.ProactiveSettings, R.string.settings_proactive, Icons.Outlined.NotificationsActive),
            Triple(MiriaScreen.NotificationSettings, R.string.settings_notifications_reader, Icons.Outlined.NotificationsNone),
        Triple(MiriaScreen.BrowserSettings, R.string.settings_browser, Icons.Outlined.Language),
        Triple(MiriaScreen.AppControlSettings, R.string.settings_app_control, Icons.Outlined.TouchApp),
        Triple(MiriaScreen.McpSettings, R.string.settings_mcp_servers, Icons.Outlined.Hub),
        Triple(MiriaScreen.VoiceSettings, R.string.settings_voice, Icons.Outlined.RecordVoiceOver),
        Triple(MiriaScreen.CharacterStore, R.string.settings_character_store, Icons.Outlined.Storefront),
            Triple(MiriaScreen.Todos, R.string.settings_todos, Icons.Outlined.CheckCircle),
            Triple(MiriaScreen.SummarySettings, R.string.settings_summary_weather, Icons.Outlined.WbSunny)
        ),
        listOf(
            Triple(MiriaScreen.Display, R.string.drawer_display, Icons.Outlined.Palette),
            Triple(MiriaScreen.Language, R.string.drawer_language, Icons.Outlined.Language),
            Triple(MiriaScreen.Privacy, R.string.settings_privacy_permissions, Icons.Outlined.Shield)
        ),
        listOf(
            Triple(MiriaScreen.Advanced, R.string.advanced_title, Icons.Outlined.Tune)
        )
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        MiriaBackButton(onClick = onBack)
        Spacer(Modifier.height(18.dp))
        Text(
            stringResource(R.string.settings_title),
            fontFamily = font,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            groups.forEach { group ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MiriaColors.CardMuted)
                        .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(20.dp))
                ) {
                    group.forEach { (screen, label, icon) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(screen) }
                                .padding(horizontal = 16.dp, vertical = 17.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(
                                stringResource(label),
                                fontFamily = font,
                                fontSize = 16.sp,
                                color = MiriaColors.BodyDark,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MiriaColors.SecondaryText
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
