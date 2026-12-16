package com.korvailoom.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.model.SilkColor
import com.korvailoom.app.domain.model.WovenCell
import com.korvailoom.app.domain.model.WovenSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProgressRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleSnapshot(): WovenSnapshot = WovenSnapshot(
        gridSize = 5,
        mirrorRepeat = false,
        cells = List(5) { List(5) { WovenCell(SilkColor.Z) } }
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun test_repository_persists_weaves_and_preferences() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dsScope,
            produceFile = { File(tempFolder.root, "test_prefs.preferences_pb") }
        )
        val repo = ProgressRepository(dataStore)

        val initial = repo.progressFlow.first()
        assertTrue(initial.solvedWeaves.isEmpty())
        assertEquals(PuzzleCatalog.sarees.first().id, initial.lastActiveSareeId)
        assertTrue(initial.hapticsEnabled)

        val snap = sampleSnapshot()
        repo.saveSolvedWeave("s1_kattam", snap)
        repo.setLastActiveSaree("korvai_mudichu")
        repo.setHapticsEnabled(false)

        val updated = repo.progressFlow.first()
        assertEquals(snap, updated.solvedWeaves["s1_kattam"])
        assertEquals("korvai_mudichu", updated.lastActiveSareeId)
        assertFalse(updated.hapticsEnabled)

        // Inject corrupt entry into DataStore and verify repository safely skips it without crashing
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("weave_s1_rekku")] = "5|0|CORRUPT_DATA"
        }
        val afterCorrupt = repo.progressFlow.first()
        assertEquals(snap, afterCorrupt.solvedWeaves["s1_kattam"])
        assertFalse("s1_rekku" in afterCorrupt.solvedWeaves)
    }

    @Test
    fun test_band_unlock_rules_open_sarees_sequential_bands() {
        val emptyProgress = UserProgress()
        // Band 0 is unlocked across ALL 4 sarees from the start
        for (saree in PuzzleCatalog.sarees) {
            assertTrue("Band 0 should be unlocked for ${saree.id}", emptyProgress.isBandUnlocked(saree, 0))
            assertFalse("Band 1 should be locked until Band 0 woven", emptyProgress.isBandUnlocked(saree, 1))
        }

        val s1 = PuzzleCatalog.sarees[0]
        val withBand0 = emptyProgress.copy(
            solvedWeaves = mapOf(s1.bands[0].id to sampleSnapshot())
        )
        assertTrue(withBand0.isBandUnlocked(s1, 0))
        assertTrue(withBand0.isBandUnlocked(s1, 1))
        assertFalse(withBand0.isBandUnlocked(s1, 2))
        assertEquals(1, withBand0.completedBandCount(s1))
        assertFalse(withBand0.isSareeComplete(s1))
    }
}
