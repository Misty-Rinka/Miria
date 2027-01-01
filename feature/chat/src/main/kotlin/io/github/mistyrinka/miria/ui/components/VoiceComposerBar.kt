package io.github.mistyrinka.miria.ui.components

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.VoiceRecorderUiState
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun VoiceComposerBar(
    recorder: VoiceRecorderUiState,
    onCancel: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val barFactors = listOf(0.35f, 0.72f, 1.0f, 0.65f, 0.85f, 0.48f, 0.78f, 0.42f)
    val level = recorder.amplitude.coerceIn(0.15f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MiriaColors.Card)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (recorder.partialTranscript.isNotBlank()) {
            Text(
                text = recorder.partialTranscript,
                fontFamily = font,
                fontSize = 14.sp,
                color = MiriaColors.BodyDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Restrained waveform level bars
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (dark) Color(0xFFFF8A80) else Color(0xFFD93025))
                )
                Spacer(Modifier.width(4.dp))
                barFactors.forEach { f ->
                    val h = (6f + 16f * f * level).dp
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(h)
                            .clip(CircleShape)
                            .background(if (dark) Color(0xFFA8C7FA) else Color(0xFF425573))
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.voice_slide_to_cancel),
                    fontFamily = font,
                    fontSize = 12.sp,
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                        .clickable(onClick = onFinish)
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.voice_send_now),
                        fontFamily = font,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = if (dark) Color(0xFF161920) else Color.White
                    )
                }
            }
        }
    }
}
