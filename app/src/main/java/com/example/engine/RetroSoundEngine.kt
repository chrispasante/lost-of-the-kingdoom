package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

enum class GameSoundEffect {
    SLASH_LIGHT,
    SLASH_HEAVY,
    HIT_ENEMY,
    PARRY_CLANG,
    BLOCK_SHIELD,
    PLAYER_HURT,
    SPELL_CAST,
    HEAL_CHIME,
    CHEST_LOOT,
    LEVEL_UP,
    PORTAL_WARP,
    BOSS_ROAR,
    BOSS_VICTORY
}

/**
 * Lightweight zero-asset 16-bit PCM procedural retro chiptune sound engine.
 * Pre-computes all waveform buffers once and plays asynchronously off the render thread.
 */
class RetroSoundEngine {

    private companion object {
        const val SAMPLE_RATE = 22050
    }

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "eldoria-audio").apply { isDaemon = true }
    }

    private val waveformCache: Map<GameSoundEffect, ShortArray> by lazy {
        mapOf(
            GameSoundEffect.SLASH_LIGHT to synthSweep(460f, 180f, 75, square = true, amp = 0.28f),
            GameSoundEffect.SLASH_HEAVY to synthSweep(320f, 95f, 130, square = true, amp = 0.38f),
            GameSoundEffect.HIT_ENEMY to synthSweep(210f, 80f, 80, square = false, amp = 0.42f),
            GameSoundEffect.PARRY_CLANG to synthDualTone(980f, 1480f, 145, amp = 0.40f),
            GameSoundEffect.BLOCK_SHIELD to synthSweep(240f, 140f, 65, square = false, amp = 0.30f),
            GameSoundEffect.PLAYER_HURT to synthSweep(170f, 65f, 150, square = true, amp = 0.44f),
            GameSoundEffect.SPELL_CAST to synthSweep(360f, 880f, 150, square = false, amp = 0.32f),
            GameSoundEffect.HEAL_CHIME to synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f), 70, amp = 0.30f),
            GameSoundEffect.CHEST_LOOT to synthArpeggio(floatArrayOf(587.33f, 783.99f, 1046.50f), 85, amp = 0.34f),
            GameSoundEffect.LEVEL_UP to synthArpeggio(floatArrayOf(440f, 554.37f, 659.25f, 880f), 90, amp = 0.36f),
            GameSoundEffect.PORTAL_WARP to synthSweep(280f, 920f, 210, square = false, amp = 0.32f),
            GameSoundEffect.BOSS_ROAR to synthSweep(140f, 52f, 260, square = true, amp = 0.46f),
            GameSoundEffect.BOSS_VICTORY to synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.5f), 110, amp = 0.38f)
        )
    }

    @Volatile
    private var released = false

    fun play(effect: GameSoundEffect, masterVolume: Float, sfxVolume: Float) {
        if (released) return
        val gain = (masterVolume * sfxVolume).coerceIn(0f, 1f)
        if (gain <= 0.02f) return

        runCatching {
            executor.execute {
                if (released) return@execute
                playBufferBlocking(waveformCache[effect] ?: return@execute, gain)
            }
        }
    }

    fun release() {
        released = true
        runCatching { executor.shutdownNow() }
    }

    private fun playBufferBlocking(samples: ShortArray, gain: Float) {
        runCatching {
            val byteCount = samples.size * 2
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteCount)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.setVolume(gain)
            track.play()
            val waitMs = ((samples.size * 1000L) / SAMPLE_RATE) + 25L
            Thread.sleep(waitMs)
            track.stop()
            track.release()
        }
    }

    private fun synthSweep(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        square: Boolean,
        amp: Float
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += (2.0 * PI * freq) / SAMPLE_RATE
            val raw = sin(phase)
            val wave = if (square) (if (raw >= 0.0) 1.0 else -1.0) else raw
            val env = (1f - t) * (1f - t * 0.25f)
            out[i] = (wave * amp * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthDualTone(freqA: Float, freqB: Float, durationMs: Int, amp: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val time = i.toDouble() / SAMPLE_RATE
            val wave = (sin(2.0 * PI * freqA * time) + sin(2.0 * PI * freqB * time)) * 0.5
            val env = (1f - t)
            out[i] = (wave * amp * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthArpeggio(notesHz: FloatArray, noteMs: Int, amp: Float): ShortArray {
        val samplesPerNote = (SAMPLE_RATE * noteMs) / 1000
        val out = ShortArray(samplesPerNote * notesHz.size)
        for (n in notesHz.indices) {
            val freq = notesHz[n]
            val offset = n * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toFloat() / samplesPerNote
                val time = i.toDouble() / SAMPLE_RATE
                val wave = sin(2.0 * PI * freq * time)
                val env = (1f - t * 0.7f)
                out[offset + i] = (wave * amp * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }
}
