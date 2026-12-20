package com.korvailoom.app.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.engine.KorvaiLoomEngine
import com.korvailoom.app.domain.model.Axis
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.LoomState
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.KorvaiTheme
import com.korvailoom.app.ui.theme.baseColor
import com.korvailoom.app.ui.theme.highlightColor
import com.korvailoom.app.ui.theme.shadowColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

enum class RevealStage {
    PLAYING,
    BEAT_UP,
    TILING,
    REVEALED
}

data class LoomGeometry(
    val frameThickness: Float,
    val reedHeight: Float,
    val loomSize: Float,
    val loomLeft: Float,
    val loomTop: Float
) {
    val loomRect: Rect
        get() = Rect(loomLeft, loomTop, loomLeft + loomSize, loomTop + loomSize)

    companion object {
        fun compute(canvasWidthPx: Float, canvasHeightPx: Float, density: Float): LoomGeometry {
            val side = min(canvasWidthPx, canvasHeightPx)
            val safeDensity = density.coerceAtLeast(1f)
            val frameThickness = (side * 0.055f).coerceIn(14f * safeDensity, 24f * safeDensity)
            val reedHeight = (frameThickness * 0.85f).coerceIn(12f * safeDensity, 20f * safeDensity)
            val outerMargin = 12f * safeDensity
            val loomSize = (side - frameThickness * 2f - outerMargin).coerceAtLeast(1f)
            val loomLeft = (canvasWidthPx - loomSize) / 2f
            val loomTop = (canvasHeightPx - loomSize) / 2f
            return LoomGeometry(
                frameThickness = frameThickness,
                reedHeight = reedHeight,
                loomSize = loomSize,
                loomLeft = loomLeft,
                loomTop = loomTop
            )
        }
    }
}

private val ROSEWOOD_FRAME_COLORS = listOf(
    KorvaiColors.RosewoodLight,
    KorvaiColors.RosewoodMid,
    KorvaiColors.RosewoodDark
)

private val REED_GRADIENT_COLORS = listOf(
    KorvaiColors.RosewoodDark,
    KorvaiColors.RosewoodLight,
    KorvaiColors.RosewoodMid,
    KorvaiColors.RosewoodDark
)

private val FRAME_SHADOW_COLOR = Color(0x302B140B)
private val FRAME_BEVEL_COLOR = Color(0x38FFF1CC)
private val FRAME_TICK_COLOR = Color(0x99F5EFE3)
private val CROSSING_RECESS_COLOR = Color(0xFF311E14)
private val CROSSING_BORDER_COLOR = Color(0x80D6A332)
private val CROSSING_RAIL_COLOR = Color(0x45F0C75E)
private val CROSSING_WARP_SHADOW_COLOR = Color(0x88000000)
private val RIBBON_SHADOW_COLOR = Color(0x66000000)
private val SHUTTLE_SHADOW_COLOR = Color(0x55000000)
private val SHUTTLE_COMPLETE_RIM_COLOR = Color(0xFFFFF4BD)
private val REED_HIGHLIGHT_COLOR = Color(0xAAFFF4C2)
private val CENTER_BRACKET_COLOR = Color(0xFFFFF0A8)
private val BRAID_DASH_INTERVALS = floatArrayOf(9f, 6f)
private val CENTER_BRACKET_DASH_EFFECT = PathEffect.dashPathEffect(BRAID_DASH_INTERVALS)

private class CachedEndpoint(
    val color: SilkColor,
    val center: Offset,
    val shadowCenter: Offset,
    val radialBrush: Brush
)

private class CachedCellFill(
    val color: Color,
    val topLeft: Offset
)

private class CachedSilkPath(
    val color: SilkColor,
    val path: Path
)

private class CachedCrossingWarp(
    val color: SilkColor,
    val path: Path,
    val shadowStart: Offset,
    val shadowEnd: Offset
)

private class LoomStaticDrawCache {
    private var lastWidth = -1f
    private var lastHeight = -1f
    private var lastDensity = -1f

    lateinit var geom: LoomGeometry
    lateinit var loomRect: Rect
    var cellSize: Float = 0f
    var strokeWidth: Float = 0f
    var outerLeft: Float = 0f
    var outerTop: Float = 0f
    var outerW: Float = 0f
    var outerH: Float = 0f
    var frameCorner: CornerRadius = CornerRadius.Zero
    var frameShadowOffset: Offset = Offset.Zero
    var frameOuterSize: Size = Size.Zero
    var frameBevelTopLeft: Offset = Offset.Zero
    var frameBevelSize: Size = Size.Zero
    lateinit var bevelStroke: Stroke
    var pinRadius: Float = 0f
    lateinit var cornerPins: Array<Offset>
    var tickLen: Float = 0f
    var tickStrokeWidth: Float = 0f
    var guideStrokeWidth: Float = 0f
    lateinit var rosewoodBrush: Brush

    var crossingPad: Float = 0f
    var crossingInnerSize: Size = Size.Zero
    var crossingCorner: CornerRadius = CornerRadius.Zero
    lateinit var crossingStroke: Stroke
    var crossingRailStrokeWidth: Float = 0f

