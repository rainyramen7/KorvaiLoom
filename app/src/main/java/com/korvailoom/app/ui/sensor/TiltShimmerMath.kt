package com.korvailoom.app.ui.sensor

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object TiltShimmerMath {
    private const val ROLL_FULL_RANGE = 5.2f // ~32 deg natural wrist tilt sweeps full cloth width
    private const val NEUTRAL_PITCH_GY = 5.5f // ~35 deg comfortable handheld portrait angle
    private const val PITCH_RANGE = 6.5f

    /**
     * Maps Android portrait gravity (m/s^2) directly into a clamped specular light position
     * in [0.02f, 0.98f] with NO modulo wraparound or teleportation.
     * Rolling right (gx < 0) glides light rightward; rolling left (gx > 0) glides light leftward.
     */
    fun gravityToLightPosition(gx: Float, gy: Float): Float {
        if (!gx.isFinite() || !gy.isFinite()) return 0.5f
        val roll = (-gx / ROLL_FULL_RANGE).coerceIn(-1f, 1f) * 0.48f
        val pitch = ((gy - NEUTRAL_PITCH_GY) / PITCH_RANGE).coerceIn(-1f, 1f) * 0.10f
        return (0.5f + roll + pitch).coerceIn(0.02f, 0.98f)
    }

    /** Responsive exponential low-pass filter with NaN/Infinity guards. */
    fun smooth(previous: Float, target: Float, alpha: Float = 0.28f): Float {
        val safePrev = if (previous.isFinite()) previous else 0.5f
        val safeTarget = if (target.isFinite()) target else safePrev
        val clamped = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 0f
        return safePrev + (safeTarget - safePrev) * clamped
    }

    /**
     * Adds an ultra-subtle breathing lustre around the physical tilt position without ever
     * wrapping or overriding the user's wrist motion.
     */
    fun combineWithBreath(
        lightPos: Float,
        breathPhase: Float,
        amplitude: Float = 0.018f
    ): Float {
        val safePos = if (lightPos.isFinite()) lightPos else 0.5f
        val safeBreath = if (breathPhase.isFinite()) breathPhase else 0f
        val safeAmp = if (amplitude.isFinite()) amplitude.coerceIn(0f, 0.1f) else 0f
        val ripple = (sin(safeBreath * 2.0 * PI) * safeAmp).toFloat()
        return (safePos + ripple).coerceIn(0f, 1f)
    }

    /**
     * Gaussian specular intensity in (0f, 1f] for a metallic Zari gold thread cell at
     * [cellCenterX] illuminated by a tilt-driven light beam at [beamX].
     */
    fun metallicCellGlint(cellCenterX: Float, beamX: Float, beamRadius: Float): Float {
        if (!cellCenterX.isFinite() || !beamX.isFinite() || !beamRadius.isFinite()) return 0f
        val r = beamRadius.coerceAtLeast(1f)
        val d = (cellCenterX - beamX) / r
        return exp(-(d * d).toDouble()).toFloat().coerceIn(0f, 1f)
    }
}
