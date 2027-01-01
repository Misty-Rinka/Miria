package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.data.MiriaAppSettings
import io.github.mistyrinka.miria.data.ThemeMode
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class StartupThemeTest {
    @Test fun resolvesEveryThemeMode() {
        for (systemDark in listOf(false, true)) {
            assertEquals(systemDark, ThemeMode.FOLLOW_SYSTEM.isDark(systemDark))
            assertTrue(ThemeMode.DARK.isDark(systemDark))
            assertFalse(ThemeMode.LIGHT.isDark(systemDark))
        }
        assertEquals(ThemeMode.FOLLOW_SYSTEM, ThemeMode.parse(null))
        assertEquals(ThemeMode.FOLLOW_SYSTEM, ThemeMode.parse("unknown"))
        assertEquals(ThemeMode.FOLLOW_SYSTEM, MiriaAppSettings().themeMode)
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.parse(it.name)) }
    }

    @Test fun windowAndSplashBackgroundsMatchStartupTheme() {
        for ((folder, background) in listOf("values" to "#F7F8FC", "values-night" to "#0E1016")) {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(File("src/main/res/$folder/themes.xml"))
            val styles = doc.getElementsByTagName("style")
            val expected = mapOf(
                "Theme.Miria" to background,
                "Theme.Miria.StartupDark" to "#0E1016",
                "Theme.Miria.StartupLight" to "#F7F8FC"
            )
            val found = mutableSetOf<String>()
            for (i in 0 until styles.length) {
                val style = styles.item(i) as Element
                val name = style.getAttribute("name")
                val wanted = expected[name] ?: continue
                found += name
                if (name == "Theme.Miria") {
                    assertEquals("Theme.AppCompat.DayNight.NoActionBar", style.getAttribute("parent"))
                }
                val items = style.getElementsByTagName("item")
                val values = (0 until items.length).associate {
                    val item = items.item(it) as Element
                    item.getAttribute("name") to item.textContent.trim()
                }
                assertEquals(wanted, values["android:windowBackground"])
                assertEquals(wanted, values["android:windowSplashScreenBackground"])
            }
            assertEquals(expected.keys, found)
        }
    }
}