    lateinit var shadowStrokeRound: Stroke
    lateinit var rimStrokeRound: Stroke
    lateinit var bodyStrokeRound: Stroke
    lateinit var shadowStrokeButt: Stroke
    lateinit var rimStrokeButt: Stroke
    lateinit var bodyStrokeButt: Stroke
    lateinit var sheenMetallicRoundRing: Array<Stroke>
    lateinit var sheenNormalRoundRing: Array<Stroke>
    lateinit var sheenMetallicButtRing: Array<Stroke>
    lateinit var sheenNormalButtRing: Array<Stroke>

    var shuttleRadius: Float = 0f
    var shuttlePulseBase: Float = 0f
    var shuttlePulseAmp: Float = 0f
    lateinit var shuttleStrokeComplete: Stroke
    lateinit var shuttleStrokeIncomplete: Stroke
    var endpoints: List<CachedEndpoint> = emptyList()

    var reedLeft: Float = 0f
    var reedW: Float = 0f
    var reedH: Float = 0f
    var reedCorner: CornerRadius = CornerRadius.Zero
    var reedHighlightInset: Float = 0f
    var reedHighlightStrokeWidth: Float = 0f
    lateinit var reedBrushAtOrigin: Brush

    var stripLeft: Float = 0f
    var stripRight: Float = 0f
    var stripWidth: Float = 0f
    var endTileSize: Float = 0f
    var extMinH: Float = 0f
    var extMaxH: Float = 0f
    var pipingMinH: Float = 0f
    var pipingMaxH: Float = 0f
    lateinit var zariPipingBrush: Brush
    lateinit var tilingSheenCache: WovenClothRenderer.BandSheenCache
    lateinit var bracketStroke: Stroke
    var occupiedCellSize: Size = Size.Zero

