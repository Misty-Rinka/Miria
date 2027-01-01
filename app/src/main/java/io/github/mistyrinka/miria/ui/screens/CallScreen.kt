package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    modifier: Modifier = Modifier
) {
    val callPalette = MiriaPalettes.CallPink

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(callPalette.chatBackgroundBrush())
    ) {
        // Left-cropped character
        PlaceholderAvatar(
            palette = callPalette,
            cropLeft = true,
            fadeBottom = true,
            fadeColor = Color.White,
            modifier = Modifier
                .offset(x = (-10).pt, y = 50.pt)
                .size(width = 215.pt, height = 205.pt)
        )

        // Right call header (timer y 122..152, name y 169..188, status y 193..206)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 114.pt, end = 42.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timerText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Light,
                fontSize = 33.sp,
                letterSpacing = 0.06.em,
                color = Color(0xFF281A27)
            )
            Spacer(modifier = Modifier.height(6.pt))
            Text(
                text = calleeName,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                letterSpacing = (-0.015).em,
                color = Color(0xFF211622)
            )
            Spacer(modifier = Modifier.height(2.pt))
            Text(
                text = calleeNumber,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = Color(0xFF4F3E4F)
            )
            Spacer(modifier = Modifier.height(3.pt))
            Text(
                text = statusText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = Color(0xFF281B29)
            )
        }

        // Live call transcript
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 326.pt, bottom = 104.pt)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.pt)
        ) {
            messages.forEachIndexed { index, msg ->
                if (index == 3) {
                    Text(
                        text = "Transcribed by AI · May differ in places",
                        fontFamily = FontFamily.SansSerif,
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
                                fontWeight = FontWeight.SemiBold,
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
                            fontSize = 16.sp,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyText
                        )
                        Text(
                            text = msg.blurredTail,
                            fontFamily = FontFamily.SansSerif,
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

        // Bottom call controls (hang-up pink circle + Message Miria only)
        MiriaCallInputRow(
            value = inputText,
            onValueChange = onInputChange,
            onHangUp = onHangUp,
            onSend = onSend,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 38.pt)
        )
    }
}
