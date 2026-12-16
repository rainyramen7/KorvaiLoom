package com.korvailoom.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class WovenCell(
    val primary: SilkColor,
    val underWeft: SilkColor? = null
)

@Immutable
data class WovenSnapshot(
    val gridSize: Int,
    val mirrorRepeat: Boolean,
    val cells: List<List<WovenCell>>
) {
    private val cachedHash: Int = computeHash()

    private fun computeHash(): Int {
        var result = gridSize
        result = 31 * result + mirrorRepeat.hashCode()
        result = 31 * result + cells.hashCode()
        return result
    }

    override fun hashCode(): Int = cachedHash
}