    fun ensure(level: LoomLevel, size: Size, density: Density): Boolean {
        val d = density.density
        if (lastWidth == size.width && lastHeight == size.height && lastDensity == d) {
            return false
        }
        lastWidth = size.width
        lastHeight = size.height
        lastDensity = d

        val g = LoomGeometry.compute(size.width, size.height, d)
        geom = g
        loomRect = g.loomRect
        val n = level.gridSize
        cellSize = loomRect.width / n
        strokeWidth = cellSize * 0.42f

        val frameThickness = g.frameThickness
        outerLeft = loomRect.left - frameThickness
        outerTop = loomRect.top - frameThickness
        outerW = loomRect.width + frameThickness * 2f
        outerH = loomRect.height + frameThickness * 2f
        frameOuterSize = Size(outerW, outerH)
        val cornerPx = with(density) { 14.dp.toPx() }
        frameCorner = CornerRadius(cornerPx, cornerPx)
        frameShadowOffset = Offset(
            outerLeft + with(density) { 2.dp.toPx() },
            outerTop + with(density) { 5.dp.toPx() }
        )
        val oneDp = with(density) { 1.dp.toPx() }
        frameBevelTopLeft = Offset(outerLeft + oneDp, outerTop + oneDp)
        frameBevelSize = Size(outerW - 2f * oneDp, outerH - 2f * oneDp)
        bevelStroke = Stroke(width = oneDp)

        rosewoodBrush = Brush.linearGradient(
            colors = ROSEWOOD_FRAME_COLORS,
            start = Offset(outerLeft, outerTop),
            end = Offset(outerLeft + outerW, outerTop + outerH)
        )

        val inset = frameThickness * 0.48f
        pinRadius = (frameThickness * 0.16f).coerceIn(
            with(density) { 2.5.dp.toPx() },
            with(density) { 4.2.dp.toPx() }
        )
        cornerPins = arrayOf(
            Offset(outerLeft + inset, outerTop + inset),
            Offset(outerLeft + outerW - inset, outerTop + inset),
            Offset(outerLeft + inset, outerTop + outerH - inset),
            Offset(outerLeft + outerW - inset, outerTop + outerH - inset)
        )
        tickLen = frameThickness * 0.34f
        tickStrokeWidth = with(density) { 1.2.dp.toPx() }
        guideStrokeWidth = oneDp

        crossingPad = cellSize * 0.1f
        crossingInnerSize = Size(cellSize - crossingPad * 2f, cellSize - crossingPad * 2f)
        val crossingCornerPx = with(density) { 6.dp.toPx() }
        crossingCorner = CornerRadius(crossingCornerPx, crossingCornerPx)
        crossingStroke = Stroke(width = with(density) { 1.2.dp.toPx() })
        crossingRailStrokeWidth = oneDp

        shadowStrokeRound = Stroke(width = strokeWidth + 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        rimStrokeRound = Stroke(width = strokeWidth + 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        bodyStrokeRound = Stroke(width = strokeWidth * 0.84f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        shadowStrokeButt = Stroke(width = strokeWidth + 2f, cap = StrokeCap.Butt, join = StrokeJoin.Round)
        rimStrokeButt = Stroke(width = strokeWidth + 2.5f, cap = StrokeCap.Butt, join = StrokeJoin.Round)
        bodyStrokeButt = Stroke(width = strokeWidth * 0.84f, cap = StrokeCap.Butt, join = StrokeJoin.Round)

        // Pre-build 15-step dash phase ring (period = 9 + 6 = 15px) for 0 per-frame PathEffect/Stroke allocations
        val dashSteps = 15
        val effects = Array(dashSteps) { step ->
            PathEffect.dashPathEffect(BRAID_DASH_INTERVALS, phase = -step.toFloat())
        }
        sheenMetallicRoundRing = Array(dashSteps) { step ->
            Stroke(width = strokeWidth * 0.28f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effects[step])
        }
        sheenNormalRoundRing = Array(dashSteps) { step ->
            Stroke(width = strokeWidth * 0.19f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effects[step])
        }
        sheenMetallicButtRing = Array(dashSteps) { step ->
            Stroke(width = strokeWidth * 0.28f, cap = StrokeCap.Butt, join = StrokeJoin.Round, pathEffect = effects[step])
        }
        sheenNormalButtRing = Array(dashSteps) { step ->
            Stroke(width = strokeWidth * 0.19f, cap = StrokeCap.Butt, join = StrokeJoin.Round, pathEffect = effects[step])
        }

        shuttleRadius = cellSize * 0.34f
        shuttlePulseBase = with(density) { 3.dp.toPx() }
        shuttlePulseAmp = with(density) { 2.5.dp.toPx() }
        shuttleStrokeComplete = Stroke(width = with(density) { 2.dp.toPx() })
        shuttleStrokeIncomplete = Stroke(width = with(density) { 1.4.dp.toPx() })

        val builtEndpoints = ArrayList<CachedEndpoint>(level.endpoints.size * 2)
        for ((color, pair) in level.endpoints) {
            val colors = listOf(color.highlightColor(), color.baseColor(), color.shadowColor())
            val c1 = cellCenter(loomRect, cellSize, pair.first)
            builtEndpoints.add(
                CachedEndpoint(
                    color = color,
                    center = c1,
                    shadowCenter = Offset(c1.x, c1.y + 2f),
                    radialBrush = Brush.radialGradient(
                        colors = colors,
                        center = Offset(c1.x - shuttleRadius * 0.25f, c1.y - shuttleRadius * 0.25f),
                        radius = shuttleRadius * 1.3f
                    )
                )
            )
            val c2 = cellCenter(loomRect, cellSize, pair.second)
            builtEndpoints.add(
                CachedEndpoint(
                    color = color,
                    center = c2,
                    shadowCenter = Offset(c2.x, c2.y + 2f),
                    radialBrush = Brush.radialGradient(
                        colors = colors,
                        center = Offset(c2.x - shuttleRadius * 0.25f, c2.y - shuttleRadius * 0.25f),
                        radius = shuttleRadius * 1.3f
                    )
                )
            )
        }
        endpoints = builtEndpoints

        reedH = g.reedHeight
        reedLeft = loomRect.left - frameThickness * 1.15f
        reedW = loomRect.width + frameThickness * 2.3f
        val reedCornerPx = with(density) { 4.dp.toPx() }
        reedCorner = CornerRadius(reedCornerPx, reedCornerPx)
        reedHighlightInset = with(density) { 6.dp.toPx() }
        reedHighlightStrokeWidth = with(density) { 1.5.dp.toPx() }
        reedBrushAtOrigin = Brush.verticalGradient(
            colors = REED_GRADIENT_COLORS,
            startY = -reedH / 2f,
            endY = reedH / 2f
        )

        val fourDp = with(density) { 4.dp.toPx() }
        stripLeft = fourDp
        stripRight = size.width - fourDp
        stripWidth = (stripRight - stripLeft).coerceAtLeast(1f)
        endTileSize = (size.width * 0.31f).coerceIn(
            with(density) { 72.dp.toPx() },
            size.height * 0.44f
        )
        extMinH = with(density) { 18.dp.toPx() }
        extMaxH = with(density) { 42.dp.toPx() }
        pipingMinH = with(density) { 3.dp.toPx() }
        pipingMaxH = with(density) { 6.dp.toPx() }
        zariPipingBrush = Brush.horizontalGradient(
            colors = WovenClothRenderer.ZARI_PIPING_COLORS,
            startX = stripLeft,
            endX = stripRight
        )
        tilingSheenCache = WovenClothRenderer.BandSheenCache.create(stripWidth, endTileSize)
        bracketStroke = Stroke(
            width = with(density) { 1.6.dp.toPx() },
            pathEffect = CENTER_BRACKET_DASH_EFFECT
        )
        occupiedCellSize = Size(cellSize - 3f, cellSize - 3f)
        return true
    }
}

private class LoomPathDrawCache {
    private var lastPaths: Map<SilkColor, List<GridCell>>? = null

    var completedColors: Set<SilkColor> = emptySet()
    var occupiedCells: List<CachedCellFill> = emptyList()
    var silkPaths: List<CachedSilkPath> = emptyList()
    var crossingWarps: List<CachedCrossingWarp> = emptyList()

    fun ensure(
        level: LoomLevel,
        paths: Map<SilkColor, List<GridCell>>,
        staticCache: LoomStaticDrawCache,
        geometryChanged: Boolean
    ) {
        if (!geometryChanged && lastPaths === paths) return
        lastPaths = paths

        val loomRect = staticCache.loomRect
        val cellSize = staticCache.cellSize
        val strokeWidth = staticCache.strokeWidth
        val crossings = level.crossings
        val hasCrossings = crossings.isNotEmpty()

        val completed = HashSet<SilkColor>(level.endpoints.size)
        for (color in level.endpoints.keys) {
            if (KorvaiLoomEngine.isPathComplete(level, color, paths[color].orEmpty())) {
                completed.add(color)
            }
        }
        completedColors = completed

        val fills = ArrayList<CachedCellFill>()
        val builtPaths = ArrayList<CachedSilkPath>(paths.size)
        val builtWarps = if (hasCrossings) ArrayList<CachedCrossingWarp>() else emptyList()

        for ((color, path) in paths) {
            if (path.isEmpty()) continue
            val fillColor = color.shadowColor().copy(alpha = 0.45f)
            for (cell in path) {
                if (hasCrossings && cell in crossings) continue
                fills.add(
                    CachedCellFill(
                        color = fillColor,
                        topLeft = Offset(
                            loomRect.left + cell.col * cellSize + 1.5f,
                            loomRect.top + cell.row * cellSize + 1.5f
                        )
                    )
                )
            }

            if (path.size >= 2) {
                val skiaPath = Path().apply {
                    val first = cellCenter(loomRect, cellSize, path[0])
                    moveTo(first.x, first.y)
                    for (i in 1 until path.size) {
                        val pt = cellCenter(loomRect, cellSize, path[i])
                        lineTo(pt.x, pt.y)
                    }
                }
                builtPaths.add(CachedSilkPath(color = color, path = skiaPath))

                if (hasCrossings && builtWarps is ArrayList) {
                    for (i in path.indices) {
                        val cell = path[i]
                        if (cell !in crossings) continue
                        if (KorvaiLoomEngine.axisAtIndex(path, i) != Axis.VERTICAL) continue
                        val cCenter = cellCenter(loomRect, cellSize, cell)
                        val warpPath = Path().apply {
                            moveTo(cCenter.x, cCenter.y - cellSize * 0.52f)
                            lineTo(cCenter.x, cCenter.y + cellSize * 0.52f)
                        }
                        builtWarps.add(
                            CachedCrossingWarp(
                                color = color,
                                path = warpPath,
                                shadowStart = Offset(cCenter.x, cCenter.y - strokeWidth * 0.65f),
                                shadowEnd = Offset(cCenter.x, cCenter.y + strokeWidth * 0.65f)
                            )
                        )
                    }
                }
            }
        }

        occupiedCells = fills
        silkPaths = builtPaths
        crossingWarps = builtWarps
    }
}

@Composable
fun LoomCanvas(
    state: LoomState,
    revealStage: RevealStage,
    solvedSnapshot: WovenSnapshot?,
    onBeginDrag: (GridCell) -> Unit,
    onStepDrag: (GridCell) -> Unit,
    onEndDrag: () -> Unit,
    onBeatUpFinished: () -> Unit,
    onTilingFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = state.level
    val beatProgress = remember(level.id) { Animatable(0f) }
    val tileProgress = remember(level.id) { Animatable(0f) }
    val staticCache = remember(level.id) { LoomStaticDrawCache() }
    val pathCache = remember(level.id) { LoomPathDrawCache() }

    val latestBegin by rememberUpdatedState(onBeginDrag)
    val latestStep by rememberUpdatedState(onStepDrag)
    val latestEnd by rememberUpdatedState(onEndDrag)
    val latestBeatDone by rememberUpdatedState(onBeatUpFinished)
    val latestTileDone by rememberUpdatedState(onTilingFinished)

    LaunchedEffect(revealStage, level.id) {
        when (revealStage) {
            RevealStage.PLAYING -> {
                beatProgress.snapTo(0f)
                tileProgress.snapTo(0f)
            }
            RevealStage.BEAT_UP -> {
                beatProgress.snapTo(0f)
                tileProgress.snapTo(0f)
                beatProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f))
                )
                latestBeatDone()
            }
            RevealStage.TILING -> {
                beatProgress.snapTo(1f)
                tileProgress.snapTo(0f)
                tileProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 800, easing = CubicBezierEasing(0.18f, 0.85f, 0.25f, 1f))
                )
                latestTileDone()
            }
            RevealStage.REVEALED -> {
                beatProgress.snapTo(1f)
                tileProgress.snapTo(1f)
            }
        }
    }

    // Hold State<Float> without reading .value in composable scope so LoomCanvas never recomposes at 60/120fps!
    // Tilt sensor is enabled only once woven metallic cloth is visible (BEAT_UP / TILING / REVEALED).
    val shimmerPhaseState = rememberShimmerPhaseState(
        enabled = true,
        durationMillis = 4400,
        label = "loomPulse",
        tiltReactive = revealStage != RevealStage.PLAYING
    )

    val gridSize = level.gridSize

    Spacer(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(level.id, gridSize, revealStage) {
                if (revealStage != RevealStage.PLAYING) return@pointerInput

                val geom = LoomGeometry.compute(
                    canvasWidthPx = size.width.toFloat(),
                    canvasHeightPx = size.height.toFloat(),
                    density = density
                )
                val cellSize = geom.loomSize / gridSize

                fun offsetToCell(offset: Offset): GridCell? {
                    val col = floor((offset.x - geom.loomLeft) / cellSize).toInt()
                    val row = floor((offset.y - geom.loomTop) / cellSize).toInt()
                    if (row !in 0 until gridSize || col !in 0 until gridSize) return null
                    return GridCell(row, col)
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startCell = offsetToCell(down.position) ?: return@awaitEachGesture
                    down.consume()
                    latestBegin(startCell)
                    var lastCell = startCell

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val currentCell = offsetToCell(change.position)
                        if (currentCell != null && currentCell != lastCell) {
                            latestStep(currentCell)
                            lastCell = currentCell
                        }
                    }
                    latestEnd()
                }
            }
            .drawWithCache {
                val geomChanged = staticCache.ensure(level = level, size = size, density = this)
                pathCache.ensure(
                    level = level,
                    paths = state.paths,
                    staticCache = staticCache,
                    geometryChanged = geomChanged
                )

                onDrawBehind {
                    val shimmerPhase = shimmerPhaseState.value
                    if (revealStage == RevealStage.PLAYING || revealStage == RevealStage.BEAT_UP) {
                        drawPlayingOrBeatUp(
                            level = level,
                            activeColor = state.activeColor,
                            staticCache = staticCache,
                            pathCache = pathCache,
                            beatFraction = if (revealStage == RevealStage.BEAT_UP) beatProgress.value else 0f,
                            solvedSnapshot = solvedSnapshot,
                            shimmerPhase = shimmerPhase
                        )
                    } else if (solvedSnapshot != null) {
                        drawContinuousTilingReveal(
                            snapshot = solvedSnapshot,
                            staticCache = staticCache,
                            tileFraction = if (revealStage == RevealStage.REVEALED) 1f else tileProgress.value,
                            shimmerPhase = shimmerPhase
                        )
                    }
                }
            }
    )
}

