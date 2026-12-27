package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StardustLight
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.viewmodel.SleepTimerState
import java.util.Locale
import kotlin.math.roundToInt

private val SleepPresetRows = listOf(
    listOf(5, 10, 15, 30),
    listOf(45, 60, 90, 120)
)

fun formatSleepCountdown(ms: Long): String {
    val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@Composable
fun SleepTimerDialog(
    sleepTimer: SleepTimerState,
    onStartTimer: (minutes: Int, finishCurrentTrackAfterTimer: Boolean) -> Unit,
    onStartEndOfTrack: () -> Unit,
    onExtendTimer: (extraMinutes: Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(30) }
    var finishTrackAfterTimer by remember(sleepTimer.isActive) {
        mutableStateOf(sleepTimer.waitForCurrentTrackFinish)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .heightIn(max = 640.dp)
                .testTag("sleep_timer_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = NebulaSurfaceElevated,
            border = BorderStroke(1.dp, CosmicBorder),
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            color = NovaViolet.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.4f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = NovaViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Sleep Timer",
                                style = MaterialTheme.typography.titleLarge,
                                color = StarWhite
                            )
                            Text(
                                text = if (sleepTimer.isActive) "Timer currently active" else "Auto-pause playback",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sleepTimer.isActive) AuroraEmerald else StardustMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close sleep timer",
                            tint = StardustMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (sleepTimer.isActive) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = NebulaGlass,
                            border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        sleepTimer.endOfTrackOnly -> "Pausing at end of current track"
                                        sleepTimer.waitingForTrackEnd -> "Timer finished — pausing after track"
                                        else -> "Playback pauses in"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StardustMuted,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = when {
                                        sleepTimer.waitingForTrackEnd || sleepTimer.endOfTrackOnly -> "End of Track"
                                        else -> formatSleepCountdown(sleepTimer.remainingMs)
                                    },
                                    style = MaterialTheme.typography.displaySmall,
                                    color = AuroraEmerald,
                                    textAlign = TextAlign.Center
                                )
                                if (!sleepTimer.endOfTrackOnly && !sleepTimer.waitingForTrackEnd && sleepTimer.totalDurationMs > 0L) {
                                    val progress = (sleepTimer.remainingMs.toFloat() / sleepTimer.totalDurationMs.toFloat())
                                        .coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape),
                                        color = NovaViolet,
                                        trackColor = CosmicBorder
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!sleepTimer.endOfTrackOnly && !sleepTimer.waitingForTrackEnd) {
                                        OutlinedButton(
                                            onClick = { onExtendTimer(5) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f)),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = PulsarCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "5m",
                                                color = PulsarCyan,
                                                maxLines = 1
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onExtendTimer(15) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f)),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = PulsarCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "15m",
                                                color = PulsarCyan,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onCancelTimer()
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, SupernovaRose.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("sleep_timer_cancel_button")
                                    ) {
                                        Text(
                                            text = "Turn Off",
                                            color = SupernovaRose,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick Presets",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StardustLight
                        )

                        SleepPresetRows.forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPresets.forEach { mins ->
                                    val isSelected = selectedMinutes == mins
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedMinutes = mins }
                                            .testTag("sleep_preset_${mins}m"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            NovaViolet.copy(alpha = 0.28f)
                                        } else {
                                            SpaceVoid.copy(alpha = 0.55f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) NovaViolet else CosmicBorder
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${mins}m",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) StarWhite else StardustLight,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SpaceVoid.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Custom Duration",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = StarWhite
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PulsarCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "$selectedMinutes min",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PulsarCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Slider(
                                value = selectedMinutes.toFloat(),
                                onValueChange = { selectedMinutes = it.roundToInt().coerceIn(1, 120) },
                                valueRange = 1f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NovaViolet,
                                    activeTrackColor = NovaViolet,
                                    inactiveTrackColor = CosmicBorder
                                )
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = CosmicBorder.copy(alpha = 0.45f)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { finishTrackAfterTimer = !finishTrackAfterTimer }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Finish current track",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StarWhite
                                    )
                                    Text(
                                        text = "Let the current song finish before pausing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StardustMuted
                                    )
                                }
                                Switch(
                                    checked = finishTrackAfterTimer,
                                    onCheckedChange = { finishTrackAfterTimer = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = SpaceVoid,
                                        checkedTrackColor = PulsarCyan
                                    ),
                                    modifier = Modifier.testTag("sleep_timer_finish_track_switch")
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onStartEndOfTrack()
                                onDismiss()
                            }
                            .testTag("sleep_timer_end_of_track_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = NebulaGlass.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = PulsarCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pause After Current Track",
                                style = MaterialTheme.typography.labelLarge,
                                color = PulsarCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = CosmicBorder.copy(alpha = 0.55f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CosmicBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Close",
                            color = StardustLight,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = {
                            onStartTimer(selectedMinutes, finishTrackAfterTimer)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaViolet,
                            contentColor = StarWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("sleep_timer_start_button")
                    ) {
                        Text(
                            text = if (sleepTimer.isActive) {
                                "Update ($selectedMinutes min)"
                            } else {
                                "Start ($selectedMinutes min)"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
