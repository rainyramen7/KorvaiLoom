package com.korvailoom.app.ui.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoomGeometryTest {

    @Test
    fun test_frame_thickness_and_reed_scale_with_density_on_hidpi_phones() {
        // Standard modern 3x density phone: ~1080px wide canvas
        val geom = LoomGeometry.compute(canvasWidthPx = 1080f, canvasHeightPx = 1080f, density = 3f)

        // Frame thickness must scale to density (14dp..24dp -> 42px..72px), NOT clamp to raw 24px!
        assertTrue(
            "Expected density-scaled frameThickness in 42..72px, got ${geom.frameThickness}",
            geom.frameThickness in 42f..72f
        )
        assertTrue(
            "Expected density-scaled reedHeight in 36..60px, got ${geom.reedHeight}",
            geom.reedHeight in 36f..60f
        )
        assertEquals(1080f - geom.frameThickness * 2f - 12f * 3f, geom.loomSize, 0.01f)
        assertEquals((1080f - geom.loomSize) / 2f, geom.loomLeft, 0.01f)
        assertEquals((1080f - geom.loomSize) / 2f, geom.loomTop, 0.01f)
    }
}
