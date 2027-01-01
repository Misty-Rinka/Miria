package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
private fun SubpageScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalMiriaPalette.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = maxOf(statusTop + 12.dp, 54.pt), start = 20.pt, end = 20.pt, bottom = navBottom + 96.pt)
        ) {
            Box(
                modifier = Modifier
                    .size(40.pt)
                    .tactilePress(onClick = onBack)
                    .featheredBackground(
                        color = MiriaColors.InputFill,
                        cornerRadius = 999.dp,
                        featherRadius = 5.dp,
                        inset = 1.5.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = MiriaColors.BodyDark,
                    modifier = Modifier.size(22.pt)
                )
            }

            Spacer(modifier = Modifier.height(22.pt))

            Text(
                text = title,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.BodyDark
            )
            Spacer(modifier = Modifier.height(4.pt))
            Text(
                text = subtitle,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 14.5.sp,
                color = MiriaColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(26.pt))

            content()
        }

        MiriaFeatheredPill(
            color = palette.accentPill,
            cornerRadius = 27.pt,
            featherRadius = 7.dp,
            inset = 2.dp,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.pt)
                .padding(bottom = navBottom + 32.pt)
                .fillMaxWidth()
                .height(54.pt)
                .tactilePress(onClick = onBack)
        ) {
            Text(
                text = "Done",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                letterSpacing = (-0.015).em,
                color = MiriaColors.BodyDark
            )
        }
    }
}

@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val palette = LocalMiriaPalette.current
    SubpageScaffold(
        title = "Credits",
        subtitle = "Earned from daily check-ins and questions.",
        onBack = onBack
    ) {
        MiriaFeatheredPill(
            color = palette.accentPill.copy(alpha = 0.55f),
            cornerRadius = 28.pt,
            featherRadius = 7.dp,
            inset = 2.dp,
            contentPadding = PaddingValues(horizontal = 22.pt, vertical = 22.pt),
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.pt)) {
                Text(
                    text = "Available balance",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiriaColors.SecondaryText
                )
                Text(
                    text = "120 C",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.025).em,
                    color = MiriaColors.BodyDark
                )
            }
        }

        Spacer(modifier = Modifier.height(18.pt))

        SubpageInfoRow("Question of the day", "+10 C")
        Spacer(modifier = Modifier.height(12.pt))
        SubpageInfoRow("Local demo mode", "Unlimited")
    }
}

@Composable
fun DisplaySettingsScreen(
    state: MiriaUiState,
    onToggleBlur: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onOpenFontSettings: () -> Unit,
    onOpenAboutLicenses: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalMiriaPalette.current
    SubpageScaffold(
        title = "Display",
        subtitle = "Material depth and motion preferences.",
        onBack = onBack
    ) {
        Text("Glass & feather material", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiriaColors.SecondaryText)
        Spacer(modifier = Modifier.height(10.pt))
        Row(horizontalArrangement = Arrangement.spacedBy(10.pt)) {
            SubpageChip("Standard", state.blurMaterialEnabled, palette.accentPill) { onToggleBlur(true) }
            SubpageChip("Performance", !state.blurMaterialEnabled, palette.accentPill) { onToggleBlur(false) }
        }

        Spacer(modifier = Modifier.height(24.pt))

        Text("Motion", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiriaColors.SecondaryText)
        Spacer(modifier = Modifier.height(10.pt))
        Row(horizontalArrangement = Arrangement.spacedBy(10.pt)) {
            SubpageChip("Fluid", !state.reducedMotionEnabled, palette.accentPill) { onToggleReducedMotion(false) }
            SubpageChip("Reduced", state.reducedMotionEnabled, palette.accentPill) { onToggleReducedMotion(true) }
        }

        Spacer(modifier = Modifier.height(26.pt))

        // Settings > 字體 (Font) entry
        MiriaFeatheredPill(
            color = MiriaColors.OptionRow,
            cornerRadius = 18.pt,
            featherRadius = 5.5.dp,
            inset = 1.5.dp,
            contentPadding = PaddingValues(horizontal = 16.pt, vertical = 14.pt),
            modifier = Modifier
                .fillMaxWidth()
                .tactilePress(onClick = onOpenFontSettings)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("字體 / Font", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = MiriaColors.BodyDark)
                    Text("MiSans · ${state.fontWeightSetting.labelZh}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MiriaColors.SecondaryText)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF686770), modifier = Modifier.size(18.pt))
            }
        }

        Spacer(modifier = Modifier.height(12.pt))

        // About & Open-Source / Font Licenses entry
        MiriaFeatheredPill(
            color = MiriaColors.OptionRow,
            cornerRadius = 18.pt,
            featherRadius = 5.5.dp,
            inset = 1.5.dp,
            contentPadding = PaddingValues(horizontal = 16.pt, vertical = 14.pt),
            modifier = Modifier
                .fillMaxWidth()
                .tactilePress(onClick = onOpenAboutLicenses)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("About & Licenses", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = MiriaColors.BodyDark)
                    Text("Fonts: MiSans © Xiaomi · Apache-2.0", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = MiriaColors.SecondaryText)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF686770), modifier = Modifier.size(18.pt))
            }
        }
    }
}

