package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import com.example.model.SoundboardSfx
import com.example.model.VoicePreset
import com.example.model.VoiceSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

class VoiceChangerEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlayingBack = MutableStateFlow(false)
    val isPlayingBack: StateFlow<Boolean> = _isPlayingBack.asStateFlow()

    private val _isLiveMonitorActive = MutableStateFlow(false)
    val isLiveMonitorActive: StateFlow<Boolean> = _isLiveMonitorActive.asStateFlow()

    private val _hasRecordedClip = MutableStateFlow(false)
    val hasRecordedClip: StateFlow<Boolean> = _hasRecordedClip.asStateFlow()

    private val _spectrumBars = MutableStateFlow(List(20) { 0.08f })
    val spectrumBars: StateFlow<List<Float>> = _spectrumBars.asStateFlow()

    private val _recordedDurationSec = MutableStateFlow(0f)
    val recordedDurationSec: StateFlow<Float> = _recordedDurationSec.asStateFlow()

    @Volatile
    private var currentSettings: VoiceSettings = VoiceSettings()

    @Volatile
    private var autoPlayOnRecordStop: Boolean = false

    private val sampleRate = 22050
    private val maxClipSamples = sampleRate * 15 // 15 seconds max clip
    private var recordedBuffer = ShortArray(0)

    private var recordJob: Job? = null
    private var playbackJob: Job? = null
    private var liveJob: Job? = null

    fun updateSettings(settings: VoiceSettings) {
        currentSettings = settings
    }

    fun startHoldToCheck() {
        autoPlayOnRecordStop = true
        startRecordingInternal()
    }

    fun releaseHoldToCheck() {
        autoPlayOnRecordStop = true
        _isRecording.value = false
    }

    fun startRecording() {
        autoPlayOnRecordStop = false
        startRecordingInternal()
    }

    @SuppressLint("MissingPermission")
    private fun startRecordingInternal() {
        stopLiveMonitor()
        stopPlayback()
        if (_isRecording.value) return

        _isRecording.value = true
        _recordedDurationSec.value = 0f

        recordJob = scope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _isRecording.value = false
                autoPlayOnRecordStop = false
                return@launch
            }

            val ns = if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
            } else {
                null
            }

            val captured = ArrayList<Short>(sampleRate * 5)
            val chunk = ShortArray(512)

            try {
                recorder.startRecording()
                while (isActive && _isRecording.value && captured.size < maxClipSamples) {
                    val read = recorder.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        for (i in 0 until read) {
                            captured.add(chunk[i])
                        }
                        _recordedDurationSec.value = captured.size.toFloat() / sampleRate.toFloat()
                        updateSpectrumFromSamples(chunk, read)
                    }
                }
            } finally {
                try {
                    recorder.stop()
                } catch (_: Exception) {
                }
                ns?.release()
                recorder.release()
                recordedBuffer = captured.toShortArray()
                val hasClip = recordedBuffer.size > sampleRate / 6 // > ~0.16s
                _hasRecordedClip.value = recordedBuffer.isNotEmpty()
                _isRecording.value = false
                _spectrumBars.value = List(20) { 0.08f }

                if (autoPlayOnRecordStop && hasClip) {
                    autoPlayOnRecordStop = false
                    startPlayback()
                } else {
                    autoPlayOnRecordStop = false
                }
            }
        }
    }

    fun stopRecording() {
        autoPlayOnRecordStop = false
        _isRecording.value = false
    }

    fun togglePlayback() {
        if (_isPlayingBack.value) {
            stopPlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        val source = recordedBuffer
        if (source.isEmpty()) return
        stopLiveMonitor()
        stopPlayback()

        _isPlayingBack.value = true
        playbackJob = scope.launch {
            val track = buildAudioTrack(sampleRate)
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                _isPlayingBack.value = false
                return@launch
            }

            // Compute gentle normalization gain so quiet mic captures play back clearly
            var peak = 1
            for (s in source) {
                val a = abs(s.toInt())
                if (a > peak) peak = a
            }
            val normGain = (22000f / peak.toFloat()).coerceIn(1.0f, 3.2f)

            val dsp = RealTimeVoiceDsp(sampleRate)
            val blockSize = 512
            val outBlock = ShortArray(blockSize)

            try {
                track.play()
                var offset = 0
                while (isActive && _isPlayingBack.value && offset < source.size) {
                    val count = min(blockSize, source.size - offset)
                    val slice = ShortArray(count) { idx ->
                        (source[offset + idx] * normGain).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    dsp.processBlock(slice, outBlock, count, currentSettings)
                    track.write(outBlock, 0, count)
                    updateSpectrumFromSamples(outBlock, count)
                    offset += count
                }
                delay(180L)
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
                _isPlayingBack.value = false
                _spectrumBars.value = List(20) { 0.08f }
            }
        }
    }

    fun stopPlayback() {
        _isPlayingBack.value = false
        playbackJob?.cancel()
        playbackJob = null
    }

    @SuppressLint("MissingPermission")
    fun startLiveMonitor() {
        stopRecording()
        stopPlayback()
        if (_isLiveMonitorActive.value) return

        _isLiveMonitorActive.value = true
        liveJob = scope.launch {
            val minRec = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(1024)

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minRec * 2,
            )

            val track = buildAudioTrack(sampleRate)

            if (recorder.state != AudioRecord.STATE_INITIALIZED ||
                track.state != AudioTrack.STATE_INITIALIZED
            ) {
                recorder.release()
                track.release()
                _isLiveMonitorActive.value = false
                return@launch
            }

            val aec = if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
            } else {
                null
            }
            val ns = if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
            } else {
                null
            }

            val dsp = RealTimeVoiceDsp(sampleRate)
            val inBlock = ShortArray(512)
            val outBlock = ShortArray(512)

            try {
                recorder.startRecording()
                track.play()
                while (isActive && _isLiveMonitorActive.value) {
                    val read = recorder.read(inBlock, 0, inBlock.size)
                    if (read > 0) {
                        dsp.processBlock(inBlock, outBlock, read, currentSettings)
                        track.write(outBlock, 0, read)
                        updateSpectrumFromSamples(outBlock, read)
                    }
                }
            } finally {
                try {
                    recorder.stop()
                } catch (_: Exception) {
                }
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                aec?.release()
                ns?.release()
                recorder.release()
                track.release()
                _isLiveMonitorActive.value = false
                _spectrumBars.value = List(20) { 0.08f }
            }
        }
    }

    fun stopLiveMonitor() {
        _isLiveMonitorActive.value = false
        liveJob?.cancel()
        liveJob = null
    }

    fun playSoundboardSfx(sfx: SoundboardSfx) {
        scope.launch {
            val pcm = synthesizeSfx(sfx, sampleRate)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state == AudioTrack.STATE_INITIALIZED) {
                try {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val durationMs = (pcm.size * 1000L) / sampleRate
                    delay(durationMs + 80L)
                    track.stop()
                } catch (_: Exception) {
                }
            }
            track.release()
        }
    }

    private fun buildAudioTrack(rate: Int): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            rate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)

        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
    }

    private fun updateSpectrumFromSamples(samples: ShortArray, count: Int) {
        if (count <= 0) return
        val bars = 20
        val step = max(1, count / bars)
        val levels = List(bars) { barIdx ->
            val start = (barIdx * step).coerceAtMost(count - 1)
            val end = ((barIdx + 1) * step).coerceAtMost(count)
            var sumSq = 0.0
            var n = 0
            for (i in start until end) {
                val v = samples[i] / 32768.0
                sumSq += v * v
                n++
            }
            val rms = if (n > 0) sqrt(sumSq / n) else 0.0
            (rms * 3.8).toFloat().coerceIn(0.08f, 1.0f)
        }
        _spectrumBars.value = levels
    }

    private fun synthesizeSfx(sfx: SoundboardSfx, rate: Int): ShortArray {
        val durationSec = when (sfx) {
            SoundboardSfx.TACTICAL_PING -> 0.28f
            SoundboardSfx.LASER_ZAP -> 0.35f
            SoundboardSfx.GG_CHIME -> 0.55f
            SoundboardSfx.SHIELD_UP -> 0.45f
            SoundboardSfx.AIRHORN -> 0.65f
            SoundboardSfx.ALERT_SIREN -> 0.70f
        }
        val count = (rate * durationSec).toInt()
        val out = ShortArray(count)
        var phase1 = 0.0
        var phase2 = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / rate.toDouble()
            val normT = i.toDouble() / count.toDouble()
            val env = when {
                normT < 0.05 -> normT / 0.05
                normT > 0.75 -> (1.0 - normT) / 0.25
                else -> 1.0
            }.coerceIn(0.0, 1.0)

            val sample = when (sfx) {
                SoundboardSfx.TACTICAL_PING -> {
                    val freq = if (normT < 0.45) 1320.0 else 1760.0
                    phase1 += 2.0 * PI * freq / rate
                    sin(phase1) * 0.7 * (1.0 - normT * 0.6)
                }
                SoundboardSfx.LASER_ZAP -> {
                    val freq = 1500.0 * (1.0 - normT * 0.85) + 160.0
                    phase1 += 2.0 * PI * freq / rate
                    (sin(phase1) + 0.35 * sin(phase1 * 2.0)) * 0.65
                }
                SoundboardSfx.GG_CHIME -> {
                    val f = when {
                        normT < 0.33 -> 523.25
                        normT < 0.66 -> 659.25
                        else -> 783.99
                    }
                    phase1 += 2.0 * PI * f / rate
                    (sin(phase1) + 0.25 * sin(phase1 * 2.0)) * 0.65
                }
                SoundboardSfx.SHIELD_UP -> {
                    val freq = 260.0 + normT * 780.0
                    phase1 += 2.0 * PI * freq / rate
                    phase2 += 2.0 * PI * (freq * 1.5) / rate
                    (sin(phase1) * 0.6 + sin(phase2) * 0.35)
                }
                SoundboardSfx.AIRHORN -> {
                    phase1 += 2.0 * PI * 370.0 / rate
                    phase2 += 2.0 * PI * 466.16 / rate
                    val saw1 = ((phase1 % (2.0 * PI)) / PI) - 1.0
                    val saw2 = ((phase2 % (2.0 * PI)) / PI) - 1.0
                    tanh((saw1 + saw2) * 1.6) * 0.65
                }
                SoundboardSfx.ALERT_SIREN -> {
                    val freq = 660.0 + 260.0 * sin(2.0 * PI * 6.0 * t)
                    phase1 += 2.0 * PI * freq / rate
                    sin(phase1) * 0.7
                }
            }
            out[i] = (sample * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    fun release() {
        stopRecording()
        stopPlayback()
        stopLiveMonitor()
    }
}

private class RealTimeVoiceDsp(
    private val sampleRate: Int,
) {
    private val pitchRingSize = 4096
    private val pitchWindow = 1024f
    private val pitchRing = FloatArray(pitchRingSize)
    private var pitchWriteIdx = 0
    private var pitchPhase = 0f

    private val echoDelaySamples = (sampleRate * 0.19f).toInt().coerceAtLeast(1024)
    private val echoBuffer = FloatArray(echoDelaySamples)
    private var echoIdx = 0

    private var modPhase = 0.0
    private var hpPrevIn = 0f
    private var hpPrevOut = 0f
    private var lpPrevOut = 0f
    private var envelope = 0f

    fun processBlock(
        input: ShortArray,
        output: ShortArray,
        count: Int,
        settings: VoiceSettings,
    ) {
        val pitch = settings.pitchShift.coerceIn(0.55f, 1.85f)
        val echoMix = settings.echoMix.coerceIn(0f, 0.85f)
        val modDepth = settings.modIntensity.coerceIn(0f, 1f)
        val gain = settings.micGain.coerceIn(0.5f, 2.5f)
        val preset = settings.preset

        val modFreq = when (preset) {
            VoicePreset.ROBOT -> 62.0
            VoicePreset.ALIEN -> 26.0
            VoicePreset.DEMON_LORD -> 34.0
            VoicePreset.TACTICAL_RADIO -> 0.0
            else -> 44.0
        }

        for (i in 0 until count) {
            var x = (input[i] / 32768f) * gain

            val absX = abs(x)
            envelope = envelope * 0.992f + absX * 0.008f
            if (settings.noiseGateEnabled && envelope < 0.010f) {
                x *= (envelope / 0.010f)
            }

            pitchRing[pitchWriteIdx] = x
            val pitched: Float = if (abs(pitch - 1.0f) < 0.02f) {
                x
            } else {
                pitchPhase += (1f - pitch) / pitchWindow
                while (pitchPhase < 0f) pitchPhase += 1f
                while (pitchPhase >= 1f) pitchPhase -= 1f

                val delayA = pitchPhase * pitchWindow
                val phaseB = (pitchPhase + 0.5f).let { if (it >= 1f) it - 1f else it }
                val delayB = phaseB * pitchWindow

                val wA = 1f - abs(2f * pitchPhase - 1f)
                val wB = 1f - wA

                val sA = readInterpolated(pitchWriteIdx, delayA)
                val sB = readInterpolated(pitchWriteIdx, delayB)
                sA * wA + sB * wB
            }
            pitchWriteIdx = (pitchWriteIdx + 1) % pitchRingSize

            var y = pitched

            if (preset == VoicePreset.TACTICAL_RADIO) {
                val hp = 0.88f * (hpPrevOut + y - hpPrevIn)
                hpPrevIn = y
                hpPrevOut = hp
                val lp = lpPrevOut + 0.42f * (hp - lpPrevOut)
                lpPrevOut = lp
                y = tanh((lp * (1.9f + modDepth * 2.2f)).toDouble()).toFloat() * 0.78f
            } else if (modDepth > 0.02f && modFreq > 0.0) {
                modPhase += 2.0 * PI * modFreq / sampleRate
                if (modPhase > 2.0 * PI) modPhase -= 2.0 * PI
                val carrier = if (preset == VoicePreset.ALIEN) {
                    0.5 * sin(modPhase) + 0.5 * cos(modPhase * 0.5)
                } else {
                    sin(modPhase)
                }
                val modulated = y * carrier.toFloat()
                y = y * (1f - modDepth * 0.72f) + modulated * (modDepth * 1.15f)
            }

            if (echoMix > 0.01f) {
                val delayed = echoBuffer[echoIdx]
                val feedback = if (preset == VoicePreset.ARENA_ECHO) 0.55f else 0.38f
                echoBuffer[echoIdx] = (y + delayed * feedback).coerceIn(-1f, 1f)
                echoIdx = (echoIdx + 1) % echoDelaySamples
                y = y * (1f - echoMix * 0.35f) + delayed * echoMix
            }

            val limited = tanh((y * 1.2).toDouble()).toFloat()
            output[i] = (limited * 32000f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun readInterpolated(writeIdx: Int, delaySamples: Float): Float {
        var readPos = writeIdx - delaySamples
        while (readPos < 0f) readPos += pitchRingSize
        val idx0 = readPos.toInt() % pitchRingSize
        val idx1 = (idx0 + 1) % pitchRingSize
        val frac = readPos - readPos.toInt()
        return pitchRing[idx0] * (1f - frac) + pitchRing[idx1] * frac
    }
}
