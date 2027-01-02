/*
 * Settings UI layout components adapted from Eta (https://github.com/Mangi-11/Eta)
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 * Original structure: SmallTitle, SettingsGroupCard, ArrowPreference, BasicComponent.
 */
package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors

@Composable
fun EtaSmallTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    Text(
        text = text,
        fontFamily = font,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = MiriaColors.SecondaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun EtaSettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
fun EtaGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = MiriaColors.Hairline
    )
}

@Composable
fun EtaArrowPreference(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MiriaColors.BodyDark,
    endLabel: String? = null,
    onClick: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontFamily = font,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                color = MiriaColors.BodyDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!endLabel.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = endLabel,
                fontFamily = font,
                fontSize = 13.sp,
                color = MiriaColors.SecondaryText
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MiriaColors.SecondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun EtaBasicComponent(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    rightText: String? = null,
    onClick: (() -> Unit)? = null
) {
    val font = LocalMiriaFontFamily.current
    val baseModifier = Modifier
        .fillMaxWidth()
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(horizontal = 16.dp, vertical = 14.dp)
    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MiriaColors.BodyDark, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = font,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                color = MiriaColors.BodyDark
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText
                )
            }
        }
        if (!rightText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = rightText,
                fontFamily = font,
                fontSize = 13.sp,
                color = MiriaColors.SecondaryText
            )
        }
    }
}
