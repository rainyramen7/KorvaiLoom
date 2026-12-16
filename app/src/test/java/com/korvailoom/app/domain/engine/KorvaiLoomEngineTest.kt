package com.korvailoom.app.domain.engine

import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.LoomState
import com.korvailoom.app.domain.model.SilkColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KorvaiLoomEngineTest {

    private fun simple3x3Level(): LoomLevel = LoomLevel(
        id = "test_3x3",
        sareeId = "test_saree",
        bandIndex = 0,
        tamilName = "சோதனை",
        englishName = "Test Weave",
        heritageNote = "Test note",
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

    private fun validCrossing3x3Level(): LoomLevel = LoomLevel(
        id = "test_valid_crossing",
        sareeId = "test_saree",
        bandIndex = 1,
        tamilName = "முடிச்சு",
        englishName = "Valid Crossing",
        heritageNote = "Crossing note",
        gridSize = 3,
        mirrorRepeat = true,
        endpoints = mapOf(
            SilkColor.C to (GridCell(0, 0) to GridCell(2, 2)),
            SilkColor.Z to (GridCell(0, 2) to GridCell(2, 0))
        ),
        crossings = setOf(GridCell(1, 1)),
        canonicalSolution = mapOf(
            SilkColor.C to listOf(
                GridCell(0, 0), GridCell(1, 0), GridCell(1, 1), GridCell(1, 2), GridCell(2, 2)
            ),
            SilkColor.Z to listOf(
                GridCell(0, 2), GridCell(0, 1), GridCell(1, 1), GridCell(2, 1), GridCell(2, 0)
            )
        )
    )

    private fun dragPath(initial: LoomState, cells: List<GridCell>): LoomState {
        val pre = initial.paths
        var s = KorvaiLoomEngine.beginDrag(initial, cells.first())
        for (i in 1 until cells.size) {
            s = KorvaiLoomEngine.stepDrag(s, cells[i])
        }
        return KorvaiLoomEngine.endDrag(s, pre)
    }

    @Test
    fun test_connect_simple_paths_and_solve() {
        val level = simple3x3Level()
        var state = KorvaiLoomEngine.initialState(level)
        assertFalse(KorvaiLoomEngine.isSolved(state))
        assertNull(KorvaiLoomEngine.buildWovenSnapshot(state))

        state = dragPath(state, listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2)))
        state = dragPath(state, listOf(GridCell(1, 0), GridCell(1, 1), GridCell(1, 2)))
        state = dragPath(state, listOf(GridCell(2, 0), GridCell(2, 1), GridCell(2, 2)))

        assertTrue(KorvaiLoomEngine.isSolved(state))
        val snapshot = KorvaiLoomEngine.buildWovenSnapshot(state)
        assertNotNull(snapshot)
        assertEquals(3, snapshot!!.gridSize)
        assertEquals(SilkColor.C, snapshot.cells[0][1].primary)
        assertEquals(SilkColor.Z, snapshot.cells[1][1].primary)
        assertEquals(SilkColor.P, snapshot.cells[2][1].primary)
        assertNull(snapshot.cells[1][1].underWeft)
    }

    @Test
    fun test_backtrack_and_forgiving_cut() {
        val level = simple3x3Level()
        var state = KorvaiLoomEngine.initialState(level)

        // Draw C down into row 1 then backtrack
        var s = KorvaiLoomEngine.beginDrag(state, GridCell(0, 0))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(0, 1))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(1, 1))
        assertEquals(3, s.paths[SilkColor.C]!!.size)
        s = KorvaiLoomEngine.stepDrag(s, GridCell(0, 1)) // backtrack
        assertEquals(listOf(GridCell(0, 0), GridCell(0, 1)), s.paths[SilkColor.C])
        // Re-extend down into (1,1) and finish drag
        s = KorvaiLoomEngine.stepDrag(s, GridCell(1, 1))
        state = KorvaiLoomEngine.endDrag(s, state.paths)

        // Now drag Z horizontally across (1,1) — should cut C right before (1,1)
        state = dragPath(state, listOf(GridCell(1, 0), GridCell(1, 1), GridCell(1, 2)))
        assertEquals(listOf(GridCell(0, 0), GridCell(0, 1)), state.paths[SilkColor.C])
        assertEquals(listOf(GridCell(1, 0), GridCell(1, 1), GridCell(1, 2)), state.paths[SilkColor.Z])
    }

    @Test
    fun test_diagonal_jump_and_foreign_endpoint_rejected() {
        val level = simple3x3Level()
        var state = KorvaiLoomEngine.initialState(level)
        state = KorvaiLoomEngine.beginDrag(state, GridCell(0, 0))
        // Diagonal jump to (1,1) rejected
        state = KorvaiLoomEngine.stepDrag(state, GridCell(1, 1))
        assertEquals(listOf(GridCell(0, 0)), state.paths[SilkColor.C])
        // Moving into foreign endpoint (1,0) of Z rejected
        state = KorvaiLoomEngine.stepDrag(state, GridCell(1, 0))
        assertEquals(listOf(GridCell(0, 0)), state.paths[SilkColor.C])
    }

    @Test
    fun test_korvai_crossing_straight_through_and_no_90_turn() {
        val level = validCrossing3x3Level()
        var state = KorvaiLoomEngine.initialState(level)

        // Drag C horizontally into crossing (1,1)
        var s = KorvaiLoomEngine.beginDrag(state, GridCell(0, 0))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(1, 0))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(1, 1))
        // Attempting 90-degree turn down to (2,1) inside crossing must be rejected
        s = KorvaiLoomEngine.stepDrag(s, GridCell(2, 1))
        assertEquals(listOf(GridCell(0, 0), GridCell(1, 0), GridCell(1, 1)), s.paths[SilkColor.C])
        // Going straight horizontally to (1,2) and then to (2,2) succeeds
        s = KorvaiLoomEngine.stepDrag(s, GridCell(1, 2))
        s = KorvaiLoomEngine.stepDrag(s, GridCell(2, 2))
        state = KorvaiLoomEngine.endDrag(s, state.paths)

        // Drag Z vertically straight through crossing (1,1) — must NOT cut C!
        state = dragPath(
            state,
            listOf(GridCell(0, 2), GridCell(0, 1), GridCell(1, 1), GridCell(2, 1), GridCell(2, 0))
        )

        assertTrue(KorvaiLoomEngine.isSolved(state))
        val snapshot = KorvaiLoomEngine.buildWovenSnapshot(state)!!
        // At crossing (1,1), vertical warp Z passes over horizontal weft C
        assertEquals(SilkColor.Z, snapshot.cells[1][1].primary)
        assertEquals(SilkColor.C, snapshot.cells[1][1].underWeft)
    }

    @Test
    fun test_resume_drag_from_dual_occupied_crossing_picks_axis() {
        val level = validCrossing3x3Level()
        var state = KorvaiLoomEngine.initialState(level)
        state = dragPath(state, level.canonicalSolution[SilkColor.C]!!)
        state = dragPath(state, level.canonicalSolution[SilkColor.Z]!!)
        assertTrue(KorvaiLoomEngine.isSolved(state))

        // Touch the dual-occupied crossing (1,1)
        val touched = KorvaiLoomEngine.beginDrag(state, GridCell(1, 1))
        assertEquals(GridCell(1, 1), touched.pendingCrossingCell)
        assertNull(touched.activeColor)

        // Dragging horizontally to (1,2) resumes horizontal path C without disturbing vertical path Z
        val resumedHoriz = KorvaiLoomEngine.stepDrag(touched, GridCell(1, 2))
        assertEquals(SilkColor.C, resumedHoriz.activeColor)
        assertNull(resumedHoriz.pendingCrossingCell)
        assertEquals(level.canonicalSolution[SilkColor.Z], resumedHoriz.paths[SilkColor.Z])

        // Similarly, touching (1,1) and dragging vertically to (2,1) resumes vertical path Z without disturbing C
        val resumedVert = KorvaiLoomEngine.stepDrag(touched, GridCell(2, 1))
        assertEquals(SilkColor.Z, resumedVert.activeColor)
        assertEquals(level.canonicalSolution[SilkColor.C], resumedVert.paths[SilkColor.C])
    }

    @Test
    fun test_alternate_valid_solution_accepted_with_player_colors() {
        // 3x3 where C=(0,0)-(1,2) and Z=(2,0)-(2,2) have 2 exact full-grid solutions:
        // Canonical: C takes (0,0)-(0,1)-(0,2)-(1,2), Z takes (2,0)-(1,0)-(1,1)-(2,1)-(2,2)
        // Alternate: C takes (0,0)-(1,0)-(1,1)-(0,1)-(0,2)-(1,2), Z takes (2,0)-(2,1)-(2,2)
        val exactFlex = LoomLevel(
            id = "test_exact_flex",
            sareeId = "test_saree",
            bandIndex = 0,
            tamilName = "மாற்று",
            englishName = "Flex Weave",
            heritageNote = "Flex note",
            gridSize = 3,
            mirrorRepeat = false,
            endpoints = mapOf(
                SilkColor.C to (GridCell(0, 0) to GridCell(1, 2)),
                SilkColor.Z to (GridCell(2, 0) to GridCell(2, 2))
            ),
            crossings = emptySet(),
            canonicalSolution = mapOf(
                SilkColor.C to listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2), GridCell(1, 2)),
                SilkColor.Z to listOf(GridCell(2, 0), GridCell(1, 0), GridCell(1, 1), GridCell(2, 1), GridCell(2, 2))
            )
        )
        var flexState = KorvaiLoomEngine.initialState(exactFlex)
        flexState = dragPath(
            flexState,
            listOf(GridCell(0, 0), GridCell(1, 0), GridCell(1, 1), GridCell(0, 1), GridCell(0, 2), GridCell(1, 2))
        )
        flexState = dragPath(flexState, listOf(GridCell(2, 0), GridCell(2, 1), GridCell(2, 2)))

        assertTrue(KorvaiLoomEngine.isSolved(flexState))
        val snap = KorvaiLoomEngine.buildWovenSnapshot(flexState)!!
        // (1,1) was woven by C in the player's alternate solution, NOT Z from canonicalSolution
        assertEquals(SilkColor.C, snap.cells[1][1].primary)
    }

    @Test
    fun test_reset_then_undo_restores_paths_and_empty_undo_noop() {
        val level = simple3x3Level()
        var state = KorvaiLoomEngine.initialState(level)
        // Undo on empty stack is a safe no-op
        assertEquals(state, KorvaiLoomEngine.undo(state))

        state = dragPath(state, listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2)))
        assertEquals(3, state.paths[SilkColor.C]!!.size)

        val resetState = KorvaiLoomEngine.reset(state)
        assertTrue(resetState.paths.values.all { it.isEmpty() })

        val undoneState = KorvaiLoomEngine.undo(resetState)
        assertEquals(listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 2)), undoneState.paths[SilkColor.C])
    }

    @Test
    fun test_isSolved_and_buildWovenSnapshot_reject_incomplete_overlap_and_bad_crossing_turn() {
        val crossingLevel = validCrossing3x3Level()

        // Both paths connected and cover crossing (1,1) with 90-degree turns instead of straight-through
        val turningState = KorvaiLoomEngine.initialState(crossingLevel).copy(
            paths = mapOf(
                SilkColor.C to listOf(
                    GridCell(0, 0), GridCell(1, 0), GridCell(1, 1), GridCell(2, 1), GridCell(2, 2)
                ),
                SilkColor.Z to listOf(
                    GridCell(0, 2), GridCell(0, 1), GridCell(1, 1), GridCell(1, 2), GridCell(2, 0)
                )
            )
        )
        assertFalse(KorvaiLoomEngine.isSolved(turningState))
        assertNull(KorvaiLoomEngine.buildWovenSnapshot(turningState))

        // Duplicate cell inside a path even when total cell count matches gridArea + crossings
        val simpleLevel = simple3x3Level()
        val duplicateState = KorvaiLoomEngine.initialState(simpleLevel).copy(
            paths = mapOf(
                SilkColor.C to listOf(GridCell(0, 0), GridCell(0, 1), GridCell(0, 0), GridCell(0, 1), GridCell(0, 2)),
                SilkColor.Z to listOf(GridCell(1, 0), GridCell(1, 2)),
                SilkColor.P to listOf(GridCell(2, 0), GridCell(2, 2))
            )
        )
        assertFalse(KorvaiLoomEngine.isSolved(duplicateState))
        assertNull(KorvaiLoomEngine.buildWovenSnapshot(duplicateState))
    }
}
