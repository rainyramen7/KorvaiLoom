package com.korvailoom.app.ui.canvas

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.KorvaiTheme
import com.korvailoom.app.ui.theme.baseColor
import com.korvailoom.app.ui.theme.highlightColor
import com.korvailoom.app.ui.theme.shadowColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sin

object WovenClothRenderer {

    fun DrawScope.drawWovenTile(
        snapshot: WovenSnapshot,
        topLeft: Offset,
        tileSize: Float,
        mirrorX: Boolean,
        shimmerPhase: Float,
        alpha: Float = 1f
    ) {
        val n = snapshot.gridSize
        if (n <= 0 || tileSize <= 0f) return
        val cellSize = tileSize / n

        for (r in 0 until n) {
            val row = snapshot.cells.getOrNull(r) ?: continue
            for (c in 0 until n) {
                val srcC = if (mirrorX) n - 1 - c else c
                val cell = row.getOrNull(srcC) ?: continue
                val cx = topLeft.x + c * cellSize
                val cy = topLeft.y + r * cellSize
                drawWovenCell(
                    cell = cell,
                    topLeft = Offset(cx, cy),
                    cellSize = cellSize,
                    shimmerPhase = shimmerPhase,
                    alpha = alpha
                )
            }
        }
    }

    private fun DrawScope.drawWovenCell(
        cell: WovenCell,
        topLeft: Offset,
        cellSize: Float,
        shimmerPhase: Float,
        alpha: Float
    ) {
        val overlap = 0.6f
        val drawSize = Size(cellSize + overlap, cellSize + overlap)

        if (cell.underWeft != null) {
            // Interlaced crossing cell: horizontal weft underneath, vertical warp woven over top!
            val weft = cell.underWeft
            val warp = cell.primary
            drawRect(
                color = weft.shadowColor().copy(alpha = alpha),
                topLeft = topLeft,
                size = drawSize
            )
            // Horizontal weft band
            val bandPad = cellSize * 0.14f
            val bandThick = cellSize - bandPad * 2f
            drawRect(
                color = weft.baseColor().copy(alpha = alpha),
                topLeft = Offset(topLeft.x, topLeft.y + bandPad),
                size = Size(cellSize + overlap, bandThick)
            )
            // Subtle shadow cast by vertical warp onto horizontal weft
            val shadowPad = 1.dp.toPx()
            drawRect(
                color = Color.Black.copy(alpha = 0.32f * alpha),
                topLeft = Offset(topLeft.x + bandPad - shadowPad, topLeft.y + bandPad),
                size = Size(bandThick + shadowPad * 2f, bandThick)
            )
            // Vertical warp band passing over top
            drawRect(
                color = warp.baseColor().copy(alpha = alpha),
                topLeft = Offset(topLeft.x + bandPad, topLeft.y),
                size = Size(bandThick, cellSize + overlap)
            )
            drawMicroWeaveOverlay(
                topLeft = topLeft,
                cellSize = cellSize,
                isMetallic = warp.isMetallic || weft.isMetallic,
                shimmerPhase = shimmerPhase,
                alpha = alpha
            )
        } else {
            val silk = cell.primary
            drawRect(
                color = silk.baseColor().copy(alpha = alpha),
                topLeft = topLeft,
                size = drawSize
            )
            drawMicroWeaveOverlay(
                topLeft = topLeft,
                cellSize = cellSize,
                isMetallic = silk.isMetallic,
                shimmerPhase = shimmerPhase,
                alpha = alpha
            )
        }
    }

