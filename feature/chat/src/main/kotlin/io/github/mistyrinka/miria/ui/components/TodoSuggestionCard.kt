package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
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
import io.github.mistyrinka.miria.core.model.PendingTodoSuggestion
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun TodoSuggestionCard(
    suggestion: PendingTodoSuggestion,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalMiriaDark.current
    val font = LocalMiriaFontFamily.current
    val surface = if (dark) Color(0xFF1A1E29) else Color.White.copy(alpha = 0.94f)
    val border = if (dark) Color(0xFF31384B) else Color(0xFFE3E7F2)
    val accent = if (dark) Color(0xFF9EB4FF) else Color(0xFF4F6BFF)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surface)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (suggestion.sourceApp.isNotBlank()) {
                    stringResource(R.string.notif_suggest_badge_app, suggestion.sourceApp)
                } else {
                    stringResource(R.string.notif_suggest_badge)
                },
                fontFamily = font,
                fontSize = 12.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = accent
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = suggestion.title,
            fontFamily = font,
            fontSize = 15.5.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (suggestion.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = suggestion.notes,
                fontFamily = font,
                fontSize = 12.5.sp,
                color = MiriaColors.SecondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.notif_suggest_dismiss),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.SecondaryText
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = if (dark) 0.22f else 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onAccept)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.notif_suggest_accept),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = if (dark) Color.White else accent
                )
            }
        }
    }
}
