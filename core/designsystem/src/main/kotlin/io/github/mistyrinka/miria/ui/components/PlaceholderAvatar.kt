package io.github.mistyrinka.miria.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import io.github.mistyrinka.miria.ui.theme.MiriaCharacterPalette

/**
 * Original minimalist placeholder companion avatar for Miria.
 * Uses soft atmospheric geometric shapes + true DstIn alpha bottom fade so it dissolves
 * seamlessly into any background gradient, and accepts topHeadroomFraction so the soft
 * aura bleeds behind the status bar with zero horizontal clipping line.
 */
@Composable
fun PlaceholderAvatar(
    palette: MiriaCharacterPalette,
    modifier: Modifier = Modifier,
    cropLeft: Boolean = false,
    fadeBottom: Boolean = true,
    fadeColor: Color = Color.White,
    scale: Float = 1f,
    verticalCenterFraction: Float = if (cropLeft) 0.56f else 0.48f,
    animate: Boolean = true
) {
    val motionEnabled = animate && !LocalInspectionMode.current
    val blink = remember { Animatable(0f) }
    val gazeX = remember { Animatable(0f) }
    val gazeY = remember { Animatable(0f) }
    var touchGaze by remember { mutableStateOf<Offset?>(null) }
    val breath = if (motionEnabled) {
        val transition = rememberInfiniteTransition(label = "avatarBreath")
        val value by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breath"
        )
        value
    } else 0f

    LaunchedEffect(motionEnabled) {
        if (!motionEnabled) return@LaunchedEffect
        var step = 0
        while (true) {
            kotlinx.coroutines.delay(3200L + (step % 4) * 450L)
            blink.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
            blink.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
            step++
        }
    }
    LaunchedEffect(motionEnabled, touchGaze) {
        if (!motionEnabled) return@LaunchedEffect
        val touch = touchGaze
        if (touch != null) {
            gazeX.animateTo(touch.x, tween(420, easing = FastOutSlowInEasing))
            gazeY.animateTo(touch.y, tween(420, easing = FastOutSlowInEasing))
            kotlinx.coroutines.delay(1400)
            touchGaze = null
            return@LaunchedEffect
        }
        val drifts = listOf(0.35f to -0.1f, -0.45f to 0.15f, 0.15f to 0.25f, -0.2f to -0.2f, 0f to 0f)
        var i = 0
        while (true) {
            kotlinx.coroutines.delay(2600)
            val (x, y) = drifts[i % drifts.size]
            gazeX.animateTo(x, tween(900, easing = FastOutSlowInEasing))
            gazeY.animateTo(y, tween(900, easing = FastOutSlowInEasing))
            i++
        }
    }

    Box(
        modifier = modifier.pointerInput(motionEnabled) {
            if (!motionEnabled) return@pointerInput
            detectTapGestures { pos ->
                val nx = ((pos.x / size.width) - 0.5f) * 2f
                val ny = ((pos.y / size.height) - 0.5f) * 2f
                touchGaze = Offset(nx.coerceIn(-1f, 1f), ny.coerceIn(-1f, 1f))
            }
        }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    translationY = breath * 1.6f * density
                }
        ) {
            val blinkAmount = blink.value
            val lookX = gazeX.value
            val lookY = gazeY.value
            val w = size.width
            val h = size.height
            val centerX = if (cropLeft) w * 0.28f else w * 0.50f
            val centerY = h * verticalCenterFraction
            val radius = (minOf(w, h) * 0.36f) * scale

            // Radial aura that reaches alpha 0 strictly inside the canvas on every side.
            val auraCenter = Offset(centerX, centerY - radius * 0.10f)
            val maxAura = minOf(
                auraCenter.x,
                w - auraCenter.x,
                auraCenter.y,
                h - auraCenter.y
            ) * 0.92f
            val auraRadius = minOf(radius * 1.55f, maxAura).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to palette.avatarPrimary.copy(alpha = 0.46f),
                    0.42f to palette.avatarPrimary.copy(alpha = 0.28f),
                    0.72f to palette.avatarPrimary.copy(alpha = 0.10f),
                    1.00f to palette.avatarPrimary.copy(alpha = 0f),
                    center = auraCenter,
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = auraCenter
            )
            val crownCenter = Offset(centerX, centerY - radius * 0.32f)
            val crownMax = minOf(crownCenter.x, w - crownCenter.x, crownCenter.y, h - crownCenter.y) * 0.92f
            val crownRadius = minOf(radius * 1.05f, crownMax).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to palette.avatarPrimary.copy(alpha = 0.55f),
                    0.55f to palette.avatarPrimary.copy(alpha = 0.22f),
                    1.00f to palette.avatarPrimary.copy(alpha = 0f),
                    center = crownCenter,
                    radius = crownRadius
                ),
                radius = crownRadius,
                center = crownCenter
            )

            // Main luminous face orb
            drawSoftCircle(
                center = Offset(centerX, centerY + radius * 0.06f),
                radius = radius * 0.78f,
                color = Color(0xFFFFF8F5),
                blurRadius = radius * 0.18f
            )

            // Warm pastel blush cheeks
            val cheekOffsetX = radius * 0.42f
            val cheekY = centerY + radius * 0.24f
            drawSoftCircle(
                center = Offset(centerX - cheekOffsetX, cheekY),
                radius = radius * 0.26f,
                color = palette.avatarBlush.copy(alpha = 0.62f),
                blurRadius = radius * 0.20f
            )
            drawSoftCircle(
                center = Offset(centerX + cheekOffsetX, cheekY),
                radius = radius * 0.26f,
                color = palette.avatarBlush.copy(alpha = 0.62f),
                blurRadius = radius * 0.20f
            )

            // Minimalist geometric eyes
            val eyeSpacing = radius * 0.36f
            val eyeY = centerY + radius * 0.02f
            val eyeR = radius * 0.145f

            val pupilShiftX = lookX * eyeR * 0.28f
            val pupilShiftY = lookY * eyeR * 0.22f
            listOf(centerX - eyeSpacing, centerX + eyeSpacing).forEach { ex ->
                if (blinkAmount > 0.82f) {
                    drawArc(
                        color = palette.avatarEye,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(ex - eyeR, eyeY - eyeR * 0.35f),
                        size = androidx.compose.ui.geometry.Size(eyeR * 2f, eyeR * 0.9f),
                        style = Stroke(width = (eyeR * 0.28f).coerceAtLeast(2f), cap = StrokeCap.Round)
                    )
                } else {
                    val open = 1f - blinkAmount
                    drawSoftCircle(
                        center = Offset(ex, eyeY),
                        radius = eyeR * 1.18f,
                        color = palette.avatarEye.copy(alpha = 0.28f * open),
                        blurRadius = eyeR * 0.48f
                    )
                    drawOval(
                        brush = Brush.verticalGradient(
                            0.0f to palette.avatarEye,
                            0.68f to palette.avatarEye.copy(alpha = 0.92f),
                            1.0f to palette.avatarPrimary
                        ),
                        topLeft = Offset(ex - eyeR, eyeY - eyeR * open),
                        size = androidx.compose.ui.geometry.Size(eyeR * 2f, eyeR * 2f * open)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f * open),
                        radius = eyeR * 0.30f,
                        center = Offset(ex - eyeR * 0.28f + pupilShiftX, eyeY - eyeR * 0.28f + pupilShiftY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * open),
                        radius = eyeR * 0.14f,
                        center = Offset(ex + eyeR * 0.28f + pupilShiftX, eyeY + eyeR * 0.32f + pupilShiftY)
                    )
                }
            }

            // Gentle minimalist smile arc
            val smileW = radius * 0.20f
            val smileY = centerY + radius * 0.34f
            drawArc(
                color = Color(0xFF9E6B7B).copy(alpha = 0.72f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(centerX - smileW / 2f, smileY - smileW * 0.25f),
                size = androidx.compose.ui.geometry.Size(smileW, smileW * 0.55f),
                style = Stroke(width = (radius * 0.036f).coerceAtLeast(2f), cap = StrokeCap.Round)
            )

            // True transparent vertical alpha mask so the bottom dissolves into any background
            if (fadeBottom) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Black,
                        0.62f to Color.Black,
                        0.90f to Color.Transparent,
                        1.00f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }
}

private fun DrawScope.drawSoftCircle(
    center: Offset,
    radius: Float,
    color: Color,
    blurRadius: Float
) {
    drawIntoCanvas { canvas ->
        val paint = Paint().apply {
            isAntiAlias = true
            this.color = color.toArgb()
            if (blurRadius > 0.5f) {
                maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
        }
        canvas.nativeCanvas.drawCircle(center.x, center.y, radius, paint)
    }
}
