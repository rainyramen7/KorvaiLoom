package com.korvailoom.app.domain.engine

import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.SilkColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HintEngineTest {

    private fun simple3x3Level(): LoomLevel = LoomLevel(
        id = "hint_3x3",
        sareeId = "test_saree",
        bandIndex = 0,
        tamilName = "உதவி",
        englishName = "Hint Test",
        heritageNote = "Hint note",
        gridSize = 3,
        mirrorRepeat = false,
        endpoints = mapOf(
            SilkColor.C to (GridCell(0, 0) to GridCell(0, 2)),
            SilkColor.Z to (GridCell(1, 0) to GridCell(1, 2)),
            SilkColor.P to (GridCell(2, 0) to GridCell(2, 2))
        ),
        crossings = emptySet(),
        canonicalSolution = mapOf(
            SilkColor.C to listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2)),
            SilkColor.Z to listOf(GridCell(1, 0), GridCell(1, 1), GridCell(1, 2)),
            SilkColor.P to listOf(GridCell(2, 0), GridCell(2, 1), GridCell(2, 2))
        )
    )

    @Test
    fun test_hint_engine_weaves_one_unsolved_color_and_clears_conflicts() {
        val level = simple3x3Level()
        var state = KorvaiLoomEngine.initialState(level)

        // User misroutes Z into row 0 at (0,1), conflicting with C's canonical solution
        val pre = state.paths
        var s = KorvaiLoomEngine.beginDrag(state, GridCell(1, 0))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(1, 1))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(0, 1))
        state = KorvaiLoomEngine.endDrag(s, pre)

        val (afterFirstHint, hintedColor1) = HintEngine.applyHint(state)
        assertEquals(SilkColor.C, hintedColor1)
        assertEquals(level.canonicalSolution[SilkColor.C], afterFirstHint.paths[SilkColor.C])
        // Conflicting cell (0,1) in Z must be cleared
        assertEquals(listOf(GridCell(1, 0), GridCell(1, 1)), afterFirstHint.paths[SilkColor.Z])
        // Undo snapshot was recorded
        assertTrue(afterFirstHint.undoStack.isNotEmpty())

        // Apply two more hints to complete all threads
        val (afterSecond, hintedColor2) = HintEngine.applyHint(afterFirstHint)
        assertEquals(SilkColor.Z, hintedColor2)
        val (afterThird, hintedColor3) = HintEngine.applyHint(afterSecond)
        assertEquals(SilkColor.P, hintedColor3)
        assertTrue(KorvaiLoomEngine.isSolved(afterThird))

        // Hint on solved loom is a safe no-op returning null
        val (afterSolved, hintedColor4) = HintEngine.applyHint(afterThird)
        assertNull(hintedColor4)
        assertEquals(afterThird, afterSolved)
    }

    @Test
    fun test_hint_engine_skips_reversed_canonical_path() {
        val level = simple3x3Level()
        val reversedC = level.canonicalSolution[SilkColor.C]!!.reversed()
        val state = KorvaiLoomEngine.initialState(level).copy(
            paths = level.endpoints.keys.associateWith { color ->
                if (color == SilkColor.C) reversedC else emptyList()
            }
        )
        assertEquals(SilkColor.Z, HintEngine.nextHintColor(state))
    }
}
