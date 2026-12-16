package com.korvailoom.app.domain.engine

import com.korvailoom.app.domain.model.Axis
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomState
import com.korvailoom.app.domain.model.SilkColor

object HintEngine {

    fun nextHintColor(state: LoomState): SilkColor? {
        if (KorvaiLoomEngine.isSolved(state)) return null
        for ((color, canonical) in state.level.canonicalSolution) {
            val current = state.paths[color].orEmpty()
            if (current != canonical && current != canonical.reversed()) {
                return color
            }
        }
        return null
    }

    fun applyHint(state: LoomState): Pair<LoomState, SilkColor?> {
        val color = nextHintColor(state) ?: return state to null
        val canonical = state.level.canonicalSolution[color] ?: return state to null
        val crossings = state.level.crossings

        val canonicalNormalCells = canonical.filterNot { it in crossings }.toSet()
        val canonicalCrossingAxis = mutableMapOf<GridCell, Axis>()
        for (i in canonical.indices) {
            val cell = canonical[i]
            if (cell in crossings) {
                KorvaiLoomEngine.axisAtIndex(canonical, i)?.let { canonicalCrossingAxis[cell] = it }
            }
        }

        val updated = state.paths.toMutableMap()
        for ((otherColor, otherPath) in state.paths) {
            if (otherColor == color) continue
            val conflictIndex = otherPath.indexOfFirst { cell ->
                if (cell in crossings) {
                    val wantAxis = canonicalCrossingAxis[cell]
                    if (wantAxis == null) false
                    else {
                        val otherAxis = KorvaiLoomEngine.axisAtIndex(otherPath, otherPath.indexOf(cell))
                        otherAxis == null || otherAxis == wantAxis
                    }
                } else {
                    cell in canonicalNormalCells
                }
            }
            if (conflictIndex != -1) {
                updated[otherColor] = otherPath.subList(0, conflictIndex).toList()
            }
        }

        updated[color] = canonical
        val nextState = state.copy(
            paths = updated,
            activeColor = null,
            pendingCrossingCell = null,
            undoStack = state.undoStack + listOf(state.paths)
        )
        return nextState to color
    }
}
