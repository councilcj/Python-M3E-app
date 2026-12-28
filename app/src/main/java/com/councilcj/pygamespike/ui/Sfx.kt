package com.councilcj.pygamespike.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/** Tiny synthesized sound effects: no audio files needed. */
object Sfx {
    private const val SR = 22050

    private fun tone(notes: List<Pair<Double, Int>>, vol: Double = 0.5): ShortArray {
        val out = ArrayList<Short>()
        for ((f, ms) in notes) {
            val n = SR * ms / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / SR
                val env = Math.exp(-3.0 * i / n) * minOf(1.0, i / 150.0)
                val s = if (f <= 0) 0.0 else Math.sin(2 * Math.PI * f * t) + 0.3 * Math.sin(4 * Math.PI * f * t)
                out.add((s * env * vol * 12000).toInt().coerceIn(-32767, 32767).toShort())
            }
        }
        return out.toShortArray()
    }

    private val successS by lazy { tone(listOf(660.0 to 70, 880.0 to 120)) }
    private val errorS by lazy { tone(listOf(230.0 to 110, 170.0 to 170)) }
    private val levelS by lazy { tone(listOf(523.0 to 80, 659.0 to 80, 784.0 to 80, 1047.0 to 240)) }
    private val popS by lazy { tone(listOf(900.0 to 40), 0.3) }

    private fun play(samples: ShortArray, on: Boolean) {
        if (!on) return
        Thread {
            try {
                val t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SR).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(samples.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                t.write(samples, 0, samples.size)
                t.play()
                Thread.sleep(samples.size * 1000L / SR + 150)
                t.release()
            } catch (_: Throwable) {}
        }.start()
    }

    fun success(on: Boolean) = play(successS, on)
    fun error(on: Boolean) = play(errorS, on)
    fun levelUp(on: Boolean) = play(levelS, on)
    fun pop(on: Boolean) = play(popS, on)
    fun combo(n: Int, on: Boolean) = play(tone(listOf((560.0 + 70 * minOf(n, 10)) to 60, (840.0 + 70 * minOf(n, 10)) to 90), 0.4), on)
}
