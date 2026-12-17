package com.korvailoom.app.ui.canvas

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.sensor.TiltLightSensorState
import com.korvailoom.app.ui.sensor.TiltShimmerMath
import com.korvailoom.app.ui.sensor.rememberTiltLightSensorState
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.KorvaiTheme
import com.korvailoom.app.ui.theme.baseColor
import com.korvailoom.app.ui.theme.highlightColor
import com.korvailoom.app.ui.theme.shadowColor
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

internal enum class TileDetailBucket {
    COMPACT,
    STANDARD,
    LARGE
}

internal data class TileDetailSpec(
    val bucket: TileDetailBucket,
    val steps: Int,
    val cellPx: Int,
    val bitmapPx: Int
)

internal object WovenTileCache {

    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024
    private const val MAX_ENTRIES = 64
    private val WEAVE_HIGHLIGHT_COLOR = Color(0xFFFFFAE6)
    private val WEAVE_SHADOW_COLOR = Color.Black.copy(alpha = 0.20f)
    private val CROSSING_CAST_SHADOW = Color.Black.copy(alpha = 0.32f)

    private data class TileCacheKey(
        val snapshot: WovenSnapshot,
        val mirrorX: Boolean,
        val bucket: TileDetailBucket
    )

    internal class CachedWovenTile(
        val bitmap: ImageBitmap,
        val byteCount: Int,
        val metallicRows: IntArray,
        val metallicCols: IntArray
    )

    private val lock = Any()
    private val cache = LinkedHashMap<TileCacheKey, CachedWovenTile>(32, 0.75f, true)
    private var totalBytes = 0

    internal fun selectTileDetail(gridSize: Int, tileSizePx: Float): TileDetailSpec {
        val safeGrid = gridSize.coerceAtLeast(1)
        val drawnCellSize = tileSizePx / safeGrid
        return when {
            drawnCellSize < 14f -> TileDetailSpec(
                bucket = TileDetailBucket.COMPACT,
                steps = 2,
                cellPx = 16,
                bitmapPx = safeGrid * 16
            )
            tileSizePx <= 280f -> TileDetailSpec(
                bucket = TileDetailBucket.STANDARD,
                steps = 4,
                cellPx = 40,
                bitmapPx = safeGrid * 40
            )
            else -> TileDetailSpec(
                bucket = TileDetailBucket.LARGE,
                steps = 4,
                cellPx = 80,
                bitmapPx = safeGrid * 80
            )
        }
    }

    fun getOrCreate(
        snapshot: WovenSnapshot,
        mirrorX: Boolean,
        tileSizePx: Float,
        density: Density
    ): CachedWovenTile {
        val spec = selectTileDetail(snapshot.gridSize, tileSizePx)
        val key = TileCacheKey(snapshot = snapshot, mirrorX = mirrorX, bucket = spec.bucket)
        synchronized(lock) {
            cache[key]?.let { return it }
        }

        val rendered = renderOffscreenTile(
            snapshot = snapshot,
            mirrorX = mirrorX,
            spec = spec,
            density = density
        )

        synchronized(lock) {
            cache[key]?.let { return it }
            cache[key] = rendered
            totalBytes += rendered.byteCount
            evictIfNeeded()
        }
        return rendered
    }

    private fun evictIfNeeded() {
        val iterator = cache.entries.iterator()
        while ((totalBytes > MAX_CACHE_BYTES || cache.size > MAX_ENTRIES) && iterator.hasNext()) {
            val eldest = iterator.next()
            totalBytes -= eldest.value.byteCount
            iterator.remove()
        }
    }

