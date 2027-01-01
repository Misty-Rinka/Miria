package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal class ChatTopCapture {
    val picture = android.graphics.Picture()
    var recorded by mutableStateOf(false)
    var revision by mutableIntStateOf(0)

    fun record(scope: ContentDrawScope, block: () -> Unit) {
        val original = scope.drawContext.canvas
        val canvas = picture.beginRecording(
            scope.size.width.toInt().coerceAtLeast(1),
            scope.size.height.toInt().coerceAtLeast(1)
        )
        try {
            scope.drawContext.canvas = Canvas(canvas)
            block()
        } finally {
            scope.drawContext.canvas = original
            picture.endRecording()
        }
        if (!recorded) recorded = true
        revision++
    }
}

@Composable
internal fun ChatTopBlur(
    capture: ChatTopCapture,
    translateY: Float,
    modifier: Modifier = Modifier
) {
    Box(modifier.clipToBounds()) {
        listOf(4.dp to 1f, 12.dp to 0.65f).forEach { (radius, end) ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                (end * 0.45f) to Color.Black.copy(alpha = 0.85f),
                                end to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                Canvas(Modifier.fillMaxSize().chatBlur(radius)) {
                    @Suppress("UNUSED_VARIABLE")
                    val revision = capture.revision
                    if (capture.recorded) {
                        val canvas = drawContext.canvas.nativeCanvas
                        val saved = canvas.save()
                        try {
                            canvas.translate(0f, translateY)
                            canvas.drawPicture(capture.picture)
                        } catch (_: Exception) {
                            // The opaque veil remains effective if capturing is unavailable.
                        } finally {
                            canvas.restoreToCount(saved)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.chatBlur(radius: Dp): Modifier =
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        graphicsLayer {
            val px = radius.toPx()
            renderEffect = android.graphics.RenderEffect
                .createBlurEffect(px, px, android.graphics.Shader.TileMode.DECAL)
                .asComposeRenderEffect()
        }
    } else {
        this
    }
