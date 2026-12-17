package com.korvailoom.app.domain.engine

import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.SilkColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeWeaveEngineTest {

    @Test
    fun test_paint_with_horizontal_symmetry_and_undo() {
        val initial = FreeWeaveEngine.initialState(gridSize = 5)
            .copy(selectedColor = SilkColor.E, symmetryHorizontal = true)

        val painted = FreeWeaveEngine.paintCell(initial, GridCell(0, 0), recordUndo = true)
        assertEquals(SilkColor.E, painted.cells[0][0])
        assertEquals(SilkColor.E, painted.cells[0][4]) // mirrored horizontally!
        assertEquals(1, painted.undoStack.size)

        val undone = FreeWeaveEngine.undo(painted)
        assertEquals(initial.cells, undone.cells)
        assertTrue(undone.undoStack.isEmpty())
    }

    @Test
    fun test_paint_without_symmetry_only_changes_single_cell() {
        val initial = FreeWeaveEngine.initialState(gridSize = 5)
            .copy(selectedColor = SilkColor.V, symmetryHorizontal = false)
        val beforeRight = initial.cells[1][4]

        val painted = FreeWeaveEngine.paintCell(initial, GridCell(1, 0), recordUndo = true)
        assertEquals(SilkColor.V, painted.cells[1][0])
        assertEquals(beforeRight, painted.cells[1][4])
    }

    @Test
    fun test_resize_fill_and_snapshot_export() {
        val s5 = FreeWeaveEngine.initialState(5)
        val s6 = FreeWeaveEngine.resize(s5, 6)
        assertEquals(6, s6.gridSize)
        assertEquals(6, s6.cells.size)
        assertTrue(s6.cells.all { it.size == 6 })

        val filled = FreeWeaveEngine.fillAll(s6.copy(selectedColor = SilkColor.B))
        val snap = FreeWeaveEngine.toWovenSnapshot(filled.copy(mirrorRepeat = true))
        assertEquals(6, snap.gridSize)
        assertTrue(snap.mirrorRepeat)
        assertEquals(SilkColor.B, snap.cells[3][3].primary)
    }
}