    private fun renderOffscreenTile(
        snapshot: WovenSnapshot,
        mirrorX: Boolean,
        spec: TileDetailSpec,
        density: Density
    ): CachedWovenTile {
        val n = snapshot.gridSize
        val bitmap = ImageBitmap(width = spec.bitmapPx, height = spec.bitmapPx)
        val canvas = Canvas(bitmap)
        val drawScope = CanvasDrawScope()
        val tileSize = Size(spec.bitmapPx.toFloat(), spec.bitmapPx.toFloat())
        val cellPx = spec.cellPx.toFloat()
        val steps = spec.steps
        val sub = cellPx / steps
        val subSize = Size(sub + 0.3f, sub + 0.3f)
        val cellDrawSize = Size(cellPx + 0.6f, cellPx + 0.6f)
        val bandPad = cellPx * 0.14f
        val bandThick = cellPx - bandPad * 2f
        val shadowPad = (cellPx * 0.045f).coerceIn(1f, 3.5f)
        val hiMetallic = WEAVE_HIGHLIGHT_COLOR.copy(alpha = 0.30f)
        val hiNormal = WEAVE_HIGHLIGHT_COLOR.copy(alpha = 0.13f)

        val metallicRowList = IntArray(n * n)
        val metallicColList = IntArray(n * n)
        var metallicCount = 0

        drawScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = tileSize
        ) {
            for (r in 0 until n) {
                val row = snapshot.cells.getOrNull(r) ?: continue
                val cy = r * cellPx
                for (c in 0 until n) {
                    val srcC = if (mirrorX) n - 1 - c else c
                    val cell = row.getOrNull(srcC) ?: continue
                    val cx = c * cellPx
                    val cellTopLeft = Offset(cx, cy)

                    val isMetallic: Boolean
                    val underWeft = cell.underWeft
                    if (underWeft != null) {
                        val warp = cell.primary
                        isMetallic = warp.isMetallic || underWeft.isMetallic
                        drawRect(
                            color = underWeft.shadowColor(),
                            topLeft = cellTopLeft,
                            size = cellDrawSize
                        )
                        drawRect(
                            color = underWeft.baseColor(),
                            topLeft = Offset(cx, cy + bandPad),
                            size = Size(cellPx + 0.6f, bandThick)
                        )
                        drawRect(
                            color = CROSSING_CAST_SHADOW,
                            topLeft = Offset(cx + bandPad - shadowPad, cy + bandPad),
                            size = Size(bandThick + shadowPad * 2f, bandThick)
                        )
                        drawRect(
                            color = warp.baseColor(),
                            topLeft = Offset(cx + bandPad, cy),
                            size = Size(bandThick, cellPx + 0.6f)
                        )
                    } else {
                        val silk = cell.primary
                        isMetallic = silk.isMetallic
                        drawRect(
                            color = silk.baseColor(),
                            topLeft = cellTopLeft,
                            size = cellDrawSize
                        )
                    }

                    if (isMetallic) {
                        metallicRowList[metallicCount] = r
                        metallicColList[metallicCount] = c
                        metallicCount++
                    }

                    val hiColor = if (isMetallic) hiMetallic else hiNormal
                    for (sy in 0 until steps) {
                        val subY = cy + sy * sub
                        for (sx in 0 until steps) {
                            val over = ((sx + sy) and 1) == 0
                            drawRect(
                                color = if (over) hiColor else WEAVE_SHADOW_COLOR,
                                topLeft = Offset(cx + sx * sub, subY),
                                size = subSize
                            )
                        }
                    }
                }
            }
        }

        val byteCount = spec.bitmapPx * spec.bitmapPx * 4
        return CachedWovenTile(
            bitmap = bitmap,
            byteCount = byteCount,
            metallicRows = metallicRowList.copyOf(metallicCount),
            metallicCols = metallicColList.copyOf(metallicCount)
        )
    }
}

object WovenClothRenderer {

    internal val ZARI_PIPING_COLORS = listOf(
        SilkColor.Z.shadowColor(),
        SilkColor.Z.highlightColor(),
        SilkColor.Z.baseColor(),
        SilkColor.Z.highlightColor(),
        SilkColor.Z.shadowColor()
    )

    // Broad warm silk lustre band + crisp champagne-gold metallic specular blade
    internal val SILK_LUSTRE_COLORS = listOf(
        Color.Transparent,
        Color(0x36FFF6CC),
        Color.Transparent
    )

    internal val ZARI_CORE_SHEEN_COLORS = listOf(
        Color.Transparent,
        Color(0x58FFFCE3),
        Color.Transparent
    )

    internal val ZARI_PIPING_GLINT_COLORS = listOf(
        Color.Transparent,
        Color(0xD6FFFCE3),
        Color.Transparent
    )

    private val METALLIC_GLINT_COLOR = Color(0xFFFFFCE0)
    private val CENTER_TILE_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    private val CENTER_TILE_BORDER_COLOR = Color(0xCCFFF2B3)

