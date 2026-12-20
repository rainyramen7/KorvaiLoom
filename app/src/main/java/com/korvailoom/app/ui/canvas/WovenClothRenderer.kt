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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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

    internal fun selectTileDetail(
        gridSize: Int,
        tileSizePx: Float,
        bucketOverride: TileDetailBucket? = null
    ): TileDetailSpec {
        val safeGrid = gridSize.coerceAtLeast(1)
        val bucket = bucketOverride ?: when {
            tileSizePx / safeGrid < 14f -> TileDetailBucket.COMPACT
            tileSizePx <= 280f -> TileDetailBucket.STANDARD
            else -> TileDetailBucket.LARGE
        }
        return when (bucket) {
            TileDetailBucket.COMPACT -> TileDetailSpec(
                bucket = TileDetailBucket.COMPACT,
                steps = 2,
                cellPx = 16,
                bitmapPx = safeGrid * 16
            )
            TileDetailBucket.STANDARD -> TileDetailSpec(
                bucket = TileDetailBucket.STANDARD,
                steps = 4,
                cellPx = 40,
                bitmapPx = safeGrid * 40
            )
            TileDetailBucket.LARGE -> TileDetailSpec(
                bucket = TileDetailBucket.LARGE,
                steps = 4,
                cellPx = 80,
                bitmapPx = safeGrid * 80
            )
        }
    }

    fun getOrCreate(
        snapshot: WovenSnapshot,
        tileSizePx: Float,
        density: Density,
        bucketOverride: TileDetailBucket? = null
    ): CachedWovenTile {
        val spec = selectTileDetail(snapshot.gridSize, tileSizePx, bucketOverride)
        val key = TileCacheKey(snapshot = snapshot, bucket = spec.bucket)
        synchronized(lock) {
            cache[key]?.let { return it }
        }

        val rendered = renderOffscreenTile(
            snapshot = snapshot,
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
        val hiMetallic = WEAVE_HIGHLIGHT_COLOR.copy(alpha = 0.34f)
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
                    val cell = row.getOrNull(c) ?: continue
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
    private val DIRECT_WEAVE_HI_METALLIC = Color(0x55FFFAE6)
    private val DIRECT_WEAVE_HI_NORMAL = Color(0x22FFFAE6)
    private val DIRECT_WEAVE_SHADOW = Color(0x33000000)
    private val CENTER_TILE_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    private val CENTER_TILE_BORDER_COLOR = Color(0xCCFFF2B3)

    /**
     * Origin-centered gradient brushes pre-built once in drawWithCache so per-frame sheen &
     * piping glints translate via GPU matrix with ZERO Brush / native Shader allocations.
     */
    internal class BandSheenCache(
        val broadHalfW: Float,
        val coreHalfW: Float,
        val pipingHalfW: Float,
        val broadSheenBrush: Brush,
        val coreSheenBrush: Brush,
        val pipingGlintBrush: Brush
    ) {
        companion object {
            fun create(bandWidth: Float, bandHeight: Float): BandSheenCache {
                val slant = (bandHeight * 0.38f).coerceIn(14f, 52f)
                val broadHalfW = (bandWidth * 0.28f).coerceAtLeast(48f)
                val coreHalfW = (bandWidth * 0.11f).coerceAtLeast(22f)
                val pipingHalfW = (bandWidth * 0.15f).coerceAtLeast(26f)
                return BandSheenCache(
                    broadHalfW = broadHalfW + slant * 0.5f,
                    coreHalfW = coreHalfW + slant,
                    pipingHalfW = pipingHalfW,
                    broadSheenBrush = Brush.linearGradient(
                        colors = SILK_LUSTRE_COLORS,
                        start = Offset(-broadHalfW - slant * 0.5f, 0f),
                        end = Offset(broadHalfW + slant * 0.5f, bandHeight)
                    ),
                    coreSheenBrush = Brush.linearGradient(
                        colors = ZARI_CORE_SHEEN_COLORS,
                        start = Offset(-coreHalfW - slant, 0f),
                        end = Offset(coreHalfW + slant, bandHeight)
                    ),
                    pipingGlintBrush = Brush.horizontalGradient(
                        colors = ZARI_PIPING_GLINT_COLORS,
                        startX = -pipingHalfW,
                        endX = pipingHalfW
                    )
                )
            }
        }
    }

    internal fun DrawScope.drawWovenTile(
        snapshot: WovenSnapshot,
        topLeft: Offset,
        tileSize: Float,
        mirrorX: Boolean,
        shimmerPhase: Float,
        alpha: Float = 1f,
        beamCenterX: Float = topLeft.x + shimmerPhase * tileSize,
        beamRadiusPx: Float = tileSize * 0.7f,
        cacheTile: Boolean = true,
        bucketOverride: TileDetailBucket? = null
    ) {
        val n = snapshot.gridSize
        if (n <= 0 || tileSize <= 0f || alpha <= 0f) return

        val cellSize = tileSize / n
        val tileNearBeam = cellSize >= 10f &&
            topLeft.x + tileSize >= beamCenterX - beamRadiusPx * 2.2f &&
            topLeft.x <= beamCenterX + beamRadiusPx * 2.2f

        if (!cacheTile) {
            drawWovenTileDirect(
                snapshot = snapshot,
                topLeft = topLeft,
                tileSize = tileSize,
                mirrorX = mirrorX,
                alpha = alpha,
                beamCenterX = beamCenterX,
                beamRadiusPx = beamRadiusPx,
                tileNearBeam = tileNearBeam
            )
            return
        }

        val cached = WovenTileCache.getOrCreate(
            snapshot = snapshot,
            tileSizePx = tileSize,
            density = this,
            bucketOverride = bucketOverride
        )

        val dstLeft = floor(topLeft.x).toInt()
        val dstTop = floor(topLeft.y).toInt()
        val dstRight = ceil(topLeft.x + tileSize).toInt()
        val dstBottom = ceil(topLeft.y + tileSize).toInt()
        val dstSize = IntSize(
            width = (dstRight - dstLeft).coerceAtLeast(1),
            height = (dstBottom - dstTop).coerceAtLeast(1)
        )

        if (mirrorX) {
            scale(
                scaleX = -1f,
                scaleY = 1f,
                pivot = Offset(dstLeft + dstSize.width * 0.5f, dstTop.toFloat())
            ) {
                drawImage(
                    image = cached.bitmap,
                    dstOffset = IntOffset(dstLeft, dstTop),
                    dstSize = dstSize,
                    alpha = alpha,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = cached.bitmap,
                dstOffset = IntOffset(dstLeft, dstTop),
                dstSize = dstSize,
                alpha = alpha,
                filterQuality = FilterQuality.Medium
            )
        }

        // Spatially-locked metallic Zari specular ignition (culled off-beam and on compact thumbnails)
        val rows = cached.metallicRows
        if (tileNearBeam && rows.isNotEmpty()) {
            val cols = cached.metallicCols
            val halfCell = cellSize * 0.5f
            val metallicSize = Size(cellSize + 0.5f, cellSize + 0.5f)
            for (i in rows.indices) {
                val drawCol = if (mirrorX) n - 1 - cols[i] else cols[i]
                val cx = topLeft.x + drawCol * cellSize
                val cy = topLeft.y + rows[i] * cellSize
                val slantedCellX = cx + halfCell + (rows[i] - n * 0.5f) * cellSize * 0.22f
                val glint = TiltShimmerMath.metallicCellGlint(slantedCellX, beamCenterX, beamRadiusPx)
                if (glint > 0.03f) {
                    drawRect(
                        color = METALLIC_GLINT_COLOR.copy(alpha = (glint * 0.62f) * alpha),
                        topLeft = Offset(cx, cy),
                        size = metallicSize
                    )
                }
            }
        }
    }

    /** Direct lightweight tile renderer for live Free-Weave editing (zero WovenTileCache churn). */
    private fun DrawScope.drawWovenTileDirect(
        snapshot: WovenSnapshot,
        topLeft: Offset,
        tileSize: Float,
        mirrorX: Boolean,
        alpha: Float,
        beamCenterX: Float,
        beamRadiusPx: Float,
        tileNearBeam: Boolean
    ) {
        val n = snapshot.gridSize
        val cellSize = tileSize / n
        val cellDrawSize = Size(cellSize + 0.6f, cellSize + 0.6f)
        val halfCell = cellSize * 0.5f
        val sub = cellSize * 0.5f
        val subSize = Size(sub + 0.3f, sub + 0.3f)

        for (r in 0 until n) {
            val row = snapshot.cells.getOrNull(r) ?: continue
            val cy = topLeft.y + r * cellSize
            for (c in 0 until n) {
                val srcC = if (mirrorX) n - 1 - c else c
                val cell = row.getOrNull(srcC) ?: continue
                val cx = topLeft.x + c * cellSize
                val silk = cell.primary
                drawRect(
                    color = silk.baseColor(),
                    topLeft = Offset(cx, cy),
                    size = cellDrawSize,
                    alpha = alpha
                )
                // 2x2 plain-weave micro-stitch (4 rects instead of 16 for live editing speed)
                val hiColor = if (silk.isMetallic) DIRECT_WEAVE_HI_METALLIC else DIRECT_WEAVE_HI_NORMAL
                drawRect(hiColor, Offset(cx, cy), subSize, alpha = alpha)
                drawRect(DIRECT_WEAVE_SHADOW, Offset(cx + sub, cy), subSize, alpha = alpha)
                drawRect(DIRECT_WEAVE_SHADOW, Offset(cx, cy + sub), subSize, alpha = alpha)
                drawRect(hiColor, Offset(cx + sub, cy + sub), subSize, alpha = alpha)

                if (tileNearBeam && silk.isMetallic) {
                    val slantedCellX = cx + halfCell + (r - n * 0.5f) * cellSize * 0.22f
                    val glint = TiltShimmerMath.metallicCellGlint(slantedCellX, beamCenterX, beamRadiusPx)
                    if (glint > 0.03f) {
                        drawRect(
                            color = METALLIC_GLINT_COLOR.copy(alpha = (glint * 0.62f) * alpha),
                            topLeft = Offset(cx, cy),
                            size = cellDrawSize
                        )
                    }
                }
            }
        }
    }

    internal fun DrawScope.drawMetallicSheenOverlay(
        bandRect: Rect,
        lightPosition: Float,
        alpha: Float = 1f,
        sheenCache: BandSheenCache? = null
    ) {
        if (bandRect.width <= 0f || bandRect.height <= 0f || alpha <= 0f) return
        val beamX = bandRect.left + lightPosition * bandRect.width
        val cache = sheenCache ?: BandSheenCache.create(bandRect.width, bandRect.height)

        translate(left = beamX, top = bandRect.top) {
            drawRect(
                brush = cache.broadSheenBrush,
                topLeft = Offset(-cache.broadHalfW, 0f),
                size = Size(cache.broadHalfW * 2f, bandRect.height),
                alpha = alpha
            )
            drawRect(
                brush = cache.coreSheenBrush,
                topLeft = Offset(-cache.coreHalfW, 0f),
                size = Size(cache.coreHalfW * 2f, bandRect.height),
                alpha = alpha
            )
        }
    }

    internal fun DrawScope.drawZariPipingGlint(
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        lightPosition: Float,
        alpha: Float = 1f,
        sheenCache: BandSheenCache? = null
    ) {
        if (width <= 0f || height <= 0f || alpha <= 0f) return
        val beamX = left + lightPosition * width
        val cache = sheenCache ?: BandSheenCache.create(width, height.coerceAtLeast(16f))
        clipRect(left = left, top = top, right = left + width, bottom = top + height) {
            translate(left = beamX, top = top) {
                drawRect(
                    brush = cache.pipingGlintBrush,
                    topLeft = Offset(-cache.pipingHalfW, 0f),
                    size = Size(cache.pipingHalfW * 2f, height),
                    alpha = alpha
                )
            }
        }
    }

    internal fun DrawScope.drawRepeatingBorderBand(
        snapshot: WovenSnapshot,
        bandRect: Rect,
        shimmerPhase: Float,
        highlightCenterTile: Boolean = false,
        drawSelvedgePiping: Boolean = true,
        cachedZariBrush: Brush? = null,
        cachedHighlightStroke: Stroke? = null,
        cachedSheen: BandSheenCache? = null,
        cacheTile: Boolean = true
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
            drawZariPipingGlint(bandRect.left, bandRect.top - pipingH, bandRect.width, pipingH, shimmerPhase, sheenCache = cachedSheen)
            drawRect(
                brush = zariBrush,
                topLeft = Offset(bandRect.left, bandRect.bottom),
                size = Size(bandRect.width, pipingH)
            )
            drawZariPipingGlint(bandRect.left, bandRect.bottom, bandRect.width, pipingH, shimmerPhase, sheenCache = cachedSheen)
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
                    beamRadiusPx = beamRadius,
                    cacheTile = cacheTile
                )
            }

            // Dual-layer tilt-reactive diagonal metallic zari sheen (0 per-frame shader allocations)
            drawMetallicSheenOverlay(
                bandRect = bandRect,
                lightPosition = shimmerPhase,
                sheenCache = cachedSheen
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
    if (tiltReactive) {
        val tiltSensor = rememberTiltLightSensorState(enabled = true)
        if (tiltSensor.hasHardwareSensor) {
            // Hardware gravity sensor active: 0 fps / 0 GPU wakeups at rest, silky 50Hz during wrist tilt!
            return tiltSensor.lightPosition
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = label)
    return infiniteTransition.animateFloat(
        initialValue = if (tiltReactive) 0.08f else 0f,
        targetValue = if (tiltReactive) 0.92f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = if (tiltReactive) RepeatMode.Reverse else RepeatMode.Restart
        ),
        label = "${label}Phase"
    )
}

@Composable
fun WovenBorderStrip(
    snapshot: WovenSnapshot,
    modifier: Modifier = Modifier,
    highlightCenterTile: Boolean = false,
    drawSelvedgePiping: Boolean = true,
    cacheTile: Boolean = true,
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
            val sheenCache = if (rect.width > 0f && rect.height > 0f) {
                WovenClothRenderer.BandSheenCache.create(rect.width, rect.height)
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
                        cachedHighlightStroke = highlightStroke,
                        cachedSheen = sheenCache,
                        cacheTile = cacheTile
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
            val sheenCache = if (size.width > 0f && bandH > 0f) {
                WovenClothRenderer.BandSheenCache.create(size.width, bandH)
            } else {
                null
            }

            onDrawBehind {
                // Avoid reading shimmer state at all when no bands are woven yet
                val shimmerPhase = if (hasAnyWoven) phaseProvider() else 0.5f

                var y = 0f
                drawRect(brush = zariBrush, topLeft = Offset(0f, y), size = dividerSize)
                if (hasAnyWoven && bands.firstOrNull() != null) {
                    with(WovenClothRenderer) {
                        drawZariPipingGlint(0f, y, size.width, zariDividerH, shimmerPhase, sheenCache = sheenCache)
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
                                drawSelvedgePiping = false,
                                cachedSheen = sheenCache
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
                    if (hasAnyWoven && (snap != null || bands.getOrNull(i + 1) != null)) {
                        with(WovenClothRenderer) {
                            drawZariPipingGlint(0f, y, size.width, zariDividerH, bandLight, sheenCache = sheenCache)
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
