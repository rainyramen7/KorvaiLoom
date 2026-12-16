package com.korvailoom.app.domain.model

data class LoomLevel(
    val id: String,
    val sareeId: String,
    val bandIndex: Int,
    val tamilName: String,
    val englishName: String,
    val heritageNote: String,
    val gridSize: Int,
    val mirrorRepeat: Boolean,
    val endpoints: Map<SilkColor, Pair<GridCell, GridCell>>,
    val crossings: Set<GridCell> = emptySet(),
    val canonicalSolution: Map<SilkColor, List<GridCell>>
)

data class SareeChapter(
    val id: String,
    val index: Int,
    val tamilName: String,
    val englishName: String,
    val subtitle: String,
    val bands: List<LoomLevel>
)
