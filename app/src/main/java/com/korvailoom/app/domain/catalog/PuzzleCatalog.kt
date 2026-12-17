package com.korvailoom.app.domain.catalog

import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.LoomVolume
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.SilkColor.A
import com.korvailoom.app.domain.model.SilkColor.B
import com.korvailoom.app.domain.model.SilkColor.C
import com.korvailoom.app.domain.model.SilkColor.E
import com.korvailoom.app.domain.model.SilkColor.I
import com.korvailoom.app.domain.model.SilkColor.K
import com.korvailoom.app.domain.model.SilkColor.P
import com.korvailoom.app.domain.model.SilkColor.T
import com.korvailoom.app.domain.model.SilkColor.V
import com.korvailoom.app.domain.model.SilkColor.Z

object PuzzleCatalog {

    private fun p(vararg coords: Pair<Int, Int>): List<GridCell> =
        coords.map { (r, c) -> GridCell(r, c) }

    private fun level(
        id: String,
        sareeId: String,
        bandIndex: Int,
        tamilName: String,
        englishName: String,
        heritageNote: String,
        gridSize: Int,
        mirrorRepeat: Boolean,
        crossings: Set<GridCell> = emptySet(),
        solution: Map<SilkColor, List<GridCell>>
    ): LoomLevel = LoomLevel(
        id = id,
        sareeId = sareeId,
        bandIndex = bandIndex,
        tamilName = tamilName,
        englishName = englishName,
        heritageNote = heritageNote,
        gridSize = gridSize,
        mirrorRepeat = mirrorRepeat,
        endpoints = solution.mapValues { (_, path) -> path.first() to path.last() },
        crossings = crossings,
        canonicalSolution = solution
    )

