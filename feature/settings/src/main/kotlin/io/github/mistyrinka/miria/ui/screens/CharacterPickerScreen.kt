package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun CharacterPickerScreen(
    selected: MiriaCharacterPalette,
    onSelect: (MiriaCharacterPalette) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val row1 = MiriaPalettes.PickerOrder.take(3)
    val row2 = MiriaPalettes.PickerOrder.drop(3).take(3)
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
                .padding(top = statusTop + 16.dp)
        ) {
            io.github.mistyrinka.miria.ui.components.MiriaBackButton(
                onClick = onDone,
                modifier = Modifier.padding(start = 24.dp, bottom = 12.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 19.pt)
                    .height(222.pt)
                    .featheredBackground(
                        color = selected.tileColor,
                        cornerRadius = 68.pt,
                        featherRadius = 8.dp,
                        inset = 3.dp
                    )
                    .clip(RoundedCornerShape(68.pt)),
                contentAlignment = Alignment.Center
            ) {
                PlaceholderAvatar(
                    palette = selected,
                    cropLeft = false,
                    fadeBottom = true,
                    fadeColor = selected.bgMid,
                    scale = 1.06f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(32.pt))

            Text(
                text = stringResource(R.string.drawer_character),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.BodyDark,
                modifier = Modifier.padding(horizontal = 24.pt)
            )

            Spacer(modifier = Modifier.height(16.pt))

            CharacterTileRow(
                items = row1,
                selectedId = selected.id,
                onSelect = onSelect
            )

            Spacer(modifier = Modifier.height(18.pt))

            CharacterTileRow(
                items = row2,
                selectedId = selected.id,
                onSelect = onSelect
            )

            Spacer(modifier = Modifier.height(16.pt))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.pt),
                horizontalArrangement = Arrangement.spacedBy(10.pt)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.pt)
                        .featheredBackground(
                            color = MiriaPalettes.CallPink.tileColor.copy(alpha = 0.72f),
                            cornerRadius = 30.pt,
                            featherRadius = 6.dp,
                            inset = 2.dp
                        )
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        MiriaFeatheredPill(
            color = selected.buttonAccent,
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
                text = stringResource(R.string.done),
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
private fun CharacterTileRow(
    items: List<MiriaCharacterPalette>,
    selectedId: String,
    onSelect: (MiriaCharacterPalette) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.pt),
        horizontalArrangement = Arrangement.spacedBy(10.pt)
    ) {
        items.forEach { item ->
            val isSelected = item.id == selectedId
            Column(
                modifier = Modifier
                    .weight(1f)
                    .tactilePress(onClick = { onSelect(item) }),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.pt)
                        .featheredBackground(
                            color = item.tileColor,
                            cornerRadius = 32.pt,
                            featherRadius = 6.dp,
                            inset = 2.5.dp
                        )
                        .clip(RoundedCornerShape(32.pt)),
                    contentAlignment = Alignment.Center
                ) {
                    PlaceholderAvatar(
                        palette = item,
                        cropLeft = false,
                        fadeBottom = true,
                        fadeColor = item.bgLower,
                        scale = 1.04f,
                        modifier = Modifier.size(110.pt)
                    )
                }

                Spacer(modifier = Modifier.height(8.pt))

                if (isSelected) {
                    MiriaFeatheredPill(
                        color = item.buttonAccent.copy(alpha = 0.85f),
                        featherRadius = 4.dp,
                        inset = 1.dp,
                        contentPadding = PaddingValues(horizontal = 10.pt, vertical = 3.pt)
                    ) {
                        Text(
                            text = item.name,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MiriaColors.BodyDark,
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        text = item.name,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = MiriaColors.BodyDark,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = 3.pt)
                    )
                }
            }
        }
    }
}
