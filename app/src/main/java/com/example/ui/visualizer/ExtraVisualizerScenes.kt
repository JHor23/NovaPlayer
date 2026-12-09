package com.example.ui.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.example.audio.AudioSpectrumFrame
import com.example.ui.model.VisualizerScene
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarlightAmber
import com.example.ui.theme.SupernovaRose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class VisualizerScratchPaths {
    val path = Path()
}

private val SYNTH_SUN_COLORS = listOf(StarlightAmber, Color(0xFFFF5E3A), SupernovaRose)
private val SYNTH_BAR_COLORS = listOf(ElectricCyan.copy(alpha = 0.85f), NovaViolet.copy(alpha = 0.45f))
private val SYNTH_HORIZON_COLORS = listOf(NovaViolet, ElectricCyan, SupernovaRose)
private val PRISM_COLORS = listOf(ElectricCyan, NovaViolet, SupernovaRose, StarlightAmber, AuroraEmerald)
private val PRISM_CENTER_COLORS = listOf(Color.White, ElectricCyan.copy(alpha = 0.65f), Color.Transparent)
private val EMBER_PALETTE = listOf(StarlightAmber, Color(0xFFFF6B35), SupernovaRose)
private val VINYL_LABEL_COLORS = listOf(StarlightAmber, SupernovaRose)

data class EmberParticle(
    var xFrac: Float,
    var yFrac: Float,
    var speed: Float,
    var swayPhase: Float,
    var radiusPx: Float,
    var colorIndex: Int
)

data class RainStream(
    val colIndex: Int,
    var yFrac: Float,
    val speedBias: Float,
    val lengthFrac: Float
)

fun createInitialEmbers(): List<EmberParticle> {
    val rng = Random(8080)
    return List(85) { idx ->
        EmberParticle(
            xFrac = rng.nextFloat(),
            yFrac = rng.nextFloat(),
            speed = 0.14f + rng.nextFloat() * 0.28f,
            swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
            radiusPx = 2f + rng.nextFloat() * 4.2f,
            colorIndex = idx % 3
        )
    }
}

fun createInitialRainStreams(): List<RainStream> {
    val rng = Random(1337)
    return List(36) { idx ->
        RainStream(
            colIndex = idx,
            yFrac = rng.nextFloat(),
            speedBias = 0.55f + rng.nextFloat() * 0.9f,
            lengthFrac = 0.18f + rng.nextFloat() * 0.28f
        )
    }
}

/**
 * Scene 7: "Outrun Grid"
 * 80s Synthwave retro sunset with scanline cutouts, mountain horizon equalizer, and scrolling 3D grid.
 */
