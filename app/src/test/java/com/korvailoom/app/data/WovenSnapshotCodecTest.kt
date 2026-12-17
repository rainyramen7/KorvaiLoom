package com.korvailoom.app.data

import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WovenSnapshotCodecTest {

    @Test
    fun test_codec_round_trip_normal_and_crossing_cells() {
        val cells = List(6) { r ->
            List(6) { c ->
                when {
                    r == 2 && c == 2 -> WovenCell(primary = SilkColor.Z, underWeft = SilkColor.C)
                    r == 4 && c == 3 -> WovenCell(primary = SilkColor.I, underWeft = SilkColor.K)
                    (r + c) % 2 == 0 -> WovenCell(primary = SilkColor.P)
                    else -> WovenCell(primary = SilkColor.T)
                }
            }
        }
        val original = WovenSnapshot(gridSize = 6, mirrorRepeat = true, cells = cells)

        val encoded = WovenSnapshotCodec.encode(original)
        val decoded = WovenSnapshotCodec.decode(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun test_codec_round_trip_all_10_silk_dyes() {
        val allDyes = SilkColor.entries
        assertEquals(10, allDyes.size)
        val cells = List(4) { r ->
            List(4) { c ->
                val idx = r * 4 + c
                WovenCell(primary = allDyes[idx % allDyes.size])
            }
        }
        val original = WovenSnapshot(gridSize = 4, mirrorRepeat = false, cells = cells)
        assertEquals(original, WovenSnapshotCodec.decode(WovenSnapshotCodec.encode(original)))
    }

    @Test
    fun test_codec_malformed_and_truncated_returns_null() {
        assertNull(WovenSnapshotCodec.decode(""))
        assertNull(WovenSnapshotCodec.decode("garbage"))
        assertNull(WovenSnapshotCodec.decode("0|0|"))
        assertNull(WovenSnapshotCodec.decode("5|0|C,C,C"))
        assertNull(WovenSnapshotCodec.decode("2|2|C,P,T,Z"))
        assertNull(WovenSnapshotCodec.decode("2|0|C,X,T,Z"))
        assertNull(WovenSnapshotCodec.decode("2|0|C/P/T,P,T,Z"))
        assertNull(WovenSnapshotCodec.decode("2|0|C/X,P,T,Z"))
    }
}
