package com.korvailoom.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.model.CustomWeave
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
import org.junit.Assert.assertSame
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
        repo.setWeaverName("  Ganesh  ")

        val updated = repo.progressFlow.first()
        assertEquals(snap, updated.solvedWeaves["s1_kattam"])
        assertEquals("korvai_mudichu", updated.lastActiveSareeId)
        assertFalse(updated.hapticsEnabled)
        assertEquals("Ganesh", updated.weaverName)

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

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun test_preference_writes_reuse_cached_weaves_without_redecoding() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dsScope,
            produceFile = { File(tempFolder.root, "test_cache_prefs.preferences_pb") }
        )
        val repo = ProgressRepository(dataStore)

        val snap1 = sampleSnapshot()
        repo.saveSolvedWeave("s1_kattam", snap1)
        val afterFirstSave = repo.progressFlow.first()
        val firstWeavesMap = afterFirstSave.solvedWeaves
        val firstSnapInstance = firstWeavesMap["s1_kattam"]

        // Toggling haptics and switching active saree must NOT re-decode weaves
        repo.setHapticsEnabled(false)
        val afterHaptics = repo.progressFlow.first()
        assertFalse(afterHaptics.hapticsEnabled)
        assertSame(firstWeavesMap, afterHaptics.solvedWeaves)

        repo.setLastActiveSaree("korvai_mudichu")
        val afterSareeSwitch = repo.progressFlow.first()
        assertEquals("korvai_mudichu", afterSareeSwitch.lastActiveSareeId)
        assertSame(firstWeavesMap, afterSareeSwitch.solvedWeaves)

        // Saving a second weave decodes only the new weave and preserves the first snapshot instance
        val snap2 = sampleSnapshot().copy(mirrorRepeat = true)
        repo.saveSolvedWeave("s1_vairaoosi", snap2)
        val afterSecondSave = repo.progressFlow.first()
        assertEquals(2, afterSecondSave.solvedWeaves.size)
        assertSame(firstSnapInstance, afterSecondSave.solvedWeaves["s1_kattam"])
        assertEquals(snap2, afterSecondSave.solvedWeaves["s1_vairaoosi"])
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun test_sound_and_custom_weaves_persist_and_reuse_cache() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dsScope,
            produceFile = { File(tempFolder.root, "test_custom_prefs.preferences_pb") }
        )
        val repo = ProgressRepository(dataStore)

        val initial = repo.progressFlow.first()
        assertTrue(initial.soundEnabled)
        assertTrue(initial.customWeaves.isEmpty())

        val w1 = CustomWeave("cw_1", "  Temple Gold  ", sampleSnapshot(), 1000L)
        val w2 = CustomWeave("cw_2", "Peacock Border", sampleSnapshot().copy(mirrorRepeat = true), 2000L)
        repo.saveCustomWeave(w1)
        repo.saveCustomWeave(w2)

        val afterSave = repo.progressFlow.first()
        assertEquals(listOf("cw_2", "cw_1"), afterSave.customWeaves.map { it.id })
        assertEquals("Temple Gold", afterSave.customWeaves[1].title)

        // Updating soundEnabled must reuse cached customWeaves reference
        val cachedList = afterSave.customWeaves
        repo.setSoundEnabled(false)
        val afterSound = repo.progressFlow.first()
        assertFalse(afterSound.soundEnabled)
        assertSame(cachedList, afterSound.customWeaves)

        // Upserting existing id updates title and moves it to the top
        repo.saveCustomWeave(w1.copy(title = "Temple Gold Revised", createdAtMillis = 3000L))
        val afterUpsert = repo.progressFlow.first()
        assertEquals(listOf("cw_1", "cw_2"), afterUpsert.customWeaves.map { it.id })
        assertEquals("Temple Gold Revised", afterUpsert.customWeaves.first().title)

        // Deleting removes only the matching custom weave; deleting non-existent id is a safe no-op
        repo.deleteCustomWeave("nonexistent")
        repo.deleteCustomWeave("cw_1")
        val afterDelete = repo.progressFlow.first()
        assertEquals(listOf("cw_2"), afterDelete.customWeaves.map { it.id })

        // Deleting the final custom weave resets list & cache cleanly to empty
        repo.deleteCustomWeave("cw_2")
        assertTrue(repo.progressFlow.first().customWeaves.isEmpty())

        // Blank title defaults to DEFAULT_CUSTOM_TITLE and long titles clamp at MAX_CUSTOM_TITLE_LENGTH
        repo.saveCustomWeave(CustomWeave("cw_blank", "   ", sampleSnapshot(), 4000L))
        repo.saveCustomWeave(CustomWeave("cw_long", "X".repeat(50), sampleSnapshot(), 5000L))
        val normalized = repo.progressFlow.first().customWeaves
        assertEquals(ProgressRepository.MAX_CUSTOM_TITLE_LENGTH, normalized[0].title.length)
        assertEquals(ProgressRepository.DEFAULT_CUSTOM_TITLE, normalized[1].title)
    }
}
