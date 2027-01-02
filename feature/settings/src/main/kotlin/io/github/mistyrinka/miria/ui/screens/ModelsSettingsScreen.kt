package io.github.mistyrinka.miria.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ModelSelection
import io.github.mistyrinka.miria.core.model.availableModels
import io.github.mistyrinka.miria.ui.components.MiriaModelChips
import io.github.mistyrinka.miria.core.model.ProviderDashboards
import io.github.mistyrinka.miria.core.model.ProviderType
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import kotlinx.coroutines.launch
import java.util.UUID

/** Result of the OpenRouter PKCE flow, delivered by the host activity after the deep-link callback. */
data class OpenRouterOAuthUiResult(
    val key: String? = null,
    val error: String? = null,
    val pending: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelsSettingsScreen(
    providers: List<ProviderConfig>,
    defaultProviderId: String?,
    demoModeEnabled: Boolean,
    hasSavedKey: (String) -> Boolean,
    onSaveProvider: (config: ProviderConfig, apiKey: String, setAsDefault: Boolean) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onSelectDefault: (String) -> Unit,
    onSwitchModel: (String, String) -> Unit = { id, _ -> onSelectDefault(id) },
    onToggleDemoMode: (Boolean) -> Unit,
    onTestConnection: suspend (ProviderConfig, String) -> ConnectionTestResult,
    onFetchModels: suspend (ProviderConfig, String) -> Result<List<String>> = { _, _ -> Result.success(emptyList()) },
    onStartOpenRouterOAuth: () -> Unit = {},
    openRouterResult: OpenRouterOAuthUiResult = OpenRouterOAuthUiResult(),
    onConsumeOpenRouterResult: () -> Unit = {},
    onRerunOnboarding: () -> Unit,
    onBack: () -> Unit,
    initialShowEditor: Boolean = false,
    initialEditingId: String? = null,
    initialFetchedModels: List<String> = emptyList(),
    tokenSaverEnabled: Boolean = false,
    tokenSaverRecentTurns: Int = 6,
    tokenSaverSummaryProviderId: String? = null,
    tokenSaverSummaryModel: String? = null,
    onToggleTokenSaver: ((Boolean) -> Unit)? = null,
    onChangeTokenSaverTurns: (Int) -> Unit = {},
    onSelectTokenSaverSummaryModel: (String?, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialEditing = initialEditingId?.let { id -> providers.firstOrNull { it.id == id } }
    var showEditor by remember { mutableStateOf(initialShowEditor || initialEditing != null) }
    var editingId by remember { mutableStateOf(initialEditing?.id) }
    var draftId by remember { mutableStateOf(initialEditing?.id ?: UUID.randomUUID().toString()) }
    var selectedType by remember { mutableStateOf(initialEditing?.type ?: ProviderType.OPENAI_COMPATIBLE) }
    var displayName by remember { mutableStateOf(initialEditing?.displayName ?: "OpenAI") }
    var baseUrl by remember { mutableStateOf(initialEditing?.baseUrl ?: ProviderType.OPENAI_COMPATIBLE.defaultBaseUrl) }
    var enabledModels by remember {
        mutableStateOf(initialEditing?.availableModels() ?: listOf(ProviderType.OPENAI_COMPATIBLE.defaultModel))
    }
    var knownModels by remember {
        mutableStateOf(initialEditing?.availableModels() ?: listOf(ProviderType.OPENAI_COMPATIBLE.defaultModel))
    }
    var customModel by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf(initialEditing?.modelName ?: ProviderType.OPENAI_COMPATIBLE.defaultModel) }
    var billingUrl by remember { mutableStateOf(initialEditing?.billingUrl.orEmpty()) }
    var apiKey by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var fetchedModels by remember { mutableStateOf(initialFetchedModels) }
    var fetchMessage by remember { mutableStateOf<String?>(null) }
    var fetchFailed by remember { mutableStateOf(false) }
    var modelQuery by remember { mutableStateOf("") }
    var clipboardBaseline by remember { mutableStateOf<String?>(null) }
    var clipboardOffer by remember { mutableStateOf<String?>(null) }
    var oauthMessage by remember { mutableStateOf<String?>(null) }
    var oauthFailed by remember { mutableStateOf(false) }
    var awaitingKey by remember { mutableStateOf(false) }

    val foundTemplate = stringResource(R.string.sources_models_found)
    val failedTemplate = stringResource(R.string.sources_models_failed)
    val oauthOk = stringResource(R.string.sources_openrouter_ok)
    val oauthFailTemplate = stringResource(R.string.sources_openrouter_failed)

    fun draftConfig(): ProviderConfig {
        val id = editingId ?: draftId
        val selection = ModelSelection(modelName, enabledModels).normalized(selectedType.defaultModel)
        val existing = providers.firstOrNull { it.id == id }
        val base = existing ?: ProviderConfig(id = id, displayName = displayName, type = selectedType)
        return base.copy(
            displayName = displayName.trim().ifBlank { selectedType.name },
            type = selectedType,
            baseUrl = baseUrl.trim().ifBlank { selectedType.defaultBaseUrl },
            modelName = selection.active,
            billingUrl = billingUrl.trim(),
            embeddingModel = if (existing != null && existing.type != selectedType) selectedType.defaultEmbeddingModel else base.embeddingModel,
            enabledModels = selection.enabled
        )
    }

    fun toggleModel(model: String) {
        val before = ModelSelection(modelName, enabledModels).normalized(selectedType.defaultModel)
        val after = before.toggle(model)
        modelName = after.active
        enabledModels = after.enabled
    }

    fun addCustomModel() {
        val custom = customModel.trim()
        if (custom.isEmpty()) return
        val next = ModelSelection(modelName, enabledModels).normalized(selectedType.defaultModel).add(custom)
        enabledModels = next.enabled
        knownModels = (knownModels + custom).distinct()
        customModel = ""
    }

    fun fetchModels() {
        if (fetching) return
        fetching = true
        fetchMessage = null
        scope.launch {
            val result = onFetchModels(draftConfig(), apiKey.trim())
            fetching = false
            result.fold(
                onSuccess = { list ->
                    fetchedModels = list
                    fetchFailed = false
                    fetchMessage = String.format(foundTemplate, list.size)
                },
                onFailure = { e ->
                    fetchFailed = true
                    fetchMessage = String.format(failedTemplate, e.message ?: e.javaClass.simpleName)
                }
            )
        }
    }

    fun openNewEditor() {
        editingId = null
        draftId = UUID.randomUUID().toString()
        selectedType = ProviderType.OPENAI_COMPATIBLE
        displayName = "OpenAI"
        baseUrl = selectedType.defaultBaseUrl
        modelName = selectedType.defaultModel
        enabledModels = listOf(selectedType.defaultModel)
        knownModels = listOf(selectedType.defaultModel)
        customModel = ""
        modelQuery = ""
        billingUrl = ""
        apiKey = ""
        testResult = null
        fetchedModels = emptyList()
        fetchMessage = null
        oauthMessage = null
        clipboardOffer = null
        showEditor = true
    }

    fun openEditor(p: ProviderConfig) {
        editingId = p.id
        draftId = p.id
        selectedType = p.type
        displayName = p.displayName
        baseUrl = p.baseUrl
        modelName = p.modelName
        enabledModels = p.availableModels()
        knownModels = p.availableModels()
        customModel = ""
        modelQuery = ""
        billingUrl = p.billingUrl
        apiKey = ""
        testResult = null
        fetchedModels = emptyList()
        fetchMessage = null
        oauthMessage = null
        clipboardOffer = null
        showEditor = true
    }

    fun openUrl(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    // OpenRouter PKCE result: fill the key, save the source, then fetch its models.
    LaunchedEffect(openRouterResult) {
        val key = openRouterResult.key
        if (key != null) {
            if (!showEditor) openNewEditor()
            apiKey = key
            selectedType = ProviderType.OPENAI_COMPATIBLE
            baseUrl = "https://openrouter.ai/api/v1"
            if (displayName.isBlank() || displayName == "OpenAI") displayName = "OpenRouter"
            if (modelName.isBlank() || modelName == ProviderType.OPENAI_COMPATIBLE.defaultModel) {
                enabledModels = enabledModels.filterNot { it == modelName } + "openrouter/auto"
                enabledModels = enabledModels.distinct()
                modelName = "openrouter/auto"
                knownModels = (knownModels.filterNot { it == ProviderType.OPENAI_COMPATIBLE.defaultModel } + "openrouter/auto").distinct()
            } else {
                enabledModels = (enabledModels + modelName).distinct()
            }
            oauthFailed = false
            oauthMessage = oauthOk
            val cfg = draftConfig()
            onSaveProvider(cfg, key, providers.isEmpty())
            editingId = cfg.id
            onConsumeOpenRouterResult()
            fetchModels()
        } else if (openRouterResult.error != null) {
            oauthFailed = true
            oauthMessage = String.format(oauthFailTemplate, openRouterResult.error)
            onConsumeOpenRouterResult()
        }
    }

    // Clipboard auto-detect: returning from the browser with a new clipboard string offers to fill it.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, showEditor) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && showEditor) {
                val clip = clipboard.getText()?.text?.trim().orEmpty()
                val baseline = clipboardBaseline
                if (awaitingKey && clip.isNotEmpty() && clip != baseline && clip != apiKey && looksLikeApiKey(clip)) {
                    clipboardOffer = clip
                }
                clipboardBaseline = clip
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            io.github.mistyrinka.miria.ui.components.MiriaBackButton(onClick = { if (showEditor) showEditor = false else onBack() })

            if (!showEditor) {
                MiriaSoftButton(
                    text = stringResource(R.string.models_add_provider),
                    onClick = ::openNewEditor,
                    height = 38.dp,
                    fontSize = 13.5.sp,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MiriaColors.BodyDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = if (showEditor) {
                stringResource(if (editingId != null) R.string.sources_edit_title else R.string.sources_new_title)
            } else stringResource(R.string.models_title),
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MiriaColors.CardMuted)
                        .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(20.dp))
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
                                    .background(if (selected) MiriaColors.ChipSelectedPurple else if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF1E2230) else Color.White)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MiriaColors.BodyDark.copy(alpha = 0.55f) else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedType = t
                                        if (editingId == null) {
                                            displayName = shortName
                                            baseUrl = t.defaultBaseUrl
                                            modelName = t.defaultModel
                                            enabledModels = listOf(t.defaultModel).filter { it.isNotBlank() }
                                            knownModels = enabledModels
                                            customModel = ""
                                        }
                                        testResult = null
                                        fetchedModels = emptyList()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = shortName,
                                    fontFamily = fontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = miriaWeight(FontWeight.SemiBold),
                                    color = if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else MiriaColors.BodyDark,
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

                    // API key: any format is accepted; only surrounding whitespace is trimmed on save.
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
                                    .background(MiriaColors.Card)
                                    .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x18000000)), RoundedCornerShape(8.dp))
                                    .clickable { clipboard.getText()?.text?.trim()?.let { apiKey = it } }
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
                                .background(MiriaColors.Card)
                                .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x1A000000)), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            BasicTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                textStyle = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, color = MiriaColors.BodyDark),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val editingSaved = editingId?.let(hasSavedKey) == true
                        Text(
                            text = if (editingSaved) stringResource(R.string.sources_key_keep)
                            else stringResource(R.string.sources_key_optional),
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }

                    val isOpenRouter = baseUrl.contains("openrouter.ai", ignoreCase = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isOpenRouter) {
                            SmallAction(
                                text = if (openRouterResult.pending) stringResource(R.string.sources_openrouter_waiting)
                                else stringResource(R.string.sources_openrouter_connect),
                                onClick = onStartOpenRouterOAuth
                            )
                        }
                        SmallAction(
                            text = stringResource(R.string.sources_get_key),
                            icon = true,
                            onClick = {
                                val url = ProviderDashboards.apiKeyConsoleUrl(selectedType, baseUrl)
                                if (url.isNotBlank()) {
                                    clipboardBaseline = clipboard.getText()?.text?.trim()
                                    awaitingKey = true
                                    openUrl(url)
                                }
                            }
                        )
                    }
                    oauthMessage?.let {
                        Text(
                            text = it,
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = if (oauthFailed) (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFFF9C9C) else Color(0xFFB3261E)) else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF1F6E43))
                        )
                    }
                    clipboardOffer?.let { offer ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiriaColors.Card)
                                .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.sources_clipboard_offer),
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                color = MiriaColors.BodyDark,
                                modifier = Modifier.weight(1f)
                            )
                            SmallAction(text = stringResource(R.string.sources_clipboard_fill), onClick = {
                                apiKey = offer
                                clipboardOffer = null
                                awaitingKey = false
                                fetchModels()
                            })
                            Text(
                                text = stringResource(R.string.sources_clipboard_dismiss),
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                color = MiriaColors.SecondaryText,
                                modifier = Modifier
                                    .clickable { clipboardOffer = null; awaitingKey = false }
                                    .padding(4.dp)
                            )
                        }
                    }

                    LabeledField(
                        label = stringResource(R.string.models_model_name),
                        value = modelName,
                        onValueChange = { modelName = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiriaColors.Card)
                                .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x22000000)), RoundedCornerShape(12.dp))
                                .clickable(enabled = !testing) {
                                    testing = true
                                    testResult = null
                                    scope.launch {
                                        val r = onTestConnection(draftConfig(), apiKey.trim())
                                        testing = false
                                        testResult = r
                                        if (r.success) fetchModels()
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
                                .background(MiriaColors.Card)
                                .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x22000000)), RoundedCornerShape(12.dp))
                                .clickable(enabled = !fetching) { fetchModels() }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (fetching) stringResource(R.string.sources_fetching)
                                else stringResource(R.string.sources_fetch_models),
                                fontFamily = fontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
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
                            color = if (r.success) (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF1F6E43)) else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFFF9C9C) else Color(0xFFB3261E))
                        )
                    }
                    fetchMessage?.let {
                        Text(
                            text = it,
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = if (fetchFailed) (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFFF9C9C) else Color(0xFFB3261E)) else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF1F6E43))
                        )
                    }
                    Text(
                        text = stringResource(R.string.models_multi_hint, enabledModels.size),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.SecondaryText
                    )
                    if (fetchedModels.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiriaColors.Card)
                                .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x1A000000)), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (modelQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.sources_search_models),
                                    fontFamily = fontFamily,
                                    fontSize = 13.sp,
                                    color = MiriaColors.SecondaryText
                                )
                            }
                            BasicTextField(
                                value = modelQuery,
                                onValueChange = { modelQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = fontFamily, fontSize = 13.sp, color = MiriaColors.BodyDark),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    val visibleModels = (knownModels + enabledModels + fetchedModels)
                        .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        .filter { modelQuery.isBlank() || it.contains(modelQuery.trim(), ignoreCase = true) }
                        .take(60)
                    MiriaModelChips(
                        models = visibleModels,
                        selectedModels = enabledModels,
                        onSelect = { toggleModel(it) },
                        multiple = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LabeledField(
                            label = stringResource(R.string.models_custom_label),
                            value = customModel,
                            onValueChange = { customModel = it },
                            modifier = Modifier.weight(1f)
                        )
                        val canAdd = customModel.isNotBlank()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MiriaColors.ChipUnselected)
                                .clickable(enabled = canAdd) { addCustomModel() }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.models_custom_add),
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = if (canAdd) MiriaColors.BodyDark else MiriaColors.SecondaryText
                            )
                        }
                    }


                    LabeledField(
                        label = stringResource(R.string.sources_billing_url),
                        value = billingUrl,
                        onValueChange = { billingUrl = it }
                    )

                    if (editingId != null) {
                        Text(
                            text = stringResource(R.string.sources_delete),
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFFF9C9C) else Color(0xFFB3261E)),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clickable {
                                    editingId?.let(onDeleteProvider)
                                    showEditor = false
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }

            if (!showEditor) {
                if (onToggleTokenSaver != null) {
                    TokenSaverSettingsCard(
                        enabled = tokenSaverEnabled,
                        recentTurns = tokenSaverRecentTurns,
                        providers = providers,
                        summaryProviderId = tokenSaverSummaryProviderId,
                        summaryModel = tokenSaverSummaryModel,
                        onToggleEnabled = onToggleTokenSaver,
                        onChangeRecentTurns = onChangeTokenSaverTurns,
                        onSelectSummaryModel = onSelectTokenSaverSummaryModel
                    )
                }
                if (providers.isEmpty()) {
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
                }
                providers.forEach { p ->
                    val isDefault = p.id == defaultProviderId || (defaultProviderId == null && p == providers.first())
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MiriaColors.Card)
                            .border(
                                width = if (isDefault) 1.5.dp else 1.dp,
                                color = if (isDefault) MiriaColors.BodyDark.copy(alpha = 0.7f) else (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { openEditor(p) }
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = p.displayName,
                                    fontFamily = fontFamily,
                                    fontSize = 17.sp,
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
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.sources_edit),
                                    tint = MiriaColors.BodyDark,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { openEditor(p) }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = MiriaColors.SecondaryText,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { onDeleteProvider(p.id) }
                                )
                            }
                        }
                        Text(
                            text = protocolLabel(p) + " · " + p.modelName,
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                        MiriaModelChips(
                            models = p.availableModels(),
                            selectedModels = if (isDefault) listOf(p.modelName) else emptyList(),
                            onSelect = { onSwitchModel(p.id, it) }
                        )
                        Text(
                            text = p.baseUrl,
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            color = MiriaColors.SecondaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasSavedKey(p.id)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF2E6B47)),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.models_api_key_saved),
                                        fontFamily = fontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = miriaWeight(FontWeight.Medium),
                                        color = (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF2E6B47))
                                    )
                                }
                            } else {
                                Spacer(Modifier.size(1.dp))
                            }
                            if (!isDefault) {
                                Text(
                                    text = stringResource(R.string.models_set_default),
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = miriaWeight(FontWeight.SemiBold),
                                    color = MiriaColors.BodyDark,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MiriaColors.ChipUnselected)
                                        .clickable { onSelectDefault(p.id) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.Card)
                        .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(16.dp))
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
                            text = if (demoModeEnabled) stringResource(R.string.privacy_enabled) else stringResource(R.string.privacy_off),
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.BodyDark
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePress(onClick = onRerunOnboarding)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MiriaColors.Card)
                        .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x16000000)), RoundedCornerShape(16.dp))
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
            }
            Spacer(Modifier.height(28.dp))
        }

        MiriaSoftButton(
            text = stringResource(if (showEditor) R.string.save else R.string.done),
            onClick = {
                if (showEditor) {
                    // Include a custom model that was typed but not yet explicitly added.
                    if (customModel.isNotBlank()) addCustomModel()
                    onSaveProvider(draftConfig(), apiKey.trim(), editingId == null)
                    showEditor = false
                } else {
                    onBack()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBottom + 20.dp)
        )
    }
}

private fun protocolLabel(p: ProviderConfig): String = when {
    p.baseUrl.contains("openrouter.ai", true) -> "OpenRouter"
    p.baseUrl.contains("deepseek.com", true) -> "DeepSeek"
    p.type == ProviderType.ANTHROPIC -> "Anthropic"
    p.type == ProviderType.GEMINI -> "Gemini"
    else -> "OpenAI-compatible"
}

/** Heuristic for clipboard auto-detect: a single token without spaces, reasonably long. */
internal fun looksLikeApiKey(text: String): Boolean =
    text.length in 16..512 && text.none { it.isWhitespace() } && text.any { it.isLetterOrDigit() }

@Composable
private fun SmallAction(text: String, onClick: () -> Unit, icon: Boolean = false) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MiriaColors.Card)
            .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x1A000000)), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MiriaColors.BodyDark,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            fontFamily = LocalMiriaFontFamily.current,
            fontSize = 12.5.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = MiriaColors.BodyDark
        )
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
                .background(MiriaColors.Card)
                .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x1A000000)), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, color = MiriaColors.BodyDark),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