fun DrawScope.drawSynthwaveGrid(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f
) {
    val cx = size.width / 2f
    val horizonY = size.height * (centerYBias + 0.04f).coerceIn(0.38f, 0.54f)
    val bass = if (isPlaying) spectrum.bass else 0.08f
    val mid = if (isPlaying) spectrum.mid else 0.06f

    // Warm sunset sky glow
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A082E),
                SupernovaRose.copy(alpha = 0.22f + bass * 0.15f),
                SpaceVoid
            ),
            startY = 0f,
            endY = horizonY
        ),
        size = Size(size.width, horizonY)
    )

    // Retro striped neon sun
    val sunRadius = min(size.width, size.height) * (0.24f + bass * 0.04f)
    val sunCenter = Offset(cx, horizonY - sunRadius * 0.35f)
    drawCircle(
        brush = Brush.verticalGradient(
            colors = SYNTH_SUN_COLORS,
            startY = sunCenter.y - sunRadius,
            endY = sunCenter.y + sunRadius
        ),
        radius = sunRadius,
        center = sunCenter
    )

    // Horizontal scanline cutouts over lower half of the sun
    for (s in 0 until 6) {
        val sliceY = sunCenter.y + s * (sunRadius * 0.15f)
        if (sliceY < horizonY) {
            val sliceH = 2.5f + s * 1.4f
            drawRect(
                color = Color(0xFF140724),
                topLeft = Offset(cx - sunRadius, sliceY),
                size = Size(sunRadius * 2f, sliceH)
            )
        }
    }

    // Mountain / skyline equalizer silhouette along the horizon
    val barCount = 32
    val slotW = size.width / barCount
    val maxPeakH = size.height * 0.22f
    val mountainBrush = Brush.verticalGradient(
        colors = SYNTH_BAR_COLORS,
        startY = horizonY - maxPeakH,
        endY = horizonY
    )
    val barW = (slotW - 2f).coerceAtLeast(2f)
    for (i in 0 until barCount) {
        val energy = if (isPlaying) spectrum.bands[i] else 0.08f + 0.05f * sin(timeSec * 2f + i * 0.4f)
        val peakH = (energy * maxPeakH).coerceAtLeast(4f)
        val x = i * slotW
        drawRect(
            brush = mountainBrush,
            topLeft = Offset(x + 1f, horizonY - peakH),
            size = Size(barW, peakH)
        )
    }

    // Dark ground plane below horizon
    drawRect(
        color = SpaceVoid,
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, size.height - horizonY)
    )

    // Glowing horizon line
    drawLine(
        brush = Brush.horizontalGradient(SYNTH_HORIZON_COLORS),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 3f + bass * 2f
    )

    // Perspective vertical grid lines radiating from vanishing point
    val numRays = 16
    for (i in -numRays / 2..numRays / 2) {
        val norm = i.toFloat() / (numRays / 2)
        val topX = cx + norm * (size.width * 0.12f)
        val bottomX = cx + norm * (size.width * 1.25f)
        drawLine(
            color = NovaViolet.copy(alpha = 0.55f + mid * 0.35f),
            start = Offset(topX, horizonY),
            end = Offset(bottomX, size.height),
            strokeWidth = 1.8f
        )
    }

    // Scrolling horizontal depth lines accelerating with bass
    val hCount = 9
    val scrollOffset = (timeSec * (0.85f + bass * 1.4f)) % 1f
    val groundH = size.height - horizonY
    for (i in 0 until hCount) {
        val t = ((i + scrollOffset) / hCount).coerceIn(0f, 1f)
        val persp = t * t
        val y = horizonY + persp * groundH
        drawLine(
            color = ElectricCyan.copy(alpha = 0.2f + t * 0.65f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.2f + t * 2.4f
        )
    }
}

/**
 * Scene 8: "Neon Matrix"
 * Vertical digital phosphor rain columns cascading at audio-reactive speeds.
 */
