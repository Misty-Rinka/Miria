package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.model.SummaryContent
import io.github.mistyrinka.miria.ui.components.realGlanceItems
import io.github.mistyrinka.miria.ui.components.selectGlanceItem
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class AtAGlanceTest {
    private val today = LocalDate.of(2027, 1, 2)

    @Test fun emptyStateShowsOnlyLocalizedCurrentDate() {
        assertTrue(MiriaUiState().glanceItems.isEmpty())
        val en = selectGlanceItem(realGlanceItems(emptyList(), SummaryContent.PRIORITIES, today, Locale.ENGLISH), SummaryContent.PRIORITIES)!!
        assertEquals("1.2", en.date)
        assertEquals("Sat", en.day)
        assertEquals("", en.prefix)
        assertEquals("", en.highlight)

        val zh = realGlanceItems(emptyList(), SummaryContent.PRIORITIES, today, Locale.forLanguageTag("zh-TW")).first()
        assertEquals("1月2日", zh.date)
        assertEquals("週六", zh.day)
        assertEquals("周六", realGlanceItems(emptyList(), SummaryContent.PRIORITIES, today, Locale.forLanguageTag("zh-CN")).first().day)
        assertTrue(realGlanceItems(emptyList(), SummaryContent.OFF, today, Locale.ENGLISH).isEmpty())
    }

    @Test fun showsLatestSavedMemoryAndHidesWhenOff() {
        val memories = listOf(
            MemoryEntry(id = "old", content = "Likes tea", createdAtMs = 1),
            MemoryEntry(id = "new", content = "Meeting tomorrow", kind = MemoryKind.EVENT, createdAtMs = 2),
            MemoryEntry(id = "blank", content = "  ", createdAtMs = 3)
        )
        val item = selectGlanceItem(realGlanceItems(memories, SummaryContent.PRIORITIES, today, Locale.ENGLISH), SummaryContent.PRIORITIES)!!
        assertEquals("Meeting tomorrow", item.prefix)
        assertEquals("1.2", item.date)
        assertTrue(realGlanceItems(memories, SummaryContent.OFF, today, Locale.ENGLISH).isEmpty())
    }
}
