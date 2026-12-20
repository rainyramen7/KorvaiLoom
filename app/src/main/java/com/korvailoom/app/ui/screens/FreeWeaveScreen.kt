package com.korvailoom.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.korvailoom.app.audio.KorvaiSoundEngine
import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.engine.FreeWeaveEngine
import com.korvailoom.app.domain.engine.FreeWeaveState
import com.korvailoom.app.domain.model.CustomWeave
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.canvas.WovenBorderStrip
import com.korvailoom.app.ui.canvas.rememberShimmerPhaseState
import com.korvailoom.app.ui.share.SareeShareCardSpec
import com.korvailoom.app.ui.share.ShareSareeSheet
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.atelierParchmentBackground
import com.korvailoom.app.ui.theme.baseColor
import com.korvailoom.app.ui.theme.highlightColor
import com.korvailoom.app.ui.theme.shadowColor
import kotlin.math.floor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeWeaveScreen(
    existingWeave: CustomWeave?,
    weaverName: String,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    soundEngine: KorvaiSoundEngine?,
    backLabel: String,
    onBack: () -> Unit,
    onToggleSound: () -> Unit,
    onUpdateWeaverName: (String) -> Unit,
    onSaveCustomWeave: (title: String, snapshot: WovenSnapshot, existingId: String?) -> CustomWeave,
    onOpenPattuPetti: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var state by remember(existingWeave?.id) {
        mutableStateOf(
            if (existingWeave != null) FreeWeaveEngine.fromCustomWeave(existingWeave)
            else FreeWeaveEngine.initialState(5)
        )
    }
    var titleDraft by remember(existingWeave?.id) {
        mutableStateOf(existingWeave?.title.orEmpty())
    }
    var showSaveSheet by remember { mutableStateOf(false) }
    var justSavedWeave by remember { mutableStateOf<CustomWeave?>(null) }
    var showShareSheet by remember { mutableStateOf(false) }

    val liveSnapshot = remember(state.gridSize, state.mirrorRepeat, state.cells) {
        FreeWeaveEngine.toWovenSnapshot(state)
    }

    val shimmerPhaseState = rememberShimmerPhaseState(
        enabled = true,
        durationMillis = 5200,
        label = "freeWeaveShimmer"
    )
    val shimmerPhaseProvider = remember(shimmerPhaseState) { { shimmerPhaseState.value } }

    fun applyPaint(cell: GridCell, recordUndo: Boolean): Boolean {
        val updated = FreeWeaveEngine.paintCell(state, cell, recordUndo)
        if (updated !== state) {
            state = updated
            if (soundEnabled) soundEngine?.playShuttleTick()
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            return true
        }
        return false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .atelierParchmentBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                shape = RoundedCornerShape(20.dp),
                color = KorvaiColors.CardSurface,
                border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
            ) {
                Text(
                    text = backLabel,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "சொந்த நெசவு",
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = titleDraft.ifBlank { "Free-Weave Studio" },
                    style = MaterialTheme.typography.titleMedium,
                    color = KorvaiColors.PrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleSound,
                    shape = RoundedCornerShape(20.dp),
                    color = KorvaiColors.CardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (soundEnabled) KorvaiColors.ZariAccent.copy(alpha = 0.5f) else KorvaiColors.HairlineBorder
                    )
                ) {
                    Text(
                        text = if (soundEnabled) "♫" else "×",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (soundEnabled) KorvaiColors.ZariAccent else KorvaiColors.MutedInk,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    onClick = {
                        justSavedWeave = null
                        showSaveSheet = true
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = KorvaiColors.ZariAccent
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelMedium,
                        color = KorvaiColors.CardSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Live Tilt-Reactive Woven Border Strip Preview
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = KorvaiColors.CardSurface,
            border = BorderStroke(1.dp, KorvaiColors.HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE KARAI BORDER PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.ZariAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${state.gridSize}×${state.gridSize} · ${if (state.mirrorRepeat) "Mirrored" else "Straight"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.MutedInk,
                        maxLines = 1
                    )
                }
                WovenBorderStrip(
                    snapshot = liveSnapshot,
                    highlightCenterTile = true,
                    cacheTile = false,
                    shimmerPhaseProvider = shimmerPhaseProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }

        // Compact Mode Toggles (Grid size, Repeat mode, Horizontal Symmetry)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioTogglePill(
                label = "${state.gridSize}×${state.gridSize} Grid",
                active = state.gridSize == 6,
                onClick = {
                    val nextSize = if (state.gridSize == 5) 6 else 5
                    state = FreeWeaveEngine.resize(state, nextSize)
                }
            )
            StudioTogglePill(
                label = if (state.mirrorRepeat) "Mirrored" else "Straight",
                active = state.mirrorRepeat,
                onClick = { state = state.copy(mirrorRepeat = !state.mirrorRepeat) }
            )
            StudioTogglePill(
                label = if (state.symmetryHorizontal) "Symmetry On" else "Symmetry Off",
                active = state.symmetryHorizontal,
                onClick = { state = state.copy(symmetryHorizontal = !state.symmetryHorizontal) }
            )
        }

        // Carved Rosewood Interactive Painting Loom
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            val loomSize = min(maxWidth, maxHeight)
            FreeWeavePaintingLoom(
                state = state,
                onPaintCell = ::applyPaint,
                modifier = Modifier.size(loomSize)
            )
        }

        // Silk Dye Spool Picker (All 10 Authentic Kanchipuram Dyes)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Silk Spool · ${state.selectedColor.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = KorvaiColors.MutedInk,
                fontWeight = FontWeight.Medium
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                items(SilkColor.entries, key = { it.name }) { silk ->
                    val selected = silk == state.selectedColor
                    SilkSpoolSwatch(
                        color = silk,
                        selected = selected,
                        onClick = {
                            state = state.copy(selectedColor = silk)
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
            }
        }

        // Bottom Studio Actions: Undo · Fill · Clear · Share
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioActionPill(
                label = "Undo",
                enabled = state.undoStack.isNotEmpty(),
                onClick = { state = FreeWeaveEngine.undo(state) }
            )
            StudioActionPill(
                label = "Fill",
                enabled = true,
                onClick = {
                    state = FreeWeaveEngine.fillAll(state)
                    if (soundEnabled) soundEngine?.playShuttleTick()
                }
            )
            StudioActionPill(
                label = "Clear",
                enabled = true,
                onClick = { state = FreeWeaveEngine.clearToBase(state) }
            )
            StudioActionPill(
                label = "Share ✦",
                enabled = true,
                accent = true,
                onClick = { showShareSheet = true }
            )
        }
    }

    // Save Custom Weave Modal Sheet
    if (showSaveSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSaveSheet = false },
            sheetState = sheetState,
            containerColor = KorvaiColors.CardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "SONDHA NESAVU · SAVE TO PATTU PETTI",
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.ZariAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (justSavedWeave != null) "Folded into Pattu Petti ✓" else "Name Your Custom Motif",
                        style = MaterialTheme.typography.titleMedium,
                        color = KorvaiColors.PrimaryInk
                    )
                }

                WovenBorderStrip(
                    snapshot = liveSnapshot,
                    highlightCenterTile = true,
                    cacheTile = false,
                    shimmerPhaseProvider = shimmerPhaseProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                val saved = justSavedWeave
                if (saved == null) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { raw ->
                            titleDraft = raw.replace(Regex("[\\r\\n\\t]"), " ")
                                .take(ProgressRepository.MAX_CUSTOM_TITLE_LENGTH)
                        },
                        label = { Text("Motif name") },
                        placeholder = { Text(ProgressRepository.DEFAULT_CUSTOM_TITLE) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KorvaiColors.ZariAccent,
                            unfocusedBorderColor = KorvaiColors.HairlineBorder,
                            focusedLabelColor = KorvaiColors.ZariAccent,
                            cursorColor = KorvaiColors.ZariAccent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val persisted = onSaveCustomWeave(titleDraft, liveSnapshot, state.editingWeaveId)
                            titleDraft = persisted.title
                            state = state.copy(
                                editingWeaveId = persisted.id,
                                initialTitle = persisted.title
                            )
                            justSavedWeave = persisted
                            if (soundEnabled) soundEngine?.playBorderBloom()
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KorvaiColors.ZariAccent,
                            contentColor = KorvaiColors.CardSurface
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = if (state.editingWeaveId != null) "Update in Pattu Petti" else "Save to Pattu Petti",
                            style = MaterialTheme.typography.labelMedium,
                            color = KorvaiColors.CardSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = "“${saved.title}” is now preserved in your silk trunk in full repeating zari.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KorvaiColors.PrimaryInk
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showSaveSheet = false
                                onOpenPattuPetti()
                            },
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, KorvaiColors.HairlineBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "View in Trunk",
                                style = MaterialTheme.typography.labelMedium,
                                color = KorvaiColors.PrimaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                showSaveSheet = false
                                showShareSheet = true
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KorvaiColors.ZariAccent,
                                contentColor = KorvaiColors.CardSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Share Card ✦",
                                style = MaterialTheme.typography.labelMedium,
                                color = KorvaiColors.CardSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // 4:5 Heirloom Share Card for the current Custom Weave (3 stacked repeating bands)
    if (showShareSheet) {
        val shareChapter = remember(state.editingWeaveId, titleDraft) {
            SareeShareCardSpec.customWeaveShareChapter(
                id = state.editingWeaveId ?: "sondha_nesavu",
                title = titleDraft
            )
        }
        val shareBands = remember(liveSnapshot) {
            listOf(liveSnapshot, liveSnapshot, liveSnapshot)
        }
        val colophon = remember(liveSnapshot) {
            SareeShareCardSpec.formatCustomWeaveColophon(liveSnapshot)
        }
        ShareSareeSheet(
            saree = shareChapter,
            bands = shareBands,
            initialWeaverName = weaverName,
            onUpdateWeaverName = onUpdateWeaverName,
            onDismiss = { showShareSheet = false },
            headerEyebrow = SareeShareCardSpec.CUSTOM_WEAVE_EYEBROW,
            customColophon = colophon,
            shareButtonLabel = "Share Motif Card ✦"
        )
    }
}

