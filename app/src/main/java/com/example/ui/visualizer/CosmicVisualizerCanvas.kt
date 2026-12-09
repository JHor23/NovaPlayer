package com.example.ui.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import kotlinx.coroutines.delay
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

private data class WarpStar(
    var angle: Float,
    var depth: Float,
    var speedBias: Float,
    var colorIndex: Int
)

private data class GalaxyParticle(
    val arm: Int,
    val distFrac: Float,
    val angleOffset: Float,
    val sizePx: Float,
    val bandIndex: Int
)

private val ALCHEMY_COLORS = listOf(NovaViolet, ElectricCyan, SupernovaRose)
private val PULSAR_HORIZON_COLORS = listOf(Color.Transparent, PulsarCyan, NovaViolet, Color.Transparent)
private val PULSAR_BAR_COLORS = listOf(ElectricCyan, PulsarCyan, NovaViolet)
private val NEBULA_RIBBON_COLORS = listOf(AuroraEmerald, PulsarCyan, NovaViolet, StarlightAmber)
private val WARP_PALETTE = listOf(Color.White, ElectricCyan, StarlightAmber)

@Composable
fun CosmicVisualizerCanvas(
    scene: VisualizerScene,
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    modifier: Modifier = Modifier
) {
    var timeSec by remember { mutableFloatStateOf(0f) }
    val peakHold = remember { FloatArray(32) }
    val scratch = remember { VisualizerScratchPaths() }

    val warpStars = remember {
        val rng = Random(2004)
        List(110) { idx ->
            WarpStar(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                depth = 0.05f + rng.nextFloat() * 0.95f,
                speedBias = 0.6f + rng.nextFloat() * 0.9f,
                colorIndex = idx % 3
            )
        }
    }

    val galaxyParticles = remember {
        val rng = Random(7795)
        List(140) { idx ->
            GalaxyParticle(
                arm = idx % 2,
                distFrac = 0.08f + rng.nextFloat() * 0.88f,
                angleOffset = (rng.nextFloat() - 0.5f) * 0.55f,
                sizePx = 1.6f + rng.nextFloat() * 3.2f,
                bandIndex = (idx % 32)
            )
        }
    }

    val embers = remember { createInitialEmbers() }
    val rainStreams = remember { createInitialRainStreams() }

    // Smoothly advance frame clock at display refresh rate when playing, gentle idle pace when paused
    var lastFrameNanos by remember { mutableStateOf(0L) }
    LaunchedEffect(isPlaying) {
        lastFrameNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastFrameNanos == 0L) 0.016f
                else ((nanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
                lastFrameNanos = nanos

                val speedMultiplier = if (isPlaying) 1f + spectrum.bass * 1.4f else 0.28f
                timeSec += dt * speedMultiplier

                // Update Warp starfield depths
                val warpStep = dt * (if (isPlaying) 0.35f + spectrum.bass * 1.6f + spectrum.peak * 0.5f else 0.08f)
                for (star in warpStars) {
                    star.depth -= warpStep * star.speedBias
                    if (star.depth <= 0.02f) {
                        star.depth = 1.0f
                    }
                }

                // Update rising embers
                val emberStep = dt * (if (isPlaying) 0.9f + spectrum.bass * 1.8f else 0.35f)
                for (ember in embers) {
                    ember.yFrac -= ember.speed * emberStep
                    if (ember.yFrac < -0.05f) {
                        ember.yFrac = 1.04f
                    }
                }

                // Update cyber rain drops
                val rainStep = dt * (if (isPlaying) 0.55f + spectrum.bass * 1.15f else 0.18f)
                for (stream in rainStreams) {
                    stream.yFrac += stream.speedBias * rainStep
                    if (stream.yFrac > 1.25f) {
                        stream.yFrac = -0.1f
                    }
                }

                // Update peak-hold dots for Pulsar Scope
                for (i in 0 until 32) {
                    val v = spectrum.bands.getOrElse(i) { 0f }
                    if (v >= peakHold[i]) {
                        peakHold[i] = v
                    } else {
                        peakHold[i] = (peakHold[i] - dt * 0.55f).coerceAtLeast(0f)
                    }
                }
            }
            if (!isPlaying) {
                delay(32L)
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val clampedBias = centerYBias.coerceIn(0.32f, 0.55f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    scene.primaryColor.copy(alpha = if (isPlaying) 0.14f + spectrum.bass * 0.16f else 0.07f),
                    SpaceVoid
                ),
                center = Offset(size.width / 2f, size.height * clampedBias),
                radius = size.maxDimension * 0.72f
            )
        )

        when (scene.id) {
            "supernova_burst" -> drawSupernovaBurst(spectrum, timeSec, isPlaying, clampedBias, scratch)
            "alchemy_orbit" -> drawAlchemyOrbit(spectrum, timeSec, isPlaying, clampedBias, scratch)
            "pulsar_scope" -> drawPulsarScope(spectrum, peakHold, timeSec, isPlaying, clampedBias, scratch)
            "nebula_drift" -> drawNebulaDrift(spectrum, timeSec, isPlaying, clampedBias, scratch)
            "warp_starfield" -> drawWarpStarfield(spectrum, warpStars, timeSec, isPlaying, clampedBias)
            "galaxy_horizon" -> drawGalaxyHorizon(spectrum, galaxyParticles, timeSec, isPlaying, clampedBias)
            "synthwave_grid" -> drawSynthwaveGrid(spectrum, timeSec, isPlaying, clampedBias)
            "cyber_rain" -> drawCyberRain(spectrum, rainStreams, timeSec, isPlaying, clampedBias, scratch)
            "prism_kaleidoscope" -> drawPrismKaleidoscope(spectrum, timeSec, isPlaying, clampedBias, scratch)
            "solar_embers" -> drawSolarEmbers(spectrum, embers, timeSec, isPlaying, clampedBias)
            "ocean_sonar" -> drawOceanSonar(spectrum, timeSec, isPlaying, clampedBias, scratch)
            "vinyl_groove" -> drawVinylGrove(spectrum, timeSec, isPlaying, clampedBias)
            else -> drawSupernovaBurst(spectrum, timeSec, isPlaying, clampedBias, scratch)
        }
    }
}

