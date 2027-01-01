package io.github.mistyrinka.miria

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.mistyrinka.miria.data.MiriaFontPreferences
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.model.MiriaScreen
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.model.browserCollapsedMessages
import io.github.mistyrinka.miria.model.browserExpandedMessages
import io.github.mistyrinka.miria.model.defaultCallMessages
import io.github.mistyrinka.miria.model.defaultIdleMessages
import io.github.mistyrinka.miria.model.shouldTriggerBrowserDemo
import io.github.mistyrinka.miria.ui.screens.AboutLicensesScreen
import io.github.mistyrinka.miria.ui.screens.AttachmentSheet
import io.github.mistyrinka.miria.ui.screens.CallScreen
import io.github.mistyrinka.miria.ui.screens.CharacterPickerScreen
import io.github.mistyrinka.miria.ui.screens.ChatScreen
import io.github.mistyrinka.miria.ui.screens.CreditsScreen
import io.github.mistyrinka.miria.ui.screens.DisplaySettingsScreen
import io.github.mistyrinka.miria.ui.screens.DrawerHost
import io.github.mistyrinka.miria.ui.screens.FocusedCharacterScreen
import io.github.mistyrinka.miria.ui.screens.FontSettingsScreen
import io.github.mistyrinka.miria.ui.screens.LanguageSettingsScreen
import io.github.mistyrinka.miria.ui.screens.PrivacySettingsScreen
import io.github.mistyrinka.miria.ui.screens.QuestionOfDaySheet
import io.github.mistyrinka.miria.ui.screens.SignOutConfirmDialog
import io.github.mistyrinka.miria.ui.screens.SummarySettingsScreen
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.MiriaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MiriaApp(
    initialState: MiriaUiState = MiriaUiState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontPrefs = remember(context) { MiriaFontPreferences(context.applicationContext) }
    var state by remember { mutableStateOf(initialState) }

    // Load persisted MiSans weight setting from DataStore
    LaunchedEffect(fontPrefs) {
        fontPrefs.fontWeightSettingFlow.collect { saved ->
            state = state.copy(fontWeightSetting = saved)
        }
    }

    // Helper to trigger AI browser working demo from user prompt
    fun triggerBrowserTask(userPrompt: String) {
        val nextId = state.messages.size + 1
        state = state.copy(
            inputText = "",
            isAttachmentSheetOpen = false,
            browserMode = BrowserMode.Collapsed,
            isBrowserWorking = true,
            contextChipLabel = "Jeju Stay",
            messages = state.messages + listOf(
                ChatMessage(id = "u$nextId", isUser = true, text = userPrompt),
                ChatMessage(
                    id = "bw$nextId",
                    isUser = false,
                    text = "Checking Jeju Stay listings for you...",
                    hasAppearGlow = true
                )
            )
        )
        scope.launch {
            delay(5500)
            if (state.isBrowserWorking) {
                val resId = state.messages.size + 1
                state = state.copy(
                    isBrowserWorking = false,
                    // Dismiss floating browser when task completes unless user expanded it
                    browserMode = if (state.browserMode == BrowserMode.Expanded) BrowserMode.Expanded else BrowserMode.None,
                    messages = state.messages + ChatMessage(
                        id = "ba$resId",
                        isUser = false,
                        text = "Sea House. It’s $128 a night."
                    )
                )
            }
        }
    }

    // System & predictive back navigation
    val canHandleBack = state.isSignOutDialogOpen ||
        state.isAttachmentSheetOpen ||
        state.isQuestionSheetOpen ||
        state.isDrawerOpen ||
        state.screen != MiriaScreen.Chat

    BackHandler(enabled = canHandleBack) {
        state = when {
            state.isSignOutDialogOpen -> state.copy(isSignOutDialogOpen = false)
            state.isAttachmentSheetOpen -> state.copy(isAttachmentSheetOpen = false)
            state.isQuestionSheetOpen -> state.copy(isQuestionSheetOpen = false)
            state.isDrawerOpen -> state.copy(isDrawerOpen = false)
            state.screen == MiriaScreen.FontSettings || state.screen == MiriaScreen.AboutLicenses ->
                state.copy(screen = MiriaScreen.Display)
            state.screen != MiriaScreen.Chat -> state.copy(screen = MiriaScreen.Chat)
            else -> state
        }
    }

    MiriaTheme(
        palette = state.palette,
        fontWeightSetting = state.fontWeightSetting
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    val duration = when (targetState) {
                        MiriaScreen.Focused -> MiriaMotion.FOCUSED_IN_MS
                        MiriaScreen.SummarySettings -> MiriaMotion.SUMMARY_MS
                        MiriaScreen.CharacterPicker -> MiriaMotion.PICKER_TO_CHAT_MS
                        MiriaScreen.Chat -> MiriaMotion.FOCUSED_OUT_MS
                        else -> MiriaMotion.SUMMARY_MS
                    }
                    fadeIn(tween(duration, easing = MiriaMotion.Easing)) togetherWith
                        fadeOut(tween(duration, easing = MiriaMotion.Easing))
                },
                label = "screenTransition"
            ) { screen ->
                when (screen) {
                    MiriaScreen.Chat -> {
                        DrawerHost(
                            isOpen = state.isDrawerOpen,
                            blurMaterialEnabled = state.blurMaterialEnabled,
                            onOpenChange = { open -> state = state.copy(isDrawerOpen = open) },
                            onQuestionCardClick = {
                                state = state.copy(isDrawerOpen = false, isQuestionSheetOpen = true)
                            },
                            onCharacterClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.CharacterPicker)
                            },
                            onSummaryClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.SummarySettings)
                            },
                            onCreditsClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Credits)
                            },
                            onDisplayClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Display)
                            },
                            onPrivacyClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Privacy)
                            },
                            onLanguageClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Language)
                            },
                            onSignOutClick = {
                                state = state.copy(isDrawerOpen = false, isSignOutDialogOpen = true)
                            }
                        ) {
                            ChatScreen(
                                state = state,
                                onInputChange = { state = state.copy(inputText = it) },
                                onPlusClick = { state = state.copy(isAttachmentSheetOpen = true) },
                                onMicOrSendClick = {
                                    val text = state.inputText.trim()
                                    if (text.isNotEmpty()) {
                                        if (shouldTriggerBrowserDemo(text)) {
                                            triggerBrowserTask(text)
                                        } else {
                                            val nextId = state.messages.size + 1
                                            state = state.copy(
                                                inputText = "",
                                                messages = state.messages + listOf(
                                                    ChatMessage(id = "u$nextId", isUser = true, text = text),
                                                    ChatMessage(
                                                        id = "a$nextId",
                                                        isUser = false,
                                                        text = "Got it — I’ll take care of that right away."
                                                    )
                                                )
                                            )
                                        }
                                    }
                                },
                                onCharacterClick = {
                                    state = state.copy(screen = MiriaScreen.Focused)
                                },
                                onStatusClick = {
                                    state = state.copy(screen = MiriaScreen.SummarySettings)
                                },
                                onExpandBrowser = {
                                    state = state.copy(browserMode = BrowserMode.Expanded)
                                },
                                onCollapseBrowser = {
                                    state = state.copy(
                                        browserMode = if (state.isBrowserWorking) BrowserMode.Collapsed else BrowserMode.None
                                    )
                                },
                                onDismissContextChip = {
                                    state = state.copy(
                                        browserMode = BrowserMode.None,
                                        isBrowserWorking = false,
                                        contextChipLabel = null
                                    )
                                }
                            )
                        }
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
                                val text = state.inputText.trim()
                                if (text.isNotEmpty()) {
                                    state = state.copy(
                                        inputText = "",
                                        focusedPreviousLine = text,
                                        focusedReplyLine = "Noted — I’ll remember that."
                                    )
                                }
                            }
                        )
                    }

                    MiriaScreen.Call -> {
                        CallScreen(
                            timerText = "0:05",
                            calleeName = "Olive & Fig",
                            calleeNumber = "02-0000-1234",
                            statusText = "Miria is speaking",
                            messages = defaultCallMessages(),
                            inputText = state.inputText,
                            onInputChange = { state = state.copy(inputText = it) },
                            onHangUp = { state = state.copy(screen = MiriaScreen.Chat) },
                            onSend = { state = state.copy(inputText = "") }
                        )
                    }

                    MiriaScreen.CharacterPicker -> {
                        CharacterPickerScreen(
                            selected = state.palette,
                            onSelect = { palette -> state = state.copy(palette = palette) },
                            onDone = { state = state.copy(screen = MiriaScreen.Chat) }
                        )
                    }

                    MiriaScreen.SummarySettings -> {
                        SummarySettingsScreen(
                            settings = state.summarySettings,
                            onUpdate = { updated -> state = state.copy(summarySettings = updated) },
                            onDone = { state = state.copy(screen = MiriaScreen.Chat) }
                        )
                    }

                    MiriaScreen.Credits -> {
                        CreditsScreen(onBack = { state = state.copy(screen = MiriaScreen.Chat) })
                    }

                    MiriaScreen.Display -> {
                        DisplaySettingsScreen(
                            state = state,
                            onToggleBlur = { state = state.copy(blurMaterialEnabled = it) },
                            onToggleReducedMotion = { state = state.copy(reducedMotionEnabled = it) },
                            onOpenFontSettings = { state = state.copy(screen = MiriaScreen.FontSettings) },
                            onOpenAboutLicenses = { state = state.copy(screen = MiriaScreen.AboutLicenses) },
                            onBack = { state = state.copy(screen = MiriaScreen.Chat) }
                        )
                    }

                    MiriaScreen.FontSettings -> {
                        FontSettingsScreen(
                            selectedSetting = state.fontWeightSetting,
                            onSelectSetting = { setting ->
                                state = state.copy(fontWeightSetting = setting)
                                scope.launch { fontPrefs.setFontWeightSetting(setting) }
                            },
                            onBack = { state = state.copy(screen = MiriaScreen.Display) }
                        )
                    }

                    MiriaScreen.AboutLicenses -> {
                        AboutLicensesScreen(
                            onBack = { state = state.copy(screen = MiriaScreen.Display) }
                        )
                    }

                    MiriaScreen.Privacy -> {
                        PrivacySettingsScreen(
                            state = state,
                            onToggleOnDeviceVoice = { state = state.copy(onDeviceVoiceEnabled = it) },
                            onToggleMemory = { state = state.copy(memoryEnabled = it) },
                            onBack = { state = state.copy(screen = MiriaScreen.Chat) }
                        )
                    }

                    MiriaScreen.Language -> {
                        LanguageSettingsScreen(
                            selectedLanguage = state.selectedLanguage,
                            onSelectLanguage = { state = state.copy(selectedLanguage = it) },
                            onBack = { state = state.copy(screen = MiriaScreen.Chat) }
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
                    onDismiss = { state = state.copy(isAttachmentSheetOpen = false) },
                    onSelectAttachment = { label ->
                        val idx = state.messages.size + 1
                        state = state.copy(
                            isAttachmentSheetOpen = false,
                            messages = state.messages + ChatMessage(
                                id = "att_$idx",
                                isUser = true,
                                text = label
                            )
                        )
                    },
                    onStartCallDemo = {
                        state = state.copy(isAttachmentSheetOpen = false, screen = MiriaScreen.Call)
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
                    onSelectOption = { choice ->
                        val nextIdx = state.messages.size
                        state = state.copy(
                            isQuestionSheetOpen = false,
                            messages = state.messages + ChatMessage(
                                id = "qotd_$nextIdx",
                                isUser = true,
                                text = choice
                            )
                        )
                    }
                )
            }

            AnimatedVisibility(
                visible = state.isSignOutDialogOpen,
                enter = fadeIn(tween(220, easing = MiriaMotion.Easing)),
                exit = fadeOut(tween(200, easing = MiriaMotion.Easing))
            ) {
                SignOutConfirmDialog(
                    onDismiss = { state = state.copy(isSignOutDialogOpen = false) },
                    onConfirm = {
                        state = state.copy(
                            isSignOutDialogOpen = false,
                            messages = defaultIdleMessages(),
                            browserMode = BrowserMode.None,
                            isBrowserWorking = false,
                            contextChipLabel = null
                        )
                    }
                )
            }
        }
    }
}
