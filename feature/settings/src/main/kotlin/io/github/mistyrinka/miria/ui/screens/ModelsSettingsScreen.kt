package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun ModelsSettingsScreen(
    providers: List<ProviderConfig>,
    defaultProviderId: String?,
    demoModeEnabled: Boolean,
    hasSavedKey: (String) -> Boolean,
    onSaveProvider: (config: ProviderConfig, apiKey: String, setAsDefault: Boolean) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onSelectDefault: (String) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onTestConnection: suspend (ProviderConfig, String) -> ConnectionTestResult,
    onRerunOnboarding: () -> Unit,
    onBack: () -> Unit,
    initialShowEditor: Boolean = false,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showEditor by remember { mutableStateOf(initialShowEditor) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf(ProviderType.OPENAI_COMPATIBLE) }
    var displayName by remember { mutableStateOf("OpenAI") }
    var baseUrl by remember { mutableStateOf(ProviderType.OPENAI_COMPATIBLE.defaultBaseUrl) }
    var modelName by remember { mutableStateOf(ProviderType.OPENAI_COMPATIBLE.defaultModel) }
    var apiKey by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }

    fun openNewEditor() {
        editingId = null
        selectedType = ProviderType.OPENAI_COMPATIBLE
        displayName = "OpenAI"
        baseUrl = selectedType.defaultBaseUrl
        modelName = selectedType.defaultModel
        apiKey = ""
        testResult = null
        showEditor = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .tactilePress(onClick = onBack)
                    .clip(CircleShape)
                    .background(Color(0x12000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MiriaColors.BodyDark,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (!showEditor) {
                Row(
                    modifier = Modifier
                        .tactilePress(onClick = ::openNewEditor)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MiriaColors.BodyDark)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.models_add_provider),
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.models_title),
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.models_subtitle),
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText
        )

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showEditor) {
                // Provider editor card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF6F6FA))
                        .border(1.dp, Color(0x16000000), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.models_provider_type),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.SecondaryText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProviderType.entries.forEach { t ->
                            val selected = t == selectedType
                            val shortName = when (t) {
                                ProviderType.OPENAI_COMPATIBLE -> "OpenAI"
                                ProviderType.ANTHROPIC -> "Anthropic"
                                ProviderType.GEMINI -> "Gemini"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) MiriaColors.BodyDark else Color.White)
                                    .border(1.dp, Color(0x16000000), RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedType = t
                                        displayName = shortName
                                        baseUrl = t.defaultBaseUrl
                                        modelName = t.defaultModel
                                        testResult = null
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = shortName,
                                    fontFamily = fontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = miriaWeight(FontWeight.SemiBold),
                                    color = if (selected) Color.White else MiriaColors.BodyDark
                                )
                            }
                        }
                    }

                    LabeledField(
                        label = stringResource(R.string.models_display_name),
                        value = displayName,
                        onValueChange = { displayName = it }
                    )
                    LabeledField(
                        label = stringResource(R.string.models_base_url),
                        value = baseUrl,
                        onValueChange = { baseUrl = it }
                    )
                    LabeledField(
                        label = stringResource(R.string.models_model_name),
                        value = modelName,
                        onValueChange = { modelName = it }
                    )

                    // API Key input with Paste button
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.models_api_key),
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.SecondaryText
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0x18000000), RoundedCornerShape(8.dp))
                                    .clickable {
                                        clipboard.getText()?.text?.trim()?.let { apiKey = it }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = MiriaColors.BodyDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.models_paste_key),
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = miriaWeight(FontWeight.Medium),
                                    color = MiriaColors.BodyDark
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0x1A000000), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            BasicTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                textStyle = TextStyle(
                                    fontFamily = fontFamily,
                                    fontSize = 14.sp,
                                    color = MiriaColors.BodyDark
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Test connection button + status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0x22000000), RoundedCornerShape(12.dp))
                                .clickable(enabled = !testing) {
                                    val draft = ProviderConfig(
                                        id = editingId ?: UUID.randomUUID().toString(),
                                        displayName = displayName.ifBlank { selectedType.name },
                                        type = selectedType,
                                        baseUrl = baseUrl.trim(),
                                        modelName = modelName.trim()
                                    )
                                    testing = true
                                    testResult = null
                                    scope.launch {
                                        testResult = onTestConnection(draft, apiKey.trim())
                                        testing = false
                                    }
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (testing) stringResource(R.string.models_testing)
                                else stringResource(R.string.models_test_connection),
                                fontFamily = fontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiriaColors.BodyDark)
                                .clickable {
                                    val cfg = ProviderConfig(
                                        id = editingId ?: UUID.randomUUID().toString(),
                                        displayName = displayName.ifBlank { selectedType.name },
                                        type = selectedType,
                                        baseUrl = baseUrl.trim().ifBlank { selectedType.defaultBaseUrl },
                                        modelName = modelName.trim().ifBlank { selectedType.defaultModel }
                                    )
                                    onSaveProvider(cfg, apiKey.trim(), true)
                                    showEditor = false
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                fontFamily = fontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }

                    testResult?.let { r ->
                        Text(
                            text = if (r.success) stringResource(R.string.models_test_ok, r.latencyMs)
                            else stringResource(R.string.models_test_failed, r.message),
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = if (r.success) Color(0xFF1F6E43) else Color(0xFFB3261E)
                        )
                    }

                    Text(
                        text = stringResource(R.string.cancel),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.SecondaryText,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable { showEditor = false }
                            .padding(vertical = 4.dp)
                    )
                }
            }

            // Configured providers list
            if (providers.isEmpty() && !showEditor) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MiriaColors.ChipUnselected)
                        .padding(18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.models_empty),
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.SecondaryText
                    )
                }
            } else {
                providers.forEach { p ->
                    val isDefault = p.id == defaultProviderId || (defaultProviderId == null && p == providers.first())
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(
                                width = if (isDefault) 1.5.dp else 1.dp,
                                color = if (isDefault) MiriaColors.BodyDark else Color(0x16000000),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectDefault(p.id) }
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = p.displayName,
                                    fontFamily = fontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = miriaWeight(FontWeight.SemiBold),
                                    color = MiriaColors.BodyDark
                                )
                                if (isDefault) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MiriaColors.ChipSelectedPurple)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.models_default_badge),
                                            fontFamily = fontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = miriaWeight(FontWeight.SemiBold),
                                            color = MiriaColors.BodyDark
                                        )
                                    }
                                }
                            }

                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete),
                                tint = MiriaColors.SecondaryText,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onDeleteProvider(p.id) }
                            )
                        }
                        Text(
                            text = "${p.modelName} · ${p.baseUrl}",
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = miriaWeight(FontWeight.Normal),
                            color = MiriaColors.SecondaryText
                        )
                        if (hasSavedKey(p.id)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = Color(0xFF2E6B47),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.models_api_key_saved),
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = miriaWeight(FontWeight.Medium),
                                    color = Color(0xFF2E6B47)
                                )
                            }
                        }
                    }
                }
            }

            // Demo mode toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0x16000000), RoundedCornerShape(16.dp))
                    .clickable { onToggleDemoMode(!demoModeEnabled) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.models_demo_mode),
                        fontFamily = fontFamily,
                        fontSize = 15.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(R.string.models_demo_mode_desc),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.Normal),
                        color = MiriaColors.SecondaryText
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (demoModeEnabled) MiriaColors.ChipSelectedPurple else MiriaColors.ChipUnselected)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (demoModeEnabled) stringResource(R.string.privacy_enabled)
                        else stringResource(R.string.privacy_off),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                }
            }

            // Re-run onboarding guide row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(onClick = onRerunOnboarding)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0x16000000), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    tint = MiriaColors.BodyDark,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.models_rerun_onboarding),
                    fontFamily = fontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
            }

            Spacer(Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBottom + 20.dp)
                .tactilePress(onClick = onBack)
                .clip(RoundedCornerShape(16.dp))
                .background(MiriaColors.BodyDark)
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.done),
                fontFamily = fontFamily,
                fontSize = 15.5.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@Composable
internal fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.SecondaryText
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, Color(0x1A000000), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    color = MiriaColors.BodyDark
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
