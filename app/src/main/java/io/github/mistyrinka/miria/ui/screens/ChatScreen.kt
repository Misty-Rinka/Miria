package io.github.mistyrinka.miria.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.ChatMessage
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.ui.components.BrowserContextChip
import io.github.mistyrinka.miria.ui.components.CollapsedBrowserCard
import io.github.mistyrinka.miria.ui.components.ExpandedBrowserCard
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.MiriaInputRow
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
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
    animateNewMessages: Boolean = true
) {
    val palette = LocalMiriaPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.chatBackgroundBrush())
    ) {
        // 1. Placeholder character slot (left-cropped, x 0..200 pt, y 54..255 pt)
        PlaceholderAvatar(
            palette = palette,
            cropLeft = true,
            fadeBottom = true,
            fadeColor = Color.White,
            modifier = Modifier
                .offset(x = (-10).pt, y = 50.pt)
                .size(width = 215.pt, height = 205.pt)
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
                    .padding(top = 144.pt, end = 48.pt)
            )
        }

        // 3. Collapsed 3D browser card (right of character, x ~205..375, y ~105..215)
        AnimatedVisibility(
            visible = state.browserMode == BrowserMode.Collapsed,
            enter = fadeIn(tween(MiriaMotion.BROWSER_COLLAPSE_MS, easing = MiriaMotion.Easing)),
            exit = fadeOut(tween(MiriaMotion.BROWSER_EXPAND_MS, easing = MiriaMotion.Easing)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 104.pt, end = 16.pt)
        ) {
            CollapsedBrowserCard(onExpand = onExpandBrowser)
        }

        // 4. Main conversation + expanded browser column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 100.pt)
                .verticalScroll(rememberScrollState())
        ) {
            when (state.browserMode) {
                BrowserMode.None -> {
                    Spacer(modifier = Modifier.height(328.pt))
                }

                BrowserMode.Collapsed -> {
                    Spacer(modifier = Modifier.height(304.pt))
                    state.contextChipLabel?.let { label ->
                        BrowserContextChip(
                            label = label,
                            onDismiss = onDismissContextChip,
                            modifier = Modifier.padding(start = 22.pt)
                        )
                    }
                    Spacer(modifier = Modifier.height(36.pt))
                }

                BrowserMode.Expanded -> {
                    Spacer(modifier = Modifier.height(296.pt))
                    ExpandedBrowserCard(onCollapse = onCollapseBrowser)
                    Spacer(modifier = Modifier.height(22.pt))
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

            // Message list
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

        // 5. Bottom input row (38 pt above canvas bottom)
        MiriaInputRow(
            value = state.inputText,
            onValueChange = onInputChange,
            onPlusClick = onPlusClick,
            onMicOrSendClick = onMicOrSendClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 38.pt)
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
                    fontWeight = FontWeight.Normal,
                    color = MiriaColors.StatusTime
                )
                Text(
                    text = day,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.pt))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                    append(eventPrefix)
                    append(" ")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(eventBold)
                }
            },
            fontFamily = FontFamily.SansSerif,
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
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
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
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        letterSpacing = (-0.015).em,
                        color = MiriaColors.BodyText
                    )
                }
            } else {
                Text(
                    text = message.text,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.015).em,
                    color = MiriaColors.BodyText
                )
            }
        }
    }
}
