package io.github.mistyrinka.miria.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.MiriaWordmark
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.pt
import kotlinx.coroutines.launch

@Composable
fun DrawerHost(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onQuestionCardClick: () -> Unit,
    onCharacterClick: () -> Unit,
    onSummaryClick: () -> Unit,
    onCreditsClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
    dragProgressOverride: Float? = null,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val maxTranslatePx = with(density) { 264.pt.toPx() }
    val leftEdgeSlopPx = with(density) { 96.dp.toPx() }
    val scope = rememberCoroutineScope()

    val animProgress = remember { Animatable(if (isOpen) 1f else 0f) }

    LaunchedEffect(isOpen, dragProgressOverride) {
        if (dragProgressOverride != null) {
            animProgress.snapTo(dragProgressOverride.coerceIn(0f, 1f))
        } else {
            val target = if (isOpen) 1f else 0f
            if (animProgress.targetValue != target) {
                animProgress.animateTo(
                    targetValue = target,
                    animationSpec = tween(
                        durationMillis = if (isOpen) MiriaMotion.DRAWER_OPEN_MS else MiriaMotion.DRAWER_CLOSE_MS,
                        easing = MiriaMotion.Easing
                    )
                )
            }
        }
    }

    val progress = dragProgressOverride ?: animProgress.value
    val translateXPx = maxTranslatePx * progress
    val scale = 1f - (0.15f * progress) // 1.0 -> 0.85
    val cornerRadius = (82f * progress).pt

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .pointerInput(maxTranslatePx, isOpen) {
                var trackingDrag = false
                val velocityTracker = VelocityTracker()

                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        // Allow opening from left edge (or anywhere when already open)
                        trackingDrag = isOpen || startOffset.x <= leftEdgeSlopPx
                        velocityTracker.resetTracking()
                    },
                    onDragCancel = {
                        if (trackingDrag) {
                            trackingDrag = false
                            val settleOpen = animProgress.value > 0.35f
                            scope.launch {
                                animProgress.animateTo(
                                    targetValue = if (settleOpen) 1f else 0f,
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                                )
                                onOpenChange(settleOpen)
                            }
                        }
                    },
                    onDragEnd = {
                        if (trackingDrag) {
                            trackingDrag = false
                            val vx = velocityTracker.calculateVelocity().x
                            val settleOpen = when {
                                vx > 450f -> true
                                vx < -450f -> false
                                else -> animProgress.value > 0.35f
                            }
                            scope.launch {
                                animProgress.animateTo(
                                    targetValue = if (settleOpen) 1f else 0f,
                                    initialVelocity = vx / maxTranslatePx,
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                                )
                                onOpenChange(settleOpen)
                            }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (trackingDrag) {
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val next = (animProgress.value + dragAmount / maxTranslatePx).coerceIn(0f, 1f)
                            scope.launch {
                                animProgress.snapTo(next)
                            }
                        }
                    }
                )
            }
    ) {
        // 1. Drawer menu underneath (revealed on the left)
        DrawerMenuContent(
            onQuestionCardClick = onQuestionCardClick,
            onCharacterClick = onCharacterClick,
            onSummaryClick = onSummaryClick,
            onCreditsClick = onCreditsClick,
            onDisplayClick = onDisplayClick,
            onPrivacyClick = onPrivacyClick,
            onLanguageClick = onLanguageClick,
            onSignOutClick = onSignOutClick
        )

        // 2. Pushed & scaled chat panel on top
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    translationX = translateXPx
                    scaleX = scale
                    scaleY = scale
                    clip = progress > 0.005f
                    shape = RoundedCornerShape(cornerRadius)
                }
                .then(
                    if (progress > 0.005f) {
                        Modifier.border(
                            width = 1.dp,
                            color = Color(0xFFE7E8F4),
                            shape = RoundedCornerShape(cornerRadius)
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            content()

            // Tap pushed panel to close drawer when open
            if (progress > 0.5f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onOpenChange(false) }
                        )
                )
            }
        }
    }
}

@Composable
private fun DrawerMenuContent(
    onQuestionCardClick: () -> Unit,
    onCharacterClick: () -> Unit,
    onSummaryClick: () -> Unit,
    onCreditsClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.pt)
        ) {
            // Wordmark slot (respects status bar inset safely)
            Spacer(modifier = Modifier.height(maxOf(statusTop + 28.dp, 82.pt)))
            MiriaWordmark()

            Spacer(modifier = Modifier.height(28.pt))

            // Question of the day card (spec: x 24..246 pt, y 158..212 pt, fill #EDECF1)
            MiriaFeatheredPill(
                color = MiriaColors.QuestionCardFill,
                cornerRadius = 18.pt,
                featherRadius = 6.dp,
                inset = 1.5.dp,
                contentPadding = PaddingValues(horizontal = 16.pt, vertical = 12.pt),
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .width(222.pt)
                    .tactilePress(onClick = onQuestionCardClick)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.pt)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFF6B6A72), fontWeight = FontWeight.Medium)) {
                                append("Question of the day ")
                            }
                            withStyle(SpanStyle(color = Color(0xFF3E3D46), fontWeight = FontWeight.Bold)) {
                                append("+10 C")
                            }
                        },
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.5.sp,
                        letterSpacing = (-0.01).em
                    )
                    Text(
                        text = "30 minutes to spare?",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.015).em,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.pt))

            // Menu rows (52 pt pitch, each routes to its own dedicated screen)
            DrawerRowItem(icon = Icons.Rounded.Person, label = "Character", onClick = onCharacterClick)
            DrawerRowItem(icon = Icons.Outlined.CalendarMonth, label = "Summary", onClick = onSummaryClick)
            DrawerRowItem(icon = Icons.Outlined.Copyright, label = "Credits", onClick = onCreditsClick)
            DrawerRowItem(icon = Icons.Rounded.Tune, label = "Display", onClick = onDisplayClick)
            DrawerRowItem(icon = Icons.Outlined.FrontHand, label = "Privacy", onClick = onPrivacyClick)
            DrawerRowItem(icon = Icons.Outlined.Language, label = "Language", onClick = onLanguageClick)
        }

        // Bottom sign out row (respects navigation bar inset)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 28.pt, bottom = maxOf(navBottom + 20.dp, 44.pt))
                .tactilePress(onClick = onSignOutClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = "Sign out",
                tint = MiriaColors.SignOut,
                modifier = Modifier.size(19.pt)
            )
            Spacer(modifier = Modifier.width(16.pt))
            Text(
                text = "Sign out",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 16.5.sp,
                letterSpacing = (-0.01).em,
                color = MiriaColors.SignOut
            )
        }
    }
}

@Composable
private fun DrawerRowItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .width(220.pt)
            .height(52.pt)
            .tactilePress(onClick = onClick)
            .padding(start = 4.pt),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MiriaColors.DrawerRow,
            modifier = Modifier.size(20.pt)
        )
        Spacer(modifier = Modifier.width(16.pt))
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.5.sp,
            letterSpacing = (-0.015).em,
            color = MiriaColors.DrawerRow
        )
    }
}
