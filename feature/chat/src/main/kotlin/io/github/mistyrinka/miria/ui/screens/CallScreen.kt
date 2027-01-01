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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.ui.components.MiriaCallInputRow
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun CallScreen(
    timerText: String,
    calleeName: String,
    calleeNumber: String,
    statusText: String,
    messages: List<ChatMessage>,
    inputText: String,
    onInputChange: (String) -> Unit,
    onHangUp: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    simulatedImeBottom: Dp = 0.dp
) {
    val callPalette = MiriaPalettes.CallPink
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val liveImeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val imeBottom = maxOf(liveImeBottom, simulatedImeBottom)
    val inputBottomPadding = if (imeBottom > 0.dp) imeBottom + 12.dp else maxOf(navBottom + 16.dp, 38.pt)

    val imeBottomPx = with(density) { imeBottom.toPx() }
    LaunchedEffect(messages.size, imeBottomPx > 0f) {
        if (imeBottomPx > 0f) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(callPalette.chatBackground())
    ) {
        // Left-cropped character extending seamlessly behind status bar (y = 0)
        PlaceholderAvatar(
            palette = callPalette,
            cropLeft = true,
            fadeBottom = true,
            fadeColor = Color.White,
            scale = 1.04f,
            verticalCenterFraction = 0.56f,
            modifier = Modifier
                .offset(x = (-10).pt, y = 0.dp)
                .size(width = 230.pt, height = 260.pt)
        )

        io.github.mistyrinka.miria.ui.components.MiriaBackButton(
            onClick = onHangUp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = statusTop + 16.dp)
        )

        // Right call header respecting status bar inset
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = maxOf(statusTop + 62.dp, 114.pt), end = 42.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timerText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Normal,
                fontSize = 33.sp,
                letterSpacing = 0.06.em,
                color = Color(0xFF281A27)
            )
            Spacer(modifier = Modifier.height(6.pt))
            Text(
                text = calleeName,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (-0.015).em,
                color = Color(0xFF211622)
            )
            Spacer(modifier = Modifier.height(2.pt))
            Text(
                text = calleeNumber,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = Color(0xFF4F3E4F)
            )
            Spacer(modifier = Modifier.height(3.pt))
            Text(
                text = statusText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF281B29)
            )
        }

        // Live call transcript
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 326.pt, bottom = inputBottomPadding + 66.pt)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(18.pt)
        ) {
            messages.forEachIndexed { index, msg ->
                if (index == 3) {
                    Text(
                        text = "Transcribed by AI · May differ in places",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = Color(0xFF6B6970),
                        modifier = Modifier.padding(start = 22.pt, top = 4.pt)
                    )
                }

                if (msg.isCallee) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.pt),
                        horizontalAlignment = Alignment.End
                    ) {
                        msg.speakerLabel?.let { label ->
                            Text(
                                text = label,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MiriaColors.CalleeLabel,
                                modifier = Modifier.padding(end = 6.pt, bottom = 4.pt)
                            )
                        }
                        MiriaFeatheredPill(
                            color = MiriaColors.CalleeBubble,
                            featherRadius = 5.5.dp,
                            inset = 1.5.dp,
                            contentPadding = PaddingValues(horizontal = 16.pt, vertical = 9.pt)
                        ) {
                            Text(
                                text = msg.text,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                letterSpacing = (-0.015).em,
                                color = Color(0xFF533F47)
                            )
                        }
                    }
                } else if (msg.blurredTail != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.pt),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg.text + " ",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyText
                        )
                        Text(
                            text = msg.blurredTail.orEmpty(),
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = MiriaColors.BodyText,
                            modifier = Modifier
                                .alpha(0.32f)
                                .blur(4.dp)
                        )
                    }
                } else {
                    ChatMessageItem(message = msg, animate = false)
                }
            }
        }

        // Bottom call controls riding above soft keyboard
        MiriaCallInputRow(
            value = inputText,
            onValueChange = onInputChange,
            onHangUp = onHangUp,
            onSend = onSend,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = inputBottomPadding)
        )
    }
}
