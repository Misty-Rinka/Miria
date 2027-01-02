package io.github.mistyrinka.miria

import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.mistyrinka.miria.core.agent.AgentEvent
import io.github.mistyrinka.miria.core.agent.AgentLoop
import io.github.mistyrinka.miria.core.agent.ContextBuilder
import io.github.mistyrinka.miria.core.agent.GetTimeTool
import io.github.mistyrinka.miria.core.agent.RecallMemoryTool
import io.github.mistyrinka.miria.core.agent.RememberFactTool
import io.github.mistyrinka.miria.core.agent.ToolContext
import io.github.mistyrinka.miria.core.agent.ToolRegistry
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.llm.LlmProviderFactory
import io.github.mistyrinka.miria.core.memory.CloudProviderEmbeddingClient
import io.github.mistyrinka.miria.core.memory.HybridMemoryRetriever
import io.github.mistyrinka.miria.core.memory.MemoryExtractor
import io.github.mistyrinka.miria.core.model.LlmError
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.data.ConversationRepository
import io.github.mistyrinka.miria.core.model.StoredMessage
import io.github.mistyrinka.miria.data.ConversationSession
import io.github.mistyrinka.miria.data.LoadedConversation
import io.github.mistyrinka.miria.data.ConversationHistoryItem
import io.github.mistyrinka.miria.ui.screens.ConversationHistoryScreen
import kotlinx.coroutines.cancelAndJoin
import io.github.mistyrinka.miria.data.MiriaAppPreferences
import io.github.mistyrinka.miria.data.MiriaDatabase
import io.github.mistyrinka.miria.data.MiriaFontPreferences
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.data.MiriaLanguagePreferences
import io.github.mistyrinka.miria.data.RoomMemoryStore
import io.github.mistyrinka.miria.data.SecureKeyVault
import io.github.mistyrinka.miria.data.ThemeMode
import io.github.mistyrinka.miria.core.llm.OpenRouterOAuth
import io.github.mistyrinka.miria.core.model.UsageAggregator
import io.github.mistyrinka.miria.data.CalendarRepository
import io.github.mistyrinka.miria.data.NotificationPreferences
import io.github.mistyrinka.miria.data.NotificationRepository
import io.github.mistyrinka.miria.data.TodoRepository
import io.github.mistyrinka.miria.data.UsageRepository
import io.github.mistyrinka.miria.ui.screens.OpenRouterOAuthUiResult
import io.github.mistyrinka.miria.ui.screens.PermissionsSettingsScreen
import io.github.mistyrinka.miria.ui.screens.MiriaPermissions
import io.github.mistyrinka.miria.ui.screens.UsageSettingsScreen
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.model.MiriaScreen
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.model.defaultCallMessages
import io.github.mistyrinka.miria.model.defaultIdleMessages
import io.github.mistyrinka.miria.model.shouldTriggerBrowserDemo
import io.github.mistyrinka.miria.ui.screens.AboutLicensesScreen
import io.github.mistyrinka.miria.ui.screens.AttachmentSheet
import io.github.mistyrinka.miria.ui.screens.CallScreen
import io.github.mistyrinka.miria.ui.screens.ChatScreen
import io.github.mistyrinka.miria.ui.screens.DisplaySettingsScreen
import io.github.mistyrinka.miria.ui.screens.DrawerHost
import io.github.mistyrinka.miria.ui.screens.FocusedCharacterScreen
import io.github.mistyrinka.miria.ui.screens.FontSettingsScreen
import io.github.mistyrinka.miria.ui.screens.LanguageSettingsScreen
import io.github.mistyrinka.miria.ui.screens.MemorySettingsScreen
import io.github.mistyrinka.miria.ui.screens.ModelsSettingsScreen
import io.github.mistyrinka.miria.ui.screens.OnboardingScreen
import io.github.mistyrinka.miria.ui.screens.PrivacySettingsScreen
import io.github.mistyrinka.miria.ui.screens.QuestionOfDaySheet
import io.github.mistyrinka.miria.ui.screens.SummarySettingsScreen
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.MiriaTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.util.UUID

