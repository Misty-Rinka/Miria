package io.github.mistyrinka.miria.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
    verticalCenterFraction: Float = if (cropLeft) 0.56f else 0.48f
) {
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val w = size.width
            val h = size.height
            val centerX = if (cropLeft) w * 0.28f else w * 0.50f
            val centerY = h * verticalCenterFraction
            val radius = (minOf(w, h) * 0.36f) * scale

            // Soft outer aura glow extending freely into top status bar area
            drawSoftCircle(
                center = Offset(centerX, centerY - radius * 0.14f),
                radius = radius * 1.24f,
                color = palette.avatarPrimary.copy(alpha = 0.50f),
                blurRadius = radius * 0.38f
            )

            // Soft crown / hair-like atmospheric halo
            drawSoftCircle(
                center = Offset(centerX, centerY - radius * 0.38f),
                radius = radius * 0.92f,
                color = palette.avatarPrimary.copy(alpha = 0.66f),
                blurRadius = radius * 0.28f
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

            listOf(centerX - eyeSpacing, centerX + eyeSpacing).forEach { ex ->
                drawSoftCircle(
                    center = Offset(ex, eyeY),
                    radius = eyeR * 1.18f,
                    color = palette.avatarEye.copy(alpha = 0.28f),
                    blurRadius = eyeR * 0.48f
                )
                drawCircle(
                    brush = Brush.verticalGradient(
                        0.0f to palette.avatarEye,
                        0.68f to palette.avatarEye.copy(alpha = 0.92f),
                        1.0f to palette.avatarPrimary
                    ),
                    radius = eyeR,
                    center = Offset(ex, eyeY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = eyeR * 0.30f,
                    center = Offset(ex - eyeR * 0.28f, eyeY - eyeR * 0.28f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = eyeR * 0.14f,
                    center = Offset(ex + eyeR * 0.28f, eyeY + eyeR * 0.32f)
                )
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
