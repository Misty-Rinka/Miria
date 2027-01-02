package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.gestures.scrollBy

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.mistyrinka.miria.model.defaultIdleMessages
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import io.github.mistyrinka.miria.ui.components.rememberGlanceItems
import io.github.mistyrinka.miria.model.SummaryContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.ui.components.AtAGlanceWidget
import io.github.mistyrinka.miria.ui.components.BrowserContextChip
import io.github.mistyrinka.miria.ui.components.CalendarConfirmationCard
import io.github.mistyrinka.miria.ui.components.AppControlConfirmationCard
import io.github.mistyrinka.miria.ui.components.AppControlOverlayIndicator
import io.github.mistyrinka.miria.ui.components.BrowserConfirmationCard
import io.github.mistyrinka.miria.ui.components.McpConfirmationCard
import io.github.mistyrinka.miria.ui.components.McpToolCallChip
import io.github.mistyrinka.miria.ui.components.RememberedFactChip
import io.github.mistyrinka.miria.ui.components.VoiceComposerBar
import io.github.mistyrinka.miria.ui.components.TodoSuggestionCard
import io.github.mistyrinka.miria.ui.components.MiriaInputRow
import io.github.mistyrinka.miria.ui.components.MorphingBrowserCard
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.featheredBackground
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.miriaWeight