    fun DrawScope.drawWovenTile(
        snapshot: WovenSnapshot,
        topLeft: Offset,
        tileSize: Float,
        mirrorX: Boolean,
        shimmerPhase: Float,
        alpha: Float = 1f,
        beamCenterX: Float = topLeft.x + shimmerPhase * tileSize,
        beamRadiusPx: Float = tileSize * 0.7f
    ) {
        val n = snapshot.gridSize
        if (n <= 0 || tileSize <= 0f || alpha <= 0f) return

        val cached = WovenTileCache.getOrCreate(
            snapshot = snapshot,
            mirrorX = mirrorX,
            tileSizePx = tileSize,
            density = this
        )

        val dstLeft = floor(topLeft.x).toInt()
        val dstTop = floor(topLeft.y).toInt()
        val dstRight = ceil(topLeft.x + tileSize).toInt()
        val dstBottom = ceil(topLeft.y + tileSize).toInt()

        drawImage(
            image = cached.bitmap,
            dstOffset = IntOffset(dstLeft, dstTop),
            dstSize = IntSize(
                width = (dstRight - dstLeft).coerceAtLeast(1),
                height = (dstBottom - dstTop).coerceAtLeast(1)
            ),
            alpha = alpha,
            filterQuality = FilterQuality.Medium
        )

        // Spatially-locked metallic Zari specular ignition: gold threads light up as the tilt beam crosses them
        val rows = cached.metallicRows
        if (rows.isNotEmpty()) {
            val cols = cached.metallicCols
            val cellSize = tileSize / n
            val halfCell = cellSize * 0.5f
            val metallicSize = Size(cellSize + 0.5f, cellSize + 0.5f)
            for (i in rows.indices) {
                val cx = topLeft.x + cols[i] * cellSize
                val cy = topLeft.y + rows[i] * cellSize
                // Slight diagonal slant per row so light sweeps naturally across the woven motif
                val slantedCellX = cx + halfCell + (rows[i] - n * 0.5f) * cellSize * 0.22f
                val glint = TiltShimmerMath.metallicCellGlint(slantedCellX, beamCenterX, beamRadiusPx)
                val glintAlpha = (0.05f + glint * 0.62f) * alpha
                drawRect(
                    color = METALLIC_GLINT_COLOR.copy(alpha = glintAlpha),
                    topLeft = Offset(cx, cy),
                    size = metallicSize
                )
            }
        }
    }

    fun DrawScope.drawMetallicSheenOverlay(
        bandRect: Rect,
        lightPosition: Float,
        alpha: Float = 1f
    ) {
        if (bandRect.width <= 0f || bandRect.height <= 0f || alpha <= 0f) return
        val beamX = bandRect.left + lightPosition * bandRect.width
        val slant = (bandRect.height * 0.38f).coerceIn(14f, 52f)

        // Layer 1: Broad warm silk satin lustre
        val broadHalfW = (bandRect.width * 0.28f).coerceAtLeast(48f)
        drawRect(
            brush = Brush.linearGradient(
                colors = SILK_LUSTRE_COLORS,
                start = Offset(beamX - broadHalfW - slant * 0.5f, bandRect.top),
                end = Offset(beamX + broadHalfW + slant * 0.5f, bandRect.bottom)
            ),
            topLeft = Offset(bandRect.left, bandRect.top),
            size = Size(bandRect.width, bandRect.height),
            alpha = alpha
        )

        // Layer 2: Crisp champagne-gold metallic specular blade
        val coreHalfW = (bandRect.width * 0.11f).coerceAtLeast(22f)
        drawRect(
            brush = Brush.linearGradient(
                colors = ZARI_CORE_SHEEN_COLORS,
                start = Offset(beamX - coreHalfW - slant, bandRect.top),
                end = Offset(beamX + coreHalfW + slant, bandRect.bottom)
            ),
            topLeft = Offset(bandRect.left, bandRect.top),
            size = Size(bandRect.width, bandRect.height),
            alpha = alpha
        )
    }

    fun DrawScope.drawZariPipingGlint(
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        lightPosition: Float,
        alpha: Float = 1f
    ) {
        if (width <= 0f || height <= 0f || alpha <= 0f) return
        val beamX = left + lightPosition * width
        val halfW = (width * 0.15f).coerceAtLeast(26f)
        drawRect(
            brush = Brush.horizontalGradient(
                colors = ZARI_PIPING_GLINT_COLORS,
                startX = beamX - halfW,
                endX = beamX + halfW
            ),
            topLeft = Offset(left, top),
            size = Size(width, height),
            alpha = alpha
        )
    }

