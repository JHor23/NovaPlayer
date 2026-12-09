package com.example.audio

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AudioSpectrumFrame(
    val bands: FloatArray = FloatArray(32),
    val waveform: FloatArray = FloatArray(64),
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f,
    val peak: Float = 0f,
    val bpm: Int? = null,
    val isActive: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioSpectrumFrame) return false
        return bass == other.bass &&
            mid == other.mid &&
            treble == other.treble &&
            peak == other.peak &&
            bpm == other.bpm &&
            isActive == other.isActive &&
            bands.contentEquals(other.bands) &&
            waveform.contentEquals(other.waveform)
    }

    override fun hashCode(): Int {
        var result = bands.contentHashCode()
        result = 31 * result + waveform.contentHashCode()
        result = 31 * result + bass.hashCode()
        result = 31 * result + mid.hashCode()
        result = 31 * result + treble.hashCode()
        result = 31 * result + peak.hashCode()
        result = 31 * result + (bpm ?: 0)
        result = 31 * result + isActive.hashCode()
        return result
    }
}

@UnstableApi
object NovaAudioAnalyzer : TeeAudioProcessor.AudioBufferSink {

    private const val FFT_SIZE = 256
    private const val BAND_COUNT = 32
    private const val WAVEFORM_COUNT = 64

    private val _spectrumFlow = MutableStateFlow(AudioSpectrumFrame())
    val spectrumFlow: StateFlow<AudioSpectrumFrame> = _spectrumFlow.asStateFlow()

    @Volatile
    private var sampleRateHz: Int = 44100

    @Volatile
    private var channelCount: Int = 2

    @Volatile
    private var pcmEncoding: Int = C.ENCODING_PCM_16BIT

    @Volatile
    private var isPlaybackActive: Boolean = false

