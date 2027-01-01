package io.github.mistyrinka.miria

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SplashStar(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
    val brightness: Float
)

@Composable
internal fun MiriaStartupHandoff(
    ready: Boolean,
    dark: Boolean,
    reducedMotion: Boolean = false
) {
    val inspection = LocalInspectionMode.current
    val visible = remember { mutableStateOf(!inspection) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(ready, inspection) {
        if (inspection) {
            visible.value = false
        } else if (ready && visible.value) {
            // Let the restored screen draw before revealing it.
            withFrameNanos { }
            withFrameNanos { }
            if (!reducedMotion) {
                alpha.animateTo(0f, tween(350, easing = FastOutSlowInEasing))
            }
            visible.value = false
        }
    }

    if (visible.value && !inspection) {
        MiriaStartupSplash(
            dark = dark,
            animate = !reducedMotion,
            modifier = Modifier
                .graphicsLayer { this.alpha = alpha.value }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
        )
    }
}

@Composable
internal fun MiriaStartupSplash(
    dark: Boolean,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val inspection = LocalInspectionMode.current
    val phase = if (animate && !inspection) {
        val transition = rememberInfiniteTransition(label = "startupStars")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
            label = "startupDrift"
        )
        value
    } else 0.2f

    val stars = remember {
        val random = Random(1999)
        List(48) {
            SplashStar(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radius = 0.55f + random.nextFloat() * 0.95f,
                phase = random.nextFloat() * (2f * PI.toFloat()),
                brightness = 0.18f + random.nextFloat() * 0.38f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (dark) Color(0xFF0E1016) else Color(0xFFF7F8FC))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val angle = phase * 2f * PI.toFloat()
            val center = Offset(size.width / 2f, size.height / 2f)
            val glowRadius = size.minDimension * 0.72f

            if (dark) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF34345E).copy(alpha = 0.30f), Color.Transparent),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )
                val secondary = Offset(size.width * 0.82f, size.height * 0.18f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF203450).copy(alpha = 0.23f), Color.Transparent),
                        center = secondary,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = secondary
                )
            } else {
                val drift = Offset(cos(angle) * 12.dp.toPx(), sin(angle) * 10.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFC9DDF7).copy(alpha = 0.42f), Color.Transparent),
                        center = center + drift,
                        radius = glowRadius * 1.15f
                    ),
                    radius = glowRadius * 1.15f,
                    center = center + drift
                )
                val lavender = Offset(size.width * 0.8f, size.height * 0.25f) - drift
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFE2D7F5).copy(alpha = 0.35f), Color.Transparent),
                        center = lavender,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = lavender
                )
            }

            stars.forEachIndexed { index, star ->
                val wave = sin(angle + star.phase)
                val position = Offset(
                    star.x * size.width + cos(angle + star.phase) * 4.dp.toPx(),
                    star.y * size.height + wave * 6.dp.toPx()
                )
                val opacity = (star.brightness * (0.75f + 0.25f * wave)).coerceIn(0f, 1f)
                val color = when {
                    dark && index % 3 == 0 -> Color(0xFFC9C4F5)
                    dark -> Color(0xFFE7EEFF)
                    index % 2 == 0 -> Color(0xFF9CAEDC)
                    else -> Color(0xFFB5A5D8)
                }
                val radius = star.radius.dp.toPx()
                if (index % 7 == 0) {
                    drawCircle(color.copy(alpha = opacity * 0.13f), radius * 3.2f, position)
                }
                drawCircle(
                    color = color.copy(alpha = if (dark) opacity else opacity * 0.55f),
                    radius = radius,
                    center = position
                )
            }
        }

        Image(
            painter = painterResource(io.github.mistyrinka.miria.R.drawable.ic_splash_miria),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(288.dp)
                .graphicsLayer {
                }
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .size(width = 200.dp, height = 80.dp),
            contentAlignment = Alignment.Center
        ) {
            io.github.mistyrinka.miria.ui.components.MiriaDotMatrixWordmark(
                dark = dark,
                dotPitch = 4.6.dp
            )
        }
    }
}
