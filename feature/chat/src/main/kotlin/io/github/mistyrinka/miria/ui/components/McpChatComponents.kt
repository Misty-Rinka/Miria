package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
import io.github.mistyrinka.miria.core.model.ChatToolChip
import io.github.mistyrinka.miria.core.model.PendingMcpConfirmation
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun McpToolCallChip(
    chip: ChatToolChip,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    var expanded by remember(chip.id) { mutableStateOf(initiallyExpanded) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${chip.serverName} · ${chip.toolName}",
                fontFamily = font,
                fontSize = 12.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(if (expanded) R.string.mcp_chip_collapse else R.string.mcp_chip_expand),
                fontFamily = font,
                fontSize = 11.5.sp,
                color = MiriaColors.SecondaryText
            )
        }
        if (expanded) {
            Text(
                text = "${stringResource(R.string.mcp_chip_input)}: ${chip.argumentsJson}",
                fontFamily = font,
                fontSize = 11.5.sp,
                color = MiriaColors.SecondaryText,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${stringResource(R.string.mcp_chip_output)}: ${chip.resultPreview}",
                fontFamily = font,
                fontSize = 11.5.sp,
                color = if (chip.isError) (if (dark) Color(0xFFFFB4AB) else Color(0xFF9E2A2B)) else MiriaColors.BodyDark,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun McpConfirmationCard(
    pending: PendingMcpConfirmation,
    onApprove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val badgeBg = if (pending.isDestructive) {
        if (dark) Color(0xFF422222) else Color(0xFFFDECEC)
    } else {
        if (dark) Color(0xFF3A2D24) else Color(0xFFFFF3E6)
    }
    val badgeFg = if (pending.isDestructive) {
        if (dark) Color(0xFFFFB4AB) else Color(0xFF9E2A2B)
    } else {
        if (dark) Color(0xFFFFC085) else Color(0xFF9C4E12)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.Card)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.mcp_confirm_title),
                fontFamily = font,
                fontSize = 14.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = stringResource(if (pending.isDestructive) R.string.mcp_badge_destructive else R.string.mcp_badge_write),
                fontFamily = font,
                fontSize = 11.5.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = badgeFg,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeBg)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }

        Text(
            text = "${pending.serverName} · ${pending.toolName}",
            fontFamily = font,
            fontSize = 14.5.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.BodyDark
        )

        Text(
            text = pending.argumentsJson,
            fontFamily = font,
            fontSize = 12.sp,
            color = MiriaColors.SecondaryText,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = stringResource(R.string.mcp_confirm_note),
            fontFamily = font,
            fontSize = 12.sp,
            color = MiriaColors.SecondaryText
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    fontFamily = font,
                    fontSize = 13.sp,
                    color = MiriaColors.SecondaryText
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                    .clickable(onClick = onApprove)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.browser_confirm_allow),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = if (dark) Color(0xFF161920) else Color.White
                )
            }
        }
    }
}
