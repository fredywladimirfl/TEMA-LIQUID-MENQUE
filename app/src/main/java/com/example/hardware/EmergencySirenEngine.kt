package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class SirenMode(val label: String) {
    OFF("Apagada"),
    SIREN("Sirena"),
    WHISTLE("Silbato"),
}

data class SirenState(
    val mode: SirenMode = SirenMode.OFF,
    val volume: Float = 0.85f,
)

/**
 * High-carry emergency siren and rescue whistle synthesizer played through USAGE_ALARM
 * so audio remains audible during urgent field situations without bundling heavy MP3 files.
 */
class EmergencySirenEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _state = MutableStateFlow(SirenState())
    val state: StateFlow<SirenState> = _state.asStateFlow()

    @Volatile
    private var currentVolume: Float = 0.85f

    fun setMode(mode: SirenMode) {
        if (_state.value.mode == mode) return
        stopInternal()
        _state.update { it.copy(mode = mode) }
        if (mode != SirenMode.OFF) {
            startInternal(mode)
        }
    }

    fun toggleSiren() = setMode(if (_state.value.mode == SirenMode.SIREN) SirenMode.OFF else SirenMode.SIREN)

    fun toggleWhistle() = setMode(if (_state.value.mode == SirenMode.WHISTLE) SirenMode.OFF else SirenMode.WHISTLE)

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0.1f, 1.0f)
        currentVolume = clamped
        _state.update { it.copy(volume = clamped) }
        runCatching { audioTrack?.setVolume(clamped) }
    }

    private fun startInternal(mode: SirenMode) {
        playJob = scope.launch {
            val minBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(CHUNK_SAMPLES * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                _state.update { it.copy(mode = SirenMode.OFF) }
                return@launch
            }

            audioTrack = track
            runCatching {
                track.setVolume(currentVolume)
                track.play()
            }

            val buffer = ShortArray(CHUNK_SAMPLES)
            var phase = 0.0
            var elapsedSec = 0.0
            val dt = 1.0 / SAMPLE_RATE

            try {
                while (isActive) {
                    for (i in 0 until CHUNK_SAMPLES) {
                        val sample = when (mode) {
                            SirenMode.SIREN -> {
                                // Smooth wail sweep between 660 Hz and 1280 Hz every ~1.25s
                                val sweep = 0.5 + 0.5 * sin(2.0 * PI * 0.8 * elapsedSec)
                                val freq = 660.0 + 620.0 * sweep
                                phase += 2.0 * PI * freq * dt
                                (sin(phase) * 0.82 + sin(phase * 2.0) * 0.14)
                            }
                            SirenMode.WHISTLE -> {
                                // Rescue whistle trill around 2750 Hz in sharp bursts
                                val burstPos = elapsedSec % 1.4
                                val envelope = if (burstPos < 0.85) 1.0 else 0.0
                                val trill = sin(2.0 * PI * 32.0 * elapsedSec) * 90.0
                                val freq = 2760.0 + trill
                                phase += 2.0 * PI * freq * dt
                                sin(phase) * 0.90 * envelope
                            }
                            SirenMode.OFF -> 0.0
                        }
                        if (phase > 2.0 * PI * 1000.0) phase %= (2.0 * PI)
                        buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        elapsedSec += dt
                    }
                    val written = track.write(buffer, 0, buffer.size)
                    if (written < 0) break
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
                if (audioTrack === track) audioTrack = null
            }
        }
    }

    private fun stopInternal() {
        playJob?.cancel()
        playJob = null
        audioTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
            audioTrack = null
        }
    }

    fun release() {
        stopInternal()
        _state.update { it.copy(mode = SirenMode.OFF) }
        scope.cancel()
    }

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHUNK_SAMPLES = 2048
    }
}
