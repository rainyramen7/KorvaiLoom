package com.korvailoom.app.ui.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.ceil

object SareeShareCardRenderer {

    private const val COLOR_PARCHMENT = 0xFFF5EFE3.toInt()
    private const val COLOR_INK = 0xFF2B1A12.toInt()
    private const val COLOR_MUTED = 0xFF756153.toInt()
    private const val COLOR_ZARI_ACCENT = 0xFFB8841B.toInt()
    private const val COLOR_ZARI_BRIGHT = 0xFFF0C75E.toInt()
    private const val COLOR_HAIRLINE = 0xFFDFD3BE.toInt()
    private const val COLOR_ROSEWOOD_DARK = 0xFF2B140B.toInt()
    private const val COLOR_ROSEWOOD_LIGHT = 0xFF6B3E26.toInt()

    private val TYPEFACE_SANS = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val TYPEFACE_SANS_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val TYPEFACE_SERIF_BOLD = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val TYPEFACE_SERIF_ITALIC = Typeface.create(Typeface.SERIF, Typeface.ITALIC)

    fun renderBitmap(
        saree: SareeChapter,
        bands: List<WovenSnapshot>,
        weaverName: String,
        scale: Float = 1f,
        headerEyebrow: String? = null,
        customColophon: String? = null
    ): Bitmap {
        val safeScale = scale.coerceIn(0.25f, 1f)
        val layout = SareeShareCardSpec.computeLayout(bands.size.coerceAtLeast(1), scale = 1f)
        val bitmap = Bitmap.createBitmap(
            (layout.width * safeScale).toInt(),
            (layout.height * safeScale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        if (safeScale != 1f) {
            canvas.scale(safeScale, safeScale)
        }
        val cx = layout.width / 2f
        val maxTextWidth = layout.width - layout.innerInset * 2f - 48f

        // 1. Warm khadi-ivory parchment backdrop + fine paper grain
        canvas.drawColor(COLOR_PARCHMENT)
        val grainPaint = Paint().apply { style = Paint.Style.FILL }
        grainPaint.color = 0x0B3C230F
        var gy = 0f
        while (gy < layout.height) {
            canvas.drawRect(0f, gy, layout.width.toFloat(), gy + 1.5f, grainPaint)
            gy += 7f
        }
        grainPaint.color = 0x083C230F
        var gx = 0f
        while (gx < layout.width) {
            canvas.drawRect(gx, 0f, gx + 1.5f, layout.height.toFloat(), grainPaint)
            gx += 10f
        }

        // 2. Editorial double kolam hairline frame + brass corner diamonds
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x66B8841B
            strokeWidth = 2.5f
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = COLOR_HAIRLINE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(
            RectF(layout.outerInset, layout.outerInset, layout.width - layout.outerInset, layout.height - layout.outerInset),
            20f, 20f, outerBorderPaint
        )
        canvas.drawRoundRect(
            RectF(layout.innerInset, layout.innerInset, layout.width - layout.innerInset, layout.height - layout.innerInset),
            12f, 12f, innerBorderPaint
        )
        drawCornerDiamonds(canvas, layout)

        // 3. Header: Volume badge + Tamil title + Serif English title
        val volumePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
            textSize = 24f
            letterSpacing = 0.14f
            typeface = TYPEFACE_SANS
        }
        canvas.drawText(
            headerEyebrow ?: "${saree.volume.englishName.uppercase()} · SAREE ${saree.index + 1} OF 10",
            cx,
            116f,
            volumePaint
        )

        val tamilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_ZARI_ACCENT
            textAlign = Paint.Align.CENTER
            textSize = 42f
            typeface = TYPEFACE_SANS_BOLD
        }
        canvas.drawText(saree.tamilName, cx, 174f, tamilPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textAlign = Paint.Align.CENTER
            textSize = 56f
            typeface = TYPEFACE_SERIF_BOLD
        }
        drawFittedCenteredText(
            canvas = canvas,
            text = saree.englishName,
            cx = cx,
            baselineY = 236f,
            maxWidth = maxTextWidth,
            minTextSize = 32f,
            paint = titlePaint
        )

        // 4. Woven Saree Cloth Frame (rosewood top loom rod + 5 exact woven bands + zari dividers)
        val rodRect = RectF(layout.clothLeft - 14f, layout.clothTop - 16f, layout.clothRight + 14f, layout.clothTop)
        val rodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rodRect.left, rodRect.top, rodRect.left, rodRect.bottom,
                intArrayOf(COLOR_ROSEWOOD_DARK, COLOR_ROSEWOOD_LIGHT, COLOR_ROSEWOOD_DARK),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rodRect, 8f, 8f, rodPaint)

