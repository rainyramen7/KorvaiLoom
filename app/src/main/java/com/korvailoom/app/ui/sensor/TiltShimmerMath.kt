package com.korvailoom.app.ui.sensor

object TiltShimmerMath {
    private const val MAX_TILT_OFFSET = 0.45f
    private const val GRAVITY_NORM = 9.81f

    /**
     * Converts Android gravity vector (m/s^2) into a smooth horizontal metallic sheen shift.
     * Tilting the phone left/right (gx) dominates, with a gentle pitch contribution (gy)
     * so natural handheld angles make the woven zari glint organically.
     */
    fun gravityToTiltOffset(gx: Float, gy: Float): Float {
        if (!gx.isFinite() || !gy.isFinite()) return 0f
        val normX = (gx / GRAVITY_NORM).coerceIn(-1f, 1f)
        val normY = (gy / GRAVITY_NORM).coerceIn(-1f, 1f)
        val raw = normX * 0.42f + normY * 0.12f
        return raw.coerceIn(-MAX_TILT_OFFSET, MAX_TILT_OFFSET)
    }

    fun smooth(previous: Float, target: Float, alpha: Float = 0.14f): Float {
        val safePrev = if (previous.isFinite()) previous else 0f
        val safeTarget = if (target.isFinite()) target else safePrev
        val clamped = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 0f
        return safePrev + (safeTarget - safePrev) * clamped
    }

    fun combinePhase(basePhase: Float, tiltOffset: Float): Float {
        val safeBase = if (basePhase.isFinite()) basePhase else 0f
        val safeTilt = if (tiltOffset.isFinite()) tiltOffset else 0f
        val sum = (safeBase + safeTilt) % 1f
        return if (sum < 0f) sum + 1f else sum
    }
}
