package com.korvailoom.app.domain.engine

import androidx.compose.runtime.Immutable
import com.korvailoom.app.domain.model.CustomWeave
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot

@Immutable
data class FreeWeaveState(
    val gridSize: Int = 5,
    val cells: List<List<SilkColor>>,
    val selectedColor: SilkColor = SilkColor.Z,
    val mirrorRepeat: Boolean = false,
    val symmetryHorizontal: Boolean = true,
    val undoStack: List<List<List<SilkColor>>> = emptyList(),
    val editingWeaveId: String? = null,
    val initialTitle: String = ""
)

object FreeWeaveEngine {

    private const val MAX_UNDO = 40

    fun initialState(gridSize: Int = 5): FreeWeaveState {
        val n = gridSize.coerceIn(5, 6)
        val cells = defaultTemplate(n)
        return FreeWeaveState(
            gridSize = n,
            cells = cells,
            selectedColor = SilkColor.Z,
            mirrorRepeat = false,
            symmetryHorizontal = true
        )
    }

    fun fromCustomWeave(weave: CustomWeave): FreeWeaveState {
        val n = weave.snapshot.gridSize.coerceIn(5, 6)
        val cells = List(n) { r ->
            List(n) { c ->
                weave.snapshot.cells.getOrNull(r)?.getOrNull(c)?.primary ?: SilkColor.C
            }
        }
        return FreeWeaveState(
            gridSize = n,
            cells = cells,
            selectedColor = SilkColor.Z,
            mirrorRepeat = weave.snapshot.mirrorRepeat,
            symmetryHorizontal = true,
            editingWeaveId = weave.id,
            initialTitle = weave.title
        )
    }

    fun paintCell(
        state: FreeWeaveState,
        cell: GridCell,
        recordUndo: Boolean
    ): FreeWeaveState {
        val n = state.gridSize
        if (cell.row !in 0 until n || cell.col !in 0 until n) return state

        val color = state.selectedColor
        val mirrorCol = n - 1 - cell.col
        val row = state.cells[cell.row]
        val needsPrimary = row[cell.col] != color
        val needsMirror = state.symmetryHorizontal && row[mirrorCol] != color
        if (!needsPrimary && !needsMirror) return state

        val updatedRow = row.toMutableList()
        updatedRow[cell.col] = color
        if (state.symmetryHorizontal) {
            updatedRow[mirrorCol] = color
        }
        val updatedCells = state.cells.toMutableList()
        updatedCells[cell.row] = updatedRow

        val nextUndo = if (recordUndo) {
            (state.undoStack + listOf(state.cells)).takeLast(MAX_UNDO)
        } else {
            state.undoStack
        }
        return state.copy(cells = updatedCells, undoStack = nextUndo)
    }

    fun resize(state: FreeWeaveState, newSize: Int): FreeWeaveState {
        val n = newSize.coerceIn(5, 6)
        if (n == state.gridSize) return state
        val base = defaultTemplate(n)
        val resized = List(n) { r ->
            List(n) { c ->
                state.cells.getOrNull(r)?.getOrNull(c) ?: base[r][c]
            }
        }
        return state.copy(
            gridSize = n,
            cells = resized,
            undoStack = (state.undoStack + listOf(state.cells)).takeLast(MAX_UNDO)
        )
    }

    fun fillAll(state: FreeWeaveState): FreeWeaveState {
        val color = state.selectedColor
        if (state.cells.all { row -> row.all { it == color } }) return state
        val filled = List(state.gridSize) { List(state.gridSize) { color } }
        return state.copy(
            cells = filled,
            undoStack = (state.undoStack + listOf(state.cells)).takeLast(MAX_UNDO)
        )
    }

    fun clearToBase(state: FreeWeaveState): FreeWeaveState {
        val cleared = defaultTemplate(state.gridSize)
        if (state.cells == cleared) return state
        return state.copy(
            cells = cleared,
            undoStack = (state.undoStack + listOf(state.cells)).takeLast(MAX_UNDO)
        )
    }

    fun undo(state: FreeWeaveState): FreeWeaveState {
        if (state.undoStack.isEmpty()) return state
        val previous = state.undoStack.last()
        return state.copy(
            gridSize = previous.size,
            cells = previous,
            undoStack = state.undoStack.dropLast(1)
        )
    }

    fun toWovenSnapshot(state: FreeWeaveState): WovenSnapshot {
        val wovenCells = state.cells.map { row ->
            row.map { color -> WovenCell(primary = color, underWeft = null) }
        }
        return WovenSnapshot(
            gridSize = state.gridSize,
            mirrorRepeat = state.mirrorRepeat,
            cells = wovenCells
        )
    }

    private fun defaultTemplate(n: Int): List<List<SilkColor>> {
        val mid = n / 2
        return List(n) { r ->
            List(n) { c ->
                when {
                    r == 0 -> SilkColor.C
                    r == n - 1 -> SilkColor.P
                    c == mid || (n == 6 && c == mid - 1) -> SilkColor.Z
                    else -> SilkColor.C
                }
            }
        }
    }
}
