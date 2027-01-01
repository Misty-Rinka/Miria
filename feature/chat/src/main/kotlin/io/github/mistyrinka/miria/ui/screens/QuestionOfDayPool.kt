package io.github.mistyrinka.miria.ui.screens

import io.github.mistyrinka.miria.core.designsystem.R
import java.time.LocalDate

data class DailyQuestion(val question: Int, val optionA: Int, val optionB: Int)

val dailyQuestions = listOf(
    DailyQuestion(R.string.qotd_1_question, R.string.qotd_1_a, R.string.qotd_1_b),
    DailyQuestion(R.string.qotd_2_question, R.string.qotd_2_a, R.string.qotd_2_b),
    DailyQuestion(R.string.qotd_3_question, R.string.qotd_3_a, R.string.qotd_3_b),
    DailyQuestion(R.string.qotd_4_question, R.string.qotd_4_a, R.string.qotd_4_b),
    DailyQuestion(R.string.qotd_5_question, R.string.qotd_5_a, R.string.qotd_5_b),
    DailyQuestion(R.string.qotd_6_question, R.string.qotd_6_a, R.string.qotd_6_b),
    DailyQuestion(R.string.qotd_7_question, R.string.qotd_7_a, R.string.qotd_7_b),
    DailyQuestion(R.string.qotd_8_question, R.string.qotd_8_a, R.string.qotd_8_b),
    DailyQuestion(R.string.qotd_9_question, R.string.qotd_9_a, R.string.qotd_9_b),
    DailyQuestion(R.string.qotd_10_question, R.string.qotd_10_a, R.string.qotd_10_b),
    DailyQuestion(R.string.qotd_11_question, R.string.qotd_11_a, R.string.qotd_11_b),
    DailyQuestion(R.string.qotd_12_question, R.string.qotd_12_a, R.string.qotd_12_b),
)

fun dailyQuestionIndex(date: LocalDate, offset: Int = 0, count: Int = dailyQuestions.size): Int =
    Math.floorMod(date.dayOfYear - 1 + offset, count)