private fun DrawScope.drawRosewoodFrame(
    cache: LoomStaticDrawCache,
    gridSize: Int,
    alpha: Float = 1f
) {
    // Soft studio drop shadow
    drawRoundRect(
        color = FRAME_SHADOW_COLOR.copy(alpha = 0.24f * alpha),
        topLeft = cache.frameShadowOffset,
        size = cache.frameOuterSize,
        cornerRadius = cache.frameCorner
    )

    // Carved rosewood frame gradient (cached brush modulated via native alpha)
    drawRoundRect(
        brush = cache.rosewoodBrush,
        topLeft = Offset(cache.outerLeft, cache.outerTop),
        size = cache.frameOuterSize,
        cornerRadius = cache.frameCorner,
        alpha = alpha
    )

    // Inner bevel highlight
    drawRoundRect(
        color = FRAME_BEVEL_COLOR.copy(alpha = 0.22f * alpha),
        topLeft = cache.frameBevelTopLeft,
        size = cache.frameBevelSize,
        cornerRadius = cache.frameCorner,
        style = cache.bevelStroke
    )

    // Four brass corner inlays
    val pinColor = KorvaiColors.ZariBright.copy(alpha = alpha)
    val pins = cache.cornerPins
    for (i in pins.indices) {
        drawCircle(
            color = pinColor,
            radius = cache.pinRadius,
            center = pins[i]
        )
    }

    // Weaver's reed draft tick marks along top and left rosewood rails
    val loomRect = cache.loomRect
    val cellSize = cache.cellSize
    val tickColor = FRAME_TICK_COLOR.copy(alpha = 0.55f * alpha)
    val topTickStart = cache.outerTop + cache.tickLen
    val topTickEnd = topTickStart + cache.tickLen
    val leftTickStart = cache.outerLeft + cache.tickLen
    val leftTickEnd = leftTickStart + cache.tickLen
    for (i in 0 until gridSize) {
        val cx = loomRect.left + i * cellSize + cellSize / 2f
        val cy = loomRect.top + i * cellSize + cellSize / 2f
        drawLine(
            color = tickColor,
            start = Offset(cx, topTickStart),
            end = Offset(cx, topTickEnd),
            strokeWidth = cache.tickStrokeWidth
        )
        drawLine(
            color = tickColor,
            start = Offset(leftTickStart, cy),
            end = Offset(leftTickEnd, cy),
            strokeWidth = cache.tickStrokeWidth
        )
    }
}

