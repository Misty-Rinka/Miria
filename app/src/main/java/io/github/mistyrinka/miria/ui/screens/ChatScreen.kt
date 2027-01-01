package io.github.mistyrinka.miria.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.ui.components.BrowserContextChip
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.MiriaInputRow
import io.github.mistyrinka.miria.ui.components.MorphingBrowserCard
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.pt

@Composable
fun ChatScreen(
    state: MiriaUiState,
    onInputChange: (String) -> Unit,
    onPlusClick: () -> Unit,
    onMicOrSendClick: () -> Unit,
    onCharacterClick: () -> Unit,
    onStatusClick: () -> Unit,
    onExpandBrowser: () -> Unit,
    onCollapseBrowser: () -> Unit,
    onDismissContextChip: () -> Unit,
    modifier: Modifier = Modifier,
    animateNewMessages: Boolean = true,
    simulatedImeBottom: Dp = 0.dp
) {
    val palette = LocalMiriaPalette.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val liveImeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val imeBottom = maxOf(liveImeBottom, simulatedImeBottom)
    val inputBottomPadding = if (imeBottom > 0.dp) imeBottom + 12.dp else maxOf(navBottom + 16.dp, 38.pt)

    // Single continuous reversible browser morph progress (0 = collapsed, 1 = expanded)
    val browserExpandProgress by animateFloatAsState(
        targetValue = if (state.browserMode == BrowserMode.Expanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (state.browserMode == BrowserMode.Expanded) {
                MiriaMotion.BROWSER_EXPAND_MS
            } else {
                MiriaMotion.BROWSER_COLLAPSE_MS
            },
            easing = MiriaMotion.Easing
        ),
        label = "browserMorphProgress"
    )

    // Keep latest message visible above the input bar when messages arrive or keyboard opens
    val imeBottomPx = with(density) { imeBottom.toPx() }
    LaunchedEffect(state.messages.size, imeBottomPx > 0f) {
        if (imeBottomPx > 0f || state.messages.size > 2) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.chatBackgroundBrush())
    ) {
        // 1. Placeholder character slot starting at y = 0 so aura extends behind status bar with zero cut
        PlaceholderAvatar(
            palette = palette,
            cropLeft = true,
            fadeBottom = true,
            fadeColor = Color.White,
            scale = 1.04f,
            verticalCenterFraction = 0.56f,
            modifier = Modifier
                .offset(x = (-10).pt, y = 0.dp)
                .size(width = 230.pt, height = 260.pt)
                .tactilePress(onClick = onCharacterClick)
        )

        // 2. Top-right status summary widget (idle only)
        if (state.browserMode == BrowserMode.None) {
            StatusSummaryWidget(
                date = state.statusDate,
                day = state.statusDay,
                eventPrefix = state.statusEventPrefix,
                eventBold = state.statusEventBold,
                onClick = onStatusClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = maxOf(statusTop + 92.dp, 144.pt), end = 48.pt)
            )
        }

        // 3. Main conversation column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = inputBottomPadding + 62.pt)
                .verticalScroll(scrollState)
        ) {
            when (state.browserMode) {
                BrowserMode.None -> {
                    if (state.contextChipLabel != null) {
                        Spacer(modifier = Modifier.height(304.pt))
                        BrowserContextChip(
                            label = state.contextChipLabel,
                            onDismiss = onDismissContextChip,
                            onOpen = onExpandBrowser,
                            modifier = Modifier.padding(start = 22.pt)
                        )
                        Spacer(modifier = Modifier.height(24.pt))
                    } else {
                        Spacer(modifier = Modifier.height(328.pt))
                    }
                }

                BrowserMode.Collapsed, BrowserMode.Expanded -> {
                    val topOffset = lerp(304.pt, 548.pt, browserExpandProgress)
                    Spacer(modifier = Modifier.height(topOffset))
                    state.contextChipLabel?.let { label ->
                        BrowserContextChip(
                            label = label,
                            onDismiss = onDismissContextChip,
                            modifier = Modifier.padding(start = 22.pt)
                        )
                    }
                    Spacer(modifier = Modifier.height(36.pt))
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.pt)
            ) {
                state.messages.forEach { msg ->
                    ChatMessageItem(
                        message = msg,
                        animate = animateNewMessages
                    )
                }
            }
        }

        // 4. Continuous single-surface morphing browser card (collapsed <-> expanded)
        if (state.browserMode != BrowserMode.None) {
            MorphingBrowserCard(
                expandProgress = browserExpandProgress,
                isWorking = state.isBrowserWorking,
                onToggle = {
                    if (state.browserMode == BrowserMode.Expanded) {
                        onCollapseBrowser()
                    } else {
                        onExpandBrowser()
                    }
                }
            )
        }

        // 5. Bottom input row riding smoothly above soft keyboard (WindowInsets.ime)
        MiriaInputRow(
            value = state.inputText,
            onValueChange = onInputChange,
            onPlusClick = onPlusClick,
            onMicOrSendClick = onMicOrSendClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = inputBottomPadding)
        )
    }
}

