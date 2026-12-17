package com.korvailoom.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.korvailoom.app.data.UserProgress
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.model.LoomLevel
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.canvas.StackedSareePreview
import com.korvailoom.app.ui.canvas.WovenBorderStrip
import com.korvailoom.app.ui.canvas.rememberShimmerPhaseState
import com.korvailoom.app.ui.share.ShareSareeSheet
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.atelierParchmentBackground

@Composable
fun SareeDetailScreen(
    saree: SareeChapter,
    progress: UserProgress,
    startInFullSaree: Boolean = false,
    onBack: () -> Unit,
    onOpenLevel: (String) -> Unit,
    onOpenPattuPetti: () -> Unit = {},
    onOpenNextSaree: (String) -> Unit = {},
    onUpdateWeaverName: (String) -> Unit = {}
) {
    val bandSnapshots = remember(saree.id, progress.solvedWeaves) {
        saree.bands.map { progress.solvedWeaves[it.id] }
    }
    val completedCount = remember(bandSnapshots) {
        bandSnapshots.count { it != null }
    }
    val isComplete = completedCount == saree.bands.size
    val nextSaree = remember(saree.index) {
        PuzzleCatalog.sarees.getOrNull(saree.index + 1)
    }
    var admireFullSaree by rememberSaveable(saree.id, startInFullSaree) {
        mutableStateOf(startInFullSaree && isComplete)
    }
    var showShareSheet by remember(saree.id) { mutableStateOf(false) }

    // Single shared shimmer clock for all woven strips / full saree showcase on this screen
    val shimmerPhaseState = rememberShimmerPhaseState(
        enabled = completedCount > 0,
        durationMillis = 4800,
        label = "sareeDetailShimmer"
    )
    val shimmerPhaseProvider = remember(shimmerPhaseState) { { shimmerPhaseState.value } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .atelierParchmentBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Calm Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = RoundedCornerShape(20.dp),
                color = KorvaiColors.CardSurface,
                border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
            ) {
                Text(
                    text = "← Studio",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = saree.tamilName,
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = saree.englishName,
                    style = MaterialTheme.typography.titleMedium,
                    color = KorvaiColors.PrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            if (isComplete) {
                Surface(
                    onClick = { admireFullSaree = !admireFullSaree },
                    shape = RoundedCornerShape(20.dp),
                    color = if (admireFullSaree) KorvaiColors.ZariAccent else KorvaiColors.ZariSoft,
                    border = BorderStroke(1.dp, KorvaiColors.ZariAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (admireFullSaree) "Bands" else "Full Saree ✦",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (admireFullSaree) KorvaiColors.CardSurface else KorvaiColors.ZariAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            } else {
                Text(
                    text = "$completedCount / 5",
                    style = MaterialTheme.typography.labelMedium,
                    color = KorvaiColors.MutedInk,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        if (admireFullSaree && isComplete) {
            // Seamless 5-band full Kanchipuram Saree showcase
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KorvaiColors.RosewoodDark,
                    border = BorderStroke(2.dp, KorvaiColors.ZariAccent.copy(alpha = 0.55f)),
                    shadowElevation = 3.dp
                ) {
                    StackedSareePreview(
                        bands = bandSnapshots,
                        shimmerPhaseProvider = shimmerPhaseProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KorvaiColors.CardSurface,
                    border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${saree.tamilName} · ${saree.englishName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = KorvaiColors.PrimaryInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "All five bands woven by hand on the korvai loom and folded into your Pattu Petti.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = { showShareSheet = true },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KorvaiColors.ZariAccent,
                                contentColor = KorvaiColors.CardSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Share Saree Card ✦",
                                style = MaterialTheme.typography.labelMedium,
                                color = KorvaiColors.CardSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                        ) {
                            OutlinedButton(
                                onClick = onOpenPattuPetti,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, KorvaiColors.ZariAccent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "Pattu Petti",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KorvaiColors.ZariAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (nextSaree != null) {
                                OutlinedButton(
                                    onClick = { onOpenNextSaree(nextSaree.id) },
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
                                ) {
                                    Text(
                                        text = "Next Saree →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KorvaiColors.PrimaryInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Weave each band in order to build this Kanchipuram saree—your exact woven threads repeat along every strip.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                itemsIndexed(saree.bands, key = { _, band -> band.id }) { idx, band ->
                    val solvedSnap = bandSnapshots[idx]
                    val unlocked = idx == 0 || bandSnapshots[idx - 1] != null
                    SareeBandCard(
                        band = band,
                        bandNumber = idx + 1,
                        solvedSnapshot = solvedSnap,
                        unlocked = unlocked,
                        shimmerPhaseProvider = shimmerPhaseProvider,
                        onClick = { if (unlocked) onOpenLevel(band.id) }
                    )
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }

    if (showShareSheet && isComplete) {
        val completedBands = remember(bandSnapshots) { bandSnapshots.filterNotNull() }
        ShareSareeSheet(
            saree = saree,
            bands = completedBands,
            initialWeaverName = progress.weaverName,
            onUpdateWeaverName = onUpdateWeaverName,
            onDismiss = { showShareSheet = false }
        )
    }
}

@Composable
private fun SareeBandCard(
    band: LoomLevel,
    bandNumber: Int,
    solvedSnapshot: WovenSnapshot?,
    unlocked: Boolean,
    shimmerPhaseProvider: () -> Float,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = unlocked,
        shape = RoundedCornerShape(14.dp),
        color = KorvaiColors.CardSurface,
        border = BorderStroke(
            width = if (unlocked && solvedSnapshot == null) 1.5.dp else 1.dp,
            color = if (unlocked && solvedSnapshot == null) KorvaiColors.ZariAccent.copy(alpha = 0.7f)
            else KorvaiColors.HairlineBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BAND $bandNumber OF 5 · ${band.tamilName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) KorvaiColors.ZariAccent else KorvaiColors.MutedInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = band.englishName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unlocked) KorvaiColors.PrimaryInk else KorvaiColors.MutedInk
                    )
                }

                val badgeText = when {
                    solvedSnapshot != null -> "Woven ✓"
                    unlocked -> "Weave →"
                    else -> "Band ${bandNumber - 1} first"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        solvedSnapshot != null -> KorvaiColors.ZariSoft
                        unlocked -> KorvaiColors.ZariAccent
                        else -> KorvaiColors.ParchmentDeep
                    }
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            solvedSnapshot != null -> KorvaiColors.ZariAccent
                            unlocked -> KorvaiColors.CardSurface
                            else -> KorvaiColors.MutedInk
                        },
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (solvedSnapshot != null) {
                WovenBorderStrip(
                    snapshot = solvedSnapshot,
                    shimmerPhaseProvider = shimmerPhaseProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KorvaiColors.KhadiPlaceholder),
                    contentAlignment = Alignment.Center
                ) {
                    val detail = remember(band.id) {
                        buildString {
                            append("${band.gridSize}×${band.gridSize} loom")
                            if (band.crossings.isNotEmpty()) {
                                append(" · ${band.crossings.size} korvai ${if (band.crossings.size == 1) "crossing" else "crossings"}")
                            }
                            if (band.mirrorRepeat) append(" · mirrored repeat")
                        }
                    }
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.MutedInk
                    )
                }
            }
        }
    }
}