@Composable
fun MiriaApp(
    initialState: MiriaUiState = MiriaUiState(),
    showStartupSplash: Boolean = false,
    initialThemeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    onThemeModeChanged: (ThemeMode) -> Unit = {},
    onMoveTaskToBack: () -> Unit = {},
    onDarkThemeChanged: (Boolean) -> Unit = {},
    oauthCallbackUri: android.net.Uri? = null,
    onOAuthCallbackConsumed: () -> Unit = {},
    chatDeepLinkUri: android.net.Uri? = null,
    onChatDeepLinkConsumed: () -> Unit = {}
) {
    val baseContext = LocalContext.current
    val scope = rememberCoroutineScope()

    val fontPrefs = remember(baseContext) { MiriaFontPreferences(baseContext) }
    val languagePrefs = remember(baseContext) { MiriaLanguagePreferences(baseContext) }
    val appPrefs = remember(baseContext) { MiriaAppPreferences(baseContext) }
    val keyVault = remember(baseContext) { SecureKeyVault(baseContext) }
    val db = remember(baseContext) { MiriaDatabase.getInstance(baseContext) }
    val memoryStore = remember(db) { RoomMemoryStore(db.memoryDao()) }
    val todoRepo = remember(db) { TodoRepository(db.todoDao()) }
    val calendarRepo = remember(baseContext) { CalendarRepository(baseContext) }
    val notifRepo = remember(db) { NotificationRepository(db.notificationDao()) }
    val notifPrefs = remember(baseContext) { NotificationPreferences(baseContext) }
    val browserPrefs = remember(baseContext) { io.github.mistyrinka.miria.data.BrowserPreferences(baseContext) }
    val appControlPrefs = remember(baseContext) { io.github.mistyrinka.miria.data.AppControlPreferences(baseContext) }
    val mcpPrefs = remember(baseContext) { io.github.mistyrinka.miria.data.McpPreferences(baseContext) }
    var mcpServers by remember { mutableStateOf<List<io.github.mistyrinka.miria.core.model.McpServerConfig>>(emptyList()) }
    var mcpStatusMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(mcpPrefs) {
        mcpPrefs.serversFlow.collect { mcpServers = it }
    }
    fun buildMcpHeaders(srv: io.github.mistyrinka.miria.core.model.McpServerConfig): Map<String, String> {
        val secret = keyVault.getApiKey(io.github.mistyrinka.miria.data.McpPreferences.vaultKey(srv.id)).orEmpty()
        return when (srv.authType) {
            io.github.mistyrinka.miria.core.model.McpAuthType.NONE -> emptyMap()
            io.github.mistyrinka.miria.core.model.McpAuthType.BEARER,
            io.github.mistyrinka.miria.core.model.McpAuthType.OAUTH_PKCE ->
                if (secret.isNotBlank()) mapOf("Authorization" to "Bearer $secret") else emptyMap()
            io.github.mistyrinka.miria.core.model.McpAuthType.STATIC_HEADER ->
                if (secret.isNotBlank()) mapOf(srv.headerName.ifBlank { "X-API-Key" } to secret) else emptyMap()
        }
    }
    var appControlSettings by remember { mutableStateOf(io.github.mistyrinka.miria.core.model.AppControlSettings()) }
    val appControlGuard = remember {
        io.github.mistyrinka.miria.core.agent.BrowserSessionGuard(
            maxStepsProvider = { appControlSettings.maxStepsPerTask },
            timeoutMsProvider = { appControlSettings.taskTimeoutSeconds * 1000L }
        )
    }
    LaunchedEffect(appControlPrefs) {
        appControlPrefs.settingsFlow.collect { appControlSettings = it }
    }
    val voicePrefs = remember(baseContext) { io.github.mistyrinka.miria.data.VoicePreferences(baseContext) }
    var voiceSettings by remember { mutableStateOf(io.github.mistyrinka.miria.core.model.VoiceSettings()) }
    val voiceMachine = remember { io.github.mistyrinka.miria.core.llm.VoiceConversationStateMachine() }
    LaunchedEffect(voicePrefs) {
        voicePrefs.settingsFlow.collect { voiceSettings = it }
    }
    LaunchedEffect(Unit) {
        io.github.mistyrinka.miria.memory.MemoryEmbeddingBackfillWorker.enqueue(baseContext)
    }
    val charStorePrefs = remember(baseContext) { io.github.mistyrinka.miria.data.CharacterStorePreferences(baseContext) }
    val charStoreClient = remember(baseContext) { io.github.mistyrinka.miria.data.CharacterStoreClient(java.io.File(baseContext.cacheDir, "character_store")) }
    val githubAccountPrefs = remember(baseContext) { io.github.mistyrinka.miria.data.GitHubAccountPreferences(baseContext) }
    val githubUploader = remember { io.github.mistyrinka.miria.data.GitHubCharacterUploader() }
    val boundGitHubAccount by githubAccountPrefs.boundAccountFlow.collectAsState(initial = null)
    var installingCharacterId by remember { mutableStateOf<String?>(null) }
    var installErrorMsg by remember { mutableStateOf<String?>(null) }
    var githubDeviceCode by remember { mutableStateOf<io.github.mistyrinka.miria.data.GitHubDeviceCodeResponse?>(null) }
    var githubAuthorizing by remember { mutableStateOf(false) }
    var githubAuthError by remember { mutableStateOf<String?>(null) }
    var githubAuthJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var githubUploading by remember { mutableStateOf(false) }
    var githubUploadError by remember { mutableStateOf<String?>(null) }
    var githubPrResult by remember { mutableStateOf<io.github.mistyrinka.miria.data.CharacterUploadPrResult?>(null) }
    var crashLogs by remember { mutableStateOf(io.github.mistyrinka.miria.data.MiriaCrashHandler.listLogs(io.github.mistyrinka.miria.data.MiriaCrashHandler.crashDir(baseContext))) }
    var installedCharacters by remember { mutableStateOf(listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled())) }
    var activeCharacterId by remember { mutableStateOf("miria") }
    var storeCatalog by remember { mutableStateOf<List<io.github.mistyrinka.miria.core.model.CharacterIndexEntry>>(emptyList()) }
    var storeStatusMsg by remember { mutableStateOf<String?>(null) }
    var storeLoading by remember { mutableStateOf(false) }
    var storeErrorMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(charStorePrefs) {
        charStorePrefs.installedFlow.collect { installedCharacters = it }
    }
    LaunchedEffect(charStorePrefs) {
        charStorePrefs.activeIdFlow.collect { activeCharacterId = it }
    }
    var browserSettings by remember { mutableStateOf(io.github.mistyrinka.miria.core.model.BrowserSettings()) }
    val webViewController = remember(baseContext) { io.github.mistyrinka.miria.browser.MiriaWebViewController(baseContext) }
    val browserGuard = remember {
        io.github.mistyrinka.miria.core.agent.BrowserSessionGuard(
            maxStepsProvider = { browserSettings.maxStepsPerTask },
            timeoutMsProvider = { browserSettings.taskTimeoutSeconds * 1000L }
        )
    }
    LaunchedEffect(browserPrefs) {
        browserPrefs.settingsFlow.collect { browserSettings = it }
    }
    var notifSettings by remember { mutableStateOf(io.github.mistyrinka.miria.core.model.NotificationSettings()) }
    var recentNotifs by remember { mutableStateOf<List<io.github.mistyrinka.miria.core.model.CapturedNotification>>(emptyList()) }
    var allTodos by remember { mutableStateOf<List<io.github.mistyrinka.miria.core.model.TodoItem>>(emptyList()) }
    val conversationRepo = remember(db) { ConversationRepository(db.conversationDao()) }
    val conversationSummaryStore = remember(baseContext) { io.github.mistyrinka.miria.data.ConversationSummaryStore(baseContext) }
    var appSettingsSnapshot by remember { mutableStateOf(io.github.mistyrinka.miria.data.MiriaAppSettings()) }
    var currentRollingSummary by remember { mutableStateOf(io.github.mistyrinka.miria.data.ConversationRollingSummary()) }
    val conversationSession = remember(conversationRepo, appPrefs) {
        ConversationSession(conversationRepo, appPrefs.activeConversationStore)
    }
    var startupFontReady by remember { mutableStateOf(false) }
    var startupLanguageReady by remember { mutableStateOf(false) }
    var customSystemPrompt by remember { mutableStateOf("") }
    var advancedReturnScreen by remember { mutableStateOf(MiriaScreen.Chat) }
    var fromSettingsHub by remember { mutableStateOf(false) }
    val proactivePrefs = remember(baseContext) { io.github.mistyrinka.miria.data.ProactivePreferences(baseContext) }
    val proactiveLogRepo = remember(db) { io.github.mistyrinka.miria.data.ProactiveLogRepository(db.proactiveLogDao()) }
    var proactiveSettings by remember { mutableStateOf(io.github.mistyrinka.miria.core.model.ProactiveSettings()) }
    var proactiveLogs by remember { mutableStateOf<List<io.github.mistyrinka.miria.core.model.ProactiveLogEntry>>(emptyList()) }
    var scrollToMessageId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(proactivePrefs) {
        proactivePrefs.settingsFlow.collect { savedProactive ->
            proactiveSettings = savedProactive
            io.github.mistyrinka.miria.proactive.ProactiveScheduler.sync(baseContext, savedProactive)
        }
    }
    LaunchedEffect(proactiveLogRepo) {
        proactiveLogRepo.observeRecent(40).collect { proactiveLogs = it }
    }
    val weatherPrefs = remember(baseContext) { io.github.mistyrinka.miria.data.WeatherPreferences(baseContext) }
    val weatherClient = remember { io.github.mistyrinka.miria.data.OpenMeteoClient() }
    var weatherSettings by remember { mutableStateOf(io.github.mistyrinka.miria.core.model.WeatherSettings()) }
    var weather by remember { mutableStateOf<io.github.mistyrinka.miria.core.model.WeatherForecast?>(null) }
    LaunchedEffect(weatherPrefs) {
        weatherPrefs.flow.collect { savedWeather ->
            weatherSettings = savedWeather
            io.github.mistyrinka.miria.WeatherReminderWorker.sync(
                baseContext,
                savedWeather.effectiveCity(io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(baseContext)) != null && savedWeather.alertsEnabled
            )
        }
    }
    LaunchedEffect(weatherSettings.useCurrentLocation, weatherSettings.city, weatherSettings.currentLocation) {
        weather = null
        val city = weatherSettings.effectiveCity(io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(baseContext)) ?: return@LaunchedEffect
        while (true) {
            try {
                weather = weatherClient.forecast(city)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep the last available forecast until the next refresh.
            }
            delay(30 * 60 * 1000L)
        }
    }

    var themeMode by remember { mutableStateOf(initialThemeMode) }
    val usageRepo = remember(db) { UsageRepository(db.usageDao()) }
    val voiceController = remember(baseContext, usageRepo) { io.github.mistyrinka.miria.voice.MiriaVoiceController(baseContext, usageRepo) }
    androidx.compose.runtime.DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }
    var usageRecords by remember { mutableStateOf<List<io.github.mistyrinka.miria.core.model.UsageRecord>>(emptyList()) }
    var permissionStatus by remember { mutableStateOf(MiriaPermissions.read(baseContext)) }
    var permissionRefresh by remember { mutableIntStateOf(0) }
    var openRouterResult by remember { mutableStateOf(OpenRouterOAuthUiResult()) }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionRefresh++ }
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) permissionRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(permissionRefresh) {
        permissionStatus = MiriaPermissions.read(baseContext)
    }
    val weatherLocationGranted = permissionStatus.location == io.github.mistyrinka.miria.ui.screens.PermissionGrantState.GRANTED ||
        io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(baseContext)
    LaunchedEffect(weatherSettings.useCurrentLocation, weatherLocationGranted, permissionRefresh) {
        io.github.mistyrinka.miria.WeatherReminderWorker.sync(
            baseContext,
            weatherSettings.effectiveCity(weatherLocationGranted) != null && weatherSettings.alertsEnabled
        )
        if (!weatherSettings.useCurrentLocation || !weatherLocationGranted) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(if (weatherSettings.currentLocation != null) 1500L else 0L)
            val saved = weatherSettings
            val option = languagePrefs.languageOptionFlow.first()
            val localized = MiriaLanguagePreferences.createLocalizedContext(baseContext, option)
            val result = io.github.mistyrinka.miria.data.CoarseLocation.resolve(
                baseContext,
                java.util.Locale.forLanguageTag(localized.getString(R.string.miria_locale)),
                localized.getString(R.string.weather_current_location)
            )
            if (result != null && result != saved.currentLocation) weatherPrefs.refreshCurrentLocation(result)
            kotlinx.coroutines.delay(30 * 60 * 1000L)
        }
    }
    LaunchedEffect(weatherLocationGranted, weatherSettings.useCurrentLocation) {
        if (weatherLocationGranted && weatherSettings.useCurrentLocation) {
            val city = weatherSettings.currentLocation
            if (city != null && weather == null) {
                try {
                    val fetched = weatherClient.forecast(city)
                    if (weatherSettings.effectiveCity(true) == city) weather = fetched
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }
    LaunchedEffect(usageRepo) {
        usageRepo.observeAll().collect { usageRecords = it }
    }
    LaunchedEffect(notifPrefs) {
        notifPrefs.settingsFlow.collect { notifSettings = it }
    }
    LaunchedEffect(notifRepo) {
        notifRepo.observeRecent(50).collect { recentNotifs = it }
    }
    var state by remember { mutableStateOf(initialState) }
    LaunchedEffect(todoRepo) {
        todoRepo.observeAll().collect { list ->
            allTodos = list
            state = state.copy(openTodos = list.filter { !it.isDone })
        }
    }
    LaunchedEffect(permissionStatus.calendarRead) {
        if (calendarRepo.hasReadPermission()) {
            val evs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { calendarRepo.upcomingEvents(48L) }
            state = state.copy(upcomingEvents = evs)
        }
    }
    var mainConversationId by remember { mutableStateOf<String?>(null) }
    var initializedOnboardingCheck by remember { mutableStateOf(false) }

    LaunchedEffect(state.screen, state.conversationId, mainConversationId) {
        io.github.mistyrinka.miria.proactive.MiriaForegroundTracker.setOnMainChat(
            state.screen == MiriaScreen.Chat &&
                (mainConversationId == null || state.conversationId == mainConversationId)
        )
    }
    LaunchedEffect(chatDeepLinkUri) {
        val uri = chatDeepLinkUri ?: return@LaunchedEffect
        val targetMsgId = uri.getQueryParameter("messageId")
        val logId = uri.getQueryParameter("logId")
        onChatDeepLinkConsumed()
        val loaded = conversationSession.openMain()
        mainConversationId = loaded.id
        state = state.copy(
            screen = MiriaScreen.Chat,
            isDrawerOpen = false,
            conversationId = loaded.id,
            messages = loaded.messages.map {
                ChatMessage(id = it.id, isUser = it.role == MessageRole.USER, text = it.text)
            }
        )
        if (!targetMsgId.isNullOrBlank()) scrollToMessageId = targetMsgId
        if (!logId.isNullOrBlank()) {
            proactiveLogRepo.updateStatus(logId, io.github.mistyrinka.miria.core.model.ProactiveStatus.OPENED)
            proactivePrefs.recordEngaged(null)
        }
    }
    LaunchedEffect(oauthCallbackUri) {
        val uri = oauthCallbackUri ?: return@LaunchedEffect
        val code = uri.getQueryParameter("code")
        val prefs = baseContext.getSharedPreferences("miria_oauth", android.content.Context.MODE_PRIVATE)
        val verifier = prefs.getString("openrouter_verifier", null)
        onOAuthCallbackConsumed()
        if (code.isNullOrBlank() || verifier.isNullOrBlank()) {
            openRouterResult = OpenRouterOAuthUiResult(error = uri.getQueryParameter("error") ?: "missing code")
        } else {
            openRouterResult = OpenRouterOAuthUiResult(pending = true)
            val exchanged = runCatching { OpenRouterOAuth().exchangeCode(code, verifier) }
            prefs.edit().remove("openrouter_verifier").apply()
            openRouterResult = exchanged.fold(
                onSuccess = { OpenRouterOAuthUiResult(key = it) },
                onFailure = { OpenRouterOAuthUiResult(error = it.message ?: "exchange failed") }
            )
        }
        fromSettingsHub = false
        state = state.copy(screen = MiriaScreen.ModelsSettings)
    }

    var browserTaskJob by remember { mutableStateOf<Job?>(null) }
    var streamingJob by remember { mutableStateOf<Job?>(null) }
    var exitHintJob by remember { mutableStateOf<Job?>(null) }
    var lastUserPrompt by remember { mutableStateOf<String?>(null) }

    val embeddingClient = remember(appPrefs, keyVault) {
        CloudProviderEmbeddingClient(
            providerConfigProvider = {
                val cfg = appPrefs.currentSettings().activeProvider ?: return@CloudProviderEmbeddingClient null
                cfg to keyVault.getApiKey(cfg.id)
            }
        )
    }
    val memoryRetriever = remember(memoryStore, embeddingClient) {
        HybridMemoryRetriever(memoryStore, embeddingClient)
    }
    val memoryExtractor = remember(memoryStore, embeddingClient) {
        MemoryExtractor(memoryStore, embeddingClient)
    }
    val calendarGateway = remember(calendarRepo) {
        object : io.github.mistyrinka.miria.core.agent.CalendarToolGateway {
            override fun hasReadPermission(): Boolean = calendarRepo.hasReadPermission()
            override fun hasWritePermission(): Boolean = calendarRepo.hasWritePermission()
            override suspend fun listEvents(startMs: Long, endMs: Long) =
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { calendarRepo.listEvents(startMs, endMs) }
            override suspend fun requestCreateEventConfirmation(draft: io.github.mistyrinka.miria.core.model.PendingCalendarEvent) {
                state = state.copy(pendingCalendarEvent = draft)
            }
        }
    }
    val todoGateway = remember(todoRepo, proactivePrefs) {
        object : io.github.mistyrinka.miria.core.agent.TodoToolGateway {
            override suspend fun addTodo(title: String, dueAtMs: Long?, notes: String, explicitTime: Boolean): io.github.mistyrinka.miria.core.model.TodoItem {
                val created = todoRepo.add(title, dueAtMs, notes, state.conversationId, explicitTime)
                if (dueAtMs != null) {
                    val ps = proactivePrefs.currentSettings()
                    io.github.mistyrinka.miria.proactive.ProactiveScheduler.scheduleReminder(baseContext, created.id, dueAtMs, ps.exactRemindersEnabled)
                }
                return created
            }
            override suspend fun listTodos(includeDone: Boolean) = if (includeDone) todoRepo.listAll() else todoRepo.listOpen()
            override suspend fun completeTodo(queryOrId: String): io.github.mistyrinka.miria.core.model.TodoItem? {
                val match = todoRepo.findMatchingOpen(queryOrId) ?: return null
                todoRepo.setDone(match.id, true)
                return match.copy(isDone = true)
            }
        }
    }
    val proactiveGateway = remember(proactivePrefs) {
        object : io.github.mistyrinka.miria.core.agent.ProactiveToolGateway {
            override suspend fun updateSettings(transform: (io.github.mistyrinka.miria.core.model.ProactiveSettings) -> io.github.mistyrinka.miria.core.model.ProactiveSettings): io.github.mistyrinka.miria.core.model.ProactiveSettings {
                val updated = proactivePrefs.update(transform)
                io.github.mistyrinka.miria.proactive.ProactiveScheduler.sync(baseContext, updated)
                return updated
            }
        }
    }
    val agentLoop = remember(memoryStore, memoryRetriever, embeddingClient, calendarGateway, todoGateway, proactiveGateway) {
        AgentLoop(
            ToolRegistry(
                listOf(
                    GetTimeTool(),
                    RememberFactTool(memoryStore, embeddingClient, onRemembered = { saved ->
                        state = state.copy(
                            recentRememberedFact = io.github.mistyrinka.miria.core.model.RememberedFactNotice(
                                memoryId = saved.id,
                                content = saved.content,
                                kind = saved.kind
                            )
                        )
                    }),
                    RecallMemoryTool(memoryRetriever),
                    io.github.mistyrinka.miria.core.agent.ListEventsTool(calendarGateway),
                    io.github.mistyrinka.miria.core.agent.CreateEventTool(calendarGateway),
                    io.github.mistyrinka.miria.core.agent.AddTodoTool(todoGateway),
                    io.github.mistyrinka.miria.core.agent.ListTodosTool(todoGateway),
                    io.github.mistyrinka.miria.core.agent.CompleteTodoTool(todoGateway),
                    io.github.mistyrinka.miria.core.agent.UpdateProactiveSettingsTool(proactiveGateway),
                    io.github.mistyrinka.miria.core.agent.ListRecentNotificationsTool(
                        object : io.github.mistyrinka.miria.core.agent.NotificationToolGateway {
                            override fun isListenerEnabled() = io.github.mistyrinka.miria.notifications.MiriaNotificationListener.isEnabled(baseContext)
                            override suspend fun listRecent(appQuery: String?, sinceMs: Long, limit: Int) = notifRepo.listRecent(appQuery, sinceMs, limit)
                            override suspend fun suggestTodoFromNotification(suggestion: io.github.mistyrinka.miria.core.model.PendingTodoSuggestion) {
                                state = state.copy(pendingTodoSuggestion = suggestion)
                            }
                        }
                    ),
                    io.github.mistyrinka.miria.core.agent.SummarizeNotificationsTool(
                        object : io.github.mistyrinka.miria.core.agent.NotificationToolGateway {
                            override fun isListenerEnabled() = io.github.mistyrinka.miria.notifications.MiriaNotificationListener.isEnabled(baseContext)
                            override suspend fun listRecent(appQuery: String?, sinceMs: Long, limit: Int) = notifRepo.listRecent(appQuery, sinceMs, limit)
                            override suspend fun suggestTodoFromNotification(suggestion: io.github.mistyrinka.miria.core.model.PendingTodoSuggestion) {
                                state = state.copy(pendingTodoSuggestion = suggestion)
                            }
                        }
                    ),
                    *run {
                        val gw = object : io.github.mistyrinka.miria.core.agent.BrowserToolGateway {
                            override fun currentSettings() = browserSettings
                            override fun lastSnapshot() = webViewController.lastSnapshot
                            override suspend fun openUrl(url: String): io.github.mistyrinka.miria.core.model.BrowserPageSnapshot {
                                state = state.copy(
                                    browserMode = if (state.browserMode == BrowserMode.Expanded) BrowserMode.Expanded else BrowserMode.Collapsed,
                                    isBrowserWorking = true,
                                    browserUrl = url,
                                    browserStatusLine = baseContext.getString(R.string.browser_status_opening)
                                )
                                val snap = webViewController.openUrl(url)
                                state = state.copy(
                                    isBrowserWorking = false,
                                    browserUrl = snap.url.ifBlank { url },
                                    browserPageTitle = snap.title,
                                    browserStatusLine = baseContext.getString(R.string.browser_status_reading)
                                )
                                return snap
                            }
                            override suspend fun readPage(): io.github.mistyrinka.miria.core.model.BrowserPageSnapshot {
                                state = state.copy(
                                    isBrowserWorking = true,
                                    browserStatusLine = baseContext.getString(R.string.browser_status_reading)
                                )
                                val snap = webViewController.readPage()
                                state = state.copy(
                                    isBrowserWorking = false,
                                    browserUrl = snap.url.ifBlank { state.browserUrl },
                                    browserPageTitle = snap.title
                                )
                                return snap
                            }
                            override suspend fun clickElement(elementId: Int): io.github.mistyrinka.miria.core.model.BrowserPageSnapshot {
                                state = state.copy(
                                    isBrowserWorking = true,
                                    browserStatusLine = baseContext.getString(R.string.browser_status_interacting)
                                )
                                val snap = webViewController.clickElement(elementId)
                                state = state.copy(
                                    isBrowserWorking = false,
                                    browserUrl = snap.url.ifBlank { state.browserUrl },
                                    browserPageTitle = snap.title
                                )
                                return snap
                            }
                            override suspend fun typeIntoElement(elementId: Int, text: String): io.github.mistyrinka.miria.core.model.BrowserPageSnapshot {
                                state = state.copy(
                                    isBrowserWorking = true,
                                    browserStatusLine = baseContext.getString(R.string.browser_status_interacting)
                                )
                                val snap = webViewController.typeIntoElement(elementId, text)
                                state = state.copy(isBrowserWorking = false)
                                return snap
                            }
                            override suspend fun scroll(direction: String): io.github.mistyrinka.miria.core.model.BrowserPageSnapshot {
                                return webViewController.scroll(direction)
                            }
                            override suspend fun goBack(): io.github.mistyrinka.miria.core.model.BrowserPageSnapshot {
                                return webViewController.goBack()
                            }
                            override suspend fun captureScreenshot(): String? = webViewController.captureScreenshotBase64()
                            override suspend fun closeBrowser() {
                                webViewController.closeAndReset()
                                state = state.copy(
                                    browserMode = BrowserMode.None,
                                    isBrowserWorking = false,
                                    browserUrl = null,
                                    browserPageTitle = null,
                                    browserStatusLine = null,
                                    browserManualTakeover = false,
                                    pendingBrowserConfirmation = null
                                )
                            }
                            override suspend fun handOverForLogin(url: String, reason: String) {
                                state = state.copy(
                                    browserMode = BrowserMode.Expanded,
                                    isBrowserWorking = false,
                                    browserManualTakeover = true,
                                    browserStatusLine = baseContext.getString(R.string.browser_manual_mode)
                                )
                            }
                            override suspend fun requestConfirmation(confirmation: io.github.mistyrinka.miria.core.model.PendingBrowserConfirmation) {
                                state = state.copy(
                                    isBrowserWorking = false,
                                    pendingBrowserConfirmation = confirmation
                                )
                            }
                            override suspend fun recordActivity(action: String, detail: String, url: String) {
                                val entry = io.github.mistyrinka.miria.core.model.BrowserActivityEntry(
                                    id = java.util.UUID.randomUUID().toString(),
                                    conversationId = state.conversationId ?: "default",
                                    action = action,
                                    detail = detail,
                                    url = url
                                )
                                state = state.copy(browserActivityLog = (listOf(entry) + state.browserActivityLog).take(50))
                            }
                            override fun detectRisk(
                                toolName: String,
                                element: io.github.mistyrinka.miria.core.model.BrowserElement?,
                                url: String,
                                strictness: io.github.mistyrinka.miria.core.model.BrowserConfirmationStrictness
                            ) = io.github.mistyrinka.miria.data.BrowserSafety.detectSensitiveAction(toolName, element, url, strictness)
                            override fun isPassword(element: io.github.mistyrinka.miria.core.model.BrowserElement?) =
                                io.github.mistyrinka.miria.data.BrowserSafety.isPasswordField(element)
                            override fun wrapUntrusted(snapshot: io.github.mistyrinka.miria.core.model.BrowserPageSnapshot) =
                                io.github.mistyrinka.miria.data.BrowserSafety.wrapUntrustedPageContent(snapshot)
                        }
                        arrayOf(
                            io.github.mistyrinka.miria.core.agent.OpenUrlTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.WebSearchBrowserTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.ReadPageTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.ClickElementTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.TypeElementTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.ScrollBrowserTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.BackBrowserTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.ScreenshotBrowserTool(gw, browserGuard),
                            io.github.mistyrinka.miria.core.agent.CloseBrowserTool(gw, browserGuard)
                        )
                    },
                    *run {
                        val appGw = object : io.github.mistyrinka.miria.core.agent.AppControlToolGateway {
                            override fun isFlavorSupported() = BuildConfig.ACCESSIBILITY_CONTROL_ENABLED
                            override fun isServiceConnected() = io.github.mistyrinka.miria.accessibility.AppControlBridge.isConnected
                            override fun currentSettings() = appControlSettings
                            override fun listControllableApps() = io.github.mistyrinka.miria.accessibility.AppIntentLauncher.DEFAULT_SUGGESTED_APPS
                            override fun isBlockedPackage(packageName: String) = io.github.mistyrinka.miria.data.AppControlSafety.isAlwaysBlockedPackage(packageName)
                            override fun isAllowedPackage(packageName: String) = io.github.mistyrinka.miria.data.AppControlSafety.isPackageAllowed(packageName, appControlSettings)
                            override fun buildIntent(
                                action: io.github.mistyrinka.miria.core.model.AppIntentAction,
                                query: String,
                                phone: String,
                                hour: Int?,
                                minute: Int?,
                                durationSeconds: Int?,
                                label: String
                            ) = io.github.mistyrinka.miria.data.AppControlSafety.buildIntentSpec(action, query, phone, hour, minute, durationSeconds, label)
                            override suspend fun launchIntent(spec: io.github.mistyrinka.miria.core.model.AppIntentSpec): String {
                                return io.github.mistyrinka.miria.accessibility.AppIntentLauncher.launchIntent(baseContext, spec)
                            }
                            override suspend fun launchApp(packageOrName: String): String {
                                state = state.copy(appControlStatusLine = packageOrName)
                                io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.showOverlay(packageOrName) {
                                    state = state.copy(appControlStatusLine = null)
                                }
                                return io.github.mistyrinka.miria.accessibility.AppIntentLauncher.launchPackageOrName(baseContext, packageOrName)
                            }
                            override suspend fun readScreen(): io.github.mistyrinka.miria.core.model.ScreenSnapshot {
                                val snap = io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.readCurrentScreen()
                                    ?: io.github.mistyrinka.miria.core.model.ScreenSnapshot("")
                                lastAppSnap = snap
                                return snap
                            }
                            private var lastAppSnap: io.github.mistyrinka.miria.core.model.ScreenSnapshot? = null
                            override fun lastSnapshot() = lastAppSnap
                            override fun serializeSnapshot(snapshot: io.github.mistyrinka.miria.core.model.ScreenSnapshot) =
                                io.github.mistyrinka.miria.data.AppControlSafety.serializeSnapshot(snapshot)
                            override fun detectRisk(toolName: String, node: io.github.mistyrinka.miria.core.model.UiNodeElement?, packageName: String) =
                                io.github.mistyrinka.miria.data.AppControlSafety.detectSensitiveAction(toolName, node, packageName)
                            override suspend fun tapElement(elementId: Int): io.github.mistyrinka.miria.core.model.ScreenSnapshot {
                                val snap = io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.tapNode(elementId)
                                    ?: io.github.mistyrinka.miria.core.model.ScreenSnapshot("")
                                lastAppSnap = snap
                                return snap
                            }
                            override suspend fun typeIntoElement(elementId: Int, text: String): io.github.mistyrinka.miria.core.model.ScreenSnapshot {
                                val snap = io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.typeIntoNode(elementId, text)
                                    ?: io.github.mistyrinka.miria.core.model.ScreenSnapshot("")
                                lastAppSnap = snap
                                return snap
                            }
                            override suspend fun scroll(direction: String): io.github.mistyrinka.miria.core.model.ScreenSnapshot {
                                val snap = io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.scroll(direction)
                                    ?: io.github.mistyrinka.miria.core.model.ScreenSnapshot("")
                                lastAppSnap = snap
                                return snap
                            }
                            override suspend fun performGlobalAction(action: String): Boolean {
                                return io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.globalAction(action) ?: false
                            }
                            override suspend fun stopControl() {
                                io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.hideOverlay()
                                state = state.copy(appControlStatusLine = null, pendingAppControlConfirmation = null)
                            }
                            override suspend fun requestConfirmation(confirmation: io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation) {
                                state = state.copy(pendingAppControlConfirmation = confirmation)
                            }
                            override suspend fun recordActivity(action: String, detail: String, target: String) {
                                val entry = io.github.mistyrinka.miria.core.model.BrowserActivityEntry(
                                    id = java.util.UUID.randomUUID().toString(),
                                    conversationId = state.conversationId ?: "default",
                                    action = action,
                                    detail = detail,
                                    url = target
                                )
                                state = state.copy(browserActivityLog = (listOf(entry) + state.browserActivityLog).take(50))
                            }
                        }
                        arrayOf(
                            io.github.mistyrinka.miria.core.agent.ListAppsTool(appGw),
                            io.github.mistyrinka.miria.core.agent.LaunchAppTool(appGw, appControlGuard),
                            io.github.mistyrinka.miria.core.agent.ReadScreenTool(appGw, appControlGuard),
                            io.github.mistyrinka.miria.core.agent.TapElementTool(appGw, appControlGuard),
                            io.github.mistyrinka.miria.core.agent.TypeInAppTool(appGw, appControlGuard),
                            io.github.mistyrinka.miria.core.agent.ScrollAppTool(appGw, appControlGuard),
                            io.github.mistyrinka.miria.core.agent.GlobalActionTool(appGw, appControlGuard),
                            io.github.mistyrinka.miria.core.agent.StopAppControlTool(appGw, appControlGuard)
                        )
                    },
                    *run {
                        val mcpGw = object : io.github.mistyrinka.miria.core.agent.McpToolExecutionGateway {
                            override fun namespacedName(serverName: String, toolName: String) =
                                io.github.mistyrinka.miria.core.mcp.McpSafety.namespacedToolName(serverName, toolName)
                            override fun requiresConfirmation(server: io.github.mistyrinka.miria.core.model.McpServerConfig, tool: io.github.mistyrinka.miria.core.model.McpToolInfo) =
                                io.github.mistyrinka.miria.core.mcp.McpSafety.requiresConfirmation(tool, server.confirmationPolicy)
                            override fun wrapUntrustedResult(serverName: String, toolName: String, rawResult: String) =
                                io.github.mistyrinka.miria.core.mcp.McpSafety.wrapUntrustedToolResult(serverName, toolName, rawResult)
                            override suspend fun executeRemoteTool(
                                server: io.github.mistyrinka.miria.core.model.McpServerConfig,
                                toolName: String,
                                argumentsJson: String
                            ): Pair<String, Boolean> {
                                return runCatching {
                                    val client = io.github.mistyrinka.miria.core.mcp.McpClient(
                                        serverUrl = server.url,
                                        authHeaders = buildMcpHeaders(server)
                                    )
                                    val res = client.callTool(toolName, argumentsJson)
                                    res.text to res.isError
                                }.getOrElse { err ->
                                    (err.message ?: "MCP call failed") to true
                                }
                            }
                            override suspend fun requestConfirmation(confirmation: io.github.mistyrinka.miria.core.model.PendingMcpConfirmation) {
                                state = state.copy(pendingMcpConfirmation = confirmation)
                            }
                            override suspend fun emitToolChip(chip: io.github.mistyrinka.miria.core.model.ChatToolChip) {
                                state = state.copy(mcpToolChips = (state.mcpToolChips + chip).takeLast(12))
                            }
                            override suspend fun recordActivity(serverName: String, toolName: String, detail: String) {
                                val entry = io.github.mistyrinka.miria.core.model.BrowserActivityEntry(
                                    id = java.util.UUID.randomUUID().toString(),
                                    conversationId = state.conversationId ?: "default",
                                    action = "mcp:$serverName/$toolName",
                                    detail = detail,
                                    url = serverName
                                )
                                state = state.copy(browserActivityLog = (listOf(entry) + state.browserActivityLog).take(50))
                            }
                        }
                        mcpServers.filter { it.enabled }.flatMap { srv ->
                            srv.discoveredTools.filter { it.enabled }.map { tool ->
                                io.github.mistyrinka.miria.core.agent.McpDynamicTool(srv, tool, mcpGw)
                            }
                        }.toTypedArray()
                    }
                )
            )
        )
    }

    LaunchedEffect(fontPrefs) {
        fontPrefs.fontWeightSettingFlow.collect { saved ->
            state = state.copy(fontWeightSetting = saved)
            startupFontReady = true
        }
    }

    LaunchedEffect(languagePrefs) {
        languagePrefs.languageOptionFlow.collect { saved ->
            state = state.copy(languageOption = saved)
            startupLanguageReady = true
        }
    }

    var conversationReady by remember { mutableStateOf(false) }
    var conversationTransition by remember { mutableStateOf(false) }
    var skipDemoModeTransitionReload by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<ConversationHistoryItem>>(emptyList()) }

    LaunchedEffect(conversationRepo) {
        conversationRepo.observeHistory().collect { history = it }
    }

    fun applyConversation(loaded: LoadedConversation, demo: Boolean = state.demoModeEnabled) {
        lastUserPrompt = null
        state = state.copy(
            conversationId = loaded.id,
            demoModeEnabled = demo,
            messages = if (demo && loaded.id == null) defaultIdleMessages()
                else loaded.messages.map { it.toChatMessage() },
            isStreaming = false,
            activeToolStatus = null,
            chatError = null,
            browserMode = BrowserMode.None,
            isBrowserWorking = false,
            contextChipLabel = null
        )
    }

    suspend fun stopChatGeneration() {
        val job = streamingJob
        val browser = browserTaskJob
        job?.cancelAndJoin()
        browser?.cancelAndJoin()
        streamingJob = null
        browserTaskJob = null
    }

    LaunchedEffect(memoryStore) {
        memoryStore.observeAll().collect { list ->
            state = state.copy(memories = list)
        }
    }

    LaunchedEffect(state.conversationId, appSettingsSnapshot) {
        val cid = state.conversationId
        val activeForConv = appSettingsSnapshot.isTokenSaverActiveFor(cid)
        if (state.tokenSaverEnabled != appSettingsSnapshot.tokenSaverEnabled ||
            state.tokenSaverActiveForConversation != activeForConv ||
            state.tokenSaverRecentTurns != appSettingsSnapshot.tokenSaverRecentTurns
        ) {
            state = state.copy(
                tokenSaverEnabled = appSettingsSnapshot.tokenSaverEnabled,
                tokenSaverActiveForConversation = activeForConv,
                tokenSaverRecentTurns = appSettingsSnapshot.tokenSaverRecentTurns
            )
        }
    }
    LaunchedEffect(state.conversationId, conversationSummaryStore) {
        val cid = state.conversationId
        if (cid.isNullOrBlank()) {
            currentRollingSummary = io.github.mistyrinka.miria.data.ConversationRollingSummary()
        } else {
            conversationSummaryStore.observe(cid).collect { currentRollingSummary = it }
        }
    }

    LaunchedEffect(appPrefs) {
        var previousSavedDemo: Boolean? = null
        appPrefs.settingsFlow.collect { saved ->
            val first = previousSavedDemo == null
            val changedMode = !first && previousSavedDemo != saved.demoModeEnabled
            previousSavedDemo = saved.demoModeEnabled
            val needsPrivacyNow = io.github.mistyrinka.miria.data.ConsentGate.needsPrivacyConsent(
                saved.acceptedPrivacyPolicyVersion
            )
            val launchDest = if (!initializedOnboardingCheck) {
                io.github.mistyrinka.miria.data.ConsentGate.resolveLaunchDestination(
                    acceptedPrivacyVersion = saved.acceptedPrivacyPolicyVersion,
                    onboardingCompleted = saved.onboardingCompleted,
                    hasProviders = saved.providers.isNotEmpty()
                )
            } else null
            initializedOnboardingCheck = true
            val nextScreen = when {
                needsPrivacyNow -> MiriaScreen.PrivacyConsent
                launchDest == io.github.mistyrinka.miria.data.LaunchDestination.ONBOARDING -> MiriaScreen.Onboarding
                else -> state.screen
            }
            state = state.copy(
                providers = saved.providers,
                defaultProviderId = saved.defaultProviderId,
                demoModeEnabled = if (first || changedMode) saved.demoModeEnabled else state.demoModeEnabled,
                memoryStorageMode = saved.memoryStorageMode,
                autoMemoryExtraction = saved.autoMemoryExtraction,
                onboardingCompleted = saved.onboardingCompleted,
                screen = nextScreen
            )
            appSettingsSnapshot = saved
            themeMode = saved.themeMode
            customSystemPrompt = saved.customSystemPrompt
            appPrefs.startupTheme.write(saved.themeMode)
            if (first) {
                try {
                    val restored = conversationSession.restore(createMainForDemo = saved.demoModeEnabled)
                    mainConversationId = appPrefs.activeConversationStore.mainConversationId()
                    applyConversation(restored, saved.demoModeEnabled)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    state = state.copy(
                        conversationId = null,
                        messages = emptyList(),
                        chatError = e.localizedMessage
                    )
                } finally {
                    conversationReady = true
                }
            } else if (changedMode) {
                if (skipDemoModeTransitionReload) {
                    skipDemoModeTransitionReload = false
                } else {
                    stopChatGeneration()
                    if (!saved.demoModeEnabled) {
                        applyConversation(conversationSession.restore(), false)
                    } else {
                        state = state.copy(
                            conversationId = null,
                            demoModeEnabled = true,
                            messages = defaultIdleMessages(),
                            isStreaming = false,
                            activeToolStatus = null,
                            chatError = null
                        )
                    }
                }
            }
        }
    }

    val localizedContext = remember(baseContext, state.languageOption) {
        MiriaLanguagePreferences.createLocalizedContext(baseContext, state.languageOption)
    }

    fun formatLlmError(err: LlmError): String = when (err) {
        is LlmError.Network -> localizedContext.getString(R.string.chat_network_error)
        is LlmError.Auth -> localizedContext.getString(R.string.chat_auth_error)
        is LlmError.RateLimited -> localizedContext.getString(R.string.chat_rate_limit_error)
        else -> localizedContext.getString(R.string.chat_generic_error, err.message)
    }

    fun triggerBrowserTask(prompt: String) {
        browserTaskJob?.cancel()
        val baseIdx = state.messages.size
        state = state.copy(
            inputText = "",
            isAttachmentSheetOpen = false,
            browserMode = BrowserMode.Collapsed,
            isBrowserWorking = true,
            messages = state.messages + ChatMessage(
                id = "u_$baseIdx",
                isUser = true,
                text = prompt
            ) + ChatMessage(
                id = "a_work_$baseIdx",
                isUser = false,
                text = "Checking Jeju Stay listings for you...",
                hasAppearGlow = true
            )
        )
        browserTaskJob = scope.launch {
            delay(4200L)
            state = state.copy(
                isBrowserWorking = false,
                browserMode = BrowserMode.None,
                contextChipLabel = "Jeju Stay",
                messages = state.messages + ChatMessage(
                    id = "a_done_${state.messages.size}",
                    isUser = false,
                    text = "Sea House is the best match — $128 a night with an ocean balcony."
                )
            )
        }
    }

    fun sendRealAiTurn(prompt: String, immediateMemory: MemoryEntry? = null) {
        val providerCfg = state.activeProvider
        if (providerCfg == null) {
            state = state.copy(
                chatError = localizedContext.getString(R.string.chat_no_model_error)
            )
            return
        }
        val apiKey = keyVault.getApiKey(providerCfg.id)
        val provider = LlmProviderFactory.create(providerCfg, apiKey)

        lastUserPrompt = prompt
        streamingJob?.cancel()

        val userMsgId = "u_${UUID.randomUUID()}"
        val assistantMsgId = "a_${UUID.randomUUID()}"
        val updatedMessages = state.messages +
            ChatMessage(id = userMsgId, isUser = true, text = prompt) +
            ChatMessage(id = assistantMsgId, isUser = false, text = "", isStreaming = true)

        state = state.copy(
            inputText = "",
            chatError = null,
            isStreaming = true,
            activeToolStatus = null,
            messages = updatedMessages
        )

        streamingJob = scope.launch {
            try {
                val convId = state.conversationId ?: conversationSession.openMain().id!!.also {
                    state = state.copy(conversationId = it)
                }
                conversationSession.markActive(convId)
                conversationRepo.appendMessage(convId, MessageRole.USER, prompt, id = userMsgId)

                val tokenSaverActive = appSettingsSnapshot.isTokenSaverActiveFor(convId)
                val tokenSaverConfig = io.github.mistyrinka.miria.core.agent.TokenSaverConfig(
                    enabled = tokenSaverActive,
                    recentTurns = appSettingsSnapshot.tokenSaverRecentTurns
                )
                val recallLimit = if (tokenSaverActive) {
                    io.github.mistyrinka.miria.core.agent.TokenSaverConfig.TOKEN_SAVER_RECALL_TOP_K
                } else {
                    io.github.mistyrinka.miria.core.agent.TokenSaverConfig.DEFAULT_RECALL_TOP_K
                }

                if (immediateMemory != null) saveQuestionPreference(memoryStore, immediateMemory)
                val recalled = if (state.memoryEnabled) {
                    memoryRetriever.recall(prompt, mode = state.memoryStorageMode, limit = recallLimit)
                } else {
                    emptyList()
                }
                val mergedMemories = if (immediateMemory != null) {
                    listOf(immediateMemory) + recalled.filterNot { it.id == immediateMemory.id }
                } else recalled
                val appLocaleTag = localizedContext.getString(R.string.miria_locale)
                val activePersona = installedCharacters.firstOrNull { it.manifest.id == activeCharacterId }?.manifest?.personaSnippet

                // Load authoritative persisted conversation history from Room (includes earlier turns, tool summaries, and proactive messages written to Main chat)
                val persistedStored = conversationRepo.getMessages(convId)
                val savedRolling = conversationSummaryStore.get(convId)
                val rawSysPromptTokens = io.github.mistyrinka.miria.core.model.TokenEstimator.estimate(
                    ContextBuilder.buildSystemPrompt(
                        characterName = state.palette.name,
                        recalledMemories = mergedMemories,
                        appLocale = appLocaleTag,
                        customSystemPrompt = customSystemPrompt,
                        conversationSummary = null,
                        characterPersona = activePersona,
                        compactMode = false
                    )
                )
                val sentSysBaseTokens = io.github.mistyrinka.miria.core.model.TokenEstimator.estimate(
                    ContextBuilder.buildSystemPrompt(
                        characterName = state.palette.name,
                        recalledMemories = mergedMemories,
                        appLocale = appLocaleTag,
                        customSystemPrompt = customSystemPrompt,
                        conversationSummary = null,
                        characterPersona = activePersona,
                        compactMode = tokenSaverActive
                    )
                )
                val windowed = io.github.mistyrinka.miria.core.agent.ConversationWindowManager.buildWindow(
                    storedMessages = persistedStored,
                    modelName = providerCfg.modelName,
                    existingSummary = savedRolling.summary,
                    alreadySummarizedCount = savedRolling.summarizedCount,
                    lastSummarizedMessageId = savedRolling.lastSummarizedMessageId,
                    summarizerProvider = if (tokenSaverActive) null else provider,
                    tokenSaver = tokenSaverConfig,
                    nonBlocking = tokenSaverActive,
                    rawSystemPromptTokens = rawSysPromptTokens,
                    sentSystemPromptTokens = sentSysBaseTokens
                )
                if (!tokenSaverActive && (windowed.summarizedCount != savedRolling.summarizedCount || windowed.rollingSummary != savedRolling.summary)) {
                    conversationSummaryStore.save(
                        convId,
                        io.github.mistyrinka.miria.data.ConversationRollingSummary(
                            summary = windowed.rollingSummary,
                            summarizedCount = windowed.summarizedCount,
                            lastSummarizedMessageId = windowed.lastSummarizedMessageId,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }
                val history = windowed.messages.ifEmpty {
                    listOf(LlmMessage(role = MessageRole.USER, content = prompt))
                }

                val systemPrompt = ContextBuilder.buildSystemPrompt(
                    characterName = state.palette.name,
                    recalledMemories = mergedMemories,
                    appLocale = appLocaleTag,
                    customSystemPrompt = customSystemPrompt,
                    conversationSummary = windowed.rollingSummary.ifBlank { null },
                    characterPersona = activePersona,
                    compactMode = tokenSaverActive
                )

                val streamed = StringBuilder()
                agentLoop.runTurn(
                    provider = provider,
                    modelName = providerCfg.modelName,
                    systemPrompt = systemPrompt,
                    history = history,
                    toolContext = ToolContext(
                        memoryStorageMode = state.memoryStorageMode,
                        recallLimit = recallLimit
                    ),
                    temperature = providerCfg.temperature
                ).collect { event ->
                    when (event) {
                        is AgentEvent.TextDelta -> {
                            streamed.append(event.delta)
                            state = state.copy(
                                activeToolStatus = null,
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) m.copy(text = streamed.toString(), isStreaming = true)
                                    else m
                                }
                            )
                        }
                        is AgentEvent.ReasoningDelta -> Unit
                        is AgentEvent.ToolExecuting -> {
                            state = state.copy(
                                activeToolStatus = localizedContext.getString(R.string.chat_using_tool, event.toolName)
                            )
                        }
                        is AgentEvent.ToolCompleted -> {
                            state = state.copy(activeToolStatus = null)
                        }
                        is AgentEvent.Completed -> {
                            val finalText = event.finalText.ifBlank { streamed.toString() }
                            event.usage?.let { u ->
                                launch {
                                    usageRepo.record(
                                        providerId = providerCfg.id,
                                        providerName = providerCfg.displayName,
                                        model = providerCfg.modelName,
                                        promptTokens = u.promptTokens,
                                        completionTokens = u.completionTokens,
                                        totalTokens = u.totalTokens,
                                        estimated = u.estimated,
                                        savedTokens = if (tokenSaverActive) windowed.estimatedSavedTokens else 0,
                                        requestKind = io.github.mistyrinka.miria.core.model.USAGE_KIND_CHAT
                                    )
                                }
                            }
                            val toolCap = event.toolLog.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                            state = state.copy(
                                isStreaming = false,
                                activeToolStatus = null,
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) {
                                        m.copy(text = finalText, isStreaming = false, toolSummary = toolCap)
                                    } else m
                                }
                            )
                            conversationRepo.appendMessage(convId, MessageRole.ASSISTANT, finalText, toolCap, id = assistantMsgId)

                            if (tokenSaverActive) {
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching {
                                        val latestStored = conversationRepo.getMessages(convId)
                                        val latestSaved = conversationSummaryStore.get(convId)
                                        val chosenProvCfg = appSettingsSnapshot.tokenSaverSummaryProviderId?.let { pid ->
                                            appSettingsSnapshot.providers.firstOrNull { it.id == pid }
                                        } ?: providerCfg
                                        val chosenModel = appSettingsSnapshot.tokenSaverSummaryModel?.takeIf { it.isNotBlank() }
                                            ?: chosenProvCfg.modelName
                                        val sumKey = keyVault.getApiKey(chosenProvCfg.id)
                                        val sumProvider = LlmProviderFactory.create(chosenProvCfg, sumKey)
                                        val updated = io.github.mistyrinka.miria.core.agent.ConversationWindowManager.updateRollingSummaryIncremental(
                                            storedMessages = latestStored,
                                            existingSummary = latestSaved.summary,
                                            alreadySummarizedCount = latestSaved.summarizedCount,
                                            lastSummarizedMessageId = latestSaved.lastSummarizedMessageId,
                                            tokenSaver = tokenSaverConfig,
                                            summarizerModel = chosenModel,
                                            summarizerProvider = sumProvider
                                        )
                                        if (updated != null) {
                                            conversationSummaryStore.save(
                                                convId,
                                                io.github.mistyrinka.miria.data.ConversationRollingSummary(
                                                    summary = updated.summary,
                                                    summarizedCount = updated.summarizedCount,
                                                    lastSummarizedMessageId = updated.lastSummarizedMessageId,
                                                    updatedAtMs = System.currentTimeMillis()
                                                )
                                            )
                                            updated.usage?.let { su ->
                                                usageRepo.record(
                                                    providerId = chosenProvCfg.id,
                                                    providerName = chosenProvCfg.displayName,
                                                    model = chosenModel,
                                                    promptTokens = su.promptTokens,
                                                    completionTokens = su.completionTokens,
                                                    totalTokens = su.totalTokens,
                                                    estimated = su.estimated,
                                                    savedTokens = 0,
                                                    requestKind = io.github.mistyrinka.miria.core.model.USAGE_KIND_SUMMARIZATION
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.memoryEnabled && state.autoMemoryExtraction && finalText.isNotBlank()) {
                                launch {
                                    runCatching {
                                        memoryExtractor.extractAndSave(
                                            provider = provider,
                                            modelName = providerCfg.modelName,
                                            userMessage = prompt,
                                            assistantReply = finalText,
                                            storageMode = state.memoryStorageMode
                                        )
                                    }
                                }
                            }
                        }
                        is AgentEvent.Failed -> {
                            state = state.copy(
                                isStreaming = false,
                                activeToolStatus = null,
                                chatError = formatLlmError(event.error),
                                messages = state.messages.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                                    .map { m -> if (m.id == assistantMsgId) m.copy(isStreaming = false) else m }
                            )
                        }
                    }
                }
            } catch (_: CancellationException) {
                val partial = state.messages.firstOrNull { it.id == assistantMsgId }?.text.orEmpty()
                if (partial.isNotBlank()) {
                    state.conversationId?.let { cid ->
                        runCatching { conversationRepo.appendMessage(cid, MessageRole.ASSISTANT, partial, id = assistantMsgId) }
                    }
                }
                state = state.copy(
                    isStreaming = false,
                    activeToolStatus = null,
                    messages = state.messages
                        .filterNot { it.id == assistantMsgId && it.text.isBlank() }
                        .map { m -> if (m.id == assistantMsgId) m.copy(isStreaming = false) else m }
                )
            }
        }
    }

    fun handleSendPrompt(prompt: String, immediateMemory: MemoryEntry? = null) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || state.isStreaming || !conversationReady || conversationTransition) return

        if (state.demoModeEnabled) {
            if (shouldTriggerBrowserDemo(trimmed)) {
                triggerBrowserTask(trimmed)
            } else {
                val nextIdx = state.messages.size
                state = state.copy(
                    inputText = "",
                    chatError = null,
                    messages = state.messages + ChatMessage(
                        id = "u_$nextIdx",
                        isUser = true,
                        text = trimmed
                    ) + ChatMessage(
                        id = "a_$nextIdx",
                        isUser = false,
                        text = localizedContext.getString(R.string.chat_demo_saved_reply)
                    )
                )
            }
        } else {
            sendRealAiTurn(trimmed, immediateMemory)
        }
    }

    fun changeConversation(action: suspend () -> Unit) {
        if (!conversationReady || conversationTransition) return
        conversationTransition = true
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state = state.copy(chatError = e.localizedMessage)
            } finally {
                conversationTransition = false
            }
        }
    }

    fun startNewConversation() = changeConversation {
        stopChatGeneration()
        val demo = state.demoModeEnabled
        val newId = conversationSession.create()
        mainConversationId = conversationSession.ensureMain()
        applyConversation(LoadedConversation(newId), demo)
        state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Chat, inputText = "")
    }

    fun openConversation(id: String) = changeConversation {
        stopChatGeneration()
        val loaded = conversationSession.open(id)
        if (loaded != null) {
            applyConversation(loaded, state.demoModeEnabled)
            state = state.copy(screen = MiriaScreen.Chat, isDrawerOpen = false, inputText = "")
        }
    }

    fun deleteChatMessage(message: ChatMessage) = changeConversation {
        val convId = state.conversationId
        if (message.isStreaming) stopChatGeneration()
        if (convId != null) conversationSession.deleteMessage(convId, message.id)
        if (state.conversationId == convId) {
            state = state.copy(messages = state.messages.filterNot { it.id == message.id })
        }
        if (message.isUser && lastUserPrompt == message.text) lastUserPrompt = null
    }

    fun deleteConversation(id: String) = changeConversation {
        if (id == conversationSession.ensureMain()) return@changeConversation
        val current = state.conversationId
        if (id == current) stopChatGeneration()
        val replacement = conversationSession.deleteConversation(id, current)
        if (replacement != null) {
            applyConversation(replacement, state.demoModeEnabled)
            if (replacement.id == null) state = state.copy(messages = emptyList())
        }
    }

    fun clearAllConversations() = changeConversation {
        val main = conversationSession.ensureMain()
        if (state.conversationId == main) {
            // Keep any response in Main chat running while removing side chats.
            for (c in conversationRepo.listConversations()) {
                if (c.id != main) conversationSession.deleteConversation(c.id, main)
            }
        } else {
            stopChatGeneration()
            applyConversation(conversationSession.clearAll(), state.demoModeEnabled)
        }
    }

    fun appendLocalUserMessage(text: String) {
        val id = UUID.randomUUID().toString()
        if (state.demoModeEnabled) {
            state = state.copy(messages = state.messages + ChatMessage(id = id, isUser = true, text = text))
        } else {
            changeConversation {
                val convId = state.conversationId ?: conversationSession.openMain().id!!.also {
                    state = state.copy(conversationId = it)
                }
                conversationSession.markActive(convId)
                val saved = conversationRepo.appendMessage(convId, MessageRole.USER, text, id = id)
                state = state.copy(messages = state.messages + saved.toChatMessage())
            }
        }
    }

    val hasOverlayOrSubpage =
        state.isAttachmentSheetOpen ||
        state.isQuestionSheetOpen ||
        state.isDrawerOpen ||
        state.browserMode == BrowserMode.Expanded ||
        (state.screen != MiriaScreen.Chat && state.screen != MiriaScreen.Onboarding)

    // Unified predictive-back handler: closes nested layers first, then double-back returns to launcher
    BackHandler(enabled = true) {
        if (hasOverlayOrSubpage) {
            exitHintJob?.cancel()
            state = when {
                state.isAttachmentSheetOpen -> state.copy(isAttachmentSheetOpen = false, showExitHintPill = false)
                state.isQuestionSheetOpen -> state.copy(isQuestionSheetOpen = false, showExitHintPill = false)
                state.isDrawerOpen -> state.copy(isDrawerOpen = false, showExitHintPill = false)
                state.browserMode == BrowserMode.Expanded -> state.copy(browserMode = BrowserMode.Collapsed, showExitHintPill = false)
                state.screen == MiriaScreen.FontSettings ->
                    state.copy(screen = MiriaScreen.Display, showExitHintPill = false)
                state.screen == MiriaScreen.AboutLicenses || state.screen == MiriaScreen.Diagnostics ->
                    state.copy(screen = if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Display, showExitHintPill = false)
                state.screen == MiriaScreen.Advanced ->
                    state.copy(screen = advancedReturnScreen, showExitHintPill = false)
                state.screen == MiriaScreen.PrivacyConsent -> state
                state.screen == MiriaScreen.PrivacyPolicy ->
                    state.copy(screen = MiriaScreen.Privacy, showExitHintPill = false)
                state.screen == MiriaScreen.Permissions ->
                    state.copy(screen = MiriaScreen.Privacy, showExitHintPill = false)
                state.screen in listOf(MiriaScreen.ModelsSettings, MiriaScreen.Usage, MiriaScreen.CharacterPicker, MiriaScreen.ProactiveSettings, MiriaScreen.SummarySettings, MiriaScreen.Display, MiriaScreen.Language, MiriaScreen.Privacy, MiriaScreen.Todos, MiriaScreen.MemorySettings, MiriaScreen.McpSettings, MiriaScreen.BrowserSettings, MiriaScreen.AppControlSettings, MiriaScreen.NotificationSettings, MiriaScreen.VoiceSettings) && fromSettingsHub ->
                    state.copy(screen = MiriaScreen.Settings, showExitHintPill = false)
                state.screen != MiriaScreen.Chat -> state.copy(screen = MiriaScreen.Chat, showExitHintPill = false)
                else -> state
            }
        } else if (state.showExitHintPill) {
            exitHintJob?.cancel()
            state = state.copy(showExitHintPill = false)
            onMoveTaskToBack()
        } else {
            state = state.copy(showExitHintPill = true)
            exitHintJob?.cancel()
            exitHintJob = scope.launch {
                delay(2000L)
                state = state.copy(showExitHintPill = false)
            }
        }
    }

    // Preserve the activity chain so permission launchers work in every app language.
    val composeLocalizedContext = remember(baseContext, localizedContext) {
        if (localizedContext === baseContext) baseContext
        else object : android.content.ContextWrapper(baseContext) {
            override fun getResources(): android.content.res.Resources = localizedContext.resources
            override fun getAssets(): android.content.res.AssetManager = localizedContext.assets
        }
    }
    CompositionLocalProvider(
        LocalContext provides composeLocalizedContext,
        io.github.mistyrinka.miria.ui.components.LocalMiriaWeather provides weather.takeIf { !weatherSettings.useCurrentLocation || weatherLocationGranted }
    ) {
        val configuredDark = androidx.compose.foundation.isSystemInDarkTheme()
        val appCompatMode = androidx.appcompat.app.AppCompatDelegate.getDefaultNightMode()
        // The activity may have launched with an explicit theme. Preserve the real
        // system setting if the user subsequently switches back to following the system.
        val systemDark = if (
            appCompatMode == androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES ||
            appCompatMode == androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
        ) actualSystemIsDark() else configuredDark
        val darkTheme = when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.FOLLOW_SYSTEM -> systemDark
        }
        androidx.compose.runtime.SideEffect {
            onDarkThemeChanged(darkTheme)
            onThemeModeChanged(themeMode)
        }
        MiriaTheme(palette = state.palette, fontWeightSetting = state.fontWeightSetting, darkTheme = darkTheme) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = state.screen,
                    transitionSpec = {
                        fadeIn(tween(MiriaMotion.SUMMARY_MS, easing = MiriaMotion.Easing)) togetherWith
                            fadeOut(tween(MiriaMotion.SUMMARY_MS, easing = MiriaMotion.Easing))
                    },
                    label = "screenSwap"
                ) { targetScreen ->
                    when (targetScreen) {
                        MiriaScreen.Onboarding -> {
                            OnboardingScreen(
                                palette = state.palette,
                                languageOption = state.languageOption,
                                fontWeightSetting = state.fontWeightSetting,
                                onSelectLanguage = { opt ->
                                    state = state.copy(languageOption = opt)
                                    scope.launch { languagePrefs.setLanguageOption(opt) }
                                },
                                onSelectFontWeight = { w ->
                                    state = state.copy(fontWeightSetting = w)
                                    scope.launch { fontPrefs.setFontWeightSetting(w) }
                                },
                                onTestConnection = { cfg, key ->
                                    LlmProviderFactory.create(cfg, key).testConnection()
                                },
                                permissionStatus = permissionStatus,
                                onGrantPermission = { permission -> permissionLauncher.launch(arrayOf(permission)) },
                                onGrantAllPermissions = {
                                    val missing = MiriaPermissions.missing(baseContext)
                                    if (missing.isNotEmpty()) permissionLauncher.launch(missing)
                                },
                                onSkipDemoMode = {
                                    if (!state.demoModeEnabled) skipDemoModeTransitionReload = true
                                    scope.launch {
                                        appPrefs.setDemoModeEnabled(true)
                                        appPrefs.setOnboardingCompleted(true)
                                    }
                                    state = state.copy(
                                        demoModeEnabled = true,
                                        conversationId = null,
                                        onboardingCompleted = true,
                                        screen = MiriaScreen.Chat,
                                        messages = listOf(
                                            ChatMessage(
                                                id = "onboard_greet",
                                                isUser = false,
                                                text = localizedContext.getString(R.string.onboarding_greeting)
                                            )
                                        )
                                    )
                                },
                                onComplete = { provider, apiKey, memMode ->
                                    val realMode = provider != null || !state.demoModeEnabled
                                    val greeting = localizedContext.getString(R.string.onboarding_greeting)
                                    val wasDemo = state.demoModeEnabled
                                    val previousId = state.conversationId
                                    if (realMode && wasDemo) skipDemoModeTransitionReload = true
                                    val keepExisting = realMode && !wasDemo && previousId != null
                                    state = state.copy(
                                        memoryStorageMode = memMode,
                                        onboardingCompleted = true,
                                        demoModeEnabled = !realMode,
                                        screen = MiriaScreen.Chat,
                                        conversationId = if (keepExisting) previousId else null,
                                        messages = if (keepExisting) state.messages else listOf(
                                            ChatMessage(id = "onboard_greet", isUser = false, text = greeting)
                                        )
                                    )
                                    changeConversation {
                                        stopChatGeneration()
                                        if (provider != null) {
                                            if (apiKey.isNotBlank()) keyVault.saveApiKey(provider.id, apiKey)
                                            appPrefs.upsertProvider(provider, setAsDefault = true)
                                            appPrefs.setDemoModeEnabled(false)
                                        }
                                        appPrefs.setMemoryStorageMode(memMode)
                                        appPrefs.setOnboardingCompleted(true)
                                        if (realMode) {
                                            val main = conversationSession.ensureMain()
                                            mainConversationId = main
                                            val existing = if (keepExisting) {
                                                conversationSession.open(previousId!!)
                                            } else {
                                                conversationSession.restore()
                                            }
                                            if (existing?.id == main && existing.messages.isEmpty()) {
                                                val savedGreeting = conversationRepo.appendMessage(
                                                    main, MessageRole.ASSISTANT, greeting
                                                )
                                                conversationSession.markActive(main)
                                                applyConversation(LoadedConversation(main, listOf(savedGreeting)), false)
                                            } else {
                                                applyConversation(existing ?: conversationSession.openMain(), false)
                                            }
                                        } else {
                                            applyConversation(LoadedConversation(null), true)
                                            state = state.copy(messages = listOf(
                                                ChatMessage(id = "onboard_greet", isUser = false, text = greeting)
                                            ))
                                        }
                                    }
                                }
                            )
                        }

                        MiriaScreen.Chat -> {
                            DrawerHost(
                                isOpen = state.isDrawerOpen,
                                blurMaterialEnabled = state.blurMaterialEnabled,
                                onOpenChange = { open -> state = state.copy(isDrawerOpen = open) },
                                onQuestionCardClick = {
                                    state = state.copy(isDrawerOpen = false, isQuestionSheetOpen = true)
                                },
                                onNewChatClick = { startNewConversation() },
                                onHistoryClick = {
                                    scope.launch {
                                        mainConversationId = conversationSession.ensureMain()
                                        state = state.copy(isDrawerOpen = false, screen = MiriaScreen.History)
                                    }
                                },
                                onMemoryClick = {
                                    fromSettingsHub = false
                                    state = state.copy(isDrawerOpen = false, screen = MiriaScreen.MemorySettings)
                                },
                                onTodosClick = {
                                    fromSettingsHub = false
                                    state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Todos)
                                },
                                onCharacterClick = {
                                    fromSettingsHub = false
                                    state = state.copy(isDrawerOpen = false, screen = MiriaScreen.CharacterPicker)
                                },
                                onSettingsClick = {
                                    fromSettingsHub = true
                                    crashLogs = io.github.mistyrinka.miria.data.MiriaCrashHandler.listLogs(io.github.mistyrinka.miria.data.MiriaCrashHandler.crashDir(baseContext))
                                    state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Settings)
                                }
                            ) {
                                ChatScreen(
                                    state = state,
                                    glanceReady = conversationReady,
                                    onDeleteMessage = { deleteChatMessage(it) },
                                    scrollToMessageId = scrollToMessageId,
                                    onScrollToMessageHandled = { scrollToMessageId = null },
                                    onConfirmCalendarEvent = {
                                        val draft = state.pendingCalendarEvent ?: return@ChatScreen
                                        if (!calendarRepo.hasWritePermission()) {
                                            permissionLauncher.launch(arrayOf(android.Manifest.permission.READ_CALENDAR, android.Manifest.permission.WRITE_CALENDAR))
                                            val msg = localizedContext.getString(R.string.calendar_confirm_permission_needed)
                                            state = state.copy(messages = state.messages + ChatMessage(id = java.util.UUID.randomUUID().toString(), isUser = false, text = msg))
                                        } else {
                                            scope.launch {
                                                val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { calendarRepo.createEvent(draft) }
                                                val reply = if (res.isSuccess) localizedContext.getString(R.string.calendar_confirm_added, draft.title) else (res.exceptionOrNull()?.message ?: "Calendar error")
                                                val evs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { calendarRepo.upcomingEvents(48L) }
                                                state.conversationId?.let { cid -> conversationRepo.appendMessage(cid, MessageRole.ASSISTANT, reply) }
                                                state = state.copy(
                                                    pendingCalendarEvent = null,
                                                    upcomingEvents = evs,
                                                    messages = state.messages + ChatMessage(id = java.util.UUID.randomUUID().toString(), isUser = false, text = reply)
                                                )
                                            }
                                        }
                                    },
                                    onCancelCalendarEvent = {
                                        val reply = localizedContext.getString(R.string.calendar_confirm_cancelled)
                                        state = state.copy(
                                            pendingCalendarEvent = null,
                                            messages = state.messages + ChatMessage(id = java.util.UUID.randomUUID().toString(), isUser = false, text = reply)
                                        )
                                    },
                                    onAcceptTodoSuggestion = {
                                        val sug = state.pendingTodoSuggestion ?: return@ChatScreen
                                        scope.launch {
                                            val created = todoRepo.add(sug.title, sug.dueAtMs, sug.notes, state.conversationId, sug.dueAtMs != null)
                                            if (created.dueAtMs != null) {
                                                io.github.mistyrinka.miria.proactive.ProactiveScheduler.scheduleReminder(
                                                    baseContext, created.id, created.dueAtMs!!, proactiveSettings.exactRemindersEnabled
                                                )
                                            }
                                            val reply = localizedContext.getString(R.string.notif_suggest_added, created.title)
                                            state.conversationId?.let { cid -> conversationRepo.appendMessage(cid, MessageRole.ASSISTANT, reply) }
                                            state = state.copy(
                                                pendingTodoSuggestion = null,
                                                messages = state.messages + ChatMessage(id = java.util.UUID.randomUUID().toString(), isUser = false, text = reply)
                                            )
                                        }
                                    },
                                    onDismissTodoSuggestion = {
                                        state = state.copy(pendingTodoSuggestion = null)
                                    },
                                    onApproveBrowserAction = {
                                        val pending = state.pendingBrowserConfirmation
                                        state = state.copy(pendingBrowserConfirmation = null)
                                        if (pending != null) {
                                            scope.launch {
                                                val obj = runCatching { kotlinx.serialization.json.Json.parseToJsonElement(pending.argumentsJson).jsonObject }.getOrNull()
                                                val elId = obj?.get("element_id")?.jsonPrimitive?.intOrNull
                                                if (pending.toolName == "click" && elId != null) {
                                                    webViewController.clickElement(elId)
                                                } else if (pending.toolName == "type" && elId != null) {
                                                    val text = obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                                                    webViewController.typeIntoElement(elId, text)
                                                }
                                            }
                                        }
                                    },
                                    onDismissBrowserAction = {
                                        state = state.copy(pendingBrowserConfirmation = null)
                                    },
                                    onApproveAppControlAction = {
                                        val pending = state.pendingAppControlConfirmation
                                        state = state.copy(pendingAppControlConfirmation = null)
                                        if (pending != null) {
                                            val obj = runCatching { kotlinx.serialization.json.Json.parseToJsonElement(pending.argumentsJson).jsonObject }.getOrNull()
                                            val elId = obj?.get("element_id")?.jsonPrimitive?.intOrNull
                                            if (pending.toolName == "tap" && elId != null) {
                                                io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.tapNode(elId)
                                            } else if (pending.toolName == "launch_app") {
                                                val phone = obj?.get("phone")?.jsonPrimitive?.contentOrNull.orEmpty()
                                                val spec = io.github.mistyrinka.miria.data.AppControlSafety.buildIntentSpec(
                                                    io.github.mistyrinka.miria.core.model.AppIntentAction.DIAL, phone = phone
                                                )
                                                io.github.mistyrinka.miria.accessibility.AppIntentLauncher.launchIntent(baseContext, spec)
                                            }
                                        }
                                    },
                                    onDismissAppControlAction = {
                                        state = state.copy(pendingAppControlConfirmation = null)
                                    },
                                    onApproveMcpAction = {
                                        val pending = state.pendingMcpConfirmation
                                        state = state.copy(pendingMcpConfirmation = null)
                                        if (pending != null) {
                                            val srv = mcpServers.firstOrNull { it.id == pending.serverId }
                                            if (srv != null) {
                                                scope.launch {
                                                    val res = runCatching {
                                                        val client = io.github.mistyrinka.miria.core.mcp.McpClient(
                                                            serverUrl = srv.url,
                                                            authHeaders = buildMcpHeaders(srv)
                                                        )
                                                        client.callTool(pending.toolName, pending.argumentsJson)
                                                    }.getOrElse { io.github.mistyrinka.miria.core.mcp.McpToolCallResult(it.message ?: "Error", true) }
                                                    state = state.copy(
                                                        mcpToolChips = (state.mcpToolChips + io.github.mistyrinka.miria.core.model.ChatToolChip(
                                                            id = java.util.UUID.randomUUID().toString(),
                                                            serverName = srv.name,
                                                            toolName = pending.toolName,
                                                            argumentsJson = pending.argumentsJson,
                                                            resultPreview = res.text.take(400),
                                                            isError = res.isError
                                                        )).takeLast(12)
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onDismissMcpAction = {
                                        state = state.copy(pendingMcpConfirmation = null)
                                    },
                                    onStopAppControl = {
                                        io.github.mistyrinka.miria.accessibility.AppControlBridge.controller?.hideOverlay()
                                        appControlGuard.reset()
                                        state = state.copy(appControlStatusLine = null, pendingAppControlConfirmation = null)
                                    },
                                    onBrowserTakeOver = {
                                        state = state.copy(
                                            browserMode = BrowserMode.Expanded,
                                            isBrowserWorking = false,
                                            browserManualTakeover = true,
                                            pendingBrowserConfirmation = null,
                                            browserStatusLine = localizedContext.getString(R.string.browser_manual_mode)
                                        )
                                    },
                                    browserWebViewSlot = if (state.browserUrl != null) {
                                        {
                                            androidx.compose.ui.viewinterop.AndroidView(
                                                factory = { webViewController.getOrCreateWebView() },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    } else null,
                                    onInputChange = { state = state.copy(inputText = it) },
                                    onSend = {
                                        voiceController.stopSpeaking()
                                        if (state.inputText.isBlank() && !state.voiceRecorder.isRecording) {
                                            if (androidx.core.content.ContextCompat.checkSelfPermission(baseContext, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                                permissionLauncher.launch(arrayOf(android.Manifest.permission.RECORD_AUDIO))
                                            } else {
                                                state = state.copy(voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState(isRecording = true))
                                                voiceController.startListening(
                                                    settings = voiceSettings,
                                                    onPartial = { txt -> state = state.copy(voiceRecorder = state.voiceRecorder.copy(partialTranscript = txt)) },
                                                    onRms = { amp -> state = state.copy(voiceRecorder = state.voiceRecorder.copy(amplitude = amp)) },
                                                    onResult = { txt ->
                                                        state = state.copy(voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState())
                                                        if (txt.isNotBlank()) handleSendPrompt(txt)
                                                    },
                                                    onError = { _ -> state = state.copy(voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState()) }
                                                )
                                            }
                                        } else {
                                            scope.launch { proactivePrefs.recordEngaged(null) }
                                            handleSendPrompt(state.inputText)
                                        }
                                    },
                                    onCancelVoiceRecording = {
                                        voiceController.stopListening()
                                        state = state.copy(voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState())
                                    },
                                    onFinishVoiceRecording = {
                                        val partial = state.voiceRecorder.partialTranscript
                                        voiceController.stopListening()
                                        state = state.copy(voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState())
                                        if (partial.isNotBlank()) handleSendPrompt(partial)
                                    },
                                    onPlayMessageVoice = { msgText ->
                                        val provider = state.providers.firstOrNull { it.id == state.defaultProviderId }
                                        val apiKey = provider?.let { keyVault.getApiKey(it.id) }.orEmpty()
                                        voiceController.speak(msgText, voiceSettings, provider, apiKey, scope)
                                    },
                                    onEditRememberedFact = { memId ->
                                        fromSettingsHub = false
                                        state = state.copy(editingMemoryId = memId, screen = MiriaScreen.MemorySettings)
                                    },
                                    onUndoRememberedFact = { memId ->
                                        scope.launch { memoryStore.delete(memId) }
                                        state = state.copy(recentRememberedFact = null)
                                    },
                                    onOpenConversationSummary = {
                                        state = state.copy(screen = MiriaScreen.ConversationSummary)
                                    },
                                    onAttachClick = { state = state.copy(isAttachmentSheetOpen = true) },
                                    onAvatarClick = { state = state.copy(screen = MiriaScreen.Focused) },
                                    onStatusClick = { fromSettingsHub = false; state = state.copy(screen = MiriaScreen.SummarySettings) },
                                    onBrowserExpand = { state = state.copy(browserMode = BrowserMode.Expanded) },
                                    onBrowserCollapse = { state = state.copy(browserMode = BrowserMode.Collapsed) },
                                    onBrowserClose = {
                                        browserTaskJob?.cancel()
                                        state = state.copy(
                                            browserMode = BrowserMode.None,
                                            isBrowserWorking = false,
                                            contextChipLabel = "Jeju Stay"
                                        )
                                    },
                                    onContextChipClick = {
                                        state = state.copy(
                                            browserMode = BrowserMode.Expanded,
                                            isBrowserWorking = false
                                        )
                                    },
                                    onStopStreaming = { streamingJob?.cancel() },
                                    onRetry = {
                                        val retryText = lastUserPrompt
                                        if (!retryText.isNullOrBlank()) {
                                            sendRealAiTurn(retryText)
                                        } else {
                                            state = state.copy(chatError = null)
                                        }
                                    }
                                )
                            }
                        }

                        MiriaScreen.ModelsSettings -> {
                            ModelsSettingsScreen(
                                providers = state.providers,
                                defaultProviderId = state.defaultProviderId,
                                demoModeEnabled = state.demoModeEnabled,
                                hasSavedKey = { id -> keyVault.hasApiKey(id) },
                                onSaveProvider = { cfg, apiKey, setDefault ->
                                    scope.launch {
                                        if (apiKey.isNotBlank()) keyVault.saveApiKey(cfg.id, apiKey)
                                        appPrefs.upsertProvider(cfg, setAsDefault = setDefault)
                                    }
                                },
                                onDeleteProvider = { id ->
                                    scope.launch {
                                        keyVault.deleteApiKey(id)
                                        appPrefs.deleteProvider(id)
                                    }
                                },
                                onSelectDefault = { id ->
                                    scope.launch { appPrefs.setDefaultProvider(id) }
                                },
                                onSwitchModel = { id, model ->
                                    scope.launch { appPrefs.selectProviderModel(id, model) }
                                },
                                onToggleDemoMode = { enabled ->
                                    scope.launch { appPrefs.setDemoModeEnabled(enabled) }
                                },
                                tokenSaverEnabled = appSettingsSnapshot.tokenSaverEnabled,
                                tokenSaverRecentTurns = appSettingsSnapshot.tokenSaverRecentTurns,
                                tokenSaverSummaryProviderId = appSettingsSnapshot.tokenSaverSummaryProviderId,
                                tokenSaverSummaryModel = appSettingsSnapshot.tokenSaverSummaryModel,
                                onToggleTokenSaver = { enabled ->
                                    scope.launch { appPrefs.setTokenSaverEnabled(enabled) }
                                },
                                onChangeTokenSaverTurns = { turns ->
                                    scope.launch { appPrefs.setTokenSaverRecentTurns(turns) }
                                },
                                onSelectTokenSaverSummaryModel = { pid, model ->
                                    scope.launch { appPrefs.setTokenSaverSummaryModel(pid, model) }
                                },
                                onTestConnection = { cfg, key ->
                                    val effectiveKey = key.ifBlank { keyVault.getApiKey(cfg.id) }
                                    LlmProviderFactory.create(cfg, effectiveKey).testConnection()
                                },
                                onFetchModels = { cfg, key ->
                                    val effectiveKey = key.ifBlank { keyVault.getApiKey(cfg.id) }
                                    runCatching { LlmProviderFactory.create(cfg, effectiveKey).listModels() }
                                },
                                onStartOpenRouterOAuth = {
                                    val pkce = OpenRouterOAuth.generatePkce()
                                    baseContext.getSharedPreferences("miria_oauth", android.content.Context.MODE_PRIVATE)
                                        .edit().putString("openrouter_verifier", pkce.verifier).apply()
                                    val url = OpenRouterOAuth().authorizationUrl(pkce.challenge)
                                    openRouterResult = OpenRouterOAuthUiResult(pending = true)
                                    runCatching {
                                        baseContext.startActivity(
                                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                openRouterResult = openRouterResult,
                                onConsumeOpenRouterResult = { openRouterResult = OpenRouterOAuthUiResult() },
                                onRerunOnboarding = {
                                    state = state.copy(screen = MiriaScreen.Onboarding)
                                },
                                onBack = { state = state.copy(screen = (if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat)) }
                            )
                        }

                        MiriaScreen.MemorySettings -> {
                            MemorySettingsScreen(
                                memories = state.memories,
                                storageMode = state.memoryStorageMode,
                                autoExtractEnabled = state.autoMemoryExtraction,
                                onSelectStorageMode = { mode ->
                                    scope.launch { appPrefs.setMemoryStorageMode(mode) }
                                },
                                onToggleAutoExtract = { enabled ->
                                    scope.launch { appPrefs.setAutoMemoryExtraction(enabled) }
                                },
                                onAddManualMemory = { text ->
                                    scope.launch {
                                        memoryStore.insert(
                                            MemoryEntry(
                                                id = UUID.randomUUID().toString(),
                                                content = text,
                                                kind = MemoryKind.NOTE,
                                                source = "manual",
                                                importance = 7,
                                                createdAtMs = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                },
                                onDeleteMemory = { id ->
                                    scope.launch { memoryStore.delete(id) }
                                },
                                onUpdateMemory = { updated ->
                                    scope.launch { memoryStore.insert(updated) }
                                },
                                onBulkDeleteMemories = { ids ->
                                    scope.launch { memoryStore.deleteMany(ids) }
                                },
                                onOpenSourceConversation = { cid ->
                                    scope.launch {
                                        conversationSession.open(cid)
                                        state = state.copy(editingMemoryId = null, screen = MiriaScreen.Chat)
                                    }
                                },
                                onExportJson = {
                                    val jsonOut = io.github.mistyrinka.miria.core.memory.MemoryJsonCodec.exportJson(state.memories)
                                    val cm = baseContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("Miria Memories", jsonOut))
                                    jsonOut
                                },
                                onImportJson = { raw ->
                                    val imported = io.github.mistyrinka.miria.core.memory.MemoryJsonCodec.importJson(raw)
                                    scope.launch { imported.forEach { memoryStore.insert(it) } }
                                    imported.size
                                },
                                initialEditingMemoryId = state.editingMemoryId,
                                onBack = { state = state.copy(editingMemoryId = null, screen = if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.Focused -> {
                            FocusedCharacterScreen(
                                previousLine = state.focusedPreviousLine,
                                currentReply = state.focusedReplyLine,
                                inputText = state.inputText,
                                onInputChange = { state = state.copy(inputText = it) },
                                onDismiss = { state = state.copy(screen = MiriaScreen.Chat) },
                                onPlusClick = { state = state.copy(isAttachmentSheetOpen = true) },
                                onMicOrSendClick = {
                                    val trimmed = state.inputText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        state = state.copy(
                                            inputText = "",
                                            focusedPreviousLine = trimmed,
                                            focusedReplyLine = "Noted. I’ll be right here."
                                        )
                                    }
                                }
                            )
                        }

                        MiriaScreen.Call -> {
                            CallScreen(
                                timerText = "00:42",
                                calleeName = "Olive & Fig",
                                calleeNumber = "(415) 555-0194",
                                statusText = "Miria is speaking…",
                                messages = state.messages,
                                inputText = state.inputText,
                                onInputChange = { state = state.copy(inputText = it) },
                                onHangUp = {
                                    state = state.copy(
                                        screen = MiriaScreen.Chat,
                                        messages = if (state.demoModeEnabled) defaultIdleMessages() else state.messages
                                    )
                                },
                                onSend = {
                                    val trimmed = state.inputText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        state = state.copy(inputText = "")
                                        appendLocalUserMessage(trimmed)
                                    }
                                }
                            )
                        }

                        MiriaScreen.CharacterPicker, MiriaScreen.CharacterStore -> {
                            LaunchedEffect(Unit) {
                                if (storeCatalog.isEmpty() && !storeLoading) {
                                    storeLoading = true
                                    storeErrorMsg = null
                                    charStoreClient.fetchIndex()
                                        .onSuccess { storeCatalog = it.characters; storeErrorMsg = null }
                                        .onFailure { storeErrorMsg = it.message ?: "Offline" }
                                    storeLoading = false
                                }
                            }
                            io.github.mistyrinka.miria.ui.screens.CharacterHubScreen(
                                selectedPalette = state.palette,
                                onSelectPalette = { state = state.copy(palette = it) },
                                catalog = storeCatalog,
                                installed = installedCharacters,
                                activeCharacterId = activeCharacterId,
                                isStoreLoading = storeLoading,
                                storeErrorMessage = storeErrorMsg,
                                installingCharacterId = installingCharacterId,
                                installErrorMessage = installErrorMsg,
                                disclaimerAccepted = !io.github.mistyrinka.miria.data.ConsentGate.needsStoreDisclaimer(
                                    appSettingsSnapshot.acceptedStoreDisclaimerVersion
                                ),
                                onAcceptDisclaimer = {
                                    scope.launch { appPrefs.acceptStoreDisclaimer() }
                                },
                                onOpenReportIssue = {
                                    runCatching {
                                        baseContext.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(io.github.mistyrinka.miria.data.ConsentGate.STORE_REPORT_ISSUE_URL)
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                onRefreshCatalog = {
                                    scope.launch {
                                        storeLoading = true
                                        storeErrorMsg = null
                                        charStoreClient.fetchIndex(forceRefresh = true)
                                            .onSuccess { storeCatalog = it.characters; storeErrorMsg = null }
                                            .onFailure { storeErrorMsg = it.message ?: "Offline" }
                                        storeLoading = false
                                    }
                                },
                                onLoadPreviewBytes = { entry ->
                                    charStoreClient.fetchPreviewBytes(entry).getOrNull()
                                },
                                onInstallFromStore = { entry ->
                                    scope.launch {
                                        installingCharacterId = entry.id
                                        installErrorMsg = null
                                        val dest = java.io.File(baseContext.filesDir, "characters")
                                        charStoreClient.downloadAndVerifyPack(entry, dest)
                                            .onSuccess {
                                                charStorePrefs.installOrUpdate(it)
                                                charStorePrefs.setActive(it.manifest.id)
                                                installErrorMsg = null
                                            }
                                            .onFailure {
                                                installErrorMsg = it.message ?: "Download failed"
                                            }
                                        installingCharacterId = null
                                    }
                                },
                                onApplyCharacter = { id ->
                                    scope.launch { charStorePrefs.setActive(id) }
                                },
                                onUninstallCharacter = { id ->
                                    scope.launch { charStorePrefs.uninstall(id) }
                                },
                                onResetToDefault = {
                                    scope.launch { charStorePrefs.resetToDefaultMiria() }
                                },
                                onCreateLocalCharacter = { manifest ->
                                    scope.launch {
                                        val zipBytes = io.github.mistyrinka.miria.data.CharacterPackZipper.exportPackZip(manifest)
                                        val outFile = java.io.File(baseContext.cacheDir, "${manifest.id}-pack.zip")
                                        outFile.writeBytes(zipBytes)
                                        charStorePrefs.installOrUpdate(
                                            io.github.mistyrinka.miria.core.model.InstalledCharacter(
                                                manifest = manifest,
                                                localDirPath = outFile.absolutePath,
                                                installedAtMs = System.currentTimeMillis(),
                                                isLocalCustom = true
                                            )
                                        )
                                        charStorePrefs.setActive(manifest.id)
                                    }
                                },
                                githubState = io.github.mistyrinka.miria.ui.screens.GitHubUploadUiState(
                                    clientIdConfigured = BuildConfig.GITHUB_OAUTH_CLIENT_ID.isNotBlank(),
                                    boundAccount = boundGitHubAccount,
                                    deviceCode = githubDeviceCode,
                                    isAuthorizing = githubAuthorizing,
                                    authError = githubAuthError,
                                    isUploading = githubUploading,
                                    uploadError = githubUploadError,
                                    prResult = githubPrResult
                                ),
                                onStartGitHubBind = {
                                    val cid = BuildConfig.GITHUB_OAUTH_CLIENT_ID
                                    githubAuthJob?.cancel()
                                    githubAuthJob = scope.launch {
                                        githubAuthorizing = true
                                        githubAuthError = null
                                        val codeRes = githubUploader.requestDeviceCode(cid)
                                        val dc = codeRes.getOrElse {
                                            githubAuthError = it.message ?: "Device flow failed"
                                            githubAuthorizing = false
                                            return@launch
                                        }
                                        githubDeviceCode = dc
                                        var intervalSec = dc.interval.coerceAtLeast(5)
                                        val deadlineMs = System.currentTimeMillis() + dc.expiresIn * 1000L
                                        while (System.currentTimeMillis() < deadlineMs) {
                                            kotlinx.coroutines.delay(intervalSec * 1000L)
                                            val pollRes = githubUploader.pollAccessTokenOnce(cid, dc.deviceCode, intervalSec)
                                            if (pollRes.isFailure) {
                                                githubAuthError = pollRes.exceptionOrNull()?.message ?: "Poll failed"
                                                break
                                            }
                                            when (val poll = pollRes.getOrThrow()) {
                                                is io.github.mistyrinka.miria.data.GitHubTokenPollResult.Pending -> continue
                                                is io.github.mistyrinka.miria.data.GitHubTokenPollResult.SlowDown -> {
                                                    intervalSec = poll.nextIntervalSec
                                                }
                                                is io.github.mistyrinka.miria.data.GitHubTokenPollResult.Authorized -> {
                                                    val userRes = githubUploader.fetchAuthenticatedUser(poll.accessToken)
                                                    if (userRes.isFailure) {
                                                        githubAuthError = userRes.exceptionOrNull()?.message ?: "Failed to fetch GitHub user"
                                                        break
                                                    }
                                                    githubAccountPrefs.saveBinding(userRes.getOrThrow(), poll.accessToken)
                                                    githubDeviceCode = null
                                                    githubAuthError = null
                                                    break
                                                }
                                                is io.github.mistyrinka.miria.data.GitHubTokenPollResult.Failed -> {
                                                    githubAuthError = poll.description.ifBlank { poll.error }
                                                    githubDeviceCode = null
                                                    break
                                                }
                                            }
                                        }
                                        githubAuthorizing = false
                                    }
                                },
                                onCancelGitHubBind = {
                                    githubAuthJob?.cancel()
                                    githubDeviceCode = null
                                    githubAuthorizing = false
                                },
                                onOpenGitHubDevicePage = { uri ->
                                    runCatching {
                                        baseContext.startActivity(
                                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri))
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                onUnbindGitHub = {
                                    scope.launch {
                                        githubAccountPrefs.unbind()
                                        githubPrResult = null
                                        githubUploadError = null
                                    }
                                },
                                onUploadToGitHub = { manifest ->
                                    scope.launch {
                                        val token = githubAccountPrefs.readAccessToken()
                                        if (token.isNullOrBlank()) {
                                            githubUploadError = "GitHub account token missing. Please re-link GitHub."
                                            return@launch
                                        }
                                        githubUploading = true
                                        githubUploadError = null
                                        githubPrResult = null
                                        githubUploader.uploadCharacterPackAndOpenPr(
                                            accessToken = token,
                                            manifest = manifest,
                                            extraFiles = emptyMap()
                                        ).onSuccess {
                                            githubPrResult = it
                                        }.onFailure {
                                            githubUploadError = it.message ?: "Upload failed"
                                        }
                                        githubUploading = false
                                    }
                                },
                                onOpenUrl = { url ->
                                    runCatching {
                                        baseContext.startActivity(
                                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                initialTab = if (state.screen == MiriaScreen.CharacterStore) {
                                    io.github.mistyrinka.miria.ui.screens.CharacterHubTab.STORE
                                } else {
                                    io.github.mistyrinka.miria.ui.screens.CharacterHubTab.CURRENT
                                },
                                onBack = { state = state.copy(screen = if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.SummarySettings -> {
                            SummarySettingsScreen(
                                palette = state.palette,
                                settings = state.summarySettings,
                                glanceItems = io.github.mistyrinka.miria.ui.components.rememberGlanceItems(state, allowDemo = conversationReady),
                                onSettingsChange = { state = state.copy(summarySettings = it) },
                                onDone = { state = state.copy(screen = (if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat)) },
                                weatherSettingsContent = {
                                    io.github.mistyrinka.miria.ui.screens.WeatherSettingsSection(
                                        settings = weatherSettings,
                                        onSearch = { query ->
                                            val tag = localizedContext.getString(R.string.miria_locale)
                                            weatherClient.searchCities(query, tag.substringBefore('-'))
                                        },
                                        onCitySelected = { city -> scope.launch { weatherPrefs.setCity(city) } },
                                        onAlertsChanged = { enabled -> scope.launch { weatherPrefs.setAlertsEnabled(enabled); proactivePrefs.update { it.copy(weatherEnabled = enabled) } } },
                                        onCurrentLocationSelected = { city ->
                                            permissionStatus = MiriaPermissions.read(baseContext)
                                            scope.launch { weatherPrefs.setCurrentLocation(city) }
                                        },
                                        onFollowedCityMode = { scope.launch { weatherPrefs.useFollowedCity() } }
                                    )
                                }
                            )
                        }

                        MiriaScreen.ConversationSummary -> {
                            val cid = state.conversationId
                            io.github.mistyrinka.miria.ui.screens.ConversationSummaryScreen(
                                summaryText = currentRollingSummary.summary,
                                summarizedCount = currentRollingSummary.summarizedCount,
                                recentTurns = appSettingsSnapshot.tokenSaverRecentTurns,
                                globalTokenSaverEnabled = appSettingsSnapshot.tokenSaverEnabled,
                                conversationOverride = cid?.let { appSettingsSnapshot.tokenSaverConversationOverrides[it] },
                                onSetConversationOverride = { override ->
                                    if (cid != null) {
                                        scope.launch { appPrefs.setTokenSaverConversationOverride(cid, override) }
                                    }
                                },
                                onSaveSummary = { edited ->
                                    if (cid != null) {
                                        scope.launch {
                                            if (edited.isBlank()) {
                                                conversationSummaryStore.clear(cid)
                                            } else {
                                                conversationSummaryStore.save(
                                                    cid,
                                                    currentRollingSummary.copy(
                                                        summary = edited,
                                                        updatedAtMs = System.currentTimeMillis()
                                                    )
                                                )
                                            }
                                            state = state.copy(screen = MiriaScreen.Chat)
                                        }
                                    } else {
                                        state = state.copy(screen = MiriaScreen.Chat)
                                    }
                                },
                                onClearSummary = {
                                    if (cid != null) {
                                        scope.launch { conversationSummaryStore.clear(cid) }
                                    }
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.Usage -> {
                            val startOfToday = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.timeInMillis
                            UsageSettingsScreen(
                                summary = UsageAggregator.summarize(usageRecords, startOfToday),
                                providers = state.providers,
                                onClearHistory = { scope.launch { usageRepo.clearAll() } },
                                onBack = { state = state.copy(screen = MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.Display -> {
                            DisplaySettingsScreen(
                                blurEnabled = state.blurMaterialEnabled,
                                reducedMotion = state.reducedMotionEnabled,
                                fontWeightSetting = state.fontWeightSetting,
                                onToggleBlur = { state = state.copy(blurMaterialEnabled = it) },
                                onToggleReducedMotion = { state = state.copy(reducedMotionEnabled = it) },
                                onOpenFontSettings = { state = state.copy(screen = MiriaScreen.FontSettings) },
                                onOpenAboutLicenses = { state = state.copy(screen = MiriaScreen.AboutLicenses) },
                                onOpenAdvanced = {
                                    advancedReturnScreen = MiriaScreen.Display
                                    state = state.copy(screen = MiriaScreen.Advanced)
                                },
                                themeMode = themeMode,
                                onSelectThemeMode = { mode ->
                                    themeMode = mode
                                    appPrefs.startupTheme.write(mode)
                                    scope.launch { appPrefs.setThemeMode(mode) }
                                },
                                onBack = { state = state.copy(screen = (if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat)) }
                            )
                        }

                        MiriaScreen.FontSettings -> {
                            FontSettingsScreen(
                                selectedSetting = state.fontWeightSetting,
                                onSelectSetting = { selected ->
                                    state = state.copy(fontWeightSetting = selected)
                                    scope.launch { fontPrefs.setFontWeightSetting(selected) }
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Display) }
                            )
                        }

                        MiriaScreen.AboutLicenses -> {
                            AboutLicensesScreen(
                                onBack = { state = state.copy(screen = MiriaScreen.Display) }
                            )
                        }

                        MiriaScreen.PrivacyConsent -> {
                            io.github.mistyrinka.miria.ui.screens.PrivacyConsentScreen(
                                policyVersion = io.github.mistyrinka.miria.data.ConsentGate.CURRENT_PRIVACY_POLICY_VERSION,
                                mode = io.github.mistyrinka.miria.ui.screens.PrivacyPolicyMode.FIRST_LAUNCH,
                                onAgree = {
                                    scope.launch {
                                        appPrefs.acceptPrivacyPolicy()
                                        val next = if (!appSettingsSnapshot.onboardingCompleted && appSettingsSnapshot.providers.isEmpty()) {
                                            MiriaScreen.Onboarding
                                        } else {
                                            MiriaScreen.Chat
                                        }
                                        state = state.copy(screen = next)
                                    }
                                },
                                onCloseApp = {
                                    (baseContext as? android.app.Activity)?.finishAffinity() ?: onMoveTaskToBack()
                                },
                                onOpenHostedPolicy = {
                                    runCatching {
                                        baseContext.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(io.github.mistyrinka.miria.data.ConsentGate.HOSTED_PRIVACY_POLICY_URL)
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            )
                        }

                        MiriaScreen.PrivacyPolicy -> {
                            io.github.mistyrinka.miria.ui.screens.PrivacyConsentScreen(
                                policyVersion = io.github.mistyrinka.miria.data.ConsentGate.CURRENT_PRIVACY_POLICY_VERSION,
                                mode = io.github.mistyrinka.miria.ui.screens.PrivacyPolicyMode.SETTINGS_VIEW,
                                onOpenHostedPolicy = {
                                    runCatching {
                                        baseContext.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(io.github.mistyrinka.miria.data.ConsentGate.HOSTED_PRIVACY_POLICY_URL)
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                onWithdrawConsent = {
                                    scope.launch {
                                        appPrefs.withdrawPrivacyConsent()
                                        state = state.copy(screen = MiriaScreen.PrivacyConsent)
                                    }
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Privacy) }
                            )
                        }

                        MiriaScreen.Privacy -> {
                            PrivacySettingsScreen(
                                onDeviceVoice = state.onDeviceVoiceEnabled,
                                memoryEnabled = state.memoryEnabled,
                                onToggleVoice = { state = state.copy(onDeviceVoiceEnabled = it) },
                                onToggleMemory = { state = state.copy(memoryEnabled = it) },
                                onOpenPermissions = { state = state.copy(screen = MiriaScreen.Permissions) },
                                onOpenPrivacyPolicy = { state = state.copy(screen = MiriaScreen.PrivacyPolicy) },
                                onBack = { state = state.copy(screen = (if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat)) }
                            )
                        }

                        MiriaScreen.History -> {
                            ConversationHistoryScreen(
                                conversations = history,
                                mainConversationId = mainConversationId,
                                activeConversationId = state.conversationId,
                                onNewSideChat = { startNewConversation() },
                                onOpen = { openConversation(it) },
                                onDelete = { deleteConversation(it) },
                                onClearAll = { clearAllConversations() },
                                onBack = { state = state.copy(screen = MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.Permissions -> {
                            PermissionsSettingsScreen(
                                status = permissionStatus,
                                onGrant = { permission -> if (permission == "__MIRIA_NOTIFICATION_LISTENER__") io.github.mistyrinka.miria.notifications.MiriaNotificationListener.openSettings(baseContext) else permissionLauncher.launch(arrayOf(permission)) },
                                onGrantAll = {
                                    val missing = MiriaPermissions.missing(baseContext)
                                    if (missing.isNotEmpty()) permissionLauncher.launch(missing)
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Privacy) }
                            )
                        }

                        MiriaScreen.Advanced -> {
                            io.github.mistyrinka.miria.ui.screens.AdvancedSettingsScreen(
                                customPrompt = customSystemPrompt,
                                onSave = { prompt ->
                                    customSystemPrompt = prompt
                                    scope.launch { appPrefs.setCustomSystemPrompt(prompt) }
                                },
                                onReset = {
                                    customSystemPrompt = ""
                                    scope.launch { appPrefs.setCustomSystemPrompt("") }
                                },
                                onBack = { state = state.copy(screen = advancedReturnScreen) }
                            )
                        }

                        MiriaScreen.McpSettings -> {
                            io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                                servers = mcpServers,
                                connectionMessage = mcpStatusMsg,
                                onAddServer = { cfg, secret ->
                                    if (!secret.isNullOrBlank()) {
                                        keyVault.saveApiKey(io.github.mistyrinka.miria.data.McpPreferences.vaultKey(cfg.id), secret)
                                    }
                                    scope.launch { mcpServers = mcpPrefs.updateServers { it + cfg } }
                                },
                                onImportJson = { raw ->
                                    val imported = io.github.mistyrinka.miria.core.mcp.McpConfigImporter.parseMcpServersJson(raw)
                                    imported.forEach { (cfg, secret) ->
                                        if (!secret.isNullOrBlank()) {
                                            keyVault.saveApiKey(io.github.mistyrinka.miria.data.McpPreferences.vaultKey(cfg.id), secret)
                                        }
                                    }
                                    scope.launch {
                                        mcpServers = mcpPrefs.updateServers { cur -> cur + imported.map { it.first } }
                                    }
                                    mcpStatusMsg = "Imported ${imported.size} server(s)"
                                },
                                onDeleteServer = { id ->
                                    keyVault.deleteApiKey(io.github.mistyrinka.miria.data.McpPreferences.vaultKey(id))
                                    scope.launch { mcpServers = mcpPrefs.updateServers { cur -> cur.filterNot { it.id == id } } }
                                },
                                onToggleServer = { id, enabled ->
                                    scope.launch {
                                        mcpServers = mcpPrefs.updateServers { cur ->
                                            cur.map { if (it.id == id) it.copy(enabled = enabled) else it }
                                        }
                                    }
                                },
                                onTogglePolicy = { id, policy ->
                                    scope.launch {
                                        mcpServers = mcpPrefs.updateServers { cur ->
                                            cur.map { if (it.id == id) it.copy(confirmationPolicy = policy) else it }
                                        }
                                    }
                                },
                                onToggleTool = { serverId, toolName, enabled ->
                                    scope.launch {
                                        mcpServers = mcpPrefs.updateServers { cur ->
                                            cur.map { srv ->
                                                if (srv.id != serverId) srv else srv.copy(
                                                    discoveredTools = srv.discoveredTools.map { t ->
                                                        if (t.name == toolName) t.copy(enabled = enabled) else t
                                                    }
                                                )
                                            }
                                        }
                                    }
                                },
                                onTestConnection = { srv ->
                                    scope.launch {
                                        mcpStatusMsg = "Connecting to ${srv.name}..."
                                        runCatching {
                                            val client = io.github.mistyrinka.miria.core.mcp.McpClient(
                                                serverUrl = srv.url,
                                                authHeaders = buildMcpHeaders(srv)
                                            )
                                            val init = client.initialize()
                                            val tools = client.listTools()
                                            mcpServers = mcpPrefs.updateServers { cur ->
                                                cur.map {
                                                    if (it.id == srv.id) it.copy(
                                                        discoveredTools = tools,
                                                        lastConnectedAtMs = System.currentTimeMillis()
                                                    ) else it
                                                }
                                            }
                                            mcpStatusMsg = "${init.serverName}: discovered ${tools.size} tool(s)"
                                        }.onFailure { err ->
                                            mcpStatusMsg = "Connection failed: ${err.message}"
                                        }
                                    }
                                },
                                onStartOAuth = { srv ->
                                    scope.launch {
                                        val meta = io.github.mistyrinka.miria.core.mcp.McpOAuthPkce.discoverMetadata(srv.url)
                                        if (meta == null) {
                                            mcpStatusMsg = "OAuth metadata not found on ${srv.url}"
                                            return@launch
                                        }
                                        val clientId = meta.registrationEndpoint?.let {
                                            io.github.mistyrinka.miria.core.mcp.McpOAuthPkce.registerDynamicClient(it)
                                        } ?: "miria-android"
                                        val (_, challenge) = io.github.mistyrinka.miria.core.mcp.McpOAuthPkce.generatePkce()
                                        val authUrl = io.github.mistyrinka.miria.core.mcp.McpOAuthPkce.buildAuthorizeUrl(
                                            meta.authorizationEndpoint, clientId, challenge, srv.id
                                        )
                                        runCatching {
                                            baseContext.startActivity(
                                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(authUrl))
                                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Settings) }
                            )
                        }

                        MiriaScreen.VoiceSettings -> {
                            io.github.mistyrinka.miria.ui.screens.VoiceSettingsScreen(
                                settings = voiceSettings,
                                onUpdateSettings = { transform ->
                                    scope.launch { voiceSettings = voicePrefs.update(transform) }
                                },
                                onBack = { state = state.copy(screen = if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.VoiceMode -> {
                            io.github.mistyrinka.miria.ui.screens.VoiceModeScreen(
                                state = state,
                                phase = state.voicePhase,
                                amplitude = state.voiceAmplitude,
                                liveTranscript = state.voiceRecorder.partialTranscript,
                                onBargeIn = {
                                    voiceController.stopSpeaking()
                                    voiceMachine.onUserBargeIn()
                                    state = state.copy(voicePhase = voiceMachine.phase, voiceAmplitude = 0f)
                                    voiceController.startListening(
                                        settings = voiceSettings,
                                        onPartial = { txt -> state = state.copy(voiceRecorder = state.voiceRecorder.copy(partialTranscript = txt)) },
                                        onRms = { amp -> state = state.copy(voiceAmplitude = amp) },
                                        onResult = { txt ->
                                            voiceMachine.onTranscriptFinalized(txt)
                                            state = state.copy(voicePhase = voiceMachine.phase, voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState())
                                            if (txt.isNotBlank()) handleSendPrompt(txt)
                                        },
                                        onError = { _ -> state = state.copy(voicePhase = io.github.mistyrinka.miria.core.model.VoiceConversationPhase.IDLE) }
                                    )
                                },
                                onEnd = {
                                    voiceController.stopListening()
                                    voiceController.stopSpeaking()
                                    voiceMachine.endSession()
                                    state = state.copy(
                                        screen = MiriaScreen.Chat,
                                        voicePhase = voiceMachine.phase,
                                        voiceAmplitude = 0f,
                                        voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState()
                                    )
                                }
                            )
                        }

                        MiriaScreen.AppControlDisclosure -> {
                            io.github.mistyrinka.miria.ui.screens.AppControlDisclosureScreen(
                                onAcceptAndOpenSettings = {
                                    scope.launch {
                                        appControlSettings = appControlPrefs.update { it.copy(disclosureAccepted = true) }
                                    }
                                    io.github.mistyrinka.miria.accessibility.AppControlBridge.openAccessibilitySettings(baseContext)
                                    state = state.copy(screen = MiriaScreen.AppControlSettings)
                                },
                                onDecline = {
                                    state = state.copy(screen = MiriaScreen.AppControlSettings)
                                }
                            )
                        }

                        MiriaScreen.AppControlSettings -> {
                            io.github.mistyrinka.miria.ui.screens.AppControlSettingsScreen(
                                isFlavorSupported = BuildConfig.ACCESSIBILITY_CONTROL_ENABLED,
                                serviceConnected = io.github.mistyrinka.miria.accessibility.AppControlBridge.isConnected,
                                settings = appControlSettings,
                                availableApps = io.github.mistyrinka.miria.accessibility.AppIntentLauncher.DEFAULT_SUGGESTED_APPS,
                                sharedActivityLog = state.browserActivityLog,
                                onOpenDisclosure = {
                                    state = state.copy(screen = MiriaScreen.AppControlDisclosure)
                                },
                                onToggleEnabled = { enabled ->
                                    if (enabled && !appControlSettings.disclosureAccepted) {
                                        state = state.copy(screen = MiriaScreen.AppControlDisclosure)
                                    } else {
                                        scope.launch { appControlSettings = appControlPrefs.update { it.copy(enabled = enabled) } }
                                    }
                                },
                                onTogglePackage = { pkg, allowed ->
                                    scope.launch {
                                        appControlSettings = appControlPrefs.update { cur ->
                                            val next = if (allowed) cur.allowedPackages + pkg else cur.allowedPackages - pkg
                                            cur.copy(allowedPackages = next)
                                        }
                                    }
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Settings) }
                            )
                        }

                        MiriaScreen.BrowserSettings -> {
                            io.github.mistyrinka.miria.ui.screens.BrowserSettingsScreen(
                                settings = browserSettings,
                                activityLog = state.browserActivityLog,
                                onUpdateSettings = { transform ->
                                    scope.launch { browserSettings = browserPrefs.update(transform) }
                                },
                                onClearBrowsingData = {
                                    webViewController.clearBrowsingData()
                                    state = state.copy(browserActivityLog = emptyList())
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Settings) }
                            )
                        }

                        MiriaScreen.NotificationSettings -> {
                            io.github.mistyrinka.miria.ui.screens.NotificationSettingsScreen(
                                listenerEnabled = io.github.mistyrinka.miria.notifications.MiriaNotificationListener.isEnabled(baseContext),
                                settings = notifSettings,
                                availableApps = io.github.mistyrinka.miria.ui.screens.DEFAULT_SUGGESTED_NOTIFICATION_APPS,
                                recentNotifications = recentNotifs,
                                onOpenListenerSettings = {
                                    io.github.mistyrinka.miria.notifications.MiriaNotificationListener.openSettings(baseContext)
                                },
                                onTogglePackage = { pkg, enabled ->
                                    scope.launch {
                                        notifPrefs.update { cur ->
                                            val next = if (enabled) cur.allowedPackages + pkg else cur.allowedPackages - pkg
                                            cur.copy(allowedPackages = next)
                                        }
                                    }
                                },
                                onRetentionChange = { days ->
                                    scope.launch {
                                        notifPrefs.update { it.copy(retentionDays = days) }
                                        notifRepo.pruneOlderThan(System.currentTimeMillis() - java.util.concurrent.TimeUnit.DAYS.toMillis(days.toLong()))
                                    }
                                },
                                onClearAll = { scope.launch { notifRepo.clearAll() } },
                                onBack = { state = state.copy(screen = MiriaScreen.Settings) }
                            )
                        }

                        MiriaScreen.Todos -> {
                            io.github.mistyrinka.miria.ui.screens.TodosScreen(
                                todos = allTodos,
                                onAddTodo = { title, dueAtMs, explicitTime ->
                                    scope.launch {
                                        val created = todoRepo.add(title, dueAtMs, "", state.conversationId, explicitTime)
                                        if (dueAtMs != null) {
                                            io.github.mistyrinka.miria.proactive.ProactiveScheduler.scheduleReminder(
                                                baseContext, created.id, dueAtMs, proactiveSettings.exactRemindersEnabled
                                            )
                                        }
                                    }
                                },
                                onToggleDone = { id, done -> scope.launch { todoRepo.setDone(id, done) } },
                                onDelete = { id -> scope.launch { todoRepo.delete(id) } },
                                onBack = { state = state.copy(screen = if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.ProactiveSettings -> {
                            io.github.mistyrinka.miria.ui.screens.ProactiveSettingsScreen(
                                settings = proactiveSettings,
                                logs = proactiveLogs,
                                notificationsGranted = permissionStatus.notifications != io.github.mistyrinka.miria.ui.screens.PermissionGrantState.NOT_GRANTED,
                                onSettingsChange = { updated ->
                                    proactiveSettings = updated
                                    scope.launch { proactivePrefs.save(updated) }
                                },
                                onGrantNotificationPermission = {
                                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                                        permissionLauncher.launch(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS))
                                    }
                                },
                                onRestoreTypeFrequency = { type ->
                                    scope.launch { proactivePrefs.restoreTypeFrequency(type) }
                                },
                                onSendTestPush = {
                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        io.github.mistyrinka.miria.proactive.ProactiveEngine.sendTestPush(baseContext)
                                    }
                                },
                                onBack = { state = state.copy(screen = (if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat)) }
                            )
                        }

                        MiriaScreen.Settings -> {
                            io.github.mistyrinka.miria.ui.screens.SettingsScreen(
                                crashLogCount = crashLogs.size,
                                onSelect = { selectedScreen ->
                                    fromSettingsHub = true
                                    if (selectedScreen == MiriaScreen.Advanced) advancedReturnScreen = MiriaScreen.Settings
                                    if (selectedScreen == MiriaScreen.Diagnostics) {
                                        crashLogs = io.github.mistyrinka.miria.data.MiriaCrashHandler.listLogs(
                                            io.github.mistyrinka.miria.data.MiriaCrashHandler.crashDir(baseContext)
                                        )
                                    }
                                    state = state.copy(screen = selectedScreen)
                                },
                                onBack = {
                                    fromSettingsHub = false
                                    state = state.copy(screen = MiriaScreen.Chat)
                                }
                            )
                        }

                        MiriaScreen.Diagnostics -> {
                            io.github.mistyrinka.miria.ui.screens.DiagnosticsScreen(
                                logs = crashLogs,
                                onClearAll = {
                                    io.github.mistyrinka.miria.data.MiriaCrashHandler.clearLogs(
                                        io.github.mistyrinka.miria.data.MiriaCrashHandler.crashDir(baseContext)
                                    )
                                    crashLogs = emptyList()
                                },
                                onBack = { state = state.copy(screen = MiriaScreen.Settings) }
                            )
                        }

                        MiriaScreen.Language -> {
                            LanguageSettingsScreen(
                                selected = state.languageOption,
                                onSelect = { option: MiriaLanguageOption ->
                                    state = state.copy(languageOption = option)
                                    scope.launch { languagePrefs.setLanguageOption(option) }
                                },
                                onBack = { state = state.copy(screen = (if (fromSettingsHub) MiriaScreen.Settings else MiriaScreen.Chat)) }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.isAttachmentSheetOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing)
                    ) + fadeIn(tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing)),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing)
                    ) + fadeOut(tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing))
                ) {
                    AttachmentSheet(
                        providers = state.providers,
                        activeProviderId = state.activeProvider?.id,
                        canSwitchModel = !state.isStreaming,
                        onSwitchModel = { id, model ->
                            if (!state.isStreaming) {
                                scope.launch {
                                    appPrefs.selectProviderModel(id, model)
                                    state = state.copy(isAttachmentSheetOpen = false)
                                }
                            }
                        },
                        onManageModels = {
                            fromSettingsHub = false
                            state = state.copy(isAttachmentSheetOpen = false, screen = MiriaScreen.ModelsSettings)
                        },
                        tokenSaverEnabled = state.tokenSaverActiveForConversation,
                        tokenSaverRecentTurns = state.tokenSaverRecentTurns,
                        onToggleTokenSaver = { enabled ->
                            scope.launch {
                                val cid = state.conversationId
                                if (cid != null && appSettingsSnapshot.tokenSaverConversationOverrides.containsKey(cid)) {
                                    appPrefs.setTokenSaverConversationOverride(cid, enabled)
                                } else {
                                    appPrefs.setTokenSaverEnabled(enabled)
                                }
                            }
                        },
                        onViewSummary = {
                            state = state.copy(isAttachmentSheetOpen = false, screen = MiriaScreen.ConversationSummary)
                        },
                        onDismiss = { state = state.copy(isAttachmentSheetOpen = false) },
                        onSelectAttachment = { label ->
                            state = state.copy(isAttachmentSheetOpen = false)
                            appendLocalUserMessage(label)
                        },
                        onStartCallDemo = {
                            state = state.copy(
                                isAttachmentSheetOpen = false,
                                screen = MiriaScreen.Call,
                                messages = if (state.demoModeEnabled) defaultCallMessages() else state.messages
                            )
                        },
                        onTryBrowserDemo = {
                            triggerBrowserTask("幫我找濟州島的海景民宿")
                        }
                    )
                }

                AnimatedVisibility(
                    visible = state.isQuestionSheetOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing)
                    ) + fadeIn(tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing)),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing)
                    ) + fadeOut(tween(MiriaMotion.QUESTION_SHEET_MS, easing = MiriaMotion.Easing))
                ) {
                    QuestionOfDaySheet(
                        onDismiss = { state = state.copy(isQuestionSheetOpen = false) },
                        onSelectOption = {},
                        onAnswer = { question, choice ->
                            if (state.isQuestionSheetOpen && !state.isStreaming &&
                                conversationReady && !conversationTransition
                            ) {
                                val demo = state.demoModeEnabled
                                submitQuestionOfDay(
                                    choice = choice,
                                    memoryText = localizedContext.getString(R.string.qotd_memory, question, choice.trim()),
                                    saveMemory = state.memoryEnabled,
                                    close = {
                                        state = state.copy(
                                            isQuestionSheetOpen = false,
                                            isDrawerOpen = false,
                                            screen = MiriaScreen.Chat
                                        )
                                    },
                                    save = { entry ->
                                        if (demo) scope.launch { saveQuestionPreference(memoryStore, entry) }
                                    },
                                    send = { text, entry ->
                                        if (!demo && state.activeProvider == null && entry != null) {
                                            scope.launch { saveQuestionPreference(memoryStore, entry) }
                                        }
                                        scope.launch { proactivePrefs.markQotdAnswered(java.time.LocalDate.now().toEpochDay()) }
                                        handleSendPrompt(text, entry)
                                    }
                                )
                            }
                        }
                    )
                }


                if (showStartupSplash) {
                    MiriaStartupHandoff(
                        ready = conversationReady && startupFontReady && startupLanguageReady,
                        dark = darkTheme,
                        reducedMotion = state.reducedMotionEnabled
                    )
                }
            }
        }
    }
}

private fun StoredMessage.toChatMessage(): ChatMessage = ChatMessage(
    id = id,
    isUser = role == MessageRole.USER,
    text = text,
    toolSummary = toolSummary
)
