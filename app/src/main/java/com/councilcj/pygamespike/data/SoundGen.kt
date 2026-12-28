package com.councilcj.pygamespike.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.ByteArrayOutputStream

/** sfxr-style retro sound generator. wave: 0 square, 1 saw, 2 sine, 3 noise. */
data class SfxParams(
    val wave: Int = 0, val freq: Float = 600f, val slide: Float = 0f,
    val dur: Float = 0.3f, val decay: Float = 2f, val vibrato: Float = 0f,
)

object SoundGen {
    const val SR = 22050

    val presets: Map<String, SfxParams> = linkedMapOf(
        "Coin" to SfxParams(0, 900f, 0.6f, 0.22f, 2.5f),
        "Jump" to SfxParams(0, 280f, 1.6f, 0.3f, 1.5f),
        "Hit" to SfxParams(3, 220f, -0.5f, 0.2f, 2.0f),
        "Laser" to SfxParams(1, 1400f, -0.85f, 0.25f, 1.2f),
        "Power-up" to SfxParams(0, 380f, 1.3f, 0.55f, 1.0f, 0.12f),
        "Boom" to SfxParams(3, 110f, -0.8f, 0.9f, 1.6f),
    )

    fun render(p: SfxParams): ShortArray {
        val n = (SR * p.dur).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var phase = 0.0
        var noise = 0.0
        val rnd = java.util.Random(42)
        for (i in 0 until n) {
            val t = i.toDouble() / n
            var f = p.freq * (1.0 + p.slide * t) * (1.0 + p.vibrato * Math.sin(2 * Math.PI * 30 * t * p.dur))
            f = f.coerceAtLeast(20.0)
            val prev = phase
            phase += f / SR
            val frac = phase - Math.floor(phase)
            val s = when (p.wave) {
                0 -> if (frac < 0.5) 1.0 else -1.0
                1 -> 2 * frac - 1
                2 -> Math.sin(2 * Math.PI * phase)
                else -> { if (Math.floor(phase) != Math.floor(prev)) noise = rnd.nextDouble() * 2 - 1; noise }
            }
            val env = Math.pow(1.0 - t, p.decay.toDouble()) * minOf(1.0, i / 80.0)
            out[i] = (s * env * 0.6 * 32767).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** 16-bit mono PCM WAV. */
    fun wav(samples: ShortArray): ByteArray {
        val data = samples.size * 2
        val b = ByteArrayOutputStream()
        fun i32(v: Int) { b.write(v and 255); b.write(v shr 8 and 255); b.write(v shr 16 and 255); b.write(v shr 24 and 255) }
        fun i16(v: Int) { b.write(v and 255); b.write(v shr 8 and 255) }
        b.write("RIFF".toByteArray()); i32(36 + data); b.write("WAVEfmt ".toByteArray())
        i32(16); i16(1); i16(1); i32(SR); i32(SR * 2); i16(2); i16(16)
        b.write("data".toByteArray()); i32(data)
        samples.forEach { i16(it.toInt()) }
        return b.toByteArray()
    }

    fun play(samples: ShortArray) {
        Thread {
            try {
                val t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SR).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(samples.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                t.write(samples, 0, samples.size); t.play()
                Thread.sleep(samples.size * 1000L / SR + 150); t.release()
            } catch (_: Throwable) {}
        }.start()
    }
}