private fun DrawScope.drawPlayingOrBeatUp(
    level: LoomLevel,
    activeColor: SilkColor?,
    staticCache: LoomStaticDrawCache,
    pathCache: LoomPathDrawCache,
    beatFraction: Float,
    solvedSnapshot: WovenSnapshot?,
    shimmerPhase: Float
) {
    val loomRect = staticCache.loomRect
    val n = level.gridSize
    val cellSize = staticCache.cellSize

    drawRosewoodFrame(cache = staticCache, gridSize = n)

    // Loom bed
    drawRect(
        color = KorvaiColors.LoomBed,
        topLeft = loomRect.topLeft,
        size = loomRect.size
    )

    val beatY = loomRect.top + beatFraction * loomRect.height

    // Below reed: active loom play surface
    clipRect(
        left = loomRect.left,
        top = beatY,
        right = loomRect.right,
        bottom = loomRect.bottom
    ) {
        // Stretched fine warp/weft guide threads
        for (i in 0..n) {
            val gx = loomRect.left + i * cellSize
            val gy = loomRect.top + i * cellSize
            drawLine(KorvaiColors.WarpGuide, Offset(gx, loomRect.top), Offset(gx, loomRect.bottom), staticCache.guideStrokeWidth)
            drawLine(KorvaiColors.WarpGuide, Offset(loomRect.left, gy), Offset(loomRect.right, gy), staticCache.guideStrokeWidth)
        }

        // Subtle dyed cell fill beneath occupied normal cells
        val occupied = pathCache.occupiedCells
        val occupiedSize = staticCache.occupiedCellSize
        for (i in occupied.indices) {
            val fill = occupied[i]
            drawRect(
                color = fill.color,
                topLeft = fill.topLeft,
                size = occupiedSize
            )
        }

        // Carved wooden Korvai Crossing heddle bridge markers
        for (crossing in level.crossings) {
            drawCrossingBridgeBase(staticCache, crossing)
        }

        // Draw silk paths in two passes so at Korvai Crossings vertical warp threads pass OVER horizontal weft!
        val silkPaths = pathCache.silkPaths
        if (silkPaths.isNotEmpty()) {
            val ringIdx = (((shimmerPhase * 45f).toInt() % 15) + 15) % 15
            val sheenMetallicRound = staticCache.sheenMetallicRoundRing[ringIdx]
            val sheenNormalRound = staticCache.sheenNormalRoundRing[ringIdx]

            for (i in silkPaths.indices) {
                val item = silkPaths[i]
                drawCachedBraidedRibbon(
                    path = item.path,
                    color = item.color,
                    shadowStroke = staticCache.shadowStrokeRound,
                    rimStroke = staticCache.rimStrokeRound,
                    bodyStroke = staticCache.bodyStrokeRound,
                    sheenStroke = if (item.color.isMetallic) sheenMetallicRound else sheenNormalRound
                )
            }

            val warps = pathCache.crossingWarps
            if (warps.isNotEmpty()) {
                val sheenMetallicButt = staticCache.sheenMetallicButtRing[ringIdx]
                val sheenNormalButt = staticCache.sheenNormalButtRing[ringIdx]
                val castShadowWidth = staticCache.strokeWidth + 6f
                for (i in warps.indices) {
                    val warp = warps[i]
                    drawLine(
                        color = CROSSING_WARP_SHADOW_COLOR,
                        start = warp.shadowStart,
                        end = warp.shadowEnd,
                        strokeWidth = castShadowWidth,
                        cap = StrokeCap.Butt
                    )
                    drawCachedBraidedRibbon(
                        path = warp.path,
                        color = warp.color,
                        shadowStroke = staticCache.shadowStrokeButt,
                        rimStroke = staticCache.rimStrokeButt,
                        bodyStroke = staticCache.bodyStrokeButt,
                        sheenStroke = if (warp.color.isMetallic) sheenMetallicButt else sheenNormalButt
                    )
                }
            }
        }

        // Draw carved silk shuttles (endpoints) using pre-cached radial gradients
        val pulse = ((sin(shimmerPhase * 2.0 * PI * 2.0) + 1.0) * 0.5).toFloat()
        val pulseRadius = staticCache.shuttleRadius + staticCache.shuttlePulseBase + pulse * staticCache.shuttlePulseAmp
        val pulseAlpha = 0.14f + pulse * 0.22f
        val endpoints = staticCache.endpoints
        val completedColors = pathCache.completedColors
        for (i in endpoints.indices) {
            val ep = endpoints[i]
            val complete = ep.color in completedColors
            val isActive = activeColor == ep.color
            drawCachedShuttleEndpoint(
                ep = ep,
                cache = staticCache,
                complete = complete,
                isActive = isActive,
                pulseRadius = pulseRadius,
                pulseAlpha = pulseAlpha
            )
        }
    }

    // Above reed during BEAT_UP: exact 1-to-1 tightened woven silk cloth!
    if (beatFraction > 0f && solvedSnapshot != null) {
        clipRect(
            left = loomRect.left,
            top = loomRect.top,
            right = loomRect.right,
            bottom = beatY
        ) {
            with(WovenClothRenderer) {
                drawWovenTile(
                    snapshot = solvedSnapshot,
                    topLeft = loomRect.topLeft,
                    tileSize = loomRect.width,
                    mirrorX = false,
                    shimmerPhase = shimmerPhase
                )
            }
        }

        // Descending carved rosewood reed bar (translated with cached vertical gradient!)
        val reedH = staticCache.reedH
        translate(top = beatY) {
            drawRoundRect(
                brush = staticCache.reedBrushAtOrigin,
                topLeft = Offset(staticCache.reedLeft, -reedH / 2f),
                size = Size(staticCache.reedW, reedH),
                cornerRadius = staticCache.reedCorner
            )
            drawLine(
                color = REED_HIGHLIGHT_COLOR,
                start = Offset(staticCache.reedLeft + staticCache.reedHighlightInset, reedH * 0.42f),
                end = Offset(staticCache.reedLeft + staticCache.reedW - staticCache.reedHighlightInset, reedH * 0.42f),
                strokeWidth = staticCache.reedHighlightStrokeWidth
            )
        }
    }
}