        // Soft cloth shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x262B140B
            style = Paint.Style.FILL
        }
        canvas.drawRect(
            layout.clothLeft + 6f,
            layout.clothTop + 6f,
            layout.clothRight + 6f,
            layout.clothBottom + 6f,
            shadowPaint
        )

        val zariPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                layout.clothLeft, 0f, layout.clothRight, 0f,
                intArrayOf(
                    SilkColor.Z.shadowHex.toInt(),
                    SilkColor.Z.highlightHex.toInt(),
                    SilkColor.Z.baseHex.toInt(),
                    SilkColor.Z.highlightHex.toInt(),
                    SilkColor.Z.shadowHex.toInt()
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }

        val cellPaint = Paint().apply { style = Paint.Style.FILL }
        var y = layout.clothTop
        canvas.drawRect(layout.clothLeft, y, layout.clothRight, y + layout.zariDividerHeight, zariPaint)
        y += layout.zariDividerHeight

        for (snapshot in bands) {
            drawWovenBand(
                canvas = canvas,
                snapshot = snapshot,
                left = layout.clothLeft,
                top = y,
                right = layout.clothRight,
                bottom = y + layout.bandHeight,
                paint = cellPaint
            )
            y += layout.bandHeight
            canvas.drawRect(layout.clothLeft, y, layout.clothRight, y + layout.zariDividerHeight, zariPaint)
            y += layout.zariDividerHeight
        }

        // Subtle diagonal metallic sheen across the full cloth
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                layout.clothLeft, layout.clothTop,
                layout.clothRight, layout.clothBottom,
                intArrayOf(0x00FFF8D2, 0x26FFF8D2, 0x00FFF8D2, 0x1EFFF8D2, 0x00FFF8D2),
                floatArrayOf(0f, 0.28f, 0.52f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(layout.clothLeft, layout.clothTop, layout.clothRight, layout.clothBottom, sheenPaint)

        // 5. Woven Silk Pallu Tassel Fringe hanging cleanly beneath the bottom Zari selvedge
        drawPalluFringe(canvas, layout, bands.lastOrNull())

        // 6. Five-Motif Tamil Colophon (fitted safely inside inner kolam frame)
        val colophonY = layout.clothBottom + layout.fringeHeight + 54f
        val colophonPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textAlign = Paint.Align.CENTER
            textSize = 26f
            typeface = TYPEFACE_SANS
        }
        drawFittedCenteredText(
            canvas = canvas,
            text = customColophon ?: SareeShareCardSpec.formatMotifColophon(saree),
            cx = cx,
            baselineY = colophonY,
            maxWidth = maxTextWidth,
            minTextSize = 17f,
            paint = colophonPaint
        )

        // 7. Ornamental Gold Divider Flourish
        val flourishY = colophonY + 46f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x80B8841B.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(cx - 210f, flourishY, cx - 26f, flourishY, linePaint)
        canvas.drawLine(cx + 26f, flourishY, cx + 210f, flourishY, linePaint)
        drawSmallDiamond(canvas, cx, flourishY, 10f, COLOR_ZARI_ACCENT)

        // 8. Weaver's Signature Line (fitted & ellipsized safely for long names/Tamil/emojis)
        val signatureY = flourishY + 66f
        val signaturePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textAlign = Paint.Align.CENTER
            textSize = 38f
            typeface = TYPEFACE_SERIF_ITALIC
        }
        drawFittedCenteredText(
            canvas = canvas,
            text = SareeShareCardSpec.formatSignatureLine(weaverName),
            cx = cx,
            baselineY = signatureY,
            maxWidth = maxTextWidth,
            minTextSize = 22f,
            paint = signaturePaint
        )

        // 9. Quiet Studio Colophon Mark
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_ZARI_ACCENT
            textAlign = Paint.Align.CENTER
            textSize = 21f
            letterSpacing = 0.22f
            typeface = TYPEFACE_SANS_BOLD
        }
        canvas.drawText("KORVAI LOOM · KANCHIPURAM SILK", cx, layout.height - 86f, footerPaint)

        return bitmap
    }

    private fun drawCornerDiamonds(canvas: Canvas, layout: ShareCardLayout) {
        val offset = layout.outerInset + 22f
        val pts = listOf(
            offset to offset,
            (layout.width - offset) to offset,
            offset to (layout.height - offset),
            (layout.width - offset) to (layout.height - offset)
        )
        for ((x, y) in pts) {
            drawSmallDiamond(canvas, x, y, 8f, COLOR_ZARI_ACCENT)
        }
    }

    private fun drawSmallDiamond(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        canvas.drawPath(path, paint)
    }

    private fun drawWovenBand(
        canvas: Canvas,
        snapshot: WovenSnapshot,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        paint: Paint
    ) {
        val bandW = right - left
        val tileSize = bottom - top
        if (tileSize <= 0f || bandW <= 0f) return

        // Pre-render the band's single tile once into a small offscreen bitmap and stamp across the band
        val tilePx = ceil(tileSize).toInt().coerceAtLeast(1)
        val tileBitmap = Bitmap.createBitmap(tilePx, tilePx, Bitmap.Config.ARGB_8888)
        val tileCanvas = Canvas(tileBitmap)
        drawWovenTile(tileCanvas, snapshot, 0f, 0f, tilePx.toFloat(), mirrorX = false, paint = paint)

        val dstRect = RectF()
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.save()
        canvas.clipRect(left, top, right, bottom)
        try {
            val centerX = left + (bandW - tileSize) / 2f
            val tilesEachSide = ceil((bandW / 2f) / tileSize).toInt() + 1

            for (offset in -tilesEachSide..tilesEachSide) {
                val tx = centerX + offset * tileSize
                if (tx + tileSize < left || tx > right) continue
                val mirror = snapshot.mirrorRepeat && (abs(offset) % 2 == 1)
                if (mirror) {
                    canvas.save()
                    canvas.scale(-1f, 1f, tx + tileSize * 0.5f, top)
                    dstRect.set(tx, top, tx + tileSize, bottom)
                    canvas.drawBitmap(tileBitmap, null, dstRect, bitmapPaint)
                    canvas.restore()
                } else {
                    dstRect.set(tx, top, tx + tileSize, bottom)
                    canvas.drawBitmap(tileBitmap, null, dstRect, bitmapPaint)
                }
            }
        } finally {
            canvas.restore()
            tileBitmap.recycle()
        }
    }

    private fun drawWovenTile(
        canvas: Canvas,
        snapshot: WovenSnapshot,
        left: Float,
        top: Float,
        tileSize: Float,
        mirrorX: Boolean,
        paint: Paint
    ) {
        val n = snapshot.gridSize
        val cellSize = tileSize / n
        for (r in 0 until n) {
            val row = snapshot.cells.getOrNull(r) ?: continue
            for (c in 0 until n) {
                val srcC = if (mirrorX) n - 1 - c else c
                val cell = row.getOrNull(srcC) ?: continue
                drawWovenCell(canvas, cell, left + c * cellSize, top + r * cellSize, cellSize, paint)
            }
        }
    }

    private fun drawWovenCell(
        canvas: Canvas,
        cell: WovenCell,
        x: Float,
        y: Float,
        cellSize: Float,
        paint: Paint
    ) {
        val overlap = 0.8f
        val under = cell.underWeft
        if (under != null) {
            paint.color = under.shadowHex.toInt()
            canvas.drawRect(x, y, x + cellSize + overlap, y + cellSize + overlap, paint)

            val pad = cellSize * 0.14f
            val thick = cellSize - pad * 2f
            paint.color = under.baseHex.toInt()
            canvas.drawRect(x, y + pad, x + cellSize + overlap, y + pad + thick, paint)

            paint.color = 0x52000000
            canvas.drawRect(x + pad - 2f, y + pad, x + pad + thick + 2f, y + pad + thick, paint)

            paint.color = cell.primary.baseHex.toInt()
            canvas.drawRect(x + pad, y, x + pad + thick, y + cellSize + overlap, paint)
        } else {
            paint.color = cell.primary.baseHex.toInt()
            canvas.drawRect(x, y, x + cellSize + overlap, y + cellSize + overlap, paint)
        }

        // Plain-weave 4x4 micro-stitch texture
        val steps = 4
        val sub = cellSize / steps
        val isMetallic = cell.primary.isMetallic || (under?.isMetallic == true)
        val overColor = if (isMetallic) 0x56FFFAE6 else 0x22FFFAE6
        val underColor = 0x33000000

        for (sy in 0 until steps) {
            for (sx in 0 until steps) {
                paint.color = if ((sx + sy) % 2 == 0) overColor else underColor
                val rx = x + sx * sub
                val ry = y + sy * sub
                canvas.drawRect(rx, ry, rx + sub + 0.4f, ry + sub + 0.4f, paint)
            }
        }
    }

    private fun drawPalluFringe(canvas: Canvas, layout: ShareCardLayout, lastBand: WovenSnapshot?) {
        val fringeTop = layout.clothBottom
        val fringeBottom = layout.clothBottom + layout.fringeHeight
        val primarySilk = lastBand?.cells?.lastOrNull()?.lastOrNull()?.primary?.baseHex?.toInt()
            ?: SilkColor.C.baseHex.toInt()
        val accentSilk = lastBand?.cells?.lastOrNull()?.firstOrNull()?.primary?.baseHex?.toInt()
            ?: SilkColor.P.baseHex.toInt()

        val strandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
        }
        val knotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = COLOR_ZARI_BRIGHT
        }

        val count = 42
        val spacing = layout.clothWidth / (count - 1)
        for (i in 0 until count) {
            val sx = layout.clothLeft + i * spacing
            val len = if (i % 2 == 0) layout.fringeHeight else layout.fringeHeight * 0.84f
            strandPaint.color = when (i % 4) {
                0 -> COLOR_ZARI_ACCENT
                2 -> accentSilk
                else -> primarySilk
            }
            canvas.drawLine(sx, fringeTop + 2f, sx, fringeTop + len, strandPaint)
            if (i % 2 == 0) {
                canvas.drawCircle(sx, fringeTop + 7f, 3.2f, knotPaint)
            }
        }
        // Subtle fade line at bottom tips
        val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 184, 132, 27)
            strokeWidth = 1.5f
        }
        canvas.drawLine(layout.clothLeft, fringeBottom + 2f, layout.clothRight, fringeBottom + 2f, tipPaint)
    }

    private fun drawFittedCenteredText(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        maxWidth: Float,
        minTextSize: Float,
        paint: TextPaint
    ) {
        val baseSize = paint.textSize
        val measured = paint.measureText(text)
        val fittedSize = SareeShareCardSpec.computeFittedTextSize(
            measuredWidth = measured,
            maxWidth = maxWidth,
            baseSize = baseSize,
            minSize = minTextSize
        )
        paint.textSize = fittedSize
        val safeText = if (paint.measureText(text) > maxWidth) {
            TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        } else {
            text
        }
        canvas.drawText(safeText, cx, baselineY, paint)
    }

    private fun findActivity(context: Context): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    suspend fun exportAndShare(
        context: Context,
        saree: SareeChapter,
        bands: List<WovenSnapshot>,
        weaverName: String,
        headerEyebrow: String? = null,
        customColophon: String? = null
    ) {
        val bitmap = withContext(Dispatchers.Default) {
            renderBitmap(
                saree = saree,
                bands = bands,
                weaverName = weaverName,
                scale = 1f,
                headerEyebrow = headerEyebrow,
                customColophon = customColophon
            )
        }
        val imageFile = try {
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "shared_sarees").apply { mkdirs() }
                val outFile = File(dir, SareeShareCardSpec.safeShareFileName(saree.id))
                val ok = FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                if (!ok) throw IOException("Failed to encode heirloom saree PNG")
                outFile
            }
        } finally {
            bitmap.recycle()
        }

        withContext(Dispatchers.Main) {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, imageFile)
            val signature = SareeShareCardSpec.formatSignatureLine(weaverName)
            val shareText = "${saree.tamilName} · ${saree.englishName} — $signature"

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                putExtra(Intent.EXTRA_SUBJECT, "${saree.englishName} — Korvai Loom")
                clipData = ClipData.newUri(context.contentResolver, saree.englishName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share ${saree.englishName}").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (findActivity(context) == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        }
    }
}