fun DrawScope.drawCyberRain(
    spectrum: AudioSpectrumFrame,
    streams: List<RainStream>,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths = VisualizerScratchPaths()
) {
    val cols = streams.size
    val colW = size.width / cols
    val bass = if (isPlaying) spectrum.bass else 0.08f

    // Subtle background digital grid
    for (row in 1..8) {
        val y = size.height * (row / 9f)
        drawLine(
            color = AuroraEmerald.copy(alpha = 0.06f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
    }

    for (stream in streams) {
        val band = if (isPlaying) spectrum.bands[stream.colIndex % 32] else 0.14f
        val x = stream.colIndex * colW + colW * 0.5f
        val headY = (stream.yFrac % 1.2f) * size.height
        val tailLen = size.height * (stream.lengthFrac + band * 0.26f)

        // Segmented glowing trail blocks
        val segments = 10
        val segH = tailLen / segments
        for (s in 0 until segments) {
            val sy = headY - s * segH
            if (sy in -segH..size.height) {
                val fade = (1f - s.toFloat() / segments).coerceIn(0f, 1f)
                val color = when {
                    s == 0 -> Color.White
                    s <= 2 -> ElectricCyan
                    else -> AuroraEmerald
                }
                drawRoundRect(
                    color = color.copy(alpha = fade * (0.45f + band * 0.55f)),
                    topLeft = Offset(x - colW * 0.28f, sy - segH * 0.72f),
                    size = Size((colW * 0.56f).coerceAtLeast(3f), (segH * 0.62f).coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(3f, 3f),
                    blendMode = BlendMode.Screen
                )
            }
        }

        // Bright droplet head halo
        if (headY in 0f..size.height) {
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.35f + bass * 0.45f),
                radius = colW * (0.55f + band * 0.45f),
                center = Offset(x, headY),
                blendMode = BlendMode.Screen
            )
        }
    }

    // Subtle central waveform pulse line across the rain
    val waveCount = spectrum.waveform.size
    val path = scratch.path.apply { rewind() }
    val midY = size.height * centerYBias
    for (i in 0 until waveCount) {
        val wx = (i.toFloat() / (waveCount - 1)) * size.width
        val sample = if (isPlaying) spectrum.waveform[i] else 0.04f * sin(timeSec * 3f + i * 0.3f)
        val wy = midY + sample * size.height * 0.16f
        if (i == 0) path.moveTo(wx, wy) else path.lineTo(wx, wy)
    }
    drawPath(
        path = path,
        color = ElectricCyan.copy(alpha = 0.5f),
        style = Stroke(width = 2.2f, cap = StrokeCap.Round),
        blendMode = BlendMode.Screen
    )
}

/**
 * Scene 9: "Prism Mandala"
 * 8-fold symmetric geometric kaleidoscope with rotating nested crystal polygons.
 */
fun DrawScope.drawPrismKaleidoscope(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths = VisualizerScratchPaths()
) {
    val cx = size.width / 2f
    val cy = size.height * centerYBias
    val usableHeight = if (centerYBias < 0.44f) size.height * 0.68f else size.height
    val maxR = min(size.width, usableHeight) * 0.45f
    val bass = if (isPlaying) spectrum.bass else 0.1f
    val mid = if (isPlaying) spectrum.mid else 0.08f
    val treble = if (isPlaying) spectrum.treble else 0.06f

    val path = scratch.path

    // 5 nested rotating sacred geometry rings
    for (ring in 0 until 5) {
        path.rewind()
        val band = if (isPlaying) spectrum.bands[(ring * 6) % 32] else 0.12f
        val sides = if (ring % 2 == 0) 8 else 6
        val radius = maxR * (0.22f + ring * 0.16f + band * 0.14f + bass * 0.08f)
        val rot = timeSec * (0.35f + ring * 0.14f) * (if (ring % 2 == 0) 1f else -1f)

        for (v in 0..sides) {
            val angle = rot + (v.toFloat() / sides) * (2f * PI.toFloat())
            val px = cx + cos(angle) * radius
            val py = cy + sin(angle) * radius
            if (v == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        val color = PRISM_COLORS[ring % PRISM_COLORS.size]
        drawPath(
            path = path,
            color = color.copy(alpha = 0.25f + band * 0.35f),
            style = Stroke(width = 10f + treble * 8f),
            blendMode = BlendMode.Screen
        )
        drawPath(
            path = path,
            color = color.copy(alpha = 0.92f),
            style = Stroke(width = 2.6f + bass * 1.5f),
            blendMode = BlendMode.Screen
        )
    }

    // 8-fold symmetric petal / diamond spokes
    val folds = 8
    val sideR = maxR * (0.26f + mid * 0.2f)
    val delta = 0.22f
    for (i in 0 until folds) {
        val band = if (isPlaying) spectrum.bands[(i * 4) % 32] else 0.12f
        val angle = (i.toFloat() / folds) * (2f * PI.toFloat()) + timeSec * 0.25f
        val tipR = maxR * (0.55f + band * 0.45f)

        path.rewind()
        path.moveTo(cx, cy)
        path.lineTo(cx + cos(angle - delta) * sideR, cy + sin(angle - delta) * sideR)
        path.lineTo(cx + cos(angle) * tipR, cy + sin(angle) * tipR)
        path.lineTo(cx + cos(angle + delta) * sideR, cy + sin(angle + delta) * sideR)
        path.close()
        drawPath(
            path = path,
            color = if (i % 2 == 0) ElectricCyan.copy(alpha = 0.32f + band * 0.3f)
            else NovaViolet.copy(alpha = 0.32f + band * 0.3f),
            style = Stroke(width = 2.2f),
            blendMode = BlendMode.Screen
        )
    }

    // Crystalline center jewel
    drawCircle(
        brush = Brush.radialGradient(
            colors = PRISM_CENTER_COLORS,
            center = Offset(cx, cy),
            radius = maxR * (0.16f + bass * 0.1f)
        ),
        radius = maxR * (0.16f + bass * 0.1f),
        center = Offset(cx, cy)
    )
}

/**
 * Scene 10: "Ember Storm"
 * Rising glowing fire sparks, warm amber hearth glow, and flickering beat heat waves.
 */
fun DrawScope.drawSolarEmbers(
    spectrum: AudioSpectrumFrame,
    embers: List<EmberParticle>,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f
) {
    val bass = if (isPlaying) spectrum.bass else 0.1f
    val mid = if (isPlaying) spectrum.mid else 0.08f

    // Warm radiant hearth glow at bottom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                StarlightAmber.copy(alpha = 0.38f + bass * 0.38f),
                SupernovaRose.copy(alpha = 0.22f + mid * 0.25f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.96f),
            radius = size.maxDimension * (0.55f + bass * 0.25f)
        ),
        radius = size.maxDimension * (0.55f + bass * 0.25f),
        center = Offset(size.width * 0.5f, size.height * 0.96f),
        blendMode = BlendMode.Screen
    )

    // Rising glowing ember sparks with turbulent horizontal sway
    for (ember in embers) {
        val band = if (isPlaying) spectrum.bands[(ember.colorIndex * 8 + (ember.xFrac * 16).toInt()) % 32] else 0.12f
        val sway = sin(timeSec * 2.4f + ember.swayPhase) * (18f + mid * 28f)
        val px = (ember.xFrac * size.width + sway).coerceIn(0f, size.width)
        val py = ember.yFrac * size.height
        val fade = (ember.yFrac * 1.15f).coerceIn(0.15f, 1f)
        val r = ember.radiusPx * (0.85f + band * 1.25f + bass * 0.5f)
        val color = EMBER_PALETTE[ember.colorIndex]

        // Soft halo
        drawCircle(
            color = color.copy(alpha = fade * 0.28f),
            radius = r * 2.6f,
            center = Offset(px, py),
            blendMode = BlendMode.Screen
        )
        // Bright ember core
        drawCircle(
            color = Color.White.copy(alpha = fade * 0.85f),
            radius = r * 0.65f,
            center = Offset(px, py),
            blendMode = BlendMode.Screen
        )
        // Motion streak tail
        drawLine(
            color = color.copy(alpha = fade * 0.7f),
            start = Offset(px, py),
            end = Offset(px - sway * 0.18f, py + r * (2.5f + bass * 4f)),
            strokeWidth = r * 0.7f,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen
        )
    }

    // Bottom flame spectrum bars
    val barCount = 24
    val barSlot = size.width / barCount
    val barScale = if (centerYBias < 0.44f) 0.14f else 0.20f
    val maxFlameH = size.height * barScale
    val flameBrush = Brush.verticalGradient(
        colors = SYNTH_SUN_COLORS,
        startY = size.height - maxFlameH,
        endY = size.height
    )
    val flameCorner = CornerRadius(6f, 6f)
    val flameW = (barSlot * 0.6f).coerceAtLeast(4f)
    for (i in 0 until barCount) {
        val energy = if (isPlaying) spectrum.bands[(i * 32) / barCount] else 0.08f
        val h = (energy * maxFlameH).coerceAtLeast(6f)
        drawRoundRect(
            brush = flameBrush,
            topLeft = Offset(i * barSlot + barSlot * 0.2f, size.height - h),
            size = Size(flameW, h),
            cornerRadius = flameCorner,
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Scene 11: "Abyssal Sonar"
 * Deep-ocean bioluminescent radar sweep rings and undulating aquatic waveform tendrils.
 */
fun DrawScope.drawOceanSonar(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths = VisualizerScratchPaths()
) {
    val cx = size.width / 2f
    val cy = size.height * centerYBias
    val usableHeight = if (centerYBias < 0.44f) size.height * 0.68f else size.height
    val maxR = min(size.width, usableHeight) * 0.45f
    val bass = if (isPlaying) spectrum.bass else 0.08f
    val treble = if (isPlaying) spectrum.treble else 0.06f

    // Static calibrated sonar rings
    for (ring in 1..4) {
        val r = maxR * (ring / 4f)
        drawCircle(
            color = PulsarCyan.copy(alpha = 0.16f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4f)
        )
    }

    // Expanding pulse sonar ping waves
    for (ping in 0 until 3) {
        val phase = ((timeSec * 0.45f + ping / 3f) % 1f)
        val pingR = maxR * (0.12f + phase * 0.96f)
        val alpha = (1f - phase) * (0.45f + bass * 0.45f)
        drawCircle(
            color = if (ping % 2 == 0) AuroraEmerald.copy(alpha = alpha) else PulsarCyan.copy(alpha = alpha),
            radius = pingR,
            center = Offset(cx, cy),
            style = Stroke(width = 3f + bass * 4f),
            blendMode = BlendMode.Screen
        )
    }

    // Rotating sonar sweep beam
    val sweepAngle = timeSec * 1.15f
    for (trail in 0..8) {
        val a = sweepAngle - trail * 0.055f
        val alpha = ((1f - trail / 9f) * (0.45f + treble * 0.35f)).coerceIn(0f, 1f)
        drawLine(
            color = AuroraEmerald.copy(alpha = alpha),
            start = Offset(cx, cy),
            end = Offset(cx + cos(a) * maxR, cy + sin(a) * maxR),
            strokeWidth = 3f - trail * 0.25f,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen
        )
    }

    // Bioluminescent frequency blips detected around the sonar ring
    for (i in 0 until 24) {
        val band = if (isPlaying) spectrum.bands[(i * 32) / 24] else 0.1f
        if (band > 0.16f || !isPlaying) {
            val angle = (i.toFloat() / 24f) * (2f * PI.toFloat())
            val dist = maxR * (0.28f + band * 0.65f)
            val bx = cx + cos(angle) * dist
            val by = cy + sin(angle) * dist
            drawCircle(
                color = if (i % 3 == 0) ElectricCyan else AuroraEmerald,
                radius = 3f + band * 6f,
                center = Offset(bx, by),
                blendMode = BlendMode.Screen
            )
        }
    }

    // Center aquatic harmonic waveform ring
    val waveCount = spectrum.waveform.size
    val path = scratch.path.apply { rewind() }
    for (i in 0..waveCount) {
        val idx = i % waveCount
        val angle = (idx.toFloat() / waveCount) * (2f * PI.toFloat())
        val sample = if (isPlaying) spectrum.waveform[idx] else 0.05f * sin(timeSec * 3f + idx * 0.4f)
        val r = maxR * (0.34f + sample * 0.18f)
        val x = cx + cos(angle) * r
        val y = cy + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        color = ElectricCyan.copy(alpha = 0.85f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )
}

/**
 * Scene 12: "Lo-Fi Vinyl"
 * Warm spinning analog vinyl disc with reactive concentric grooves and luminous tonearm.
 */
fun DrawScope.drawVinylGrove(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f
) {
    val cx = size.width * 0.47f
    val cy = size.height * (if (centerYBias >= 0.49f) 0.49f else centerYBias)
    val maxHeightR = size.height * (if (centerYBias < 0.44f) 0.28f else 0.36f)
    val discR = min(size.width * 0.36f, maxHeightR)
    val bass = if (isPlaying) spectrum.bass else 0.06f
    val mid = if (isPlaying) spectrum.mid else 0.05f

    // Warm outer ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                StarlightAmber.copy(alpha = 0.25f + bass * 0.28f),
                NovaViolet.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = discR * 1.38f
        ),
        radius = discR * 1.38f,
        center = Offset(cx, cy)
    )

    // Vinyl disc body
    drawCircle(
        color = Color(0xFF0E101C),
        radius = discR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = StarlightAmber.copy(alpha = 0.45f + bass * 0.35f),
        radius = discR,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5f)
    )

    // Spinning specular sheen arc + concentric audio-reactive grooves
    val spinAngle = timeSec * (if (isPlaying) 1.6f else 0.25f)
    for (g in 1..9) {
        val grooveFrac = 0.34f + g * 0.068f
        val band = if (isPlaying) spectrum.bands[(g * 3) % 32] else 0.05f
        val grooveR = discR * (grooveFrac + band * 0.015f)
        drawCircle(
            color = if (g % 2 == 0) StarlightAmber.copy(alpha = 0.14f + band * 0.26f)
            else NovaViolet.copy(alpha = 0.14f + band * 0.22f),
            radius = grooveR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f + band * 2f)
        )
    }

    // Rotating vinyl reflection markers
    for (m in 0 until 2) {
        val a = spinAngle + m * PI.toFloat()
        drawLine(
            color = Color.White.copy(alpha = 0.22f + mid * 0.25f),
            start = Offset(cx + cos(a) * discR * 0.4f, cy + sin(a) * discR * 0.4f),
            end = Offset(cx + cos(a) * discR * 0.92f, cy + sin(a) * discR * 0.92f),
            strokeWidth = 6f,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen
        )
    }

    // Center record label
    val labelR = discR * 0.30f
    drawCircle(
        brush = Brush.linearGradient(VINYL_LABEL_COLORS),
        radius = labelR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = SpaceVoid,
        radius = discR * 0.05f,
        center = Offset(cx, cy)
    )

    // Minimalist glowing tonearm on right side
    val pivot = Offset(cx + discR * 1.05f, cy - discR * 0.72f)
    val armAngle = 1.98f + (if (isPlaying) sin(timeSec * 2.5f) * 0.02f + bass * 0.04f else -0.18f)
    val armLen = discR * 1.08f
    val stylus = Offset(pivot.x + cos(armAngle) * armLen, pivot.y + sin(armAngle) * armLen)

    drawCircle(color = Color(0xFF283154), radius = 14f, center = pivot)
    drawLine(
        color = Color(0xFFCBD5E1),
        start = pivot,
        end = stylus,
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = StarlightAmber,
        radius = 5f + bass * 4f,
        center = stylus
    )
}

/**
 * Static/crisp procedural thumbnail art for the Scenes grid cards when no raster drawable is used.
 */
@Composable
fun SceneThumbnailArtwork(
    scene: VisualizerScene,
    modifier: Modifier = Modifier
) {
    val staticSpectrum = remember {
        AudioSpectrumFrame(
            bands = FloatArray(32) { idx ->
                0.35f + 0.45f * kotlin.math.abs(sin(idx * 0.42f))
            },
            waveform = FloatArray(64) { idx ->
                0.45f * sin(idx * 0.32f)
            },
            bass = 0.55f,
            mid = 0.48f,
            treble = 0.42f,
            peak = 0.75f,
            isActive = true
        )
    }
    val scratch = remember { VisualizerScratchPaths() }
    val staticEmbers = remember(scene.id) {
        if (scene.id == "solar_embers") createInitialEmbers() else emptyList()
    }
    val staticRain = remember(scene.id) {
        if (scene.id == "cyber_rain") createInitialRainStreams() else emptyList()
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        drawRect(color = SpaceVoid)
        when (scene.id) {
            "synthwave_grid" -> drawSynthwaveGrid(staticSpectrum, 1.4f, true, 0.50f)
            "cyber_rain" -> drawCyberRain(staticSpectrum, staticRain, 1.4f, true, 0.50f, scratch)
            "prism_kaleidoscope" -> drawPrismKaleidoscope(staticSpectrum, 1.4f, true, 0.50f, scratch)
            "solar_embers" -> drawSolarEmbers(staticSpectrum, staticEmbers, 1.4f, true, 0.50f)
            "ocean_sonar" -> drawOceanSonar(staticSpectrum, 1.4f, true, 0.50f, scratch)
            "vinyl_groove" -> drawVinylGrove(staticSpectrum, 1.4f, true, 0.50f)
        }
    }
}
