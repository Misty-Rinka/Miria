package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    modifier: Modifier = Modifier,
    simulatedImeBottom: Dp = 0.dp
) {
    val palette = LocalMiriaPalette.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val liveImeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val imeBottom = maxOf(liveImeBottom, simulatedImeBottom)
    val inputBottomPadding = if (imeBottom > 0.dp) imeBottom + 12.dp else maxOf(navBottom + 16.dp, 38.pt)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.focusedBackgroundBrush())
    ) {
        // Large centred placeholder character extending smoothly behind status bar with zero cut
        PlaceholderAvatar(
            palette = palette,
            cropLeft = false,
            fadeBottom = true,
            fadeColor = Color.White,
            scale = 1.06f,
            verticalCenterFraction = 0.62f,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = 393.pt, height = 490.pt)
        )

        // Top-left chevron down respecting status bar inset
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.pt, top = maxOf(statusTop + 16.dp, 70.pt))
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

        // Centered dialogue lines (shift upward smoothly if keyboard is open)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = inputBottomPadding + 148.pt, start = 28.pt, end = 28.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = previousLine,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 15.5.sp,
                letterSpacing = (-0.015).em,
                color = MiriaColors.FocusedPrevious,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.pt))

            Text(
                text = currentReply,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.FocusedReply,
                textAlign = TextAlign.Center
            )
        }

        // Bottom input row riding smoothly above soft keyboard
        MiriaInputRow(
            value = inputText,
            onValueChange = onInputChange,
            onPlusClick = onPlusClick,
            onMicOrSendClick = onMicOrSendClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = inputBottomPadding)
        )
    }
}
