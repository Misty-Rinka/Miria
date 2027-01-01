package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.model.SummarySettings
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun SummarySettingsScreen(
    settings: SummarySettings,
    onUpdate: (SummarySettings) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    previewPalette: MiriaCharacterPalette = MiriaPalettes.SummaryLavender
) {
    val selectedFill = MiriaColors.ChipSelectedPurple
    val unselectedFill = MiriaColors.ChipUnselected
    val previewTextColor = if (settings.textColor == "White") Color.White else MiriaColors.StatusEvent
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = maxOf(statusTop + 12.dp, 60.pt))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.pt)
                    .height(264.pt)
                    .featheredBackground(
                        color = previewPalette.bgTop,
                        cornerRadius = 68.pt,
                        featherRadius = 8.dp,
                        inset = 3.dp
                    )
                    .clip(RoundedCornerShape(68.pt))
            ) {
                PlaceholderAvatar(
                    palette = previewPalette,
                    cropLeft = true,
                    fadeBottom = true,
                    fadeColor = previewPalette.bgLower,
                    verticalCenterFraction = 0.50f,
                    modifier = Modifier
                        .offset(x = (-10).pt, y = 18.pt)
                        .size(width = 210.pt, height = 210.pt)
                )

                if (settings.content != "Off") {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 26.pt),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.pt),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "12.31",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = if (settings.textColor == "White") Color.White.copy(alpha = 0.85f) else MiriaColors.StatusTime
                            )
                            Text(
                                text = "Thu",
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = previewTextColor
                            )
                        }
                        Spacer(modifier = Modifier.height(6.pt))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                    append("Moonrise ")
                                }
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                    append("8:15 PM")
                                }
                            },
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 15.sp,
                            letterSpacing = (-0.015).em,
                            color = previewTextColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.pt))

            Column(modifier = Modifier.padding(horizontal = 24.pt)) {
                Text(
                    text = "Summary",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp,
                    letterSpacing = (-0.02).em,
                    color = MiriaColors.BodyDark
                )
                Spacer(modifier = Modifier.height(4.pt))
                Text(
                    text = "See it right above.",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    color = MiriaColors.SecondaryText
                )

                Spacer(modifier = Modifier.height(22.pt))

                SectionHeader("Content")
                Spacer(modifier = Modifier.height(10.pt))
                Row(horizontalArrangement = Arrangement.spacedBy(8.pt)) {
                    listOf("Priorities", "My day", "Tasks for Miria").forEach { option ->
                        SettingChip(
                            label = option,
                            selected = settings.content == option,
                            selectedFill = selectedFill,
                            unselectedFill = unselectedFill,
                            onClick = { onUpdate(settings.copy(content = option)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.pt))
                SettingChip(
                    label = "Off",
                    selected = settings.content == "Off",
                    selectedFill = selectedFill,
                    unselectedFill = unselectedFill,
                    onClick = { onUpdate(settings.copy(content = "Off")) }
                )

                Spacer(modifier = Modifier.height(22.pt))

                SectionHeader("Layout")
                Spacer(modifier = Modifier.height(10.pt))
                Row(horizontalArrangement = Arrangement.spacedBy(8.pt)) {
                    listOf("Big date", "Big text", "Date pill", "Card").forEach { option ->
                        SettingChip(
                            label = option,
                            selected = settings.layout == option,
                            selectedFill = selectedFill,
                            unselectedFill = unselectedFill,
                            onClick = { onUpdate(settings.copy(layout = option)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.pt))

                SectionHeader("Text color")
                Spacer(modifier = Modifier.height(10.pt))
                Row(horizontalArrangement = Arrangement.spacedBy(10.pt)) {
                    ColorSettingChip(
                        label = "Auto",
                        dotColor = Color(0xFF1A1922),
                        selected = settings.textColor == "Auto",
                        selectedFill = selectedFill,
                        unselectedFill = unselectedFill,
                        onClick = { onUpdate(settings.copy(textColor = "Auto")) }
                    )
                    ColorSettingChip(
                        label = "White",
                        dotColor = Color.White,
                        selected = settings.textColor == "White",
                        selectedFill = selectedFill,
                        unselectedFill = unselectedFill,
                        onClick = { onUpdate(settings.copy(textColor = "White")) }
                    )
                }

                Spacer(modifier = Modifier.height(22.pt))

                SectionHeader("Text size")
                Spacer(modifier = Modifier.height(10.pt))
                Row(horizontalArrangement = Arrangement.spacedBy(8.pt)) {
                    SettingChip(
                        label = "Small",
                        selected = settings.textSize == "Small",
                        selectedFill = selectedFill,
                        unselectedFill = unselectedFill,
                        onClick = { onUpdate(settings.copy(textSize = "Small")) }
                    )
                    SettingChip(
                        label = "Regular",
                        selected = settings.textSize == "Regular",
                        selectedFill = selectedFill,
                        unselectedFill = unselectedFill,
                        onClick = { onUpdate(settings.copy(textSize = "Regular")) }
                    )
                }
            }
        }

        MiriaFeatheredPill(
            color = selectedFill,
            cornerRadius = 27.pt,
            featherRadius = 7.dp,
            inset = 2.dp,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.pt)
                .padding(bottom = maxOf(navBottom + 16.dp, 32.pt))
                .fillMaxWidth()
                .height(54.pt)
                .tactilePress(onClick = onDone)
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
private fun SectionHeader(text: String) {
    Text(
        text = text,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = MiriaColors.SecondaryText
    )
}

@Composable
private fun SettingChip(
    label: String,
    selected: Boolean,
    selectedFill: Color,
    unselectedFill: Color,
    onClick: () -> Unit
) {
    MiriaFeatheredPill(
        color = if (selected) selectedFill else unselectedFill,
        featherRadius = 5.5.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 14.pt, vertical = 9.pt),
        modifier = Modifier.tactilePress(onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 14.5.sp,
            letterSpacing = (-0.01).em,
            color = MiriaColors.BodyDark
        )
    }
}

@Composable
private fun ColorSettingChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    selectedFill: Color,
    unselectedFill: Color,
    onClick: () -> Unit
) {
    MiriaFeatheredPill(
        color = if (selected) selectedFill else unselectedFill,
        featherRadius = 5.5.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 14.pt, vertical = 9.pt),
        modifier = Modifier.tactilePress(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.pt)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(7.pt))
            Text(
                text = label,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 14.5.sp,
                color = MiriaColors.BodyDark
            )
        }
    }
}