    fun DrawScope.drawRepeatingBorderBand(
        snapshot: WovenSnapshot,
        bandRect: Rect,
        shimmerPhase: Float,
        highlightCenterTile: Boolean = false,
        drawSelvedgePiping: Boolean = true,
        cachedZariBrush: Brush? = null,
        cachedHighlightStroke: Stroke? = null
    ) {
        val tileSize = bandRect.height
        if (tileSize <= 0f || bandRect.width <= 0f) return

        val centerX = bandRect.left + (bandRect.width - tileSize) / 2f
        val tilesEachSide = ceil((bandRect.width / 2f) / tileSize).toInt() + 1
        val beamX = bandRect.left + shimmerPhase * bandRect.width
        val beamRadius = (bandRect.width * 0.22f).coerceAtLeast(tileSize * 0.55f)

        if (drawSelvedgePiping) {
            val pipingH = (tileSize * 0.07f).coerceIn(2.5.dp.toPx(), 5.5.dp.toPx())
            val zariBrush = cachedZariBrush ?: Brush.horizontalGradient(
                colors = ZARI_PIPING_COLORS,
                startX = bandRect.left,
                endX = bandRect.right
            )
            drawRect(
                brush = zariBrush,
                topLeft = Offset(bandRect.left, bandRect.top - pipingH),
                size = Size(bandRect.width, pipingH)
            )
            drawZariPipingGlint(bandRect.left, bandRect.top - pipingH, bandRect.width, pipingH, shimmerPhase)
            drawRect(
                brush = zariBrush,
                topLeft = Offset(bandRect.left, bandRect.bottom),
                size = Size(bandRect.width, pipingH)
            )
            drawZariPipingGlint(bandRect.left, bandRect.bottom, bandRect.width, pipingH, shimmerPhase)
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
                    shimmerPhase = shimmerPhase,
                    beamCenterX = beamX,
                    beamRadiusPx = beamRadius
                )
            }

            // Dual-layer tilt-reactive diagonal metallic zari sheen
            drawMetallicSheenOverlay(
                bandRect = bandRect,
                lightPosition = shimmerPhase
            )
        }

        if (highlightCenterTile) {
            val stroke = cachedHighlightStroke ?: Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = CENTER_TILE_DASH_EFFECT
            )
            drawRect(
                color = CENTER_TILE_BORDER_COLOR,
                topLeft = Offset(centerX + 0.75f, bandRect.top + 0.75f),
                size = Size(tileSize - 1.5f, tileSize - 1.5f),
                style = stroke
            )
        }
    }

    internal fun createCenterHighlightStroke(strokeWidthPx: Float): Stroke = Stroke(
        width = strokeWidthPx,
        pathEffect = CENTER_TILE_DASH_EFFECT
    )
}

private class TiltLightPhaseState(
    private val breathOrFallback: State<Float>,
    private val sensor: TiltLightSensorState
) : State<Float> {
    override val value: Float
        get() = if (sensor.hasHardwareSensor.value) {
            TiltShimmerMath.combineWithBreath(
                lightPos = sensor.lightPosition.value,
                breathPhase = breathOrFallback.value
            )
        } else {
            breathOrFallback.value
        }
}

@Composable
fun rememberShimmerPhaseState(
    enabled: Boolean = true,
    durationMillis: Int = 4800,
    label: String = "zariShimmer",
    tiltReactive: Boolean = true
): State<Float> {
    if (!enabled) {
        return remember { mutableFloatStateOf(0.5f) }
    }
    val infiniteTransition = rememberInfiniteTransition(label = label)
    val ambientState = infiniteTransition.animateFloat(
        initialValue = if (tiltReactive) 0.08f else 0f,
        targetValue = if (tiltReactive) 0.92f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = if (tiltReactive) RepeatMode.Reverse else RepeatMode.Restart
        ),
        label = "${label}Phase"
    )
    if (!tiltReactive) return ambientState
    val tiltSensor = rememberTiltLightSensorState(enabled = true)
    return remember(ambientState, tiltSensor) { TiltLightPhaseState(ambientState, tiltSensor) }
}

