package com.korvailoom.app.domain.model

data class LoomState(
    val level: LoomLevel,
    val paths: Map<SilkColor, List<GridCell>>,
    val activeColor: SilkColor? = null,
    val pendingCrossingCell: GridCell? = null,
    val undoStack: List<Map<SilkColor, List<GridCell>>> = emptyList()
)