private fun DrawScope.drawCrossingBridgeBase(
    cache: LoomStaticDrawCache,
    cell: GridCell
) {
    val cellSize = cache.cellSize
    val left = cache.loomRect.left + cell.col * cellSize
    val top = cache.loomRect.top + cell.row * cellSize
    val pad = cache.crossingPad
    val topLeft = Offset(left + pad, top + pad)

    // Subtle carved heddle recess
    drawRoundRect(
        color = CROSSING_RECESS_COLOR,
        topLeft = topLeft,
        size = cache.crossingInnerSize,
        cornerRadius = cache.crossingCorner
    )
    drawRoundRect(
        color = CROSSING_BORDER_COLOR,
        topLeft = topLeft,
        size = cache.crossingInnerSize,
        cornerRadius = cache.crossingCorner,
        style = cache.crossingStroke
    )

    // Subtle horizontal/vertical wood bridge guide rails
    val cx = left + cellSize / 2f
    val cy = top + cellSize / 2f
    val railPad = pad * 1.4f
    drawLine(CROSSING_RAIL_COLOR, Offset(left + railPad, cy), Offset(left + cellSize - railPad, cy), cache.crossingRailStrokeWidth)
    drawLine(CROSSING_RAIL_COLOR, Offset(cx, top + railPad), Offset(cx, top + cellSize - railPad), cache.crossingRailStrokeWidth)
}

