package com.korvailoom.app.ui.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltShimmerMathTest {

    @Test
    fun test_gravity_to_tilt_offset_clamps_and_responds_smoothly() {
        // Flat phone (gx = 0, gy = 0) -> 0 tilt offset
        assertEquals(0f, TiltShimmerMath.gravityToTiltOffset(0f, 0f), 0.001f)

        // Tilting right vs left produces opposite signed shifts
        val tiltRight = TiltShimmerMath.gravityToTiltOffset(gx = 5.0f, gy = 0f)
        val tiltLeft = TiltShimmerMath.gravityToTiltOffset(gx = -5.0f, gy = 0f)
        assertTrue(tiltRight > 0.1f)
        assertEquals(-tiltRight, tiltLeft, 0.001f)

        // Extreme gravity values clamp smoothly inside [-0.45f, 0.45f]
        assertTrue(TiltShimmerMath.gravityToTiltOffset(30f, 30f) <= 0.45f)
        assertTrue(TiltShimmerMath.gravityToTiltOffset(-30f, -30f) >= -0.45f)
    }

    @Test
    fun test_low_pass_filter_and_combine_phase_wrap_cleanly_in_unit_interval() {
        val smoothed = TiltShimmerMath.smooth(previous = 0f, target = 1f, alpha = 0.2f)
        assertEquals(0.2f, smoothed, 0.001f)

        assertEquals(0.75f, TiltShimmerMath.combinePhase(0.5f, 0.25f), 0.001f)
        assertEquals(0.15f, TiltShimmerMath.combinePhase(0.9f, 0.25f), 0.001f)
        assertEquals(0.85f, TiltShimmerMath.combinePhase(0.1f, -0.25f), 0.001f)
    }

    @Test
    fun test_pitch_clamping_and_non_finite_guards_never_produce_nan() {
        // Pitch (gy) contributes gently and symmetrically
        val pitchPos = TiltShimmerMath.gravityToTiltOffset(0f, 6f)
        val pitchNeg = TiltShimmerMath.gravityToTiltOffset(0f, -6f)
        assertTrue(pitchPos > 0f)
        assertEquals(-pitchPos, pitchNeg, 0.001f)

        // Out-of-range alpha clamps cleanly to [0, 1]
        assertEquals(0f, TiltShimmerMath.smooth(0f, 1f, alpha = -0.5f), 0.001f)
        assertEquals(1f, TiltShimmerMath.smooth(0f, 1f, alpha = 2.0f), 0.001f)

        // NaN / Infinity inputs are rejected safely without poisoning state
        assertEquals(0f, TiltShimmerMath.gravityToTiltOffset(Float.NaN, 0f), 0.001f)
        assertEquals(0f, TiltShimmerMath.gravityToTiltOffset(0f, Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(0.3f, TiltShimmerMath.smooth(0.3f, Float.NaN, 0.2f), 0.001f)
        assertEquals(0f, TiltShimmerMath.smooth(Float.NaN, Float.NaN, Float.NaN), 0.001f)
        assertTrue(TiltShimmerMath.combinePhase(Float.NaN, 0.2f).isFinite())
    }
}
