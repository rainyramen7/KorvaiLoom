package com.korvailoom.app.ui.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.data.UserProgress
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.engine.HintEngine
import com.korvailoom.app.domain.engine.KorvaiLoomEngine
import com.korvailoom.app.domain.model.CustomWeave
import com.korvailoom.app.domain.model.GridCell
import com.korvailoom.app.domain.model.LoomState
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenSnapshot
import java.util.UUID
import com.korvailoom.app.ui.canvas.RevealStage
import com.korvailoom.app.ui.navigation.KorvaiRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LoomUiState(
    val loomState: LoomState,
    val revealStage: RevealStage = RevealStage.PLAYING,
    val solvedSnapshot: WovenSnapshot? = null,
    val isLastBandOfSaree: Boolean = false,
    val nextLevelId: String? = null
)

class KorvaiViewModel(
    private val repository: ProgressRepository
) : ViewModel() {

    val progress: StateFlow<UserProgress> = repository.progressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserProgress()
    )

    val hapticsEnabled: StateFlow<Boolean> = progress
        .map { it.hapticsEnabled }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true
        )

    val soundEnabled: StateFlow<Boolean> = progress
        .map { it.soundEnabled }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true
        )

    private val _currentRoute = MutableStateFlow<KorvaiRoute>(KorvaiRoute.Home)
    val currentRoute: StateFlow<KorvaiRoute> = _currentRoute.asStateFlow()

    private val _loomUi = MutableStateFlow<LoomUiState?>(null)
    val loomUi: StateFlow<LoomUiState?> = _loomUi.asStateFlow()

    private var preDragPaths: Map<SilkColor, List<GridCell>>? = null

    fun openHome() {
        _currentRoute.value = KorvaiRoute.Home
    }

    fun openSaree(sareeId: String, startInFullSaree: Boolean = false) {
        if (PuzzleCatalog.getSaree(sareeId) == null) return
        _currentRoute.value = KorvaiRoute.SareeDetail(
            sareeId = sareeId,
            startInFullSaree = startInFullSaree
        )
        viewModelScope.launch { repository.setLastActiveSaree(sareeId) }
    }

    fun openLevel(levelId: String) {
        val level = PuzzleCatalog.getLevel(levelId) ?: return
        val next = PuzzleCatalog.nextLevelInSaree(levelId)
        _loomUi.value = LoomUiState(
            loomState = KorvaiLoomEngine.initialState(level),
            revealStage = RevealStage.PLAYING,
            solvedSnapshot = null,
            isLastBandOfSaree = next == null,
            nextLevelId = next?.id
        )
        preDragPaths = null
        _currentRoute.value = KorvaiRoute.Loom(levelId)
        viewModelScope.launch { repository.setLastActiveSaree(level.sareeId) }
    }

    fun openPattuPetti() {
        _currentRoute.value = KorvaiRoute.PattuPetti
    }

    fun openFreeWeave(editWeaveId: String? = null, returnToPattuPetti: Boolean = false) {
        _currentRoute.value = KorvaiRoute.FreeWeave(
            editWeaveId = editWeaveId,
            returnToPattuPetti = returnToPattuPetti
        )
    }

    fun navigateBack(): Boolean {
        return when (val route = _currentRoute.value) {
            is KorvaiRoute.Home -> false
            is KorvaiRoute.PattuPetti -> {
                _currentRoute.value = KorvaiRoute.Home
                true
            }
            is KorvaiRoute.FreeWeave -> {
                _currentRoute.value = if (route.returnToPattuPetti) {
                    KorvaiRoute.PattuPetti
                } else {
                    KorvaiRoute.Home
                }
                true
            }
            is KorvaiRoute.SareeDetail -> {
                _currentRoute.value = KorvaiRoute.Home
                true
            }
            is KorvaiRoute.Loom -> {
                val level = PuzzleCatalog.getLevel(route.levelId)
                _currentRoute.value = if (level != null) {
                    KorvaiRoute.SareeDetail(level.sareeId)
                } else {
                    KorvaiRoute.Home
                }
                true
            }
        }
    }

    fun onBeginDrag(cell: GridCell) {
        val current = _loomUi.value ?: return
        if (current.revealStage != RevealStage.PLAYING) return
        preDragPaths = current.loomState.paths
        val updated = KorvaiLoomEngine.beginDrag(current.loomState, cell)
        if (updated == current.loomState) return
        _loomUi.value = current.copy(loomState = updated)
    }

    fun onStepDrag(cell: GridCell) {
        val current = _loomUi.value ?: return
        if (current.revealStage != RevealStage.PLAYING) return
        val updated = KorvaiLoomEngine.stepDrag(current.loomState, cell)
        if (updated == current.loomState) return
        checkSolveAndUpdate(current, updated)
    }

    fun onEndDrag() {
        val current = _loomUi.value ?: return
        val pre = preDragPaths
        preDragPaths = null
        if (current.revealStage != RevealStage.PLAYING || pre == null) return
        val finalized = KorvaiLoomEngine.endDrag(current.loomState, pre)
        if (finalized == current.loomState) return
        _loomUi.value = current.copy(loomState = finalized)
    }

    fun onBeatUpFinished() {
        val current = _loomUi.value ?: return
        if (current.revealStage == RevealStage.BEAT_UP) {
            _loomUi.value = current.copy(revealStage = RevealStage.TILING)
        }
    }

    fun onTilingFinished() {
        val current = _loomUi.value ?: return
        if (current.revealStage == RevealStage.TILING) {
            _loomUi.value = current.copy(revealStage = RevealStage.REVEALED)
        }
    }

    fun onUndo() {
        val current = _loomUi.value ?: return
        if (current.revealStage != RevealStage.PLAYING) return
        val undone = KorvaiLoomEngine.undo(current.loomState)
        if (undone == current.loomState) return
        _loomUi.value = current.copy(loomState = undone)
    }

    fun onHint() {
        val current = _loomUi.value ?: return
        if (current.revealStage != RevealStage.PLAYING) return
        val (hintedState, hintedColor) = HintEngine.applyHint(current.loomState)
        if (hintedColor == null) return
        checkSolveAndUpdate(current, hintedState)
    }

    fun onReset() {
        val current = _loomUi.value ?: return
        if (current.revealStage != RevealStage.PLAYING) return
        val resetState = KorvaiLoomEngine.reset(current.loomState)
        if (resetState == current.loomState) return
        _loomUi.value = current.copy(loomState = resetState)
    }

    fun onWeaveAgain() {
        val current = _loomUi.value ?: return
        val level = current.loomState.level
        preDragPaths = null
        _loomUi.value = current.copy(
            loomState = KorvaiLoomEngine.initialState(level),
            revealStage = RevealStage.PLAYING,
            solvedSnapshot = null
        )
    }

    fun onToggleHaptics() {
        val next = !progress.value.hapticsEnabled
        viewModelScope.launch { repository.setHapticsEnabled(next) }
    }

    fun onToggleSound() {
        val next = !progress.value.soundEnabled
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun onUpdateWeaverName(name: String) {
        viewModelScope.launch { repository.setWeaverName(name) }
    }

    fun saveCustomWeave(
        title: String,
        snapshot: WovenSnapshot,
        existingId: String? = null
    ): CustomWeave {
        val cleaned = title.trim().take(ProgressRepository.MAX_CUSTOM_TITLE_LENGTH)
            .ifEmpty { ProgressRepository.DEFAULT_CUSTOM_TITLE }
        val weave = CustomWeave(
            id = existingId ?: "cw_${UUID.randomUUID().toString().take(8)}",
            title = cleaned,
            snapshot = snapshot,
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch { repository.saveCustomWeave(weave) }
        return weave
    }

    fun deleteCustomWeave(id: String) {
        viewModelScope.launch { repository.deleteCustomWeave(id) }
    }

    private fun checkSolveAndUpdate(current: LoomUiState, updated: LoomState) {
        if (KorvaiLoomEngine.isSolved(updated)) {
            val snapshot = KorvaiLoomEngine.buildWovenSnapshot(updated)
            val pre = preDragPaths
            preDragPaths = null
            val finalized = if (pre != null) KorvaiLoomEngine.endDrag(updated, pre) else updated
            _loomUi.value = current.copy(
                loomState = finalized,
                revealStage = RevealStage.BEAT_UP,
                solvedSnapshot = snapshot
            )
            if (snapshot != null) {
                viewModelScope.launch {
                    repository.saveSolvedWeave(updated.level.id, snapshot)
                }
            }
        } else {
            _loomUi.value = current.copy(loomState = updated)
        }
    }

    class Factory(private val repository: ProgressRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KorvaiViewModel(repository) as T
        }
    }
}
