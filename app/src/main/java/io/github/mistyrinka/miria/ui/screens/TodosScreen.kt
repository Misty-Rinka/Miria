package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.TodoItem
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private enum class QuickDuePreset { NONE, IN_1H, TONIGHT, TOMORROW_MORNING }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodosScreen(
    todos: List<TodoItem>,
    onAddTodo: (title: String, dueAtMs: Long?, explicitTime: Boolean) -> Unit,
    onToggleDone: (id: String, done: Boolean) -> Unit,
    onDelete: (id: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalMiriaDark.current
    val font = LocalMiriaFontFamily.current
    val palette = LocalMiriaPalette.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bg = if (dark) Color(0xFF10131B) else Color(0xFFF7F8FC)
    val cardBg = if (dark) Color(0xFF191D28) else Color.White
    val cardBorder = if (dark) Color(0xFF282E3F) else Color(0xFFE6EAF2)
    val accent = if (dark) Color(0xFF9EB4FF) else Color(0xFF4F6BFF)

    var input by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf(QuickDuePreset.NONE) }

    val open = remember(todos) { todos.filter { !it.isDone } }
    val done = remember(todos) { todos.filter { it.isDone } }

    fun resolveDueMs(p: QuickDuePreset): Long? {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        return when (p) {
            QuickDuePreset.NONE -> null
            QuickDuePreset.IN_1H -> now.plusHours(1).toInstant().toEpochMilli()
            QuickDuePreset.TONIGHT -> {
                val t = now.toLocalDate().atTime(20, 0).atZone(zone)
                (if (t.isAfter(now)) t else t.plusDays(1)).toInstant().toEpochMilli()
            }
            QuickDuePreset.TOMORROW_MORNING ->
                LocalDate.now(zone).plusDays(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = statusTop + 12.dp,
            bottom = navBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.todos_title),
                fontFamily = font,
                fontSize = 28.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.todos_subtitle),
                fontFamily = font,
                fontSize = 13.5.sp,
                color = MiriaColors.SecondaryText
            )
        }

        // Quick-add composer card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (input.isEmpty()) {
                            Text(
                                text = stringResource(R.string.todos_add_placeholder),
                                fontFamily = font,
                                fontSize = 14.5.sp,
                                color = MiriaColors.SecondaryText.copy(alpha = 0.7f)
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            textStyle = TextStyle(
                                fontFamily = font,
                                fontSize = 14.5.sp,
                                color = MiriaColors.BodyDark
                            ),
                            cursorBrush = SolidColor(accent),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (input.isNotBlank()) accent.copy(alpha = if (dark) 0.25f else 0.16f) else cardBorder.copy(alpha = 0.5f))
                            .clickable(enabled = input.isNotBlank()) {
                                val title = input.trim()
                                if (title.isNotEmpty()) {
                                    onAddTodo(title, resolveDueMs(preset), preset != QuickDuePreset.NONE)
                                    input = ""
                                    preset = QuickDuePreset.NONE
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todos_add_action),
                            fontFamily = font,
                            fontSize = 13.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = if (input.isNotBlank()) (if (dark) Color.White else accent) else MiriaColors.SecondaryText
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chips = listOf(
                        QuickDuePreset.NONE to stringResource(R.string.todos_due_none),
                        QuickDuePreset.IN_1H to stringResource(R.string.todos_due_in_1h),
                        QuickDuePreset.TONIGHT to stringResource(R.string.todos_due_today_evening),
                        QuickDuePreset.TOMORROW_MORNING to stringResource(R.string.todos_due_tomorrow_morning)
                    )
                    chips.forEach { (p, label) ->
                        val selected = preset == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent.copy(alpha = if (dark) 0.22f else 0.14f) else Color.Transparent)
                                .border(1.dp, if (selected) accent.copy(alpha = 0.6f) else cardBorder, RoundedCornerShape(999.dp))
                                .clickable { preset = p }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = font,
                                fontSize = 12.sp,
                                fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (selected) (if (dark) Color.White else accent) else MiriaColors.SecondaryText
                            )
                        }
                    }
                }
            }
        }

        if (open.isEmpty() && done.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.todos_empty),
                        fontFamily = font,
                        fontSize = 14.sp,
                        color = MiriaColors.SecondaryText
                    )
                }
            }
        }

        if (open.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.todos_section_open),
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
            }
            items(open, key = { it.id }) { item ->
                TodoRowCard(
                    item = item,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    accent = accent,
                    onToggle = { onToggleDone(item.id, !item.isDone) },
                    onDelete = { onDelete(item.id) }
                )
            }
        }

        if (done.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.todos_section_done),
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier.padding(top = 10.dp, start = 2.dp)
                )
            }
            items(done, key = { it.id }) { item ->
                TodoRowCard(
                    item = item,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    accent = accent,
                    onToggle = { onToggleDone(item.id, !item.isDone) },
                    onDelete = { onDelete(item.id) }
                )
            }
        }
    }
}

@Composable
private fun TodoRowCard(
    item: TodoItem,
    cardBg: Color,
    cardBorder: Color,
    accent: Color,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    val dueText = remember(item.dueAtMs) {
        item.dueAtMs?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (item.isDone) accent else Color.Transparent)
                .border(1.5.dp, if (item.isDone) accent else MiriaColors.SecondaryText.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (item.isDone) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = if (dark) Color(0xFF10131B) else Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title,
                fontFamily = font,
                fontSize = 15.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = if (item.isDone) MiriaColors.SecondaryText else MiriaColors.BodyDark,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (dueText != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.5.dp)
                    )
                    Text(
                        text = dueText,
                        fontFamily = font,
                        fontSize = 12.sp,
                        color = accent
                    )
                }
            }
            if (item.notes.isNotBlank()) {
                Text(
                    text = item.notes,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.todos_delete),
            tint = MiriaColors.SecondaryText.copy(alpha = 0.7f),
            modifier = Modifier
                .size(20.dp)
                .clickable(onClick = onDelete)
        )
    }
}
