package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import io.github.mistyrinka.miria.data.ThemeMode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
private fun SubpageScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))

        io.github.mistyrinka.miria.ui.components.MiriaBackButton(onClick = onBack)

        Spacer(Modifier.height(18.dp))

        Text(
            text = title,
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontFamily = fontFamily,
            fontSize = 14.5.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText
        )

        Spacer(Modifier.height(24.dp))

        Box(modifier = Modifier.weight(1f)) {
            content()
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
fun DisplaySettingsScreen(
    blurEnabled: Boolean,
    reducedMotion: Boolean,
    fontWeightSetting: MiriaFontWeightSetting,
    onToggleBlur: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onOpenFontSettings: () -> Unit,
    onOpenAboutLicenses: () -> Unit,
    themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onOpenAdvanced: () -> Unit = {},
    onBack: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    SubpageScaffold(
        title = stringResource(R.string.drawer_display),
        subtitle = stringResource(R.string.display_subtitle),
        onBack = onBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.display_appearance),
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.SecondaryText,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.FOLLOW_SYSTEM to R.string.theme_follow_system,
                    ThemeMode.LIGHT to R.string.theme_light,
                    ThemeMode.DARK to R.string.theme_dark
                ).forEach { (mode, label) ->
                    val selected = mode == themeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) MiriaColors.ChipSelectedPurple else MiriaColors.CardMuted)
                            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(14.dp))
                            .clickable { onSelectThemeMode(mode) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(label),
                            fontFamily = fontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.BodyDark
                        )
                    }
                }
            }
            SettingToggleRow(
                label = stringResource(R.string.display_glass),
                value = if (blurEnabled) stringResource(R.string.display_standard)
                else stringResource(R.string.display_performance),
                selected = blurEnabled,
                onClick = { onToggleBlur(!blurEnabled) }
            )
            SettingToggleRow(
                label = stringResource(R.string.display_motion),
                value = if (reducedMotion) stringResource(R.string.display_reduced)
                else stringResource(R.string.display_fluid),
                selected = !reducedMotion,
                onClick = { onToggleReducedMotion(!reducedMotion) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(onClick = onOpenFontSettings)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FontDownload,
                        contentDescription = null,
                        tint = MiriaColors.BodyDark,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.display_font_title),
                        fontFamily = fontFamily,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "MiSans · ${fontWeightSetting.labelZh}",
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.Ink
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MiriaColors.SecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(onClick = onOpenAdvanced)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.advanced_title),
                    color = MiriaColors.BodyDark,
                    fontFamily = LocalMiriaFontFamily.current,
                    fontSize = 15.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(onClick = onOpenAboutLicenses)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MiriaColors.BodyDark,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.display_about_title),
                        fontFamily = fontFamily,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MiriaColors.SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun PrivacySettingsScreen(
    onDeviceVoice: Boolean,
    memoryEnabled: Boolean,
    onToggleVoice: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onBack: () -> Unit
) {
    SubpageScaffold(
        title = stringResource(R.string.drawer_privacy),
        subtitle = stringResource(R.string.privacy_subtitle),
        onBack = onBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingToggleRow(
                label = stringResource(R.string.privacy_voice),
                value = if (onDeviceVoice) stringResource(R.string.privacy_enabled)
                else stringResource(R.string.privacy_off),
                selected = onDeviceVoice,
                onClick = { onToggleVoice(!onDeviceVoice) }
            )
            SettingToggleRow(
                label = stringResource(R.string.privacy_memory),
                value = if (memoryEnabled) stringResource(R.string.privacy_remember)
                else stringResource(R.string.privacy_paused),
                selected = memoryEnabled,
                onClick = { onToggleMemory(!memoryEnabled) }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenPermissions)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.perm_manage),
                        fontFamily = LocalMiriaFontFamily.current,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.perm_manage_desc),
                        fontFamily = LocalMiriaFontFamily.current,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiriaColors.Card)
                    .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenPrivacyPolicy)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.privacy_policy_title),
                        fontFamily = LocalMiriaFontFamily.current,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.privacy_policy_row_desc),
                        fontFamily = LocalMiriaFontFamily.current,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSettingsScreen(
    selected: MiriaLanguageOption,
    onSelect: (MiriaLanguageOption) -> Unit,
    onBack: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    SubpageScaffold(
        title = stringResource(R.string.drawer_language),
        subtitle = stringResource(R.string.language_subtitle),
        onBack = onBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MiriaLanguageOption.entries.forEach { option ->
                val isSelected = option == selected
                val label = if (option == MiriaLanguageOption.FOLLOW_SYSTEM) {
                    stringResource(R.string.language_follow_system)
                } else {
                    option.nativeLabel
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) MiriaColors.Card else MiriaColors.ChipUnselected)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MiriaColors.BodyDark else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelect(option) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = label,
                            fontFamily = fontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = miriaWeight(if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
                            color = MiriaColors.BodyDark
                        )
                        if (option != MiriaLanguageOption.FOLLOW_SYSTEM && option != MiriaLanguageOption.ENGLISH) {
                            Text(
                                text = option.englishHint,
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = miriaWeight(FontWeight.Normal),
                                color = MiriaColors.SecondaryText
                            )
                        }
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MiriaColors.BodyDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignOutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x4D0F141B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MiriaColors.Card)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.sign_out_title),
                fontFamily = fontFamily,
                fontSize = 18.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = stringResource(R.string.sign_out_message),
                fontFamily = fontFamily,
                fontSize = 14.5.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = MiriaColors.SecondaryText,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiriaColors.ChipUnselected)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        fontFamily = fontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette.current.buttonAccent)
                        .clickable(onClick = onConfirm)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.drawer_sign_out),
                        fontFamily = fontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MiriaColors.Card)
            .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 15.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.BodyDark
        )
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = if (selected) MiriaColors.Ink else MiriaColors.SecondaryText
        )
    }
}

@Composable
private fun SettingInfoRow(
    label: String,
    value: String
) {
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MiriaColors.Card)
            .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 15.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.BodyDark
        )
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.SecondaryText
        )
    }
}
