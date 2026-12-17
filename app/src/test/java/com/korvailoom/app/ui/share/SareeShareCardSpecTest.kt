package com.korvailoom.app.ui.share

import com.korvailoom.app.domain.catalog.PuzzleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SareeShareCardSpecTest {

    @Test
    fun test_signature_formatting_defaults_trims_and_clamps() {
        assertEquals("Handwoven on Korvai Loom", SareeShareCardSpec.formatSignatureLine(""))
        assertEquals("Handwoven on Korvai Loom", SareeShareCardSpec.formatSignatureLine("   \t  "))
        assertEquals("Woven by Ganesh", SareeShareCardSpec.formatSignatureLine("  Ganesh  "))
        val longName = "A".repeat(50)
        assertEquals("Woven by " + "A".repeat(32), SareeShareCardSpec.formatSignatureLine(longName))
    }

    @Test
    fun test_motif_colophon_and_safe_filename() {
        val saree = PuzzleCatalog.getSaree("kovil_kattam")!!
        val colophon = SareeShareCardSpec.formatMotifColophon(saree)
        assertEquals("கட்டம் · வைரஊசி · ரெக்கு · கோபுரம் · பெட்டு கரை", colophon)
        assertEquals("korvai_kovil_kattam.png", SareeShareCardSpec.safeShareFileName(saree.id))
        assertEquals("korvai_weird_id.png", SareeShareCardSpec.safeShareFileName("../weird/id"))
    }

    @Test
    fun test_4_by_5_poster_layout_geometry_is_in_bounds() {
        val layout = SareeShareCardSpec.computeLayout()
        assertEquals(1080, SareeShareCardSpec.CARD_WIDTH)
        assertEquals(1350, SareeShareCardSpec.CARD_HEIGHT)
        assertEquals(5, layout.bandCount)
        assertTrue(layout.clothLeft > 40f && layout.clothRight < 1040f)
        assertTrue(layout.clothTop > 220f && layout.clothBottom + layout.fringeHeight < 1080f)
        assertTrue(layout.bandHeight > 100f)

        val half = SareeShareCardSpec.computeLayout(scale = 0.5f)
        assertEquals(540, half.width)
        assertEquals(675, half.height)
    }

    @Test
    fun test_fitted_text_size_scales_down_long_lines_within_bounds() {
        // Fits comfortably: keep base size
        assertEquals(38f, SareeShareCardSpec.computeFittedTextSize(600f, 920f, 38f, 20f), 0.01f)
        // Overflows maxWidth (e.g. 1200px measured vs 900px max): scales proportionally to 28.5f
        assertEquals(28.5f, SareeShareCardSpec.computeFittedTextSize(1200f, 900f, 38f, 20f), 0.01f)
        // Extreme overflow: clamps cleanly at minSize floor
        assertEquals(20f, SareeShareCardSpec.computeFittedTextSize(3000f, 900f, 38f, 20f), 0.01f)
    }
}
