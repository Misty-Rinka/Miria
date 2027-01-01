package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun AboutLicensesScreen(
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
                .verticalScroll(rememberScrollState())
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
                text = stringResource(R.string.display_about_title),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.Bold),
                fontSize = 27.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.BodyDark
            )
            Spacer(modifier = Modifier.height(4.pt))
            Text(
                text = stringResource(R.string.about_subtitle),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.Medium),
                fontSize = 14.sp,
                color = MiriaColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(22.pt))

            MiriaFeatheredPill(
                color = palette.buttonAccent.copy(alpha = 0.45f),
                cornerRadius = 22.pt,
                featherRadius = 6.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 18.pt, vertical = 16.pt),
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.pt)) {
                    Text(
                        text = "Fonts: MiSans © Xiaomi",
                        fontFamily = fontFamily,
                        fontWeight = miriaWeight(FontWeight.Bold),
                        fontSize = 17.sp,
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = "This app embeds the official unmodified Xiaomi MiSans font family under the MiSans Font Intellectual Property License Agreement (MiSans字体知识产权许可协议). Free for commercial and non-commercial use in software; font files are neither modified nor redistributed standalone.",
                        fontFamily = fontFamily,
                        fontWeight = miriaWeight(FontWeight.Normal),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = MiriaColors.BodyText
                    )
                    Text(
                        text = "Official source: https://hyperos.mi.com/font/",
                        fontFamily = fontFamily,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.pt))

            MiriaFeatheredPill(
                color = MiriaColors.OptionRow,
                cornerRadius = 22.pt,
                featherRadius = 6.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 18.pt, vertical = 16.pt),
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.pt)) {
                    Text(
                        text = "Miria App · GNU GPL v3.0",
                        fontFamily = fontFamily,
                        fontWeight = miriaWeight(FontWeight.Bold),
                        fontSize = 16.sp,
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = "Copyright 2027 James Luo (Misty-Rinka). Licensed under the GNU General Public License v3.0. Includes model-list handling adapted from Mangi-11/Eta (GPL-3.0, Copyright © 2026 蛮吉). Built with Kotlin, Jetpack Compose, and AndroidX DataStore.",
                        fontFamily = fontFamily,
                        fontWeight = miriaWeight(FontWeight.Normal),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = MiriaColors.BodyText
                    )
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
