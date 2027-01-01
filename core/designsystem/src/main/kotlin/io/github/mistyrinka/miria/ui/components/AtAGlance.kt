package io.github.mistyrinka.miria.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.model.SummaryContent
import io.github.mistyrinka.miria.model.SummaryLayout
import io.github.mistyrinka.miria.model.SummarySettings
import io.github.mistyrinka.miria.model.SummaryTextColor
import io.github.mistyrinka.miria.model.SummaryTextSize
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.miriaWeight

enum class GlanceCategory {
    PRIORITY,
    MY_DAY,
    TASK
}

data class GlanceItem(
    val id: String,
    val category: GlanceCategory,
    val date: String,
    val dayNumber: String,
    val monthDayLabel: String,
    val day: String,
    val prefix: String,
    val highlight: String,
    val priority: Int = 0
)

fun demoGlanceItems(): List<GlanceItem> = listOf(
    GlanceItem(
        id = "g_priority_1",
        category = GlanceCategory.PRIORITY,
        date = "12.31",
        dayNumber = "31",
        monthDayLabel = "Dec · Thu",
        day = "Thu",
        prefix = "Boarding",
        highlight = "2 PM",
        priority = 100
    ),
    GlanceItem(
        id = "g_day_1",
        category = GlanceCategory.MY_DAY,
        date = "12.31",
        dayNumber = "31",
        monthDayLabel = "Dec · Thu",
        day = "Thu",
        prefix = "Coffee with Alex",
        highlight = "4 PM",
        priority = 80
    ),
    GlanceItem(
        id = "g_task_1",
        category = GlanceCategory.TASK,
        date = "12.31",
        dayNumber = "31",
        monthDayLabel = "Dec · Thu",
        day = "Thu",
        prefix = "Book Jeju",
        highlight = "ferry",
        priority = 70
    )
)

fun selectGlanceItem(
    items: List<GlanceItem>,
    content: SummaryContent
): GlanceItem? {
    val targetCategory = when (content) {
        SummaryContent.PRIORITIES -> GlanceCategory.PRIORITY
        SummaryContent.MY_DAY -> GlanceCategory.MY_DAY
        SummaryContent.TASKS -> GlanceCategory.TASK
        SummaryContent.OFF -> return null
    }
    return items
        .filter { it.category == targetCategory }
        .maxByOrNull { it.priority }
        ?: items.maxByOrNull { it.priority }
}

@Composable
fun AtAGlanceWidget(
    items: List<GlanceItem>,
    settings: SummarySettings,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeItem = remember(items, settings.content) {
        selectGlanceItem(items, settings.content)
    }

    if (activeItem == null) return

    val fontFamily = LocalMiriaFontFamily.current
    val primaryColor = if (settings.textColor == SummaryTextColor.WHITE) {
        Color.White
    } else {
        MiriaColors.BodyDark
    }
    val secondaryColor = if (settings.textColor == SummaryTextColor.WHITE) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MiriaColors.SecondaryText
    }
    val sizeScale = if (settings.textSize == SummaryTextSize.SMALL) 0.90f else 1.0f

    AnimatedContent(
        targetState = Pair(activeItem, settings),
        transitionSpec = {
            fadeIn(tween(MiriaMotion.MESSAGE_APPEAR_MS, easing = MiriaMotion.Easing)) togetherWith
                fadeOut(tween(MiriaMotion.MESSAGE_APPEAR_MS, easing = MiriaMotion.Easing))
        },
        label = "atAGlanceTransition",
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) { (item, cfg) ->
        when (cfg.layout) {
            SummaryLayout.DATE_PILL -> {
                Column(horizontalAlignment = Alignment.Start) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.56f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = item.date,
                                fontFamily = FontFamily.Monospace,
                                fontSize = (13.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = primaryColor
                            )
                            Text(
                                text = item.day,
                                fontFamily = fontFamily,
                                fontSize = (13.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = secondaryColor
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    GlanceHeadlineText(
                        item = item,
                        fontSizeSp = 15.5f * sizeScale,
                        primaryColor = primaryColor,
                        fontFamily = fontFamily
                    )
                }
            }

            SummaryLayout.BIG_DATE -> {
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.dayNumber,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (30f * sizeScale).sp,
                            fontWeight = miriaWeight(FontWeight.Bold),
                            letterSpacing = (-1.0f).sp,
                            lineHeight = (30f * sizeScale).sp,
                            color = primaryColor
                        )
                        Text(
                            text = item.monthDayLabel,
                            fontFamily = fontFamily,
                            fontSize = (12.5f * sizeScale).sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = secondaryColor,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    GlanceHeadlineText(
                        item = item,
                        fontSizeSp = 14f * sizeScale,
                        primaryColor = primaryColor,
                        fontFamily = fontFamily
                    )
                }
            }

            SummaryLayout.BIG_TEXT -> {
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.date,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (13f * sizeScale).sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = secondaryColor
                        )
                        Text(
                            text = item.day,
                            fontFamily = fontFamily,
                            fontSize = (13f * sizeScale).sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = secondaryColor
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    GlanceHeadlineText(
                        item = item,
                        fontSizeSp = 17.5f * sizeScale,
                        primaryColor = primaryColor,
                        fontFamily = fontFamily
                    )
                }
            }

            SummaryLayout.CARD -> {
                Box(
                    modifier = Modifier
                        .widthIn(min = 132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.62f))
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.date,
                                fontFamily = FontFamily.Monospace,
                                fontSize = (12.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = secondaryColor
                            )
                            Text(
                                text = item.day,
                                fontFamily = fontFamily,
                                fontSize = (12.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = secondaryColor
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        GlanceHeadlineText(
                            item = item,
                            fontSizeSp = 15f * sizeScale,
                            primaryColor = primaryColor,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlanceHeadlineText(
    item: GlanceItem,
    fontSizeSp: Float,
    primaryColor: Color,
    fontFamily: FontFamily
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = miriaWeight(FontWeight.Medium))) {
                append("${item.prefix} ")
            }
            withStyle(SpanStyle(fontWeight = miriaWeight(FontWeight.Bold))) {
                append(item.highlight)
            }
        },
        fontFamily = fontFamily,
        fontSize = fontSizeSp.sp,
        letterSpacing = (-0.2f).sp,
        color = primaryColor
    )
}
