package com.korvailoom.app.domain.engine

import com.korvailoom.app.domain.model.CustomWeave
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.SilkColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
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

    @Test
    fun test_noop_paint_clear_resize_undo_from_custom_weave_and_max_undo_cap() {
        var state = FreeWeaveEngine.initialState(5).copy(selectedColor = SilkColor.E, symmetryHorizontal = false)
        // Out of bounds returns exact same state
        assertSame(state, FreeWeaveEngine.paintCell(state, GridCell(-1, 0), recordUndo = true))
        assertSame(state, FreeWeaveEngine.paintCell(state, GridCell(5, 0), recordUndo = true))

        // Painting a cell and repainting the same color is a no-op with no extra undo entry
        state = FreeWeaveEngine.paintCell(state, GridCell(0, 0), recordUndo = true)
        assertEquals(1, state.undoStack.size)
        assertSame(state, FreeWeaveEngine.paintCell(state, GridCell(0, 0), recordUndo = true))

        // recordUndo = false paints without pushing undo
        val dragStep = FreeWeaveEngine.paintCell(state, GridCell(0, 1), recordUndo = false)
        assertEquals(SilkColor.E, dragStep.cells[0][1])
        assertEquals(1, dragStep.undoStack.size)

        // Resize to 6 then undo restores gridSize back to 5
        val resized = FreeWeaveEngine.resize(dragStep, 6)
        assertEquals(6, resized.gridSize)
        val undoneResize = FreeWeaveEngine.undo(resized)
        assertEquals(5, undoneResize.gridSize)
        assertEquals(dragStep.cells, undoneResize.cells)

        // Clear restores default template
        val cleared = FreeWeaveEngine.clearToBase(dragStep)
        assertEquals(FreeWeaveEngine.initialState(5).cells, cleared.cells)

        // fromCustomWeave preserves grid size, mirrorRepeat, id, and title
        val saved = CustomWeave(
            id = "cw_edit",
            title = "Temple Spire",
            snapshot = FreeWeaveEngine.toWovenSnapshot(resized.copy(mirrorRepeat = true)),
            createdAtMillis = 999L
        )
        val loaded = FreeWeaveEngine.fromCustomWeave(saved)
        assertEquals(6, loaded.gridSize)
        assertTrue(loaded.mirrorRepeat)
        assertEquals("cw_edit", loaded.editingWeaveId)
        assertEquals("Temple Spire", loaded.initialTitle)

        // Undo stack caps at 40 entries
        var looped = FreeWeaveEngine.initialState(5).copy(symmetryHorizontal = false)
        for (i in 0 until 55) {
            val color = if (i % 2 == 0) SilkColor.E else SilkColor.I
            looped = FreeWeaveEngine.paintCell(looped.copy(selectedColor = color), GridCell(0, 0), recordUndo = true)
        }
        assertEquals(40, looped.undoStack.size)
    }
}
