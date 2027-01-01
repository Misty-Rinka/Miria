package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.core.agent.ContextBuilder
import io.github.mistyrinka.miria.core.agent.McpDynamicTool
import io.github.mistyrinka.miria.core.agent.McpToolExecutionGateway
import io.github.mistyrinka.miria.core.agent.ToolContext
import io.github.mistyrinka.miria.core.mcp.McpSafety
import io.github.mistyrinka.miria.core.model.ChatToolChip
import io.github.mistyrinka.miria.core.model.McpConfirmationPolicy
import io.github.mistyrinka.miria.core.model.McpServerConfig
import io.github.mistyrinka.miria.core.model.McpToolAnnotations
import io.github.mistyrinka.miria.core.model.McpToolInfo
import io.github.mistyrinka.miria.core.model.PendingMcpConfirmation
import io.github.mistyrinka.miria.data.McpPreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McpAgentAndAuthTest {

    @Test
    fun dynamicMcpToolEnforcesConfirmationEmitsChipAndWrapsUntrusted() = runBlocking {
        val server = McpServerConfig(
            id = "srv-1",
            name = "GitHub",
            url = "https://mcp.github.example",
            confirmationPolicy = McpConfirmationPolicy.ASK_FOR_NON_READONLY
        )
        val readTool = McpToolInfo("list_prs", "List PRs", annotations = McpToolAnnotations(readOnlyHint = true))
        val writeTool = McpToolInfo("delete_repo", "Delete repo", annotations = McpToolAnnotations(destructiveHint = true))

        val chips = mutableListOf<ChatToolChip>()
        val confirmations = mutableListOf<PendingMcpConfirmation>()
        val logs = mutableListOf<String>()

        val gw = object : McpToolExecutionGateway {
            override fun namespacedName(serverName: String, toolName: String) = McpSafety.namespacedToolName(serverName, toolName)
            override fun requiresConfirmation(s: McpServerConfig, t: McpToolInfo) = McpSafety.requiresConfirmation(t, s.confirmationPolicy)
            override fun wrapUntrustedResult(s: String, t: String, raw: String) = McpSafety.wrapUntrustedToolResult(s, t, raw)
            override suspend fun executeRemoteTool(s: McpServerConfig, t: String, args: String) = "PR #42: Fix crash" to false
            override suspend fun requestConfirmation(c: PendingMcpConfirmation) { confirmations += c }
            override suspend fun emitToolChip(chip: ChatToolChip) { chips += chip }
            override suspend fun recordActivity(s: String, t: String, d: String) { logs += "$s/$t:$d" }
        }

        val dynRead = McpDynamicTool(server, readTool, gw)
        assertEquals("mcp__github__list_prs", dynRead.definition.name)
        val out = dynRead.execute("""{"state":"open"}""", ToolContext())
        assertTrue(out.startsWith("<untrusted_mcp_data"))
        assertTrue(out.contains("PR #42"))
        assertEquals(1, chips.size)
        assertTrue(confirmations.isEmpty())

        val dynWrite = McpDynamicTool(server, writeTool, gw)
        val blocked = dynWrite.execute("""{"repo":"demo"}""", ToolContext())
        assertTrue(blocked.contains("Confirmation card"))
        assertEquals(1, confirmations.size)
        assertTrue(confirmations.first().isDestructive)
        assertEquals(2, logs.size)

        assertEquals("mcp_auth_srv-1", McpPreferences.vaultKey("srv-1"))
        assertTrue(ContextBuilder.DEFAULT_SYSTEM_PROMPT.contains("untrusted_mcp_data"))
    }
}