/**
 * Scene 1: Iconic 2000s Windows Media Player "Supernova Burst"
 * Radial starburst spikes + glowing plasma core + distorted oscillating oscilloscope ring.
 */
private fun DrawScope.drawSupernovaBurst(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths
) {
    val cx = size.width / 2f
    val cy = size.height * centerYBias
    val usableHeight = if (centerYBias < 0.44f) size.height * 0.66f else size.height
    val maxR = min(size.width, usableHeight) * 0.48f
    val bass = if (isPlaying) spectrum.bass else 0.08f + 0.04f * sin(timeSec * 2f)
    val mid = if (isPlaying) spectrum.mid else 0.06f

    // Deep crimson-magenta volumetric halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.52f + bass * 0.35f),
                SupernovaRose.copy(alpha = 0.48f + bass * 0.32f),
                NovaViolet.copy(alpha = 0.22f + mid * 0.2f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = maxR * (0.95f + bass * 0.35f)
        ),
        radius = maxR * (0.95f + bass * 0.35f),
        center = Offset(cx, cy)
    )

    // 96 radial plasma spikes bursting outward like WMP 2000s Ambience/Battery
    val rayCount = 96
    for (i in 0 until rayCount) {
        val bandIdx = (i * 32 / rayCount) % 32
        val energy = if (isPlaying) spectrum.bands[bandIdx] else 0.12f + 0.06f * sin(timeSec * 2f + i * 0.3f)
        val angle = (i.toFloat() / rayCount) * (2f * PI.toFloat()) + timeSec * 0.12f
        val innerR = maxR * (0.14f + 0.05f * sin(timeSec * 3f + i))
        val outerR = maxR * (0.36f + energy * 0.72f + bass * 0.18f)

        val start = Offset(cx + cos(angle) * innerR, cy + sin(angle) * innerR)
        val end = Offset(cx + cos(angle) * outerR, cy + sin(angle) * outerR)

        val rayColor = when {
            i % 4 == 0 -> Color.White.copy(alpha = 0.45f + energy * 0.45f)
            i % 2 == 0 -> SupernovaRose.copy(alpha = 0.55f + energy * 0.4f)
            else -> NovaViolet.copy(alpha = 0.45f + energy * 0.4f)
        }
        drawLine(
            color = rayColor,
            start = start,
            end = end,
            strokeWidth = 2.2f + energy * 4.5f,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen
        )
    }

    // Iconic WMP 2000s oscillating oval oscilloscope ring around the burst
    val waveCount = spectrum.waveform.size
    val ringPath = scratch.path.apply { rewind() }
    val orbitRadiusX = maxR * (0.48f + bass * 0.14f)
    val orbitRadiusY = maxR * (0.64f + mid * 0.12f)
    for (i in 0..waveCount) {
        val idx = i % waveCount
        val angle = (idx.toFloat() / waveCount) * (2f * PI.toFloat()) + timeSec * 0.35f
        val sample = if (isPlaying) spectrum.waveform[idx] else 0.04f * sin(timeSec * 3f + idx * 0.4f)
        val wobble = 1f + sample * 0.28f
        val x = cx + cos(angle) * orbitRadiusX * wobble
        val y = cy + sin(angle) * orbitRadiusY * wobble
        if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
    }
    ringPath.close()
    drawPath(
        path = ringPath,
        color = Color.White.copy(alpha = 0.85f),
        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
    )

    // Secondary vertical twin-oscilloscope spine inside the ring
    val spinePath = scratch.path.apply { rewind() }
    for (i in 0 until waveCount) {
        val t = i.toFloat() / (waveCount - 1)
        val y = cy - orbitRadiusY * 0.82f + t * (orbitRadiusY * 1.64f)
        val sample = if (isPlaying) spectrum.waveform[i] else 0.05f * sin(timeSec * 4f + i * 0.5f)
        val x = cx + sample * maxR * 0.32f + sin(t * PI.toFloat() * 4f + timeSec * 4f) * 10f
        if (i == 0) spinePath.moveTo(x, y) else spinePath.lineTo(x, y)
    }
    drawPath(
        path = spinePath,
        color = Color(0xFFFFD6E0).copy(alpha = 0.85f),
        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
    )

    // Radiant white-hot core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                SupernovaRose.copy(alpha = 0.65f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = maxR * (0.2f + bass * 0.12f)
        ),
        radius = maxR * (0.2f + bass * 0.12f),
        center = Offset(cx, cy)
    )
}