@Composable
private fun FreeWeavePaintingLoom(
    state: FreeWeaveState,
    onPaintCell: (GridCell, Boolean) -> Boolean,
    modifier: Modifier = Modifier
) {
    val latestPaint by rememberUpdatedState(onPaintCell)
    val latestState by rememberUpdatedState(state)
    val gridSize = state.gridSize

    Box(
        modifier = modifier
            .pointerInput(gridSize) {
                val frameInset = size.width * 0.055f
                val boardWidth = (size.width - frameInset * 2f).coerceAtLeast(1f)
                val boardHeight = (size.height - frameInset * 2f).coerceAtLeast(1f)

                fun offsetToCell(offset: Offset): GridCell? {
                    val x = offset.x - frameInset
                    val y = offset.y - frameInset
                    if (x < 0f || y < 0f || x >= boardWidth || y >= boardHeight) return null
                    val col = floor((x / boardWidth) * gridSize).toInt().coerceIn(0, gridSize - 1)
                    val row = floor((y / boardHeight) * gridSize).toInt().coerceIn(0, gridSize - 1)
                    return GridCell(row, col)
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var recordedUndoInGesture = false
                    var lastCell = offsetToCell(down.position)
                    if (lastCell != null && latestPaint(lastCell, true)) {
                        recordedUndoInGesture = true
                    }
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val cell = offsetToCell(change.position)
                        if (cell != null && cell != lastCell) {
                            lastCell = cell
                            if (latestPaint(cell, !recordedUndoInGesture)) {
                                recordedUndoInGesture = true
                            }
                        }
                    }
                }
            }
            .drawWithCache {
                val frameInset = size.width * 0.055f
                val boardSize = size.width - frameInset * 2f
                val cellSize = boardSize / gridSize
                val rosewoodBrush = Brush.linearGradient(
                    colors = listOf(
                        KorvaiColors.RosewoodDark,
                        KorvaiColors.RosewoodLight,
                        KorvaiColors.RosewoodDark
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                val symmetryPathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                val frameTrimStroke = Stroke(width = 1.8f)
                val innerShadowStroke = Stroke(width = 2.5f)
                val boardTopLeft = Offset(frameInset, frameInset)
                val boardRectSize = Size(boardSize, boardSize)

                // Pre-bake 2x2 plain-weave micro-stitch tile into a repeating ShaderBrush (1 drawRect vs 576!)
                val stitchPx = (cellSize * 0.5f).toInt().coerceAtLeast(4)
                val stitchTile = ImageBitmap(stitchPx, stitchPx)
                val stitchDraw = CanvasDrawScope()
                val halfStitch = stitchPx * 0.5f
                val halfSize = Size(halfStitch, halfStitch)
                stitchDraw.draw(this, LayoutDirection.Ltr, Canvas(stitchTile), Size(stitchPx.toFloat(), stitchPx.toFloat())) {
                    drawRect(Color(0x24FFFAE6), Offset.Zero, halfSize)
                    drawRect(Color(0x30000000), Offset(halfStitch, 0f), halfSize)
                    drawRect(Color(0x30000000), Offset(0f, halfStitch), halfSize)
                    drawRect(Color(0x24FFFAE6), Offset(halfStitch, halfStitch), halfSize)
                }
                val microWeaveBrush = ShaderBrush(ImageShader(stitchTile, TileMode.Repeated, TileMode.Repeated))

                onDrawBehind {
                    val cur = latestState
                    // Carved rosewood outer frame
                    drawRoundRect(
                        brush = rosewoodBrush,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(22f, 22f)
                    )
                    // Fine burnished zari inlay border
                    drawRoundRect(
                        color = KorvaiColors.ZariAccent.copy(alpha = 0.55f),
                        topLeft = Offset(frameInset * 0.42f, frameInset * 0.42f),
                        size = Size(size.width - frameInset * 0.84f, size.height - frameInset * 0.84f),
                        cornerRadius = CornerRadius(15f, 15f),
                        style = frameTrimStroke
                    )

                    // Base silk cells + metallic glint highlight
                    val n = cur.gridSize
                    val cellDrawSize = Size(cellSize + 0.6f, cellSize + 0.6f)
                    for (r in 0 until n) {
                        val row = cur.cells.getOrNull(r) ?: continue
                        val y = frameInset + r * cellSize
                        for (c in 0 until n) {
                            val silk = row.getOrNull(c) ?: continue
                            val x = frameInset + c * cellSize
                            drawRect(
                                color = silk.baseColor(),
                                topLeft = Offset(x, y),
                                size = cellDrawSize
                            )
                            if (silk.isMetallic) {
                                drawRect(
                                    color = Color(0x28FFFBE0),
                                    topLeft = Offset(x, y),
                                    size = cellDrawSize
                                )
                            }
                        }
                    }

                    // Single GPU shader pass for entire plain-weave micro-stitch texture
                    drawRect(
                        brush = microWeaveBrush,
                        topLeft = boardTopLeft,
                        size = boardRectSize
                    )

                    // Draft grid lines so painting individual silk intersections feels tactile & exact
                    val lineColor = Color(0x38FFF8E8)
                    for (i in 1 until n) {
                        val pos = frameInset + i * cellSize
                        drawLine(
                            color = lineColor,
                            start = Offset(pos, frameInset),
                            end = Offset(pos, frameInset + boardSize),
                            strokeWidth = 1.2f
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(frameInset, pos),
                            end = Offset(frameInset + boardSize, pos),
                            strokeWidth = 1.2f
                        )
                    }

                    // Subtle golden vertical symmetry guide when horizontal mirror symmetry is active
                    if (cur.symmetryHorizontal) {
                        val midX = frameInset + boardSize / 2f
                        drawLine(
                            color = Color(0xC8FFF2B8),
                            start = Offset(midX, frameInset + 4f),
                            end = Offset(midX, frameInset + boardSize - 4f),
                            strokeWidth = 2.2f,
                            pathEffect = symmetryPathEffect
                        )
                    }

                    // Inner recessed shadow trim
                    drawRect(
                        color = Color(0x552B140B),
                        topLeft = boardTopLeft,
                        size = boardRectSize,
                        style = innerShadowStroke
                    )
                }
            }
    )
}

@Composable
private fun SilkSpoolSwatch(
    color: SilkColor,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ringColor = if (selected) KorvaiColors.ZariAccent else KorvaiColors.HairlineBorder
    val spoolBrush = remember(color) {
        Brush.verticalGradient(
            colors = listOf(color.highlightColor(), color.baseColor(), color.shadowColor())
        )
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = ringColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(if (selected) 4.dp else 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(spoolBrush),
            contentAlignment = Alignment.Center
        ) {
            if (color.isMetallic) {
                Text(
                    text = "✦",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFFBE6)
                )
            }
        }
    }
}

@Composable
private fun StudioTogglePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (active) KorvaiColors.ZariSoft else KorvaiColors.CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) KorvaiColors.ZariAccent.copy(alpha = 0.65f) else KorvaiColors.HairlineBorder
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) KorvaiColors.ZariAccent else KorvaiColors.PrimaryInk,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun StudioActionPill(
    label: String,
    enabled: Boolean,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        color = when {
            accent && enabled -> KorvaiColors.ZariSoft
            enabled -> KorvaiColors.CardSurface
            else -> KorvaiColors.ParchmentDeep.copy(alpha = 0.6f)
        },
        border = BorderStroke(
            1.dp,
            when {
                accent && enabled -> KorvaiColors.ZariAccent.copy(alpha = 0.55f)
                enabled -> KorvaiColors.HairlineBorder
                else -> KorvaiColors.HairlineBorder.copy(alpha = 0.5f)
            }
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                accent && enabled -> KorvaiColors.ZariAccent
                enabled -> KorvaiColors.PrimaryInk
                else -> KorvaiColors.MutedInk.copy(alpha = 0.5f)
            },
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}
