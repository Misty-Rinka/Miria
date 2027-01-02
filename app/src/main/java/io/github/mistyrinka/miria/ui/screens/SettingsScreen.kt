/*
 * Settings layout and grouping order adapted from Eta (https://github.com/Mangi-11/Eta)
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.BuildConfig
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.model.MiriaScreen
import io.github.mistyrinka.miria.ui.components.EtaArrowPreference
import io.github.mistyrinka.miria.ui.components.EtaBasicComponent
import io.github.mistyrinka.miria.ui.components.EtaGroupDivider
import io.github.mistyrinka.miria.ui.components.EtaSettingsGroupCard
import io.github.mistyrinka.miria.ui.components.EtaSmallTitle
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors

data class EtaSettingsEntry(
    val screen: MiriaScreen,
    val titleRes: Int,
    val icon: ImageVector,
    val summaryRes: Int? = null
)

data class EtaSettingsGroup(
    val headerRes: Int,
    val items: List<EtaSettingsEntry>
)

@Composable
fun SettingsScreen(
    onSelect: (MiriaScreen) -> Unit,
    onBack: () -> Unit,
    crashLogCount: Int = 0
) {
    val font = LocalMiriaFontFamily.current

    // Grouping order directly follows Mangi-11/Eta:
    // 1. Models & Providers (incl. Usage) -> 2. Conversation & Memory -> 3. Extensions
    // -> 4. Tools & Automation -> 5. General -> 6. Privacy & Permissions -> 7. About & Diagnostics
    val groups = listOf(
        EtaSettingsGroup(
            headerRes = R.string.settings_group_models,
            items = listOf(
                EtaSettingsEntry(MiriaScreen.ModelsSettings, R.string.drawer_models, Icons.Outlined.AutoAwesome),
                EtaSettingsEntry(MiriaScreen.Usage, R.string.settings_usage, Icons.Outlined.BarChart, R.string.settings_usage_desc)
            )
        ),
        EtaSettingsGroup(
            headerRes = R.string.settings_group_conversation,
            items = listOf(
                EtaSettingsEntry(MiriaScreen.MemorySettings, R.string.drawer_memory, Icons.Outlined.Psychology),
                EtaSettingsEntry(MiriaScreen.Todos, R.string.settings_todos, Icons.Outlined.CheckCircle),
                EtaSettingsEntry(MiriaScreen.SummarySettings, R.string.settings_summary_weather, Icons.Outlined.WbSunny)
            )
        ),
        EtaSettingsGroup(
            headerRes = R.string.settings_group_extensions,
            items = listOf(
                EtaSettingsEntry(MiriaScreen.McpSettings, R.string.settings_mcp_servers, Icons.Outlined.Hub),
                EtaSettingsEntry(MiriaScreen.CharacterPicker, R.string.settings_character_hub, Icons.Outlined.Face),
                EtaSettingsEntry(MiriaScreen.ProactiveSettings, R.string.settings_proactive, Icons.Outlined.NotificationsActive)
            )
        ),
        EtaSettingsGroup(
            headerRes = R.string.settings_group_automation,
            items = listOf(
                EtaSettingsEntry(MiriaScreen.BrowserSettings, R.string.settings_browser, Icons.Outlined.Language),
                EtaSettingsEntry(MiriaScreen.AppControlSettings, R.string.settings_app_control, Icons.Outlined.TouchApp),
                EtaSettingsEntry(MiriaScreen.NotificationSettings, R.string.settings_notifications_reader, Icons.Outlined.NotificationsNone)
            )
        ),
        EtaSettingsGroup(
            headerRes = R.string.settings_group_general,
            items = listOf(
                EtaSettingsEntry(MiriaScreen.Display, R.string.drawer_display, Icons.Outlined.Palette),
                EtaSettingsEntry(MiriaScreen.VoiceSettings, R.string.settings_voice, Icons.Outlined.RecordVoiceOver),
                EtaSettingsEntry(MiriaScreen.Language, R.string.drawer_language, Icons.Outlined.Language)
            )
        ),
        EtaSettingsGroup(
            headerRes = R.string.settings_group_privacy,
            items = listOf(
                EtaSettingsEntry(MiriaScreen.Privacy, R.string.settings_privacy_permissions, Icons.Outlined.Shield),
                EtaSettingsEntry(MiriaScreen.Advanced, R.string.advanced_title, Icons.Outlined.Tune)
            )
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.settings_title),
                fontFamily = font,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiriaColors.BodyDark
            )
        }

        groups.forEach { group ->
            EtaSmallTitle(stringResource(group.headerRes))
            EtaSettingsGroupCard {
                group.items.forEachIndexed { index, item ->
                    if (index > 0) EtaGroupDivider()
                    EtaArrowPreference(
                        title = stringResource(item.titleRes),
                        summary = item.summaryRes?.let { stringResource(it) },
                        icon = item.icon,
                        onClick = { onSelect(item.screen) }
                    )
                }
            }
        }

        // About & Diagnostics group (Eta style)
        EtaSmallTitle(stringResource(R.string.settings_group_about))
        EtaSettingsGroupCard {
            EtaArrowPreference(
                title = stringResource(R.string.settings_diagnostics),
                summary = stringResource(R.string.settings_diagnostics_desc),
                icon = Icons.Outlined.BugReport,
                endLabel = if (crashLogCount > 0) crashLogCount.toString() else null,
                onClick = { onSelect(MiriaScreen.Diagnostics) }
            )
            EtaGroupDivider()
            EtaArrowPreference(
                title = stringResource(R.string.settings_about_licenses),
                icon = Icons.Outlined.Info,
                endLabel = "v${BuildConfig.VERSION_NAME}",
                onClick = { onSelect(MiriaScreen.AboutLicenses) }
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}