private fun DrawScope.drawCachedBraidedRibbon(
    path: Path,
    color: SilkColor,
    shadowStroke: Stroke,
    rimStroke: Stroke,
    bodyStroke: Stroke,
    sheenStroke: Stroke
) {
    // Cast shadow onto loom bed (reuses pre-built path via canvas translate!)
    translate(top = 2.5f) {
        drawPath(
            path = path,
            color = RIBBON_SHADOW_COLOR,
            style = shadowStroke
        )
    }

    // Outer dark silk twist rim
    drawPath(
        path = path,
        color = color.shadowColor(),
        style = rimStroke
    )

    // Main dyed silk body
    drawPath(
        path = path,
        color = color.baseColor(),
        style = bodyStroke
    )

    // Fine braided ply specular sheen
    drawPath(
        path = path,
        color = color.highlightColor().copy(alpha = if (color.isMetallic) 0.9f else 0.72f),
        style = sheenStroke
    )
}

private fun DrawScope.drawCachedShuttleEndpoint(
    ep: CachedEndpoint,
    cache: LoomStaticDrawCache,
    complete: Boolean,
    isActive: Boolean,
    pulseRadius: Float,
    pulseAlpha: Float
) {
    val radius = cache.shuttleRadius
    val color = ep.color

    if (!complete || isActive) {
        drawCircle(
            color = color.highlightColor().copy(alpha = pulseAlpha),
            radius = pulseRadius,
            center = ep.center
        )
    }

    // Shuttle drop shadow
    drawCircle(
        color = SHUTTLE_SHADOW_COLOR,
        radius = radius + 1f,
        center = ep.shadowCenter
    )

    // Dyed silk spool body (cached RadialGradient)
    drawCircle(
        brush = ep.radialBrush,
        radius = radius,
        center = ep.center
    )

    // Burnished rim
    drawCircle(
        color = if (complete) SHUTTLE_COMPLETE_RIM_COLOR else color.highlightColor(),
        radius = radius,
        center = ep.center,
        style = if (complete) cache.shuttleStrokeComplete else cache.shuttleStrokeIncomplete
    )

    // Carved rosewood eyelet center
    drawCircle(
        color = KorvaiColors.RosewoodDark,
        radius = radius * 0.31f,
        center = ep.center
    )
}

