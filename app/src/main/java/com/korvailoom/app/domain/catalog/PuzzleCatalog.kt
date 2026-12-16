package com.korvailoom.app.domain.catalog

import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.SilkColor.C
import com.korvailoom.app.domain.model.SilkColor.I
import com.korvailoom.app.domain.model.SilkColor.K
import com.korvailoom.app.domain.model.SilkColor.P
import com.korvailoom.app.domain.model.SilkColor.T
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
        // SAREE 1: Kovil Kattam (Temple Checks & Borders) — 5x5, 4 dyes
        // =====================================================================
        SareeChapter(
            id = "kovil_kattam",
            index = 0,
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

        // =====================================================================
        // SAREE 2: Mangala Vairam (Auspicious Diamonds) — 5x5 -> 6x6, 4 dyes
        // =====================================================================
        SareeChapter(
            id = "mangala_vairam",
            index = 1,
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

        // =====================================================================
        // SAREE 3: Korvai Mudichu (Interlaced Heddle Weaves) — 6x6, 1-2 crossings
        // =====================================================================
        SareeChapter(
            id = "korvai_mudichu",
            index = 2,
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

        // =====================================================================
        // SAREE 4: Kanchi Pattu (Master Heirloom Saree) — 6x6 -> 7x7, 2-3 crossings
        // =====================================================================
        SareeChapter(
            id = "kanchi_pattu",
            index = 3,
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
