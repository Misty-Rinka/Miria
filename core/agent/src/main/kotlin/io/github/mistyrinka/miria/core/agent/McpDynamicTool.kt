package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.ChatToolChip
import io.github.mistyrinka.miria.core.model.McpServerConfig
import io.github.mistyrinka.miria.core.model.McpToolInfo
import io.github.mistyrinka.miria.core.model.PendingMcpConfirmation
import io.github.mistyrinka.miria.core.model.ToolDefinition
import io.github.mistyrinka.miria.core.model.ToolRisk
import java.util.UUID

interface McpToolExecutionGateway {
    fun namespacedName(serverName: String, toolName: String): String
    fun requiresConfirmation(server: McpServerConfig, tool: McpToolInfo): Boolean
    fun wrapUntrustedResult(serverName: String, toolName: String, rawResult: String): String
    suspend fun executeRemoteTool(server: McpServerConfig, toolName: String, argumentsJson: String): Pair<String, Boolean>
    suspend fun requestConfirmation(confirmation: PendingMcpConfirmation)
    suspend fun emitToolChip(chip: ChatToolChip)
    suspend fun recordActivity(serverName: String, toolName: String, detail: String)
}

class McpDynamicTool(
    private val server: McpServerConfig,
    private val tool: McpToolInfo,
    private val gateway: McpToolExecutionGateway
) : MiriaTool {

    private val fullName = gateway.namespacedName(server.name, tool.name)

    override val definition = ToolDefinition(
        name = fullName,
        description = "[MCP: ${server.name}] ${tool.description.ifBlank { tool.name }}",
        parametersJsonSchema = tool.inputSchemaJson.ifBlank { """{"type":"object","properties":{}}""" },
        risk = if (tool.annotations.readOnlyHint == true && tool.annotations.destructiveHint != true) {
            ToolRisk.READ_ONLY
        } else {
            ToolRisk.EXTERNAL_ACTION
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (gateway.requiresConfirmation(server, tool)) {
            gateway.requestConfirmation(
                PendingMcpConfirmation(
                    id = UUID.randomUUID().toString(),
                    serverId = server.id,
                    serverName = server.name,
                    toolName = tool.name,
                    namespacedName = fullName,
                    argumentsJson = argumentsJson,
                    isDestructive = tool.annotations.destructiveHint == true
                )
            )
            gateway.recordActivity(server.name, tool.name, "Confirmation required")
            return "Confirmation card shown before calling MCP tool ${server.name}/${tool.name}. Wait for user approval."
        }
        val (text, isErr) = gateway.executeRemoteTool(server, tool.name, argumentsJson)
        gateway.emitToolChip(
            ChatToolChip(
                id = UUID.randomUUID().toString(),
                serverName = server.name,
                toolName = tool.name,
                argumentsJson = argumentsJson,
                resultPreview = text.take(400),
                isError = isErr
            )
        )
        gateway.recordActivity(server.name, tool.name, if (isErr) "error" else "ok")
        return gateway.wrapUntrustedResult(server.name, tool.name, text)
    }
}
