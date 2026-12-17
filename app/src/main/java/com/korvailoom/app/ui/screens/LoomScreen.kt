package com.korvailoom.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.korvailoom.app.audio.KorvaiSoundEngine
import com.korvailoom.app.domain.engine.KorvaiLoomEngine
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.ui.canvas.LoomCanvas
import com.korvailoom.app.ui.canvas.RevealStage
import com.korvailoom.app.ui.state.LoomUiState
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.atelierParchmentBackground

@Composable
fun LoomScreen(
    uiState: LoomUiState,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean = true,
    soundEngine: KorvaiSoundEngine? = null,
    onBack: () -> Unit,
    onBeginDrag: (GridCell) -> Unit,
    onStepDrag: (GridCell) -> Unit,
    onEndDrag: () -> Unit,
    onBeatUpFinished: () -> Unit,
    onTilingFinished: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onReset: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleSound: () -> Unit = {},
    onWeaveAgain: () -> Unit,
    onNextBand: (String) -> Unit,
    onViewCompletedSaree: (String) -> Unit
) {
    val level = uiState.loomState.level
    val haptics = LocalHapticFeedback.current

    val completedShuttles = remember(level.id, uiState.loomState.paths) {
        level.endpoints.keys.count { color ->
            KorvaiLoomEngine.isPathComplete(level, color, uiState.loomState.paths[color].orEmpty())
        }
    }
    val totalPathSteps = remember(uiState.loomState.paths) {
        uiState.loomState.paths.values.sumOf { it.size }
    }
    val hasAnyPath = totalPathSteps > 0
    var lastCompletedCount by remember(level.id) { mutableIntStateOf(0) }
    var lastPathSteps by remember(level.id) { mutableIntStateOf(0) }

    // Tactile haptic + subtle Carnatic Mohanam chime when a silk shuttle locks
    LaunchedEffect(completedShuttles) {
        if (completedShuttles > lastCompletedCount && uiState.revealStage == RevealStage.PLAYING) {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (soundEnabled) {
                soundEngine?.playShuttleConnect(completedShuttles - 1)
            }
        }
        lastCompletedCount = completedShuttles
    }

    // Soft wooden shuttle glide tick as silk steps into a new cell
    LaunchedEffect(totalPathSteps) {
        if (totalPathSteps > lastPathSteps && uiState.revealStage == RevealStage.PLAYING && uiState.loomState.activeColor != null) {
            if (soundEnabled) {
                soundEngine?.playShuttleTick()
            }
        }
        lastPathSteps = totalPathSteps
    }

    // Wooden reed beat-up thud + Mohanam border bloom chord on solve reveal
    LaunchedEffect(uiState.revealStage) {
        when (uiState.revealStage) {
            RevealStage.BEAT_UP -> {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (soundEnabled) soundEngine?.playReedBeatUp()
            }
            RevealStage.TILING -> {
                if (soundEnabled) soundEngine?.playBorderBloom()
            }
            else -> Unit
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .atelierParchmentBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Calm Top Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                        text = "← Saree",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = level.tamilName,
                        style = MaterialTheme.typography.titleSmall,
                        color = KorvaiColors.ZariAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = level.englishName,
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
                        onClick = onToggleHaptics,
                        shape = RoundedCornerShape(20.dp),
                        color = KorvaiColors.CardSurface,
                        border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
                    ) {
                        Text(
                            text = if (hapticsEnabled) "Tactile" else "Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hapticsEnabled) KorvaiColors.PrimaryInk else KorvaiColors.MutedInk,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Band X of 5 dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) { idx ->
                    val isCurrent = idx == level.bandIndex
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) KorvaiColors.ZariAccent
                                else KorvaiColors.HairlineBorder
                            )
                    )
                }
            }

            if (level.crossings.isNotEmpty() && uiState.revealStage == RevealStage.PLAYING) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Crossings weave straight through—vertical warp floats over horizontal weft",
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.MutedInk,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Centerpiece: Single continuous Loom -> Beat-Up -> 1-to-1 Repeating Border Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val squareSize = min(maxWidth, maxHeight)
            LoomCanvas(
                state = uiState.loomState,
                revealStage = uiState.revealStage,
                solvedSnapshot = uiState.solvedSnapshot,
                onBeginDrag = onBeginDrag,
                onStepDrag = onStepDrag,
                onEndDrag = onEndDrag,
                onBeatUpFinished = onBeatUpFinished,
                onTilingFinished = onTilingFinished,
                modifier = Modifier.size(squareSize)
            )
        }

        // Bottom Area: Controls cross-fade cleanly into Cultural Heritage Card upon reveal
        AnimatedContent(
            targetState = uiState.revealStage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "bottomLoomControls"
        ) { stage ->
            when (stage) {
                RevealStage.PLAYING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "$completedShuttles of ${level.endpoints.size} silk shuttles connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = KorvaiColors.MutedInk
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                        ) {
                            LoomActionPill(
                                label = "Undo",
                                enabled = uiState.loomState.undoStack.isNotEmpty(),
                                onClick = onUndo
                            )
                            LoomActionPill(
                                label = "Hint",
                                enabled = true,
                                accent = true,
                                onClick = onHint
                            )
                            LoomActionPill(
                                label = "Reset",
                                enabled = hasAnyPath,
                                onClick = onReset
                            )
                        }
                    }
                }

                RevealStage.BEAT_UP, RevealStage.TILING -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (stage == RevealStage.BEAT_UP) {
                                "Tightening the weave…"
                            } else {
                                "Repeating your exact weave along the karai border…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = KorvaiColors.ZariAccent,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                RevealStage.REVEALED -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KorvaiColors.CardSurface,
                        border = BorderStroke(1.dp, KorvaiColors.HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BAND ${level.bandIndex + 1} OF 5 · WOVEN ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KorvaiColors.ZariAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (level.mirrorRepeat) "Mirrored karai repeat" else "Karai border repeat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KorvaiColors.MutedInk
                                )
                            }

                            Text(
                                text = level.heritageNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = KorvaiColors.PrimaryInk
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = onWeaveAgain) {
                                    Text(
                                        text = "Weave Again",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KorvaiColors.MutedInk
                                    )
                                }

                                Button(
                                    onClick = {
                                        val nextId = uiState.nextLevelId
                                        if (nextId != null) onNextBand(nextId)
                                        else onViewCompletedSaree(level.sareeId)
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KorvaiColors.ZariAccent,
                                        contentColor = KorvaiColors.CardSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = if (uiState.isLastBandOfSaree) "View Completed Saree ✦" else "Next Band →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KorvaiColors.CardSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoomActionPill(
    label: String,
    enabled: Boolean,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(22.dp),
        color = when {
            accent && enabled -> KorvaiColors.ZariSoft
            enabled -> KorvaiColors.CardSurface
            else -> KorvaiColors.ParchmentDeep.copy(alpha = 0.6f)
        },
        border = BorderStroke(
            1.dp,
            when {
                accent && enabled -> KorvaiColors.ZariAccent.copy(alpha = 0.5f)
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
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
        )
    }
}
