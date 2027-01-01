package io.github.mistyrinka.miria.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.FrontHand
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun DrawerHost(
    isOpen: Boolean,
    onClose: () -> Unit,
    onQuestionCardClick: () -> Unit,
    onCharacterClick: () -> Unit,
    onSummaryClick: () -> Unit,
    onCallDemoClick: () -> Unit,
    onBrowserDemoClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isOpen) MiriaMotion.DRAWER_OPEN_MS else MiriaMotion.DRAWER_CLOSE_MS,
            easing = MiriaMotion.Easing
        ),
        label = "drawerProgress"
    )

    val density = LocalDensity.current
    val translateXPx = with(density) { 264.pt.toPx() } * progress
    val scale = 1f - (0.15f * progress) // 1.0 -> 0.85
    val cornerRadius = (82f * progress).pt

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 1. Drawer menu underneath (revealed on the left)
        DrawerMenuContent(
            onQuestionCardClick = onQuestionCardClick,
            onCharacterClick = onCharacterClick,
            onSummaryClick = onSummaryClick,
            onCreditsClick = onBrowserDemoClick,
            onDisplayClick = onCallDemoClick,
            onPrivacyClick = onClose,
            onLanguageClick = onClose,
            onSignOutClick = onClose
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
                    clip = progress > 0.01f
                    shape = RoundedCornerShape(cornerRadius)
                }
                .then(
                    if (progress > 0.01f) {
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

            // Tap pushed panel to close drawer
            if (isOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClose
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
            // Wordmark slot (spec: x 24..138 pt, y 84..128 pt)
            Spacer(modifier = Modifier.height(82.pt))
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
                            withStyle(SpanStyle(color = Color(0xFF6B6A72), fontWeight = FontWeight.Normal)) {
                                append("Question of the day ")
                            }
                            withStyle(SpanStyle(color = Color(0xFF45444D), fontWeight = FontWeight.SemiBold)) {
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
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.015).em,
                        color = MiriaColors.BodyDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.pt))

            // Menu rows (52 pt pitch, icon x ~28, label x ~63)
            DrawerRowItem(icon = Icons.Rounded.Person, label = "Character", onClick = onCharacterClick)
            DrawerRowItem(icon = Icons.Outlined.CalendarMonth, label = "Summary", onClick = onSummaryClick)
            DrawerRowItem(icon = Icons.Outlined.Copyright, label = "Credits", onClick = onCreditsClick)
            DrawerRowItem(icon = Icons.Rounded.Tune, label = "Display", onClick = onDisplayClick)
            DrawerRowItem(icon = Icons.Outlined.FrontHand, label = "Privacy", onClick = onPrivacyClick)
            DrawerRowItem(icon = Icons.Outlined.Language, label = "Language", onClick = onLanguageClick)
        }

        // Bottom sign out row (spec: y 792..808 pt, gray #515053)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 28.pt, bottom = 44.pt)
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
                fontWeight = FontWeight.Normal,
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
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            letterSpacing = (-0.015).em,
            color = MiriaColors.DrawerRow
        )
    }
}
