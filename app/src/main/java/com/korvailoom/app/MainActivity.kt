package com.korvailoom.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.ui.navigation.KorvaiRoute
import com.korvailoom.app.ui.screens.HomeScreen
import com.korvailoom.app.ui.screens.LoomScreen
import com.korvailoom.app.ui.screens.PattuPettiScreen
import com.korvailoom.app.ui.screens.SareeDetailScreen
import com.korvailoom.app.ui.state.KorvaiViewModel
import com.korvailoom.app.ui.theme.KorvaiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        val repository = ProgressRepository.create(applicationContext)
        setContent {
            KorvaiTheme {
                val vm: KorvaiViewModel = viewModel(factory = KorvaiViewModel.Factory(repository))
                KorvaiApp(vm)
            }
        }
    }
}

@Composable
private fun KorvaiApp(viewModel: KorvaiViewModel) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val route by viewModel.currentRoute.collectAsStateWithLifecycle()
    val loomUi by viewModel.loomUi.collectAsStateWithLifecycle()

    BackHandler(enabled = route !is KorvaiRoute.Home) {
        viewModel.navigateBack()
    }

    Crossfade(
        targetState = route,
        animationSpec = tween(durationMillis = 220),
        label = "korvaiRoute"
    ) { targetRoute ->
        when (targetRoute) {
            is KorvaiRoute.Home -> {
                HomeScreen(
                    progress = progress,
                    onContinueWeaving = { levelId -> viewModel.openLevel(levelId) },
                    onOpenSaree = { sareeId -> viewModel.openSaree(sareeId) },
                    onOpenPattuPetti = { viewModel.openPattuPetti() }
                )
            }
            is KorvaiRoute.SareeDetail -> {
                val saree = PuzzleCatalog.getSaree(targetRoute.sareeId) ?: PuzzleCatalog.sarees.first()
                SareeDetailScreen(
                    saree = saree,
                    progress = progress,
                    startInFullSaree = targetRoute.startInFullSaree,
                    onBack = { viewModel.navigateBack() },
                    onOpenLevel = { levelId -> viewModel.openLevel(levelId) },
                    onOpenPattuPetti = { viewModel.openPattuPetti() },
                    onOpenNextSaree = { nextSareeId -> viewModel.openSaree(nextSareeId) }
                )
            }
            is KorvaiRoute.Loom -> {
                val activeLoom = loomUi
                if (activeLoom != null) {
                    LoomScreen(
                        uiState = activeLoom,
                        hapticsEnabled = progress.hapticsEnabled,
                        onBack = { viewModel.navigateBack() },
                        onBeginDrag = viewModel::onBeginDrag,
                        onStepDrag = viewModel::onStepDrag,
                        onEndDrag = viewModel::onEndDrag,
                        onBeatUpFinished = viewModel::onBeatUpFinished,
                        onTilingFinished = viewModel::onTilingFinished,
                        onUndo = viewModel::onUndo,
                        onHint = viewModel::onHint,
                        onReset = viewModel::onReset,
                        onToggleHaptics = viewModel::onToggleHaptics,
                        onWeaveAgain = viewModel::onWeaveAgain,
                        onNextBand = { nextId -> viewModel.openLevel(nextId) },
                        onViewCompletedSaree = { sareeId ->
                            viewModel.openSaree(sareeId, startInFullSaree = true)
                        }
                    )
                }
            }
            is KorvaiRoute.PattuPetti -> {
                PattuPettiScreen(
                    progress = progress,
                    onBack = { viewModel.navigateBack() },
                    onOpenLevel = { levelId -> viewModel.openLevel(levelId) },
                    onOpenSaree = { sareeId -> viewModel.openSaree(sareeId) }
                )
            }
        }
    }
}
