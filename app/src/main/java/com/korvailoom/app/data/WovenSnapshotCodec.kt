package com.korvailoom.app.data

import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot

object WovenSnapshotCodec {

    private val SINGLE_DYE_CELLS: Array<WovenCell> =
        Array(SilkColor.entries.size) { idx -> WovenCell(primary = SilkColor.entries[idx], underWeft = null) }

    private fun singleDyeCell(color: SilkColor): WovenCell = SINGLE_DYE_CELLS[color.ordinal]

    fun encode(snapshot: WovenSnapshot): String {
        val n = snapshot.gridSize
        val sb = StringBuilder(n * n * 3 + 8)
        sb.append(n).append('|').append(if (snapshot.mirrorRepeat) '1' else '0').append('|')
        var first = true
        for (row in snapshot.cells) {
            for (cell in row) {
                if (!first) sb.append(',')
                first = false
                sb.append(cell.primary.code)
                val under = cell.underWeft
                if (under != null) {
                    sb.append('/').append(under.code)
                }
            }
        }
        return sb.toString()
    }

    fun decode(raw: String): WovenSnapshot? {
        if (raw.isBlank()) return null
        val len = raw.length
        val sep1 = raw.indexOf('|')
        if (sep1 <= 0) return null
        val sep2 = raw.indexOf('|', sep1 + 1)
        if (sep2 != sep1 + 2) return null
        if (raw.indexOf('|', sep2 + 1) != -1) return null

        val gridSize = parseGridSize(raw, 0, sep1) ?: return null
        if (gridSize !in 2..12) return null

        val mirrorRepeat = when (raw[sep1 + 1]) {
            '0' -> false
            '1' -> true
            else -> return null
        }

        val expectedCells = gridSize * gridSize
        val rows = ArrayList<List<WovenCell>>(gridSize)
        var pos = sep2 + 1

        for (r in 0 until gridSize) {
            val row = ArrayList<WovenCell>(gridSize)
            for (c in 0 until gridSize) {
                val cellIndex = r * gridSize + c
                val isLast = cellIndex == expectedCells - 1
                if (pos >= len) return null
                val nextComma = raw.indexOf(',', pos)
                val tokenEnd = if (isLast) {
                    if (nextComma != -1) return null
                    len
                } else {
                    if (nextComma == -1) return null
                    nextComma
                }
                val cell = parseCellToken(raw, pos, tokenEnd) ?: return null
                row.add(cell)
                pos = tokenEnd + 1
            }
            rows.add(row)
        }

        return WovenSnapshot(
            gridSize = gridSize,
            mirrorRepeat = mirrorRepeat,
            cells = rows
        )
    }

    private fun parseGridSize(raw: String, start: Int, end: Int): Int? {
        if (start >= end || end - start > 2) return null
        var value = 0
        for (i in start until end) {
            val ch = raw[i]
            if (ch !in '0'..'9') return null
            value = value * 10 + (ch - '0')
        }
        return value
    }

    private fun parseCellToken(raw: String, start: Int, end: Int): WovenCell? {
        return when (end - start) {
            1 -> {
                val primary = SilkColor.fromCode(raw[start]) ?: return null
                singleDyeCell(primary)
            }
            3 -> {
                if (raw[start + 1] != '/') return null
                val primary = SilkColor.fromCode(raw[start]) ?: return null
                val under = SilkColor.fromCode(raw[start + 2]) ?: return null
                WovenCell(primary = primary, underWeft = under)
            }
            else -> null
        }
    }
}
