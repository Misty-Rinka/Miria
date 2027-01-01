package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun MiriaInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    onPlusClick: () -> Unit,
    onMicOrSendClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.input_placeholder)
) {
    val palette = LocalMiriaPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.pt),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // '+' feathered circle (48 pt) -> opens Attachment Sheet
        Box(
            modifier = Modifier
                .size(48.pt)
                .tactilePress(onClick = onPlusClick)
                .featheredBackground(
                    color = MiriaColors.InputFill,
                    cornerRadius = 999.dp,
                    featherRadius = 6.dp,
                    inset = 2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Attach",
                tint = MiriaColors.BodyDark,
                modifier = Modifier.size(22.pt)
            )
        }

        Spacer(modifier = Modifier.width(14.pt))

        // Main feathered pill (height 48 pt, fills remaining width)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.pt)
                .featheredBackground(
                    color = MiriaColors.InputFill,
                    cornerRadius = 999.dp,
                    featherRadius = 6.dp,
                    inset = 2.dp
                )
                .padding(start = 18.pt, end = 6.pt),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontFamily = LocalMiriaFontFamily.current,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            fontSize = 16.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.Placeholder,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        cursorBrush = SolidColor(palette.micStroke),
                        textStyle = TextStyle(
                            fontFamily = LocalMiriaFontFamily.current,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            fontSize = 16.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Theme-tinted feathered mic / send button inside pill right
                Box(
                    modifier = Modifier
                        .size(38.pt)
                        .tactilePress(onClick = onMicOrSendClick)
                        .featheredBackground(
                            color = palette.micGlow,
                            cornerRadius = 999.dp,
                            featherRadius = 6.dp,
                            inset = 2.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (value.isBlank()) Icons.Rounded.Mic else Icons.Rounded.ArrowUpward,
                        contentDescription = if (value.isBlank()) "Voice" else "Send",
                        tint = palette.micStroke,
                        modifier = Modifier.size(20.pt)
                    )
                }
            }
        }
    }
}

@Composable
fun MiriaCallInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    onHangUp: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.pt),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pink feathered hang-up circle (~50 pt)
        Box(
            modifier = Modifier
                .size(50.pt)
                .tactilePress(onClick = onHangUp)
                .featheredBackground(
                    color = MiriaColors.HangupPink,
                    cornerRadius = 999.dp,
                    featherRadius = 7.dp,
                    inset = 2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CallEnd,
                contentDescription = "Hang up",
                tint = Color(0xFF2B0E17),
                modifier = Modifier.size(22.pt)
            )
        }

        Spacer(modifier = Modifier.width(12.pt))

        // Message Miria only pill
        MiriaFeatheredPill(
            color = MiriaColors.InputFill,
            modifier = Modifier
                .weight(1f)
                .height(48.pt),
            featherRadius = 6.dp,
            inset = 2.dp,
            contentPadding = PaddingValues(start = 18.pt, end = 12.pt),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = stringResource(R.string.call_input_placeholder),
                            fontFamily = LocalMiriaFontFamily.current,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            fontSize = 16.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.Placeholder
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = LocalMiriaFontFamily.current,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            fontSize = 16.sp,
                            color = MiriaColors.BodyDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.pt)
                        .tactilePress(onClick = onSend),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Send",
                        tint = Color(0xFF4C4B52),
                        modifier = Modifier.size(20.pt)
                    )
                }
            }
        }
    }
}
