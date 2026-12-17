package com.korvailoom.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CarnaticWaveSynthTest {

    @Test
    fun test_synthesized_buffers_are_non_empty_bounded_and_click_free() {
        val tick = CarnaticWaveSynth.synthesizeShuttleTick()
        val chime = CarnaticWaveSynth.synthesizeMohanamChime(0)
        val chimeHigh = CarnaticWaveSynth.synthesizeMohanamChime(12) // wraps safely
        val chimeNeg = CarnaticWaveSynth.synthesizeMohanamChime(-3) // negative wrap safely
        val beat = CarnaticWaveSynth.synthesizeReedBeatUp()
        val bloom = CarnaticWaveSynth.synthesizeBorderBloom()

        for (buf in listOf(tick, chime, chimeHigh, chimeNeg, beat, bloom)) {
            assertTrue("Buffer must have samples", buf.size > 200)
            // Must contain real audible waveform (not all zeros) and stay within 16-bit headroom
            assertTrue("Buffer must not be silent", buf.any { abs(it.toInt()) > 500 })
            assertTrue("Peak amplitude must remain within 16-bit bounds", buf.all { abs(it.toInt()) <= 32767 })
            // Soft start and fade-out tail prevent audible speaker pops
            assertTrue("Start sample must be near zero", abs(buf.first().toInt()) < 400)
            assertTrue("End sample must fade near zero", abs(buf.last().toInt()) < 400)
        }
    }

    @Test
    fun test_mohanam_scale_is_strictly_ascending() {
        val freqs = CarnaticWaveSynth.MOHANAM_FREQS
        assertTrue(freqs.size >= 5)
        for (i in 1 until freqs.size) {
            assertTrue("Mohanam scale must ascend", freqs[i] > freqs[i - 1])
        }
    }

    @Test
    fun test_encode_wav_produces_valid_riff_wave_header_and_payload() {
        val pcm = shortArrayOf(0, 1024, -1024, 32767, -32767)
        val wav = CarnaticWaveSynth.encodeWav(pcm)
        assertEquals(44 + pcm.size * 2, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        // Verify little-endian encoding of second sample (1024 = 0x0400 -> [0x00, 0x04])
        assertEquals(0x00.toByte(), wav[46])
        assertEquals(0x04.toByte(), wav[47])
    }
}
