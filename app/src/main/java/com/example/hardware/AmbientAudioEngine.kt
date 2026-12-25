package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AMBIENT_TRACKS
import com.example.model.AmbientTrack
import com.example.model.WaveShape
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
import kotlin.math.sin

data class AudioPlayerState(
    val trackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val progressSec: Int = 0,
    val volume: Float = 0.6f,
) {
    val currentTrack: AmbientTrack get() = AMBIENT_TRACKS[trackIndex.coerceIn(AMBIENT_TRACKS.indices)]
}

/**
 * Leak-free native ambient chord synthesizer built on a single reusable AudioTrack.
 * Fixes the unbounded OscillatorNode array and AudioContext recreation bugs from the web app.
 */
class AmbientAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    @Volatile
    private var currentVolume: Float = 0.6f

    @Volatile
    private var currentTrackIndex: Int = 0

    fun togglePlayPause() {
        if (_state.value.isPlaying) {
            pause()
        } else {
            playTrack(_state.value.trackIndex)
        }
    }

    fun selectTrack(index: Int, autoPlay: Boolean = true) {
        val wrapped = ((index % AMBIENT_TRACKS.size) + AMBIENT_TRACKS.size) % AMBIENT_TRACKS.size
        currentTrackIndex = wrapped
        _state.value = _state.value.copy(trackIndex = wrapped, progressSec = 0)
        if (autoPlay || _state.value.isPlaying) {
            playTrack(wrapped)
        }
    }

    fun nextTrack() = selectTrack(_state.value.trackIndex + 1, autoPlay = _state.value.isPlaying)

    fun previousTrack() = selectTrack(_state.value.trackIndex - 1, autoPlay = _state.value.isPlaying)

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        currentVolume = clamped
        _state.value = _state.value.copy(volume = clamped)
    }

    fun playTrack(index: Int) {
        val wrapped = ((index % AMBIENT_TRACKS.size) + AMBIENT_TRACKS.size) % AMBIENT_TRACKS.size
        currentTrackIndex = wrapped
        _state.value = _state.value.copy(trackIndex = wrapped, isPlaying = true, progressSec = 0)

        if (synthJob?.isActive != true) {
            startSynthLoop()
        }
        startProgressTimer()
    }

    fun pause() {
        progressJob?.cancel()
        progressJob = null
        synthJob?.cancel()
        synthJob = null
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun release() {
        pause()
    }

    private fun startProgressTimer() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && _state.value.isPlaying) {
                delay(1000L)
                val curr = _state.value
                val nextProgress = curr.progressSec + 1
                if (nextProgress >= curr.currentTrack.durationSec) {
                    val nextIdx = (curr.trackIndex + 1) % AMBIENT_TRACKS.size
                    currentTrackIndex = nextIdx
                    _state.value = curr.copy(trackIndex = nextIdx, progressSec = 0)
                } else {
                    _state.value = curr.copy(progressSec = nextProgress)
                }
            }
        }
    }

    private fun startSynthLoop() {
        synthJob?.cancel()
        synthJob = scope.launch {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuffer * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val chunkSize = 1024
            val buffer = ShortArray(chunkSize)
            val notePeriodSamples = (sampleRate * 2.0).toInt()
            var sampleCursor = 0L
            var phase = 0.0
            var overtonePhase = 0.0

            try {
                track.play()
                while (isActive) {
                    val ambient = AMBIENT_TRACKS[currentTrackIndex]
                    val noteIndex = ((sampleCursor / notePeriodSamples) % ambient.frequenciesHz.size).toInt()
                    val baseFreq = ambient.frequenciesHz[noteIndex]
                    val harmonicFreq = baseFreq * 0.5
                    val vol = currentVolume * 0.22

                    for (i in 0 until chunkSize) {
                        val posInNote = (sampleCursor % notePeriodSamples).toDouble() / notePeriodSamples.toDouble()
                        val envelope = when {
                            posInNote < 0.16 -> posInNote / 0.16
                            posInNote > 0.72 -> ((1.0 - posInNote) / 0.28).coerceAtLeast(0.0)
                            else -> 1.0
                        }

                        val mainWave = when (ambient.waveShape) {
                            WaveShape.SINE -> sin(phase)
                            WaveShape.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                        }
                        val subWave = sin(overtonePhase) * 0.28
                        val sampleValue = (mainWave * 0.72 + subWave) * envelope * vol

                        buffer[i] = (sampleValue.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

                        phase += (2.0 * PI * baseFreq) / sampleRate
                        overtonePhase += (2.0 * PI * harmonicFreq) / sampleRate
                        if (phase > 2.0 * PI) phase -= 2.0 * PI
                        if (overtonePhase > 2.0 * PI) overtonePhase -= 2.0 * PI
                        sampleCursor++
                    }

                    val written = track.write(buffer, 0, chunkSize)
                    if (written < 0) break
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                runCatching { track.release() }
            }
        }
    }
}
