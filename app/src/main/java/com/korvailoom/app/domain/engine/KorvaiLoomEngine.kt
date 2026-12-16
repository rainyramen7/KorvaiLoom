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

        var firstColor: SilkColor? = null
        var firstPath: List<GridCell>? = null
        var firstIdx = -1
        var occupantCount = 0
        for ((color, path) in state.paths) {
            val idx = path.indexOf(cell)
            if (idx != -1) {
                occupantCount++
                if (firstColor == null) {
                    firstColor = color
                    firstPath = path
                    firstIdx = idx
                }
            }
        }
        if (occupantCount == 0) {
            return if (state.activeColor == null && state.pendingCrossingCell == null) {
                state
            } else {
                state.copy(activeColor = null, pendingCrossingCell = null)
            }
        }

        if (cell in level.crossings && occupantCount >= 2) {
            return state.copy(activeColor = null, pendingCrossingCell = cell)
        }

        val color = firstColor!!
        val path = firstPath!!
        val updated = state.paths.toMutableMap()
        updated[color] = path.subList(0, firstIdx + 1).toList()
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
        val isCrossing = level.crossings.isNotEmpty() && nextCell in level.crossings
        for ((otherColor, otherPath) in state.paths) {
            if (otherColor == color || otherPath.isEmpty()) continue
            val cutIdx = otherPath.indexOf(nextCell)
            if (cutIdx != -1) {
                if (isCrossing) {
                    val otherAxis = axisAtIndex(otherPath, cutIdx)
                    if (otherAxis == null || otherAxis == stepAxis) {
                        updated[otherColor] = if (cutIdx == 0) emptyList() else otherPath.subList(0, cutIdx).toList()
                    }
                } else {
                    updated[otherColor] = if (cutIdx == 0) emptyList() else otherPath.subList(0, cutIdx).toList()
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

    private const val BIT_NORMAL = 1
    private const val BIT_CROSSING_HORIZ = 2
    private const val BIT_CROSSING_VERT = 4

    fun isSolved(state: LoomState): Boolean {
        val level = state.level
        if (state.paths.size != level.endpoints.size) return false

        val n = level.gridSize
        val crossings = level.crossings
        val gridArea = n * n

        // Zero-allocation fast-fail: verify all endpoints connected and exact cell count covered
        var totalCells = 0
        for ((color, _) in level.endpoints) {
            val path = state.paths[color] ?: return false
            if (!isPathComplete(level, color, path)) return false
            totalCells += path.size
        }
        if (totalCells != gridArea + crossings.size) return false

        val cellMask = IntArray(gridArea)
        val seenStamp = IntArray(gridArea)
        val hasCrossings = crossings.isNotEmpty()
        var stamp = 0
        var normalCount = 0
        var crossingHorizCount = 0
        var crossingVertCount = 0

        for ((color, _) in level.endpoints) {
            stamp++
            val path = state.paths[color] ?: return false
            for (i in path.indices) {
                val cell = path[i]
                if (!isInBounds(level, cell)) return false
                val flatIdx = cell.row * n + cell.col
                if (seenStamp[flatIdx] == stamp) return false
                seenStamp[flatIdx] = stamp
                if (i > 0 && !path[i - 1].isOrthogonallyAdjacentTo(cell)) return false

                if (hasCrossings && cell in crossings) {
                    if (i == 0 || i == path.lastIndex) return false
                    val inAxis = path[i - 1].axisTo(cell) ?: return false
                    val outAxis = cell.axisTo(path[i + 1]) ?: return false
                    if (inAxis != outAxis) return false
                    if (inAxis == Axis.HORIZONTAL) {
                        if ((cellMask[flatIdx] and BIT_CROSSING_HORIZ) != 0) return false
                        cellMask[flatIdx] = cellMask[flatIdx] or BIT_CROSSING_HORIZ
                        crossingHorizCount++
                    } else {
                        if ((cellMask[flatIdx] and BIT_CROSSING_VERT) != 0) return false
                        cellMask[flatIdx] = cellMask[flatIdx] or BIT_CROSSING_VERT
                        crossingVertCount++
                    }
                } else {
                    if ((cellMask[flatIdx] and BIT_NORMAL) != 0) return false
                    cellMask[flatIdx] = cellMask[flatIdx] or BIT_NORMAL
                    normalCount++
                }
            }
        }

        val expectedNormalCount = gridArea - crossings.size
        return normalCount == expectedNormalCount &&
            crossingHorizCount == crossings.size &&
            crossingVertCount == crossings.size
    }

    fun buildWovenSnapshot(state: LoomState): WovenSnapshot? {
        val level = state.level
        if (state.paths.size != level.endpoints.size) return null

        val n = level.gridSize
        val crossings = level.crossings
        val gridArea = n * n

        var totalCells = 0
        for ((color, _) in level.endpoints) {
            val path = state.paths[color] ?: return null
            if (!isPathComplete(level, color, path)) return null
            totalCells += path.size
        }
        if (totalCells != gridArea + crossings.size) return null

        val hasCrossings = crossings.isNotEmpty()
        val cellMask = IntArray(gridArea)
        val seenStamp = IntArray(gridArea)
        val primaryOwners = arrayOfNulls<SilkColor>(gridArea)
        val underWefts = if (hasCrossings) arrayOfNulls<SilkColor>(gridArea) else null
        var stamp = 0
        var normalCount = 0
        var crossingHorizCount = 0
        var crossingVertCount = 0

        for ((color, _) in level.endpoints) {
            stamp++
            val path = state.paths[color] ?: return null
            for (i in path.indices) {
                val cell = path[i]
                if (!isInBounds(level, cell)) return null
                val flatIdx = cell.row * n + cell.col
                if (seenStamp[flatIdx] == stamp) return null
                seenStamp[flatIdx] = stamp
                if (i > 0 && !path[i - 1].isOrthogonallyAdjacentTo(cell)) return null

                if (hasCrossings && cell in crossings) {
                    if (i == 0 || i == path.lastIndex) return null
                    val inAxis = path[i - 1].axisTo(cell) ?: return null
                    val outAxis = cell.axisTo(path[i + 1]) ?: return null
                    if (inAxis != outAxis) return null
                    if (inAxis == Axis.HORIZONTAL) {
                        if ((cellMask[flatIdx] and BIT_CROSSING_HORIZ) != 0) return null
                        cellMask[flatIdx] = cellMask[flatIdx] or BIT_CROSSING_HORIZ
                        underWefts!![flatIdx] = color
                        crossingHorizCount++
                    } else {
                        if ((cellMask[flatIdx] and BIT_CROSSING_VERT) != 0) return null
                        cellMask[flatIdx] = cellMask[flatIdx] or BIT_CROSSING_VERT
                        primaryOwners[flatIdx] = color
                        crossingVertCount++
                    }
                } else {
                    if ((cellMask[flatIdx] and BIT_NORMAL) != 0) return null
                    cellMask[flatIdx] = cellMask[flatIdx] or BIT_NORMAL
                    primaryOwners[flatIdx] = color
                    normalCount++
                }
            }
        }

        if (normalCount != gridArea - crossings.size ||
            crossingHorizCount != crossings.size ||
            crossingVertCount != crossings.size
        ) {
            return null
        }

        val cells = List(n) { r ->
            val rowBase = r * n
            List(n) { c ->
                val idx = rowBase + c
                val primary = primaryOwners[idx] ?: return null
                WovenCell(primary = primary, underWeft = underWefts?.get(idx))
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
        for ((color, pair) in level.endpoints) {
            if (pair.first == cell || pair.second == cell) return color
        }
        return null
    }
}
