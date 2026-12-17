package com.korvailoom.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PattuPettiScreen(
    progress: UserProgress,
    onBack: () -> Unit,
    onOpenLevel: (String) -> Unit,
    onOpenSaree: (String) -> Unit,
    onUpdateWeaverName: (String) -> Unit = {}
) {
    val completedSarees = remember(progress.solvedWeaves) {
        PuzzleCatalog.sarees.filter { progress.isSareeComplete(it) }
    }
    val wovenBands = remember(progress.solvedWeaves) {
        PuzzleCatalog.allLevels.mapNotNull { level ->
            val snap = progress.solvedWeaves[level.id] ?: return@mapNotNull null
            level to snap
        }
    }

    // Single shared shimmer clock for all woven sarees, border strips, and swatch sheet
    val shimmerPhaseState = rememberShimmerPhaseState(
        enabled = wovenBands.isNotEmpty(),
        durationMillis = 5000,
        label = "pattuPettiShimmer"
    )
    val shimmerPhaseProvider = remember(shimmerPhaseState) { { shimmerPhaseState.value } }

    var inspected by remember { mutableStateOf<Pair<LoomLevel, WovenSnapshot>?>(null) }
    var sharingSaree by remember { mutableStateOf<SareeChapter?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .atelierParchmentBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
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
                    text = "பட்டுப் பெட்டி",
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Pattu Petti",
                    style = MaterialTheme.typography.titleMedium,
                    color = KorvaiColors.PrimaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = "${wovenBands.size} / ${PuzzleCatalog.allLevels.size}",
                style = MaterialTheme.typography.labelMedium,
                color = KorvaiColors.MutedInk,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        if (wovenBands.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = KorvaiColors.CardSurface,
                    border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Your Silk Trunk Awaits",
                            style = MaterialTheme.typography.titleMedium,
                            color = KorvaiColors.PrimaryInk
                        )
                        Text(
                            text = "Every border you weave on the loom is folded here in full repeating silk and zari, exactly as you wove it.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onBack,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KorvaiColors.ZariAccent,
                                contentColor = KorvaiColors.CardSurface
                            )
                        ) {
                            Text(
                                text = "Return to Loom",
                                style = MaterialTheme.typography.labelMedium,
                                color = KorvaiColors.CardSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (completedSarees.isNotEmpty()) {
                    item {
                        Text(
                            text = "Completed Sarees",
                            style = MaterialTheme.typography.titleMedium,
                            color = KorvaiColors.PrimaryInk
                        )
                    }
                    items(completedSarees, key = { "saree_${it.id}" }) { saree ->
                        Surface(
                            onClick = { onOpenSaree(saree.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = KorvaiColors.CardSurface,
                            border = BorderStroke(1.dp, KorvaiColors.ZariAccent.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = saree.tamilName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KorvaiColors.ZariAccent,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = saree.englishName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KorvaiColors.PrimaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = { sharingSaree = saree },
                                        shape = RoundedCornerShape(18.dp),
                                        color = KorvaiColors.ZariSoft,
                                        border = BorderStroke(1.dp, KorvaiColors.ZariAccent.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "Share ✦",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KorvaiColors.ZariAccent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                val sareeBands = remember(saree.id, progress.solvedWeaves) {
                                    saree.bands.map { progress.solvedWeaves[it.id] }
                                }
                                StackedSareePreview(
                                    bands = sareeBands,
                                    shimmerPhaseProvider = shimmerPhaseProvider,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Woven Borders (${wovenBands.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = KorvaiColors.PrimaryInk,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(wovenBands, key = { it.first.id }) { pair ->
                    val (level, snapshot) = pair
                    val sareeName = remember(level.sareeId) {
                        PuzzleCatalog.getSaree(level.sareeId)?.englishName.orEmpty()
                    }
                    Surface(
                        onClick = { inspected = pair },
                        shape = RoundedCornerShape(14.dp),
                        color = KorvaiColors.CardSurface,
                        border = BorderStroke(1.dp, KorvaiColors.HairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${level.tamilName} · ${level.englishName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KorvaiColors.PrimaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$sareeName · Band ${level.bandIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KorvaiColors.MutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Inspect",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KorvaiColors.ZariAccent,
                                    maxLines = 1
                                )
                            }

                            WovenBorderStrip(
                                snapshot = snapshot,
                                shimmerPhaseProvider = shimmerPhaseProvider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    // Swatch Inspection Modal Sheet
    inspected?.let { (level, snapshot) ->
        ModalBottomSheet(
            onDismissRequest = { inspected = null },
            containerColor = KorvaiColors.CardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = level.tamilName,
                        style = MaterialTheme.typography.titleSmall,
                        color = KorvaiColors.ZariAccent
                    )
                    Text(
                        text = level.englishName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = KorvaiColors.PrimaryInk
                    )
                }

                WovenBorderStrip(
                    snapshot = snapshot,
                    highlightCenterTile = true,
                    shimmerPhaseProvider = shimmerPhaseProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Text(
                    text = "Dashed frame highlights your exact ${snapshot.gridSize}×${snapshot.gridSize} weave repeated along the border.",
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.MutedInk
                )

                Text(
                    text = level.heritageNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KorvaiColors.PrimaryInk
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            inspected = null
                            onOpenLevel(level.id)
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KorvaiColors.ZariAccent,
                            contentColor = KorvaiColors.CardSurface
                        )
                    ) {
                        Text(
                            text = "Weave Again",
                            style = MaterialTheme.typography.labelMedium,
                            color = KorvaiColors.CardSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    // Heirloom Share Card Modal Sheet
    sharingSaree?.let { saree ->
        val sareeBands = remember(saree.id, progress.solvedWeaves) {
            saree.bands.mapNotNull { progress.solvedWeaves[it.id] }
        }
        if (sareeBands.size == saree.bands.size) {
            ShareSareeSheet(
                saree = saree,
                bands = sareeBands,
                initialWeaverName = progress.weaverName,
                onUpdateWeaverName = onUpdateWeaverName,
                onDismiss = { sharingSaree = null }
            )
        }
    }
}
