package com.korvailoom.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.WovenSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.korvaiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "korvai_loom_prefs"
)

data class UserProgress(
    val solvedWeaves: Map<String, WovenSnapshot> = emptyMap(),
    val lastActiveSareeId: String = PuzzleCatalog.sarees.first().id,
    val hapticsEnabled: Boolean = true
) {
    fun isBandUnlocked(saree: SareeChapter, bandIndex: Int): Boolean {
        if (bandIndex <= 0) return true
        val prevBand = saree.bands.getOrNull(bandIndex - 1) ?: return false
        return prevBand.id in solvedWeaves
    }

    fun completedBandCount(saree: SareeChapter): Int {
        return saree.bands.count { it.id in solvedWeaves }
    }

    fun isSareeComplete(saree: SareeChapter): Boolean {
        return saree.bands.all { it.id in solvedWeaves }
    }

    fun nextPlayableBand(saree: SareeChapter): Int {
        val firstUnsolved = saree.bands.indexOfFirst { it.id !in solvedWeaves }
        return if (firstUnsolved == -1) 0 else firstUnsolved
    }
}

class ProgressRepository(private val dataStore: DataStore<Preferences>) {

    val progressFlow: Flow<UserProgress> = dataStore.data.map { prefs ->
        val weaves = mutableMapOf<String, WovenSnapshot>()
        for (level in PuzzleCatalog.allLevels) {
            val raw = prefs[weaveKey(level.id)] ?: continue
            val decoded = WovenSnapshotCodec.decode(raw)
            if (decoded != null) {
                weaves[level.id] = decoded
            }
        }
        val activeSaree = prefs[KEY_LAST_ACTIVE_SAREE]
            ?.takeIf { PuzzleCatalog.getSaree(it) != null }
            ?: PuzzleCatalog.sarees.first().id
        val haptics = prefs[KEY_HAPTICS_ENABLED] ?: true

        UserProgress(
            solvedWeaves = weaves,
            lastActiveSareeId = activeSaree,
            hapticsEnabled = haptics
        )
    }

    suspend fun saveSolvedWeave(levelId: String, snapshot: WovenSnapshot) {
        dataStore.edit { prefs ->
            prefs[weaveKey(levelId)] = WovenSnapshotCodec.encode(snapshot)
            PuzzleCatalog.getLevel(levelId)?.let { level ->
                prefs[KEY_LAST_ACTIVE_SAREE] = level.sareeId
            }
        }
    }

    suspend fun setLastActiveSaree(sareeId: String) {
        if (PuzzleCatalog.getSaree(sareeId) == null) return
        dataStore.edit { prefs ->
            prefs[KEY_LAST_ACTIVE_SAREE] = sareeId
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAPTICS_ENABLED] = enabled
        }
    }

    companion object {
        private val KEY_LAST_ACTIVE_SAREE = stringPreferencesKey("last_active_saree")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private fun weaveKey(levelId: String) = stringPreferencesKey("weave_$levelId")

        fun create(context: Context): ProgressRepository {
            return ProgressRepository(context.applicationContext.korvaiDataStore)
        }
    }
}
