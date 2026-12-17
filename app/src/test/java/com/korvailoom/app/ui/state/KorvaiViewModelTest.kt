package com.korvailoom.app.ui.state

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.engine.FreeWeaveEngine
import com.korvailoom.app.ui.canvas.RevealStage
import com.korvailoom.app.ui.navigation.KorvaiRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class KorvaiViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createRepo(scope: TestScope, name: String): ProgressRepository {
        val ds = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.root, "$name.preferences_pb") }
        )
        return ProgressRepository(ds)
    }

    @Test
    fun test_completing_band_triggers_beat_up_and_persists_weave() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_complete")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        val level = PuzzleCatalog.sarees.first().bands.first()
        vm.openLevel(level.id)
        advanceUntilIdle()

        assertEquals(KorvaiRoute.Loom(level.id), vm.currentRoute.value)
        assertEquals(RevealStage.PLAYING, vm.loomUi.value!!.revealStage)

        // Replay canonical paths through ViewModel drag API
        for ((_, path) in level.canonicalSolution) {
            vm.onBeginDrag(path.first())
            for (i in 1 until path.size) {
                vm.onStepDrag(path[i])
            }
            vm.onEndDrag()
        }
        advanceUntilIdle()

        val ui = vm.loomUi.value!!
        assertEquals(RevealStage.BEAT_UP, ui.revealStage)
        assertNotNull(ui.solvedSnapshot)

        vm.onBeatUpFinished()
        assertEquals(RevealStage.TILING, vm.loomUi.value!!.revealStage)
        vm.onTilingFinished()
        assertEquals(RevealStage.REVEALED, vm.loomUi.value!!.revealStage)

        // Saved into progress and unlocked Band 1
        assertEquals(ui.solvedSnapshot, vm.progress.value.solvedWeaves[level.id])
        assertTrue(vm.progress.value.isBandUnlocked(PuzzleCatalog.sarees.first(), 1))
    }

    @Test
    fun test_hint_applies_one_thread_and_solves_last_thread() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_hint")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        val level = PuzzleCatalog.getLevel("s1_gopuram")!!
        vm.openLevel(level.id)
        advanceUntilIdle()

        // Apply hint once per silk color — last hint completes the loom
        repeat(level.endpoints.size) {
            vm.onHint()
        }
        advanceUntilIdle()

        assertEquals(RevealStage.BEAT_UP, vm.loomUi.value!!.revealStage)
        assertNotNull(vm.progress.value.solvedWeaves[level.id])
    }

    @Test
    fun test_weave_again_resets_solved_loom_without_erasing_saved_progress() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_again")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        val level = PuzzleCatalog.getLevel("s1_kattam")!!
        vm.openLevel(level.id)
        repeat(level.endpoints.size) { vm.onHint() }
        advanceUntilIdle()
        assertNotNull(vm.progress.value.solvedWeaves[level.id])

        vm.onWeaveAgain()
        advanceUntilIdle()

        val ui = vm.loomUi.value!!
        assertEquals(RevealStage.PLAYING, ui.revealStage)
        assertTrue(ui.loomState.paths.values.all { it.isEmpty() })
        // Saved progress must remain intact!
        assertNotNull(vm.progress.value.solvedWeaves[level.id])
    }

    @Test
    fun test_back_navigation_hierarchy() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_nav")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        assertEquals(KorvaiRoute.Home, vm.currentRoute.value)
        assertFalse(vm.navigateBack())

        vm.openLevel("s1_kattam")
        assertEquals(KorvaiRoute.Loom("s1_kattam"), vm.currentRoute.value)

        assertTrue(vm.navigateBack())
        assertEquals(KorvaiRoute.SareeDetail("kovil_kattam"), vm.currentRoute.value)

        assertTrue(vm.navigateBack())
        assertEquals(KorvaiRoute.Home, vm.currentRoute.value)

        vm.openPattuPetti()
        assertEquals(KorvaiRoute.PattuPetti, vm.currentRoute.value)
        assertTrue(vm.navigateBack())
        assertEquals(KorvaiRoute.Home, vm.currentRoute.value)
    }

    @Test
    fun test_open_completed_saree_starts_in_full_saree_mode() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_full_saree")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        vm.openSaree("kovil_kattam", startInFullSaree = true)
        assertEquals(
            KorvaiRoute.SareeDetail(sareeId = "kovil_kattam", startInFullSaree = true),
            vm.currentRoute.value
        )

        vm.openSaree("mangala_vairam")
        assertEquals(
            KorvaiRoute.SareeDetail(sareeId = "mangala_vairam", startInFullSaree = false),
            vm.currentRoute.value
        )
    }

    @Test
    fun test_haptics_toggle_updates_haptics_state_flow() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_haptics")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.hapticsEnabled.value)
        vm.onToggleHaptics()
        advanceUntilIdle()
        assertFalse(vm.hapticsEnabled.value)
        vm.onToggleHaptics()
        advanceUntilIdle()
        assertTrue(vm.hapticsEnabled.value)
    }

    @Test
    fun test_sound_toggle_and_free_weave_navigation_and_crud() = runTest(testDispatcher) {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repo = createRepo(dsScope, "vm_free_weave")
        val vm = KorvaiViewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.soundEnabled.value)
        vm.onToggleSound()
        advanceUntilIdle()
        assertFalse(vm.soundEnabled.value)

        // Free-Weave from Home navigates back to Home
        vm.openFreeWeave()
        assertEquals(KorvaiRoute.FreeWeave(), vm.currentRoute.value)
        assertTrue(vm.navigateBack())
        assertEquals(KorvaiRoute.Home, vm.currentRoute.value)

        // Save custom weave and verify persistence
        val snap = FreeWeaveEngine.toWovenSnapshot(FreeWeaveEngine.initialState(5))
        val saved = vm.saveCustomWeave("My Peacock Motif", snap)
        advanceUntilIdle()
        assertEquals(1, vm.progress.value.customWeaves.size)
        assertEquals(saved.id, vm.progress.value.customWeaves.first().id)

        // Updating existing custom weave preserves id and updates title (blank falls back to default)
        val updated = vm.saveCustomWeave("   ", snap.copy(mirrorRepeat = true), existingId = saved.id)
        advanceUntilIdle()
        assertEquals(saved.id, updated.id)
        assertEquals(ProgressRepository.DEFAULT_CUSTOM_TITLE, updated.title)
        assertEquals(1, vm.progress.value.customWeaves.size)
        assertTrue(vm.progress.value.customWeaves.first().snapshot.mirrorRepeat)

        // Editing from PattuPetti returns to PattuPetti on back
        vm.openFreeWeave(editWeaveId = saved.id, returnToPattuPetti = true)
        assertEquals(KorvaiRoute.FreeWeave(saved.id, returnToPattuPetti = true), vm.currentRoute.value)
        assertTrue(vm.navigateBack())
        assertEquals(KorvaiRoute.PattuPetti, vm.currentRoute.value)

        // Deleting removes custom weave
        vm.deleteCustomWeave(saved.id)
        advanceUntilIdle()
        assertTrue(vm.progress.value.customWeaves.isEmpty())
    }
}