private fun DrawScope.drawContinuousTilingReveal(
    snapshot: WovenSnapshot,
    staticCache: LoomStaticDrawCache,
    tileFraction: Float,
    shimmerPhase: Float
) {
    val loomRect = staticCache.loomRect
    // Fade the rosewood frame out gently as the woven cloth unrolls into a saree border
    val frameAlpha = (1f - tileFraction * 1.6f).coerceIn(0f, 1f)
    if (frameAlpha > 0.01f) {
        drawRosewoodFrame(
            cache = staticCache,
            gridSize = snapshot.gridSize,
            alpha = frameAlpha
        )
    }

    val startSize = loomRect.width
    val endTileSize = staticCache.endTileSize
    val tileSize = startSize + (endTileSize - startSize) * tileFraction
    val centerX = (size.width - tileSize) / 2f
    val centerY = (size.height - tileSize) / 2f

    val stripLeft = staticCache.stripLeft
    val stripRight = staticCache.stripRight
    val stripWidth = staticCache.stripWidth

    // Fade in upper/lower matching saree silk extensions & burnished zari selvedge piping
    val selvedgeAlpha = ((tileFraction - 0.22f) / 0.78f).coerceIn(0f, 1f)
    if (selvedgeAlpha > 0f) {
        val topSilk = snapshot.cells.firstOrNull()?.firstOrNull()?.primary ?: SilkColor.C
        val botSilk = snapshot.cells.lastOrNull()?.lastOrNull()?.primary ?: SilkColor.P
        val extH = (tileSize * 0.34f).coerceIn(staticCache.extMinH, staticCache.extMaxH)
        val pipingH = (tileSize * 0.075f).coerceIn(staticCache.pipingMinH, staticCache.pipingMaxH)

        drawRect(
            color = topSilk.shadowColor().copy(alpha = selvedgeAlpha),
            topLeft = Offset(stripLeft, centerY - pipingH - extH),
            size = Size(stripWidth, extH)
        )
        drawRect(
            color = botSilk.shadowColor().copy(alpha = selvedgeAlpha),
            topLeft = Offset(stripLeft, centerY + tileSize + pipingH),
            size = Size(stripWidth, extH)
        )

        drawRect(
            brush = staticCache.zariPipingBrush,
            topLeft = Offset(stripLeft, centerY - pipingH),
            size = Size(stripWidth, pipingH),
            alpha = selvedgeAlpha
        )
        with(WovenClothRenderer) {
            drawZariPipingGlint(
                stripLeft,
                centerY - pipingH,
                stripWidth,
                pipingH,
                shimmerPhase,
                alpha = selvedgeAlpha,
                sheenCache = staticCache.tilingSheenCache
            )
        }
        drawRect(
            brush = staticCache.zariPipingBrush,
            topLeft = Offset(stripLeft, centerY + tileSize),
            size = Size(stripWidth, pipingH),
            alpha = selvedgeAlpha
        )
        with(WovenClothRenderer) {
            drawZariPipingGlint(
                stripLeft,
                centerY + tileSize,
                stripWidth,
                pipingH,
                shimmerPhase,
                alpha = selvedgeAlpha,
                sheenCache = staticCache.tilingSheenCache
            )
        }
    }

    // Clip to border strip and smoothly unfurl identical/mirrored repeats of YOUR exact tile!
    val tilesEachSide = ceil((stripWidth / 2f) / endTileSize).toInt() + 1
    val beamX = stripLeft + shimmerPhase * stripWidth
    val beamRadius = (stripWidth * 0.22f).coerceAtLeast(tileSize * 0.55f)
    clipRect(
        left = stripLeft,
        top = centerY - 1f,
        right = stripRight,
        bottom = centerY + tileSize + 1f
    ) {
        val repeatAlpha = (tileFraction * 1.25f).coerceIn(0f, 1f)
        for (offset in -tilesEachSide..tilesEachSide) {
            if (offset == 0) continue
            val tx = centerX + offset * tileSize * tileFraction
            if (tx + tileSize < stripLeft || tx > stripRight) continue
            val mirror = snapshot.mirrorRepeat && (abs(offset) % 2 == 1)
            with(WovenClothRenderer) {
                drawWovenTile(
                    snapshot = snapshot,
                    topLeft = Offset(tx, centerY),
                    tileSize = tileSize,
                    mirrorX = mirror,
                    shimmerPhase = shimmerPhase,
                    alpha = repeatAlpha,
                    beamCenterX = beamX,
                    beamRadiusPx = beamRadius,
                    bucketOverride = TileDetailBucket.LARGE
                )
            }
        }

        // Player's exact center woven tile stays continuously in view on top!
        with(WovenClothRenderer) {
            drawWovenTile(
                snapshot = snapshot,
                topLeft = Offset(centerX, centerY),
                tileSize = tileSize,
                mirrorX = false,
                shimmerPhase = shimmerPhase,
                beamCenterX = beamX,
                beamRadiusPx = beamRadius,
                bucketOverride = TileDetailBucket.LARGE
            )
        }

        if (tileFraction > 0.6f) {
            val sheenAlpha = ((tileFraction - 0.6f) / 0.4f).coerceIn(0f, 1f)
            with(WovenClothRenderer) {
                drawMetallicSheenOverlay(
                    bandRect = Rect(stripLeft, centerY, stripRight, centerY + tileSize),
                    lightPosition = shimmerPhase,
                    alpha = sheenAlpha,
                    sheenCache = staticCache.tilingSheenCache
                )
            }
        }
    }

    // Subtle dashed gold bracket framing the player's center tile
    val bracketAlpha = ((tileFraction - 0.7f) / 0.3f).coerceIn(0f, 1f)
    if (bracketAlpha > 0f) {
        drawRect(
            color = CENTER_BRACKET_COLOR.copy(alpha = 0.85f * bracketAlpha),
            topLeft = Offset(centerX + 0.75f, centerY + 0.75f),
            size = Size(tileSize - 1.5f, tileSize - 1.5f),
            style = staticCache.bracketStroke
        )
    }
}

private fun cellCenter(loomRect: Rect, cellSize: Float, cell: GridCell): Offset {
    return Offset(
        x = loomRect.left + cell.col * cellSize + cellSize / 2f,
        y = loomRect.top + cell.row * cellSize + cellSize / 2f
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewLoomPlaying() {
    val gopuram = PuzzleCatalog.getLevel("s1_gopuram")!!
    val initial = KorvaiLoomEngine.initialState(gopuram).copy(
        paths = gopuram.canonicalSolution.mapValues { (k, v) -> if (k == SilkColor.Z) v.take(4) else v }
    )
    KorvaiTheme {
        LoomCanvas(
            state = initial,
            revealStage = RevealStage.PLAYING,
            solvedSnapshot = null,
            onBeginDrag = {},
            onStepDrag = {},
            onEndDrag = {},
            onBeatUpFinished = {},
            onTilingFinished = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewLoomRevealed() {
    val gopuram = PuzzleCatalog.getLevel("s1_gopuram")!!
    val solved = KorvaiLoomEngine.initialState(gopuram).copy(paths = gopuram.canonicalSolution)
    val snap = KorvaiLoomEngine.buildWovenSnapshot(solved)
    KorvaiTheme {
        LoomCanvas(
            state = solved,
            revealStage = RevealStage.REVEALED,
            solvedSnapshot = snap,
            onBeginDrag = {},
            onStepDrag = {},
            onEndDrag = {},
            onBeatUpFinished = {},
            onTilingFinished = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
