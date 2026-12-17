package com.korvailoom.app.ui.share

import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.model.LoomVolume
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.WovenSnapshot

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

    const val CUSTOM_WEAVE_EYEBROW = "SONDHA NESAVU · CUSTOM WEAVE"

    fun customWeaveShareChapter(id: String, title: String): SareeChapter {
        val cleaned = title.trim().take(ProgressRepository.MAX_CUSTOM_TITLE_LENGTH)
            .ifEmpty { ProgressRepository.DEFAULT_CUSTOM_TITLE }
        return SareeChapter(
            id = id,
            index = 0,
            volume = LoomVolume.FOUNDATIONS,
            tamilName = "சொந்த நெசவு",
            englishName = cleaned,
            subtitle = "Custom Kanchipuram Border",
            bands = emptyList()
        )
    }

    fun formatCustomWeaveColophon(snapshot: WovenSnapshot): String {
        val repeatLabel = if (snapshot.mirrorRepeat) "Mirrored Repeat" else "Classic Repeat"
        return "${snapshot.gridSize}×${snapshot.gridSize} Custom Motif · $repeatLabel"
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

    fun computeFittedTextSize(
        measuredWidth: Float,
        maxWidth: Float,
        baseSize: Float,
        minSize: Float
    ): Float {
        if (measuredWidth <= 0f || maxWidth <= 0f || measuredWidth <= maxWidth) return baseSize
        return (baseSize * (maxWidth / measuredWidth)).coerceAtLeast(minSize)
    }

    fun computeLayout(bandCount: Int = 5, scale: Float = 1f): ShareCardLayout {
        val safeBands = bandCount.coerceAtLeast(1)
        val s = scale.coerceIn(0.25f, 1f)
        val width = (CARD_WIDTH * s).toInt()
        val height = (CARD_HEIGHT * s).toInt()
        val outerInset = 36f * s
        val innerInset = 50f * s
        val clothLeft = 88f * s
        val clothRight = width - 88f * s
        val clothTop = 278f * s
        val clothBottom = 978f * s
        val zariDividerH = 10f * s
        val totalDividers = (safeBands + 1) * zariDividerH
        val bandH = (clothBottom - clothTop - totalDividers) / safeBands
        val fringeH = 54f * s

        return ShareCardLayout(
            width = width,
            height = height,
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