@Composable
fun StatusSummaryWidget(
    date: String,
    day: String,
    eventPrefix: String,
    eventBold: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = MiriaColors.StatusEvent
) {
    Column(
        modifier = modifier.tactilePress(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MiriaFeatheredPill(
            color = Color.White.copy(alpha = 0.62f),
            featherRadius = 6.dp,
            inset = 1.dp,
            contentPadding = PaddingValues(horizontal = 14.pt, vertical = 6.pt)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.pt),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    color = MiriaColors.StatusTime
                )
                Text(
                    text = day,
                    fontFamily = LocalMiriaFontFamily.current,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.Bold),
                    color = textColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.pt))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                    append(eventPrefix)
                    append(" ")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(eventBold)
                }
            },
            fontFamily = LocalMiriaFontFamily.current,
            fontSize = 14.sp,
            letterSpacing = (-0.015).em,
            color = textColor
        )
    }
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    animate: Boolean = false
) {
    val appear = remember(message.id) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(message.id, animate) {
        if (animate && appear.value < 1f) {
            appear.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = MiriaMotion.MESSAGE_APPEAR_MS,
                    easing = MiriaMotion.Easing
                )
            )
        }
    }

    val blurDp = ((1f - appear.value) * 10f).dp

    if (message.isUser) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.pt)
                .graphicsLayer { alpha = appear.value }
                .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
            contentAlignment = Alignment.CenterEnd
        ) {
            MiriaFeatheredPill(
                color = if (message.isCallee) MiriaColors.CalleeBubble else MiriaColors.UserBubble,
                featherRadius = 5.5.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 16.pt, vertical = 9.pt)
            ) {
                Text(
                    text = message.text,
                    fontFamily = LocalMiriaFontFamily.current,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    fontSize = 16.sp,
                    letterSpacing = (-0.015).em,
                    color = if (message.isCallee) Color(0xFF4C3942) else MiriaColors.BodyDark
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.pt)
                .graphicsLayer { alpha = appear.value }
                .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
            contentAlignment = Alignment.CenterStart
        ) {
            if (message.hasAppearGlow) {
                MiriaFeatheredPill(
                    color = Color(0xFFEBEEFA),
                    featherRadius = 6.dp,
                    inset = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.pt, vertical = 8.pt)
                ) {
                    Text(
                        text = message.text,
                        fontFamily = LocalMiriaFontFamily.current,
                        fontWeight = miriaWeight(FontWeight.Medium),
                        fontSize = 16.sp,
                        letterSpacing = (-0.015).em,
                        color = MiriaColors.BodyText
                    )
                }
            } else {
                Text(
                    text = message.text,
                    fontFamily = LocalMiriaFontFamily.current,
                    fontWeight = miriaWeight(FontWeight.Medium),
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyText
                )
            }
        }
    }
}
