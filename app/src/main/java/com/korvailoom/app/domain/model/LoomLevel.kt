package com.korvailoom.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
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

@Immutable
enum class LoomVolume(
    val tamilName: String,
    val englishName: String,
    val shortLabel: String,
    val difficultyLabel: String
) {
    FOUNDATIONS(
        tamilName = "அடிப்படை நெசவு",
        englishName = "Foundations of the Loom",
        shortLabel = "Foundations",
        difficultyLabel = "5×5 → 6×6 · Pure Flow"
    ),
    INTERLACE(
        tamilName = "கோர்வை அழகு",
        englishName = "Korvai Interlace",
        shortLabel = "Interlace",
        difficultyLabel = "6×6 · 1–2 Crossings"
    ),
    HEIRLOOM(
        tamilName = "பெருங்கலைப் பட்டு",
        englishName = "Master Heirloom Silks",
        shortLabel = "Heirloom",
        difficultyLabel = "6×6 → 7×7 · 2–3 Crossings"
    )
}

@Immutable
data class SareeChapter(
    val id: String,
    val index: Int,
    val volume: LoomVolume,
    val tamilName: String,
    val englishName: String,
    val subtitle: String,
    val bands: List<LoomLevel>
)
