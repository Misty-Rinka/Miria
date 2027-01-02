package io.github.mistyrinka.miria.model

import io.github.mistyrinka.miria.core.model.CalendarEvent
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.PendingCalendarEvent
import io.github.mistyrinka.miria.core.model.PendingTodoSuggestion
import io.github.mistyrinka.miria.core.model.BrowserActivityEntry
import io.github.mistyrinka.miria.core.model.ChatToolChip
import io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation
import io.github.mistyrinka.miria.core.model.PendingMcpConfirmation
import io.github.mistyrinka.miria.core.model.VoiceConversationPhase
import io.github.mistyrinka.miria.core.model.RememberedFactNotice
import io.github.mistyrinka.miria.core.model.VoiceRecorderUiState
import io.github.mistyrinka.miria.core.model.PendingBrowserConfirmation
import io.github.mistyrinka.miria.core.model.TodoItem
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.ui.components.GlanceItem
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes

enum class MiriaScreen {
    Onboarding,
    Chat,
    Focused,
    Call,
    CharacterPicker,
    SummarySettings,
    ModelsSettings,
    MemorySettings,
    Usage,
    Display,
    FontSettings,
    AboutLicenses,
    Privacy,
    Permissions,
    History,
    Language,
    Advanced,
    Settings,
    ProactiveSettings,
    Todos,
    NotificationSettings,
    BrowserSettings,
    AppControlSettings,
    AppControlDisclosure,
    McpSettings,
    VoiceSettings,
    VoiceMode,
    CharacterStore,
    ConversationSummary,
    PrivacyConsent,
    PrivacyPolicy
}

enum class BrowserMode {
    None,
    Collapsed,
    Expanded
}

enum class SummaryContent {
    PRIORITIES,
    MY_DAY,
    TASKS,
    OFF
}

enum class SummaryLayout {
    BIG_DATE,
    BIG_TEXT,
    DATE_PILL,
    CARD
}

enum class SummaryTextColor {
    AUTO,
    WHITE
}

enum class SummaryTextSize {
    SMALL,
    REGULAR
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val hasAppearGlow: Boolean = false,
    val isStreaming: Boolean = false,
    val toolSummary: String? = null,
    val isCallee: Boolean = false,
    val speakerLabel: String? = null,
    val blurredTail: String? = null
)

data class SummarySettings(
    val content: SummaryContent = SummaryContent.PRIORITIES,
    val layout: SummaryLayout = SummaryLayout.DATE_PILL,
    val textColor: SummaryTextColor = SummaryTextColor.AUTO,
    val textSize: SummaryTextSize = SummaryTextSize.REGULAR
)

