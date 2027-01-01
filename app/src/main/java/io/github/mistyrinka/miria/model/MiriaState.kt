package io.github.mistyrinka.miria.model

import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.ui.components.GlanceItem
import io.github.mistyrinka.miria.ui.components.demoGlanceItems
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes

enum class MiriaScreen {
    Chat,
    Focused,
    Call,
    CharacterPicker,
    SummarySettings,
    Credits,
    Display,
    FontSettings,
    AboutLicenses,
    Privacy,
    Language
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
    val browserMode: BrowserMode = BrowserMode.None,
    val isBrowserWorking: Boolean = false,
    val isDrawerOpen: Boolean = false,
    val isQuestionSheetOpen: Boolean = false,
    val isAttachmentSheetOpen: Boolean = false,
    val isSignOutDialogOpen: Boolean = false,
    val showExitHintPill: Boolean = false,
    val palette: MiriaCharacterPalette = MiriaPalettes.DawnMist,
    val fontWeightSetting: MiriaFontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
    val languageOption: MiriaLanguageOption = MiriaLanguageOption.FOLLOW_SYSTEM,
    val summarySettings: SummarySettings = SummarySettings(),
    val glanceItems: List<GlanceItem> = demoGlanceItems(),
    val blurMaterialEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val onDeviceVoiceEnabled: Boolean = true,
    val memoryEnabled: Boolean = true,
    val contextChipLabel: String? = null,
    val messages: List<ChatMessage> = defaultIdleMessages(),
    val inputText: String = "",
    val focusedPreviousLine: String = "Ten minutes before, please.",
    val focusedReplyLine: String = "I’ll remind you at 5:32."
)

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
