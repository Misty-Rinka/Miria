package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import java.time.LocalDate
import java.time.MonthDay

enum class MemoryMatchKind {
    BIRTHDAY_EVE,
    EVENT_UPCOMING,
    EVENT_DAY_OF,
    EVENT_FOLLOWUP
}

data class MatchedMemoryEvent(
    val memory: MemoryEntry,
    val matchKind: MemoryMatchKind,
    val eventDate: LocalDate
)

object MemoryDateParser {
    private val fullDateRegex = Regex("""(\d{4})[-/.年](\d{1,2})[-/.月](\d{1,2})[日號号]?""")
    private val cjkMonthDayRegex = Regex("""(\d{1,2})\s*月\s*(\d{1,2})\s*[日號号]""")
    private val koMonthDayRegex = Regex("""(\d{1,2})\s*월\s*(\d{1,2})\s*일""")
    private val slashMonthDayRegex = Regex("""(?<!\d)(\d{1,2})/(\d{1,2})(?!\d)""")
    private val enMonthDayRegex = Regex(
        """\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\s+(\d{1,2})(?:st|nd|rd|th)?\b""",
        RegexOption.IGNORE_CASE
    )
    private val birthdayKeywords = listOf(
        "生日", "birthday", "bday", "紀念日", "纪念日", "anniversary", "생일", "기념일"
    )

    fun isBirthdayOrAnniversary(text: String): Boolean {
        val lower = text.lowercase()
        return birthdayKeywords.any { lower.contains(it) }
    }

    fun extractMonthDay(text: String): MonthDay? {
        fullDateRegex.find(text)?.let { m ->
            val month = m.groupValues[2].toIntOrNull()
            val day = m.groupValues[3].toIntOrNull()
            safeMonthDay(month, day)?.let { return it }
        }
        cjkMonthDayRegex.find(text)?.let { m ->
            safeMonthDay(m.groupValues[1].toIntOrNull(), m.groupValues[2].toIntOrNull())?.let { return it }
        }
        koMonthDayRegex.find(text)?.let { m ->
            safeMonthDay(m.groupValues[1].toIntOrNull(), m.groupValues[2].toIntOrNull())?.let { return it }
        }
        enMonthDayRegex.find(text)?.let { m ->
            val month = parseEnglishMonth(m.groupValues[1])
            val day = m.groupValues[2].toIntOrNull()
            safeMonthDay(month, day)?.let { return it }
        }
        slashMonthDayRegex.find(text)?.let { m ->
            safeMonthDay(m.groupValues[1].toIntOrNull(), m.groupValues[2].toIntOrNull())?.let { return it }
        }
        return null
    }

    fun extractDate(text: String, referenceDate: LocalDate): LocalDate? {
        fullDateRegex.find(text)?.let { m ->
            val year = m.groupValues[1].toIntOrNull()
            val month = m.groupValues[2].toIntOrNull()
            val day = m.groupValues[3].toIntOrNull()
            if (year != null && month != null && day != null) {
                return runCatching { LocalDate.of(year, month, day) }.getOrNull()
            }
        }
        val md = extractMonthDay(text) ?: return null
        val thisYear = runCatching { md.atYear(referenceDate.year) }.getOrNull()
        val nextYear = runCatching { md.atYear(referenceDate.year + 1) }.getOrNull()
        val prevYear = runCatching { md.atYear(referenceDate.year - 1) }.getOrNull()
        val candidates = listOfNotNull(prevYear, thisYear, nextYear)
        return candidates.minByOrNull { kotlin.math.abs(it.toEpochDay() - referenceDate.toEpochDay()) }
    }

    fun findMatches(memories: List<MemoryEntry>, today: LocalDate): List<MatchedMemoryEvent> {
        val matches = mutableListOf<MatchedMemoryEvent>()
        val tomorrow = today.plusDays(1)
        for (mem in memories) {
            val isBirthday = isBirthdayOrAnniversary(mem.content)
            if (isBirthday) {
                val md = extractMonthDay(mem.content) ?: continue
                if (MonthDay.from(tomorrow) == md) {
                    matches += MatchedMemoryEvent(mem, MemoryMatchKind.BIRTHDAY_EVE, tomorrow)
                }
                continue
            }
            if (mem.kind != MemoryKind.EVENT && mem.kind != MemoryKind.NOTE && mem.kind != MemoryKind.CORE_FACT) continue
            val eventDate = extractDate(mem.content, today) ?: continue
            val delta = eventDate.toEpochDay() - today.toEpochDay()
            when (delta) {
                0L -> matches += MatchedMemoryEvent(mem, MemoryMatchKind.EVENT_DAY_OF, eventDate)
                -1L -> matches += MatchedMemoryEvent(mem, MemoryMatchKind.EVENT_FOLLOWUP, eventDate)
                in 1L..2L -> matches += MatchedMemoryEvent(mem, MemoryMatchKind.EVENT_UPCOMING, eventDate)
            }
        }
        return matches
    }

    private fun safeMonthDay(month: Int?, day: Int?): MonthDay? {
        if (month == null || day == null) return null
        return runCatching { MonthDay.of(month, day) }.getOrNull()
    }

    private fun parseEnglishMonth(token: String): Int? = when (token.lowercase().take(3)) {
        "jan" -> 1
        "feb" -> 2
        "mar" -> 3
        "apr" -> 4
        "may" -> 5
        "jun" -> 6
        "jul" -> 7
        "aug" -> 8
        "sep" -> 9
        "oct" -> 10
        "nov" -> 11
        "dec" -> 12
        else -> null
    }
}
