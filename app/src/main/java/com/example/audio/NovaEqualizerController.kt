package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NovaEqualizerController {

    private val fxScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default.limitedParallelism(1)
    )

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0

    private var eqEnabled: Boolean = true
    private var bandLevelsMb: List<Int> = listOf(450, 200, 0, 250, 400)
    private var bassStrength: Int = 350
    private var virtualizerStrength: Int = 250

    fun bindAudioSession(audioSessionId: Int) {
        if (audioSessionId == 0) return
        fxScope.launch {
            if (audioSessionId == currentSessionId) return@launch
            releaseInternal()
            currentSessionId = audioSessionId

            runCatching {
                equalizer = Equalizer(0, audioSessionId).apply {
                    enabled = eqEnabled
                }
            }
            runCatching {
                bassBoost = BassBoost(0, audioSessionId).apply {
                    enabled = eqEnabled && bassStrength > 0
                }
            }
            runCatching {
                virtualizer = Virtualizer(0, audioSessionId).apply {
                    enabled = eqEnabled && virtualizerStrength > 0
                }
            }

            applyAllSettingsInternal()
        }
    }

    fun updateSettings(
        enabled: Boolean,
        bandsMb: List<Int>,
        bass: Int,
        virtualizerVal: Int
    ) {
        val bandSnapshot = if (bandsMb.size == 5) bandsMb.toList() else null
        val clampedBass = bass.coerceIn(0, 1000)
        val clampedVirt = virtualizerVal.coerceIn(0, 1000)
        fxScope.launch {
            eqEnabled = enabled
            if (bandSnapshot != null) {
                bandLevelsMb = bandSnapshot
            }
            bassStrength = clampedBass
            virtualizerStrength = clampedVirt
            applyAllSettingsInternal()
        }
    }

    private fun applyAllSettingsInternal() {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = eqEnabled
                val numBands = eq.numberOfBands.toInt()
                val minLevel = eq.bandLevelRange[0].toInt()
                val maxLevel = eq.bandLevelRange[1].toInt()
                for (i in 0 until numBands) {
                    val mappedIdx = ((i.toFloat() / numBands.coerceAtLeast(1)) * 5)
                        .toInt()
                        .coerceIn(0, 4)
                    val targetMb = bandLevelsMb[mappedIdx].coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(i.toShort(), targetMb.toShort())
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = eqEnabled && bassStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(bassStrength.toShort())
                }
            }
        }

        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = eqEnabled && virtualizerStrength > 0
                if (virt.strengthSupported) {
                    virt.setStrength(virtualizerStrength.toShort())
                }
            }
        }
    }

    fun release() {
        fxScope.launch {
            releaseInternal()
        }
    }

    private fun releaseInternal() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
    }
}
