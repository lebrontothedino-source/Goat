package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    WHOOSH,
    HIT_LIGHT,
    HIT_HEAVY,
    PARRY,
    ENERGY,
    FINISHER,
    KO
}

class SoundEngine {

    @Volatile
    var enabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050
    private val cache: Map<SfxType, ShortArray> by lazy {
        mapOf(
            SfxType.WHOOSH to synthNoiseSweep(durationMs = 95, freqStart = 620f, freqEnd = 220f, amp = 0.25f),
            SfxType.HIT_LIGHT to synthImpact(durationMs = 90, baseFreq = 185f, noiseMix = 0.45f, amp = 0.48f),
            SfxType.HIT_HEAVY to synthImpact(durationMs = 175, baseFreq = 105f, noiseMix = 0.55f, amp = 0.70f),
            SfxType.PARRY to synthChime(durationMs = 210, f1 = 1320f, f2 = 1980f, amp = 0.45f),
            SfxType.ENERGY to synthNoiseSweep(durationMs = 180, freqStart = 280f, freqEnd = 920f, amp = 0.32f),
            SfxType.FINISHER to synthImpact(durationMs = 340, baseFreq = 82f, noiseMix = 0.5f, amp = 0.85f),
            SfxType.KO to synthImpact(durationMs = 420, baseFreq = 64f, noiseMix = 0.6f, amp = 0.90f)
        )
    }

    fun play(type: SfxType) {
        if (!enabled) return
        executor.execute {
            runCatching {
                val pcm = cache[type] ?: return@runCatching
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(pcm.size * 2)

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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 30L)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthImpact(durationMs: Int, baseFreq: Float, noiseMix: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 22f * (120f / durationMs.toFloat().coerceAtLeast(60f)))
            val freq = baseFreq * (1f - 0.55f * (i.toFloat() / count))
            val tone = sin(2.0 * PI * freq * t).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f)
            val mixed = (tone * (1f - noiseMix) + noise * noiseMix) * env * amp
            (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthNoiseSweep(durationMs: Int, freqStart: Float, freqEnd: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val progress = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val env = sin(progress * PI).toFloat()
            val freq = freqStart + (freqEnd - freqStart) * progress
            val tone = sin(2.0 * PI * freq * t).toFloat() * 0.6f
            val noise = (Random.nextFloat() * 2f - 1f) * 0.4f
            val mixed = (tone + noise) * env * amp
            (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthChime(durationMs: Int, f1: Float, f2: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 16f)
            val wave = (sin(2.0 * PI * f1 * t) + 0.6 * sin(2.0 * PI * f2 * t)).toFloat() * 0.62f
            val mixed = wave * env * amp
            (mixed.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
