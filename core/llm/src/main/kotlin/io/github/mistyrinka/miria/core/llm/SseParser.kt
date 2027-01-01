package io.github.mistyrinka.miria.core.llm

import java.io.BufferedReader

data class SseFrame(
    val event: String? = null,
    val data: String
)

/**
 * Clean RFC-compliant Server-Sent Events parser supporting multi-line data fields,
 * optional event types, comment lines, and graceful termination.
 */
object SseParser {
    fun parse(reader: BufferedReader, onFrame: (SseFrame) -> Unit) {
        var currentEvent: String? = null
        val dataLines = mutableListOf<String>()

        fun dispatchIfReady() {
            if (dataLines.isNotEmpty()) {
                val payload = dataLines.joinToString("\n")
                onFrame(SseFrame(event = currentEvent, data = payload))
                dataLines.clear()
            }
            currentEvent = null
        }

        var line: String?
        while (reader.readLine().also { line = it } != null) {
            val l = line ?: continue
            when {
                l.isEmpty() -> dispatchIfReady()
                l.startsWith(":") -> Unit // SSE comment / keep-alive
                l.startsWith("event:") -> {
                    currentEvent = l.removePrefix("event:").trim()
                }
                l.startsWith("data:") -> {
                    val value = l.removePrefix("data:")
                    dataLines.add(if (value.startsWith(" ")) value.substring(1) else value)
                }
            }
        }
        dispatchIfReady()
    }
}
