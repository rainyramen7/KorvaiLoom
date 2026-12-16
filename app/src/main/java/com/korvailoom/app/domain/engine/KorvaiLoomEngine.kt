package com.korvailoom.app.domain.engine

import com.korvailoom.app.domain.model.Axis
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.LoomState
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot

object KorvaiLoomEngine {

    fun initialState(level: LoomLevel): LoomState = LoomState(
        level = level,
        paths = level.endpoints.keys.associateWith { emptyList() }
    )

    fun beginDrag(state: LoomState, cell: GridCell): LoomState {
        val level = state.level
        if (!isInBounds(level, cell)) return state

        val endpointColor = endpointColorAt(level, cell)
        if (endpointColor != null) {
            val updated = state.paths.toMutableMap()
            updated[endpointColor] = listOf(cell)
            return state.copy(
                paths = updated,
                activeColor = endpointColor,
                pendingCrossingCell = null
            )
        }

        val occupants = state.paths.entries.filter { (_, path) -> cell in path }
        if (occupants.isEmpty()) {
            return state.copy(activeColor = null, pendingCrossingCell = null)
        }

        if (cell in level.crossings && occupants.size >= 2) {
            return state.copy(activeColor = null, pendingCrossingCell = cell)
        }

        val (color, path) = occupants.first()
        val idx = path.indexOf(cell)
        val updated = state.paths.toMutableMap()
        updated[color] = path.subList(0, idx + 1).toList()
        return state.copy(
            paths = updated,
            activeColor = color,
            pendingCrossingCell = null
        )
    }

    fun stepDrag(state: LoomState, nextCell: GridCell): LoomState {
        val level = state.level
        if (!isInBounds(level, nextCell)) return state

        val pending = state.pendingCrossingCell
        if (pending != null) {
            val stepAxis = pending.axisTo(nextCell) ?: return state
            val match = state.paths.entries.firstOrNull { (_, path) ->
                val idx = path.indexOf(pending)
                idx != -1 && axisAtIndex(path, idx) == stepAxis
            } ?: return state
            val (color, path) = match
            val idx = path.indexOf(pending)
            val updated = state.paths.toMutableMap()
            updated[color] = path.subList(0, idx + 1).toList()
            val resumed = state.copy(
                paths = updated,
                activeColor = color,
                pendingCrossingCell = null
            )
            return stepDrag(resumed, nextCell)
        }

        val color = state.activeColor ?: return state
        val path = state.paths[color].orEmpty()
        if (path.isEmpty()) return state

        val last = path.last()
        if (last == nextCell) return state

        val stepAxis = last.axisTo(nextCell) ?: return state

        // Backtrack cleanly onto immediately preceding cell
        if (path.size >= 2 && path[path.size - 2] == nextCell) {
            val updated = state.paths.toMutableMap()
            updated[color] = path.dropLast(1)
            return state.copy(paths = updated)
        }

        // Stop extending once both endpoints are connected
        if (isPathComplete(level, color, path)) return state

        // Enforce straight-through exit from a Korvai Crossing (no 90-degree turns)
        if (last in level.crossings && path.size >= 2) {
            val entryAxis = path[path.size - 2].axisTo(last)
            if (entryAxis != null && entryAxis != stepAxis) return state
        }

        // Reject entering another color's shuttle endpoint
        val epColor = endpointColorAt(level, nextCell)
        if (epColor != null && epColor != color) return state

        // Reject self-intersection
        if (nextCell in path) return state

        // Cut conflicting paths on other colors (preserving perpendicular threads at crossings)
        val updated = state.paths.toMutableMap()
        val isCrossing = nextCell in level.crossings
        for ((otherColor, otherPath) in state.paths) {
            if (otherColor == color) continue
            val cutIdx = otherPath.indexOf(nextCell)
            if (cutIdx != -1) {
                if (isCrossing) {
                    val otherAxis = axisAtIndex(otherPath, cutIdx)
                    if (otherAxis == null || otherAxis == stepAxis) {
                        updated[otherColor] = otherPath.subList(0, cutIdx).toList()
                    }
                } else {
                    updated[otherColor] = otherPath.subList(0, cutIdx).toList()
                }
            }
        }

        updated[color] = path + nextCell
        return state.copy(paths = updated)
    }

    fun endDrag(state: LoomState, preDragPaths: Map<SilkColor, List<GridCell>>): LoomState {
        val changed = state.paths != preDragPaths
        val nextUndo = if (changed) state.undoStack + listOf(preDragPaths) else state.undoStack
        return state.copy(
            activeColor = null,
            pendingCrossingCell = null,
            undoStack = nextUndo
        )
    }

