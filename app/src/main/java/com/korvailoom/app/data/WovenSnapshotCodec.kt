package com.korvailoom.app.data

import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot

object WovenSnapshotCodec {

    fun encode(snapshot: WovenSnapshot): String {
        val mirrorFlag = if (snapshot.mirrorRepeat) "1" else "0"
        val tokens = snapshot.cells.flatten().joinToString(",") { cell ->
            if (cell.underWeft != null) "${cell.primary.code}/${cell.underWeft.code}"
            else "${cell.primary.code}"
        }
        return "${snapshot.gridSize}|$mirrorFlag|$tokens"
    }

    fun decode(raw: String): WovenSnapshot? {
        if (raw.isBlank()) return null
        val parts = raw.split('|')
        if (parts.size != 3) return null

        val gridSize = parts[0].toIntOrNull() ?: return null
        if (gridSize !in 2..12) return null

        val mirrorRepeat = when (parts[1]) {
            "0" -> false
            "1" -> true
            else -> return null
        }

        val tokens = parts[2].split(',')
        if (tokens.size != gridSize * gridSize) return null

        val flatCells = ArrayList<WovenCell>(tokens.size)
        for (token in tokens) {
            val cell = parseCellToken(token) ?: return null
            flatCells.add(cell)
        }

        val rows = List(gridSize) { r ->
            flatCells.subList(r * gridSize, (r + 1) * gridSize).toList()
        }
        return WovenSnapshot(
            gridSize = gridSize,
            mirrorRepeat = mirrorRepeat,
            cells = rows
        )
    }

    private fun parseCellToken(token: String): WovenCell? {
        if (token.isEmpty()) return null
        return if ('/' in token) {
            val pair = token.split('/')
            if (pair.size != 2 || pair[0].length != 1 || pair[1].length != 1) return null
            val primary = SilkColor.fromCode(pair[0][0]) ?: return null
            val under = SilkColor.fromCode(pair[1][0]) ?: return null
            WovenCell(primary = primary, underWeft = under)
        } else {
            if (token.length != 1) return null
            val primary = SilkColor.fromCode(token[0]) ?: return null
            WovenCell(primary = primary, underWeft = null)
        }
    }
}
