package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.border
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextOverflow
import io.github.mistyrinka.miria.core.model.CalendarEvent
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.TodoItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale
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
    val dark = LocalMiriaDark.current
    val pillPrimary = if (dark) Color(0xFFF2F4F8) else primaryColor
    val pillSecondary = if (dark) Color(0xFFDCE1EC) else if (settings.textColor == SummaryTextColor.WHITE) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MiriaColors.SecondaryText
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
                            .background(if (dark) Color(0xFF2A2E3C) else Color.White.copy(alpha = 0.56f))
                            .then(if (dark) Modifier.border(1.dp, Color(0xFF474D5E), RoundedCornerShape(10.dp)) else Modifier)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = item.date,
                                fontFamily = if (item.date.any { it.isLetter() }) fontFamily else FontFamily.Monospace,
                                fontSize = (13.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = pillPrimary
                            )
                            Text(
                                text = item.day,
                                fontFamily = fontFamily,
                                fontSize = (13.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = pillSecondary
                            )
                        }
                    }
                    if (item.prefix.isNotBlank() || item.highlight.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        GlanceHeadlineText(
                            item = item,
                            fontSizeSp = 15.5f * sizeScale,
                            primaryColor = primaryColor,
                            fontFamily = fontFamily
                        )
                    }
                    GlanceWeather(color = primaryColor, scale = sizeScale)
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
                    if (item.prefix.isNotBlank() || item.highlight.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        GlanceHeadlineText(
                            item = item,
                            fontSizeSp = 14f * sizeScale,
                            primaryColor = primaryColor,
                            fontFamily = fontFamily
                        )
                    }
                    GlanceWeather(color = primaryColor, scale = sizeScale)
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
                    if (item.prefix.isNotBlank() || item.highlight.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        GlanceHeadlineText(
                            item = item,
                            fontSizeSp = 17.5f * sizeScale,
                            primaryColor = primaryColor,
                            fontFamily = fontFamily
                        )
                    }
                    GlanceWeather(color = primaryColor, scale = sizeScale)
                }
            }

            SummaryLayout.CARD -> {
                Box(
                    modifier = Modifier
                        .widthIn(min = 132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (dark) Color(0xFF2A2E3C) else Color.White.copy(alpha = 0.62f))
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
                                color = pillSecondary
                            )
                            Text(
                                text = item.day,
                                fontFamily = fontFamily,
                                fontSize = (12.5f * sizeScale).sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = pillSecondary
                            )
                        }
                        if (item.prefix.isNotBlank() || item.highlight.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            GlanceHeadlineText(
                                item = item,
                                fontSizeSp = 15f * sizeScale,
                                primaryColor = pillPrimary,
                                fontFamily = fontFamily
                            )
                        }
                        GlanceWeather(color = pillPrimary, scale = sizeScale)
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
                append(if (item.highlight.isEmpty()) item.prefix else "${item.prefix} ")
            }
            withStyle(SpanStyle(fontWeight = miriaWeight(FontWeight.Bold))) {
                append(item.highlight)
            }
        },
        fontFamily = fontFamily,
        fontSize = fontSizeSp.sp,
        letterSpacing = (-0.2f).sp,
        color = primaryColor,
        maxLines = if (item.id.startsWith("memory_")) 3 else Int.MAX_VALUE,
        overflow = TextOverflow.Ellipsis
    )
}

