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
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.korvailoom.app.audio.KorvaiSoundEngine
import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.ui.navigation.KorvaiRoute
import com.korvailoom.app.ui.screens.FreeWeaveScreen
import com.korvailoom.app.ui.screens.HomeScreen
import com.korvailoom.app.ui.screens.LoomScreen
import com.korvailoom.app.ui.screens.PattuPettiScreen
import com.korvailoom.app.ui.screens.SareeDetailScreen
import com.korvailoom.app.ui.state.KorvaiViewModel
import com.korvailoom.app.ui.theme.KorvaiTheme

class MainActivity : ComponentActivity() {
    private var soundEngine: KorvaiSoundEngine? = null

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
        val audio = KorvaiSoundEngine(applicationContext).also { soundEngine = it }
        setContent {
            KorvaiTheme {
                val factory = remember(repository) { KorvaiViewModel.Factory(repository) }
                val vm: KorvaiViewModel = viewModel(factory = factory)
                KorvaiApp(vm, audio)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        soundEngine?.onResume()
    }

    override fun onPause() {
        soundEngine?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        soundEngine?.release()
        soundEngine = null
        super.onDestroy()
    }
}

@Composable
private fun KorvaiApp(
    viewModel: KorvaiViewModel,
    soundEngine: KorvaiSoundEngine
) {
    val route by viewModel.currentRoute.collectAsStateWithLifecycle()

    val onNavigateBack = remember(viewModel) { { viewModel.navigateBack(); Unit } }
    val onOpenLevel = remember(viewModel) { { levelId: String -> viewModel.openLevel(levelId) } }
    val onOpenSaree = remember(viewModel) { { sareeId: String -> viewModel.openSaree(sareeId) } }
    val onOpenPattuPetti = remember(viewModel) { { viewModel.openPattuPetti() } }
    val onOpenFreeWeaveFromHome = remember(viewModel) { { viewModel.openFreeWeave() } }
    val onOpenFreeWeaveFromTrunk = remember(viewModel) {
        { editId: String? -> viewModel.openFreeWeave(editWeaveId = editId, returnToPattuPetti = true) }
    }
    val onViewCompletedSaree = remember(viewModel) {
        { sareeId: String -> viewModel.openSaree(sareeId, startInFullSaree = true) }
    }
    val onUpdateWeaverName = remember(viewModel) {
        { name: String -> viewModel.onUpdateWeaverName(name) }
    }

    BackHandler(enabled = route !is KorvaiRoute.Home, onBack = onNavigateBack)

    Crossfade(
        targetState = route,
        animationSpec = tween(durationMillis = 220),
        label = "korvaiRoute"
    ) { targetRoute ->
        when (targetRoute) {
            is KorvaiRoute.Home -> {
                val progress by viewModel.progress.collectAsStateWithLifecycle()
                HomeScreen(
                    progress = progress,
                    onContinueWeaving = onOpenLevel,
                    onOpenSaree = onOpenSaree,
                    onOpenPattuPetti = onOpenPattuPetti,
                    onOpenFreeWeave = onOpenFreeWeaveFromHome
                )
            }
            is KorvaiRoute.SareeDetail -> {
                val progress by viewModel.progress.collectAsStateWithLifecycle()
                val saree = remember(targetRoute.sareeId) {
                    PuzzleCatalog.getSaree(targetRoute.sareeId) ?: PuzzleCatalog.sarees.first()
                }
                SareeDetailScreen(
                    saree = saree,
                    progress = progress,
                    startInFullSaree = targetRoute.startInFullSaree,
                    onBack = onNavigateBack,
                    onOpenLevel = onOpenLevel,
                    onOpenPattuPetti = onOpenPattuPetti,
                    onOpenNextSaree = onOpenSaree,
                    onUpdateWeaverName = onUpdateWeaverName
                )
            }
            is KorvaiRoute.Loom -> {
                val activeLoom by viewModel.loomUi.collectAsStateWithLifecycle()
                val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
                val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
                val loom = activeLoom
                if (loom != null) {
                    LoomScreen(
                        uiState = loom,
                        hapticsEnabled = hapticsEnabled,
                        soundEnabled = soundEnabled,
                        soundEngine = soundEngine,
                        onBack = onNavigateBack,
                        onBeginDrag = viewModel::onBeginDrag,
                        onStepDrag = viewModel::onStepDrag,
                        onEndDrag = viewModel::onEndDrag,
                        onBeatUpFinished = viewModel::onBeatUpFinished,
                        onTilingFinished = viewModel::onTilingFinished,
                        onUndo = viewModel::onUndo,
                        onHint = viewModel::onHint,
                        onReset = viewModel::onReset,
                        onToggleHaptics = viewModel::onToggleHaptics,
                        onToggleSound = viewModel::onToggleSound,
                        onWeaveAgain = viewModel::onWeaveAgain,
                        onNextBand = onOpenLevel,
                        onViewCompletedSaree = onViewCompletedSaree
                    )
                }
            }
            is KorvaiRoute.PattuPetti -> {
                val progress by viewModel.progress.collectAsStateWithLifecycle()
                PattuPettiScreen(
                    progress = progress,
                    onBack = onNavigateBack,
                    onOpenLevel = onOpenLevel,
                    onOpenSaree = onViewCompletedSaree,
                    onUpdateWeaverName = onUpdateWeaverName,
                    onOpenFreeWeave = onOpenFreeWeaveFromTrunk,
                    onDeleteCustomWeave = viewModel::deleteCustomWeave
                )
            }
            is KorvaiRoute.FreeWeave -> {
                val progress by viewModel.progress.collectAsStateWithLifecycle()
                val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
                val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
                val existing = remember(targetRoute.editWeaveId, progress.customWeaves) {
                    targetRoute.editWeaveId?.let { id ->
                        progress.customWeaves.firstOrNull { it.id == id }
                    }
                }
                FreeWeaveScreen(
                    existingWeave = existing,
                    weaverName = progress.weaverName,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    soundEngine = soundEngine,
                    backLabel = if (targetRoute.returnToPattuPetti) "← Trunk" else "← Studio",
                    onBack = onNavigateBack,
                    onToggleSound = viewModel::onToggleSound,
                    onUpdateWeaverName = onUpdateWeaverName,
                    onSaveCustomWeave = viewModel::saveCustomWeave,
                    onOpenPattuPetti = onOpenPattuPetti
                )
            }
        }
    }
}
