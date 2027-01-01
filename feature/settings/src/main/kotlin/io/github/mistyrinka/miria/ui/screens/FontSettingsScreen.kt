package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun FontSettingsScreen(
    selectedSetting: MiriaFontWeightSetting,
    onSelectSetting: (MiriaFontWeightSetting) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiriaPalette.current
    val fontFamily = LocalMiriaFontFamily.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = maxOf(statusTop + 12.dp, 54.pt),
                    start = 20.pt,
                    end = 20.pt,
                    bottom = navBottom + 96.pt
                )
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

            Spacer(modifier = Modifier.height(18.pt))

            Text(
                text = stringResource(R.string.font_title),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.Bold),
                fontSize = 27.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.BodyDark
            )
            Spacer(modifier = Modifier.height(4.pt))
            Text(
                text = stringResource(R.string.font_subtitle),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.Medium),
                fontSize = 14.sp,
                color = MiriaColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(20.pt))

            // Live typography preview card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .featheredBackground(
                        color = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF1E2230) else palette.bgMid.copy(alpha = 0.65f),
                        cornerRadius = 32.pt,
                        featherRadius = 7.dp,
                        inset = 2.dp
                    )
                    .clip(RoundedCornerShape(32.pt))
                    .padding(horizontal = 20.pt, vertical = 18.pt)
            ) {
                AnimatedContent(
                    targetState = selectedSetting,
                    transitionSpec = {
                        fadeIn(tween(220, easing = MiriaMotion.Easing)) togetherWith
                            fadeOut(tween(180, easing = MiriaMotion.Easing))
                    },
                    label = "fontPreview"
                ) { current ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.pt)) {
                        Text(
                            text = "Miria · 個人 AI 助理",
                            fontFamily = fontFamily,
                            fontWeight = miriaWeight(FontWeight.Bold),
                            fontSize = 19.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyDark
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            MiriaFeatheredPill(
                                color = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF2A2E3C) else Color.White.copy(alpha = 0.85f),
                                featherRadius = 5.dp,
                                inset = 1.dp,
                                contentPadding = PaddingValues(horizontal = 14.pt, vertical = 8.pt)
                            ) {
                                Text(
                                    text = "幫我找濟州島的海景民宿",
                                    fontFamily = fontFamily,
                                    fontWeight = miriaWeight(FontWeight.Medium),
                                    fontSize = 15.sp,
                                    color = MiriaColors.BodyDark
                                )
                            }
                        }
                        Text(
                            text = "Sea House. It’s $128 a night. (${current.labelZh} / ${current.labelEn})",
                            fontFamily = fontFamily,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            fontSize = 15.sp,
                            color = MiriaColors.BodyText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.pt))

            // Follow System row
            val isFollowSystem = selectedSetting == MiriaFontWeightSetting.FOLLOW_SYSTEM
            MiriaFeatheredPill(
                color = if (isFollowSystem) (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) palette.buttonAccent else palette.buttonAccent.copy(alpha = 0.78f)) else MiriaColors.OptionRow,
                cornerRadius = 18.pt,
                featherRadius = 6.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 16.pt, vertical = 14.pt),
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(onClick = { onSelectSetting(MiriaFontWeightSetting.FOLLOW_SYSTEM) })
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.font_follow_system),
                            fontFamily = fontFamily,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            fontSize = 16.sp,
                            color = MiriaColors.BodyDark
                        )
                        Text(
                            text = stringResource(R.string.font_follow_system_desc),
                            fontFamily = fontFamily,
                            fontWeight = miriaWeight(FontWeight.Normal),
                            fontSize = 12.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                    if (isFollowSystem) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MiriaColors.BodyDark,
                            modifier = Modifier.size(18.pt)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.pt))

            Text(
                text = stringResource(R.string.font_weight_levels),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.Medium),
                fontSize = 14.sp,
                color = MiriaColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(10.pt))

            // 5 static MiSans weight levels
            Column(verticalArrangement = Arrangement.spacedBy(9.pt)) {
                MiriaFontWeightSetting.ManualLevels.forEach { level ->
                    val selected = selectedSetting == level
                    MiriaFeatheredPill(
                        color = if (selected) (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) palette.buttonAccent else palette.buttonAccent.copy(alpha = 0.78f)) else MiriaColors.OptionRow,
                        cornerRadius = 16.pt,
                        featherRadius = 5.5.dp,
                        inset = 1.5.dp,
                        contentPadding = PaddingValues(horizontal = 16.pt, vertical = 11.pt),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePress(onClick = { onSelectSetting(level) })
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${level.labelZh}  ·  ${level.labelEn}",
                                fontFamily = fontFamily,
                                fontWeight = when (level) {
                                    MiriaFontWeightSetting.LIGHT -> FontWeight.Light
                                    MiriaFontWeightSetting.REGULAR -> FontWeight.Normal
                                    MiriaFontWeightSetting.MEDIUM -> FontWeight.Medium
                                    MiriaFontWeightSetting.SEMIBOLD -> FontWeight.SemiBold
                                    MiriaFontWeightSetting.BOLD -> FontWeight.Bold
                                    else -> FontWeight.Medium
                                },
                                fontSize = 15.5.sp,
                                color = MiriaColors.BodyDark
                            )
                            if (selected) {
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

        MiriaFeatheredPill(
            color = palette.buttonAccent,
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
                .tactilePress(onClick = onBack)
        ) {
            Text(
                text = stringResource(R.string.done),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                fontSize = 17.sp,
                letterSpacing = (-0.015).em,
                color = MiriaColors.BodyDark
            )
        }
    }
}