    private fun DrawScope.drawMicroWeaveOverlay(
        topLeft: Offset,
        cellSize: Float,
        isMetallic: Boolean,
        shimmerPhase: Float,
        alpha: Float
    ) {
        // Fine 4x4 alternating plain-weave warp/weft micro-stitches
        val steps = if (cellSize >= 14f) 4 else 2
        val sub = cellSize / steps
        val hiAlpha = (if (isMetallic) 0.30f else 0.13f) * alpha
        val loAlpha = 0.20f * alpha

        for (sy in 0 until steps) {
            for (sx in 0 until steps) {
                val over = (sx + sy) % 2 == 0
                drawRect(
                    color = if (over) {
                        Color(0xFFFFFAE6).copy(alpha = hiAlpha)
                    } else {
                        Color.Black.copy(alpha = loAlpha)
                    },
                    topLeft = Offset(topLeft.x + sx * sub, topLeft.y + sy * sub),
                    size = Size(sub + 0.3f, sub + 0.3f)
                )
            }
        }

        if (isMetallic) {
            val pulse = ((sin(shimmerPhase * 2f * PI + (topLeft.x + topLeft.y) * 0.025) + 1.0) * 0.5).toFloat()
            drawRect(
                color = Color(0xFFFFF8CC).copy(alpha = (0.10f + pulse * 0.22f) * alpha),
                topLeft = topLeft,
                size = Size(cellSize + 0.5f, cellSize + 0.5f)
            )
        }
    }

    fun DrawScope.drawRepeatingBorderBand(
        snapshot: WovenSnapshot,
        bandRect: Rect,
        shimmerPhase: Float,
        highlightCenterTile: Boolean = false,
        drawSelvedgePiping: Boolean = true
    ) {
        val tileSize = bandRect.height
        if (tileSize <= 0f || bandRect.width <= 0f) return

        val centerX = bandRect.left + (bandRect.width - tileSize) / 2f
        val tilesEachSide = ceil((bandRect.width / 2f) / tileSize).toInt() + 1

        if (drawSelvedgePiping) {
            val pipingH = (tileSize * 0.07f).coerceIn(2.5.dp.toPx(), 5.5.dp.toPx())
            val zariBrush = Brush.horizontalGradient(
                colors = listOf(
                    SilkColor.Z.shadowColor(),
                    SilkColor.Z.highlightColor(),
                    SilkColor.Z.baseColor(),
                    SilkColor.Z.highlightColor(),
                    SilkColor.Z.shadowColor()
                ),
                startX = bandRect.left,
                endX = bandRect.right
            )
            drawRect(
                brush = zariBrush,
                topLeft = Offset(bandRect.left, bandRect.top - pipingH),
                size = Size(bandRect.width, pipingH)
            )
            drawRect(
                brush = zariBrush,
                topLeft = Offset(bandRect.left, bandRect.bottom),
                size = Size(bandRect.width, pipingH)
            )
        }

        clipRect(
            left = bandRect.left,
            top = bandRect.top,
            right = bandRect.right,
            bottom = bandRect.bottom
        ) {
            for (offset in -tilesEachSide..tilesEachSide) {
                val tx = centerX + offset * tileSize
                if (tx + tileSize < bandRect.left || tx > bandRect.right) continue
                val mirror = snapshot.mirrorRepeat && (abs(offset) % 2 == 1)
                drawWovenTile(
                    snapshot = snapshot,
                    topLeft = Offset(tx, bandRect.top),
                    tileSize = tileSize,
                    mirrorX = mirror,
                    shimmerPhase = shimmerPhase
                )
            }

            // Gentle living diagonal metallic zari shimmer sweep
            val sweepSpan = bandRect.width + 180f
            val sweepX = bandRect.left - 90f + shimmerPhase * sweepSpan
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x33FFF8D2),
                        Color.Transparent
                    ),
                    start = Offset(sweepX - 55f, bandRect.top),
                    end = Offset(sweepX + 55f, bandRect.bottom)
                ),
                topLeft = Offset(bandRect.left, bandRect.top),
                size = Size(bandRect.width, bandRect.height)
            )
        }

        if (highlightCenterTile) {
            drawRect(
                color = Color(0xCCFFF2B3),
                topLeft = Offset(centerX + 0.75f, bandRect.top + 0.75f),
                size = Size(tileSize - 1.5f, tileSize - 1.5f),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
            )
        }
    }
}

