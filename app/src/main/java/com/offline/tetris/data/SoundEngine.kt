package com.offline.tetris.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.offline.tetris.game.GameSoundEvent
import java.util.EnumMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val sampleRate = 22_050
    private val executor = Executors.newSingleThreadExecutor()
    private val tracks = EnumMap<GameSoundEvent, AudioTrack>(GameSoundEvent::class.java)
    @Volatile
    private var released = false

    init {
        executor.execute {
            if (released) return@execute
            GameSoundEvent.entries.forEach { event ->
                val pcm = synthesize(event)
                val track = createStaticTrack(pcm)
                if (track != null) {
                    tracks[event] = track
                }
            }
        }
    }

    fun play(event: GameSoundEvent) {
        if (released) return
        executor.execute {
            if (released) return@execute
            val track = tracks[event] ?: return@execute
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.reloadStaticData()
                track.play()
            }
        }
    }

    fun release() {
        released = true
        executor.execute {
            tracks.values.forEach { track ->
                runCatching {
                    track.stop()
                    track.release()
                }
            }
            tracks.clear()
        }
        executor.shutdown()
    }

    private fun createStaticTrack(pcm: ShortArray): AudioTrack? = runCatching {
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(byteSize)
            .build()
        track.write(pcm, 0, pcm.size)
        track
    }.getOrNull()

    private fun synthesize(event: GameSoundEvent): ShortArray = when (event) {
        GameSoundEvent.MOVE -> tone(320.0, 320.0, 28, 0.22, Waveform.TRIANGLE, decay = 8.0)
        GameSoundEvent.ROTATE -> tone(440.0, 620.0, 45, 0.25, Waveform.SQUARE, decay = 7.0)
        GameSoundEvent.SOFT_DROP -> tone(220.0, 200.0, 20, 0.16, Waveform.SINE, decay = 10.0)
        GameSoundEvent.HARD_DROP -> tone(185.0, 72.0, 72, 0.40, Waveform.TRIANGLE, decay = 6.5)
        GameSoundEvent.LOCK -> tone(165.0, 145.0, 36, 0.22, Waveform.SINE, decay = 9.0)
        GameSoundEvent.HOLD -> tone(360.0, 500.0, 50, 0.22, Waveform.TRIANGLE, decay = 6.0)
        GameSoundEvent.LINE_CLEAR -> arpeggio(doubleArrayOf(523.25, 659.25, 783.99), 52, 0.28, Waveform.SQUARE)
        GameSoundEvent.SPECIAL_CLEAR -> arpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 62, 0.30, Waveform.SQUARE)
        GameSoundEvent.LEVEL_UP -> arpeggio(doubleArrayOf(587.33, 739.99, 880.0, 1174.66), 72, 0.28, Waveform.TRIANGLE)
        GameSoundEvent.GAME_OVER -> arpeggio(doubleArrayOf(392.0, 329.63, 261.63), 135, 0.30, Waveform.SQUARE)
        GameSoundEvent.VICTORY -> arpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 88, 0.30, Waveform.TRIANGLE)
    }

    private fun tone(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        volume: Double,
        waveform: Waveform,
        decay: Double
    ): ShortArray {
        val sampleCount = (sampleRate * durationMs) / 1000
        val out = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / sampleCount
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-decay * t) * (1.0 - (if (t < 0.04) 1.0 - t / 0.04 else 0.0))
            val sample = waveSample(phase, waveform) * env * volume
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun arpeggio(
        notes: DoubleArray,
        noteDurationMs: Int,
        volume: Double,
        waveform: Waveform
    ): ShortArray {
        val segments = notes.map { freq ->
            tone(freq, freq * 1.01, noteDurationMs, volume, waveform, decay = 3.8)
        }
        val totalSize = segments.sumOf { it.size }
        val result = ShortArray(totalSize)
        var offset = 0
        for (seg in segments) {
            seg.copyInto(result, offset)
            offset += seg.size
        }
        return result
    }

    private fun waveSample(phase: Double, waveform: Waveform): Double {
        val s = sin(phase)
        return when (waveform) {
            Waveform.SINE -> s
            Waveform.SQUARE -> if (s >= 0.0) 0.72 else -0.72
            Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(s)
        }
    }

    private enum class Waveform { SINE, SQUARE, TRIANGLE }
}
