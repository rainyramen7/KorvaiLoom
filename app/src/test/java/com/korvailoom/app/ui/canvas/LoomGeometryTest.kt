package com.korvailoom.app.ui.canvas

import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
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

    @Test
    fun test_tile_detail_buckets_align_to_exact_subpixel_multiples_and_stay_stable_during_tiling() {
        for (gridSize in listOf(5, 6, 7)) {
            val compact = WovenTileCache.selectTileDetail(gridSize, tileSizePx = 42f)
            assertEquals(TileDetailBucket.COMPACT, compact.bucket)
            assertEquals(2, compact.steps)
            assertEquals(0, compact.bitmapPx % (gridSize * compact.steps))

            val standard = WovenTileCache.selectTileDetail(gridSize, tileSizePx = 180f)
            assertEquals(TileDetailBucket.STANDARD, standard.bucket)
            assertEquals(4, standard.steps)
            assertEquals(0, standard.bitmapPx % (gridSize * standard.steps))

            // Full tiling reveal animation range (330px..950px) must map to the single LARGE bucket
            val largeStart = WovenTileCache.selectTileDetail(gridSize, tileSizePx = 950f)
            val largeEnd = WovenTileCache.selectTileDetail(gridSize, tileSizePx = 330f)
            assertEquals(TileDetailBucket.LARGE, largeStart.bucket)
            assertEquals(largeStart, largeEnd)
            assertEquals(0, largeStart.bitmapPx % (gridSize * largeStart.steps))
        }
    }

    @Test
    fun test_woven_snapshot_cached_hashcode_matches_equality() {
        val cellsA = List(5) { r -> List(5) { c -> WovenCell(if ((r + c) % 2 == 0) SilkColor.Z else SilkColor.C) } }
        val cellsB = List(5) { r -> List(5) { c -> WovenCell(if ((r + c) % 2 == 0) SilkColor.Z else SilkColor.C) } }
        val snapA = WovenSnapshot(gridSize = 5, mirrorRepeat = true, cells = cellsA)
        val snapB = WovenSnapshot(gridSize = 5, mirrorRepeat = true, cells = cellsB)

        assertEquals(snapA, snapB)
        assertEquals(snapA.hashCode(), snapB.hashCode())
    }
}
