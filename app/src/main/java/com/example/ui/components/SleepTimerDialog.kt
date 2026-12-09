package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.viewmodel.SleepTimerState
import java.util.Locale
import kotlin.math.roundToInt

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

@OptIn(ExperimentalLayoutApi::class)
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
                .widthIn(max = 480.dp)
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
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = NovaViolet
                        )
                        Text(
                            text = "Sleep Timer",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarWhite
                        )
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
                            border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        sleepTimer.endOfTrackOnly -> "Pausing at end of current track"
                                        sleepTimer.waitingForTrackEnd -> "Timer finished — pausing after track"
                                        else -> "Playback pauses in"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StardustMuted
                                )
                                Text(
                                    text = when {
                                        sleepTimer.waitingForTrackEnd || sleepTimer.endOfTrackOnly -> "End of Track"
                                        else -> formatSleepCountdown(sleepTimer.remainingMs)
                                    },
                                    style = MaterialTheme.typography.displaySmall,
                                    color = AuroraEmerald
                                )
                                if (!sleepTimer.endOfTrackOnly && !sleepTimer.waitingForTrackEnd && sleepTimer.totalDurationMs > 0L) {
                                    val progress = (sleepTimer.remainingMs.toFloat() / sleepTimer.totalDurationMs.toFloat())
                                        .coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = NovaViolet,
                                        trackColor = CosmicBorder
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!sleepTimer.endOfTrackOnly && !sleepTimer.waitingForTrackEnd) {
                                        OutlinedButton(
                                            onClick = { onExtendTimer(5) },
                                            border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("5 min", color = PulsarCyan)
                                        }
                                        OutlinedButton(
                                            onClick = { onExtendTimer(15) },
                                            border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("15 min", color = PulsarCyan)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onCancelTimer()
                                            onDismiss()
                                        },
                                        border = BorderStroke(1.dp, SupernovaRose.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sleep_timer_cancel_button")
                                    ) {
                                        Text("Turn Off", color = SupernovaRose)
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.titleSmall,
                        color = StarWhite
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 10, 15, 30, 45, 60, 90).forEach { mins ->
                            val isSelected = selectedMinutes == mins
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedMinutes = mins },
                                label = { Text("${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NovaViolet.copy(alpha = 0.28f),
                                    selectedLabelColor = StarWhite
                                ),
                                modifier = Modifier.testTag("sleep_preset_${mins}m")
                            )
                        }
                    }

                    // Custom duration slider
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SpaceVoid.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Custom Duration", style = MaterialTheme.typography.titleSmall, color = StarWhite)
                                Text(
                                    text = "$selectedMinutes min",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PulsarCyan
                                )
                            }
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Finish current track",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StarWhite
                                    )
                                    Text(
                                        text = "Wait for current song to end before pausing",
                                        style = MaterialTheme.typography.labelSmall,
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

                    // One-tap End of Track shortcut
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStartEndOfTrack()
                                onDismiss()
                            }
                            .testTag("sleep_timer_end_of_track_button"),
                        shape = CircleShape,
                        color = NebulaGlass,
                        border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.55f))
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
                                color = PulsarCyan
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CosmicBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = StardustMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onStartTimer(selectedMinutes, finishTrackAfterTimer)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaViolet,
                            contentColor = StarWhite
                        ),
                        modifier = Modifier.testTag("sleep_timer_start_button")
                    ) {
                        Text(if (sleepTimer.isActive) "Update ($selectedMinutes min)" else "Start ($selectedMinutes min)")
                    }
                }
            }
        }
    }
}
