package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.prefs.NovaPreferencesState
import com.example.ui.components.formatSleepCountdown
import com.example.ui.model.EqualizerPresets
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightAmber
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.viewmodel.SleepTimerState
import java.util.Locale

@Composable
fun EqualizerScreen(
    prefs: NovaPreferencesState,
    sleepTimer: SleepTimerState = SleepTimerState(),
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onChangeBand: (Int, Int) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onQuickStartSleepTimer: (Int) -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Sound Tools",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StarWhite
                    )
                    Text(
                        text = "Customizable 5-band equalizer & cosmic acoustics",
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted
                    )
                }
            }

            // CH 1: Master Equalizer Card (inspired by Screenshot 2)
            item {
                SoundToolCard(
                    channelTag = "CH 1",
                    title = "Master Equalizer",
                    subtitle = "Shape frequency response with 5 precision bands & presets.",
                    accentColor = ElectricCyan,
                    icon = Icons.Rounded.Equalizer,
                    trailing = {
                        Switch(
                            checked = prefs.eqEnabled,
                            onCheckedChange = onToggleEq,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SpaceVoid,
                                checkedTrackColor = ElectricCyan,
                                uncheckedTrackColor = NebulaGlass
                            ),
                            modifier = Modifier.testTag("eq_master_switch")
                        )
                    }
                ) {
                    Spacer(modifier = Modifier.height(14.dp))

                    // Preset chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allChipNames = EqualizerPresets.all.map { it.name } +
                            if (prefs.eqPresetName == "Custom") listOf("Custom") else emptyList()
                        allChipNames.forEach { presetName ->
                            val selected = prefs.eqPresetName == presetName
                            Surface(
                                modifier = Modifier
                                    .clickable(enabled = prefs.eqEnabled) {
                                        if (presetName != "Custom") onSelectPreset(presetName)
                                    }
                                    .testTag("eq_preset_$presetName"),
                                shape = CircleShape,
                                color = if (selected) ElectricCyan.copy(alpha = 0.2f) else NebulaSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ElectricCyan else CosmicBorder
                                )
                            ) {
                                Text(
                                    text = presetName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ElectricCyan else StardustMuted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Smooth Frequency Response Curve Canvas
                    EqualizerCurvePreview(
                        bandsMb = prefs.eqBandLevelsMb,
                        enabled = prefs.eqEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SpaceVoid.copy(alpha = 0.72f))
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 5-Band Sliders
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        prefs.eqBandLevelsMb.forEachIndexed { idx, levelMb ->
                            val freqLabel = EqualizerPresets.bandLabels.getOrElse(idx) { "${idx + 1}" }
                            val dbValue = levelMb / 100f
                            val formattedDb = String.format(Locale.US, "%+.1f dB", dbValue)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = freqLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StardustMuted,
                                    modifier = Modifier.width(56.dp)
                                )
                                Slider(
                                    value = levelMb.toFloat(),
                                    onValueChange = { onChangeBand(idx, it.toInt()) },
                                    valueRange = -1200f..1200f,
                                    enabled = prefs.eqEnabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = StarWhite,
                                        activeTrackColor = ElectricCyan,
                                        inactiveTrackColor = CosmicBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("eq_band_slider_$idx")
                                )
                                Text(
                                    text = formattedDb,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (prefs.eqEnabled) ElectricCyan else StardustMuted,
                                    modifier = Modifier.width(66.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                                )
                            }
                        }
                    }
                }
            }

            // CH 2: Sub-Bass Boost
            item {
                val bassPct = (prefs.bassBoostStrength / 10f).toInt()
                SoundToolCard(
                    channelTag = "CH 2",
                    title = "Sub-Bass Boost",
                    subtitle = "Reinforce low-end supernova thump for deep headphones & speakers.",
                    accentColor = SupernovaRose,
                    icon = Icons.Rounded.GraphicEq,
                    trailing = {
                        Text(
                            text = "$bassPct%",
                            style = MaterialTheme.typography.titleMedium,
                            color = SupernovaRose
                        )
                    }
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Slider(
                        value = prefs.bassBoostStrength.toFloat(),
                        onValueChange = { onChangeBassBoost(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = prefs.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = StarWhite,
                            activeTrackColor = SupernovaRose,
                            inactiveTrackColor = CosmicBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bass_boost_slider")
                    )
                }
            }

            // CH 3: Spatial Virtualizer & Playback Tempo
            item {
                val virtPct = (prefs.virtualizerStrength / 10f).toInt()
                SoundToolCard(
                    channelTag = "CH 3",
                    title = "Spatial Field & Tempo",
                    subtitle = "Expand 3D galaxy soundstage width and fine-tune cosmic playback speed.",
                    accentColor = StarlightAmber,
                    icon = Icons.Rounded.SpatialAudio,
                    trailing = {
                        Text(
                            text = "$virtPct%",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightAmber
                        )
                    }
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Slider(
                        value = prefs.virtualizerStrength.toFloat(),
                        onValueChange = { onChangeVirtualizer(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = prefs.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = StarWhite,
                            activeTrackColor = StarlightAmber,
                            inactiveTrackColor = CosmicBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("virtualizer_slider")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = StarlightAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Playback Tempo",
                            style = MaterialTheme.typography.titleSmall,
                            color = StarWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                            val selected = kotlin.math.abs(prefs.playbackSpeed - speed) < 0.02f
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onChangeSpeed(speed) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) StarlightAmber.copy(alpha = 0.2f) else NebulaSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) StarlightAmber else CosmicBorder
                                )
                            ) {
                                Text(
                                    text = "${speed}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) StarlightAmber else StardustMuted,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // CH 4: Sleep Timer Card
            item {
                SoundToolCard(
                    channelTag = "CH 4",
                    title = "Sleep Timer",
                    subtitle = if (sleepTimer.isActive) {
                        if (sleepTimer.endOfTrackOnly || sleepTimer.waitingForTrackEnd) {
                            "Pausing at the end of current track."
                        } else {
                            "Pausing playback in ${formatSleepCountdown(sleepTimer.remainingMs)}."
                        }
                    } else {
                        "Automatically pause music after a countdown or current song."
                    },
                    accentColor = NovaViolet,
                    icon = Icons.Rounded.Bedtime,
                    trailing = {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (sleepTimer.isActive) onCancelSleepTimer() else onOpenSleepTimer()
                                }
                                .testTag("sound_tools_sleep_timer_button"),
                            shape = CircleShape,
                            color = if (sleepTimer.isActive) AuroraEmerald.copy(alpha = 0.2f) else NebulaGlass,
                            border = BorderStroke(
                                1.dp,
                                if (sleepTimer.isActive) AuroraEmerald else NovaViolet.copy(alpha = 0.7f)
                            )
                        ) {
                            Text(
                                text = if (sleepTimer.isActive) "Turn Off" else "Custom",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sleepTimer.isActive) AuroraEmerald else StarWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 45, 60).forEach { mins ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onQuickStartSleepTimer(mins) },
                                shape = RoundedCornerShape(10.dp),
                                color = NebulaSurface,
                                border = BorderStroke(1.dp, CosmicBorder)
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StarWhite,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1.3f)
                                .clickable(onClick = onOpenSleepTimer),
                            shape = RoundedCornerShape(10.dp),
                            color = NovaViolet.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (sleepTimer.isActive) "Adjust" else "More",
                                style = MaterialTheme.typography.labelMedium,
                                color = StarWhite,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundToolCard(
    channelTag: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NebulaSurfaceElevated.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = StarWhite
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = channelTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
            content()
        }
    }
}

@Composable
private fun EqualizerCurvePreview(
    bandsMb: List<Int>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val padX = size.width * 0.08f
        val usableW = size.width - padX * 2f

        // Zero dB reference line
        drawLine(
            color = CosmicBorder,
            start = Offset(padX, midY),
            end = Offset(size.width - padX, midY),
            strokeWidth = 1.5f
        )

        val points = bandsMb.mapIndexed { idx, mb ->
            val x = padX + (idx.toFloat() / (bandsMb.size - 1).coerceAtLeast(1)) * usableW
            val norm = (mb / 1200f).coerceIn(-1f, 1f)
            val y = midY - norm * (size.height * 0.36f)
            Offset(x, y)
        }

        if (points.size >= 2) {
            val curvePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val lineBrush = if (enabled) {
                Brush.horizontalGradient(listOf(PulsarCyan, ElectricCyan, NovaViolet))
            } else {
                Brush.horizontalGradient(listOf(StardustMuted, StardustMuted))
            }

            drawPath(
                path = curvePath,
                brush = lineBrush,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )

            points.forEach { pt ->
                drawCircle(
                    color = if (enabled) ElectricCyan else StardustMuted,
                    radius = 6f,
                    center = pt
                )
                drawCircle(
                    color = SpaceVoid,
                    radius = 2.5f,
                    center = pt
                )
            }
        }
    }
}
