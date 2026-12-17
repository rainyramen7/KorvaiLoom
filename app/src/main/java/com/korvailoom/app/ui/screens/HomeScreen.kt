package com.korvailoom.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korvailoom.app.data.UserProgress
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.model.LoomVolume
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.canvas.StackedSareePreview
import com.korvailoom.app.ui.canvas.rememberShimmerPhaseState
import com.korvailoom.app.ui.theme.KorvaiColors
import com.korvailoom.app.ui.theme.atelierParchmentBackground

@Composable
fun HomeScreen(
    progress: UserProgress,
    onContinueWeaving: (String) -> Unit,
    onOpenSaree: (String) -> Unit,
    onOpenPattuPetti: () -> Unit,
    onOpenFreeWeave: () -> Unit = {}
) {
    val activeSaree = remember(progress.lastActiveSareeId) {
        PuzzleCatalog.getSaree(progress.lastActiveSareeId) ?: PuzzleCatalog.sarees.first()
    }
    val nextBand = remember(activeSaree.id, progress.solvedWeaves) {
        activeSaree.bands[progress.nextPlayableBand(activeSaree)]
    }
    val totalSolved = progress.solvedWeaves.size
    val totalBands = PuzzleCatalog.allLevels.size

    // Single shared shimmer clock for all saree previews on HomeScreen; idle when 0 bands woven
    val shimmerPhaseState = rememberShimmerPhaseState(
        enabled = totalSolved > 0,
        durationMillis = 5600,
        label = "homeSareeShimmer"
    )
    val shimmerPhaseProvider = remember(shimmerPhaseState) { { shimmerPhaseState.value } }

    // Volume filter: null = All (10), or a specific LoomVolume
    var selectedVolumeOrdinal by rememberSaveable { mutableStateOf(-1) }
    val selectedVolume = if (selectedVolumeOrdinal in LoomVolume.entries.indices) {
        LoomVolume.entries[selectedVolumeOrdinal]
    } else null
    val visibleVolumes = remember(selectedVolume) {
        if (selectedVolume != null) listOf(selectedVolume) else LoomVolume.entries
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .atelierParchmentBackground()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Studio Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "கோர்வை",
                        style = MaterialTheme.typography.titleSmall,
                        color = KorvaiColors.ZariAccent,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Korvai Loom",
                        style = MaterialTheme.typography.displaySmall,
                        color = KorvaiColors.PrimaryInk
                    )
                }

                Surface(
                    onClick = onOpenPattuPetti,
                    shape = RoundedCornerShape(22.dp),
                    color = KorvaiColors.CardSurface,
                    border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(KorvaiColors.ZariAccent)
                        )
                        Column {
                            Text(
                                text = "Pattu Petti",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (totalSolved == 0 && progress.customWeaves.isNotEmpty()) {
                                    "${progress.customWeaves.size} custom"
                                } else {
                                    "$totalSolved / $totalBands woven"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Active Saree Hero Card
        item {
            ActiveSareeHeroCard(
                saree = activeSaree,
                solvedWeaves = progress.solvedWeaves,
                nextBandName = "${nextBand.tamilName} · ${nextBand.englishName}",
                shimmerPhaseProvider = shimmerPhaseProvider,
                onContinue = { onContinueWeaving(nextBand.id) },
                onInspectSaree = { onOpenSaree(activeSaree.id) }
            )
        }

        // Sondha Nesavu · Free-Weave Studio Entry Card
        item {
            FreeWeaveStudioCard(
                savedCount = progress.customWeaves.size,
                onOpen = onOpenFreeWeave
            )
        }

        // Section Label + Volume Filter Strip
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kanchipuram Sarees",
                        style = MaterialTheme.typography.titleMedium,
                        color = KorvaiColors.PrimaryInk
                    )
                    Text(
                        text = "10 looms · 3 volumes",
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.MutedInk
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        VolumeFilterPill(
                            label = "All (10)",
                            selected = selectedVolume == null,
                            onClick = { selectedVolumeOrdinal = -1 }
                        )
                    }
                    items(LoomVolume.entries, key = { it.name }) { volume ->
                        val count = PuzzleCatalog.sareesByVolume[volume]?.size ?: 0
                        VolumeFilterPill(
                            label = "${volume.shortLabel} ($count)",
                            selected = selectedVolume == volume,
                            onClick = { selectedVolumeOrdinal = volume.ordinal }
                        )
                    }
                }
            }
        }

        // Volume-grouped Saree Collection Cards
        for (volume in visibleVolumes) {
            val volumeSarees = PuzzleCatalog.sareesByVolume[volume].orEmpty()
            item(key = "vol_header_${volume.name}") {
                VolumeSectionHeader(volume = volume)
            }
            items(volumeSarees, key = { it.id }) { saree ->
                SareeCollectionCard(
                    saree = saree,
                    solvedWeaves = progress.solvedWeaves,
                    isActive = saree.id == activeSaree.id,
                    shimmerPhaseProvider = shimmerPhaseProvider,
                    onClick = { onOpenSaree(saree.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun FreeWeaveStudioCard(
    savedCount: Int,
    onOpen: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = KorvaiColors.CardSurface,
        border = BorderStroke(1.dp, KorvaiColors.ZariAccent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "சொந்த நெசவு · FREE-WEAVE STUDIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Weave Your Own Border",
                    style = MaterialTheme.typography.titleMedium,
                    color = KorvaiColors.PrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (savedCount > 0) {
                        "All 10 silk dyes · $savedCount saved in Pattu Petti"
                    } else {
                        "Paint custom motifs in all 10 silk dyes & zari"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.MutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KorvaiColors.ZariSoft,
                border = BorderStroke(1.dp, KorvaiColors.ZariAccent.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Open →",
                    style = MaterialTheme.typography.labelMedium,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveSareeHeroCard(
    saree: SareeChapter,
    solvedWeaves: Map<String, WovenSnapshot>,
    nextBandName: String,
    shimmerPhaseProvider: () -> Float,
    onContinue: () -> Unit,
    onInspectSaree: () -> Unit
) {
    val bandSnapshots = remember(saree.id, solvedWeaves) {
        saree.bands.map { solvedWeaves[it.id] }
    }
    val completedCount = remember(bandSnapshots) {
        bandSnapshots.count { it != null }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = KorvaiColors.CardSurface,
        border = BorderStroke(1.dp, KorvaiColors.HairlineBorder),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ON THE LOOM · ${saree.tamilName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.ZariAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = saree.englishName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = KorvaiColors.PrimaryInk
                    )
                }
                Text(
                    text = "$completedCount / ${saree.bands.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KorvaiColors.MutedInk
                )
            }

            // Live 5-band growing Kanchipuram saree preview
            StackedSareePreview(
                bands = bandSnapshots,
                shimmerPhaseProvider = shimmerPhaseProvider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onInspectSaree)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (completedCount == saree.bands.size) "Saree complete" else "Next band",
                        style = MaterialTheme.typography.labelSmall,
                        color = KorvaiColors.MutedInk
                    )
                    Text(
                        text = nextBandName,
                        style = MaterialTheme.typography.labelMedium,
                        color = KorvaiColors.PrimaryInk
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KorvaiColors.ZariAccent,
                        contentColor = KorvaiColors.CardSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (completedCount == 0) "Start Weaving" else "Continue",
                        style = MaterialTheme.typography.labelMedium,
                        color = KorvaiColors.CardSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SareeCollectionCard(
    saree: SareeChapter,
    solvedWeaves: Map<String, WovenSnapshot>,
    isActive: Boolean,
    shimmerPhaseProvider: () -> Float,
    onClick: () -> Unit
) {
    val bandSnapshots = remember(saree.id, solvedWeaves) {
        saree.bands.map { solvedWeaves[it.id] }
    }
    val completed = remember(bandSnapshots) {
        bandSnapshots.count { it != null }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = KorvaiColors.CardSurface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) KorvaiColors.ZariAccent.copy(alpha = 0.65f) else KorvaiColors.HairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StackedSareePreview(
                bands = bandSnapshots,
                compact = true,
                shimmerPhaseProvider = shimmerPhaseProvider,
                modifier = Modifier
                    .size(width = 70.dp, height = 74.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = saree.tamilName,
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = saree.englishName,
                    style = MaterialTheme.typography.titleMedium,
                    color = KorvaiColors.PrimaryInk
                )
                Text(
                    text = saree.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.MutedInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bandSnapshots.forEach { snap ->
                        val woven = snap != null
                        Box(
                            modifier = Modifier
                                .size(if (woven) 8.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (woven) KorvaiColors.ZariAccent
                                    else KorvaiColors.HairlineBorder
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (completed == saree.bands.size) "Complete ✦" else "$completed of 5",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completed == saree.bands.size) KorvaiColors.ZariAccent else KorvaiColors.MutedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumeFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) KorvaiColors.ZariAccent else KorvaiColors.CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) KorvaiColors.ZariAccent else KorvaiColors.HairlineBorder
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) KorvaiColors.CardSurface else KorvaiColors.PrimaryInk,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun VolumeSectionHeader(volume: LoomVolume) {
    val numeral = when (volume) {
        LoomVolume.FOUNDATIONS -> "VOLUME I"
        LoomVolume.INTERLACE -> "VOLUME II"
        LoomVolume.HEIRLOOM -> "VOLUME III"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$numeral · ${volume.tamilName}",
                style = MaterialTheme.typography.labelSmall,
                color = KorvaiColors.ZariAccent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = volume.englishName,
                style = MaterialTheme.typography.titleSmall,
                color = KorvaiColors.PrimaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = volume.difficultyLabel,
            style = MaterialTheme.typography.labelSmall,
            color = KorvaiColors.MutedInk,
            maxLines = 1
        )
    }
}