@Composable
fun PrivacySettingsScreen(
    state: MiriaUiState,
    onToggleOnDeviceVoice: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalMiriaPalette.current
    SubpageScaffold(
        title = "Privacy",
        subtitle = "Control what Miria stores on device.",
        onBack = onBack
    ) {
        Text("On-device voice transcription", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiriaColors.SecondaryText)
        Spacer(modifier = Modifier.height(10.pt))
        Row(horizontalArrangement = Arrangement.spacedBy(10.pt)) {
            SubpageChip("Enabled", state.onDeviceVoiceEnabled, palette.accentPill) { onToggleOnDeviceVoice(true) }
            SubpageChip("Off", !state.onDeviceVoiceEnabled, palette.accentPill) { onToggleOnDeviceVoice(false) }
        }

        Spacer(modifier = Modifier.height(24.pt))

        Text("Long-term memory", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiriaColors.SecondaryText)
        Spacer(modifier = Modifier.height(10.pt))
        Row(horizontalArrangement = Arrangement.spacedBy(10.pt)) {
            SubpageChip("Remember", state.memoryEnabled, palette.accentPill) { onToggleMemory(true) }
            SubpageChip("Paused", !state.memoryEnabled, palette.accentPill) { onToggleMemory(false) }
        }
    }
}

@Composable
fun LanguageSettingsScreen(
    selectedLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalMiriaPalette.current
    val languages = listOf("English", "繁體中文", "简体中文", "日本語", "한국어")

    SubpageScaffold(
        title = "Language",
        subtitle = "Preferred display and assistant language.",
        onBack = onBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.pt)) {
            languages.forEach { lang ->
                val isSelected = lang == selectedLanguage
                MiriaFeatheredPill(
                    color = if (isSelected) palette.accentPill.copy(alpha = 0.72f) else MiriaColors.OptionRow,
                    cornerRadius = 18.pt,
                    featherRadius = 6.dp,
                    inset = 1.5.dp,
                    contentPadding = PaddingValues(horizontal = 16.pt, vertical = 13.pt),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePress(onClick = { onSelectLanguage(lang) })
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang,
                            fontSize = 16.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = MiriaColors.BodyDark
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MiriaColors.BodyDark,
                                modifier = Modifier.size(18.pt)
                            )
                        }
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1F1C2E).copy(alpha = 0.22f))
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
                .padding(horizontal = 28.pt)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .clip(RoundedCornerShape(30.pt))
                .background(Color.White)
                .border(1.dp, Color(0xFFECEAF3), RoundedCornerShape(30.pt))
                .padding(horizontal = 22.pt, vertical = 24.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Sign out of Miria?",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.015).em,
                color = MiriaColors.BodyDark
            )
            Spacer(modifier = Modifier.height(8.pt))
            Text(
                text = "This UI prototype runs locally with in-memory demo state.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MiriaColors.SecondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.pt))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.pt)
            ) {
                MiriaFeatheredPill(
                    color = MiriaColors.OptionRow,
                    cornerRadius = 22.pt,
                    featherRadius = 5.dp,
                    inset = 1.5.dp,
                    contentPadding = PaddingValues(vertical = 12.pt),
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(onClick = onDismiss)
                ) {
                    Text("Cancel", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = MiriaColors.BodyDark)
                }
                MiriaFeatheredPill(
                    color = MiriaColors.HangupPink.copy(alpha = 0.85f),
                    cornerRadius = 22.pt,
                    featherRadius = 5.dp,
                    inset = 1.5.dp,
                    contentPadding = PaddingValues(vertical = 12.pt),
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(onClick = onConfirm)
                ) {
                    Text("Sign out", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2B0E17))
                }
            }
        }
    }
}

@Composable
private fun SubpageInfoRow(label: String, value: String) {
    MiriaFeatheredPill(
        color = MiriaColors.OptionRow,
        cornerRadius = 18.pt,
        featherRadius = 5.5.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 16.pt, vertical = 14.pt),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, color = MiriaColors.BodyDark)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MiriaColors.SecondaryText)
        }
    }
}

@Composable
private fun SubpageChip(
    label: String,
    selected: Boolean,
    selectedFill: Color,
    onClick: () -> Unit
) {
    MiriaFeatheredPill(
        color = if (selected) selectedFill else MiriaColors.ChipUnselected,
        featherRadius = 5.5.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 16.pt, vertical = 10.pt),
        modifier = Modifier.tactilePress(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MiriaColors.BodyDark
        )
    }
}