@Composable
fun ChatScreen(
    state: MiriaUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onStatusClick: () -> Unit,
    onBrowserExpand: () -> Unit,
    onBrowserCollapse: () -> Unit,
    onBrowserClose: () -> Unit,
    onContextChipClick: () -> Unit = onBrowserExpand,
    onStopStreaming: () -> Unit = {},
    onRetry: () -> Unit = {},
    simulatedImeBottom: Dp = 0.dp,
    modifier: Modifier = Modifier,
    glanceReady: Boolean = true,
    onDeleteMessage: (ChatMessage) -> Unit = {},
    simulatedStatusTop: Dp = 0.dp,
    scrollToMessageId: String? = null,
    onScrollToMessageHandled: () -> Unit = {},
    onConfirmCalendarEvent: () -> Unit = {},
    onCancelCalendarEvent: () -> Unit = {},
    onAcceptTodoSuggestion: () -> Unit = {},
    onDismissTodoSuggestion: () -> Unit = {},
    onApproveBrowserAction: () -> Unit = {},
    onDismissBrowserAction: () -> Unit = {},
    onBrowserTakeOver: () -> Unit = {},
    browserWebViewSlot: (@Composable () -> Unit)? = null,
    onApproveAppControlAction: () -> Unit = {},
    onDismissAppControlAction: () -> Unit = {},
    onStopAppControl: () -> Unit = {},
    onApproveMcpAction: () -> Unit = {},
    onDismissMcpAction: () -> Unit = {},
    expandMcpChipsByDefault: Boolean = false,
    onCancelVoiceRecording: () -> Unit = {},
    onFinishVoiceRecording: () -> Unit = {},
    onPlayMessageVoice: (String) -> Unit = {},
    onEditRememberedFact: (String) -> Unit = {},
    onUndoRememberedFact: (String) -> Unit = {},
    onOpenConversationSummary: () -> Unit = {}
) {
    var selectedMessage by remember(state.conversationId) { mutableStateOf<ChatMessage?>(null) }
    val isBrowserExpanded = state.browserMode == BrowserMode.Expanded
    val statusTop = maxOf(WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), simulatedStatusTop)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveBottomInset = maxOf(navBottom, imeBottom, simulatedImeBottom)
    val chatVisibleMessages = if (state.demoModeEnabled) state.messages else state.messages.filterNot { candidate ->
        defaultIdleMessages().any { it.id == candidate.id && it.text == candidate.text }
    }
    val chatEndIndex = chatVisibleMessages.size +
        (if (state.activeToolStatus != null) 1 else 0) +
        (if (state.contextChipLabel != null && state.browserMode == BrowserMode.None) 1 else 0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = chatEndIndex)
    val fontFamily = LocalMiriaFontFamily.current

    val expandProgress by animateFloatAsState(
        targetValue = if (isBrowserExpanded) 1f else 0f,
        animationSpec = tween(MiriaMotion.BROWSER_EXPAND_MS, easing = MiriaMotion.Easing),
        label = "browserExpandProgress"
    )

    val avatarAlpha by animateFloatAsState(
        targetValue = if (isBrowserExpanded) 0.14f else 1f,
        animationSpec = tween(MiriaMotion.BROWSER_EXPAND_MS, easing = MiriaMotion.Easing),
        label = "avatarAlpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(state.palette.chatBackground())
    ) {
    val density = LocalDensity.current
    val dark = LocalMiriaDark.current
    val keyboardOpenNow = imeBottom > 0.dp || simulatedImeBottom > 0.dp
    var expandedScreenHeight by remember { mutableStateOf(maxHeight) }
    if (!keyboardOpenNow && expandedScreenHeight != maxHeight) expandedScreenHeight = maxHeight
    val screenHeight = if (keyboardOpenNow) maxOf(maxHeight, expandedScreenHeight) else maxHeight
    var glanceBottom by remember(state.conversationId) { mutableIntStateOf(0) }
    val baseHeaderBottom = (statusTop + 292.dp).coerceAtMost(screenHeight * 0.55f)
        .coerceAtLeast(statusTop + 160.dp)
    val glanceVisible = glanceReady && state.browserMode == BrowserMode.None &&
        state.summarySettings.content != SummaryContent.OFF
    val headerBottom = if (glanceVisible) maxOf(baseHeaderBottom, with(density) { glanceBottom.toDp() }) else baseHeaderBottom
    val topScrimHeight = statusTop + 32.dp
    val isImeVisible = imeBottom > 0.dp || simulatedImeBottom > 0.dp
    var rootTop by remember { mutableFloatStateOf(0f) }
    var listTop by remember { mutableFloatStateOf(0f) }
    val capture = remember { ChatTopCapture() }

    // The companion remains visible for every conversation while the keyboard is closed.
    val hideHeader = isImeVisible
    val headerVisibility by animateFloatAsState(
        targetValue = if (hideHeader) 0f else 1f,
        animationSpec = tween(if (state.reducedMotionEnabled) 0 else 220, easing = MiriaMotion.Easing),
        label = "chatHeaderVisibility"
    )
    val idleTopPadding = headerBottom + 8.dp
    val listTopPadding = idleTopPadding * headerVisibility

    LaunchedEffect(scrollToMessageId, chatVisibleMessages.size) {
        val targetId = scrollToMessageId ?: return@LaunchedEffect
        val idx = chatVisibleMessages.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
            onScrollToMessageHandled()
        }
    }
    val lastMsgLen = state.messages.lastOrNull()?.text?.length ?: 0
    var initiallyScrolled by remember(state.conversationId) { mutableStateOf(false) }
    LaunchedEffect(state.conversationId, state.messages.size, lastMsgLen, effectiveBottomInset, hideHeader, chatEndIndex) {
        if (chatVisibleMessages.isNotEmpty()) {
            if (!initiallyScrolled || state.reducedMotionEnabled) {
                listState.scrollToItem(chatEndIndex)
                initiallyScrolled = true
            } else {
                listState.animateScrollToItem(chatEndIndex)
            }
        }
    }

    androidx.compose.foundation.layout.Spacer(
        modifier = Modifier.matchParentSize().onGloballyPositioned { rootTop = it.positionInRoot().y }
    )
        // Companion slot bleeds seamlessly to y = 0 behind status bar
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-10).dp, y = 0.dp)
                .size(width = 250.dp, height = 390.dp)
                .graphicsLayer {
                    alpha = avatarAlpha * headerVisibility
                    translationY = -24.dp.toPx() * (1f - headerVisibility)
                }
                .then(if (hideHeader) Modifier.clearAndSetSemantics {} else Modifier)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !isBrowserExpanded && !hideHeader,
                    onClick = onAvatarClick
                )
        ) {
            PlaceholderAvatar(
                palette = state.palette,
                fadeBottom = true,
                cropLeft = true,
                verticalCenterFraction = 0.46f,
                modifier = Modifier.fillMaxSize()
            )
            if (state.browserMode != BrowserMode.None && !state.browserStatusLine.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 28.dp, bottom = 36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MiriaColors.Card.copy(alpha = 0.92f))
                        .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = state.browserStatusLine.orEmpty(),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = MiriaColors.BodyDark
                    )
                }
            }
        }

        // At a glance widget, centered beside the avatar at eye-to-cheek level
        AnimatedVisibility(
            visible = glanceReady && state.browserMode == BrowserMode.None &&
                state.summarySettings.content != SummaryContent.OFF,
            enter = fadeIn(tween(240, easing = MiriaMotion.Easing)),
            exit = fadeOut(tween(180, easing = MiriaMotion.Easing)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxWidth(0.5f)
                .graphicsLayer {
                    alpha = headerVisibility
                    translationY = -24.dp.toPx() * (1f - headerVisibility)
                }
                .then(if (hideHeader) Modifier.clearAndSetSemantics {} else Modifier)
                .padding(start = 4.dp, end = 32.dp)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    val centerY = maxOf(190.dp.roundToPx(), (statusTop + 48.dp).roundToPx() + placeable.height / 2)
                    val y = centerY - placeable.height / 2
                    layout(placeable.width, y + placeable.height) {
                        placeable.placeRelative(0, y)
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AtAGlanceWidget(
                    items = rememberGlanceItems(state),
                    settings = state.summarySettings,
                    onClick = { if (!hideHeader) onStatusClick() }
                )
            }
        }

        // Subtle top-right Token-Saving Mode indicator pill (tapping opens "View current summary")
        if (state.tokenSaverActiveForConversation) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = statusTop + 10.dp, end = 18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MiriaColors.Card.copy(alpha = 0.86f))
                    .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenConversationSummary)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (dark) Color(0xFF9BE3B5) else Color(0xFF216A3F))
                )
                Text(
                    text = stringResource(R.string.token_saver_short_badge),
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.BodyDark
                )
            }
        }

        // Continuous single-surface morphing browser card (only when AI is actively browsing)
        AnimatedVisibility(
            visible = state.browserMode != BrowserMode.None,
            enter = fadeIn(tween(300, easing = MiriaMotion.Easing)),
            exit = fadeOut(tween(220, easing = MiriaMotion.Easing)),
            modifier = Modifier.fillMaxSize()
        ) {
            MorphingBrowserCard(
                expandProgress = expandProgress,
                onToggle = {
                    if (isBrowserExpanded) onBrowserCollapse() else onBrowserExpand()
                },
                isWorking = state.isBrowserWorking,
                liveUrl = state.browserUrl,
                liveTitle = state.browserPageTitle,
                manualTakeover = state.browserManualTakeover,
                activityLog = state.browserActivityLog,
                onTakeOver = if (state.browserUrl != null) onBrowserTakeOver else null,
                onStop = if (state.browserUrl != null) onBrowserClose else null,
                webViewSlot = browserWebViewSlot,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusTop + 56.dp)
            )
        }

        // Bottom conversation stack + streaming status + error banner + IME-aware input row
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(top = listTopPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .onGloballyPositioned { listTop = it.positionInRoot().y }
                    .clipToBounds()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (size.height > 0f) {
                            val fadeHeight = statusTop.toPx() * (1f - headerVisibility) +
                                32.dp.toPx()
                            val fade = (fadeHeight / size.height).coerceIn(0.001f, 1f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    fade to Color.Black,
                                    1f to Color.Black,
                                    startY = 0f,
                                    endY = size.height
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
                    .drawWithContent {
                        if (state.blurMaterialEnabled && headerVisibility < 0.99f && size.width > 0f && size.height > 0f) {
                            capture.record(this) { this.drawContent() }
                        }
                        drawContent()
                    },
                contentPadding = PaddingValues(
                    start = 24.dp,
                    end = 24.dp,
                    top = 12.dp + topScrimHeight * (1f - headerVisibility),
                    bottom = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.Bottom),
                reverseLayout = false
            ) {
                val visibleMessages = chatVisibleMessages
                items(visibleMessages, key = { it.id }) { msg ->
                    ChatMessageItem(
                        message = msg,
                        onLongClick = { selectedMessage = msg }
                    )
                }

                if (state.activeToolStatus != null) {
                    item(key = "active_tool") {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x14000000))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = state.activeToolStatus.orEmpty(),
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = MiriaColors.SecondaryText
                            )
                        }
                    }
                }

                if (state.contextChipLabel != null && state.browserMode == BrowserMode.None) {
                    item(key = "context_chip") {
                        Box(modifier = Modifier.padding(top = 2.dp)) {
                            BrowserContextChip(
                                label = state.contextChipLabel.orEmpty(),
                                onDismiss = onBrowserClose,
                                modifier = Modifier.clickable { onContextChipClick() }
                            )
                        }
                    }
                }
                if (visibleMessages.isNotEmpty()) {
                    item(key = "chat_end_anchor") {
                        Spacer(Modifier.height(1.dp))
                    }
                }
            }

            // Streaming Stop pill
            AnimatedVisibility(
                visible = state.isStreaming,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MiriaColors.BodyDark)
                            .clickable(onClick = onStopStreaming)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = MiriaColors.Card,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_stop),
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = MiriaColors.Card
                        )
                    }
                }
            }

            // Localized error banner with Retry action
            AnimatedVisibility(
                visible = state.chatError != null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFF0EE))
                        .border(1.dp, Color(0x33B3261E), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.chatError.orEmpty(),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        color = Color(0xFF8C1D18),
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MiriaColors.Card)
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF8C1D18),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_retry),
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = Color(0xFF8C1D18)
                        )
                    }
                }
            }

            state.pendingCalendarEvent?.let { draft ->
                CalendarConfirmationCard(
                    draft = draft,
                    onConfirm = onConfirmCalendarEvent,
                    onCancel = onCancelCalendarEvent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            state.pendingTodoSuggestion?.let { suggestion ->
                TodoSuggestionCard(
                    suggestion = suggestion,
                    onAccept = onAcceptTodoSuggestion,
                    onDismiss = onDismissTodoSuggestion,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (state.mcpToolChips.isNotEmpty()) {
                state.mcpToolChips.takeLast(3).forEach { chip ->
                    McpToolCallChip(chip = chip, initiallyExpanded = expandMcpChipsByDefault)
                }
            }

            state.pendingMcpConfirmation?.let { pending ->
                McpConfirmationCard(
                    pending = pending,
                    onApprove = onApproveMcpAction,
                    onDismiss = onDismissMcpAction
                )
            }

            state.pendingAppControlConfirmation?.let { pending ->
                AppControlConfirmationCard(
                    pending = pending,
                    onApprove = onApproveAppControlAction,
                    onDismiss = onDismissAppControlAction
                )
            }

            state.pendingBrowserConfirmation?.let { pending ->
                BrowserConfirmationCard(
                    pending = pending,
                    onApprove = onApproveBrowserAction,
                    onTakeOver = onBrowserTakeOver,
                    onDismiss = onDismissBrowserAction
                )
            }

            state.recentRememberedFact?.let { notice ->
                RememberedFactChip(
                    notice = notice,
                    onEdit = { onEditRememberedFact(notice.memoryId) },
                    onUndo = { onUndoRememberedFact(notice.memoryId) }
                )
            }

            if (state.voiceRecorder.isRecording) {
                VoiceComposerBar(
                    recorder = state.voiceRecorder,
                    onCancel = onCancelVoiceRecording,
                    onFinish = onFinishVoiceRecording
                )
            }

            MiriaInputRow(
                value = state.inputText,
                onValueChange = onInputChange,
                onPlusClick = onAttachClick,
                onMicOrSendClick = onSend,
                modifier = Modifier.padding(bottom = effectiveBottomInset + 10.dp)
            )
        }

        if (!state.appControlStatusLine.isNullOrBlank()) {
            AppControlOverlayIndicator(
                statusLine = state.appControlStatusLine.orEmpty(),
                onStop = onStopAppControl,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusTop + 10.dp)
            )
        }

        // Status-bar veil above scrolling content and the companion header.
        val scrimColor = if (dark) Color(0xFF0E1016) else state.palette.bgTop
        val scrimAlpha = if (isBrowserExpanded) 0f else (1f - headerVisibility)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topScrimHeight)
                .graphicsLayer { alpha = scrimAlpha }
        ) {
            if (state.blurMaterialEnabled && !isBrowserExpanded && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                ChatTopBlur(
                    capture = capture,
                    translateY = listTop - rootTop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to scrimColor,
                            (statusTop / topScrimHeight).coerceIn(0f, 0.9f) to scrimColor,
                            ((statusTop / topScrimHeight) + (1f - statusTop / topScrimHeight) * 0.45f) to scrimColor.copy(alpha = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) 0.72f else 0.88f),
                            1f to scrimColor.copy(alpha = 0f)
                        )
                    )
            )
        }

        // Double-back restrained glass exit pill
        AnimatedVisibility(
            visible = state.showExitHintPill,
            enter = fadeIn(tween(180, easing = MiriaMotion.Easing)) +
                slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(220, easing = MiriaMotion.Easing)
                ),
            exit = fadeOut(tween(180, easing = MiriaMotion.Easing)) +
                slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(200, easing = MiriaMotion.Easing)
                ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = effectiveBottomInset + 82.dp)
        ) {
            ExitHintPill(text = stringResource(R.string.press_back_again_to_exit))
        }
        BackHandler(enabled = selectedMessage != null) {
            selectedMessage = null
        }
        selectedMessage?.let { message ->
            MessageActionSheet(
                message = message,
                onDismiss = { selectedMessage = null },
                onDelete = { onDeleteMessage(message) }
            )
        }
    }
}

