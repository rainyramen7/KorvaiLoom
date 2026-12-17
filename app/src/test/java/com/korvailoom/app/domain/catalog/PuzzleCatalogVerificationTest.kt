package com.korvailoom.app.domain.catalog

import com.korvailoom.app.domain.engine.KorvaiLoomEngine
import com.korvailoom.app.domain.model.Axis
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomVolume
import com.korvailoom.app.domain.model.SilkColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleCatalogVerificationTest {

    @Test
    fun test_catalog_structure_volumes_and_saree_progression() {
        val sarees = PuzzleCatalog.sarees
        assertEquals("Expected exactly 10 Kanchipuram Sarees", 10, sarees.size)
        assertEquals("Expected exactly 50 total motif bands", 50, PuzzleCatalog.allLevels.size)

        val sareeIds = sarees.map { it.id }.toSet()
        assertEquals(10, sareeIds.size)
        val levelIds = PuzzleCatalog.allLevels.map { it.id }.toSet()
        assertEquals(50, levelIds.size)

        // Exact 3-volume distribution: 3 Foundations, 4 Interlace, 3 Heirloom
        assertEquals(3, PuzzleCatalog.sareesByVolume[LoomVolume.FOUNDATIONS]?.size)
        assertEquals(4, PuzzleCatalog.sareesByVolume[LoomVolume.INTERLACE]?.size)
        assertEquals(3, PuzzleCatalog.sareesByVolume[LoomVolume.HEIRLOOM]?.size)

        sarees.forEachIndexed { idx, saree ->
            assertEquals(idx, saree.index)
            assertTrue(saree.tamilName.isNotBlank())
            assertTrue(saree.englishName.isNotBlank())
            assertEquals("Saree ${saree.id} must have 5 bands", 5, saree.bands.size)
            saree.bands.forEachIndexed { bIdx, band ->
                assertEquals(saree.id, band.sareeId)
                assertEquals(bIdx, band.bandIndex)
                assertTrue(band.tamilName.isNotBlank())
                assertTrue(band.englishName.isNotBlank())
                assertTrue(band.heritageNote.isNotBlank())
                assertEquals(band, PuzzleCatalog.getLevel(band.id))
            }
            assertEquals(saree, PuzzleCatalog.getSaree(saree.id))
        }

        // Volume I (Foundations): 5x5 -> 6x6, 0 crossings
        val foundations = PuzzleCatalog.sareesByVolume[LoomVolume.FOUNDATIONS]!!
        assertTrue(foundations.flatMap { it.bands }.all { it.gridSize in 5..6 && it.crossings.isEmpty() })
        assertTrue(foundations.flatMap { it.bands }.any { SilkColor.E in it.endpoints.keys })

        // Volume II (Interlace): 6x6, 1..2 crossings each
        val interlace = PuzzleCatalog.sareesByVolume[LoomVolume.INTERLACE]!!
        assertTrue(interlace.flatMap { it.bands }.all { it.gridSize == 6 && it.crossings.size in 1..2 })
        assertTrue(interlace.flatMap { it.bands }.any { SilkColor.K in it.endpoints.keys })
        assertTrue(interlace.flatMap { it.bands }.any { SilkColor.B in it.endpoints.keys })

        // Volume III (Heirloom): 6x6 -> 7x7, 2..3 crossings each
        val heirloom = PuzzleCatalog.sareesByVolume[LoomVolume.HEIRLOOM]!!
        assertTrue(heirloom.flatMap { it.bands }.all { it.gridSize in 6..7 && it.crossings.size in 2..3 })
        assertTrue(heirloom.flatMap { it.bands }.any { SilkColor.I in it.endpoints.keys })
        assertTrue(heirloom.flatMap { it.bands }.any { SilkColor.A in it.endpoints.keys })
        assertTrue(heirloom.flatMap { it.bands }.any { SilkColor.V in it.endpoints.keys })
    }

    @Test
    fun test_all_50_levels_are_valid_and_engine_solvable() {
        for (level in PuzzleCatalog.allLevels) {
            val n = level.gridSize
            assertEquals(
                "Canonical keys must match endpoints for ${level.id}",
                level.endpoints.keys,
                level.canonicalSolution.keys
            )

            // Verify endpoints are in-bounds, distinct, and not on crossings
            val allEndpoints = mutableSetOf<GridCell>()
            for ((color, pair) in level.endpoints) {
                for (ep in listOf(pair.first, pair.second)) {
                    assertTrue("${level.id} endpoint $ep out of bounds", ep.row in 0 until n && ep.col in 0 until n)
                    assertTrue("${level.id} duplicate endpoint $ep for $color", allEndpoints.add(ep))
                    assertFalse("${level.id} endpoint $ep sits on crossing", ep in level.crossings)
                }
            }

            // Verify canonical solution paths directly & via full engine replay
            val crossingHoriz = mutableSetOf<GridCell>()
            val crossingVert = mutableSetOf<GridCell>()
            var state = KorvaiLoomEngine.initialState(level)

            for ((color, path) in level.canonicalSolution) {
                val (e1, e2) = level.endpoints[color]!!
                assertTrue("${level.id} $color path length >= 2", path.size >= 2)
                assertEquals("${level.id} $color must start at endpoint 1", e1, path.first())
                assertEquals("${level.id} $color must end at endpoint 2", e2, path.last())

                val pre = state.paths
                state = KorvaiLoomEngine.beginDrag(state, path.first())
                for (i in 1 until path.size) {
                    assertTrue(
                        "${level.id} $color step ${path[i - 1]} -> ${path[i]} not orthogonal",
                        path[i - 1].isOrthogonallyAdjacentTo(path[i])
                    )
                    state = KorvaiLoomEngine.stepDrag(state, path[i])
                    if (path[i] in level.crossings) {
                        val axis = path[i - 1].axisTo(path[i])!!
                        if (axis == Axis.HORIZONTAL) crossingHoriz.add(path[i])
                        else crossingVert.add(path[i])
                    }
                }
                state = KorvaiLoomEngine.endDrag(state, pre)
            }

            assertEquals("${level.id} all crossings must have horizontal traversal", level.crossings, crossingHoriz)
            assertEquals("${level.id} all crossings must have vertical traversal", level.crossings, crossingVert)
            assertTrue("${level.id} must be solved after canonical engine replay", KorvaiLoomEngine.isSolved(state))
            val snap = KorvaiLoomEngine.buildWovenSnapshot(state)
            assertNotNull("${level.id} snapshot must be non-null when solved", snap)
        }
    }
}