fun realGlanceItems(
    memories: List<MemoryEntry>,
    content: SummaryContent,
    today: LocalDate = LocalDate.now(),
    locale: Locale = Locale.getDefault(),
    events: List<CalendarEvent> = emptyList(),
    todos: List<TodoItem> = emptyList()
): List<GlanceItem> {
    if (content == SummaryContent.OFF) return emptyList()

    val cjk = locale.language == "zh" || locale.language == "ko"
    val traditional = locale.country in setOf("TW", "HK", "MO")
    val weekday = when (locale.language) {
        "zh" -> (if (traditional || locale.toLanguageTag().contains("Hant")) "週" else "周") +
            listOf("一", "二", "三", "四", "五", "六", "日")[today.dayOfWeek.value - 1]
        else -> today.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
    }
    val date = when (locale.language) {
        "zh" -> "${today.monthValue}月${today.dayOfMonth}日"
        "ko" -> "${today.monthValue}월 ${today.dayOfMonth}일"
        else -> "${today.monthValue}.${today.dayOfMonth}"
    }
    val monthDayLabel = if (cjk) "$date $weekday" else
        today.month.getDisplayName(TextStyle.SHORT, locale) + " · " + weekday

    val saved = memories.filter { it.content.isNotBlank() }.sortedByDescending { it.createdAtMs }
    val nextEvent = events.minByOrNull { it.startMs }
    val openTodos = todos.filter { !it.isDone }
    val topTodo = openTodos.firstOrNull()
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    val zone = ZoneId.systemDefault()

    fun formatEventLine(ev: CalendarEvent): Pair<String, String> {
        val timePrefix = if (ev.allDay) "" else Instant.ofEpochMilli(ev.startMs).atZone(zone).format(timeFmt)
        return if (timePrefix.isNotEmpty()) timePrefix to ev.title else ev.title to ""
    }

    fun formatTodoLine(todo: TodoItem): Pair<String, String> {
        val label = when (locale.language) {
            "zh" -> if (traditional || locale.toLanguageTag().contains("Hant")) "待辦" else "待办"
            "ko" -> "할 일"
            else -> "To-do"
        }
        val extra = if (openTodos.size > 1) " (+${openTodos.size - 1})" else ""
        return label to (todo.title + extra)
    }

    return GlanceCategory.entries.map { category ->
        when {
            category == GlanceCategory.MY_DAY && nextEvent != null -> {
                val (pref, hi) = formatEventLine(nextEvent)
                GlanceItem(
                    id = "event_${nextEvent.id}",
                    category = category,
                    date = date,
                    dayNumber = today.dayOfMonth.toString(),
                    monthDayLabel = monthDayLabel,
                    day = weekday,
                    prefix = pref,
                    highlight = hi,
                    priority = 2
                )
            }
            category == GlanceCategory.TASK && topTodo != null -> {
                val (pref, hi) = formatTodoLine(topTodo)
                GlanceItem(
                    id = "todo_${topTodo.id}",
                    category = category,
                    date = date,
                    dayNumber = today.dayOfMonth.toString(),
                    monthDayLabel = monthDayLabel,
                    day = weekday,
                    prefix = pref,
                    highlight = hi,
                    priority = 2
                )
            }
            category == GlanceCategory.PRIORITY && (nextEvent != null || topTodo != null) -> {
                val (id, pair) = if (nextEvent != null) {
                    "event_${nextEvent.id}" to formatEventLine(nextEvent)
                } else {
                    "todo_${topTodo!!.id}" to formatTodoLine(topTodo)
                }
                GlanceItem(
                    id = id,
                    category = category,
                    date = date,
                    dayNumber = today.dayOfMonth.toString(),
                    monthDayLabel = monthDayLabel,
                    day = weekday,
                    prefix = pair.first,
                    highlight = pair.second,
                    priority = 2
                )
            }
            else -> {
                val preferred = when (category) {
                    GlanceCategory.PRIORITY -> saved
                    GlanceCategory.MY_DAY -> saved.filter { it.kind == MemoryKind.EVENT }
                    GlanceCategory.TASK -> saved.filter {
                        it.source.contains("task", ignoreCase = true) ||
                            it.source.contains("remind", ignoreCase = true) ||
                            Regex("提醒|記得|记得|待辦|待办|remind|todo|to-do|알림", RegexOption.IGNORE_CASE)
                                .containsMatchIn(it.content)
                    }
                }
                val memory = preferred.firstOrNull() ?: saved.firstOrNull()
                GlanceItem(
                    id = memory?.let { "memory_${it.id}" } ?: "date_only",
                    category = category,
                    date = date,
                    dayNumber = today.dayOfMonth.toString(),
                    monthDayLabel = monthDayLabel,
                    day = weekday,
                    prefix = memory?.content?.trim()?.replace(Regex("\\s+"), " ") ?: "",
                    highlight = "",
                    priority = 1
                )
            }
        }
    }
}

@Composable
fun rememberGlanceItems(state: MiriaUiState, allowDemo: Boolean = true): List<GlanceItem> {
    val resourceLocale = androidx.compose.ui.res.stringResource(io.github.mistyrinka.miria.core.designsystem.R.string.miria_locale)
    val locale = if (state.languageOption != MiriaLanguageOption.FOLLOW_SYSTEM) {
        Locale.forLanguageTag(state.languageOption.languageTag)
    } else {
        Locale.forLanguageTag(resourceLocale)
    }
    val showDemo = allowDemo && state.demoModeEnabled
    var today by remember { mutableStateOf(state.glanceDateOverride ?: LocalDate.now()) }
    val inspection = LocalInspectionMode.current

    LaunchedEffect(showDemo, state.glanceDateOverride, inspection, state.summarySettings.content) {
        if (showDemo || inspection || state.glanceDateOverride != null ||
            state.summarySettings.content == SummaryContent.OFF) return@LaunchedEffect
        while (true) {
            today = LocalDate.now()
            val now = ZonedDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(Duration.between(now, midnight).toMillis().coerceIn(1_000L, 60_000L))
        }
    }

    val effectiveDate = state.glanceDateOverride ?: today
    return remember(showDemo, state.glanceItems, state.memories, state.upcomingEvents, state.openTodos, state.summarySettings.content, effectiveDate, locale) {
        when {
            state.summarySettings.content == SummaryContent.OFF -> emptyList()
            showDemo -> state.glanceItems.ifEmpty { demoGlanceItems() }
            else -> realGlanceItems(state.memories, state.summarySettings.content, effectiveDate, locale, state.upcomingEvents, state.openTodos)
        }
    }
}