@Composable
fun WovenBorderStrip(
    snapshot: WovenSnapshot,
    modifier: Modifier = Modifier,
    highlightCenterTile: Boolean = false,
    drawSelvedgePiping: Boolean = true,
    shimmerPhaseProvider: (() -> Float)? = null
) {
    val ownedPhaseState = if (shimmerPhaseProvider == null) {
        rememberShimmerPhaseState(enabled = true, durationMillis = 4800, label = "zariShimmer")
    } else {
        null
    }
    val phaseProvider = remember(shimmerPhaseProvider, ownedPhaseState) {
        shimmerPhaseProvider ?: { ownedPhaseState!!.value }
    }

    Spacer(
        modifier = modifier.drawWithCache {
            val pipingPad = if (drawSelvedgePiping) {
                (size.height * 0.08f).coerceIn(3.dp.toPx(), 6.dp.toPx())
            } else {
                0f
            }
            val rect = Rect(
                left = 0f,
                top = pipingPad,
                right = size.width,
                bottom = size.height - pipingPad
            )
            val zariBrush = if (drawSelvedgePiping && size.width > 0f) {
                Brush.horizontalGradient(
                    colors = WovenClothRenderer.ZARI_PIPING_COLORS,
                    startX = rect.left,
                    endX = rect.right
                )
            } else {
                null
            }
            val highlightStroke = if (highlightCenterTile) {
                WovenClothRenderer.createCenterHighlightStroke(1.5.dp.toPx())
            } else {
                null
            }

            onDrawBehind {
                val shimmerPhase = phaseProvider()
                with(WovenClothRenderer) {
                    drawRepeatingBorderBand(
                        snapshot = snapshot,
                        bandRect = rect,
                        shimmerPhase = shimmerPhase,
                        highlightCenterTile = highlightCenterTile,
                        drawSelvedgePiping = drawSelvedgePiping,
                        cachedZariBrush = zariBrush,
                        cachedHighlightStroke = highlightStroke
                    )
                }
            }
        }
    )
}

private val KHADI_LINE_COLOR = Color(0x1F5E4B3C)

@Composable
fun StackedSareePreview(
    bands: List<WovenSnapshot?>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    shimmerPhaseProvider: (() -> Float)? = null
) {
    val hasAnyWoven = remember(bands) { bands.any { it != null } }
    val ownedPhaseState = if (shimmerPhaseProvider == null) {
        rememberShimmerPhaseState(enabled = hasAnyWoven, durationMillis = 5600, label = "sareeShimmer")
    } else {
        null
    }
    val phaseProvider = remember(shimmerPhaseProvider, ownedPhaseState) {
        shimmerPhaseProvider ?: { ownedPhaseState!!.value }
    }

    Spacer(
        modifier = modifier.drawWithCache {
            val count = bands.size.coerceAtLeast(1)
            val zariDividerH = if (compact) 2.dp.toPx() else 3.5.dp.toPx()
            val totalDividers = (count + 1) * zariDividerH
            val bandH = ((size.height - totalDividers) / count).coerceAtLeast(8f)
            val zariBrush = Brush.horizontalGradient(
                colors = WovenClothRenderer.ZARI_PIPING_COLORS,
                startX = 0f,
                endX = size.width
            )
            val bandRects = Array(count) { idx ->
                val top = zariDividerH + idx * (bandH + zariDividerH)
                Rect(0f, top, size.width, top + bandH)
            }
            val dividerSize = Size(size.width, zariDividerH)
            val bandSize = Size(size.width, bandH)

            onDrawBehind {
                // Avoid reading shimmer state at all when no bands are woven yet
                val shimmerPhase = if (hasAnyWoven) phaseProvider() else 0.5f

                var y = 0f
                drawRect(brush = zariBrush, topLeft = Offset(0f, y), size = dividerSize)
                if (hasAnyWoven) {
                    with(WovenClothRenderer) {
                        drawZariPipingGlint(0f, y, size.width, zariDividerH, shimmerPhase)
                    }
                }
                y += zariDividerH

                for (i in 0 until count) {
                    val snap = bands.getOrNull(i)
                    // Coherent diagonal light sheet across all 5 saree bands (clamped, never modulo-wrapped)
                    val bandLight = (shimmerPhase + (i - (count - 1) * 0.5f) * 0.045f).coerceIn(0f, 1f)
                    if (snap != null) {
                        with(WovenClothRenderer) {
                            drawRepeatingBorderBand(
                                snapshot = snap,
                                bandRect = bandRects[i],
                                shimmerPhase = bandLight,
                                highlightCenterTile = false,
                                drawSelvedgePiping = false
                            )
                        }
                    } else {
                        // Calm unbleached khadi placeholder waiting to be woven
                        drawRect(
                            color = KorvaiColors.KhadiPlaceholder,
                            topLeft = Offset(0f, y),
                            size = bandSize
                        )
                        val step = (bandH / 4f).coerceAtLeast(4f)
                        var ly = y + step
                        while (ly < y + bandH - 1f) {
                            drawLine(KHADI_LINE_COLOR, Offset(0f, ly), Offset(size.width, ly), strokeWidth = 1f)
                            ly += step
                        }
                    }
                    y += bandH
                    drawRect(brush = zariBrush, topLeft = Offset(0f, y), size = dividerSize)
                    if (hasAnyWoven) {
                        with(WovenClothRenderer) {
                            drawZariPipingGlint(0f, y, size.width, zariDividerH, bandLight)
                        }
                    }
                    y += zariDividerH
                }
            }
        }
    )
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
