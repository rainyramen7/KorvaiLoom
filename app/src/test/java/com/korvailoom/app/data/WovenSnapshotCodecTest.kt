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
    fun test_codec_malformed_and_truncated_returns_null() {
        assertNull(WovenSnapshotCodec.decode(""))
        assertNull(WovenSnapshotCodec.decode("garbage"))
        assertNull(WovenSnapshotCodec.decode("0|0|"))
        assertNull(WovenSnapshotCodec.decode("5|0|C,C,C")) // truncated
        assertNull(WovenSnapshotCodec.decode("2|2|C,P,T,Z")) // invalid mirror flag
        assertNull(WovenSnapshotCodec.decode("2|0|C,X,T,Z")) // unknown dye code
        assertNull(WovenSnapshotCodec.decode("2|0|C/P/T,P,T,Z")) // extra slash
        assertNull(WovenSnapshotCodec.decode("2|0|C/X,P,T,Z")) // unknown underWeft
        assertNull(WovenSnapshotCodec.decode("2|0|C,P,T,Z,")) // trailing comma
        assertNull(WovenSnapshotCodec.decode("2|0|C,P,T,Z|extra")) // extra pipe
        assertNull(WovenSnapshotCodec.decode("13|0|C")) // gridSize out of range
    }
}
