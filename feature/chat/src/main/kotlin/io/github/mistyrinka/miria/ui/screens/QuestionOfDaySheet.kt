package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun QuestionOfDaySheet(
    onDismiss: () -> Unit,
    onSelectOption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.00f to Color(0xFFF7E4F3),
                    0.22f to Color(0xFFEEEBF8),
                    0.45f to Color(0xFFF8F7FC),
                    1.00f to MiriaColors.Canvas
                )
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = maxOf(statusTop + 86.dp, 138.pt), end = 52.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "31",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Normal,
                fontSize = 44.sp,
                color = Color(0xFFA2A0AE)
            )
            Text(
                text = "Dec · Thursday",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = Color(0xFFA8A6B2)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.pt)
                .padding(top = 294.pt)
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 36.pt, topEnd = 36.pt))
                .background(MiriaColors.Sheet)
                .border(
                    width = 1.dp,
                    color = Color(0xFFECEAF3),
                    shape = RoundedCornerShape(topStart = 36.pt, topEnd = 36.pt)
                )
                .padding(horizontal = 20.pt)
                .padding(bottom = navBottom),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.pt))

            Box(
                modifier = Modifier
                    .size(width = 56.pt, height = 4.pt)
                    .clip(CircleShape)
                    .background(Color(0xFFC8C7CE))
            )

            Spacer(modifier = Modifier.height(14.pt))

            Box(modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color(0xFF3E3D45),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(20.pt)
                        .tactilePress(onClick = onDismiss)
                )

                Text(
                    text = stringResource(R.string.drawer_qotd_label),
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.align(Alignment.Center)
                )

                MiriaFeatheredPill(
                    color = Color(0xFFECEBF2),
                    featherRadius = 5.dp,
                    inset = 1.dp,
                    contentPadding = PaddingValues(horizontal = 10.pt, vertical = 5.pt),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Text(
                        text = "+10 C",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.pt))

            Box(
                modifier = Modifier
                    .size(width = 196.pt, height = 140.pt)
                    .featheredBackground(
                        color = Color(0xFFF3CAE0),
                        cornerRadius = 38.pt,
                        featherRadius = 7.dp,
                        inset = 3.dp
                    )
                    .clip(RoundedCornerShape(38.pt)),
                contentAlignment = Alignment.Center
            ) {
                PlaceholderAvatar(
                    palette = MiriaPalettes.NoonNap,
                    cropLeft = false,
                    fadeBottom = true,
                    fadeColor = Color(0xFFF5D8E9),
                    scale = 1.05f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(20.pt))

            Text(
                text = stringResource(R.string.qotd_question),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.BodyDark,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.pt))

            Text(
                text = stringResource(R.string.qotd_helper),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = Color(0xFF6B6A72),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.pt))

            QuestionOptionRow(
                letter = "A",
                label = stringResource(R.string.qotd_option_a),
                onClick = { onSelectOption("Find a café nearby") }
            )

            Spacer(modifier = Modifier.height(14.pt))

            QuestionOptionRow(
                letter = "B",
                label = stringResource(R.string.qotd_option_b),
                onClick = { onSelectOption("Finish one task") }
            )

            Spacer(modifier = Modifier.height(24.pt))

            Text(
                text = stringResource(R.string.later),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = Color(0xFF6E6D76),
                modifier = Modifier.tactilePress(onClick = onDismiss)
            )
        }
    }
}

@Composable
private fun QuestionOptionRow(
    letter: String,
    label: String,
    onClick: () -> Unit
) {
    MiriaFeatheredPill(
        color = MiriaColors.OptionRow,
        cornerRadius = 18.pt,
        featherRadius = 6.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 14.pt, vertical = 11.pt),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.pt)
            .tactilePress(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.pt)
                        .clip(CircleShape)
                        .background(MiriaColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MiriaColors.BodyDark
                    )
                }
                Spacer(modifier = Modifier.width(12.pt))
                Text(
                    text = label,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyDark
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF686770),
                modifier = Modifier.size(18.pt)
            )
        }
    }
}
