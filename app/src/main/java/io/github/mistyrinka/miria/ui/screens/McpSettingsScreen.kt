package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.McpAuthType
import io.github.mistyrinka.miria.core.model.McpConfirmationPolicy
import io.github.mistyrinka.miria.core.model.McpServerConfig
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.util.UUID

@Composable
fun McpSettingsScreen(
    servers: List<McpServerConfig>,
    connectionMessage: String? = null,
    initialShowAddForm: Boolean = false,
    initialExpandedServerId: String? = null,
    onAddServer: (McpServerConfig, String?) -> Unit,
    onImportJson: (String) -> Unit,
    onDeleteServer: (String) -> Unit,
    onToggleServer: (String, Boolean) -> Unit,
    onTogglePolicy: (String, McpConfirmationPolicy) -> Unit,
    onToggleTool: (String, String, Boolean) -> Unit,
    onTestConnection: (McpServerConfig) -> Unit,
    onStartOAuth: (McpServerConfig) -> Unit,
    onBack: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    var showAddForm by remember { mutableStateOf(initialShowAddForm) }
    var expandedServerId by remember { mutableStateOf(initialExpandedServerId) }

    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var authType by remember { mutableStateOf(McpAuthType.NONE) }
    var headerName by remember { mutableStateOf("Authorization") }
    var secretToken by remember { mutableStateOf("") }
    var pasteJson by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiriaBackButton(onClick = onBack)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.mcp_settings_title),
                    fontFamily = font,
                    fontSize = 20.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                    .clickable { showAddForm = !showAddForm }
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(if (showAddForm) R.string.cancel else R.string.mcp_add_server),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = if (dark) Color(0xFF161920) else Color.White
                )
            }
        }

        if (!connectionMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = connectionMessage,
                fontFamily = font,
                fontSize = 12.5.sp,
                color = MiriaColors.SecondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiriaColors.CardMuted)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        if (showAddForm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.mcp_add_server_heading),
                    fontFamily = font,
                    fontSize = 15.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                McpInputField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.mcp_field_name),
                    placeholder = "GitHub"
                )
                McpInputField(
                    value = url,
                    onValueChange = { url = it },
                    label = stringResource(R.string.mcp_field_url),
                    placeholder = "https://mcp.example.com/mcp"
                )
                Text(
                    text = stringResource(R.string.mcp_auth_label),
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        McpAuthType.NONE to R.string.mcp_auth_none,
                        McpAuthType.BEARER to R.string.mcp_auth_bearer,
                        McpAuthType.STATIC_HEADER to R.string.mcp_auth_header,
                        McpAuthType.OAUTH_PKCE to R.string.mcp_auth_oauth
                    ).forEach { (type, labelRes) ->
                        val selected = authType == type
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) (if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329)) else MiriaColors.Card)
                                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                                .clickable { authType = type }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                color = if (selected) (if (dark) Color(0xFF161920) else Color.White) else MiriaColors.BodyDark
                            )
                        }
                    }
                }
                if (authType == McpAuthType.STATIC_HEADER) {
                    McpInputField(
                        value = headerName,
                        onValueChange = { headerName = it },
                        label = stringResource(R.string.mcp_field_header_name),
                        placeholder = "X-API-Key"
                    )
                }
                if (authType == McpAuthType.BEARER || authType == McpAuthType.STATIC_HEADER) {
                    McpInputField(
                        value = secretToken,
                        onValueChange = { secretToken = it },
                        label = stringResource(R.string.mcp_field_token),
                        placeholder = "••••••••"
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (dark) Color(0xFFE6ECF5) else Color(0xFF1F2329))
                        .clickable {
                            if (name.isNotBlank() && url.isNotBlank()) {
                                onAddServer(
                                    McpServerConfig(
                                        id = UUID.randomUUID().toString(),
                                        name = name.trim(),
                                        url = url.trim(),
                                        authType = authType,
                                        headerName = headerName.trim().ifBlank { "Authorization" }
                                    ),
                                    secretToken.trim().takeIf { it.isNotBlank() }
                                )
                                name = ""; url = ""; secretToken = ""; showAddForm = false
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.mcp_save_server),
                        fontFamily = font,
                        fontSize = 14.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = if (dark) Color(0xFF161920) else Color.White
                    )
                }

                HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
                Text(
                    text = stringResource(R.string.mcp_import_json_title),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
                McpInputField(
                    value = pasteJson,
                    onValueChange = { pasteJson = it },
                    label = "",
                    placeholder = """{"mcpServers": {"github": {"url": "https://..."}}}""",
                    singleLine = false
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                        .clickable {
                            if (pasteJson.isNotBlank()) {
                                onImportJson(pasteJson)
                                pasteJson = ""
                                showAddForm = false
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mcp_import_json_btn),
                        fontFamily = font,
                        fontSize = 13.sp,
                        color = MiriaColors.BodyDark
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (servers.isEmpty() && !showAddForm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.mcp_empty_title),
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
                Text(
                    text = stringResource(R.string.mcp_empty_desc),
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText
                )
            }
        }

        servers.forEach { srv ->
            val expanded = expandedServerId == srv.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiriaColors.CardMuted)
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = srv.name,
                            fontFamily = font,
                            fontSize = 15.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.BodyDark
                        )
                        Text(
                            text = srv.url,
                            fontFamily = font,
                            fontSize = 12.sp,
                            color = MiriaColors.SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = srv.enabled,
                        onCheckedChange = { onToggleServer(srv.id, it) }
                    )
                }

                // Confirmation policy row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isAlways = srv.confirmationPolicy == McpConfirmationPolicy.ALWAYS_ASK
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (!isAlways) (if (dark) Color(0xFF283044) else Color(0xFFE8EEF9)) else MiriaColors.Card)
                            .clickable { onTogglePolicy(srv.id, McpConfirmationPolicy.ASK_FOR_NON_READONLY) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mcp_policy_write_only),
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            color = MiriaColors.BodyDark
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isAlways) (if (dark) Color(0xFF283044) else Color(0xFFE8EEF9)) else MiriaColors.Card)
                            .clickable { onTogglePolicy(srv.id, McpConfirmationPolicy.ALWAYS_ASK) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mcp_policy_always),
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            color = MiriaColors.BodyDark
                        )
                    }
                }

                // Action chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                            .clickable { onTestConnection(srv) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.mcp_test_connection), fontFamily = font, fontSize = 12.sp, color = MiriaColors.BodyDark)
                    }
                    if (srv.authType == McpAuthType.OAUTH_PKCE) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                                .clickable { onStartOAuth(srv) }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.mcp_oauth_connect), fontFamily = font, fontSize = 12.sp, color = MiriaColors.BodyDark)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                            .clickable { expandedServerId = if (expanded) null else srv.id }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.mcp_tools_count)} (${srv.discoveredTools.size})",
                            fontFamily = font,
                            fontSize = 12.sp,
                            color = MiriaColors.BodyDark
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onDeleteServer(srv.id) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mcp_delete),
                            fontFamily = font,
                            fontSize = 12.sp,
                            color = if (dark) Color(0xFFFFB4AB) else Color(0xFF9E2A2B)
                        )
                    }
                }

                // Discovered tools with per-tool enable switches
                if (expanded && srv.discoveredTools.isNotEmpty()) {
                    HorizontalDivider(color = MiriaColors.Hairline, thickness = 0.7.dp)
                    srv.discoveredTools.forEach { tool ->
                        val hintText = when {
                            tool.annotations.destructiveHint == true -> stringResource(R.string.mcp_badge_destructive)
                            tool.annotations.readOnlyHint == true -> stringResource(R.string.mcp_badge_readonly)
                            else -> stringResource(R.string.mcp_badge_write)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "${tool.name}  ·  $hintText",
                                    fontFamily = font,
                                    fontSize = 13.5.sp,
                                    fontWeight = miriaWeight(FontWeight.Medium),
                                    color = MiriaColors.BodyDark
                                )
                                if (tool.description.isNotBlank()) {
                                    Text(
                                        text = tool.description,
                                        fontFamily = font,
                                        fontSize = 11.5.sp,
                                        color = MiriaColors.SecondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Switch(
                                checked = tool.enabled,
                                onCheckedChange = { onToggleTool(srv.id, tool.name, it) }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun McpInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true
) {
    val font = LocalMiriaFontFamily.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                fontFamily = font,
                fontSize = 12.sp,
                color = MiriaColors.SecondaryText
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MiriaColors.Card)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    color = MiriaColors.SecondaryText.copy(alpha = 0.7f)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(fontFamily = font, fontSize = 13.5.sp, color = MiriaColors.BodyDark),
                cursorBrush = SolidColor(MiriaColors.BodyDark),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
