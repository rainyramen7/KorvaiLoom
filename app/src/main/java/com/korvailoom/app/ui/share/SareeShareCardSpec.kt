package com.korvailoom.app.ui.share

import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.model.SareeChapter

data class ShareCardLayout(
    val width: Int,
    val height: Int,
    val outerInset: Float,
    val innerInset: Float,
    val clothLeft: Float,
    val clothTop: Float,
    val clothRight: Float,
    val clothBottom: Float,
    val zariDividerHeight: Float,
    val bandCount: Int,
    val bandHeight: Float,
    val fringeHeight: Float
) {
    val clothWidth: Float get() = clothRight - clothLeft
    val clothHeight: Float get() = clothBottom - clothTop
}

object SareeShareCardSpec {
    const val CARD_WIDTH = 1080
    const val CARD_HEIGHT = 1350

    fun formatSignatureLine(weaverName: String): String {
        val cleaned = weaverName.trim().take(ProgressRepository.MAX_WEAVER_NAME_LENGTH)
        return if (cleaned.isEmpty()) "Handwoven on Korvai Loom" else "Woven by $cleaned"
    }

    fun formatMotifColophon(saree: SareeChapter): String {
        return saree.bands.joinToString(" · ") { it.tamilName }
    }

    fun safeShareFileName(sareeId: String): String {
        val sanitized = sareeId.replace(Regex("[^a-zA-Z0-9_]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .ifEmpty { "saree" }
        return "korvai_$sanitized.png"
    }

    fun computeLayout(bandCount: Int = 5): ShareCardLayout {
        val safeBands = bandCount.coerceAtLeast(1)
        val outerInset = 36f
        val innerInset = 50f
        val clothLeft = 88f
        val clothRight = CARD_WIDTH - 88f
        val clothTop = 278f
        val clothBottom = 978f
        val zariDividerH = 10f
        val totalDividers = (safeBands + 1) * zariDividerH
        val bandH = (clothBottom - clothTop - totalDividers) / safeBands
        val fringeH = 54f

        return ShareCardLayout(
            width = CARD_WIDTH,
            height = CARD_HEIGHT,
            outerInset = outerInset,
            innerInset = innerInset,
            clothLeft = clothLeft,
            clothTop = clothTop,
            clothRight = clothRight,
            clothBottom = clothBottom,
            zariDividerHeight = zariDividerH,
            bandCount = safeBands,
            bandHeight = bandH,
            fringeHeight = fringeH
        )
    }
}