    private var lastEmitMs: Long = 0L
    private val smoothedBands = FloatArray(BAND_COUNT)
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }

    private val real = FloatArray(FFT_SIZE)
    private val imag = FloatArray(FFT_SIZE)
    private val rawSamples = FloatArray(FFT_SIZE)

    private val ln7 = ln(7f)
    private val bandTilts = FloatArray(BAND_COUNT) { b ->
        1f + (b.toFloat() / BAND_COUNT) * 0.85f
    }
    private var cachedBinSampleRate = -1
    private val cachedBinLow = IntArray(BAND_COUNT)
    private val cachedBinHigh = IntArray(BAND_COUNT)

    private fun ensureBandBins(sr: Int) {
        if (cachedBinSampleRate == sr) return
        val halfN = FFT_SIZE / 2
        val minFreq = 40f
        val maxFreq = (sr / 2f).coerceAtMost(14000f).coerceAtLeast(2000f)
        val logRatio = ln((maxFreq / minFreq).toDouble())
        for (b in 0 until BAND_COUNT) {
            val fLow = minFreq * kotlin.math.exp(logRatio * b / BAND_COUNT).toFloat()
            val fHigh = minFreq * kotlin.math.exp(logRatio * (b + 1) / BAND_COUNT).toFloat()
            val low = ((fLow * FFT_SIZE) / sr).toInt().coerceIn(1, halfN - 1)
            val high = ((fHigh * FFT_SIZE) / sr).toInt().coerceIn(low, halfN - 1)
            cachedBinLow[b] = low
            cachedBinHigh[b] = high
        }
        cachedBinSampleRate = sr
    }

    // Beat / BPM tracker state
    private var rollingBassAvg = 0f
    private var lastBeatMs = 0L
    private val beatIntervals = ArrayDeque<Long>(8)
    private var estimatedBpm: Int? = null

    fun setPlaybackActive(active: Boolean) {
        isPlaybackActive = active
        if (!active) {
            beatIntervals.clear()
            estimatedBpm = null
            rollingBassAvg = 0f
            smoothedBands.fill(0f)
            _spectrumFlow.value = AudioSpectrumFrame(isActive = false)
        }
    }

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.sampleRateHz = sampleRateHz.coerceAtLeast(8000)
        this.channelCount = channelCount.coerceAtLeast(1)
        this.pcmEncoding = encoding
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (!isPlaybackActive || buffer.remaining() == 0) return

        val now = System.nanoTime() / 1_000_000L
        if (now - lastEmitMs < 18L) return
        lastEmitMs = now

        val dup = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val channels = channelCount.coerceAtLeast(1)

        var collected = 0
        when (pcmEncoding) {
            C.ENCODING_PCM_16BIT -> {
                val totalShorts = dup.remaining() / 2
                val totalFrames = totalShorts / channels
                if (totalFrames <= 0) return
                val step = (totalFrames / FFT_SIZE).coerceAtLeast(1)
                var frameIdx = 0
                while (frameIdx < totalFrames && collected < FFT_SIZE) {
                    val bytePos = dup.position() + frameIdx * channels * 2
                    if (bytePos + 1 < dup.limit()) {
                        var sum = 0f
                        for (c in 0 until channels) {
                            val offset = bytePos + c * 2
                            if (offset + 1 < dup.limit()) {
                                sum += dup.getShort(offset) / 32768f
                            }
                        }
                        rawSamples[collected++] = (sum / channels).coerceIn(-1f, 1f)
                    }
                    frameIdx += step
                }
            }

            C.ENCODING_PCM_FLOAT -> {
                val totalFloats = dup.remaining() / 4
                val totalFrames = totalFloats / channels
                if (totalFrames <= 0) return
                val step = (totalFrames / FFT_SIZE).coerceAtLeast(1)
                var frameIdx = 0
                while (frameIdx < totalFrames && collected < FFT_SIZE) {
                    val bytePos = dup.position() + frameIdx * channels * 4
                    if (bytePos + 3 < dup.limit()) {
                        var sum = 0f
                        for (c in 0 until channels) {
                            val offset = bytePos + c * 4
                            if (offset + 3 < dup.limit()) {
                                sum += dup.getFloat(offset)
                            }
                        }
                        rawSamples[collected++] = (sum / channels).coerceIn(-1f, 1f)
                    }
                    frameIdx += step
                }
            }

            else -> return
        }

        if (collected < 32) return
        for (i in collected until FFT_SIZE) {
            rawSamples[i] = 0f
        }

        val waveform = FloatArray(WAVEFORM_COUNT) { idx ->
            val src = (idx * collected) / WAVEFORM_COUNT
            rawSamples[src.coerceIn(0, FFT_SIZE - 1)]
        }

        for (i in 0 until FFT_SIZE) {
            real[i] = rawSamples[i] * hannWindow[i]
            imag[i] = 0f
        }

        fftInPlace(real, imag)

        ensureBandBins(sampleRateHz)
        val invQuarterFft = 1f / (FFT_SIZE * 0.25f)

        var bassSum = 0f
        var midSum = 0f
        var trebleSum = 0f
        var peakVal = 0f

        for (b in 0 until BAND_COUNT) {
            val binLow = cachedBinLow[b]
            val binHigh = cachedBinHigh[b]

            var maxMag = 0f
            for (k in binLow..binHigh) {
                val re = real[k]
                val im = imag[k]
                val mag = sqrt(re * re + im * im) * invQuarterFft
                if (mag > maxMag) maxMag = mag
            }

            // Gentle perceptual tilt toward highs
            val normalized = (ln(1f + maxMag * 6f * bandTilts[b]) / ln7).pow(0.85f).coerceIn(0f, 1f)

            val prev = smoothedBands[b]
            val smooth = if (normalized > prev) {
                prev + (normalized - prev) * 0.62f
            } else {
                prev * 0.84f + normalized * 0.16f
            }
            smoothedBands[b] = smooth
            if (smooth > peakVal) peakVal = smooth

            when {
                b < 6 -> bassSum += smooth
                b < 18 -> midSum += smooth
                else -> trebleSum += smooth
            }
        }

        val bass = (bassSum / 6f).coerceIn(0f, 1f)
        val mid = (midSum / 12f).coerceIn(0f, 1f)
        val treble = (trebleSum / 14f).coerceIn(0f, 1f)

        // Real-time onset BPM estimation
        rollingBassAvg = rollingBassAvg * 0.92f + bass * 0.08f
        if (bass > 0.36f && bass > rollingBassAvg * 1.24f && (now - lastBeatMs) > 290L) {
            if (lastBeatMs > 0L) {
                val interval = now - lastBeatMs
                if (interval in 310L..1100L) {
                    if (beatIntervals.size >= 8) beatIntervals.removeFirst()
                    beatIntervals.addLast(interval)
                    if (beatIntervals.size >= 3) {
                        val avgInterval = beatIntervals.average()
                        val rawBpm = (60000.0 / avgInterval).toInt()
                        if (rawBpm in 55..195) {
                            estimatedBpm = rawBpm
                        }
                    }
                } else if (interval > 1600L) {
                    beatIntervals.clear()
                }
            }
            lastBeatMs = now
        }

        _spectrumFlow.value = AudioSpectrumFrame(
            bands = smoothedBands.copyOf(),
            waveform = waveform,
            bass = bass,
            mid = mid,
            treble = treble,
            peak = peakVal,
            bpm = estimatedBpm,
            isActive = true
        )
    }

    private fun fftInPlace(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wLenRe = cos(angle).toFloat()
            val wLenIm = sin(angle).toFloat()
            val half = len shr 1
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val idx = i + k + half
                    val vRe = re[idx] * wRe - im[idx] * wIm
                    val vIm = re[idx] * wIm + im[idx] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[idx] = uRe - vRe
                    im[idx] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
