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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.mistyrinka.miria.core.designsystem.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.components.MiriaFeatheredPill
import io.github.mistyrinka.miria.ui.components.MiriaDotMatrixWordmark
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.MiriaMotion
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import io.github.mistyrinka.miria.ui.theme.pt
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun DrawerHost(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onQuestionCardClick: () -> Unit,
    onNewChatClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onModelsClick: () -> Unit = {},
    onMemoryClick: () -> Unit = {},
    onCharacterClick: () -> Unit,
    onSummaryClick: () -> Unit,
    onCreditsClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
    blurMaterialEnabled: Boolean = true,
    dragProgressOverride: Float? = null,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val maxTranslatePx = with(density) { 264.pt.toPx() }
    val leftEdgeSlopPx = with(density) { 96.dp.toPx() }
    val featherBandPx = with(density) { 32.dp.toPx() }
    val parallaxOffsetPx = with(density) { (-24).dp.toPx() }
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
    val drawerParallaxX = parallaxOffsetPx * (1f - progress)
    val drawerBaseBlur = if (blurMaterialEnabled) ((1f - progress) * 6f).dp else 0.dp
    val drawerAlpha = 0.65f + (0.35f * progress)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .pointerInput(maxTranslatePx, isOpen) {
                var trackingDrag = false
                val velocityTracker = VelocityTracker()

                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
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
        // 1. Drawer menu underneath with subtle parallax (-24 dp -> 0), base blur (6 -> 0 dp),
        //    and progressive gradient blur across the ~32 dp band approaching the pushed chat panel edge
        val isMidDrag = progress in 0.01f..0.98f

        if (isMidDrag && blurMaterialEnabled) {
            // Soft blurred under-layer visible in the ~32 dp progressive leading-edge band
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = drawerParallaxX
                        alpha = drawerAlpha * 0.72f
                    }
                    .blur(10.dp)
            ) {
                DrawerMenuContent(
                    onQuestionCardClick = {},
                    onCharacterClick = {},
                    onSummaryClick = {},
                    onCreditsClick = {},
                    onDisplayClick = {},
                    onPrivacyClick = {},
                    onLanguageClick = {},
                    onSignOutClick = {}
                )
            }
        }

        // Sharp drawer layer masked smoothly to transparent over the ~32 dp band before translateXPx
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = drawerParallaxX
                    alpha = drawerAlpha
                    compositingStrategy = if (isMidDrag) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                }
                .then(if (drawerBaseBlur > 0.2.dp) Modifier.blur(drawerBaseBlur) else Modifier)
                .then(
                    if (isMidDrag) {
                        Modifier.drawWithContent {
                            drawContent()
                            val edgeX = (translateXPx - drawerParallaxX).coerceIn(1f, size.width)
                            val bandStart = (edgeX - featherBandPx).coerceAtLeast(0f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Black,
                                    (bandStart / size.width).coerceIn(0f, 0.99f) to Color.Black,
                                    (edgeX / size.width).coerceIn(0.01f, 1f) to Color.Transparent,
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            DrawerMenuContent(
                onQuestionCardClick = onQuestionCardClick,
                onNewChatClick = onNewChatClick,
                onHistoryClick = onHistoryClick,
                onModelsClick = onModelsClick,
                onMemoryClick = onMemoryClick,
                onCharacterClick = onCharacterClick,
                onSummaryClick = onSummaryClick,
                onCreditsClick = onCreditsClick,
                onDisplayClick = onDisplayClick,
                onPrivacyClick = onPrivacyClick,
                onLanguageClick = onLanguageClick,
                onSignOutClick = onSignOutClick
            )
        }

        // 2. Soft diffuse shadow + white feathered veil right at the pushed panel's leading edge
        if (progress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(42.dp)
                    .offset {
                        IntOffset((translateXPx - with(density) { 30.dp.toPx() }).roundToInt(), 0)
                    }
                    .background(
                        Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.45f to (if (LocalMiriaDark.current) Color(0xFF2A3040).copy(alpha = 0.55f * progress) else Color.White.copy(alpha = 0.55f * progress)),
                            0.78f to Color(0xFF1F2438).copy(alpha = 0.07f * progress),
                            1.00f to Color.Transparent
                        )
                    )
            )
        }

        // 3. Pushed & scaled chat panel on top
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
                            color = if (LocalMiriaDark.current) Color(0x33FFFFFF) else Color(0xFFE7E8F4),
                            shape = RoundedCornerShape(cornerRadius)
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            content()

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
    onNewChatClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onModelsClick: () -> Unit = {},
    onMemoryClick: () -> Unit = {},
    onCharacterClick: () -> Unit,
    onSummaryClick: () -> Unit,
    onCreditsClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val fontFamily = LocalMiriaFontFamily.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.pt)
                .verticalScroll(rememberScrollState())
                .padding(bottom = maxOf(navBottom + 20.dp, 44.pt) + 56.pt)
        ) {
            Spacer(modifier = Modifier.height(maxOf(statusTop + 28.dp, 82.pt)))
            MiriaDotMatrixWordmark()

            Spacer(modifier = Modifier.height(28.pt))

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
                            withStyle(SpanStyle(color = Color(0xFF6B6A72), fontWeight = miriaWeight(FontWeight.Medium))) {
                                append(stringResource(R.string.drawer_qotd_label) + " ")
                            }
                            withStyle(SpanStyle(color = Color(0xFF3E3D46), fontWeight = miriaWeight(FontWeight.Bold))) {
                                append("+10 C")
                            }
                        },
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        letterSpacing = (-0.01).em
                    )
                    Text(
                        text = stringResource(R.string.drawer_qotd_title),
                        fontFamily = fontFamily,
                        fontWeight = miriaWeight(FontWeight.Bold),
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.015).em,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.pt))

            DrawerRowItem(icon = Icons.Outlined.Edit, label = stringResource(R.string.drawer_new_chat), onClick = onNewChatClick)
            DrawerRowItem(icon = Icons.AutoMirrored.Outlined.Chat, label = stringResource(R.string.history_title), onClick = onHistoryClick)
            DrawerRowItem(icon = Icons.Rounded.Tune, label = stringResource(R.string.drawer_models), onClick = onModelsClick)
            DrawerRowItem(icon = Icons.Outlined.AutoAwesome, label = stringResource(R.string.drawer_memory), onClick = onMemoryClick)
            DrawerRowItem(icon = Icons.Rounded.Person, label = stringResource(R.string.drawer_character), onClick = onCharacterClick)
            DrawerRowItem(icon = Icons.Outlined.CalendarMonth, label = stringResource(R.string.drawer_summary), onClick = onSummaryClick)
            DrawerRowItem(icon = Icons.Outlined.BarChart, label = stringResource(R.string.drawer_credits), onClick = onCreditsClick)
            DrawerRowItem(icon = Icons.Rounded.Tune, label = stringResource(R.string.drawer_display), onClick = onDisplayClick)
            DrawerRowItem(icon = Icons.Outlined.FrontHand, label = stringResource(R.string.drawer_privacy), onClick = onPrivacyClick)
            DrawerRowItem(icon = Icons.Outlined.Language, label = stringResource(R.string.drawer_language), onClick = onLanguageClick)
        }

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
                text = stringResource(R.string.drawer_sign_out),
                fontFamily = fontFamily,
                fontWeight = miriaWeight(FontWeight.Medium),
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
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .width(220.pt)
            .height(46.pt)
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
            fontFamily = fontFamily,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            fontSize = 17.5.sp,
            letterSpacing = (-0.015).em,
            color = MiriaColors.DrawerRow
        )
    }
}
