package com.korvailoom.app.data

import com.korvailoom.app.domain.model.CustomWeave
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomWeaveCodecTest {

    @Test
    fun test_round_trip_multiple_custom_weaves_including_special_chars() {
        val snap1 = WovenSnapshot(5, false, List(5) { List(5) { WovenCell(SilkColor.Z) } })
        val snap2 = WovenSnapshot(6, true, List(6) { List(6) { WovenCell(SilkColor.E) } })
        val items = listOf(
            CustomWeave("cw_1", "கோவில் | My Border;", snap1, 1700000000000L),
            CustomWeave("cw_2", "100% Gold\tTab\nLine ✦", snap2, 1700000005000L)
        )

        val encoded = CustomWeaveCodec.encodeList(items)
        val decoded = CustomWeaveCodec.decodeList(encoded)
        assertEquals(items, decoded)
    }

    @Test
    fun test_malformed_lines_are_skipped_gracefully() {
        val snap = WovenSnapshot(5, false, List(5) { List(5) { WovenCell(SilkColor.C) } })
        val validLine = CustomWeaveCodec.encodeList(listOf(CustomWeave("cw_ok", "Valid", snap, 123L)))
        val badPercentLine = "cw_bad\tbad%ZZtitle\t123\t${WovenSnapshotCodec.encode(snap)}"
        val blankIdLine = "   \tValid\t123\t${WovenSnapshotCodec.encode(snap)}"
        val mixed = "corrupt_line\n\n$validLine\n$badPercentLine\n$blankIdLine\nbad\tfields\tnot_a_number\t5|0|BAD"

        val decoded = CustomWeaveCodec.decodeList(mixed)
        assertEquals(1, decoded.size)
        assertEquals("cw_ok", decoded.first().id)
        assertTrue(CustomWeaveCodec.decodeList("").isEmpty())
    }
}
