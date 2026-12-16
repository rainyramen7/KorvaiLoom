package com.korvailoom.app.domain.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs

enum class Axis {
    HORIZONTAL,
    VERTICAL
}

@Immutable
data class GridCell(val row: Int, val col: Int) {
    fun isOrthogonallyAdjacentTo(other: GridCell): Boolean {
        return abs(row - other.row) + abs(col - other.col) == 1
    }

    fun axisTo(other: GridCell): Axis? {
        if (!isOrthogonallyAdjacentTo(other)) return null
        return if (row == other.row) Axis.HORIZONTAL else Axis.VERTICAL
    }
}
