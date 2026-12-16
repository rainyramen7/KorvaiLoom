package com.korvailoom.app.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.engine.KorvaiLoomEngine
import com.korvailoom.app.domain.model.Axis
import com.korvailoom.app.domain.model.GridCell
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
    val beatProgress = remember(state.level.id) { Animatable(0f) }
    val tileProgress = remember(state.level.id) { Animatable(0f) }

    val latestBegin by rememberUpdatedState(onBeginDrag)
    val latestStep by rememberUpdatedState(onStepDrag)
    val latestEnd by rememberUpdatedState(onEndDrag)
    val latestBeatDone by rememberUpdatedState(onBeatUpFinished)
    val latestTileDone by rememberUpdatedState(onTilingFinished)

    LaunchedEffect(revealStage, state.level.id) {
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

    val infiniteTransition = rememberInfiniteTransition(label = "loomPulse")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loomShimmer"
    )

    val gridSize = state.level.gridSize

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(state.level.id, gridSize, revealStage) {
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
    ) {
        val geom = LoomGeometry.compute(
            canvasWidthPx = size.width,
            canvasHeightPx = size.height,
            density = density
        )

        if (revealStage == RevealStage.PLAYING || revealStage == RevealStage.BEAT_UP) {
            drawPlayingOrBeatUp(
                state = state,
                geom = geom,
                beatFraction = if (revealStage == RevealStage.BEAT_UP) beatProgress.value else 0f,
                solvedSnapshot = solvedSnapshot,
                shimmerPhase = shimmerPhase
            )
        } else if (solvedSnapshot != null) {
            drawContinuousTilingReveal(
                snapshot = solvedSnapshot,
                geom = geom,
                tileFraction = if (revealStage == RevealStage.REVEALED) 1f else tileProgress.value,
                shimmerPhase = shimmerPhase
            )
        }
    }
}

private fun DrawScope.drawRosewoodFrame(
    loomRect: Rect,
    frameThickness: Float,
    gridSize: Int,
    alpha: Float = 1f
) {
    val outerLeft = loomRect.left - frameThickness
    val outerTop = loomRect.top - frameThickness
    val outerW = loomRect.width + frameThickness * 2f
    val outerH = loomRect.height + frameThickness * 2f
    val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

    // Soft studio drop shadow
    drawRoundRect(
        color = Color(0x302B140B).copy(alpha = 0.24f * alpha),
        topLeft = Offset(outerLeft + 2.dp.toPx(), outerTop + 5.dp.toPx()),
        size = Size(outerW, outerH),
        cornerRadius = corner
    )

    // Carved rosewood frame gradient
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                KorvaiColors.RosewoodLight.copy(alpha = alpha),
                KorvaiColors.RosewoodMid.copy(alpha = alpha),
                KorvaiColors.RosewoodDark.copy(alpha = alpha)
            ),
            start = Offset(outerLeft, outerTop),
            end = Offset(outerLeft + outerW, outerTop + outerH)
        ),
        topLeft = Offset(outerLeft, outerTop),
        size = Size(outerW, outerH),
        cornerRadius = corner
    )

    // Inner bevel highlight
    drawRoundRect(
        color = Color(0x38FFF1CC).copy(alpha = 0.22f * alpha),
        topLeft = Offset(outerLeft + 1.dp.toPx(), outerTop + 1.dp.toPx()),
        size = Size(outerW - 2.dp.toPx(), outerH - 2.dp.toPx()),
        cornerRadius = corner,
        style = Stroke(width = 1.dp.toPx())
    )

    // Four brass corner inlays
    val inset = frameThickness * 0.48f
    val pinRadius = (frameThickness * 0.16f).coerceIn(2.5.dp.toPx(), 4.2.dp.toPx())
    val corners = listOf(
        Offset(outerLeft + inset, outerTop + inset),
        Offset(outerLeft + outerW - inset, outerTop + inset),
        Offset(outerLeft + inset, outerTop + outerH - inset),
        Offset(outerLeft + outerW - inset, outerTop + outerH - inset)
    )
    for (pin in corners) {
        drawCircle(
            color = KorvaiColors.ZariBright.copy(alpha = alpha),
            radius = pinRadius,
            center = pin
        )
    }

    // Weaver's reed draft tick marks along top and left rosewood rails
    val cellSize = loomRect.width / gridSize
    val tickColor = Color(0x99F5EFE3).copy(alpha = 0.55f * alpha)
    val tickLen = frameThickness * 0.34f
    for (i in 0 until gridSize) {
        val cx = loomRect.left + i * cellSize + cellSize / 2f
        val cy = loomRect.top + i * cellSize + cellSize / 2f
        drawLine(
            color = tickColor,
            start = Offset(cx, outerTop + frameThickness * 0.34f),
            end = Offset(cx, outerTop + frameThickness * 0.34f + tickLen),
            strokeWidth = 1.2.dp.toPx()
        )
        drawLine(
            color = tickColor,
            start = Offset(outerLeft + frameThickness * 0.34f, cy),
            end = Offset(outerLeft + frameThickness * 0.34f + tickLen, cy),
            strokeWidth = 1.2.dp.toPx()
        )
    }
}