    fun undo(state: LoomState): LoomState {
        if (state.undoStack.isEmpty()) return state
        val previous = state.undoStack.last()
        return state.copy(
            paths = previous,
            activeColor = null,
            pendingCrossingCell = null,
            undoStack = state.undoStack.dropLast(1)
        )
    }

    fun reset(state: LoomState): LoomState {
        if (state.paths.values.all { it.isEmpty() }) {
            return state.copy(activeColor = null, pendingCrossingCell = null)
        }
        return state.copy(
            paths = state.level.endpoints.keys.associateWith { emptyList() },
            activeColor = null,
            pendingCrossingCell = null,
            undoStack = state.undoStack + listOf(state.paths)
        )
    }

    fun isPathComplete(level: LoomLevel, color: SilkColor, path: List<GridCell>): Boolean {
        val pair = level.endpoints[color] ?: return false
        if (path.size < 2) return false
        val first = path.first()
        val last = path.last()
        return (first == pair.first && last == pair.second) ||
            (first == pair.second && last == pair.first)
    }

    fun isSolved(state: LoomState): Boolean {
        val level = state.level
        if (state.paths.size != level.endpoints.size) return false

        val normalOwners = mutableMapOf<GridCell, SilkColor>()
        val crossingHoriz = mutableMapOf<GridCell, SilkColor>()
        val crossingVert = mutableMapOf<GridCell, SilkColor>()

        for ((color, _) in level.endpoints) {
            val path = state.paths[color] ?: return false
            if (!isPathComplete(level, color, path)) return false
            val seenInPath = mutableSetOf<GridCell>()

            for (i in path.indices) {
                val cell = path[i]
                if (!isInBounds(level, cell)) return false
                if (!seenInPath.add(cell)) return false
                if (i > 0 && !path[i - 1].isOrthogonallyAdjacentTo(cell)) return false

                if (cell in level.crossings) {
                    if (i == 0 || i == path.lastIndex) return false
                    val inAxis = path[i - 1].axisTo(cell) ?: return false
                    val outAxis = cell.axisTo(path[i + 1]) ?: return false
                    if (inAxis != outAxis) return false
                    if (inAxis == Axis.HORIZONTAL) {
                        if (crossingHoriz.put(cell, color) != null) return false
                    } else {
                        if (crossingVert.put(cell, color) != null) return false
                    }
                } else {
                    if (normalOwners.put(cell, color) != null) return false
                }
            }
        }

        val expectedNormalCount = level.gridSize * level.gridSize - level.crossings.size
        if (normalOwners.size != expectedNormalCount) return false
        if (crossingHoriz.size != level.crossings.size) return false
        if (crossingVert.size != level.crossings.size) return false

        return true
    }

    fun buildWovenSnapshot(state: LoomState): WovenSnapshot? {
        if (!isSolved(state)) return null
        val level = state.level
        val n = level.gridSize

        val normalOwners = mutableMapOf<GridCell, SilkColor>()
        val crossingHoriz = mutableMapOf<GridCell, SilkColor>()
        val crossingVert = mutableMapOf<GridCell, SilkColor>()

        for ((color, path) in state.paths) {
            for (i in path.indices) {
                val cell = path[i]
                if (cell in level.crossings) {
                    val axis = path[i - 1].axisTo(cell)
                    if (axis == Axis.HORIZONTAL) crossingHoriz[cell] = color
                    else crossingVert[cell] = color
                } else {
                    normalOwners[cell] = color
                }
            }
        }

        val cells = List(n) { r ->
            List(n) { c ->
                val cell = GridCell(r, c)
                if (cell in level.crossings) {
                    val warp = crossingVert[cell] ?: return null
                    val weft = crossingHoriz[cell] ?: return null
                    WovenCell(primary = warp, underWeft = weft)
                } else {
                    val owner = normalOwners[cell] ?: return null
                    WovenCell(primary = owner, underWeft = null)
                }
            }
        }

        return WovenSnapshot(
            gridSize = n,
            mirrorRepeat = level.mirrorRepeat,
            cells = cells
        )
    }

    internal fun axisAtIndex(path: List<GridCell>, index: Int): Axis? {
        if (index > 0) return path[index - 1].axisTo(path[index])
        if (index + 1 < path.size) return path[index].axisTo(path[index + 1])
        return null
    }

    private fun isInBounds(level: LoomLevel, cell: GridCell): Boolean {
        return cell.row in 0 until level.gridSize && cell.col in 0 until level.gridSize
    }

    private fun endpointColorAt(level: LoomLevel, cell: GridCell): SilkColor? {
        return level.endpoints.entries.firstOrNull { (_, pair) ->
            pair.first == cell || pair.second == cell
        }?.key
    }
}