@Composable
fun ExitHintPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xEE1F2329))
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            letterSpacing = (-0.1f).sp,
            color = Color.White.copy(alpha = 0.96f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageItem(
    message: ChatMessage,
    animate: Boolean = false,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val fontFamily = LocalMiriaFontFamily.current
    val longPressModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
            onLongClickLabel = stringResource(R.string.message_actions),
            onLongClick = onLongClick
        )
    } else Modifier
    if (message.isUser) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .featheredBackground(
                        color = MiriaColors.UserBubble,
                        cornerRadius = 18.dp,
                        featherRadius = 6.dp
                    )
                    .then(longPressModifier)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.text,
                    fontFamily = fontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    lineHeight = 22.sp,
                    letterSpacing = (-0.15f).sp,
                    color = MiriaColors.BodyDark
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth().then(longPressModifier),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val showGlow = message.hasAppearGlow || message.isStreaming
            Box(
                modifier = Modifier
                    .then(
                        if (showGlow) {
                            Modifier.featheredBackground(
                                color = Color(0x66C7E2FA),
                                cornerRadius = 16.dp,
                                featherRadius = 10.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = if (showGlow) 8.dp else 2.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (message.text.isEmpty() && message.isStreaming) {
                        stringResource(R.string.chat_thinking)
                    } else {
                        message.text
                    },
                    fontFamily = fontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    lineHeight = 23.sp,
                    letterSpacing = (-0.15f).sp,
                    color = MiriaColors.BodyDark
                )
            }
            if (!message.toolSummary.isNullOrBlank()) {
                Text(
                    text = message.toolSummary.orEmpty(),
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}
