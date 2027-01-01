package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.core.memory.InMemoryStore
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.ui.screens.*
import java.io.File
import java.time.LocalDate
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class QuestionOfDayTest {
    private fun resources(folder: String): Map<String, String> {
        val file = File("../core/designsystem/src/main/res/" + folder + "/strings.xml")
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until nodes.length).associate {
            val e = nodes.item(it) as Element
            e.getAttribute("name") to e.textContent
        }
    }

    @Test fun localizedChoiceClosesSheetSavesMemoryAndSendsImmediately() = runBlocking {
        val zh = resources("values-zh-rTW")
        val question = zh.getValue("qotd_5_question")
        for (key in listOf("qotd_5_a", "qotd_5_b")) {
            val store = InMemoryStore()
            val events = mutableListOf<String>()
            val sent = mutableListOf<String>()
            var saved: MemoryEntry? = null
            selectQuestionOption(zh.getValue(key)) { choice ->
                submitQuestionOfDay(
                    choice = choice,
                    memoryText = question + " " + choice,
                    saveMemory = true,
                    close = { events += "close" },
                    save = { entry ->
                        saved = entry
                        runBlocking { saveQuestionPreference(store, entry) }
                        events += "save"
                    },
                    send = { text, entry ->
                        sent += text
                        assertEquals(saved, entry)
                        events += "send"
                    }
                )
            }
            assertEquals(listOf(zh.getValue(key)), sent)
            assertEquals(listOf("save", "close", "send"), events)
            assertEquals(MemoryKind.PREFERENCE, store.listAll().single().kind)
            assertTrue(store.listAll().single().content.contains(zh.getValue(key)))
        }
        var calls = 0
        submitQuestionOfDay("  ", "", true, { calls++ }, { calls++ }, { _, _ -> calls++ })
        assertEquals(0, calls)
    }

    @Test fun dailyQuestionsRotateAndAllLanguagesAreComplete() {
        assertTrue(dailyQuestions.size >= 12)
        val first = LocalDate.of(2027, 1, 1)
        val indices = (0 until dailyQuestions.size).map { dailyQuestionIndex(first.plusDays(it.toLong())) }
        assertEquals(dailyQuestions.indices.toSet(), indices.toSet())
        assertEquals(dailyQuestionIndex(first.plusDays(1)), dailyQuestionIndex(first, offset = 1))
        assertEquals(0, dailyQuestionIndex(first, offset = dailyQuestions.size))
        for (folder in listOf("values", "values-zh-rTW", "values-zh-rCN", "values-ko")) {
            val strings = resources(folder)
            for (i in 1..dailyQuestions.size) {
                for (suffix in listOf("question", "a", "b")) {
                    assertTrue(folder + " " + i + suffix, !strings["qotd_" + i + "_" + suffix].isNullOrBlank())
                }
            }
        }
        assertEquals("1月 · 星期六", questionOfDayDate(LocalDate.of(2027, 1, 2), Locale.TAIWAN))
        assertEquals("Jan · Saturday", questionOfDayDate(LocalDate.of(2027, 1, 2), Locale.ENGLISH))
    }
}
