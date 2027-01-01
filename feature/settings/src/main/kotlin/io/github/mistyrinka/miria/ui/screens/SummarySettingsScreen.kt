package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DoNotDisturbAlt
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.model.SummaryContent
import io.github.mistyrinka.miria.model.SummaryLayout
import io.github.mistyrinka.miria.model.SummarySettings
import io.github.mistyrinka.miria.model.SummaryTextColor
import io.github.mistyrinka.miria.model.SummaryTextSize
import io.github.mistyrinka.miria.ui.components.AtAGlanceWidget
import io.github.mistyrinka.miria.ui.components.GlanceItem
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummarySettingsScreen(
    palette: MiriaCharacterPalette,
    settings: SummarySettings,
    glanceItems: List<GlanceItem>,
    onSettingsChange: (SummarySettings) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    weatherSettingsContent: (@Composable () -> Unit)? = null
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))
        io.github.mistyrinka.miria.ui.components.MiriaBackButton(onClick = onDone)
        Spacer(Modifier.height(12.dp))

        // Live preview card rendering the real AtAGlanceWidget
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) listOf(androidx.compose.ui.graphics.lerp(Color(0xFF10131B), palette.bgTop, 0.22f), Color(0xFF10131B)) else listOf(palette.bgTop, Color(0xFFD6E2EF))
                    )
                )
        ) {
            PlaceholderAvatar(
                palette = palette,
                fadeBottom = true,
                cropLeft = true,
                verticalCenterFraction = 0.45f,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 18.dp)
                    .size(width = 165.dp, height = 185.dp)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 22.dp)
            ) {
                AtAGlanceWidget(
                    items = glanceItems,
                    settings = settings
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.drawer_summary),
                    fontFamily = fontFamily,
                    fontSize = 22.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    letterSpacing = (-0.4f).sp,
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(R.string.summary_subtitle),
                    fontFamily = fontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.SecondaryText
                )
            }

            weatherSettingsContent?.invoke()

            OptionGroup(
                icon = Icons.Outlined.Tune,
                label = stringResource(R.string.summary_content)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryChip(
                        label = stringResource(R.string.summary_content_priorities),
                        icon = Icons.Rounded.AutoAwesome,
                        selected = settings.content == SummaryContent.PRIORITIES,
                        onClick = { onSettingsChange(settings.copy(content = SummaryContent.PRIORITIES)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_content_my_day),
                        icon = Icons.Rounded.CalendarToday,
                        selected = settings.content == SummaryContent.MY_DAY,
                        onClick = { onSettingsChange(settings.copy(content = SummaryContent.MY_DAY)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_content_tasks),
                        icon = Icons.Rounded.CheckCircleOutline,
                        selected = settings.content == SummaryContent.TASKS,
                        onClick = { onSettingsChange(settings.copy(content = SummaryContent.TASKS)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_content_off),
                        icon = Icons.Outlined.DoNotDisturbAlt,
                        selected = settings.content == SummaryContent.OFF,
                        onClick = { onSettingsChange(settings.copy(content = SummaryContent.OFF)) }
                    )
                }
            }

            OptionGroup(
                icon = Icons.Outlined.GridView,
                label = stringResource(R.string.summary_layout)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryChip(
                        label = stringResource(R.string.summary_layout_big_date),
                        icon = Icons.Outlined.CalendarMonth,
                        selected = settings.layout == SummaryLayout.BIG_DATE,
                        onClick = { onSettingsChange(settings.copy(layout = SummaryLayout.BIG_DATE)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_layout_big_text),
                        icon = Icons.Outlined.FormatSize,
                        selected = settings.layout == SummaryLayout.BIG_TEXT,
                        onClick = { onSettingsChange(settings.copy(layout = SummaryLayout.BIG_TEXT)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_layout_date_pill),
                        icon = Icons.Outlined.ViewAgenda,
                        selected = settings.layout == SummaryLayout.DATE_PILL,
                        onClick = { onSettingsChange(settings.copy(layout = SummaryLayout.DATE_PILL)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_layout_card),
                        icon = Icons.Outlined.GridView,
                        selected = settings.layout == SummaryLayout.CARD,
                        onClick = { onSettingsChange(settings.copy(layout = SummaryLayout.CARD)) }
                    )
                }
            }

            OptionGroup(
                icon = Icons.Outlined.Palette,
                label = stringResource(R.string.summary_text_color)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryChip(
                        label = stringResource(R.string.summary_color_auto),
                        selected = settings.textColor == SummaryTextColor.AUTO,
                        onClick = { onSettingsChange(settings.copy(textColor = SummaryTextColor.AUTO)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_color_white),
                        selected = settings.textColor == SummaryTextColor.WHITE,
                        onClick = { onSettingsChange(settings.copy(textColor = SummaryTextColor.WHITE)) }
                    )
                }
            }

            OptionGroup(
                icon = Icons.Outlined.FormatSize,
                label = stringResource(R.string.summary_text_size)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryChip(
                        label = stringResource(R.string.summary_size_small),
                        selected = settings.textSize == SummaryTextSize.SMALL,
                        onClick = { onSettingsChange(settings.copy(textSize = SummaryTextSize.SMALL)) }
                    )
                    SummaryChip(
                        label = stringResource(R.string.summary_size_regular),
                        selected = settings.textSize == SummaryTextSize.REGULAR,
                        onClick = { onSettingsChange(settings.copy(textSize = SummaryTextSize.REGULAR)) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = navBottom + 20.dp)
                .tactilePress(onClick = onDone)
                .clip(RoundedCornerShape(16.dp))
                .background(io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette.current.buttonAccent)
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.done),
                fontFamily = fontFamily,
                fontSize = 15.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
        }
    }
}

@Composable
private fun OptionGroup(
    icon: ImageVector,
    label: String,
    content: @Composable () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiriaColors.SecondaryText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontFamily = fontFamily,
                fontSize = 14.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = MiriaColors.SecondaryText
            )
        }
        content()
    }
}

@Composable
private fun SummaryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val fontFamily = LocalMiriaFontFamily.current
    val bg = if (selected) MiriaColors.ChipSelectedPurple else MiriaColors.ChipUnselected
    val fg = if (selected) MiriaColors.BodyDark else MiriaColors.BodyDark
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (selected) MiriaColors.BodyDark else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x14000000)),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = fg
        )
    }
}
