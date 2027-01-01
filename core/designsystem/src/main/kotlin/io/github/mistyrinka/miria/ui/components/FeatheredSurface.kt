package io.github.mistyrinka.miria.ui.components

import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark

import io.github.mistyrinka.miria.ui.theme.buttonAccent

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.ui.theme.MiriaColors

/**
 * Restrained, physically plausible press feedback: subtle scale down to 0.968 with critically damped spring.
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "tactileScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Draws a soft feathered rounded-rect fill (6–8 pt soft outer glow/feather, no hard shadow)
 * using Android Canvas BlurMaskFilter so it renders identically on API 31+ devices and JVM screenshot tests.
 */
fun Modifier.featheredBackground(
    color: Color,
    cornerRadius: Dp = 999.dp,
    featherRadius: Dp = 6.dp,
    inset: Dp = 2.dp
): Modifier = this.drawBehind {
    val featherPx = featherRadius.toPx().coerceAtLeast(1f)
    val insetPx = inset.toPx()
    val radiusPx = if (cornerRadius >= 500.dp) {
        (size.minDimension - insetPx * 2f) / 2f
    } else {
        cornerRadius.toPx()
    }
    drawIntoCanvas { canvas ->
        val paint = Paint().apply {
            isAntiAlias = true
            this.color = color.toArgb()
            maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.drawRoundRect(
            insetPx,
            insetPx,
            size.width - insetPx,
            size.height - insetPx,
            radiusPx,
            radiusPx,
            paint
        )
    }
}

@Composable
fun MiriaFeatheredPill(
    color: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 999.dp,
    featherRadius: Dp = 5.5.dp,
    inset: Dp = 1.5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .featheredBackground(
                color = color,
                cornerRadius = cornerRadius,
                featherRadius = featherRadius,
                inset = inset
            )
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Clean original wordmark for Miria (no dot-matrix branding from source app).
 */
@Composable
fun MiriaWordmark(
    modifier: Modifier = Modifier,
    color: Color = MiriaColors.BodyDark
) {
    Text(
        text = "Miria",
        modifier = modifier,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        letterSpacing = (-0.035).em,
        color = color
    )
}

/**
 * Soft, theme-tinted primary action button matching the Character picker's "Done" pill:
 * a feathered pastel [accentPill] surface with dark label text instead of a solid black fill.
 */
@Composable
fun MiriaSoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 15.5.sp,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val palette = io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette.current
    val fontFamily = io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily.current
    MiriaFeatheredPill(
        color = if (enabled) palette.buttonAccent
            else if (LocalMiriaDark.current) Color(0xFF252936)
            else palette.buttonAccent.copy(alpha = 0.45f),
        cornerRadius = 26.dp,
        featherRadius = 7.dp,
        inset = 2.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier
            .height(height)
            .tactilePress(enabled = enabled, onClick = onClick)
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                fontFamily = fontFamily,
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold,
                color = if (LocalMiriaDark.current) {
                        if (enabled) Color.White else Color(0xFFB8C0D0)
                    } else if (enabled) MiriaColors.BodyDark else MiriaColors.BodyDark.copy(alpha = 0.45f),
                maxLines = 1
            )
        }
    }
}
