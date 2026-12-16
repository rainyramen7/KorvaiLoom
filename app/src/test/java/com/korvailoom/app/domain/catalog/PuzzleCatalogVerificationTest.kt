package com.korvailoom.app.domain.catalog

import com.korvailoom.app.domain.engine.KorvaiLoomEngine
import com.korvailoom.app.domain.model.Axis
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.SilkColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleCatalogVerificationTest {

    @Test
    fun test_catalog_structure_and_saree_progression() {
        val sarees = PuzzleCatalog.sarees
        assertEquals("Expected exactly 4 Kanchipuram Sarees", 4, sarees.size)
        assertEquals("Expected exactly 20 total motif bands", 20, PuzzleCatalog.allLevels.size)

        val sareeIds = sarees.map { it.id }.toSet()
        assertEquals(4, sareeIds.size)
        val levelIds = PuzzleCatalog.allLevels.map { it.id }.toSet()
        assertEquals(20, levelIds.size)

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

        // Saree 1: 5x5, 4 core dyes, no crossings
        val s1 = sarees[0]
        assertTrue(s1.bands.all { it.gridSize == 5 && it.crossings.isEmpty() })
        assertTrue(s1.bands.all { it.endpoints.keys.all { c -> c in setOf(SilkColor.C, SilkColor.P, SilkColor.T, SilkColor.Z) } })

        // Saree 2: 5x5 -> 6x6, 4 core dyes, no crossings, >= 3 mirrorRepeat
        val s2 = sarees[1]
        assertTrue(s2.bands.all { it.gridSize in 5..6 && it.crossings.isEmpty() })
        assertTrue(s2.bands.all { it.endpoints.keys.all { c -> c in setOf(SilkColor.C, SilkColor.P, SilkColor.T, SilkColor.Z) } })
        assertTrue(s2.bands.count { it.mirrorRepeat } >= 3)

        // Saree 3: 6x6, 1..2 crossings each, introduces SilkColor.K
        val s3 = sarees[2]
        assertTrue(s3.bands.all { it.gridSize == 6 && it.crossings.size in 1..2 })
        assertTrue(s3.bands.any { SilkColor.K in it.endpoints.keys })

        // Saree 4: 6x6 -> 7x7, 2..3 crossings each, introduces SilkColor.I
        val s4 = sarees[3]
        assertTrue(s4.bands.all { it.gridSize in 6..7 && it.crossings.size in 2..3 })
        assertTrue(s4.bands.any { SilkColor.I in it.endpoints.keys })
    }

    @Test
    fun test_all_20_levels_are_valid_and_engine_solvable() {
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

                // Replay every single step through the real interactive engine!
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
