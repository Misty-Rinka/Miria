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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.mistyrinka.miria.data.MiriaFontPreferences
import io.github.mistyrinka.miria.data.MiriaLanguageOption
import io.github.mistyrinka.miria.data.MiriaLanguagePreferences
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
import io.github.mistyrinka.miria.ui.screens.CharacterPickerScreen
import io.github.mistyrinka.miria.ui.screens.ChatScreen
import io.github.mistyrinka.miria.ui.screens.CreditsSettingsScreen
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MiriaApp(
    initialState: MiriaUiState = MiriaUiState(),
    onMoveTaskToBack: () -> Unit = {}
) {
    val baseContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontPrefs = remember(baseContext) { MiriaFontPreferences(baseContext) }
    val languagePrefs = remember(baseContext) { MiriaLanguagePreferences(baseContext) }

    var state by remember { mutableStateOf(initialState) }
    var browserTaskJob by remember { mutableStateOf<Job?>(null) }
    var exitHintJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(fontPrefs) {
        fontPrefs.fontWeightSettingFlow.collect { saved ->
            state = state.copy(fontWeightSetting = saved)
        }
    }

    LaunchedEffect(languagePrefs) {
        languagePrefs.languageOptionFlow.collect { saved ->
            state = state.copy(languageOption = saved)
        }
    }

    val localizedContext = remember(baseContext, state.languageOption) {
        MiriaLanguagePreferences.createLocalizedContext(baseContext, state.languageOption)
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

    val hasOverlayOrSubpage = state.isSignOutDialogOpen ||
        state.isAttachmentSheetOpen ||
        state.isQuestionSheetOpen ||
        state.isDrawerOpen ||
        state.browserMode == BrowserMode.Expanded ||
        state.screen != MiriaScreen.Chat

    // Unified predictive-back handler: closes nested layers first, then double-back returns to launcher
    BackHandler(enabled = true) {
        if (hasOverlayOrSubpage) {
            exitHintJob?.cancel()
            state = when {
                state.isSignOutDialogOpen -> state.copy(isSignOutDialogOpen = false, showExitHintPill = false)
                state.isAttachmentSheetOpen -> state.copy(isAttachmentSheetOpen = false, showExitHintPill = false)
                state.isQuestionSheetOpen -> state.copy(isQuestionSheetOpen = false, showExitHintPill = false)
                state.isDrawerOpen -> state.copy(isDrawerOpen = false, showExitHintPill = false)
                state.browserMode == BrowserMode.Expanded -> state.copy(browserMode = BrowserMode.Collapsed, showExitHintPill = false)
                state.screen == MiriaScreen.FontSettings || state.screen == MiriaScreen.AboutLicenses ->
                    state.copy(screen = MiriaScreen.Display, showExitHintPill = false)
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

    CompositionLocalProvider(LocalContext provides localizedContext) {
        MiriaTheme(palette = state.palette, fontWeightSetting = state.fontWeightSetting) {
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
                                    onSend = {
                                        val trimmed = state.inputText.trim()
                                        if (trimmed.isNotEmpty()) {
                                            if (shouldTriggerBrowserDemo(trimmed)) {
                                                triggerBrowserTask(trimmed)
                                            } else {
                                                val nextIdx = state.messages.size
                                                state = state.copy(
                                                    inputText = "",
                                                    messages = state.messages + ChatMessage(
                                                        id = "u_$nextIdx",
                                                        isUser = true,
                                                        text = trimmed
                                                    ) + ChatMessage(
                                                        id = "a_$nextIdx",
                                                        isUser = false,
                                                        text = "Got it — I’ll keep that in mind."
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    onAttachClick = { state = state.copy(isAttachmentSheetOpen = true) },
                                    onAvatarClick = { state = state.copy(screen = MiriaScreen.Focused) },
                                    onStatusClick = { state = state.copy(screen = MiriaScreen.SummarySettings) },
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
                                        messages = defaultIdleMessages()
                                    )
                                },
                                onSend = {
                                    val trimmed = state.inputText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        state = state.copy(
                                            inputText = "",
                                            messages = state.messages + ChatMessage(
                                                id = "call_${state.messages.size}",
                                                isUser = true,
                                                text = trimmed
                                            )
                                        )
                                    }
                                }
                            )
                        }

                        MiriaScreen.CharacterPicker -> {
                            CharacterPickerScreen(
                                selected = state.palette,
                                onSelect = { state = state.copy(palette = it) },
                                onDone = { state = state.copy(screen = MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.SummarySettings -> {
                            SummarySettingsScreen(
                                palette = state.palette,
                                settings = state.summarySettings,
                                glanceItems = state.glanceItems,
                                onSettingsChange = { state = state.copy(summarySettings = it) },
                                onDone = { state = state.copy(screen = MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.Credits -> {
                            CreditsSettingsScreen(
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
                                onBack = { state = state.copy(screen = MiriaScreen.Chat) }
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

                        MiriaScreen.Privacy -> {
                            PrivacySettingsScreen(
                                onDeviceVoice = state.onDeviceVoiceEnabled,
                                memoryEnabled = state.memoryEnabled,
                                onToggleVoice = { state = state.copy(onDeviceVoiceEnabled = it) },
                                onToggleMemory = { state = state.copy(memoryEnabled = it) },
                                onBack = { state = state.copy(screen = MiriaScreen.Chat) }
                            )
                        }

                        MiriaScreen.Language -> {
                            LanguageSettingsScreen(
                                selected = state.languageOption,
                                onSelect = { option: MiriaLanguageOption ->
                                    state = state.copy(languageOption = option)
                                    scope.launch { languagePrefs.setLanguageOption(option) }
                                },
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
                            val nextIdx = state.messages.size
                            state = state.copy(
                                isAttachmentSheetOpen = false,
                                messages = state.messages + ChatMessage(
                                    id = "att_$nextIdx",
                                    isUser = true,
                                    text = label
                                )
                            )
                        },
                        onStartCallDemo = {
                            state = state.copy(
                                isAttachmentSheetOpen = false,
                                screen = MiriaScreen.Call,
                                messages = defaultCallMessages()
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
}
