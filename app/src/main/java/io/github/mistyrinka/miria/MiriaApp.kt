package io.github.mistyrinka.miria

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.model.MiriaScreen
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.model.browserCollapsedMessages
import io.github.mistyrinka.miria.model.browserExpandedMessages
import io.github.mistyrinka.miria.model.defaultCallMessages
import io.github.mistyrinka.miria.model.defaultIdleMessages
import io.github.mistyrinka.miria.ui.screens.CallScreen
import io.github.mistyrinka.miria.ui.screens.CharacterPickerScreen
import io.github.mistyrinka.miria.ui.screens.ChatScreen
import io.github.mistyrinka.miria.ui.screens.DrawerHost
import io.github.mistyrinka.miria.ui.screens.FocusedCharacterScreen
import io.github.mistyrinka.miria.ui.screens.QuestionOfDaySheet
import io.github.mistyrinka.miria.ui.screens.SummarySettingsScreen
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.MiriaTheme

@Composable
fun MiriaApp(
    initialState: MiriaUiState = MiriaUiState()
) {
    var state by remember { mutableStateOf(initialState) }

    MiriaTheme(palette = state.palette) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    val duration = when (targetState) {
                        MiriaScreen.Focused -> MiriaMotion.FOCUSED_IN_MS
                        MiriaScreen.SummarySettings -> MiriaMotion.SUMMARY_MS
                        MiriaScreen.CharacterPicker -> MiriaMotion.PICKER_TO_CHAT_MS
                        MiriaScreen.Chat -> if (initialState.screen == MiriaScreen.Focused) {
                            MiriaMotion.FOCUSED_OUT_MS
                        } else {
                            MiriaMotion.PICKER_TO_CHAT_MS
                        }
                        MiriaScreen.Call -> MiriaMotion.FOCUSED_IN_MS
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
                            onClose = { state = state.copy(isDrawerOpen = false) },
                            onQuestionCardClick = {
                                state = state.copy(isDrawerOpen = false, isQuestionSheetOpen = true)
                            },
                            onCharacterClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.CharacterPicker)
                            },
                            onSummaryClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.SummarySettings)
                            },
                            onCallDemoClick = {
                                state = state.copy(isDrawerOpen = false, screen = MiriaScreen.Call)
                            },
                            onBrowserDemoClick = {
                                state = state.copy(
                                    isDrawerOpen = false,
                                    browserMode = BrowserMode.Collapsed,
                                    contextChipLabel = "Jeju Stay",
                                    messages = browserCollapsedMessages()
                                )
                            }
                        ) {
                            ChatScreen(
                                state = state,
                                onInputChange = { state = state.copy(inputText = it) },
                                onPlusClick = { state = state.copy(isDrawerOpen = true) },
                                onMicOrSendClick = {
                                    val text = state.inputText.trim()
                                    if (text.isNotEmpty()) {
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
                                    } else {
                                        state = when (state.browserMode) {
                                            BrowserMode.None -> state.copy(
                                                browserMode = BrowserMode.Collapsed,
                                                contextChipLabel = "Jeju Stay",
                                                messages = browserCollapsedMessages()
                                            )
                                            BrowserMode.Collapsed -> state.copy(
                                                browserMode = BrowserMode.Expanded,
                                                contextChipLabel = "Jeju Stay",
                                                messages = browserExpandedMessages()
                                            )
                                            BrowserMode.Expanded -> state.copy(
                                                browserMode = BrowserMode.None,
                                                contextChipLabel = null,
                                                messages = defaultIdleMessages()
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
                                    state = state.copy(
                                        browserMode = BrowserMode.Expanded,
                                        messages = browserExpandedMessages()
                                    )
                                },
                                onCollapseBrowser = {
                                    state = state.copy(
                                        browserMode = BrowserMode.Collapsed,
                                        messages = browserCollapsedMessages()
                                    )
                                },
                                onDismissContextChip = {
                                    state = state.copy(
                                        browserMode = BrowserMode.None,
                                        contextChipLabel = null,
                                        messages = defaultIdleMessages()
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
                            onPlusClick = {
                                state = state.copy(screen = MiriaScreen.Chat, isDrawerOpen = true)
                            },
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
                }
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
        }
    }
}
