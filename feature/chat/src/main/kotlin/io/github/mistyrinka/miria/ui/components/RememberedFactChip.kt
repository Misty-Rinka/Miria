package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.RememberedFactNotice
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun RememberedFactChip(
    notice: RememberedFactNotice,
    onEdit: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiriaColors.ChipUnselected)
            .border(1.dp, MiriaColors.BodyDark.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.BookmarkAdded,
            contentDescription = null,
            tint = MiriaColors.BodyDark,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.memory_chip_remembered_prefix),
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark
        )
        Text(
            text = notice.content,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            color = MiriaColors.BodyDark.copy(alpha = 0.58f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.memory_chip_edit),
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.BodyDark,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onEdit)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
        Text(
            text = stringResource(R.string.memory_chip_undo),
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.BodyDark.copy(alpha = 0.58f),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onUndo)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
