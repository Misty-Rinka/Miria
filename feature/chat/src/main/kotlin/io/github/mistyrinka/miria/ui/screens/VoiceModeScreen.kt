package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.VoiceConversationPhase
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.ui.components.AppControlConfirmationCard
import io.github.mistyrinka.miria.ui.components.BrowserConfirmationCard
import io.github.mistyrinka.miria.ui.components.McpConfirmationCard
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun VoiceModeScreen(
    state: MiriaUiState,
    phase: VoiceConversationPhase,
    amplitude: Float,
    liveTranscript: String,
    onBargeIn: () -> Unit,
    onEnd: () -> Unit,
    onApproveBrowserAction: () -> Unit = {},
    onDismissBrowserAction: () -> Unit = {},
    onApproveAppControlAction: () -> Unit = {},
    onDismissAppControlAction: () -> Unit = {},
    onApproveMcpAction: () -> Unit = {},
    onDismissMcpAction: () -> Unit = {}
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val bgColor = if (dark) Color(0xFF0E1016) else state.palette.bgTop
    val amp = amplitude.coerceIn(0f, 1f)
    val scale = 1f + amp * 0.08f

    val phaseLabel = when (phase) {
        VoiceConversationPhase.LISTENING -> stringResource(R.string.voice_phase_listening)
        VoiceConversationPhase.THINKING -> stringResource(R.string.voice_phase_thinking)
        VoiceConversationPhase.SPEAKING -> stringResource(R.string.voice_phase_speaking)
        VoiceConversationPhase.AWAITING_CONFIRMATION -> stringResource(R.string.voice_phase_confirm)
        VoiceConversationPhase.IDLE -> stringResource(R.string.voice_phase_ready)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiriaBackButton(onClick = onEnd)
            Text(
                text = stringResource(R.string.voice_mode_title),
                fontFamily = font,
                fontSize = 16.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Spacer(Modifier.size(40.dp))
        }

        Spacer(Modifier.weight(0.7f))

        // Amplitude-reactive centered avatar
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size((210 + (amp * 34)).dp)
                    .clip(CircleShape)
                    .background(
                        if (dark) Color(0xFF8AB4F8).copy(alpha = 0.08f + amp * 0.14f)
                        else Color(0xFF5D76A8).copy(alpha = 0.08f + amp * 0.12f)
                    )
            )
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
            ) {
                PlaceholderAvatar(
                    palette = state.palette,
                    fadeBottom = false,
                    cropLeft = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = phaseLabel,
            fontFamily = font,
            fontSize = 14.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText
        )

        Spacer(Modifier.height(12.dp))

        if (liveTranscript.isNotBlank()) {
            Text(
                text = liveTranscript,
                fontFamily = font,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                color = MiriaColors.BodyDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        Spacer(Modifier.weight(1f))

        // Confirmation cards remain required & visible in voice mode
        state.pendingBrowserConfirmation?.let {
            BrowserConfirmationCard(it, onApproveBrowserAction, {}, onDismissBrowserAction)
        }
        state.pendingAppControlConfirmation?.let {
            AppControlConfirmationCard(it, onApproveAppControlAction, onDismissAppControlAction)
        }
        state.pendingMcpConfirmation?.let {
            McpConfirmationCard(it, onApproveMcpAction, onDismissMcpAction)
        }

        Spacer(Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 26.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MiriaColors.Card)
                    .border(1.dp, MiriaColors.Hairline, CircleShape)
                    .clickable(onClick = onBargeIn)
                    .padding(horizontal = 20.dp, vertical = 13.dp)
            ) {
                Text(
                    text = stringResource(R.string.voice_barge_in),
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF5A2525) else Color(0xFFD93025))
                    .clickable(onClick = onEnd)
                    .padding(horizontal = 24.dp, vertical = 13.dp)
            ) {
                Text(
                    text = stringResource(R.string.voice_end_session),
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = Color.White
                )
            }
        }
    }
}
