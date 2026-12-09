package com.example.ui.visualizer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class BackgroundStar(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val phaseOffset: Float,
    val twinkleSpeed: Float,
    val tint: Color
)

@Composable
fun StarfieldBackground(
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(42095)
        List(75) { idx ->
            val tint = when {
                idx % 9 == 0 -> PulsarCyan
                idx % 11 == 0 -> NovaViolet
                else -> Color.White
            }
            BackgroundStar(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radius = 0.8f + rng.nextFloat() * 1.8f,
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                twinkleSpeed = 1f + rng.nextFloat() * 2.5f,
                tint = tint
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "starfield")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_phase"
    )

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val center1 = Offset(size.width * 0.18f, size.height * 0.2f)
                val radius1 = size.maxDimension * 0.55f
                val nebula1 = Brush.radialGradient(
                    colors = listOf(NovaViolet.copy(alpha = 0.08f), Color.Transparent),
                    center = center1,
                    radius = radius1
                )

                val center2 = Offset(size.width * 0.85f, size.height * 0.72f)
                val radius2 = size.maxDimension * 0.5f
                val nebula2 = Brush.radialGradient(
                    colors = listOf(PulsarCyan.copy(alpha = 0.06f), Color.Transparent),
                    center = center2,
                    radius = radius2
                )

                onDrawBehind {
                    drawRect(color = SpaceVoid)
                    drawCircle(brush = nebula1, radius = radius1, center = center1)
                    drawCircle(brush = nebula2, radius = radius2, center = center2)

                    for (star in stars) {
                        val alpha = 0.18f + 0.55f * (0.5f + 0.5f * sin(phase * star.twinkleSpeed + star.phaseOffset))
                        drawCircle(
                            color = star.tint.copy(alpha = alpha),
                            radius = star.radius,
                            center = Offset(star.xFraction * size.width, star.yFraction * size.height)
                        )
                    }
                }
            }
    )
}
