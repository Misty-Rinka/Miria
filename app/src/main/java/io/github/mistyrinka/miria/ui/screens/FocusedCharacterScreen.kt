package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaInputRow
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun FocusedCharacterScreen(
    previousLine: String,
    currentReply: String,
    inputText: String,
    onInputChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onPlusClick: () -> Unit,
    onMicOrSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMiriaPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.focusedBackgroundBrush())
    ) {
        // Top-left chevron down (spec: x 23..38 pt, y 79..88 pt)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.pt, top = 70.pt)
                .size(32.pt)
                .tactilePress(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Back to chat",
                tint = MiriaColors.BodyDark,
                modifier = Modifier.size(26.pt)
            )
        }

        // Large centred placeholder character (eyes around y 294..321 pt, fades ~470..490 pt)
        PlaceholderAvatar(
            palette = palette,
            cropLeft = false,
            fadeBottom = true,
            fadeColor = Color.White,
            scale = 1.08f,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 138.pt)
                .size(width = 330.pt, height = 350.pt)
        )

        // Centered dialogue lines (previous y ~608 pt, current y ~640 pt)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 602.pt, start = 28.pt, end = 28.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = previousLine,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 15.5.sp,
                letterSpacing = (-0.015).em,
                color = MiriaColors.FocusedPrevious,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.pt))

            Text(
                text = currentReply,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.FocusedReply,
                textAlign = TextAlign.Center
            )
        }

        // Bottom input row with theme-tinted mic
        MiriaInputRow(
            value = inputText,
            onValueChange = onInputChange,
            onPlusClick = onPlusClick,
            onMicOrSendClick = onMicOrSendClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 38.pt)
        )
    }
}
