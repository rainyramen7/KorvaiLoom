package com.korvailoom.app.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin 16-bit PCM procedural synthesizer for Korvai Loom's subtle
 * Carnatic Mohanam raga chimes and tactile wooden pit-loom sounds.
 */
object CarnaticWaveSynth {
    const val SAMPLE_RATE = 22_050

    // Carnatic Mohanam Raga (Sa, Ri2, Ga3, Pa, Da2, Sa', Ri2', Ga3') in Hz
    val MOHANAM_FREQS = doubleArrayOf(
        261.63,
        293.66,
        329.63,
        392.00,
        440.00,
        523.25,
        587.33,
        659.25
    )

    /** Soft 24ms carved-wood & silk glide tick when stepping into a loom cell. */
    fun synthesizeShuttleTick(): ShortArray {
        val durationSec = 0.024
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / 32.0).coerceAtMost(1.0)
            val env = attack * exp(-t * 175.0) * tailFade(i, count, 48)
            val wood = 0.72 * sin(2.0 * PI * 740.0 * t) + 0.28 * sin(2.0 * PI * 1490.0 * t)
            out[i] = clampSample(wood * env * 0.24)
        }
        return out
    }

    /** Warm veena/tampura-like plucked Mohanam raga note as each silk shuttle locks. */
    fun synthesizeMohanamChime(noteIndex: Int): ShortArray {
        val safeIdx = ((noteIndex % MOHANAM_FREQS.size) + MOHANAM_FREQS.size) % MOHANAM_FREQS.size
        val freq = MOHANAM_FREQS[safeIdx]
        val durationSec = 0.30
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / 90.0).coerceAtMost(1.0)
            val env = attack * exp(-t * 9.5) * tailFade(i, count, 180)
            val wave = 0.64 * sin(2.0 * PI * freq * t) +
                0.24 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.5) +
                0.12 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 9.0)
            out[i] = clampSample(wave * env * 0.34)
        }
        return out
    }

    /** Warm low rosewood pit-loom reed beat-up thud. */
    fun synthesizeReedBeatUp(): ShortArray {
        val durationSec = 0.17
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / 40.0).coerceAtMost(1.0)
            val bodyEnv = attack * exp(-t * 24.0) * tailFade(i, count, 120)
            val knockEnv = attack * exp(-t * 140.0)
            val body = 0.78 * sin(2.0 * PI * 116.0 * t) + 0.22 * sin(2.0 * PI * 232.0 * t)
            val knock = 0.35 * sin(2.0 * PI * 460.0 * t)
            out[i] = clampSample((body * bodyEnv + knock * knockEnv) * 0.42)
        }
        return out
    }

    /** Serene staggered Mohanam triad (Sa, Ga3, Pa, Sa') blooming as the border tiles. */
    fun synthesizeBorderBloom(): ShortArray {
        val durationSec = 0.62
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val chordNotes = doubleArrayOf(261.63, 329.63, 392.00, 523.25)
        val staggerSec = 0.045

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for (n in chordNotes.indices) {
                val nt = t - n * staggerSec
                if (nt <= 0.0) continue
                val attack = (nt / 0.012).coerceAtMost(1.0)
                val env = attack * exp(-nt * 4.8)
                val f = chordNotes[n]
                mix += (0.72 * sin(2.0 * PI * f * nt) + 0.28 * sin(2.0 * PI * f * 2.0 * nt) * exp(-nt * 3.0)) * env
            }
            val fade = tailFade(i, count, 360)
            out[i] = clampSample((mix / chordNotes.size) * fade * 0.56)
        }
        return out
    }

    private fun tailFade(index: Int, total: Int, fadeSamples: Int): Double {
        val remaining = total - 1 - index
        if (remaining >= fadeSamples) return 1.0
        return (remaining.toDouble() / fadeSamples.coerceAtLeast(1)).coerceIn(0.0, 1.0)
    }

    private fun clampSample(normalized: Double): Short {
        val scaled = (normalized * 32767.0).roundToInt().coerceIn(-32767, 32767)
        return scaled.toShort()
    }

    /** Encodes a 16-bit mono PCM buffer into a canonical RIFF/WAVE byte array for SoundPool loading. */
    fun encodeWav(pcm: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataSize = pcm.size * 2
        val totalSize = 44 + dataSize
        val bytes = ByteArray(totalSize)

        fun writeAscii(offset: Int, text: String) {
            for (i in text.indices) bytes[offset + i] = text[i].code.toByte()
        }

        fun writeIntLE(offset: Int, value: Int) {
            bytes[offset] = (value and 0xFF).toByte()
            bytes[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            bytes[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            bytes[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }

        fun writeShortLE(offset: Int, value: Int) {
            bytes[offset] = (value and 0xFF).toByte()
            bytes[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }

        writeAscii(0, "RIFF")
        writeIntLE(4, 36 + dataSize)
        writeAscii(8, "WAVE")
        writeAscii(12, "fmt ")
        writeIntLE(16, 16) // PCM subchunk size
        writeShortLE(20, 1) // PCM format
        writeShortLE(22, 1) // Mono
        writeIntLE(24, sampleRate)
        writeIntLE(28, sampleRate * 2) // Byte rate (sampleRate * channels * bytesPerSample)
        writeShortLE(32, 2) // Block align
        writeShortLE(34, 16) // Bits per sample
        writeAscii(36, "data")
        writeIntLE(40, dataSize)

        var pos = 44
        for (sample in pcm) {
            val v = sample.toInt()
            bytes[pos++] = (v and 0xFF).toByte()
            bytes[pos++] = ((v ushr 8) and 0xFF).toByte()
        }
        return bytes
    }
}
