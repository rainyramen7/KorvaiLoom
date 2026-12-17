package com.korvailoom.app.ui.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltShimmerMathTest {

    @Test
    fun test_gravity_to_light_position_tracks_wrist_roll_monotonically_without_wrap() {
        // Upright neutral handheld angle (gx = 0, gy = 5.5) centers the specular beam at 0.5f
        assertEquals(0.5f, TiltShimmerMath.gravityToLightPosition(0f, 5.5f), 0.001f)

        // Rolling phone right (gx < 0) moves light right; rolling left (gx > 0) moves light left
        val right = TiltShimmerMath.gravityToLightPosition(gx = -4.0f, gy = 5.5f)
        val left = TiltShimmerMath.gravityToLightPosition(gx = 4.0f, gy = 5.5f)
        assertTrue("Rolling right must shift light right of center", right > 0.8f)
        assertTrue("Rolling left must shift light left of center", left < 0.2f)
        assertEquals(1.0f, right + left, 0.001f)

        // Extreme angles clamp cleanly in [0.02f, 0.98f] without wrapping
        assertEquals(0.98f, TiltShimmerMath.gravityToLightPosition(-25f, 15f), 0.001f)
        assertEquals(0.02f, TiltShimmerMath.gravityToLightPosition(25f, -15f), 0.001f)
    }

    @Test
    fun test_smooth_breath_and_metallic_cell_glint_peak() {
        assertEquals(0.28f, TiltShimmerMath.smooth(0f, 1f, alpha = 0.28f), 0.001f)

        // Subtle breathing stays tightly bounded around physical tilt position (never wraps!)
        val b0 = TiltShimmerMath.combineWithBreath(0.8f, 0.0f)
        val bQuarter = TiltShimmerMath.combineWithBreath(0.8f, 0.25f)
        val bThreeQuarter = TiltShimmerMath.combineWithBreath(0.8f, 0.75f)
        assertEquals(0.8f, b0, 0.001f)
        assertTrue(bQuarter > 0.8f && bQuarter < 0.83f)
        assertTrue(bThreeQuarter < 0.8f && bThreeQuarter > 0.77f)

        // Gaussian metallic cell glint peaks at 1.0 when beam hits the cell and tapers away
        val peak = TiltShimmerMath.metallicCellGlint(cellCenterX = 200f, beamX = 200f, beamRadius = 100f)
        val near = TiltShimmerMath.metallicCellGlint(cellCenterX = 250f, beamX = 200f, beamRadius = 100f)
        val far = TiltShimmerMath.metallicCellGlint(cellCenterX = 450f, beamX = 200f, beamRadius = 100f)
        assertEquals(1.0f, peak, 0.001f)
        assertTrue(near in 0.6f..0.9f)
        assertTrue(far < 0.05f)
    }

    @Test
    fun test_non_finite_guards_never_produce_nan() {
        assertEquals(0.5f, TiltShimmerMath.gravityToLightPosition(Float.NaN, 5.5f), 0.001f)
        assertEquals(0.5f, TiltShimmerMath.gravityToLightPosition(0f, Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(0.3f, TiltShimmerMath.smooth(0.3f, Float.NaN, 0.28f), 0.001f)
        assertEquals(0.5f, TiltShimmerMath.smooth(Float.NaN, Float.NaN, Float.NaN), 0.001f)
        assertTrue(TiltShimmerMath.combineWithBreath(Float.NaN, 0.25f).isFinite())
        assertEquals(0f, TiltShimmerMath.metallicCellGlint(Float.NaN, 100f, 50f), 0.001f)
    }
}
