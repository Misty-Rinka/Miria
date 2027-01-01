package io.github.mistyrinka.miria.model

import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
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
    val content: String = "Priorities",
    val layout: String = "Big text",
    val textColor: String = "Auto",
    val textSize: String = "Regular"
)

data class MiriaUiState(
    val screen: MiriaScreen = MiriaScreen.Chat,
    val browserMode: BrowserMode = BrowserMode.None,
    val isBrowserWorking: Boolean = false,
    val isDrawerOpen: Boolean = false,
    val isQuestionSheetOpen: Boolean = false,
    val isAttachmentSheetOpen: Boolean = false,
    val isSignOutDialogOpen: Boolean = false,
    val palette: MiriaCharacterPalette = MiriaPalettes.DawnMist,
    val fontWeightSetting: MiriaFontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
    val summarySettings: SummarySettings = SummarySettings(),
    val selectedLanguage: String = "English",
    val blurMaterialEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val onDeviceVoiceEnabled: Boolean = true,
    val memoryEnabled: Boolean = true,
    val statusDate: String = "12.31",
    val statusDay: String = "Thu",
    val statusEventPrefix: String = "Boarding",
    val statusEventBold: String = "2 PM",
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
