package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class McpAuthType {
    NONE,
    BEARER,
    STATIC_HEADER,
    OAUTH_PKCE
}

@Serializable
enum class McpConfirmationPolicy {
    ASK_FOR_NON_READONLY,
    ALWAYS_ASK
}

@Serializable
data class McpToolAnnotations(
    val readOnlyHint: Boolean? = null,
    val destructiveHint: Boolean? = null,
    val idempotentHint: Boolean? = null,
    val openWorldHint: Boolean? = null
)

@Serializable
data class McpToolInfo(
    val name: String,
    val description: String = "",
    val inputSchemaJson: String = """{"type":"object","properties":{}}""",
    val annotations: McpToolAnnotations = McpToolAnnotations(),
    val enabled: Boolean = true
)

@Serializable
data class McpResourceInfo(
    val uri: String,
    val name: String = "",
    val description: String = "",
    val mimeType: String = ""
)

@Serializable
data class McpPromptInfo(
    val name: String,
    val description: String = ""
)

@Serializable
data class McpServerConfig(
    val id: String,
    val name: String,
    val url: String,
    val authType: McpAuthType = McpAuthType.NONE,
    val headerName: String = "Authorization",
    val enabled: Boolean = true,
    val confirmationPolicy: McpConfirmationPolicy = McpConfirmationPolicy.ASK_FOR_NON_READONLY,
    val discoveredTools: List<McpToolInfo> = emptyList(),
    val lastConnectedAtMs: Long? = null
)

@Serializable
data class PendingMcpConfirmation(
    val id: String,
    val serverId: String,
    val serverName: String,
    val toolName: String,
    val namespacedName: String,
    val argumentsJson: String,
    val isDestructive: Boolean = false
)

@Serializable
data class ChatToolChip(
    val id: String,
    val serverName: String,
    val toolName: String,
    val argumentsJson: String,
    val resultPreview: String,
    val isError: Boolean = false
)