@Composable
fun WovenBorderStrip(
    snapshot: WovenSnapshot,
    modifier: Modifier = Modifier,
    highlightCenterTile: Boolean = false,
    drawSelvedgePiping: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "zariShimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerPhase"
    )

    Canvas(modifier = modifier) {
        val pipingPad = if (drawSelvedgePiping) {
            (size.height * 0.08f).coerceIn(3.dp.toPx(), 6.dp.toPx())
        } else 0f
        val rect = Rect(
            left = 0f,
            top = pipingPad,
            right = size.width,
            bottom = size.height - pipingPad
        )
        with(WovenClothRenderer) {
            drawRepeatingBorderBand(
                snapshot = snapshot,
                bandRect = rect,
                shimmerPhase = shimmerPhase,
                highlightCenterTile = highlightCenterTile,
                drawSelvedgePiping = drawSelvedgePiping
            )
        }
    }
}

@Composable
fun StackedSareePreview(
    bands: List<WovenSnapshot?>,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sareeShimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sareeShimmerPhase"
    )

    Canvas(modifier = modifier) {
        val count = bands.size.coerceAtLeast(1)
        val zariDividerH = if (compact) 2.dp.toPx() else 3.5.dp.toPx()
        val totalDividers = (count + 1) * zariDividerH
        val bandH = ((size.height - totalDividers) / count).coerceAtLeast(8f)

        val zariBrush = Brush.horizontalGradient(
            colors = listOf(
                SilkColor.Z.shadowColor(),
                SilkColor.Z.highlightColor(),
                SilkColor.Z.baseColor(),
                SilkColor.Z.highlightColor(),
                SilkColor.Z.shadowColor()
            )
        )

        var y = 0f
        drawRect(brush = zariBrush, topLeft = Offset(0f, y), size = Size(size.width, zariDividerH))
        y += zariDividerH

        for (i in 0 until count) {
            val snap = bands[i]
            val bandRect = Rect(0f, y, size.width, y + bandH)
            if (snap != null) {
                with(WovenClothRenderer) {
                    drawRepeatingBorderBand(
                        snapshot = snap,
                        bandRect = bandRect,
                        shimmerPhase = (shimmerPhase + i * 0.14f) % 1f,
                        highlightCenterTile = false,
                        drawSelvedgePiping = false
                    )
                }
            } else {
                // Calm unbleached khadi placeholder waiting to be woven
                drawRect(
                    color = KorvaiColors.KhadiPlaceholder,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, bandH)
                )
                val lineColor = Color(0x1F5E4B3C)
                val step = (bandH / 4f).coerceAtLeast(4f)
                var ly = y + step
                while (ly < y + bandH - 1f) {
                    drawLine(lineColor, Offset(0f, ly), Offset(size.width, ly), strokeWidth = 1f)
                    ly += step
                }
            }
            y += bandH
            drawRect(brush = zariBrush, topLeft = Offset(0f, y), size = Size(size.width, zariDividerH))
            y += zariDividerH
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewWovenBorderAndSaree() {
    val gopuram = WovenSnapshot(
        gridSize = 5,
        mirrorRepeat = false,
        cells = listOf(
            listOf(SilkColor.C, SilkColor.C, SilkColor.C, SilkColor.C, SilkColor.C),
            listOf(SilkColor.C, SilkColor.Z, SilkColor.Z, SilkColor.Z, SilkColor.C),
            listOf(SilkColor.C, SilkColor.Z, SilkColor.T, SilkColor.Z, SilkColor.C),
            listOf(SilkColor.P, SilkColor.Z, SilkColor.T, SilkColor.Z, SilkColor.P),
            listOf(SilkColor.P, SilkColor.P, SilkColor.P, SilkColor.P, SilkColor.P)
        ).map { row -> row.map { WovenCell(it) } }
    )
    KorvaiTheme {
        StackedSareePreview(
            bands = listOf(gopuram, gopuram, null, null, null),
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )
    }
}
