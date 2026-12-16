package com.korvailoom.app.domain.model

data class WovenCell(
    val primary: SilkColor,
    val underWeft: SilkColor? = null
)

data class WovenSnapshot(
    val gridSize: Int,
    val mirrorRepeat: Boolean,
    val cells: List<List<WovenCell>>
)
