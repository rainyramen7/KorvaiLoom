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
            if (!isSameOrReversed(current, canonical)) {
                return color
            }
        }
        return null
    }

    fun applyHint(state: LoomState): Pair<LoomState, SilkColor?> {
        val color = nextHintColor(state) ?: return state to null
        val canonical = state.level.canonicalSolution[color] ?: return state to null
        val crossings = state.level.crossings
        val hasCrossings = crossings.isNotEmpty()

        val canonicalNormalCells = HashSet<GridCell>(canonical.size)
        val canonicalCrossingAxis = if (hasCrossings) HashMap<GridCell, Axis>(crossings.size) else null
        for (i in canonical.indices) {
            val cell = canonical[i]
            if (hasCrossings && cell in crossings) {
                KorvaiLoomEngine.axisAtIndex(canonical, i)?.let { canonicalCrossingAxis!![cell] = it }
            } else {
                canonicalNormalCells.add(cell)
            }
        }

        val updated = state.paths.toMutableMap()
        for ((otherColor, otherPath) in state.paths) {
            if (otherColor == color || otherPath.isEmpty()) continue
            var conflictIndex = -1
            for (idx in otherPath.indices) {
                val cell = otherPath[idx]
                val conflicts = if (hasCrossings && cell in crossings) {
                    val wantAxis = canonicalCrossingAxis!![cell]
                    if (wantAxis == null) {
                        false
                    } else {
                        val otherAxis = KorvaiLoomEngine.axisAtIndex(otherPath, idx)
                        otherAxis == null || otherAxis == wantAxis
                    }
                } else {
                    cell in canonicalNormalCells
                }
                if (conflicts) {
                    conflictIndex = idx
                    break
                }
            }
            if (conflictIndex != -1) {
                updated[otherColor] = if (conflictIndex == 0) {
                    emptyList()
                } else {
                    otherPath.subList(0, conflictIndex).toList()
                }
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

    private fun isSameOrReversed(a: List<GridCell>, b: List<GridCell>): Boolean {
        val size = a.size
        if (size != b.size) return false
        var sameForward = true
        for (i in 0 until size) {
            if (a[i] != b[i]) {
                sameForward = false
                break
            }
        }
        if (sameForward) return true
        for (i in 0 until size) {
            if (a[i] != b[size - 1 - i]) return false
        }
        return true
    }
}