private fun DrawScope.drawPlayingOrBeatUp(
    state: LoomState,
    geom: LoomGeometry,
    beatFraction: Float,
    solvedSnapshot: WovenSnapshot?,
    shimmerPhase: Float
) {
    val loomRect = geom.loomRect
    val frameThickness = geom.frameThickness
    val level = state.level
    val n = level.gridSize
    val cellSize = loomRect.width / n

    drawRosewoodFrame(loomRect = loomRect, frameThickness = frameThickness, gridSize = n)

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
            drawLine(KorvaiColors.WarpGuide, Offset(gx, loomRect.top), Offset(gx, loomRect.bottom), 1.dp.toPx())
            drawLine(KorvaiColors.WarpGuide, Offset(loomRect.left, gy), Offset(loomRect.right, gy), 1.dp.toPx())
        }

        // Subtle dyed cell fill beneath occupied normal cells
        for ((color, path) in state.paths) {
            for (cell in path) {
                if (cell in level.crossings) continue
                drawRect(
                    color = color.shadowColor().copy(alpha = 0.45f),
                    topLeft = Offset(loomRect.left + cell.col * cellSize + 1.5f, loomRect.top + cell.row * cellSize + 1.5f),
                    size = Size(cellSize - 3f, cellSize - 3f)
                )
            }
        }

        // Carved wooden Korvai Crossing heddle bridge markers
        for (crossing in level.crossings) {
            drawCrossingBridgeBase(loomRect, cellSize, crossing)
        }

        // Draw silk paths in two passes so at Korvai Crossings vertical warp threads pass OVER horizontal weft!
        val strokeWidth = cellSize * 0.42f
        drawAllSilkPaths(
            state = state,
            loomRect = loomRect,
            cellSize = cellSize,
            strokeWidth = strokeWidth,
            shimmerPhase = shimmerPhase
        )

        // Draw carved silk shuttles (endpoints)
        for ((color, pair) in level.endpoints) {
            val complete = KorvaiLoomEngine.isPathComplete(level, color, state.paths[color].orEmpty())
            val isActive = state.activeColor == color
            for (ep in listOf(pair.first, pair.second)) {
                drawShuttleEndpoint(
                    center = cellCenter(loomRect, cellSize, ep),
                    cellSize = cellSize,
                    color = color,
                    complete = complete,
                    isActive = isActive,
                    shimmerPhase = shimmerPhase
                )
            }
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

        // Descending carved rosewood reed bar
        val reedH = geom.reedHeight
        val reedLeft = loomRect.left - frameThickness * 1.15f
        val reedW = loomRect.width + frameThickness * 2.3f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    KorvaiColors.RosewoodDark,
                    KorvaiColors.RosewoodLight,
                    KorvaiColors.RosewoodMid,
                    KorvaiColors.RosewoodDark
                ),
                startY = beatY - reedH / 2f,
                endY = beatY + reedH / 2f
            ),
            topLeft = Offset(reedLeft, beatY - reedH / 2f),
            size = Size(reedW, reedH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawLine(
            color = Color(0xAAFFF4C2),
            start = Offset(reedLeft + 6.dp.toPx(), beatY + reedH * 0.42f),
            end = Offset(reedLeft + reedW - 6.dp.toPx(), beatY + reedH * 0.42f),
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

private fun DrawScope.drawCrossingBridgeBase(
    loomRect: Rect,
    cellSize: Float,
    cell: GridCell
) {
    val left = loomRect.left + cell.col * cellSize
    val top = loomRect.top + cell.row * cellSize
    val pad = cellSize * 0.1f

    // Subtle carved heddle recess
    drawRoundRect(
        color = Color(0xFF311E14),
        topLeft = Offset(left + pad, top + pad),
        size = Size(cellSize - pad * 2f, cellSize - pad * 2f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawRoundRect(
        color = Color(0x80D6A332),
        topLeft = Offset(left + pad, top + pad),
        size = Size(cellSize - pad * 2f, cellSize - pad * 2f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Subtle horizontal/vertical wood bridge guide rails
    val cx = left + cellSize / 2f
    val cy = top + cellSize / 2f
    val railColor = Color(0x45F0C75E)
    drawLine(railColor, Offset(left + pad * 1.4f, cy), Offset(left + cellSize - pad * 1.4f, cy), 1.dp.toPx())
    drawLine(railColor, Offset(cx, top + pad * 1.4f), Offset(cx, top + cellSize - pad * 1.4f), 1.dp.toPx())
}

private fun DrawScope.drawAllSilkPaths(
    state: LoomState,
    loomRect: Rect,
    cellSize: Float,
    strokeWidth: Float,
    shimmerPhase: Float
) {
    val crossings = state.level.crossings

    // Pass 1: Draw complete continuous paths first (horizontal strands + normal paths)
    for ((color, path) in state.paths) {
        if (path.size < 2) continue
        drawBraidedRibbon(
            pts = path.map { cellCenter(loomRect, cellSize, it) },
            color = color,
            strokeWidth = strokeWidth,
            shimmerPhase = shimmerPhase
        )
    }

    // Pass 2: Over-draw vertical warp segments through Korvai Crossings so warp visually floats OVER weft!
    if (crossings.isNotEmpty()) {
        for ((color, path) in state.paths) {
            if (path.size < 2) continue
            for (i in path.indices) {
                val cell = path[i]
                if (cell !in crossings) continue
                val axis = KorvaiLoomEngine.axisAtIndex(path, i)
                if (axis != Axis.VERTICAL) continue

                val cCenter = cellCenter(loomRect, cellSize, cell)
                val topPt = Offset(cCenter.x, cCenter.y - cellSize * 0.52f)
                val botPt = Offset(cCenter.x, cCenter.y + cellSize * 0.52f)

                // Woven cast shadow across the underlying horizontal weft thread
                drawLine(
                    color = Color(0x88000000),
                    start = Offset(cCenter.x, cCenter.y - strokeWidth * 0.65f),
                    end = Offset(cCenter.x, cCenter.y + strokeWidth * 0.65f),
                    strokeWidth = strokeWidth + 6f,
                    cap = StrokeCap.Butt
                )
                drawBraidedRibbon(
                    pts = listOf(topPt, botPt),
                    color = color,
                    strokeWidth = strokeWidth,
                    shimmerPhase = shimmerPhase,
                    cap = StrokeCap.Butt
                )
            }
        }
    }
}

private fun DrawScope.drawBraidedRibbon(
    pts: List<Offset>,
    color: SilkColor,
    strokeWidth: Float,
    shimmerPhase: Float,
    cap: StrokeCap = StrokeCap.Round
) {
    if (pts.size < 2) return
    val path = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) {
            lineTo(pts[i].x, pts[i].y)
        }
    }

    // Cast shadow onto loom bed
    drawPath(
        path = Path().apply {
            moveTo(pts.first().x, pts.first().y + 2.5f)
            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y + 2.5f)
        },
        color = Color(0x66000000),
        style = Stroke(width = strokeWidth + 2f, cap = cap, join = StrokeJoin.Round)
    )

    // Outer dark silk twist rim
    drawPath(
        path = path,
        color = color.shadowColor(),
        style = Stroke(width = strokeWidth + 2.5f, cap = cap, join = StrokeJoin.Round)
    )

    // Main dyed silk body
    drawPath(
        path = path,
        color = color.baseColor(),
        style = Stroke(width = strokeWidth * 0.84f, cap = cap, join = StrokeJoin.Round)
    )

    // Fine braided ply specular sheen
    val dashPhase = -shimmerPhase * 42f
    drawPath(
        path = path,
        color = color.highlightColor().copy(alpha = if (color.isMetallic) 0.9f else 0.72f),
        style = Stroke(
            width = if (color.isMetallic) strokeWidth * 0.28f else strokeWidth * 0.19f,
            cap = cap,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f), phase = dashPhase)
        )
    )
}

private fun DrawScope.drawShuttleEndpoint(
    center: Offset,
    cellSize: Float,
    color: SilkColor,
    complete: Boolean,
    isActive: Boolean,
    shimmerPhase: Float
) {
    val radius = cellSize * 0.34f

    if (!complete || isActive) {
        val pulse = ((sin(shimmerPhase * 2f * PI * 2.0) + 1.0) * 0.5).toFloat()
        drawCircle(
            color = color.highlightColor().copy(alpha = 0.14f + pulse * 0.22f),
            radius = radius + 3.dp.toPx() + pulse * 2.5.dp.toPx(),
            center = center
        )
    }

    // Shuttle drop shadow
    drawCircle(
        color = Color(0x55000000),
        radius = radius + 1f,
        center = Offset(center.x, center.y + 2f)
    )

    // Dyed silk spool body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.highlightColor(), color.baseColor(), color.shadowColor()),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )

    // Burnished rim
    drawCircle(
        color = if (complete) Color(0xFFFFF4BD) else color.highlightColor(),
        radius = radius,
        center = center,
        style = Stroke(width = if (complete) 2.dp.toPx() else 1.4.dp.toPx())
    )

    // Carved rosewood eyelet center
    drawCircle(
        color = KorvaiColors.RosewoodDark,
        radius = radius * 0.31f,
        center = center
    )
}

private fun DrawScope.drawContinuousTilingReveal(
    snapshot: WovenSnapshot,
    geom: LoomGeometry,
    tileFraction: Float,
    shimmerPhase: Float
) {
    val loomRect = geom.loomRect
    val frameThickness = geom.frameThickness
    // Fade the rosewood frame out gently as the woven cloth unrolls into a saree border
    val frameAlpha = (1f - tileFraction * 1.6f).coerceIn(0f, 1f)
    if (frameAlpha > 0.01f) {
        drawRosewoodFrame(
            loomRect = loomRect,
            frameThickness = frameThickness,
            gridSize = snapshot.gridSize,
            alpha = frameAlpha
        )
    }

    val startSize = loomRect.width
    val endTileSize = (size.width * 0.31f).coerceIn(72.dp.toPx(), size.height * 0.44f)
    val tileSize = startSize + (endTileSize - startSize) * tileFraction
    val centerX = (size.width - tileSize) / 2f
    val centerY = (size.height - tileSize) / 2f

    val stripLeft = 4.dp.toPx()
    val stripRight = size.width - 4.dp.toPx()
    val stripWidth = (stripRight - stripLeft).coerceAtLeast(1f)

    // Fade in upper/lower matching saree silk extensions & burnished zari selvedge piping
    val selvedgeAlpha = ((tileFraction - 0.22f) / 0.78f).coerceIn(0f, 1f)
    if (selvedgeAlpha > 0f) {
        val topSilk = snapshot.cells.firstOrNull()?.firstOrNull()?.primary ?: SilkColor.C
        val botSilk = snapshot.cells.lastOrNull()?.lastOrNull()?.primary ?: SilkColor.P
        val extH = (tileSize * 0.34f).coerceIn(18.dp.toPx(), 42.dp.toPx())
        val pipingH = (tileSize * 0.075f).coerceIn(3.dp.toPx(), 6.dp.toPx())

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

        val zariBrush = Brush.horizontalGradient(
            colors = listOf(
                SilkColor.Z.shadowColor().copy(alpha = selvedgeAlpha),
                SilkColor.Z.highlightColor().copy(alpha = selvedgeAlpha),
                SilkColor.Z.baseColor().copy(alpha = selvedgeAlpha),
                SilkColor.Z.highlightColor().copy(alpha = selvedgeAlpha),
                SilkColor.Z.shadowColor().copy(alpha = selvedgeAlpha)
            ),
            startX = stripLeft,
            endX = stripRight
        )
        drawRect(
            brush = zariBrush,
            topLeft = Offset(stripLeft, centerY - pipingH),
            size = Size(stripWidth, pipingH)
        )
        drawRect(
            brush = zariBrush,
            topLeft = Offset(stripLeft, centerY + tileSize),
            size = Size(stripWidth, pipingH)
        )
    }

    // Clip to border strip and smoothly unfurl identical/mirrored repeats of YOUR exact tile!
    val tilesEachSide = ceil((stripWidth / 2f) / endTileSize).toInt() + 1
    clipRect(
        left = stripLeft,
        top = centerY - 1f,
        right = stripRight,
        bottom = centerY + tileSize + 1f
    ) {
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
                    alpha = (tileFraction * 1.25f).coerceIn(0f, 1f)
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
                shimmerPhase = shimmerPhase
            )
        }

        if (tileFraction > 0.6f) {
            val sweepX = stripLeft - 80f + shimmerPhase * (stripWidth + 160f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0x36FFF8D2), Color.Transparent),
                    start = Offset(sweepX - 55f, centerY),
                    end = Offset(sweepX + 55f, centerY + tileSize)
                ),
                topLeft = Offset(stripLeft, centerY),
                size = Size(stripWidth, tileSize)
            )
        }
    }

    // Subtle dashed gold bracket framing the player's center tile
    val bracketAlpha = ((tileFraction - 0.7f) / 0.3f).coerceIn(0f, 1f)
    if (bracketAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF0A8).copy(alpha = 0.85f * bracketAlpha),
            topLeft = Offset(centerX + 0.75f, centerY + 0.75f),
            size = Size(tileSize - 1.5f, tileSize - 1.5f),
            style = Stroke(
                width = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f))
            )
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