data class MiriaUiState(
    val screen: MiriaScreen = MiriaScreen.Chat,
    val conversationId: String? = null,
    val browserMode: BrowserMode = BrowserMode.None,
    val isBrowserWorking: Boolean = false,
    val browserUrl: String? = null,
    val browserPageTitle: String? = null,
    val browserStatusLine: String? = null,
    val browserManualTakeover: Boolean = false,
    val browserActivityLog: List<BrowserActivityEntry> = emptyList(),
    val pendingBrowserConfirmation: PendingBrowserConfirmation? = null,
    val appControlStatusLine: String? = null,
    val pendingAppControlConfirmation: PendingAppControlConfirmation? = null,
    val mcpToolChips: List<ChatToolChip> = emptyList(),
    val pendingMcpConfirmation: PendingMcpConfirmation? = null,
    val voiceRecorder: VoiceRecorderUiState = VoiceRecorderUiState(),
    val voicePhase: VoiceConversationPhase = VoiceConversationPhase.IDLE,
    val voiceAmplitude: Float = 0f,
    val recentRememberedFact: RememberedFactNotice? = null,
    val editingMemoryId: String? = null,
    val isStreaming: Boolean = false,
    val activeToolStatus: String? = null,
    val chatError: String? = null,
    val isDrawerOpen: Boolean = false,
    val isQuestionSheetOpen: Boolean = false,
    val isAttachmentSheetOpen: Boolean = false,
    val isSignOutDialogOpen: Boolean = false,
    val showExitHintPill: Boolean = false,
    val palette: MiriaCharacterPalette = MiriaPalettes.DawnMist,
    val fontWeightSetting: MiriaFontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
    val languageOption: MiriaLanguageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
    val summarySettings: SummarySettings = SummarySettings(),
    val glanceItems: List<GlanceItem> = emptyList(),
    val glanceDateOverride: java.time.LocalDate? = null,
    val providers: List<ProviderConfig> = emptyList(),
    val defaultProviderId: String? = null,
    val demoModeEnabled: Boolean = true,
    val memoryStorageMode: MemoryStorageMode = MemoryStorageMode.ON_DEVICE,
    val autoMemoryExtraction: Boolean = true,
    val memories: List<MemoryEntry> = emptyList(),
    val upcomingEvents: List<CalendarEvent> = emptyList(),
    val openTodos: List<TodoItem> = emptyList(),
    val pendingCalendarEvent: PendingCalendarEvent? = null,
    val pendingTodoSuggestion: PendingTodoSuggestion? = null,
    val onboardingCompleted: Boolean = true,
    val blurMaterialEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val onDeviceVoiceEnabled: Boolean = true,
    val memoryEnabled: Boolean = true,
    val contextChipLabel: String? = null,
    val messages: List<ChatMessage> = defaultIdleMessages(),
    val inputText: String = "",
    val focusedPreviousLine: String = "Ten minutes before, please.",
    val focusedReplyLine: String = "I’ll remind you at 5:32.",
    val tokenSaverEnabled: Boolean = false,
    val tokenSaverActiveForConversation: Boolean = false,
    val tokenSaverRecentTurns: Int = 6
) {
    val activeProvider: ProviderConfig?
        get() = providers.firstOrNull { it.id == defaultProviderId } ?: providers.firstOrNull()
}

fun shouldTriggerBrowserDemo(prompt: String): Boolean {
    val lower = prompt.lowercase()
    return listOf("hotel", "stay", "jeju", "sea", "民宿", "飯店", "酒店", "濟州", "济州", "海景")
        .any { lower.contains(it) }
}

fun defaultIdleMessages(): List<ChatMessage> = listOf(
    ChatMessage(id = "u1", isUser = true, text = "What can I change?"),
    ChatMessage(id = "a1", isUser = false, text = "Let’s take a look.")
)

fun browserCollapsedMessages(): List<ChatMessage> = listOf(
    ChatMessage(id = "bc1", isUser = true, text = "Which is the cheapest?"),
    ChatMessage(id = "bc2", isUser = false, text = "Sea House. It’s $128 a night.")
)

fun browserWorkingMessages(): List<ChatMessage> = listOf(
    ChatMessage(id = "bw1", isUser = true, text = "幫我找濟州島的海景民宿"),
    ChatMessage(id = "bw2", isUser = false, text = "Checking Jeju Stay listings for you...", hasAppearGlow = true)
)

fun browserExpandedMessages(): List<ChatMessage> = listOf(
    ChatMessage(id = "be1", isUser = true, text = "Find a place by the sea."),
    ChatMessage(
        id = "be2",
        isUser = false,
        text = "I’ve narrowed it down to three.",
        hasAppearGlow = true
    )
)

fun defaultCallMessages(): List<ChatMessage> = listOf(
    ChatMessage(id = "c1", isUser = true, text = "I hate making phone calls."),
    ChatMessage(id = "c2", isUser = false, text = "I can make this one for you."),
    ChatMessage(id = "c3", isUser = true, text = "Could you call Olive & Fig for me?"),
    ChatMessage(
        id = "c4",
        isUser = true,
        text = "Olive & Fig, hello!",
        isCallee = true,
        speakerLabel = "Olive & Fig"
    ),
    ChatMessage(
        id = "c5",
        isUser = false,
        text = "Hi! A table for",
        blurredTail = "two tonight?"
    )
)
