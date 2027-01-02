package io.github.mistyrinka.miria

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.data.ConversationHistoryItem
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.ui.screens.ConversationHistoryScreen
import io.github.mistyrinka.miria.data.ThemeMode
import io.github.mistyrinka.miria.data.MiriaLanguagePreferences
import io.github.mistyrinka.miria.model.SummaryContent
import io.github.mistyrinka.miria.model.SummaryLayout
import io.github.mistyrinka.miria.model.SummarySettings
import io.github.mistyrinka.miria.ui.components.demoGlanceItems
import io.github.mistyrinka.miria.core.memory.demoMemoryEntries
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import io.github.mistyrinka.miria.ui.screens.LanguageSettingsScreen
import io.github.mistyrinka.miria.ui.screens.MemorySettingsScreen
import io.github.mistyrinka.miria.ui.screens.ModelsSettingsScreen
import io.github.mistyrinka.miria.ui.screens.DisplaySettingsScreen
import io.github.mistyrinka.miria.ui.screens.UsageSettingsScreen
import io.github.mistyrinka.miria.core.model.UsageAggregator
import io.github.mistyrinka.miria.core.model.UsageRecord
import io.github.mistyrinka.miria.ui.screens.OnboardingScreen
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.model.browserCollapsedMessages
import io.github.mistyrinka.miria.model.browserExpandedMessages
import io.github.mistyrinka.miria.model.browserWorkingMessages
import io.github.mistyrinka.miria.model.defaultCallMessages
import io.github.mistyrinka.miria.model.defaultIdleMessages
import io.github.mistyrinka.miria.ui.screens.AttachmentSheet
import io.github.mistyrinka.miria.ui.screens.CallScreen
import io.github.mistyrinka.miria.ui.screens.CharacterPickerScreen
import io.github.mistyrinka.miria.ui.screens.ChatScreen
import io.github.mistyrinka.miria.ui.screens.DrawerHost
import io.github.mistyrinka.miria.ui.screens.FocusedCharacterScreen
import io.github.mistyrinka.miria.ui.screens.FontSettingsScreen
import io.github.mistyrinka.miria.ui.screens.QuestionOfDaySheet
import io.github.mistyrinka.miria.ui.screens.SummarySettingsScreen
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.MiriaTheme
import org.junit.Rule
import org.junit.Test

class MiriaScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2340,
            density = Density(420)
        ),
        theme = "android:Theme.Material.Light.NoActionBar"
    )

    @Test
    fun screen01_chat_idle() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen02_browser_collapsed() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = true, glanceItems = demoGlanceItems(),
                        browserMode = BrowserMode.Collapsed,
                        isBrowserWorking = true,
                        contextChipLabel = "Jeju Stay",
                        messages = browserCollapsedMessages()
                    ),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen03_browser_expanded() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = true, glanceItems = demoGlanceItems(),
                        browserMode = BrowserMode.Expanded,
                        contextChipLabel = "Jeju Stay",
                        messages = browserExpandedMessages()
                    ),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen04_focused_character() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.NoonNap) {
                FocusedCharacterScreen(
                    previousLine = "Ten minutes before, please.",
                    currentReply = "I’ll remind you at 5:32.",
                    inputText = "", onInputChange = {}, onDismiss = {},
                    onPlusClick = {}, onMicOrSendClick = {}
                )
            }
        }
    }

    @Test
    fun screen05_call() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.CallPink) {
                CallScreen(
                    timerText = "0:05", calleeName = "Olive & Fig", calleeNumber = "02-0000-1234",
                    statusText = "Miria is speaking", messages = defaultCallMessages(),
                    inputText = "", onInputChange = {}, onHangUp = {}, onSend = {}
                )
            }
        }
    }

    @Test
    fun screen06_drawer() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                DrawerHost(
                    isOpen = true, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    dragProgressOverride = 1f
                ) {
                    ChatScreen(
                        state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        }
    }

    @Test
    fun screen07_question_of_day() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.NoonNap) {
                QuestionOfDaySheet(onDismiss = {}, onSelectOption = {})
            }
        }
    }

    @Test
    fun screen08_character_picker() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                CharacterPickerScreen(selected = MiriaPalettes.DawnMist, onSelect = {}, onDone = {})
            }
        }
    }

    @Test
    fun screen09_summary_settings() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.SummaryLavender) {
                SummarySettingsScreen(
                    palette = MiriaPalettes.SummaryLavender,
                    settings = SummarySettings(),
                    glanceItems = demoGlanceItems(),
                    onSettingsChange = {},
                    onDone = {}
                )
            }
        }
    }

    @Test
    fun screen10_attachment_sheet() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ChatScreen(
                        state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                    AttachmentSheet(onDismiss = {}, onSelectAttachment = {}, onStartCallDemo = {})
                }
            }
        }
    }

    @Test
    fun screen11a_drawer_drag_30() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                DrawerHost(
                    isOpen = false, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    dragProgressOverride = 0.30f
                ) {
                    ChatScreen(
                        state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        }
    }

    @Test
    fun screen11_drawer_mid_drag() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                DrawerHost(
                    isOpen = false, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    dragProgressOverride = 0.50f
                ) {
                    ChatScreen(
                        state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        }
    }

    @Test
    fun screen12_chat_ime_open() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = true, glanceItems = demoGlanceItems(),
                        browserMode = BrowserMode.None,
                        messages = defaultIdleMessages(),
                        inputText = "Remind me at 6 PM"
                    ),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {},
                    simulatedImeBottom = 290.dp
                )
            }
        }
    }

    @Test
    fun screen13_font_settings_light() {
        paparazzi.snapshot {
            MiriaTheme(
                palette = MiriaPalettes.DawnMist,
                fontWeightSetting = MiriaFontWeightSetting.LIGHT
            ) {
                FontSettingsScreen(
                    selectedSetting = MiriaFontWeightSetting.LIGHT,
                    onSelectSetting = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen14_font_settings_bold() {
        paparazzi.snapshot {
            MiriaTheme(
                palette = MiriaPalettes.DawnMist,
                fontWeightSetting = MiriaFontWeightSetting.BOLD
            ) {
                FontSettingsScreen(
                    selectedSetting = MiriaFontWeightSetting.BOLD,
                    onSelectSetting = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen15_browser_working() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = true, glanceItems = demoGlanceItems(),
                        browserMode = BrowserMode.Collapsed,
                        isBrowserWorking = true,
                        contextChipLabel = "Jeju Stay",
                        messages = browserWorkingMessages()
                    ),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen16_language_zh_tw() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(
                softButtons = false,
                locale = "zh-rTW"
            )
        )
        try {
            paparazzi.snapshot {
                MiriaTheme {
                    LanguageSettingsScreen(
                        selected = MiriaLanguageOption.TRADITIONAL_CHINESE,
                        onSelect = {},
                        onBack = {}
                    )
                }
            }
        } finally {
            paparazzi.unsafeUpdateConfig(
                deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false)
            )
        }
    }

    @Test
    fun screen17_glance_big_date() {
        paparazzi.snapshot {
            MiriaTheme {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = true, glanceItems = demoGlanceItems(),
                        summarySettings = SummarySettings(
                            content = SummaryContent.MY_DAY,
                            layout = SummaryLayout.BIG_DATE
                        )
                    ),
                    onInputChange = {},
                    onSend = {},
                    onAttachClick = {},
                    onAvatarClick = {},
                    onStatusClick = {},
                    onBrowserExpand = {},
                    onBrowserCollapse = {},
                    onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen18_glance_card() {
        paparazzi.snapshot {
            MiriaTheme {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = true, glanceItems = demoGlanceItems(),
                        summarySettings = SummarySettings(
                            content = SummaryContent.TASKS,
                            layout = SummaryLayout.CARD
                        )
                    ),
                    onInputChange = {},
                    onSend = {},
                    onAttachClick = {},
                    onAvatarClick = {},
                    onStatusClick = {},
                    onBrowserExpand = {},
                    onBrowserCollapse = {},
                    onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen19_exit_pill() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(
                softButtons = false,
                locale = "zh-rTW"
            )
        )
        try {
            paparazzi.snapshot {
                MiriaTheme {
                    ChatScreen(
                        state = MiriaUiState(
                            demoModeEnabled = true, glanceItems = demoGlanceItems(),
                            showExitHintPill = true
                        ),
                        onInputChange = {},
                        onSend = {},
                        onAttachClick = {},
                        onAvatarClick = {},
                        onStatusClick = {},
                        onBrowserExpand = {},
                        onBrowserCollapse = {},
                        onBrowserClose = {}
                    )
                }
            }
        } finally {
            paparazzi.unsafeUpdateConfig(
                deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false)
            )
        }
    }

    @Test
    fun screen20_models_settings() {
        paparazzi.snapshot {
            MiriaTheme {
                ModelsSettingsScreen(
                    providers = listOf(
                        ProviderConfig(
                            id = "p1",
                            displayName = "公司 OpenAI",
                            type = ProviderType.OPENAI_COMPATIBLE,
                            baseUrl = "https://api.openai.com/v1",
                            modelName = "gpt-4o-mini"
                        ),
                        ProviderConfig(
                            id = "p2",
                            displayName = "DeepSeek 備用",
                            type = ProviderType.ANTHROPIC,
                            baseUrl = "https://api.anthropic.com",
                            modelName = "claude-3-5-sonnet-latest"
                        )
                    ),
                    defaultProviderId = "p1",
                    demoModeEnabled = false,
                    hasSavedKey = { true },
                    onSaveProvider = { _, _, _ -> },
                    onDeleteProvider = {},
                    onSelectDefault = {},
                    onToggleDemoMode = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 142) },
                    onRerunOnboarding = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen21_memory_settings() {
        paparazzi.snapshot {
            MiriaTheme {
                MemorySettingsScreen(
                    memories = demoMemoryEntries(),
                    storageMode = MemoryStorageMode.ON_DEVICE,
                    autoExtractEnabled = true,
                    onSelectStorageMode = {},
                    onToggleAutoExtract = {},
                    onAddManualMemory = {},
                    onDeleteMemory = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen22_onboarding_step0_welcome() {
        paparazzi.snapshot {
            MiriaTheme {
                OnboardingScreen(
                    palette = MiriaPalettes.DawnMist,
                    languageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
                    fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                    initialStep = 0,
                    onSelectLanguage = {},
                    onSelectFontWeight = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                    onSkipDemoMode = {},
                    onComplete = { _, _, _ -> }
                )
            }
        }
    }

    @Test
    fun screen23_onboarding_step1_provider() {
        paparazzi.snapshot {
            MiriaTheme {
                OnboardingScreen(
                    palette = MiriaPalettes.DawnMist,
                    languageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
                    fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                    initialStep = 2,
                    onSelectLanguage = {},
                    onSelectFontWeight = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                    onSkipDemoMode = {},
                    onComplete = { _, _, _ -> }
                )
            }
        }
    }

    @Test
    fun screen24_onboarding_step2_key() {
        paparazzi.snapshot {
            MiriaTheme {
                OnboardingScreen(
                    palette = MiriaPalettes.DawnMist,
                    languageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
                    fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                    initialStep = 3,
                    onSelectLanguage = {},
                    onSelectFontWeight = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                    onSkipDemoMode = {},
                    onComplete = { _, _, _ -> }
                )
            }
        }
    }

    @Test
    fun screen25_onboarding_step3_memory() {
        paparazzi.snapshot {
            MiriaTheme {
                OnboardingScreen(
                    palette = MiriaPalettes.DawnMist,
                    languageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
                    fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                    initialStep = 4,
                    onSelectLanguage = {},
                    onSelectFontWeight = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                    onSkipDemoMode = {},
                    onComplete = { _, _, _ -> }
                )
            }
        }
    }

    @Test
    fun screen26_onboarding_step4_appearance() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(
                softButtons = false,
                locale = "zh-rTW"
            )
        )
        try {
            paparazzi.snapshot {
                MiriaTheme {
                    OnboardingScreen(
                        palette = MiriaPalettes.DawnMist,
                        languageOption = MiriaLanguageOption.TRADITIONAL_CHINESE,
                        fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                        initialStep = 5,
                        onSelectLanguage = {},
                        onSelectFontWeight = {},
                        onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                        onSkipDemoMode = {},
                        onComplete = { _, _, _ -> }
                    )
                }
            }
        } finally {
            paparazzi.unsafeUpdateConfig(
                deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false)
            )
        }
    }

    private fun zhTw() {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false, locale = "zh-rTW")
        )
    }

    private fun resetLocale() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false))
    }

    @Test
    fun screen27_onboarding_permissions_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme {
                    OnboardingScreen(
                        palette = MiriaPalettes.DawnMist,
                        languageOption = MiriaLanguageOption.TRADITIONAL_CHINESE,
                        fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                        initialStep = 1,
                        onSelectLanguage = {},
                        onSelectFontWeight = {},
                        onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                        onSkipDemoMode = {},
                        onComplete = { _, _, _ -> }
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen28_ai_sources_editor_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme {
                    ModelsSettingsScreen(
                        providers = listOf(
                            ProviderConfig(
                                id = "p3",
                                displayName = "OpenRouter",
                                type = ProviderType.OPENAI_COMPATIBLE,
                                baseUrl = "https://openrouter.ai/api/v1",
                                modelName = "anthropic/claude-3.5-sonnet",
                                enabledModels = listOf("anthropic/claude-3.5-sonnet", "deepseek/deepseek-chat", "openai/gpt-4o-mini")
                            )
                        ),
                        defaultProviderId = "p3",
                        demoModeEnabled = false,
                        hasSavedKey = { true },
                        onSaveProvider = { _, _, _ -> },
                        onDeleteProvider = {},
                        onSelectDefault = {},
                        onToggleDemoMode = {},
                        onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 142) },
                        onRerunOnboarding = {},
                        onBack = {},
                        initialEditingId = "p3",
                        initialFetchedModels = listOf(
                            "anthropic/claude-3.5-sonnet",
                            "deepseek/deepseek-chat",
                            "google/gemini-2.0-flash",
                            "openai/gpt-4o-mini",
                            "openrouter/auto"
                        )
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen29_usage_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme {
                    UsageSettingsScreen(
                        summary = UsageAggregator.summarize(
                            listOf(
                                UsageRecord("u1", today, "p1", "公司 OpenAI", "gpt-4o-mini", 820, 260, 1080, false),
                                UsageRecord("u2", today - 3_600_000, "p2", "DeepSeek 備用", "deepseek-chat", 1400, 520, 1920, false),
                                UsageRecord("u3", today - 2 * 86_400_000L, "p3", "OpenRouter", "openrouter/auto", 640, 310, 950, true),
                                UsageRecord("u4", today - 20 * 86_400_000L, "p1", "公司 OpenAI", "gpt-4o-mini", 2100, 700, 2800, false)
                            ),
                            today
                        ),
                        providers = listOf(
                            ProviderConfig("p1", "公司 OpenAI", ProviderType.OPENAI_COMPATIBLE, "https://api.openai.com/v1", "gpt-4o-mini"),
                            ProviderConfig("p2", "DeepSeek 備用", ProviderType.OPENAI_COMPATIBLE, "https://api.deepseek.com", "deepseek-chat"),
                            ProviderConfig("p3", "OpenRouter", ProviderType.OPENAI_COMPATIBLE, "https://openrouter.ai/api/v1", "openrouter/auto")
                        ),
                        onClearHistory = {},
                        onBack = {}
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    private val today: Long = 1_767_283_200_000L

    @Test
    fun screen30_chat_idle_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                ChatScreen(
                    state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {}
                )
            }
        }
    }

    @Test
    fun screen31_drawer_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                DrawerHost(
                    isOpen = true, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    dragProgressOverride = 1f
                ) {
                    ChatScreen(
                        state = MiriaUiState(demoModeEnabled = true, glanceItems = demoGlanceItems(), browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        }
    }

    @Test
    fun screen32_ai_sources_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                ModelsSettingsScreen(
                    providers = listOf(
                        ProviderConfig("p1", "公司 OpenAI", ProviderType.OPENAI_COMPATIBLE, "https://api.openai.com/v1", "gpt-4o-mini")
                    ),
                    defaultProviderId = "p1",
                    demoModeEnabled = false,
                    hasSavedKey = { true },
                    onSaveProvider = { _, _, _ -> },
                    onDeleteProvider = {},
                    onSelectDefault = {},
                    onToggleDemoMode = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                    onRerunOnboarding = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen33_usage_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                UsageSettingsScreen(
                    summary = UsageAggregator.summarize(
                        listOf(UsageRecord("u1", today, "p1", "公司 OpenAI", "gpt-4o-mini", 820, 260, 1080, false)),
                        today
                    ),
                    providers = listOf(
                        ProviderConfig("p1", "公司 OpenAI", ProviderType.OPENAI_COMPATIBLE, "https://api.openai.com/v1", "gpt-4o-mini")
                    ),
                    onClearHistory = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen34_display_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                DisplaySettingsScreen(
                    blurEnabled = true,
                    reducedMotion = false,
                    fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                    onToggleBlur = {},
                    onToggleReducedMotion = {},
                    onOpenFontSettings = {},
                    onOpenAboutLicenses = {},
                    themeMode = ThemeMode.DARK,
                    onSelectThemeMode = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen35_onboarding_welcome_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                OnboardingScreen(
                    palette = MiriaPalettes.DawnMist,
                    languageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
                    fontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
                    initialStep = 0,
                    onSelectLanguage = {},
                    onSelectFontWeight = {},
                    onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 120) },
                    onSkipDemoMode = {},
                    onComplete = { _, _, _ -> }
                )
            }
        }
    }

    @Test
    fun screen36_chat_real_empty_light() {

        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = MiriaUiState(
                            browserMode = BrowserMode.None,
                            demoModeEnabled = false,
                            messages = emptyList(),
                            memories = emptyList(),
                            glanceDateOverride = java.time.LocalDate.of(2027, 1, 2)
                        ),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally {

        }
    }

    @Test
    fun screen37_chat_real_empty_dark() {

        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = MiriaUiState(
                            browserMode = BrowserMode.None,
                            demoModeEnabled = false,
                            messages = emptyList(),
                            memories = emptyList(),
                            glanceDateOverride = java.time.LocalDate.of(2027, 1, 2)
                        ),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally {

        }
    }

    @Test
    fun screen38_chat_real_empty_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = MiriaUiState(
                            browserMode = BrowserMode.None,
                            demoModeEnabled = false,
                            messages = emptyList(),
                            memories = emptyList(),
                            glanceDateOverride = java.time.LocalDate.of(2027, 1, 2)
                        ),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen39_chat_real_memory_dark() {

        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = MiriaUiState(
                            browserMode = BrowserMode.None,
                            demoModeEnabled = false,
                            messages = emptyList(),
                            memories = listOf(MemoryEntry(id = "mem", content = "明天上午和朋友去散步", createdAtMs = 1)),
                            glanceDateOverride = java.time.LocalDate.of(2027, 1, 2)
                        ),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally {

        }
    }

    @Test
    fun screen40_history() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ConversationHistoryScreen(
                        conversations = listOf(
                            ConversationHistoryItem("h1", "週末旅行計畫", "可以先去海邊走走。", 6, today),
                            ConversationHistoryItem("h2", "晚餐食譜", "番茄和雞蛋很容易做。", 3, today - 86_400_000),
                            ConversationHistoryItem("h3", "New chat", "", 0, today - 172_800_000)
                        ),
                        activeConversationId = "h2",
                        mainConversationId = "h1",
                        onNewSideChat = {},
                        onOpen = {}, onDelete = {}, onClearAll = {}, onBack = {}
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen41_history_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ConversationHistoryScreen(
                        conversations = listOf(
                            ConversationHistoryItem("h1", "週末旅行計畫", "可以先去海邊走走。", 6, today),
                            ConversationHistoryItem("h2", "晚餐食譜", "番茄和雞蛋很容易做。", 3, today - 86_400_000),
                            ConversationHistoryItem("h3", "New chat", "", 0, today - 172_800_000)
                        ),
                        activeConversationId = "h2",
                        mainConversationId = "h1",
                        onNewSideChat = {},
                        onOpen = {}, onDelete = {}, onClearAll = {}, onBack = {}
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }
    @Test
    fun screen42_ai_sources_editor_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ModelsSettingsScreen(
                        providers = emptyList(),
                        defaultProviderId = null,
                        demoModeEnabled = false,
                        hasSavedKey = { true },
                        onSaveProvider = { _, _, _ -> },
                        onDeleteProvider = {},
                        onSelectDefault = {},
                        onToggleDemoMode = {},
                        onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 142) },
                        onRerunOnboarding = {},
                        onBack = {},
                        initialShowEditor = true
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }


    @Test
    fun screen43_attachment_model_switcher() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    AttachmentSheet(
                        onDismiss = {}, onSelectAttachment = {}, onStartCallDemo = {},
                        providers = listOf(
                            ProviderConfig(
                                id = "p1", displayName = "OpenAI", type = ProviderType.OPENAI_COMPATIBLE,
                                modelName = "gpt-4o-mini", enabledModels = listOf("gpt-4o-mini", "gpt-4o")
                            ),
                            ProviderConfig(
                                id = "p2", displayName = "OpenRouter", type = ProviderType.OPENAI_COMPATIBLE,
                                baseUrl = "https://openrouter.ai/api/v1",
                                modelName = "deepseek/deepseek-chat",
                                enabledModels = listOf("deepseek/deepseek-chat", "anthropic/claude-3.5-sonnet", "my-custom-model")
                            )
                        ),
                        activeProviderId = "p1",
                        onSwitchModel = { _, _ -> }
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen44_attachment_model_switcher_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    AttachmentSheet(
                        onDismiss = {}, onSelectAttachment = {}, onStartCallDemo = {},
                        providers = listOf(
                            ProviderConfig(
                                id = "p1", displayName = "OpenAI", type = ProviderType.OPENAI_COMPATIBLE,
                                modelName = "gpt-4o-mini", enabledModels = listOf("gpt-4o-mini", "gpt-4o")
                            ),
                            ProviderConfig(
                                id = "p2", displayName = "OpenRouter", type = ProviderType.OPENAI_COMPATIBLE,
                                baseUrl = "https://openrouter.ai/api/v1",
                                modelName = "deepseek/deepseek-chat",
                                enabledModels = listOf("deepseek/deepseek-chat", "anthropic/claude-3.5-sonnet", "my-custom-model")
                            )
                        ),
                        activeProviderId = "p1",
                        onSwitchModel = { _, _ -> }
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen45_ai_sources_multi_model_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ModelsSettingsScreen(
                        providers = listOf(
                            ProviderConfig(
                                id = "p1", displayName = "OpenAI", type = ProviderType.OPENAI_COMPATIBLE,
                                modelName = "gpt-4o-mini", enabledModels = listOf("gpt-4o-mini", "gpt-4o")
                            ),
                            ProviderConfig(
                                id = "p2", displayName = "OpenRouter", type = ProviderType.OPENAI_COMPATIBLE,
                                baseUrl = "https://openrouter.ai/api/v1",
                                modelName = "deepseek/deepseek-chat",
                                enabledModels = listOf("deepseek/deepseek-chat", "anthropic/claude-3.5-sonnet", "my-custom-model")
                            )
                        ),
                        defaultProviderId = "p1",
                        demoModeEnabled = false,
                        hasSavedKey = { true },
                        onSaveProvider = { _, _, _ -> },
                        onDeleteProvider = {},
                        onSelectDefault = {},
                        onToggleDemoMode = {},
                        onTestConnection = { _, _ -> ConnectionTestResult(true, "ok", 142) },
                        onRerunOnboarding = {},
                        onBack = {}
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen46_startup_splash() {
        paparazzi.snapshot {
            MiriaStartupSplash(dark = false, animate = false)
        }
    }

    @Test
    fun screen47_startup_splash_dark() {
        paparazzi.snapshot {
            MiriaStartupSplash(dark = true, animate = false)
        }
    }

    @Test
    fun screen48_question_of_day_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    QuestionOfDaySheet(onDismiss = {}, onSelectOption = {})
                }
            }
        } finally {
            resetLocale()
        }
    }

    private fun longChatMessages(): List<io.github.mistyrinka.miria.model.ChatMessage> =
        List(12) { i ->
            io.github.mistyrinka.miria.model.ChatMessage(
                id = "long_" + i,
                isUser = i % 2 == 0,
                text = if (i % 2 == 0) "第" + (i / 2 + 1) + "個問題：今天下午適合做什麼？"
                else "可以先把手邊的事情整理一下，再到附近走走。天氣不錯的話，找個安靜的地方休息片刻也不錯。這段訊息用來確認捲動後的文字仍然清楚。"
            )
        }

    @Test
    fun screen49_chat_ime_long_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = MiriaUiState(
                            demoModeEnabled = false,
                            languageOption = MiriaLanguageOption.TRADITIONAL_CHINESE,
                            browserMode = BrowserMode.None,
                            messages = longChatMessages()
                        ),
                        onInputChange = {}, onAttachClick = {}, onSend = {},
                        onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                        onBrowserCollapse = {}, onBrowserClose = {},
                        simulatedImeBottom = 290.dp,
                        simulatedStatusTop = 32.dp
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen50_chat_long_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                ChatScreen(
                    state = MiriaUiState(
                        demoModeEnabled = false,
                        browserMode = BrowserMode.None,
                        messages = longChatMessages()
                    ),
                    onInputChange = {}, onAttachClick = {}, onSend = {},
                    onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                    onBrowserCollapse = {}, onBrowserClose = {},
                    simulatedStatusTop = 32.dp
                )
            }
        }
    }

    @Test
    fun screen51_advanced_system_prompt_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.AdvancedSettingsScreen(
                        customPrompt = "", onSave = {}, onReset = {}, onBack = {}
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen52_chat_weather_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        io.github.mistyrinka.miria.ui.components.LocalMiriaWeather provides
                            io.github.mistyrinka.miria.core.model.WeatherForecast(
                                time = "2027-01-02T10:00", temperature = 18.0, weatherCode = 61,
                                hourly = emptyList()
                            )
                    ) {
                        ChatScreen(
                            state = MiriaUiState(
                                demoModeEnabled = false,
                                languageOption = MiriaLanguageOption.TRADITIONAL_CHINESE,
                                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                                browserMode = BrowserMode.None,
                                messages = emptyList()
                            ),
                            onInputChange = {}, onAttachClick = {}, onSend = {},
                            onAvatarClick = {}, onStatusClick = {}, onBrowserExpand = {},
                            onBrowserCollapse = {}, onBrowserClose = {}
                        )
                    }
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen53_weather_settings_dark() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.SummarySettingsScreen(
                        palette = MiriaPalettes.DawnMist,
                        settings = SummarySettings(),
                        glanceItems = emptyList(),
                        onSettingsChange = {},
                        onDone = {},
                        weatherSettingsContent = {
                            io.github.mistyrinka.miria.ui.screens.WeatherSettingsSection(
                                settings = io.github.mistyrinka.miria.core.model.WeatherSettings(
                                    city = io.github.mistyrinka.miria.core.model.WeatherCity("台北", 25.033, 121.5654),
                                    alertsEnabled = true
                                ),
                                onSearch = { emptyList() },
                                onCitySelected = {},
                                onAlertsChanged = {}
                            )
                        }
                    )
                }
            }
        } finally {
            resetLocale()
        }
    }


    @Test
    fun screen54_settings_hub_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.SettingsScreen(onSelect = {}, onBack = {})
                }
            }
        } finally {
            resetLocale()
        }
    }

    @Test
    fun screen55_character_picker_dark() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                io.github.mistyrinka.miria.ui.screens.CharacterPickerScreen(
                    selected = MiriaPalettes.DawnMist,
                    onSelect = {},
                    onDone = {}
                )
            }
        }
    }


    @Test
    fun screen56_proactive_settings_light_zh_tw() {
        zhTw()
        try {
            val sampleLogs = listOf(
                io.github.mistyrinka.miria.core.model.ProactiveLogEntry(
                    id = "l1",
                    type = io.github.mistyrinka.miria.core.model.ProactiveType.MORNING_BRIEF,
                    dedupeKey = "brief:2027-01-02",
                    preview = "早安。台北今天多雲 17°–23°，空氣品質良好。昨晚提到的專案簡報，今天需要幫你順一次重點嗎？",
                    scheduledAtMs = 1798848000000L,
                    sentAtMs = 1798848000000L,
                    status = io.github.mistyrinka.miria.core.model.ProactiveStatus.OPENED
                ),
                io.github.mistyrinka.miria.core.model.ProactiveLogEntry(
                    id = "l2",
                    type = io.github.mistyrinka.miria.core.model.ProactiveType.WEATHER,
                    dedupeKey = "weather:2027-01-02:RAIN",
                    preview = "台北午後降雨機率偏高，出門記得帶把傘。",
                    scheduledAtMs = 1798862400000L,
                    sentAtMs = 1798862400000L,
                    status = io.github.mistyrinka.miria.core.model.ProactiveStatus.SENT
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.ProactiveSettingsScreen(
                        settings = io.github.mistyrinka.miria.core.model.ProactiveSettings(throttledTypes = setOf(io.github.mistyrinka.miria.core.model.ProactiveType.QOTD)),
                        logs = sampleLogs,
                        notificationsGranted = true,
                        onSettingsChange = {},
                        onGrantNotificationPermission = {},
                        onRestoreTypeFrequency = {},
                        onSendTestPush = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen57_proactive_settings_dark_zh_tw() {
        zhTw()
        try {
            val sampleLogs = listOf(
                io.github.mistyrinka.miria.core.model.ProactiveLogEntry(
                    id = "l1",
                    type = io.github.mistyrinka.miria.core.model.ProactiveType.MORNING_BRIEF,
                    dedupeKey = "brief:2027-01-02",
                    preview = "早安。台北今天多雲 17°–23°，空氣品質良好。昨晚提到的專案簡報，今天需要幫你順一次重點嗎？",
                    scheduledAtMs = 1798848000000L,
                    sentAtMs = 1798848000000L,
                    status = io.github.mistyrinka.miria.core.model.ProactiveStatus.OPENED
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.ProactiveSettingsScreen(
                        settings = io.github.mistyrinka.miria.core.model.ProactiveSettings(throttledTypes = setOf(io.github.mistyrinka.miria.core.model.ProactiveType.MORNING_BRIEF)),
                        logs = sampleLogs,
                        notificationsGranted = true,
                        onSettingsChange = {},
                        onGrantNotificationPermission = {},
                        onRestoreTypeFrequency = {},
                        onSendTestPush = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen58_proactive_notification_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.ProactiveNotificationPreviewCard(
                        message = "早安。台北今天多雲 17°–23°，紫外線中等、空氣良好。今天有安排牙醫回診，出門前別忘了帶健保卡。",
                        timestamp = "08:00"
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen59_todos_light_zh_tw() {
        zhTw()
        try {
            val sampleTodos = listOf(
                io.github.mistyrinka.miria.core.model.TodoItem(
                    id = "t1", title = "交房租", dueAtMs = 1798938000000L, notes = "轉帳給房東",
                    isDone = false, createdAtMs = 1798848000000L, explicitTime = true
                ),
                io.github.mistyrinka.miria.core.model.TodoItem(
                    id = "t2", title = "寄出設計稿檢視連結", dueAtMs = 1798880400000L, notes = "",
                    isDone = false, createdAtMs = 1798848000000L, explicitTime = true
                ),
                io.github.mistyrinka.miria.core.model.TodoItem(
                    id = "t3", title = "買烏龍茶葉", dueAtMs = null, notes = "",
                    isDone = true, completedAtMs = 1798850000000L, createdAtMs = 1798840000000L
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.TodosScreen(
                        todos = sampleTodos,
                        onAddTodo = { _, _, _ -> },
                        onToggleDone = { _, _ -> },
                        onDelete = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen60_todos_dark_zh_tw() {
        zhTw()
        try {
            val sampleTodos = listOf(
                io.github.mistyrinka.miria.core.model.TodoItem(
                    id = "t1", title = "交房租", dueAtMs = 1798938000000L, notes = "轉帳給房東",
                    isDone = false, createdAtMs = 1798848000000L, explicitTime = true
                ),
                io.github.mistyrinka.miria.core.model.TodoItem(
                    id = "t2", title = "寄出設計稿檢視連結", dueAtMs = 1798880400000L, notes = "",
                    isDone = false, createdAtMs = 1798848000000L, explicitTime = true
                ),
                io.github.mistyrinka.miria.core.model.TodoItem(
                    id = "t3", title = "買烏龍茶葉", dueAtMs = null, notes = "",
                    isDone = true, completedAtMs = 1798850000000L, createdAtMs = 1798840000000L
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.TodosScreen(
                        todos = sampleTodos,
                        onAddTodo = { _, _, _ -> },
                        onToggleDone = { _, _ -> },
                        onDelete = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen61_glance_events_light_zh_tw() {
        zhTw()
        try {
            val zone = java.time.ZoneId.of("Asia/Taipei")
            val evStart = java.time.ZonedDateTime.of(2027, 1, 2, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                upcomingEvents = listOf(
                    io.github.mistyrinka.miria.core.model.CalendarEvent("e1", 1L, "產品設計評審", evStart, evStart + 3_600_000L, false, "會議室 B")
                ),
                openTodos = listOf(
                    io.github.mistyrinka.miria.core.model.TodoItem("t1", "交房租", evStart + 7_200_000L)
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "今天還有什麼安排？"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "下午三點在會議室 B 有產品設計評審，另外待辦清單裡還有「交房租」。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen62_glance_events_dark_zh_tw() {
        zhTw()
        try {
            val zone = java.time.ZoneId.of("Asia/Taipei")
            val evStart = java.time.ZonedDateTime.of(2027, 1, 2, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                upcomingEvents = listOf(
                    io.github.mistyrinka.miria.core.model.CalendarEvent("e1", 1L, "產品設計評審", evStart, evStart + 3_600_000L, false, "會議室 B")
                ),
                openTodos = listOf(
                    io.github.mistyrinka.miria.core.model.TodoItem("t1", "交房租", evStart + 7_200_000L)
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "今天還有什麼安排？"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "下午三點在會議室 B 有產品設計評審，另外待辦清單裡還有「交房租」。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen63_calendar_confirm_light_zh_tw() {
        zhTw()
        try {
            val zone = java.time.ZoneId.of("Asia/Taipei")
            val start = java.time.ZonedDateTime.of(2027, 1, 3, 10, 30, 0, 0, zone).toInstant().toEpochMilli()
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                pendingCalendarEvent = io.github.mistyrinka.miria.core.model.PendingCalendarEvent(
                    id = "d1", title = "牙醫回診", startMs = start, endMs = start + 3_600_000L,
                    allDay = false, location = "台北中山診所", notes = "記得帶健保卡"
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我把明天早上十點半的牙醫回診加到行事曆，地點在台北中山診所。"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我已經整理好行程草稿，確認無誤後點下方「加入行事曆」就會幫你寫入。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen64_calendar_confirm_dark_zh_tw() {
        zhTw()
        try {
            val zone = java.time.ZoneId.of("Asia/Taipei")
            val start = java.time.ZonedDateTime.of(2027, 1, 3, 10, 30, 0, 0, zone).toInstant().toEpochMilli()
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                pendingCalendarEvent = io.github.mistyrinka.miria.core.model.PendingCalendarEvent(
                    id = "d1", title = "牙醫回診", startMs = start, endMs = start + 3_600_000L,
                    allDay = false, location = "台北中山診所", notes = "記得帶健保卡"
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我把明天早上十點半的牙醫回診加到行事曆，地點在台北中山診所。"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我已經整理好行程草稿，確認無誤後點下方「加入行事曆」就會幫你寫入。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen65_notifications_settings_light_zh_tw() {
        zhTw()
        try {
            val sampleNotifs = listOf(
                io.github.mistyrinka.miria.core.model.CapturedNotification(
                    "n1", "com.shopee.tw", "Shopee", "包裹已送達門市",
                    "您的包裹已送達 7-11 中山門市，請於 1月5日前取貨。", 1798862400000L,
                    io.github.mistyrinka.miria.core.model.NotificationCategory.DELIVERY, "[Shopee] 包裹已送達門市"
                ),
                io.github.mistyrinka.miria.core.model.CapturedNotification(
                    "n2", "com.google.android.gm", "Gmail", "產品評審會議紀錄",
                    "已附上今日會議重點與下週排程。", 1798858800000L,
                    io.github.mistyrinka.miria.core.model.NotificationCategory.EMAIL
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.NotificationSettingsScreen(
                        listenerEnabled = true,
                        settings = io.github.mistyrinka.miria.core.model.NotificationSettings(
                            allowedPackages = setOf("jp.naver.line.android", "com.google.android.gm", "com.shopee.tw"),
                            retentionDays = 3
                        ),
                        availableApps = io.github.mistyrinka.miria.ui.screens.DEFAULT_SUGGESTED_NOTIFICATION_APPS,
                        recentNotifications = sampleNotifs,
                        onOpenListenerSettings = {},
                        onTogglePackage = { _, _ -> },
                        onRetentionChange = {},
                        onClearAll = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen66_notifications_settings_dark_zh_tw() {
        zhTw()
        try {
            val sampleNotifs = listOf(
                io.github.mistyrinka.miria.core.model.CapturedNotification(
                    "n1", "com.shopee.tw", "Shopee", "包裹已送達門市",
                    "您的包裹已送達 7-11 中山門市，請於 1月5日前取貨。", 1798862400000L,
                    io.github.mistyrinka.miria.core.model.NotificationCategory.DELIVERY, "[Shopee] 包裹已送達門市"
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.NotificationSettingsScreen(
                        listenerEnabled = true,
                        settings = io.github.mistyrinka.miria.core.model.NotificationSettings(
                            allowedPackages = setOf("jp.naver.line.android", "com.google.android.gm", "com.shopee.tw"),
                            retentionDays = 3
                        ),
                        availableApps = io.github.mistyrinka.miria.ui.screens.DEFAULT_SUGGESTED_NOTIFICATION_APPS,
                        recentNotifications = sampleNotifs,
                        onOpenListenerSettings = {},
                        onTogglePackage = { _, _ -> },
                        onRetentionChange = {},
                        onClearAll = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen67_chat_notif_digest_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我整理今天的通知"),
                    io.github.mistyrinka.miria.model.ChatMessage(
                        "a1", isUser = false,
                        text = "今天共有 3 則重點通知：Shopee 通知包裹已送達 7-11 中山門市（1月5日前取貨）；Gmail 收到產品評審會議紀錄；LINE 有兩則未讀訊息詢問週末聚餐時間。"
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen68_chat_notif_digest_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我整理今天的通知"),
                    io.github.mistyrinka.miria.model.ChatMessage(
                        "a1", isUser = false,
                        text = "今天共有 3 則重點通知：Shopee 通知包裹已送達 7-11 中山門市（1月5日前取貨）；Gmail 收到產品評審會議紀錄；LINE 有兩則未讀訊息詢問週末聚餐時間。"
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen69_notif_todo_suggestion_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                pendingTodoSuggestion = io.github.mistyrinka.miria.core.model.PendingTodoSuggestion(
                    id = "s1",
                    title = "[Shopee] 包裹已送達門市",
                    notes = "您的包裹已送達 7-11 中山門市，請於 1月5日前取貨。",
                    sourceApp = "Shopee",
                    sourceNotificationId = "n1"
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我整理今天的通知"),
                    io.github.mistyrinka.miria.model.ChatMessage(
                        "a1", isUser = false,
                        text = "我看到 Shopee 通知你的包裹已經送達中山門市，需要幫你記進待辦清單嗎？"
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen70_notif_todo_suggestion_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                pendingTodoSuggestion = io.github.mistyrinka.miria.core.model.PendingTodoSuggestion(
                    id = "s1",
                    title = "[Shopee] 包裹已送達門市",
                    notes = "您的包裹已送達 7-11 中山門市，請於 1月5日前取貨。",
                    sourceApp = "Shopee",
                    sourceNotificationId = "n1"
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我整理今天的通知"),
                    io.github.mistyrinka.miria.model.ChatMessage(
                        "a1", isUser = false,
                        text = "我看到 Shopee 通知你的包裹已經送達中山門市，需要幫你記進待辦清單嗎？"
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen71_browser_3d_working_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                browserMode = BrowserMode.Collapsed,
                isBrowserWorking = true,
                browserUrl = "https://jejustay.example/search?q=ocean",
                browserPageTitle = "Jeju Stay",
                browserStatusLine = "正在閱讀…",
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我找濟州島看得到海的民宿"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我正在為你查詢濟州島海景民宿的價格與評價。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen72_browser_3d_working_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                browserMode = BrowserMode.Collapsed,
                isBrowserWorking = true,
                browserUrl = "https://jejustay.example/search?q=ocean",
                browserPageTitle = "Jeju Stay",
                browserStatusLine = "正在閱讀…",
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我找濟州島看得到海的民宿"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我正在為你查詢濟州島海景民宿的價格與評價。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen73_browser_expanded_light_zh_tw() {
        zhTw()
        try {
            val logs = listOf(
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("1", "c1", "open_url", "jejustay.example/search", "https://jejustay.example/search"),
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("2", "c1", "read_page", "Jeju Stay Listings", "https://jejustay.example/search")
            )
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                browserMode = BrowserMode.Expanded,
                isBrowserWorking = false,
                browserUrl = "https://jejustay.example/search",
                browserPageTitle = "Jeju Stay",
                browserActivityLog = logs,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我找濟州島看得到海的民宿"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "已篩選出三間海景評價最高的民宿。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen74_browser_expanded_dark_zh_tw() {
        zhTw()
        try {
            val logs = listOf(
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("1", "c1", "open_url", "jejustay.example/search", "https://jejustay.example/search"),
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("2", "c1", "read_page", "Jeju Stay Listings", "https://jejustay.example/search")
            )
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                browserMode = BrowserMode.Expanded,
                isBrowserWorking = false,
                browserUrl = "https://jejustay.example/search",
                browserPageTitle = "Jeju Stay",
                browserActivityLog = logs,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我找濟州島看得到海的民宿"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "已篩選出三間海景評價最高的民宿。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen75_browser_confirm_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                browserMode = BrowserMode.Collapsed,
                isBrowserWorking = false,
                browserUrl = "https://jejustay.example/checkout",
                browserStatusLine = "等待確認",
                pendingBrowserConfirmation = io.github.mistyrinka.miria.core.model.PendingBrowserConfirmation(
                    id = "pc1",
                    category = io.github.mistyrinka.miria.core.model.BrowserRiskCategory.PAYMENT,
                    actionLabel = "Click 確認預訂並付款",
                    url = "https://jejustay.example/checkout",
                    targetDescription = "確認預訂並付款（Sea House · $128）",
                    toolName = "click",
                    argumentsJson = "{\"element_id\":4}"
                ),
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我訂 Sea House"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我已到達預訂確認頁面，在付款前請先確認是否繼續。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen76_browser_confirm_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                browserMode = BrowserMode.Collapsed,
                isBrowserWorking = false,
                browserUrl = "https://jejustay.example/checkout",
                browserStatusLine = "等待確認",
                pendingBrowserConfirmation = io.github.mistyrinka.miria.core.model.PendingBrowserConfirmation(
                    id = "pc1",
                    category = io.github.mistyrinka.miria.core.model.BrowserRiskCategory.PAYMENT,
                    actionLabel = "Click 確認預訂並付款",
                    url = "https://jejustay.example/checkout",
                    targetDescription = "確認預訂並付款（Sea House · $128）",
                    toolName = "click",
                    argumentsJson = "{\"element_id\":4}"
                ),
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我訂 Sea House"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我已到達預訂確認頁面，在付款前請先確認是否繼續。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen77_browser_settings_light_zh_tw() {
        zhTw()
        try {
            val logs = listOf(
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("1", "c1", "web_search", "濟州島海景民宿", "https://html.duckduckgo.com/html/?q=jeju"),
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("2", "c1", "read_page", "Jeju Stay", "https://jejustay.example/search")
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.BrowserSettingsScreen(
                        settings = io.github.mistyrinka.miria.core.model.BrowserSettings(),
                        activityLog = logs,
                        onUpdateSettings = {},
                        onClearBrowsingData = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen78_browser_settings_dark_zh_tw() {
        zhTw()
        try {
            val logs = listOf(
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("1", "c1", "web_search", "濟州島海景民宿", "https://html.duckduckgo.com/html/?q=jeju"),
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("2", "c1", "read_page", "Jeju Stay", "https://jejustay.example/search")
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.BrowserSettingsScreen(
                        settings = io.github.mistyrinka.miria.core.model.BrowserSettings(),
                        activityLog = logs,
                        onUpdateSettings = {},
                        onClearBrowsingData = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen79_app_control_disclosure_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.AppControlDisclosureScreen(
                        onAcceptAndOpenSettings = {},
                        onDecline = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen80_app_control_disclosure_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.AppControlDisclosureScreen(
                        onAcceptAndOpenSettings = {},
                        onDecline = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen81_app_control_settings_light_zh_tw() {
        zhTw()
        try {
            val logs = listOf(
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("1", "c1", "intent_maps_search", "台北 101", "geo:0,0?q=Taipei+101"),
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("2", "c1", "read_screen", "Spotify", "com.spotify.music")
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.AppControlSettingsScreen(
                        isFlavorSupported = true,
                        serviceConnected = true,
                        settings = io.github.mistyrinka.miria.core.model.AppControlSettings(
                            enabled = true,
                            disclosureAccepted = true,
                            allowedPackages = setOf("com.google.android.apps.maps", "com.spotify.music")
                        ),
                        availableApps = io.github.mistyrinka.miria.accessibility.AppIntentLauncher.DEFAULT_SUGGESTED_APPS,
                        sharedActivityLog = logs,
                        onOpenDisclosure = {},
                        onToggleEnabled = {},
                        onTogglePackage = { _, _ -> },
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen82_app_control_settings_dark_zh_tw() {
        zhTw()
        try {
            val logs = listOf(
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("1", "c1", "intent_maps_search", "台北 101", "geo:0,0?q=Taipei+101"),
                io.github.mistyrinka.miria.core.model.BrowserActivityEntry("2", "c1", "read_screen", "Spotify", "com.spotify.music")
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.AppControlSettingsScreen(
                        isFlavorSupported = true,
                        serviceConnected = true,
                        settings = io.github.mistyrinka.miria.core.model.AppControlSettings(
                            enabled = true,
                            disclosureAccepted = true,
                            allowedPackages = setOf("com.google.android.apps.maps", "com.spotify.music")
                        ),
                        availableApps = io.github.mistyrinka.miria.accessibility.AppIntentLauncher.DEFAULT_SUGGESTED_APPS,
                        sharedActivityLog = logs,
                        onOpenDisclosure = {},
                        onToggleEnabled = {},
                        onTogglePackage = { _, _ -> },
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen83_app_control_overlay_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                appControlStatusLine = "正在操作 Spotify…",
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我在 Spotify 播放輕音樂"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "正在開啟 Spotify 並為你搜尋輕音樂播放清單，你隨時可以點擊上方橫條停止。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen84_app_control_overlay_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                appControlStatusLine = "正在操作 Spotify…",
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我在 Spotify 播放輕音樂"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "正在開啟 Spotify 並為你搜尋輕音樂播放清單，你隨時可以點擊上方橫條停止。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen85_app_control_confirm_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                appControlStatusLine = "等待確認",
                pendingAppControlConfirmation = io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation(
                    id = "ac1",
                    category = io.github.mistyrinka.miria.core.model.AppControlRiskCategory.SEND_MESSAGE,
                    packageName = "jp.naver.line.android",
                    targetDescription = "傳送訊息「我大概 15 分鐘後到」給 Alex",
                    toolName = "tap",
                    argumentsJson = "{\"element_id\":2}"
                ),
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我在 LINE 傳訊息給 Alex 說我 15 分鐘後到"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我已輸入訊息內容，在實際送出前請先確認。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen86_app_control_confirm_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                appControlStatusLine = "等待確認",
                pendingAppControlConfirmation = io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation(
                    id = "ac1",
                    category = io.github.mistyrinka.miria.core.model.AppControlRiskCategory.SEND_MESSAGE,
                    packageName = "jp.naver.line.android",
                    targetDescription = "傳送訊息「我大概 15 分鐘後到」給 Alex",
                    toolName = "tap",
                    argumentsJson = "{\"element_id\":2}"
                ),
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我在 LINE 傳訊息給 Alex 說我 15 分鐘後到"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "我已輸入訊息內容，在實際送出前請先確認。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen87_mcp_servers_light_zh_tw() {
        zhTw()
        try {
            val sampleServers = listOf(
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s1",
                    name = "GitHub",
                    url = "https://mcp.github.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.BEARER,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("list_issues", "查詢儲存庫 Issue 清單", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("create_issue", "建立新的 Issue", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = false), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("delete_branch", "刪除遠端分支", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(destructiveHint = true), enabled = false)
                    )
                ),
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s2",
                    name = "Notion",
                    url = "https://mcp.notion.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.OAUTH_PKCE,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("search_pages", "搜尋工作區筆記", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true)
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                        servers = sampleServers,
                        onAddServer = { _, _ -> }, onImportJson = {}, onDeleteServer = {},
                        onToggleServer = { _, _ -> }, onTogglePolicy = { _, _ -> },
                        onToggleTool = { _, _, _ -> }, onTestConnection = {}, onStartOAuth = {}, onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen88_mcp_servers_dark_zh_tw() {
        zhTw()
        try {
            val sampleServers = listOf(
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s1",
                    name = "GitHub",
                    url = "https://mcp.github.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.BEARER,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("list_issues", "查詢儲存庫 Issue 清單", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("create_issue", "建立新的 Issue", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = false), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("delete_branch", "刪除遠端分支", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(destructiveHint = true), enabled = false)
                    )
                ),
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s2",
                    name = "Notion",
                    url = "https://mcp.notion.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.OAUTH_PKCE,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("search_pages", "搜尋工作區筆記", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true)
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                        servers = sampleServers,
                        onAddServer = { _, _ -> }, onImportJson = {}, onDeleteServer = {},
                        onToggleServer = { _, _ -> }, onTogglePolicy = { _, _ -> },
                        onToggleTool = { _, _, _ -> }, onTestConnection = {}, onStartOAuth = {}, onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen89_mcp_add_server_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                        servers = emptyList(),
                        initialShowAddForm = true,
                        onAddServer = { _, _ -> }, onImportJson = {}, onDeleteServer = {},
                        onToggleServer = { _, _ -> }, onTogglePolicy = { _, _ -> },
                        onToggleTool = { _, _, _ -> }, onTestConnection = {}, onStartOAuth = {}, onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen90_mcp_add_server_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                        servers = emptyList(),
                        initialShowAddForm = true,
                        onAddServer = { _, _ -> }, onImportJson = {}, onDeleteServer = {},
                        onToggleServer = { _, _ -> }, onTogglePolicy = { _, _ -> },
                        onToggleTool = { _, _, _ -> }, onTestConnection = {}, onStartOAuth = {}, onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen91_mcp_tools_toggles_light_zh_tw() {
        zhTw()
        try {
            val sampleServers = listOf(
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s1",
                    name = "GitHub",
                    url = "https://mcp.github.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.BEARER,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("list_issues", "查詢儲存庫 Issue 清單", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("create_issue", "建立新的 Issue", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = false), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("delete_branch", "刪除遠端分支", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(destructiveHint = true), enabled = false)
                    )
                ),
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s2",
                    name = "Notion",
                    url = "https://mcp.notion.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.OAUTH_PKCE,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("search_pages", "搜尋工作區筆記", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true)
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                        servers = sampleServers,
                        initialExpandedServerId = "s1",
                        onAddServer = { _, _ -> }, onImportJson = {}, onDeleteServer = {},
                        onToggleServer = { _, _ -> }, onTogglePolicy = { _, _ -> },
                        onToggleTool = { _, _, _ -> }, onTestConnection = {}, onStartOAuth = {}, onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen92_mcp_tools_toggles_dark_zh_tw() {
        zhTw()
        try {
            val sampleServers = listOf(
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s1",
                    name = "GitHub",
                    url = "https://mcp.github.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.BEARER,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("list_issues", "查詢儲存庫 Issue 清單", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("create_issue", "建立新的 Issue", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = false), enabled = true),
                        io.github.mistyrinka.miria.core.model.McpToolInfo("delete_branch", "刪除遠端分支", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(destructiveHint = true), enabled = false)
                    )
                ),
                io.github.mistyrinka.miria.core.model.McpServerConfig(
                    id = "s2",
                    name = "Notion",
                    url = "https://mcp.notion.example/mcp",
                    authType = io.github.mistyrinka.miria.core.model.McpAuthType.OAUTH_PKCE,
                    discoveredTools = listOf(
                        io.github.mistyrinka.miria.core.model.McpToolInfo("search_pages", "搜尋工作區筆記", annotations = io.github.mistyrinka.miria.core.model.McpToolAnnotations(readOnlyHint = true), enabled = true)
                    )
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.McpSettingsScreen(
                        servers = sampleServers,
                        initialExpandedServerId = "s1",
                        onAddServer = { _, _ -> }, onImportJson = {}, onDeleteServer = {},
                        onToggleServer = { _, _ -> }, onTogglePolicy = { _, _ -> },
                        onToggleTool = { _, _, _ -> }, onTestConnection = {}, onStartOAuth = {}, onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen93_mcp_tool_chip_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                mcpToolChips = listOf(
                    io.github.mistyrinka.miria.core.model.ChatToolChip(
                        id = "c1",
                        serverName = "GitHub",
                        toolName = "list_issues",
                        argumentsJson = "{\"repo\":\"Misty-Rinka/Miria\",\"state\":\"open\"}",
                        resultPreview = "共 2 筆開放中的 Issue：#18 支援 MCP Client、#19 效能優化"
                    )
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我查 Miria 還有哪些開放中的 Issue"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "目前共有 2 筆開放中的 Issue：#18 支援 MCP Client 與 #19 效能優化。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        expandMcpChipsByDefault = true,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen94_mcp_tool_chip_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                mcpToolChips = listOf(
                    io.github.mistyrinka.miria.core.model.ChatToolChip(
                        id = "c1",
                        serverName = "GitHub",
                        toolName = "list_issues",
                        argumentsJson = "{\"repo\":\"Misty-Rinka/Miria\",\"state\":\"open\"}",
                        resultPreview = "共 2 筆開放中的 Issue：#18 支援 MCP Client、#19 效能優化"
                    )
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我查 Miria 還有哪些開放中的 Issue"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "目前共有 2 筆開放中的 Issue：#18 支援 MCP Client 與 #19 效能優化。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        expandMcpChipsByDefault = true,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen95_mcp_confirm_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                pendingMcpConfirmation = io.github.mistyrinka.miria.core.model.PendingMcpConfirmation(
                    id = "mc1",
                    serverId = "s1",
                    serverName = "GitHub",
                    toolName = "delete_branch",
                    namespacedName = "mcp__github__delete_branch",
                    argumentsJson = "{\"repo\":\"Misty-Rinka/Miria\",\"branch\":\"old-experiment\"}",
                    isDestructive = true
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我刪掉 old-experiment 分支"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "此操作屬於破壞性動作，在呼叫 GitHub MCP 工具前請先確認。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen96_mcp_confirm_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                pendingMcpConfirmation = io.github.mistyrinka.miria.core.model.PendingMcpConfirmation(
                    id = "mc1",
                    serverId = "s1",
                    serverName = "GitHub",
                    toolName = "delete_branch",
                    namespacedName = "mcp__github__delete_branch",
                    argumentsJson = "{\"repo\":\"Misty-Rinka/Miria\",\"branch\":\"old-experiment\"}",
                    isDestructive = true
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "幫我刪掉 old-experiment 分支"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "此操作屬於破壞性動作，在呼叫 GitHub MCP 工具前請先確認。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    // ---- v0.9.0 Voice (composer recording, voice conversation mode, voice settings; light+dark zh-TW) ----

    @Test
    fun screen97_voice_composer_recording_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState(
                    isRecording = true,
                    amplitude = 0.68f,
                    partialTranscript = "幫我查一下明天台北的天氣，順便整理待辦"
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "早安！想說點什麼都可以直接按住麥克風告訴我。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen98_voice_composer_recording_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                voiceRecorder = io.github.mistyrinka.miria.core.model.VoiceRecorderUiState(
                    isRecording = true,
                    amplitude = 0.74f,
                    partialTranscript = "幫我查一下明天台北的天氣，順便整理待辦"
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "早安！想說點什麼都可以直接按住麥克風告訴我。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen99_voice_mode_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2)
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.VoiceModeScreen(
                        state = sampleState,
                        phase = io.github.mistyrinka.miria.core.model.VoiceConversationPhase.SPEAKING,
                        amplitude = 0.65f,
                        liveTranscript = "明天台北多雲時晴，氣溫 17 到 22 度，需要幫你設出門提醒嗎？",
                        onBargeIn = {},
                        onEnd = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen100_voice_mode_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2)
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.VoiceModeScreen(
                        state = sampleState,
                        phase = io.github.mistyrinka.miria.core.model.VoiceConversationPhase.SPEAKING,
                        amplitude = 0.65f,
                        liveTranscript = "明天台北多雲時晴，氣溫 17 到 22 度，需要幫你設出門提醒嗎？",
                        onBargeIn = {},
                        onEnd = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen101_voice_settings_light_zh_tw() {
        zhTw()
        try {
            val settings = io.github.mistyrinka.miria.core.model.VoiceSettings(
                autoReadReplies = true,
                onDeviceOnlyPrivacy = false,
                sttEngine = io.github.mistyrinka.miria.core.model.VoiceSttEngine.ON_DEVICE,
                ttsEngine = io.github.mistyrinka.miria.core.model.VoiceTtsEngine.ANDROID_TTS,
                languageTag = "zh-TW",
                speechRate = 1.0f,
                cloudTtsVoice = "nova"
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.VoiceSettingsScreen(
                        settings = settings,
                        onUpdateSettings = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen102_voice_settings_dark_zh_tw() {
        zhTw()
        try {
            val settings = io.github.mistyrinka.miria.core.model.VoiceSettings(
                autoReadReplies = true,
                onDeviceOnlyPrivacy = false,
                sttEngine = io.github.mistyrinka.miria.core.model.VoiceSttEngine.ON_DEVICE,
                ttsEngine = io.github.mistyrinka.miria.core.model.VoiceTtsEngine.ANDROID_TTS,
                languageTag = "zh-TW",
                speechRate = 1.0f,
                cloudTtsVoice = "nova"
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.VoiceSettingsScreen(
                        settings = settings,
                        onUpdateSettings = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    // ---- v0.10.0 Memory Upgrade (memory list, detail/edit, chat chip; light+dark zh-TW) ----

    private fun sampleMemoriesV010(): List<io.github.mistyrinka.miria.core.model.MemoryEntry> = listOf(
        io.github.mistyrinka.miria.core.model.MemoryEntry(
            id = "m1",
            content = "偏好繁體中文與簡潔有條理的回覆風格，喜歡高山烏龍茶。",
            kind = io.github.mistyrinka.miria.core.model.MemoryKind.PREFERENCE,
            importance = 9,
            pinned = true,
            createdAtMs = 1_767_200_000_000L,
            lastUsedAtMs = 1_767_280_000_000L,
            sourceConversationId = "conv_1"
        ),
        io.github.mistyrinka.miria.core.model.MemoryEntry(
            id = "m2",
            content = "妹妹小安的生日在 5 月 12 日，喜歡抹茶蛋糕。",
            kind = io.github.mistyrinka.miria.core.model.MemoryKind.PEOPLE,
            importance = 8,
            pinned = false,
            createdAtMs = 1_767_210_000_000L,
            sourceConversationId = "conv_2"
        ),
        io.github.mistyrinka.miria.core.model.MemoryEntry(
            id = "m3",
            content = "1 月中旬規劃前往濟州島看海並尋找海景民宿。",
            kind = io.github.mistyrinka.miria.core.model.MemoryKind.EVENT,
            importance = 7,
            pinned = false,
            createdAtMs = 1_767_220_000_000L,
            sourceConversationId = "conv_3"
        )
    )

    @Test
    fun screen103_memory_list_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.MemorySettingsScreen(
                        memories = sampleMemoriesV010(),
                        storageMode = io.github.mistyrinka.miria.core.model.MemoryStorageMode.ON_DEVICE,
                        autoExtractEnabled = true,
                        onSelectStorageMode = {},
                        onToggleAutoExtract = {},
                        onAddManualMemory = {},
                        onDeleteMemory = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen104_memory_list_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.MemorySettingsScreen(
                        memories = sampleMemoriesV010(),
                        storageMode = io.github.mistyrinka.miria.core.model.MemoryStorageMode.ON_DEVICE,
                        autoExtractEnabled = true,
                        onSelectStorageMode = {},
                        onToggleAutoExtract = {},
                        onAddManualMemory = {},
                        onDeleteMemory = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen105_memory_detail_edit_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.MemoryDetailEditView(
                        entry = sampleMemoriesV010().first(),
                        onSave = {},
                        onDelete = {},
                        onOpenSourceConversation = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen106_memory_detail_edit_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.MemoryDetailEditView(
                        entry = sampleMemoriesV010().first(),
                        onSave = {},
                        onDelete = {},
                        onOpenSourceConversation = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen107_chat_remembered_chip_light_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                recentRememberedFact = io.github.mistyrinka.miria.core.model.RememberedFactNotice(
                    memoryId = "m1",
                    content = "喜歡高山烏龍茶，不太喝美式咖啡",
                    kind = io.github.mistyrinka.miria.core.model.MemoryKind.PREFERENCE
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "我平常比較喜歡喝高山烏龍茶，不太喝美式咖啡"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "好，我記下來了！之後推薦飲品或找咖啡廳時會優先留意好喝的茶飲。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen108_chat_remembered_chip_dark_zh_tw() {
        zhTw()
        try {
            val sampleState = MiriaUiState(
                demoModeEnabled = false,
                glanceDateOverride = java.time.LocalDate.of(2027, 1, 2),
                recentRememberedFact = io.github.mistyrinka.miria.core.model.RememberedFactNotice(
                    memoryId = "m1",
                    content = "喜歡高山烏龍茶，不太喝美式咖啡",
                    kind = io.github.mistyrinka.miria.core.model.MemoryKind.PREFERENCE
                ),
                messages = listOf(
                    io.github.mistyrinka.miria.model.ChatMessage("u1", isUser = true, text = "我平常比較喜歡喝高山烏龍茶，不太喝美式咖啡"),
                    io.github.mistyrinka.miria.model.ChatMessage("a1", isUser = false, text = "好，我記下來了！之後推薦飲品或找咖啡廳時會優先留意好喝的茶飲。")
                )
            )
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    ChatScreen(
                        state = sampleState,
                        onInputChange = {}, onSend = {}, onAttachClick = {}, onAvatarClick = {},
                        onStatusClick = {}, onBrowserExpand = {}, onBrowserCollapse = {}, onBrowserClose = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    // ---- v0.11.0 Character Store (store list, detail, creator; light+dark zh-TW) ----

    private fun sampleCatalogV011(): List<io.github.mistyrinka.miria.core.model.CharacterIndexEntry> = listOf(
        io.github.mistyrinka.miria.core.model.CharacterIndexEntry(
            id = "miria",
            name = mapOf("en" to "Miria", "zh-TW" to "Miria"),
            author = "Misty-Rinka",
            license = "GPL-3.0",
            version = "1.0.0",
            description = mapOf("zh-TW" to "Miria 預設角色 — 溫和、細心、條理分明的個人 AI 夥伴。"),
            tags = listOf("default", "calm", "assistant"),
            isDefault = true
        ),
        io.github.mistyrinka.miria.core.model.CharacterIndexEntry(
            id = "example-kumo",
            name = mapOf("en" to "Kumo (Example)", "zh-TW" to "小雲 Kumo（範例模板）"),
            author = "Misty-Rinka",
            license = "CC0-1.0",
            version = "1.0.0",
            description = mapOf("zh-TW" to "開放 CC0 授權的範例角色模板，示範如何透過 PR 投稿角色包。"),
            tags = listOf("example", "template", "cozy"),
            isExample = true
        )
    )

    @Test
    fun screen109_character_store_list_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterStoreScreen(
                        catalog = sampleCatalogV011(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen110_character_store_list_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterStoreScreen(
                        catalog = sampleCatalogV011(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen111_character_store_detail_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterDetailView(
                        entry = sampleCatalogV011()[1],
                        installed = null,
                        isActive = false,
                        onInstallOrUpdate = {},
                        onApply = {},
                        onUninstall = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen112_character_store_detail_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterDetailView(
                        entry = sampleCatalogV011()[1],
                        installed = null,
                        isActive = false,
                        onInstallOrUpdate = {},
                        onApply = {},
                        onUninstall = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen113_character_creator_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterCreatorView(
                        onCreateAndExport = {},
                        onOpenSubmitPrGuide = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen114_character_creator_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterCreatorView(
                        onCreateAndExport = {},
                        onOpenSubmitPrGuide = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    private fun sampleTokenSaverProviders(): List<io.github.mistyrinka.miria.core.model.ProviderConfig> = listOf(
        io.github.mistyrinka.miria.core.model.ProviderConfig(
            id = "p-openai",
            displayName = "OpenAI",
            type = io.github.mistyrinka.miria.core.model.ProviderType.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com/v1",
            modelName = "gpt-4o",
            enabledModels = listOf("gpt-4o", "gpt-4o-mini")
        ),
        io.github.mistyrinka.miria.core.model.ProviderConfig(
            id = "p-gemini",
            displayName = "Gemini",
            type = io.github.mistyrinka.miria.core.model.ProviderType.GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            modelName = "gemini-2.5-flash",
            enabledModels = listOf("gemini-2.5-flash")
        )
    )

    private fun sampleTokenSaverUsageSummary(): io.github.mistyrinka.miria.core.model.UsageSummary {
        val now = 1_760_000_000_000L
        return io.github.mistyrinka.miria.core.model.UsageAggregator.summarize(
            records = listOf(
                io.github.mistyrinka.miria.core.model.UsageRecord(
                    id = "r1", timestampMs = now + 1000L, providerId = "p-openai", providerName = "OpenAI",
                    model = "gpt-4o", promptTokens = 1240, completionTokens = 380, totalTokens = 1620,
                    estimated = false, savedTokens = 6840, requestKind = io.github.mistyrinka.miria.core.model.USAGE_KIND_CHAT
                ),
                io.github.mistyrinka.miria.core.model.UsageRecord(
                    id = "r2", timestampMs = now + 2000L, providerId = "p-openai", providerName = "OpenAI",
                    model = "gpt-4o-mini", promptTokens = 310, completionTokens = 110, totalTokens = 420,
                    estimated = false, savedTokens = 0, requestKind = io.github.mistyrinka.miria.core.model.USAGE_KIND_SUMMARIZATION
                ),
                io.github.mistyrinka.miria.core.model.UsageRecord(
                    id = "r3", timestampMs = now - io.github.mistyrinka.miria.core.model.UsageAggregator.DAY_MS,
                    providerId = "p-gemini", providerName = "Gemini", model = "gemini-2.5-flash",
                    promptTokens = 980, completionTokens = 290, totalTokens = 1270,
                    estimated = false, savedTokens = 5420, requestKind = io.github.mistyrinka.miria.core.model.USAGE_KIND_CHAT
                )
            ),
            startOfTodayMs = now
        )
    }

    @Test
    fun screen115_token_saver_settings_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.ModelsSettingsScreen(
                        providers = sampleTokenSaverProviders(),
                        defaultProviderId = "p-openai",
                        demoModeEnabled = false,
                        hasSavedKey = { true },
                        onSaveProvider = { _, _, _ -> },
                        onDeleteProvider = {},
                        onSelectDefault = {},
                        onToggleDemoMode = {},
                        onTestConnection = { _, _ -> io.github.mistyrinka.miria.core.model.ConnectionTestResult(true, "OK") },
                        onRerunOnboarding = {},
                        onBack = {},
                        tokenSaverEnabled = true,
                        tokenSaverRecentTurns = 6,
                        tokenSaverSummaryProviderId = "p-openai",
                        tokenSaverSummaryModel = "gpt-4o-mini",
                        onToggleTokenSaver = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen116_token_saver_settings_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.ModelsSettingsScreen(
                        providers = sampleTokenSaverProviders(),
                        defaultProviderId = "p-openai",
                        demoModeEnabled = false,
                        hasSavedKey = { true },
                        onSaveProvider = { _, _, _ -> },
                        onDeleteProvider = {},
                        onSelectDefault = {},
                        onToggleDemoMode = {},
                        onTestConnection = { _, _ -> io.github.mistyrinka.miria.core.model.ConnectionTestResult(true, "OK") },
                        onRerunOnboarding = {},
                        onBack = {},
                        tokenSaverEnabled = true,
                        tokenSaverRecentTurns = 6,
                        tokenSaverSummaryProviderId = "p-openai",
                        tokenSaverSummaryModel = "gpt-4o-mini",
                        onToggleTokenSaver = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen117_token_saver_plus_sheet_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    AttachmentSheet(
                        providers = sampleTokenSaverProviders(),
                        activeProviderId = "p-openai",
                        onSwitchModel = { _, _ -> },
                        onManageModels = {},
                        onDismiss = {},
                        onSelectAttachment = {},
                        onStartCallDemo = {},
                        tokenSaverEnabled = true,
                        tokenSaverRecentTurns = 6,
                        onToggleTokenSaver = {},
                        onViewSummary = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen118_token_saver_plus_sheet_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    AttachmentSheet(
                        providers = sampleTokenSaverProviders(),
                        activeProviderId = "p-openai",
                        onSwitchModel = { _, _ -> },
                        onManageModels = {},
                        onDismiss = {},
                        onSelectAttachment = {},
                        onStartCallDemo = {},
                        tokenSaverEnabled = true,
                        tokenSaverRecentTurns = 6,
                        onToggleTokenSaver = {},
                        onViewSummary = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen119_conversation_summary_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.ConversationSummaryScreen(
                        summaryText = "事實：正在規劃 1 月東京五天四夜自由行，預算上限新台幣 45,000 元。\n決定：優先選擇新宿或渋谷交通便利的飯店，不使用紅眼班機。\n名稱與數字：旅伴 Ken、出發日 1/18、回程 1/22。\n待確認問題：是否安排河口湖一日遊。\n使用者偏好：喜歡清靜的咖啡店與手沖咖啡，回覆請使用繁體中文且不要加表情符號。",
                        summarizedCount = 14,
                        recentTurns = 6,
                        globalTokenSaverEnabled = true,
                        conversationOverride = null,
                        onSetConversationOverride = {},
                        onSaveSummary = {},
                        onClearSummary = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen120_conversation_summary_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.ConversationSummaryScreen(
                        summaryText = "事實：正在規劃 1 月東京五天四夜自由行，預算上限新台幣 45,000 元。\n決定：優先選擇新宿或渋谷交通便利的飯店，不使用紅眼班機。\n名稱與數字：旅伴 Ken、出發日 1/18、回程 1/22。\n待確認問題：是否安排河口湖一日遊。\n使用者偏好：喜歡清靜的咖啡店與手沖咖啡，回覆請使用繁體中文且不要加表情符號。",
                        summarizedCount = 14,
                        recentTurns = 6,
                        globalTokenSaverEnabled = true,
                        conversationOverride = null,
                        onSetConversationOverride = {},
                        onSaveSummary = {},
                        onClearSummary = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen121_usage_token_saver_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.UsageSettingsScreen(
                        summary = sampleTokenSaverUsageSummary(),
                        providers = sampleTokenSaverProviders(),
                        onClearHistory = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen122_usage_token_saver_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.UsageSettingsScreen(
                        summary = sampleTokenSaverUsageSummary(),
                        providers = sampleTokenSaverProviders(),
                        onClearHistory = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    private fun sampleCatalogV013(): List<io.github.mistyrinka.miria.core.model.CharacterIndexEntry> = listOf(
        io.github.mistyrinka.miria.core.model.CharacterIndexEntry(
            id = "umi-jelly",
            name = mapOf("en" to "Umi", "zh-TW" to "海月 Umi"),
            author = "Misty-Rinka",
            license = "CC-BY-NC-4.0",
            version = "1.0.0",
            description = mapOf("zh-TW" to "來自深海的原創水母夥伴，語氣如靜謐潮汐般沉穩柔和，陪你慢慢理清思緒。"),
            tags = listOf("ocean", "calm", "original")
        ),
        io.github.mistyrinka.miria.core.model.CharacterIndexEntry(
            id = "fuku-owl",
            name = mapOf("en" to "Fuku", "zh-TW" to "書庫梟 Fuku"),
            author = "Misty-Rinka",
            license = "CC-BY-NC-4.0",
            version = "1.0.0",
            description = mapOf("zh-TW" to "戴著圓框眼鏡的靜謐書庫貓頭鷹，擅長整理筆記、歸納重點與陪你專心閱讀。"),
            tags = listOf("study", "calm", "original")
        ),
        io.github.mistyrinka.miria.core.model.CharacterIndexEntry(
            id = "ren-fox",
            name = mapOf("en" to "Ren", "zh-TW" to "赤狐 Ren"),
            author = "Misty-Rinka",
            license = "CC-BY-NC-4.0",
            version = "1.0.0",
            description = mapOf("zh-TW" to "充滿活力的森林赤狐夥伴，擅長腦力激盪、拆解目標與陪你快速推進待辦事項。"),
            tags = listOf("energetic", "brainstorm", "original")
        )
    )

    @Test
    fun screen123_privacy_consent_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.PrivacyConsentScreen(
                        policyVersion = 1,
                        mode = io.github.mistyrinka.miria.ui.screens.PrivacyPolicyMode.FIRST_LAUNCH
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen124_privacy_consent_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.PrivacyConsentScreen(
                        policyVersion = 1,
                        mode = io.github.mistyrinka.miria.ui.screens.PrivacyPolicyMode.FIRST_LAUNCH
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen125_store_disclaimer_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterStoreDisclaimerView(
                        requiresAcceptance = true
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen126_store_disclaimer_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterStoreDisclaimerView(
                        requiresAcceptance = true
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen127_store_starter_characters_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterStoreScreen(
                        catalog = sampleCatalogV013(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        disclaimerAccepted = true,
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen128_store_starter_characters_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterStoreScreen(
                        catalog = sampleCatalogV013(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        disclaimerAccepted = true,
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen129_character_hub_store_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterHubScreen(
                        selectedPalette = MiriaPalettes.DawnMist,
                        onSelectPalette = {},
                        catalog = sampleCatalogV013(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        disclaimerAccepted = true,
                        initialTab = io.github.mistyrinka.miria.ui.screens.CharacterHubTab.STORE,
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen130_character_hub_store_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterHubScreen(
                        selectedPalette = MiriaPalettes.DawnMist,
                        onSelectPalette = {},
                        catalog = sampleCatalogV013(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        disclaimerAccepted = true,
                        initialTab = io.github.mistyrinka.miria.ui.screens.CharacterHubTab.STORE,
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen131_character_detail_preview_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterHubDetailView(
                        entry = sampleCatalogV013().first(),
                        langTag = "zh-TW",
                        previewBitmap = null,
                        previewLoadFailed = true,
                        isInstalled = false,
                        isActive = false,
                        isInstalling = false,
                        installError = null,
                        onInstall = {},
                        onApply = {},
                        onUninstall = {},
                        onReportIssue = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen132_character_detail_preview_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterHubDetailView(
                        entry = sampleCatalogV013().first(),
                        langTag = "zh-TW",
                        previewBitmap = null,
                        previewLoadFailed = true,
                        isInstalled = false,
                        isActive = false,
                        isInstalling = false,
                        installError = null,
                        onInstall = {},
                        onApply = {},
                        onUninstall = {},
                        onReportIssue = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen133_character_github_upload_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.CharacterHubScreen(
                        selectedPalette = MiriaPalettes.DawnMist,
                        onSelectPalette = {},
                        catalog = sampleCatalogV013(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        disclaimerAccepted = true,
                        githubState = io.github.mistyrinka.miria.ui.screens.GitHubUploadUiState(
                            clientIdConfigured = true,
                            boundAccount = io.github.mistyrinka.miria.data.GitHubAccount(login = "Misty-Rinka")
                        ),
                        initialTab = io.github.mistyrinka.miria.ui.screens.CharacterHubTab.UPLOAD,
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen134_character_github_upload_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.CharacterHubScreen(
                        selectedPalette = MiriaPalettes.DawnMist,
                        onSelectPalette = {},
                        catalog = sampleCatalogV013(),
                        installed = listOf(io.github.mistyrinka.miria.core.model.defaultMiriaInstalled()),
                        activeCharacterId = "miria",
                        disclaimerAccepted = true,
                        githubState = io.github.mistyrinka.miria.ui.screens.GitHubUploadUiState(
                            clientIdConfigured = true,
                            boundAccount = io.github.mistyrinka.miria.data.GitHubAccount(login = "Misty-Rinka")
                        ),
                        initialTab = io.github.mistyrinka.miria.ui.screens.CharacterHubTab.UPLOAD,
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen135_eta_settings_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.SettingsScreen(
                        onSelect = {},
                        onBack = {},
                        crashLogCount = 1
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen136_eta_settings_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.SettingsScreen(
                        onSelect = {},
                        onBack = {},
                        crashLogCount = 1
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen137_diagnostics_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.DiagnosticsScreen(
                        logs = listOf(
                            io.github.mistyrinka.miria.data.CrashLogEntry(
                                fileName = "crash_20270102_210000.txt",
                                timestampMs = 1_798_900_000_000L,
                                summary = "java.lang.IllegalStateException: Sample local trace",
                                content = "Miria Local Crash Report\nAndroid API: 37\nThread: main\nException: Sample local trace"
                            )
                        ),
                        onClearAll = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen138_diagnostics_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.DiagnosticsScreen(
                        logs = listOf(
                            io.github.mistyrinka.miria.data.CrashLogEntry(
                                fileName = "crash_20270102_210000.txt",
                                timestampMs = 1_798_900_000_000L,
                                summary = "java.lang.IllegalStateException: Sample local trace",
                                content = "Miria Local Crash Report\nAndroid API: 37\nThread: main\nException: Sample local trace"
                            )
                        ),
                        onClearAll = {},
                        onBack = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen139_proactive_fcm_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.ProactiveSettingsScreen(
                        settings = io.github.mistyrinka.miria.core.model.ProactiveSettings(
                            enabled = true,
                            fcmCloudWakeupEnabled = true,
                            morningBriefEnabled = true,
                            eveningRecapEnabled = true
                        ),
                        logs = emptyList(),
                        notificationsGranted = true,
                        onSettingsChange = {},
                        onGrantNotificationPermission = {},
                        onRestoreTypeFrequency = {},
                        onSendTestPush = {},
                        onBack = {},
                        fcmStatusOverride = io.github.mistyrinka.miria.data.FcmPushStatus.READY
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen140_proactive_fcm_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.ProactiveSettingsScreen(
                        settings = io.github.mistyrinka.miria.core.model.ProactiveSettings(
                            enabled = true,
                            fcmCloudWakeupEnabled = true,
                            morningBriefEnabled = true,
                            eveningRecapEnabled = true
                        ),
                        logs = emptyList(),
                        notificationsGranted = true,
                        onSettingsChange = {},
                        onGrantNotificationPermission = {},
                        onRestoreTypeFrequency = {},
                        onSendTestPush = {},
                        onBack = {},
                        fcmStatusOverride = io.github.mistyrinka.miria.data.FcmPushStatus.GMS_UNAVAILABLE
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen141_privacy_consent_v2_light_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = false) {
                    io.github.mistyrinka.miria.ui.screens.PrivacyConsentScreen(
                        policyVersion = io.github.mistyrinka.miria.data.ConsentGate.CURRENT_PRIVACY_POLICY_VERSION,
                        onAgree = {},
                        onCloseApp = {},
                        onOpenHostedPolicy = {}
                    )
                }
            }
        } finally { resetLocale() }
    }

    @Test
    fun screen142_privacy_consent_v2_dark_zh_tw() {
        zhTw()
        try {
            paparazzi.snapshot {
                MiriaTheme(palette = MiriaPalettes.DawnMist, darkTheme = true) {
                    io.github.mistyrinka.miria.ui.screens.PrivacyConsentScreen(
                        policyVersion = io.github.mistyrinka.miria.data.ConsentGate.CURRENT_PRIVACY_POLICY_VERSION,
                        onAgree = {},
                        onCloseApp = {},
                        onOpenHostedPolicy = {}
                    )
                }
            }
        } finally { resetLocale() }
    }
}