    val sarees: List<SareeChapter> = listOf(
        // =====================================================================
        // VOLUME I: FOUNDATIONS OF THE LOOM (5x5 -> 6x6, Pure Flow, 0 crossings)
        // =====================================================================

        // SAREE 1: Kovil Kattam (Temple Checks & Borders)
        SareeChapter(
            id = "kovil_kattam",
            index = 0,
            volume = LoomVolume.FOUNDATIONS,
            tamilName = "கோவில் கட்டம்",
            englishName = "Kovil Kattam",
            subtitle = "Temple Checks & Borders · 5×5",
            bands = listOf(
                level(
                    id = "s1_kattam",
                    sareeId = "kovil_kattam",
                    bandIndex = 0,
                    tamilName = "கட்டம்",
                    englishName = "Kattam Checks",
                    heritageNote = "Classic Kanchipuram checks woven by alternating contrasting warp and weft silk blocks—the foundational rhythm of Tamil handloom cloth.",
                    gridSize = 5,
                    mirrorRepeat = false,
                    solution = mapOf(
                        C to p(1 to 0, 0 to 0, 0 to 1, 1 to 1, 1 to 2, 0 to 2),
                        Z to p(0 to 3, 0 to 4, 1 to 4, 1 to 3, 2 to 3, 2 to 4),
                        T to p(4 to 0, 3 to 0, 2 to 0, 2 to 1, 2 to 2, 3 to 2, 3 to 1, 4 to 1),
                        P to p(4 to 2, 4 to 3, 3 to 3, 3 to 4, 4 to 4)
                    )
                ),
                level(
                    id = "s1_vairaoosi",
                    sareeId = "kovil_kattam",
                    bandIndex = 1,
                    tamilName = "வைரஊசி",
                    englishName = "Vairaoosi Stripes",
                    heritageNote = "Literally 'diamond needle'—fine parallel silk and zari stripes prized for their crisp shimmer along everyday and festive Kanchipuram borders.",
                    gridSize = 5,
                    mirrorRepeat = false,
                    solution = mapOf(
                        C to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4),
                        Z to p(1 to 0, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 2 to 4),
                        T to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 3 to 3, 3 to 4),
                        P to p(3 to 2, 3 to 1, 3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4)
                    )
                ),
                level(
                    id = "s1_rekku",
                    sareeId = "kovil_kattam",
                    bandIndex = 2,
                    tamilName = "ரெக்கு",
                    englishName = "Rekku Temple Teeth",
                    heritageNote = "Sawtooth temple borders (rekku) joined to the saree body by three-shuttle korvai weaving, symbolizing protective Dravidian spires.",
                    gridSize = 5,
                    mirrorRepeat = true,
                    solution = mapOf(
                        C to p(2 to 0, 1 to 0, 0 to 0, 0 to 1, 1 to 1),
                        Z to p(4 to 0, 3 to 0, 3 to 1, 2 to 1, 2 to 2, 1 to 2, 0 to 2, 0 to 3),
                        T to p(4 to 1, 4 to 2, 3 to 2, 3 to 3, 2 to 3, 1 to 3, 1 to 4, 0 to 4),
                        P to p(4 to 3, 4 to 4, 3 to 4, 2 to 4)
                    )
                ),
                level(
                    id = "s1_gopuram",
                    sareeId = "kovil_kattam",
                    bandIndex = 3,
                    tamilName = "கோபுரம்",
                    englishName = "Gopuram Arch",
                    heritageNote = "Inspired by the towering gateways of Kanchipuram's temples—burnished zari arches rising over peacock silk to frame a glowing turmeric lamp.",
                    gridSize = 5,
                    mirrorRepeat = false,
                    solution = mapOf(
                        C to p(2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 1 to 4, 2 to 4),
                        Z to p(3 to 1, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 2 to 3, 3 to 3),
                        T to p(2 to 2, 3 to 2),
                        P to p(3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 3 to 4)
                    )
                ),
                level(
                    id = "s1_pettu_karai",
                    sareeId = "kovil_kattam",
                    bandIndex = 4,
                    tamilName = "பெட்டு கரை",
                    englishName = "Pettu Karai Selvedge",
                    heritageNote = "A dense metallic zari band locking the outer edge of the karai border, giving Kanchipuram silk its unmistakable weight and drape.",
                    gridSize = 5,
                    mirrorRepeat = false,
                    solution = mapOf(
                        Z to p(4 to 0, 3 to 0, 2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 1 to 4, 2 to 4, 3 to 4),
                        C to p(3 to 1, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 2 to 3),
                        T to p(2 to 2, 3 to 2, 3 to 3),
                        P to p(4 to 1, 4 to 2, 4 to 3, 4 to 4)
                    )
                )
            )
        ),

        // SAREE 2: Mangala Vairam (Auspicious Diamonds)
        SareeChapter(
            id = "mangala_vairam",
            index = 1,
            volume = LoomVolume.FOUNDATIONS,
            tamilName = "மங்கள வைரம்",
            englishName = "Mangala Vairam",
            subtitle = "Auspicious Diamonds & Vines · 5×5 → 6×6",
            bands = listOf(
                level(
                    id = "s2_vairam",
                    sareeId = "mangala_vairam",
                    bandIndex = 0,
                    tamilName = "வைரம்",
                    englishName = "Vairam Diamond",
                    heritageNote = "Stepped geometric diamonds woven in symmetric mirror drafts—a signature korvai motif symbolizing clarity, brilliance, and enduring grace.",
                    gridSize = 5,
                    mirrorRepeat = true,
                    solution = mapOf(
                        P to p(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0, 4 to 1, 3 to 1),
                        C to p(0 to 1, 1 to 1, 2 to 1, 2 to 2, 1 to 2, 0 to 2),
                        Z to p(4 to 2, 3 to 2, 3 to 3, 2 to 3, 1 to 3, 0 to 3, 0 to 4),
                        T to p(1 to 4, 2 to 4, 3 to 4, 4 to 4, 4 to 3)
                    )
                ),
                level(
                    id = "s2_rudraksham",
                    sareeId = "mangala_vairam",
                    bandIndex = 1,
                    tamilName = "ருத்ராக்ஷம்",
                    englishName = "Rudraksham Beads",
                    heritageNote = "Named after the sacred rudraksha seed—repeating zari-ringed beads that run like a prayer garland along traditional temple borders.",
                    gridSize = 5,
                    mirrorRepeat = false,
                    solution = mapOf(
                        C to p(1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 1 to 4),
                        Z to p(2 to 0, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 2 to 3, 2 to 4, 3 to 4),
                        T to p(2 to 2, 3 to 2, 3 to 3),
                        P to p(3 to 1, 3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4)
                    )
                ),
                level(
                    id = "s2_thazhampoo",
                    sareeId = "mangala_vairam",
                    bandIndex = 2,
                    tamilName = "தாழம்பூ",
                    englishName = "Thazhampoo Wave",
                    heritageNote = "Inspired by the fragrant pandanus blossom (thazhampoo) of coastal Tamil Nadu—layered diagonal silk waves that mirror into undulating petals.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    solution = mapOf(
                        P to p(3 to 0, 2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 1, 2 to 1),
                        Z to p(5 to 0, 4 to 0, 4 to 1, 3 to 1, 3 to 2, 2 to 2, 2 to 3, 1 to 3, 0 to 3, 0 to 4, 0 to 5),
                        C to p(5 to 1, 5 to 2, 4 to 2, 4 to 3, 3 to 3, 3 to 4, 2 to 4, 1 to 4, 1 to 5, 2 to 5, 3 to 5),
                        T to p(5 to 3, 5 to 4, 5 to 5, 4 to 5, 4 to 4)
                    )
                ),
                level(
                    id = "s2_kalasam",
                    sareeId = "mangala_vairam",
                    bandIndex = 3,
                    tamilName = "கலசம்",
                    englishName = "Kalasam Finial",
                    heritageNote = "The sacred golden vessel crowning every South Indian temple spire—woven as a radiant turmeric core framed by concentric zari and crimson.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    solution = mapOf(
                        C to p(3 to 0, 2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 2 to 5, 3 to 5),
                        Z to p(4 to 1, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 2 to 4, 3 to 4, 4 to 4),
                        T to p(2 to 2, 2 to 3, 3 to 3, 3 to 2, 4 to 2, 4 to 3),
                        P to p(4 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5)
                    )
                ),
                level(
                    id = "s2_kodi",
                    sareeId = "mangala_vairam",
                    bandIndex = 4,
                    tamilName = "கொடி",
                    englishName = "Kodi Running Vine",
                    heritageNote = "A flowing floral vine (kodi) that links motifs continuously across the length of a Kanchipuram border in unbroken gilded harmony.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    solution = mapOf(
                        C to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4, 1 to 3),
                        Z to p(1 to 0, 1 to 1, 1 to 2, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 3 to 5, 3 to 4, 3 to 3, 3 to 2),
                        T to p(2 to 0, 2 to 1, 3 to 1, 3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3),
                        P to p(4 to 4, 4 to 5, 5 to 5, 5 to 4, 5 to 3, 5 to 2, 5 to 1, 5 to 0)
                    )
                )
            )
        ),

        // SAREE 3: Kovil Thoranam (Kolam & Festival Garlands) — introduces Pachai Emerald
        SareeChapter(
            id = "kovil_thoranam",
            index = 2,
            volume = LoomVolume.FOUNDATIONS,
            tamilName = "கோவில் தோரணம்",
            englishName = "Kovil Thoranam",
            subtitle = "Kolam & Mango-Leaf Garlands · 5×5 → 6×6",
            bands = listOf(
                level(
                    id = "s5_mavilai",
                    sareeId = "kovil_thoranam",
                    bandIndex = 0,
                    tamilName = "மாவிலை",
                    englishName = "Mavilai Garland",
                    heritageNote = "Fresh emerald mango-leaf festoons (mavilai thoranam) hung over Tamil thresholds at dawn to welcome prosperity and festive renewal.",
                    gridSize = 5,
                    mirrorRepeat = true,
                    solution = mapOf(
                        Z to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4),
                        E to p(1 to 0, 2 to 0, 3 to 0, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 2 to 2, 2 to 3, 1 to 3),
                        T to p(4 to 0, 4 to 1, 4 to 2, 3 to 2, 3 to 3),
                        C to p(1 to 4, 2 to 4, 3 to 4, 4 to 4, 4 to 3)
                    )
                ),
                level(
                    id = "s5_pulli_kolam",
                    sareeId = "kovil_thoranam",
                    bandIndex = 1,
                    tamilName = "புள்ளிக் கோலம்",
                    englishName = "Pulli Kolam Lattice",
                    heritageNote = "Inspired by morning rice-flour dot geometry (pulli kolam) drawn outside Kanchipuram weaver homes—pure mirrored lattice symmetry.",
                    gridSize = 5,
                    mirrorRepeat = true,
                    solution = mapOf(
                        C to p(0 to 0, 0 to 1, 1 to 1, 1 to 0, 2 to 0, 2 to 1),
                        Z to p(0 to 2, 1 to 2, 2 to 2, 3 to 2, 3 to 1, 3 to 0, 4 to 0, 4 to 1),
                        E to p(0 to 3, 0 to 4, 1 to 4, 1 to 3, 2 to 3, 2 to 4),
                        T to p(4 to 2, 4 to 3, 4 to 4, 3 to 4, 3 to 3)
                    )
                ),
                level(
                    id = "s5_vilakku",
                    sareeId = "kovil_thoranam",
                    bandIndex = 2,
                    tamilName = "அகல் விளக்கு",
                    englishName = "Agal Vilakku Lamp",
                    heritageNote = "Rows of crimson earthen oil lamps glowing along temple courtyards during Karthigai Deepam, rendered in warm haldi turmeric and zari.",
                    gridSize = 5,
                    mirrorRepeat = false,
                    solution = mapOf(
                        E to p(1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 1 to 4, 2 to 4),
                        T to p(2 to 1, 1 to 1, 1 to 2, 1 to 3, 2 to 3),
                        Z to p(2 to 0, 3 to 0, 3 to 1, 3 to 2, 2 to 2),
                        C to p(4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 3 to 4, 3 to 3)
                    )
                ),
                level(
                    id = "s5_sikku_kolam",
                    sareeId = "kovil_thoranam",
                    bandIndex = 3,
                    tamilName = "சிக்குக் கோலம்",
                    englishName = "Sikku Kolam Knot",
                    heritageNote = "Unbroken looping lines of sikku kolam woven into silk terraces—celebrating continuity and patient handloom focus.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    solution = mapOf(
                        E to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 2 to 5, 2 to 4, 1 to 4),
                        Z to p(1 to 0, 1 to 1, 1 to 2, 1 to 3, 2 to 3, 3 to 3, 3 to 4, 3 to 5, 4 to 5, 4 to 4, 4 to 3),
                        C to p(2 to 0, 2 to 1, 2 to 2, 3 to 2, 3 to 1, 3 to 0, 4 to 0, 4 to 1, 4 to 2),
                        T to p(5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5)
                    )
                ),
                level(
                    id = "s5_thoranam_border",
                    sareeId = "kovil_thoranam",
                    bandIndex = 4,
                    tamilName = "தோரணம்",
                    englishName = "Thoranam Canopy",
                    heritageNote = "A grand mirrored temple-doorway canopy pairing pachai emerald leaves with burnished zari and festive crimson trim.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    solution = mapOf(
                        C to p(2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5),
                        Z to p(3 to 0, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 2 to 4, 2 to 5),
                        E to p(4 to 0, 4 to 1, 4 to 2, 3 to 2, 2 to 2, 2 to 3, 3 to 3, 4 to 3, 4 to 4, 3 to 4, 3 to 5, 4 to 5),
                        T to p(5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5)
                    )
                )
            )
        ),

        // =====================================================================
        // VOLUME II: KORVAI INTERLACE (6x6, 1-2 Korvai Crossings)
        // =====================================================================

        // SAREE 4: Korvai Mudichu (Interlaced Heddle Weaves)
        SareeChapter(
            id = "korvai_mudichu",
            index = 3,
            volume = LoomVolume.INTERLACE,
            tamilName = "கோர்வை முடிச்சு",
            englishName = "Korvai Mudichu",
            subtitle = "Interlaced Heddle Weaves · 6×6",
            bands = listOf(
                level(
                    id = "s3_oru_mudichu",
                    sareeId = "korvai_mudichu",
                    bandIndex = 0,
                    tamilName = "ஒரு முடிச்சு",
                    englishName = "Oru Mudichu Crossing",
                    heritageNote = "Your first korvai heddle crossing—where vertical warp zari passes cleanly over horizontal crimson weft, locking two contrasting worlds into one cloth.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 2)),
                    solution = mapOf(
                        P to p(0 to 0, 0 to 1, 1 to 1, 1 to 0),
                        K to p(0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4, 1 to 3),
                        T to p(3 to 0, 3 to 1, 4 to 1, 4 to 0, 5 to 0, 5 to 1),
                        Z to p(0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 5 to 3, 4 to 3, 3 to 3, 3 to 4, 4 to 4),
                        C to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 3 to 5, 4 to 5, 5 to 5, 5 to 4)
                    )
                ),
                level(
                    id = "s3_irattai_pettu",
                    sareeId = "korvai_mudichu",
                    bandIndex = 1,
                    tamilName = "இரட்டை பெட்டு",
                    englishName = "Irattai Pettu Interlace",
                    heritageNote = "Twin zari warp pillars piercing through a continuous crimson weft belt—named for the double-locked pettu bands of traditional bridal weaves.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 1), GridCell(2, 4)),
                    solution = mapOf(
                        C to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5),
                        Z to p(1 to 1, 2 to 1, 3 to 1, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 3 to 4, 2 to 4, 1 to 4),
                        K to p(1 to 0, 0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 3, 0 to 3, 0 to 4, 0 to 5, 1 to 5),
                        T to p(3 to 2, 3 to 3),
                        P to p(3 to 0, 4 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5, 3 to 5)
                    )
                ),
                level(
                    id = "s3_mayil_kan",
                    sareeId = "korvai_mudichu",
                    bandIndex = 2,
                    tamilName = "மயில் கண்",
                    englishName = "Mayil Kan Peacock Eye",
                    heritageNote = "The 'peacock eye' motif—jewel-toned peacock silk framed by interlaced crimson, kanakambaram coral, and a golden zari spine.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(1, 2), GridCell(4, 2)),
                    solution = mapOf(
                        Z to p(0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2),
                        C to p(0 to 1, 0 to 0, 1 to 0, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 0 to 5, 0 to 4, 0 to 3),
                        K to p(5 to 1, 5 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 5 to 5, 5 to 4, 5 to 3),
                        T to p(2 to 0, 2 to 1, 3 to 1, 3 to 0),
                        P to p(2 to 3, 2 to 4, 2 to 5, 3 to 5, 3 to 4, 3 to 3)
                    )
                ),
                level(
                    id = "s3_manga",
                    sareeId = "korvai_mudichu",
                    bandIndex = 3,
                    tamilName = "மாங்கா",
                    englishName = "Manga Mango Paisley",
                    heritageNote = "Kanchipuram's beloved mango paisley (manga)—a curved zari silhouette interlaced with warm kanakambaram silk, symbolizing fertility and renewal.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 3)),
                    solution = mapOf(
                        Z to p(1 to 2, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 4 to 2, 4 to 3, 3 to 3, 2 to 3, 1 to 3, 0 to 3),
                        K to p(3 to 2, 2 to 2, 2 to 3, 2 to 4, 1 to 4, 0 to 4, 0 to 5, 1 to 5, 2 to 5),
                        C to p(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2),
                        P to p(5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5, 3 to 5, 3 to 4, 4 to 4)
                    )
                ),
                level(
                    id = "s3_ther",
                    sareeId = "korvai_mudichu",
                    bandIndex = 4,
                    tamilName = "தேர்",
                    englishName = "Ther Chariot Canopy",
                    heritageNote = "Echoing the carved wooden festival chariots (ther) drawn through Kanchipuram's temple streets—crimson pillars locked over a golden axle beam.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(3, 1), GridCell(3, 4)),
                    solution = mapOf(
                        P to p(2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 2 to 5),
                        C to p(4 to 1, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 2 to 4, 3 to 4, 4 to 4),
                        Z to p(3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5),
                        T to p(2 to 2, 2 to 3),
                        K to p(4 to 0, 5 to 0, 5 to 1, 5 to 2, 4 to 2, 4 to 3, 5 to 3, 5 to 4, 5 to 5, 4 to 5)
                    )
                )
            )
        ),

        // SAREE 5: Ganga Jamuna (Twin-Contrast River Borders)
        SareeChapter(
            id = "ganga_jamuna",
            index = 4,
            volume = LoomVolume.INTERLACE,
            tamilName = "கங்கா ஜமுனா",
            englishName = "Ganga Jamuna",
            subtitle = "Twin-Contrast River Borders · 6×6",
            bands = listOf(
                level(
                    id = "s6_ganga_karai",
                    sareeId = "ganga_jamuna",
                    bandIndex = 0,
                    tamilName = "கங்கை கரை",
                    englishName = "Ganga Emerald Bank",
                    heritageNote = "Named after the meeting of two sacred rivers—Ganga Jamuna sarees weave two contrasting border colors on the top and bottom edges of one silk cloth.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(3, 2)),
                    solution = mapOf(
                        E to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4, 1 to 3, 1 to 2),
                        Z to p(2 to 0, 1 to 0, 1 to 1, 2 to 1, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 5 to 1, 4 to 1),
                        C to p(3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5, 4 to 5, 5 to 5, 5 to 4, 4 to 4, 4 to 3, 5 to 3),
                        P to p(2 to 3, 2 to 4, 2 to 5),
                        T to p(4 to 0, 5 to 0)
                    )
                ),
                level(
                    id = "s6_jamuna_karai",
                    sareeId = "ganga_jamuna",
                    bandIndex = 1,
                    tamilName = "யமுனை கரை",
                    englishName = "Jamuna Crimson Bank",
                    heritageNote = "Contrasting emerald and crimson currents step across twin zari crossings, mirroring the dual-shuttle artistry of Kanchipuram master weavers.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 2), GridCell(3, 4)),
                    solution = mapOf(
                        E to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 5 to 1),
                        Z to p(1 to 1, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 3 to 4, 4 to 4, 5 to 4, 5 to 3),
                        T to p(1 to 0, 2 to 0, 3 to 0, 3 to 1, 4 to 1, 4 to 0, 5 to 0),
                        P to p(0 to 3, 1 to 3, 1 to 4, 0 to 4, 0 to 5, 1 to 5, 2 to 5),
                        C to p(4 to 3, 3 to 3, 3 to 4, 3 to 5, 4 to 5, 5 to 5)
                    )
                ),
                level(
                    id = "s6_sangamam",
                    sareeId = "ganga_jamuna",
                    bandIndex = 2,
                    tamilName = "சங்கமம்",
                    englishName = "Sangamam Confluence",
                    heritageNote = "Where two river dyes meet—a U-shaped zari bridge binds pachai emerald above and kumkum crimson below with zero seam.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 1), GridCell(3, 4)),
                    solution = mapOf(
                        E to p(1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        Z to p(1 to 1, 2 to 1, 3 to 1, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 3 to 4, 2 to 4),
                        K to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 1 to 3, 1 to 2),
                        T to p(3 to 2, 3 to 3, 3 to 4, 3 to 5, 2 to 5),
                        C to p(3 to 0, 4 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5)
                    )
                ),
                level(
                    id = "s6_alai",
                    sareeId = "ganga_jamuna",
                    bandIndex = 3,
                    tamilName = "அலை",
                    englishName = "Alai River Ripples",
                    heritageNote = "Mirrored water ripples (alai) gliding between emerald and crimson shores, accented by shimmering zari and peacock blue.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 3)),
                    solution = mapOf(
                        E to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        Z to p(1 to 2, 1 to 3, 2 to 3, 3 to 3, 3 to 2, 3 to 1, 2 to 1, 1 to 1, 1 to 0),
                        P to p(2 to 2, 2 to 3, 2 to 4, 2 to 5, 3 to 5, 3 to 4, 4 to 4, 4 to 5),
                        T to p(2 to 0, 3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3),
                        C to p(5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5)
                    )
                ),
                level(
                    id = "s6_ganga_jamuna_pallu",
                    sareeId = "ganga_jamuna",
                    bandIndex = 4,
                    tamilName = "இரு கரை பல்லு",
                    englishName = "Iru Karai Pallu",
                    heritageNote = "The crowning Ganga Jamuna pallu where emerald, crimson, and turmeric lock across two contrasting heddle crossings.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 3), GridCell(4, 2)),
                    solution = mapOf(
                        E to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 2 to 4, 2 to 5, 1 to 5),
                        Z to p(1 to 0, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 0 to 4, 0 to 5),
                        T to p(2 to 0, 3 to 0, 3 to 1, 2 to 1, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 5 to 1, 5 to 0),
                        C to p(4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 5 to 5, 5 to 4, 5 to 3),
                        P to p(3 to 3, 3 to 4, 3 to 5)
                    )
                )
            )
        ),

        // SAREE 6: Mayil Chakram (Peacock & Temple Wheel)
        SareeChapter(
            id = "mayil_chakram",
            index = 5,
            volume = LoomVolume.INTERLACE,
            tamilName = "மயில் சக்கரம்",
            englishName = "Mayil Chakram",
            subtitle = "Peacock Plume & Sacred Wheel · 6×6",
            bands = listOf(
                level(
                    id = "s7_mayil_thogai",
                    sareeId = "mayil_chakram",
                    bandIndex = 0,
                    tamilName = "மயில் தோகை",
                    englishName = "Mayil Thogai Plume",
                    heritageNote = "Lustrous shot peacock-teal (mayil kazhuthu) and emerald feathers fanning out in mirrored splendor across Kanchipuram borders.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 2)),
                    solution = mapOf(
                        P to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2, 4 to 1, 3 to 1, 3 to 0, 2 to 0),
                        E to p(1 to 0, 1 to 1, 2 to 1, 2 to 2, 2 to 3, 1 to 3, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        Z to p(2 to 4, 2 to 5, 3 to 5, 3 to 4, 3 to 3, 4 to 3),
                        T to p(4 to 4, 4 to 5, 5 to 5, 5 to 4),
                        C to p(4 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3)
                    )
                ),
                level(
                    id = "s7_chakram",
                    sareeId = "mayil_chakram",
                    bandIndex = 1,
                    tamilName = "சக்கரம்",
                    englishName = "Chakram Sacred Wheel",
                    heritageNote = "The timeless temple chakram symbolizing cosmic rhythm—peacock and emerald rims turning cleanly around a vertical zari spoke.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 3), GridCell(4, 3)),
                    solution = mapOf(
                        Z to p(0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3),
                        P to p(1 to 1, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 0 to 5, 0 to 4),
                        E to p(4 to 1, 4 to 0, 5 to 0, 5 to 1, 5 to 2, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 5 to 5, 5 to 4),
                        T to p(2 to 0, 2 to 1, 2 to 2, 3 to 2, 3 to 1, 3 to 0),
                        C to p(2 to 4, 2 to 5, 3 to 5, 3 to 4)
                    )
                ),
                level(
                    id = "s7_kuyil",
                    sareeId = "mayil_chakram",
                    bandIndex = 2,
                    tamilName = "குயில்",
                    englishName = "Kuyil Songbird",
                    heritageNote = "Named for the Tamil spring songbird (kuyil), often paired with peacocks along traditional Kanchipuram temple groves.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(3, 2)),
                    solution = mapOf(
                        P to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2),
                        Z to p(3 to 0, 3 to 1, 3 to 2, 3 to 3, 2 to 3, 1 to 3, 0 to 3, 0 to 4, 0 to 5),
                        E to p(1 to 0, 1 to 1, 2 to 1, 2 to 0),
                        T to p(1 to 4, 1 to 5, 2 to 5, 2 to 4, 3 to 4, 3 to 5, 4 to 5, 4 to 4, 4 to 3),
                        C to p(4 to 1, 4 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5)
                    )
                ),
                level(
                    id = "s7_thamarai",
                    sareeId = "mayil_chakram",
                    bandIndex = 3,
                    tamilName = "தாமரை",
                    englishName = "Thamarai Lotus Pond",
                    heritageNote = "Crimson lotus petals reflected cleanly across a golden water seam—one of South India's most revered emblems of serenity.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 2), GridCell(2, 3)),
                    solution = mapOf(
                        Z to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5),
                        C to p(3 to 2, 2 to 2, 1 to 2, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 4 to 2),
                        T to p(0 to 0, 0 to 1, 1 to 1, 1 to 0),
                        E to p(0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        P to p(3 to 0, 3 to 1, 4 to 1, 4 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5, 4 to 4, 3 to 4, 3 to 5)
                    )
                ),
                level(
                    id = "s7_mayil_pallu",
                    sareeId = "mayil_chakram",
                    bandIndex = 4,
                    tamilName = "மயில் பல்லு",
                    englishName = "Mayil Pallu Finale",
                    heritageNote = "The radiant peacock pallu—diagonal zari plumes interlacing peacock blue, emerald, crimson, and turmeric into one heirloom drape.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 2), GridCell(4, 4)),
                    solution = mapOf(
                        Z to p(0 to 2, 1 to 2, 2 to 2, 2 to 3, 2 to 4, 3 to 4, 4 to 4, 5 to 4, 5 to 5),
                        P to p(0 to 1, 0 to 0, 1 to 0, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 0 to 5, 0 to 4, 0 to 3),
                        E to p(2 to 0, 2 to 1, 3 to 1, 3 to 0, 4 to 0, 5 to 0, 5 to 1, 4 to 1),
                        C to p(5 to 2, 5 to 3, 4 to 3, 4 to 4, 4 to 5, 3 to 5, 2 to 5),
                        T to p(4 to 2, 3 to 2, 3 to 3)
                    )
                )
            )
        ),

        // SAREE 7: Panchavarnam (Five-Dye Festival Silk) — introduces Kathiripoo Aubergine
        SareeChapter(
            id = "panchavarnam",
            index = 6,
            volume = LoomVolume.INTERLACE,
            tamilName = "பஞ்சவர்ணம்",
            englishName = "Panchavarnam",
            subtitle = "Five-Dye Festival Silk · 6×6",
            bands = listOf(
                level(
                    id = "s8_kathiripoo",
                    sareeId = "panchavarnam",
                    bandIndex = 0,
                    tamilName = "கத்திரிப்பூ",
                    englishName = "Kathiripoo Aubergine",
                    heritageNote = "Named for the rich aubergine blossom (kathiripoo)—one of Kanchipuram's most prized royal purple-plum silk dyes.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 3)),
                    solution = mapOf(
                        B to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 4 to 2),
                        Z to p(1 to 0, 1 to 1, 1 to 2, 2 to 2, 2 to 3, 2 to 4, 2 to 5),
                        E to p(0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        T to p(3 to 2, 3 to 1, 2 to 1, 2 to 0, 3 to 0, 4 to 0, 4 to 1),
                        C to p(5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5, 3 to 5, 3 to 4, 4 to 4)
                    )
                ),
                level(
                    id = "s8_pancha_kattam",
                    sareeId = "panchavarnam",
                    bandIndex = 1,
                    tamilName = "பஞ்ச கட்டம்",
                    englishName = "Pancha Kattam Checks",
                    heritageNote = "Five auspicious temple dyes woven into joyous checkered fields—celebrating the vibrancy of Panchavarnam festival cloth.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 2), GridCell(4, 4)),
                    solution = mapOf(
                        B to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 3 to 2, 3 to 1, 3 to 0),
                        Z to p(2 to 0, 1 to 0, 1 to 1, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 3 to 4, 4 to 4, 5 to 4, 5 to 3),
                        E to p(1 to 4, 1 to 3, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 2 to 5, 3 to 5),
                        C to p(4 to 0, 5 to 0, 5 to 1, 4 to 1, 4 to 2, 5 to 2),
                        T to p(3 to 3, 4 to 3, 4 to 4, 4 to 5, 5 to 5)
                    )
                ),
                level(
                    id = "s8_deepam",
                    sareeId = "panchavarnam",
                    bandIndex = 2,
                    tamilName = "தீபம்",
                    englishName = "Deepam Festival Lamps",
                    heritageNote = "Twin crimson and turmeric lamps resting on a golden zari shelf beneath an evening aubergine sky.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(3, 1), GridCell(3, 4)),
                    solution = mapOf(
                        Z to p(3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5),
                        B to p(2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 2 to 5),
                        T to p(4 to 1, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 2 to 2),
                        C to p(4 to 4, 3 to 4, 2 to 4, 1 to 4, 1 to 3, 2 to 3),
                        E to p(4 to 0, 5 to 0, 5 to 1, 5 to 2, 4 to 2, 4 to 3, 5 to 3, 5 to 4, 5 to 5, 4 to 5)
                    )
                ),
                level(
                    id = "s8_pancha_kodi",
                    sareeId = "panchavarnam",
                    bandIndex = 3,
                    tamilName = "பஞ்ச கொடி",
                    englishName = "Pancha Kodi Vine",
                    heritageNote = "A five-color mirrored festive vine intertwining emerald shoots, aubergine silk, and burnished zari.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(3, 3)),
                    solution = mapOf(
                        B to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        E to p(1 to 0, 1 to 1, 1 to 2, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 4 to 2),
                        Z to p(3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5, 2 to 5, 2 to 4),
                        T to p(2 to 2, 2 to 1, 2 to 0, 3 to 0, 4 to 0, 5 to 0),
                        C to p(4 to 1, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 4 to 5, 4 to 4)
                    )
                ),
                level(
                    id = "s8_utsavam",
                    sareeId = "panchavarnam",
                    bandIndex = 4,
                    tamilName = "உற்சவம்",
                    englishName = "Utsavam Festival Finale",
                    heritageNote = "Inspired by Kanchipuram's grand temple processions (utsavam)—aubergine, peacock, crimson, turmeric, and zari locked in harmony.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 3), GridCell(4, 2)),
                    solution = mapOf(
                        B to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 2 to 2, 2 to 1, 2 to 0),
                        Z to p(1 to 0, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 0 to 5, 0 to 4),
                        T to p(3 to 0, 3 to 1, 3 to 2, 4 to 2, 5 to 2, 5 to 1),
                        C to p(5 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 5 to 5, 5 to 4, 5 to 3),
                        P to p(2 to 4, 2 to 5, 3 to 5, 3 to 4, 3 to 3)
                    )
                )
            )
        ),

        // =====================================================================
        // VOLUME III: MASTER HEIRLOOM SILKS (6x6 -> 7x7, 2-3 Korvai Crossings)
        // =====================================================================

        // SAREE 8: Muhurtham Pattu (Bridal Vermilion & Gold) — introduces Arakku Maroon
        SareeChapter(
            id = "muhurtham_pattu",
            index = 7,
            volume = LoomVolume.HEIRLOOM,
            tamilName = "முஹூர்த்தப் பட்டு",
            englishName = "Muhurtham Pattu",
            subtitle = "Bridal Vermilion & Gold · 6×6 → 7×7",
            bands = listOf(
                level(
                    id = "s9_maalai",
                    sareeId = "muhurtham_pattu",
                    bandIndex = 0,
                    tamilName = "மாலை",
                    englishName = "Maalai Wedding Garland",
                    heritageNote = "Woven in deep arakku (lac maroon) and bridal zari—recalling the fragrant flower garlands exchanged at a Tamil muhurtham.",
                    gridSize = 6,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 1), GridCell(4, 4)),
                    solution = mapOf(
                        A to p(0 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 5 to 1, 5 to 0, 4 to 0, 3 to 0),
                        Z to p(1 to 0, 2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 3 to 4, 4 to 4, 5 to 4, 5 to 5),
                        E to p(0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4, 1 to 3, 1 to 2),
                        C to p(5 to 2, 5 to 3, 4 to 3, 4 to 4, 4 to 5, 3 to 5, 2 to 5),
                        T to p(4 to 2, 3 to 2, 3 to 3)
                    )
                ),
                level(
                    id = "s9_thali_kodi",
                    sareeId = "muhurtham_pattu",
                    bandIndex = 1,
                    tamilName = "தாலிக் கொடி",
                    englishName = "Thali Kodi Sacred Cord",
                    heritageNote = "A diagonal golden cord interlaced across crimson and turmeric silk—symbolizing lifelong bond and auspicious beginnings.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 4), GridCell(4, 1)),
                    solution = mapOf(
                        A to p(2 to 5, 3 to 5, 4 to 5, 5 to 5, 5 to 4, 5 to 3, 5 to 2),
                        Z to p(0 to 4, 1 to 4, 2 to 4, 2 to 3, 2 to 2, 3 to 2, 3 to 1, 4 to 1, 5 to 1, 5 to 0),
                        C to p(0 to 0, 0 to 1, 0 to 2, 0 to 3, 1 to 3, 1 to 4, 1 to 5, 0 to 5),
                        T to p(3 to 0, 4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 3 to 4, 3 to 3),
                        E to p(1 to 2, 1 to 1, 1 to 0, 2 to 0, 2 to 1)
                    )
                ),
                level(
                    id = "s9_nadaswaram",
                    sareeId = "muhurtham_pattu",
                    bandIndex = 2,
                    tamilName = "நாதஸ்வரம்",
                    englishName = "Nadaswaram Temple Pipe",
                    heritageNote = "Honoring the resonant golden nadaswaram that heralds every Kanchipuram wedding dawn—a slender zari reed rising through arakku and crimson.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 3), GridCell(5, 3)),
                    solution = mapOf(
                        Z to p(0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3, 6 to 3),
                        A to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 1, 1 to 0, 2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 2 to 6),
                        E to p(0 to 4, 0 to 5, 0 to 6, 1 to 6, 1 to 5, 1 to 4),
                        T to p(3 to 0, 3 to 1, 3 to 2, 4 to 2, 4 to 1, 4 to 0),
                        K to p(3 to 4, 3 to 5, 3 to 6, 4 to 6, 4 to 5, 4 to 4),
                        C to p(6 to 0, 5 to 0, 5 to 1, 6 to 1, 6 to 2, 5 to 2, 5 to 3, 5 to 4, 6 to 4, 6 to 5, 5 to 5, 5 to 6, 6 to 6)
                    )
                ),
                level(
                    id = "s9_kuthuvilakku",
                    sareeId = "muhurtham_pattu",
                    bandIndex = 3,
                    tamilName = "குத்துவிளக்கு",
                    englishName = "Kuthuvilakku Brass Lamp",
                    heritageNote = "The tall standing brass lamp lit at every Tamil celebration—turmeric radiance crowning a three-crossing zari pedestal.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 3), GridCell(4, 2), GridCell(4, 4)),
                    solution = mapOf(
                        T to p(0 to 3, 1 to 3, 2 to 3, 3 to 3),
                        Z to p(4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 4 to 6),
                        A to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 1, 1 to 0, 2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 2 to 6),
                        E to p(0 to 4, 0 to 5, 0 to 6, 1 to 6, 1 to 5, 1 to 4),
                        C to p(3 to 0, 3 to 1, 3 to 2, 4 to 2, 5 to 2, 5 to 1, 5 to 0, 6 to 0, 6 to 1, 6 to 2, 6 to 3, 5 to 3),
                        K to p(3 to 6, 3 to 5, 3 to 4, 4 to 4, 5 to 4, 5 to 5, 5 to 6, 6 to 6, 6 to 5, 6 to 4)
                    )
                ),
                level(
                    id = "s9_mangalyam_pallu",
                    sareeId = "muhurtham_pattu",
                    bandIndex = 4,
                    tamilName = "மாங்கல்யம் பல்லு",
                    englishName = "Mangalyam Bridal Pallu",
                    heritageNote = "The heirloom bridal pallu—pure gold zari looping cleanly through three sacred crossings over deep arakku maroon and turmeric silk.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 3), GridCell(3, 2), GridCell(3, 4)),
                    solution = mapOf(
                        A to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 3, 1 to 4, 0 to 4, 0 to 5, 0 to 6, 1 to 6, 1 to 5),
                        Z to p(0 to 3, 1 to 3, 2 to 3, 2 to 2, 3 to 2, 4 to 2, 4 to 3, 4 to 4, 3 to 4, 2 to 4, 2 to 5, 2 to 6),
                        T to p(1 to 0, 1 to 1, 2 to 1, 2 to 0, 3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5, 3 to 6),
                        C to p(4 to 0, 4 to 1, 5 to 1, 5 to 0, 6 to 0, 6 to 1, 6 to 2, 5 to 2, 5 to 3, 6 to 3),
                        K to p(4 to 6, 4 to 5, 5 to 5, 5 to 6, 6 to 6, 6 to 5, 6 to 4, 5 to 4)
                    )
                )
            )
        ),

        // SAREE 9: Aayiram Butta (Thousand-Motif Brocade) — introduces Vadamalli Magenta
        SareeChapter(
            id = "aayiram_butta",
            index = 8,
            volume = LoomVolume.HEIRLOOM,
            tamilName = "ஆயிரம் புட்டா",
            englishName = "Aayiram Butta",
            subtitle = "Thousand-Motif Brocade · 7×7",
            bands = listOf(
                level(
                    id = "s10_nakshatram",
                    sareeId = "aayiram_butta",
                    bandIndex = 0,
                    tamilName = "நட்சத்திரம்",
                    englishName = "Nakshatram Star Butta",
                    heritageNote = "Inspired by Kanchipuram's legendary 'thousand-butta' brocades—radiant zari stars woven across rich vadamalli magenta and neelam indigo.",
                    gridSize = 7,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 2), GridCell(4, 4)),
                    solution = mapOf(
                        V to p(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 3 to 2, 3 to 1, 3 to 0, 2 to 0, 1 to 0),
                        Z to p(1 to 1, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 3 to 4, 4 to 4, 5 to 4, 5 to 3, 5 to 2, 4 to 2),
                        I to p(1 to 3, 0 to 3, 0 to 4, 1 to 4, 1 to 5, 0 to 5, 0 to 6, 1 to 6, 2 to 6, 2 to 5),
                        T to p(3 to 3, 4 to 3, 4 to 4, 4 to 5, 4 to 6, 3 to 6, 3 to 5),
                        P to p(4 to 0, 4 to 1, 5 to 1, 5 to 0, 6 to 0, 6 to 1, 6 to 2),
                        K to p(6 to 3, 6 to 4, 6 to 5, 6 to 6, 5 to 6, 5 to 5)
                    )
                ),
                level(
                    id = "s10_mallipoo",
                    sareeId = "aayiram_butta",
                    bandIndex = 1,
                    tamilName = "மல்லிப்பூ",
                    englishName = "Mallipoo Jasmine Bud",
                    heritageNote = "Delicate jasmine buds (mallipoo) scattered across festive vadamalli silk—a beloved classical motif of Madurai and Kanchipuram looms.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 4), GridCell(4, 2)),
                    solution = mapOf(
                        V to p(0 to 6, 0 to 5, 0 to 4, 1 to 4, 2 to 4, 3 to 4, 3 to 5, 3 to 6, 2 to 6, 1 to 6),
                        Z to p(1 to 5, 2 to 5, 2 to 4, 2 to 3, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 5 to 3, 5 to 4, 4 to 4),
                        E to p(1 to 3, 0 to 3, 0 to 2, 1 to 2, 1 to 1, 0 to 1, 0 to 0, 1 to 0, 2 to 0, 2 to 1),
                        T to p(3 to 3, 4 to 3, 4 to 2, 4 to 1, 4 to 0, 3 to 0, 3 to 1),
                        I to p(4 to 6, 4 to 5, 5 to 5, 5 to 6, 6 to 6, 6 to 5, 6 to 4),
                        C to p(6 to 3, 6 to 2, 6 to 1, 6 to 0, 5 to 0, 5 to 1)
                    )
                ),
                level(
                    id = "s10_kuyil_kan",
                    sareeId = "aayiram_butta",
                    bandIndex = 2,
                    tamilName = "குயில் கண்",
                    englishName = "Kuyil Kan Brocade",
                    heritageNote = "Tiny jewel-like 'cuckoo eye' motifs woven in alternating rows across a sinuous three-crossing zari ribbon.",
                    gridSize = 7,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(1, 2), GridCell(3, 4), GridCell(5, 2)),
                    solution = mapOf(
                        Z to p(0 to 2, 1 to 2, 2 to 2, 2 to 3, 2 to 4, 3 to 4, 4 to 4, 4 to 3, 4 to 2, 5 to 2, 6 to 2),
                        V to p(0 to 1, 0 to 0, 1 to 0, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 1 to 6, 0 to 6, 0 to 5, 0 to 4, 0 to 3),
                        I to p(6 to 1, 6 to 0, 5 to 0, 5 to 1, 5 to 2, 5 to 3, 5 to 4, 5 to 5, 5 to 6, 6 to 6, 6 to 5, 6 to 4, 6 to 3),
                        E to p(2 to 0, 2 to 1, 3 to 1, 3 to 0, 4 to 0, 4 to 1),
                        T to p(3 to 2, 3 to 3, 3 to 4, 3 to 5, 2 to 5, 2 to 6, 3 to 6),
                        C to p(4 to 5, 4 to 6)
                    )
                ),
                level(
                    id = "s10_vaira_butta",
                    sareeId = "aayiram_butta",
                    bandIndex = 3,
                    tamilName = "வைர புட்டா",
                    englishName = "Vaira Butta Sprig",
                    heritageNote = "Seven luminous silk dyes converge in a mirrored diamond brocade—emerald arches and crimson sprigs locked over pure gold zari.",
                    gridSize = 7,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 1), GridCell(2, 5), GridCell(4, 3)),
                    solution = mapOf(
                        Z to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 2 to 6),
                        V to p(1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 0 to 6, 1 to 6),
                        E to p(4 to 1, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 2 to 5, 3 to 5, 4 to 5),
                        T to p(3 to 3, 4 to 3, 5 to 3, 5 to 4, 5 to 5),
                        C to p(3 to 2, 4 to 2, 4 to 3, 4 to 4, 3 to 4),
                        B to p(3 to 0, 4 to 0, 5 to 0, 5 to 1, 5 to 2),
                        I to p(6 to 0, 6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5, 6 to 6, 5 to 6, 4 to 6, 3 to 6)
                    )
                ),
                level(
                    id = "s10_aayiram_pallu",
                    sareeId = "aayiram_butta",
                    bandIndex = 4,
                    tamilName = "ஆயிரம் பல்லு",
                    englishName = "Aayiram Brocade Pallu",
                    heritageNote = "An opulent eight-dye Aayiram Butta pallu—jewel sprigs nestled around a triple-crossed central spine of woven gold zari.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 3), GridCell(3, 3), GridCell(5, 3)),
                    solution = mapOf(
                        Z to p(0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3, 6 to 3),
                        V to p(0 to 0, 1 to 0, 1 to 1, 0 to 1, 0 to 2, 1 to 2, 1 to 3, 1 to 4, 0 to 4, 0 to 5, 1 to 5, 1 to 6, 0 to 6),
                        T to p(3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5, 3 to 6),
                        E to p(2 to 0, 2 to 1, 2 to 2),
                        C to p(2 to 4, 2 to 5, 2 to 6),
                        B to p(4 to 0, 4 to 1, 4 to 2),
                        K to p(4 to 4, 4 to 5, 4 to 6),
                        I to p(6 to 0, 5 to 0, 5 to 1, 6 to 1, 6 to 2, 5 to 2, 5 to 3, 5 to 4, 6 to 4, 6 to 5, 5 to 5, 5 to 6, 6 to 6)
                    )
                )
            )
        ),

        // SAREE 10: Kanchi Pattu (Master Heirloom Saree — crowning 10th Saree!)
        SareeChapter(
            id = "kanchi_pattu",
            index = 9,
            volume = LoomVolume.HEIRLOOM,
            tamilName = "காஞ்சிப் பட்டு",
            englishName = "Kanchi Pattu",
            subtitle = "Master Heirloom Saree · 6×6 → 7×7",
            bands = listOf(
                level(
                    id = "s4_muthu_seer",
                    sareeId = "kanchi_pattu",
                    bandIndex = 0,
                    tamilName = "முத்து சீர்",
                    englishName = "Muthu Seer Garland",
                    heritageNote = "Delicate pearl-like zari garlands winding through deep neelam indigo and crimson—woven for heirloom ceremonial sarees.",
                    gridSize = 6,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(1, 2), GridCell(4, 3)),
                    solution = mapOf(
                        I to p(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0, 5 to 1, 5 to 2),
                        Z to p(0 to 1, 0 to 2, 1 to 2, 2 to 2, 2 to 3, 3 to 3, 4 to 3, 5 to 3),
                        C to p(2 to 1, 1 to 1, 1 to 2, 1 to 3, 0 to 3, 0 to 4, 0 to 5, 1 to 5, 1 to 4),
                        K to p(3 to 2, 3 to 1, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 5 to 5, 5 to 4),
                        T to p(2 to 4, 2 to 5, 3 to 5, 3 to 4)
                    )
                ),
                level(
                    id = "s4_annapakshi",
                    sareeId = "kanchi_pattu",
                    bandIndex = 1,
                    tamilName = "அன்னபட்சி",
                    englishName = "Annapakshi Swan Crest",
                    heritageNote = "The mythical celestial swan (annapakshi) of South Indian textile lore—celebrated for discerning pure essence, rendered here in interlaced zari over indigo.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 2), GridCell(4, 4)),
                    solution = mapOf(
                        I to p(3 to 0, 2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 0 to 6, 1 to 6, 2 to 6, 3 to 6),
                        Z to p(1 to 3, 1 to 4, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 4 to 4, 4 to 3, 4 to 2, 3 to 2, 2 to 2, 1 to 2),
                        C to p(1 to 1, 2 to 1, 2 to 2, 2 to 3, 2 to 4),
                        T to p(3 to 3, 3 to 4, 4 to 4, 5 to 4, 5 to 5),
                        K to p(3 to 1, 4 to 1, 5 to 1, 5 to 0, 4 to 0),
                        P to p(6 to 0, 6 to 1, 6 to 2, 5 to 2, 5 to 3, 6 to 3, 6 to 4, 6 to 5, 6 to 6, 5 to 6, 4 to 6)
                    )
                ),
                level(
                    id = "s4_yali",
                    sareeId = "kanchi_pattu",
                    bandIndex = 2,
                    tamilName = "யாளி",
                    englishName = "Yali Temple Guardian",
                    heritageNote = "Inspired by the stone yali pillars guarding Kanchipuram's mandapams—mirrored crimson and coral crests anchored by a golden vertical spine.",
                    gridSize = 7,
                    mirrorRepeat = true,
                    crossings = setOf(GridCell(2, 3), GridCell(4, 3)),
                    solution = mapOf(
                        Z to p(1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3),
                        I to p(1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 0 to 6, 1 to 6),
                        C to p(2 to 0, 2 to 1, 1 to 1, 1 to 2, 2 to 2, 2 to 3, 2 to 4, 1 to 4, 1 to 5, 2 to 5, 2 to 6, 3 to 6, 3 to 5, 3 to 4),
                        K to p(4 to 0, 4 to 1, 5 to 1, 5 to 2, 4 to 2, 4 to 3, 4 to 4, 5 to 4, 5 to 5, 4 to 5, 4 to 6),
                        T to p(3 to 0, 3 to 1, 3 to 2),
                        P to p(5 to 0, 6 to 0, 6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5, 6 to 6, 5 to 6)
                    )
                ),
                level(
                    id = "s4_raja_gopuram",
                    sareeId = "kanchi_pattu",
                    bandIndex = 3,
                    tamilName = "ராஜ கோபுரம்",
                    englishName = "Raja Gopuram Spire",
                    heritageNote = "The grand royal temple tower—three korvai crossings lock crimson, turmeric, and coral tiers straight through a luminous zari lintel.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(3, 1), GridCell(3, 3), GridCell(3, 5)),
                    solution = mapOf(
                        Z to p(3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5, 3 to 6),
                        I to p(2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 0 to 6, 1 to 6, 2 to 6),
                        C to p(4 to 2, 5 to 2, 5 to 1, 4 to 1, 3 to 1, 2 to 1, 1 to 1, 1 to 2, 2 to 2),
                        K to p(4 to 4, 5 to 4, 5 to 5, 4 to 5, 3 to 5, 2 to 5, 1 to 5, 1 to 4, 2 to 4),
                        T to p(1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3),
                        P to p(4 to 0, 5 to 0, 6 to 0, 6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5, 6 to 6, 5 to 6, 4 to 6)
                    )
                ),
                level(
                    id = "s4_pattu_pallu",
                    sareeId = "kanchi_pattu",
                    bandIndex = 4,
                    tamilName = "பட்டுப் பல்லு",
                    englishName = "Pattu Pallu Finale",
                    heritageNote = "The crowning pallu (mundhanai) of a master Kanchipuram saree—all six heritage silk dyes interlaced across three korvai crossings in woven harmony.",
                    gridSize = 7,
                    mirrorRepeat = false,
                    crossings = setOf(GridCell(2, 2), GridCell(2, 4), GridCell(4, 3)),
                    solution = mapOf(
                        I to p(1 to 1, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4, 0 to 5, 0 to 6, 1 to 6),
                        Z to p(2 to 0, 2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 2 to 6),
                        C to p(1 to 3, 1 to 2, 2 to 2, 3 to 2, 3 to 1, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 3 to 5, 3 to 4, 2 to 4, 1 to 4, 1 to 5),
                        T to p(3 to 3, 4 to 3, 5 to 3, 5 to 4, 5 to 5),
                        K to p(3 to 0, 4 to 0, 5 to 0, 5 to 1, 5 to 2),
                        P to p(6 to 0, 6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5, 6 to 6, 5 to 6, 4 to 6, 3 to 6)
                    )
                )
            )
        )
    )

    val allLevels: List<LoomLevel> = sarees.flatMap { it.bands }

    val sareesByVolume: Map<LoomVolume, List<SareeChapter>> = sarees.groupBy { it.volume }

    private val sareeById: Map<String, SareeChapter> = sarees.associateBy { it.id }
    private val levelById: Map<String, LoomLevel> = allLevels.associateBy { it.id }

    fun getSaree(sareeId: String): SareeChapter? = sareeById[sareeId]

    fun getLevel(levelId: String): LoomLevel? = levelById[levelId]

    fun nextLevelInSaree(levelId: String): LoomLevel? {
        val current = levelById[levelId] ?: return null
        val saree = sareeById[current.sareeId] ?: return null
        return saree.bands.getOrNull(current.bandIndex + 1)
    }
}
