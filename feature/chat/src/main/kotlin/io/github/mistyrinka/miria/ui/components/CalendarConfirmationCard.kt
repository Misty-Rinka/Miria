package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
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
import io.github.mistyrinka.miria.core.model.PendingCalendarEvent
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun CalendarConfirmationCard(
    draft: PendingCalendarEvent,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalMiriaDark.current
    val font = LocalMiriaFontFamily.current
    val palette = LocalMiriaPalette.current
    val surface = if (dark) Color(0xFF1A1E29) else Color.White.copy(alpha = 0.94f)
    val border = if (dark) Color(0xFF31384B) else Color(0xFFE3E7F2)
    val accent = if (dark) Color(0xFF9EB4FF) else Color(0xFF4F6BFF)
    val zone = ZoneId.systemDefault()
    val startZdt = Instant.ofEpochMilli(draft.startMs).atZone(zone)
    val endZdt = Instant.ofEpochMilli(draft.endMs).atZone(zone)
    val timeLabel = if (draft.allDay) {
        startZdt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd")) + " · " + stringResource(R.string.calendar_confirm_all_day)
    } else {
        startZdt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm")) + " – " + endZdt.format(DateTimeFormatter.ofPattern("HH:mm"))
    }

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
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.calendar_confirm_badge),
                fontFamily = font,
                fontSize = 12.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = accent
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = draft.title,
            fontFamily = font,
            fontSize = 16.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = timeLabel,
            fontFamily = font,
            fontSize = 13.sp,
            color = MiriaColors.SecondaryText
        )
        if (draft.location.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MiriaColors.SecondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = draft.location,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (draft.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = draft.notes,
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
                    .clickable(onClick = onCancel)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.calendar_confirm_cancel),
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
                    .clickable(onClick = onConfirm)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.calendar_confirm_accept),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = if (dark) Color.White else accent
                )
            }
        }
    }
}