/**
 * Scene 2: WMP 2000s "Alchemy Orbit"
 * Swirling harmonic plasma ribbons and luminous Lissajous rings.
 */
private fun DrawScope.drawAlchemyOrbit(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths
) {
    val cx = size.width / 2f
    val cy = size.height * centerYBias
    val usableHeight = if (centerYBias < 0.44f) size.height * 0.68f else size.height
    val maxR = min(size.width, usableHeight) * 0.43f
    val bass = if (isPlaying) spectrum.bass else 0.1f
    val treble = if (isPlaying) spectrum.treble else 0.08f

    val path = scratch.path
    for (layer in 0..2) {
        path.rewind()
        val points = 90
        val layerFreq = 2f + layer
        val rot = timeSec * (0.45f + layer * 0.22f) * (if (layer % 2 == 0) 1f else -1f)

        for (i in 0..points) {
            val idx = i % points
            val theta = (idx.toFloat() / points) * (2f * PI.toFloat())
            val waveIdx = (idx * spectrum.waveform.size / points).coerceIn(0, spectrum.waveform.lastIndex)
            val bandIdx = (idx * 32 / points).coerceIn(0, 31)
            val waveVal = if (isPlaying) spectrum.waveform[waveIdx] else 0.05f * sin(timeSec * 2f + idx)
            val bandVal = if (isPlaying) spectrum.bands[bandIdx] else 0.12f

            val r = maxR * (0.48f + 0.16f * layer + 0.22f * sin(theta * layerFreq + rot) + bandVal * 0.28f + waveVal * 0.18f)
            val x = cx + cos(theta + rot * 0.5f) * r
            val y = cy + sin(theta + rot * 0.5f) * r * (0.78f + 0.15f * cos(timeSec + layer))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val layerColor = ALCHEMY_COLORS[layer]
        drawPath(
            path = path,
            color = layerColor.copy(alpha = 0.26f + bass * 0.25f),
            style = Stroke(width = 14f + treble * 10f),
            blendMode = BlendMode.Screen
        )
        drawPath(
            path = path,
            color = layerColor.copy(alpha = 0.9f),
            style = Stroke(width = 3f + bass * 2f),
            blendMode = BlendMode.Screen
        )
    }

    // Orbiting energy node particles
    for (i in 0 until 12) {
        val band = if (isPlaying) spectrum.bands[(i * 2) % 32] else 0.15f
        val angle = timeSec * 1.1f + i * (2f * PI.toFloat() / 12f)
        val r = maxR * (0.35f + band * 0.6f)
        val px = cx + cos(angle) * r
        val py = cy + sin(angle) * r
        drawCircle(
            color = if (i % 2 == 0) ElectricCyan else StarlightAmber,
            radius = 3.5f + band * 6f,
            center = Offset(px, py),
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Scene 3: WMP 2000s "Pulsar Scope"
 * Twin-trace phosphor oscilloscope + mirrored horizon spectrum bars with peak-hold dots.
 */
private fun DrawScope.drawPulsarScope(
    spectrum: AudioSpectrumFrame,
    peakHold: FloatArray,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths
) {
    val barCount = 32
    val paddingX = size.width * 0.06f
    val usableW = size.width - paddingX * 2f
    val slotW = usableW / barCount
    val barW = (slotW * 0.64f).coerceAtLeast(3f)
    val horizonY = size.height * (centerYBias + 0.11f).coerceIn(0.46f, 0.62f)
    val maxBarH = size.height * (if (centerYBias < 0.44f) 0.24f else 0.32f)

    // Horizon glow line
    drawLine(
        brush = Brush.horizontalGradient(PULSAR_HORIZON_COLORS),
        start = Offset(paddingX, horizonY),
        end = Offset(size.width - paddingX, horizonY),
        strokeWidth = 2f
    )

    val barBrush = Brush.verticalGradient(
        colors = PULSAR_BAR_COLORS,
        startY = horizonY - maxBarH,
        endY = horizonY
    )
    val barCorner = CornerRadius(barW / 2f, barW / 2f)
    val reflectionColor = NovaViolet.copy(alpha = 0.25f)
    val peakDotRadius = (barW * 0.36f).coerceIn(2f, 4.5f)

    for (i in 0 until barCount) {
        val raw = if (isPlaying) spectrum.bands[i] else 0.08f + 0.05f * sin(timeSec * 2.5f + i * 0.35f)
        val barH = (raw * maxBarH).coerceAtLeast(4f)
        val x = paddingX + i * slotW + (slotW - barW) / 2f

        // Upper spectrum bar
        drawRoundRect(
            brush = barBrush,
            topLeft = Offset(x, horizonY - barH),
            size = Size(barW, barH),
            cornerRadius = barCorner
        )

        // Subtle mirrored reflection below horizon
        drawRoundRect(
            color = reflectionColor,
            topLeft = Offset(x, horizonY + 3f),
            size = Size(barW, barH * 0.38f),
            cornerRadius = barCorner
        )

        // Falling peak-hold star dot
        val peakY = horizonY - (peakHold[i] * maxBarH).coerceAtLeast(6f) - 6f
        drawCircle(
            color = StarlightAmber,
            radius = peakDotRadius,
            center = Offset(x + barW / 2f, peakY)
        )
    }

    // Upper floating twin-trace phosphor oscilloscope
    val scopeCy = size.height * (centerYBias - 0.22f).coerceIn(0.16f, 0.26f)
    val scopeAmp = size.height * (if (centerYBias < 0.44f) 0.09f else 0.12f)
    val waveCount = spectrum.waveform.size
    val scopePath = scratch.path.apply { rewind() }
    for (i in 0 until waveCount) {
        val x = paddingX + (i.toFloat() / (waveCount - 1)) * usableW
        val sample = if (isPlaying) spectrum.waveform[i] else 0.07f * sin(timeSec * 3.5f + i * 0.28f)
        val y = scopeCy + sample * scopeAmp
        if (i == 0) scopePath.moveTo(x, y) else scopePath.lineTo(x, y)
    }
    drawPath(
        path = scopePath,
        color = AuroraEmerald.copy(alpha = 0.28f),
        style = Stroke(width = 10f, cap = StrokeCap.Round),
        blendMode = BlendMode.Screen
    )
    drawPath(
        path = scopePath,
        color = ElectricCyan,
        style = Stroke(width = 2.8f, cap = StrokeCap.Round)
    )
}

/**
 * Scene 4: "Nebula Drift"
 * Volumetric aurora wave clouds & pulsing cosmic stardust.
 */
private fun DrawScope.drawNebulaDrift(
    spectrum: AudioSpectrumFrame,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f,
    scratch: VisualizerScratchPaths
) {
    val bass = if (isPlaying) spectrum.bass else 0.1f
    val mid = if (isPlaying) spectrum.mid else 0.08f
    val treble = if (isPlaying) spectrum.treble else 0.06f

    // Drifting cosmic gas clouds
    val cloud1 = Offset(
        size.width * (0.35f + 0.12f * cos(timeSec * 0.4f)),
        size.height * ((centerYBias - 0.07f) + 0.08f * sin(timeSec * 0.35f))
    )
    val cloud2 = Offset(
        size.width * (0.65f + 0.12f * sin(timeSec * 0.3f)),
        size.height * ((centerYBias + 0.07f) + 0.09f * cos(timeSec * 0.42f))
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AuroraEmerald.copy(alpha = 0.26f + bass * 0.34f),
                PulsarCyan.copy(alpha = 0.12f + mid * 0.2f),
                Color.Transparent
            ),
            center = cloud1,
            radius = size.maxDimension * (0.36f + bass * 0.2f)
        ),
        radius = size.maxDimension * (0.36f + bass * 0.2f),
        center = cloud1,
        blendMode = BlendMode.Screen
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                NovaViolet.copy(alpha = 0.24f + mid * 0.3f),
                SupernovaRose.copy(alpha = 0.10f + treble * 0.2f),
                Color.Transparent
            ),
            center = cloud2,
            radius = size.maxDimension * (0.38f + mid * 0.18f)
        ),
        radius = size.maxDimension * (0.38f + mid * 0.18f),
        center = cloud2,
        blendMode = BlendMode.Screen
    )

    // Flowing aurora ribbons driven by FFT bands
    val path = scratch.path
    for (r in 0 until 4) {
        path.rewind()
        val baseY = size.height * ((centerYBias - 0.14f) + r * 0.085f)
        val steps = 48
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val band = if (isPlaying) spectrum.bands[(i + r * 5) % 32] else 0.08f
            val y = baseY +
                sin(t * 5f + timeSec * (1.2f + r * 0.3f) + r) * (24f + bass * 42f) +
                (band - 0.2f) * 55f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = NEBULA_RIBBON_COLORS[r].copy(alpha = 0.65f),
            style = Stroke(width = 3.2f + bass * 3f, cap = StrokeCap.Round),
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Scene 5: "Warp Starfield"
 * Hyper-speed 3D star streaks accelerating on every beat transient.
 */
private fun DrawScope.drawWarpStarfield(
    spectrum: AudioSpectrumFrame,
    stars: List<WarpStar>,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f
) {
    val cx = size.width / 2f
    val cy = size.height * centerYBias
    val maxR = size.maxDimension * 0.68f
    val bass = if (isPlaying) spectrum.bass else 0.08f

    // Event horizon portal ring
    val portalR = min(size.width, size.height) * (0.16f + bass * 0.12f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                SpaceVoid,
                ElectricCyan.copy(alpha = 0.32f + bass * 0.35f),
                NovaViolet.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = portalR * 2.2f
        ),
        radius = portalR * 2.2f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = ElectricCyan.copy(alpha = 0.7f + bass * 0.3f),
        radius = portalR,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5f + bass * 3f)
    )

    val streakLen = if (isPlaying) 0.12f + bass * 0.28f + spectrum.peak * 0.15f else 0.04f
    for (star in stars) {
        val proj = (1f / star.depth.coerceAtLeast(0.05f)) * 0.12f
        val rHead = (proj * maxR).coerceAtMost(maxR)
        val rTail = ((proj - streakLen * (1f - star.depth)) * maxR).coerceAtLeast(portalR * 0.5f)
        val angle = star.angle + timeSec * 0.08f
        val cosA = cos(angle)
        val sinA = sin(angle)
        val head = Offset(cx + cosA * rHead, cy + sinA * rHead)
        val tail = Offset(cx + cosA * rTail, cy + sinA * rTail)
        val alpha = ((1f - star.depth) * 0.95f).coerceIn(0.15f, 1f)

        drawLine(
            color = WARP_PALETTE[star.colorIndex].copy(alpha = alpha),
            start = tail,
            end = head,
            strokeWidth = (1.5f + (1f - star.depth) * 3.5f),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Scene 6: "Galaxy Horizon"
 * Dual-arm spiral galaxy + circular 360-degree FFT frequency corona.
 */
private fun DrawScope.drawGalaxyHorizon(
    spectrum: AudioSpectrumFrame,
    particles: List<GalaxyParticle>,
    timeSec: Float,
    isPlaying: Boolean,
    centerYBias: Float = 0.48f
) {
    val cx = size.width / 2f
    val cy = size.height * centerYBias
    val usableHeight = if (centerYBias < 0.44f) size.height * 0.68f else size.height
    val maxR = min(size.width, usableHeight) * 0.44f
    val bass = if (isPlaying) spectrum.bass else 0.08f

    // Galactic core glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                StarlightAmber.copy(alpha = 0.48f + bass * 0.3f),
                SupernovaRose.copy(alpha = 0.25f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = maxR * (0.48f + bass * 0.2f)
        ),
        radius = maxR * (0.48f + bass * 0.2f),
        center = Offset(cx, cy)
    )

    // Spiral galaxy star arms
    for (p in particles) {
        val band = if (isPlaying) spectrum.bands[p.bandIndex] else 0.1f
        val armAngle = p.arm * PI.toFloat()
        val spiralAngle = armAngle + p.distFrac * 4.2f + p.angleOffset + timeSec * 0.32f
        val dist = p.distFrac * maxR * (0.95f + band * 0.22f)
        val px = cx + cos(spiralAngle) * dist
        val py = cy + sin(spiralAngle) * dist * 0.78f
        val color = when {
            p.distFrac < 0.3f -> StarlightAmber
            p.arm == 0 -> PulsarCyan
            else -> SupernovaRose
        }
        drawCircle(
            color = color.copy(alpha = 0.55f + band * 0.45f),
            radius = p.sizePx + band * 3.5f,
            center = Offset(px, py),
            blendMode = BlendMode.Screen
        )
    }

    // 360-degree circular FFT corona around the galaxy
    val count = 64
    for (i in 0 until count) {
        val band = if (isPlaying) spectrum.bands[i % 32] else 0.08f
        val angle = (i.toFloat() / count) * (2f * PI.toFloat()) - timeSec * 0.2f
        val baseR = maxR * 0.72f
        val tipR = baseR + maxR * (0.06f + band * 0.34f)
        drawLine(
            color = if (i % 2 == 0) StarlightAmber.copy(alpha = 0.75f) else PulsarCyan.copy(alpha = 0.75f),
            start = Offset(cx + cos(angle) * baseR, cy + sin(angle) * baseR),
            end = Offset(cx + cos(angle) * tipR, cy + sin(angle) * tipR),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Screen
        )
    }
}
