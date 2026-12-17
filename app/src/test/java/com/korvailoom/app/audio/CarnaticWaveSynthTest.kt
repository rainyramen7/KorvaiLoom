package com.korvailoom.app.audio

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CarnaticWaveSynthTest {

    @Test
    fun test_synthesized_buffers_are_non_empty_bounded_and_click_free() {
        val tick = CarnaticWaveSynth.synthesizeShuttleTick()
        val chime = CarnaticWaveSynth.synthesizeMohanamChime(0)
        val chimeHigh = CarnaticWaveSynth.synthesizeMohanamChime(12) // wraps safely
        val beat = CarnaticWaveSynth.synthesizeReedBeatUp()
        val bloom = CarnaticWaveSynth.synthesizeBorderBloom()

        for (buf in listOf(tick, chime, chimeHigh, beat, bloom)) {
            assertTrue("Buffer must have samples", buf.size > 200)
            // Must contain real audible waveform (not all zeros)
            assertTrue("Buffer must not be silent", buf.any { abs(it.toInt()) > 500 })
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
}
