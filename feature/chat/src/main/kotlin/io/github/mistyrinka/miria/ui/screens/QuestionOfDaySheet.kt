package io.github.mistyrinka.miria.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun QuestionOfDaySheet(
    onDismiss: () -> Unit,
    onSelectOption: (String) -> Unit,
    modifier: Modifier = Modifier,
    date: java.time.LocalDate? = null,
    onAnswer: ((String, String) -> Unit)? = null
) {
    val dark = io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current
    val palette = io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val inspection = androidx.compose.ui.platform.LocalInspectionMode.current
    var today by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(java.time.LocalDate.now()) }
    androidx.compose.runtime.LaunchedEffect(inspection, date) {
        if (!inspection && date == null) {
            while (true) {
                today = java.time.LocalDate.now()
                kotlinx.coroutines.delay(30_000L)
            }
        }
    }
    val currentDate = date ?: today
    val locale = java.util.Locale.forLanguageTag(stringResource(R.string.miria_locale))
    var questionOffset by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(0) }
    var customAnswer by androidx.compose.runtime.saveable.rememberSaveable(questionOffset) { androidx.compose.runtime.mutableStateOf("") }
    val daily = dailyQuestions[dailyQuestionIndex(currentDate, questionOffset)]
    val question = stringResource(daily.question)
    val optionA = stringResource(daily.optionA)
    val optionB = stringResource(daily.optionB)
    val submit: (String) -> Unit = { answer ->
        selectQuestionOption(answer) { text ->
            if (onAnswer != null) onAnswer(question, text) else onSelectOption(text)
        }
    }
    val backdrop = if (dark) {
        Brush.verticalGradient(
            0.00f to androidx.compose.ui.graphics.lerp(Color(0xFF0E1016), palette.bgTop, 0.16f),
            0.22f to androidx.compose.ui.graphics.lerp(Color(0xFF0E1016), palette.bgMid, 0.08f),
            0.45f to Color(0xFF0E1016),
            1.00f to Color(0xFF0E1016)
        )
    } else palette.focusedBackgroundBrush()
    val secondary = if (dark) Color(0xFFA6AEBE) else Color(0xFF585858)

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backdrop)
    ) {
    val sheetTop = minOf(294.pt, maxHeight * 0.33f).coerceAtLeast(statusTop + 100.dp)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = maxOf(statusTop + 12.dp, sheetTop - 112.dp), end = 52.pt),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = currentDate.dayOfMonth.toString(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Normal,
                fontSize = 44.sp,
                color = if (dark) Color(0xFFC2C8D6) else Color(0xFF666474)
            )
            Text(
                text = questionOfDayDate(currentDate, locale),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = secondary
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight - sheetTop)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MiriaColors.Sheet)
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars.union(androidx.compose.foundation.layout.WindowInsets.ime))
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 20.pt)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.pt))

            Box(
                modifier = Modifier
                    .size(width = 56.pt, height = 4.pt)
                    .clip(CircleShape)
                    .background(Color(0xFFC8C7CE))
            )

            Spacer(modifier = Modifier.height(14.pt))

            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.qotd_next),
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondary,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(vertical = 6.dp)
                        .tactilePress(onClick = { questionOffset = (questionOffset + 1) % dailyQuestions.size })
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MiriaColors.BodyDark,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(20.pt)
                        .tactilePress(onClick = onDismiss)
                )

                Text(
                    text = stringResource(R.string.drawer_qotd_label),
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.align(Alignment.Center)
                )

            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .size(width = 132.dp, height = 88.dp)
                    .featheredBackground(
                        color = if (dark) Color(0xFF493044) else Color(0xFFF3CAE0),
                        cornerRadius = 38.pt,
                        featherRadius = 7.dp,
                        inset = 3.dp
                    )
                    .clip(RoundedCornerShape(38.pt)),
                contentAlignment = Alignment.Center
            ) {
                PlaceholderAvatar(
                    palette = MiriaPalettes.NoonNap,
                    cropLeft = false,
                    fadeBottom = true,
                    fadeColor = if (dark) Color(0xFF493044) else Color(0xFFF5D8E9),
                    scale = 1.05f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(20.pt))

            Text(
                text = question,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                letterSpacing = (-0.02).em,
                color = MiriaColors.BodyDark,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.pt))

            Text(
                text = stringResource(R.string.qotd_helper),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = secondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.pt))

            QuestionOptionRow(
                letter = "A",
                label = optionA,
                onClick = { submit(optionA) }
            )

            Spacer(modifier = Modifier.height(14.pt))

            QuestionOptionRow(
                letter = "B",
                label = optionB,
                onClick = { submit(optionB) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = customAnswer,
                    onValueChange = { customAnswer = it.take(160) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = MiriaColors.BodyDark,
                        fontSize = 14.5.sp,
                        fontFamily = FontFamily.SansSerif
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MiriaColors.BodyDark),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Send
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSend = { if (customAnswer.isNotBlank()) submit(customAnswer) }
                    ),
                    modifier = Modifier.weight(1f).padding(vertical = 13.dp),
                    decorationBox = { inner ->
                        Box {
                            if (customAnswer.isEmpty()) {
                                Text(
                                    stringResource(R.string.qotd_custom),
                                    color = secondary,
                                    fontSize = 14.5.sp,
                                    maxLines = 1
                                )
                            }
                            inner()
                        }
                    }
                )
                androidx.compose.material3.TextButton(
                    onClick = { submit(customAnswer) },
                    enabled = customAnswer.isNotBlank()
                ) {
                    Text(
                        stringResource(R.string.qotd_send),
                        color = if (customAnswer.isNotBlank()) MiriaColors.BodyDark else secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.later),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = secondary,
                modifier = Modifier.tactilePress(onClick = onDismiss)
            )
        }
    }
}

fun questionOfDayDate(date: java.time.LocalDate, locale: java.util.Locale): String {
    val pattern = when (locale.language) {
        "zh", "ko" -> if (locale.language == "ko") "M월 · EEEE" else "M月 · EEEE"
        else -> "MMM · EEEE"
    }
    return date.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
}

fun selectQuestionOption(label: String, onSelectOption: (String) -> Unit) {
    val text = label.trim()
    if (text.isNotEmpty()) onSelectOption(text)
}

@Composable
private fun QuestionOptionRow(
    letter: String,
    label: String,
    onClick: () -> Unit
) {
    MiriaFeatheredPill(
        color = MiriaColors.OptionRow,
        cornerRadius = 18.pt,
        featherRadius = 6.dp,
        inset = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 14.pt, vertical = 11.pt),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.pt)
            .tactilePress(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.pt)
                        .clip(CircleShape)
                        .background(MiriaColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MiriaColors.BodyDark
                    )
                }
                Spacer(modifier = Modifier.width(12.pt))
                Text(
                    text = label,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyDark
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MiriaColors.SecondaryText,
                modifier = Modifier.size(18.pt)
            )
        }
    }
}
