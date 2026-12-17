package com.korvailoom.app.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.korvailoom.app.domain.catalog.PuzzleCatalog
import com.korvailoom.app.domain.model.CustomWeave
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.WovenSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.korvaiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "korvai_loom_prefs"
)

@Immutable
data class UserProgress(
    val solvedWeaves: Map<String, WovenSnapshot> = emptyMap(),
    val lastActiveSareeId: String = PuzzleCatalog.sarees.first().id,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val weaverName: String = "",
    val customWeaves: List<CustomWeave> = emptyList()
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

    private class DecodedWeavesCache(
        val rawValues: Array<String?>,
        val decoded: Map<String, WovenSnapshot>
    )

    private val cacheLock = Any()
    private var lastWeavesCache: DecodedWeavesCache? = null
    private var lastCustomRaw: String? = null
    private var lastCustomDecoded: List<CustomWeave> = emptyList()

    val progressFlow: Flow<UserProgress> = dataStore.data.map { prefs ->
        val weaves = decodeWeavesIncremental(prefs)
        val activeSaree = prefs[KEY_LAST_ACTIVE_SAREE]
            ?.takeIf { PuzzleCatalog.getSaree(it) != null }
            ?: PuzzleCatalog.sarees.first().id
        val haptics = prefs[KEY_HAPTICS_ENABLED] ?: true
        val sound = prefs[KEY_SOUND_ENABLED] ?: true
        val weaver = prefs[KEY_WEAVER_NAME].orEmpty()
        val customWeaves = decodeCustomWeavesCached(prefs[KEY_CUSTOM_WEAVES])

        UserProgress(
            solvedWeaves = weaves,
            lastActiveSareeId = activeSaree,
            hapticsEnabled = haptics,
            soundEnabled = sound,
            weaverName = weaver,
            customWeaves = customWeaves
        )
    }

    private fun decodeCustomWeavesCached(raw: String?): List<CustomWeave> {
        synchronized(cacheLock) {
            if (raw.isNullOrEmpty()) {
                lastCustomRaw = null
                lastCustomDecoded = emptyList()
                return emptyList()
            }
            if (raw == lastCustomRaw) return lastCustomDecoded
            val decoded = CustomWeaveCodec.decodeList(raw)
            lastCustomRaw = raw
            lastCustomDecoded = decoded
            return decoded
        }
    }

    private fun decodeWeavesIncremental(prefs: Preferences): Map<String, WovenSnapshot> {
        synchronized(cacheLock) {
            val prev = lastWeavesCache
            val keyCount = WEAVE_KEYS.size
            if (prev != null) {
                var allUnchanged = true
                for (i in 0 until keyCount) {
                    if (prefs[WEAVE_KEYS[i].second] != prev.rawValues[i]) {
                        allUnchanged = false
                        break
                    }
                }
                if (allUnchanged) return prev.decoded
            }

            val nextRaw = arrayOfNulls<String>(keyCount)
            val weaves = LinkedHashMap<String, WovenSnapshot>()
            for (i in 0 until keyCount) {
                val (levelId, key) = WEAVE_KEYS[i]
                val raw = prefs[key]
                nextRaw[i] = raw
                if (raw == null) continue

                if (prev != null && prev.rawValues[i] == raw) {
                    prev.decoded[levelId]?.let { weaves[levelId] = it }
                } else {
                    WovenSnapshotCodec.decode(raw)?.let { weaves[levelId] = it }
                }
            }
            val result: Map<String, WovenSnapshot> = if (weaves.isEmpty()) emptyMap() else weaves
            lastWeavesCache = DecodedWeavesCache(nextRaw, result)
            return result
        }
    }

    suspend fun saveSolvedWeave(levelId: String, snapshot: WovenSnapshot) {
        val key = weaveKey(levelId)
        val encoded = WovenSnapshotCodec.encode(snapshot)
        val sareeId = PuzzleCatalog.getLevel(levelId)?.sareeId
        dataStore.edit { prefs ->
            if (prefs[key] != encoded) {
                prefs[key] = encoded
            }
            if (sareeId != null && prefs[KEY_LAST_ACTIVE_SAREE] != sareeId) {
                prefs[KEY_LAST_ACTIVE_SAREE] = sareeId
            }
        }
    }

    suspend fun setLastActiveSaree(sareeId: String) {
        if (PuzzleCatalog.getSaree(sareeId) == null) return
        dataStore.edit { prefs ->
            if (prefs[KEY_LAST_ACTIVE_SAREE] == sareeId) return@edit
            prefs[KEY_LAST_ACTIVE_SAREE] = sareeId
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            if (prefs[KEY_HAPTICS_ENABLED] == enabled) return@edit
            prefs[KEY_HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            if (prefs[KEY_SOUND_ENABLED] == enabled) return@edit
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setWeaverName(name: String) {
        val cleaned = name.trim().take(MAX_WEAVER_NAME_LENGTH)
        dataStore.edit { prefs ->
            if (prefs[KEY_WEAVER_NAME].orEmpty() == cleaned) return@edit
            prefs[KEY_WEAVER_NAME] = cleaned
        }
    }

    suspend fun saveCustomWeave(weave: CustomWeave) {
        val cleanedTitle = weave.title.trim().take(MAX_CUSTOM_TITLE_LENGTH).ifEmpty { DEFAULT_CUSTOM_TITLE }
        val normalized = weave.copy(title = cleanedTitle)
        dataStore.edit { prefs ->
            val current = CustomWeaveCodec.decodeList(prefs[KEY_CUSTOM_WEAVES].orEmpty())
            val withoutSameId = current.filterNot { it.id == normalized.id }
            val updated = (listOf(normalized) + withoutSameId).take(MAX_CUSTOM_WEAVES)
            prefs[KEY_CUSTOM_WEAVES] = CustomWeaveCodec.encodeList(updated)
        }
    }

    suspend fun deleteCustomWeave(id: String) {
        dataStore.edit { prefs ->
            val current = CustomWeaveCodec.decodeList(prefs[KEY_CUSTOM_WEAVES].orEmpty())
            val updated = current.filterNot { it.id == id }
            if (updated.size == current.size) return@edit
            prefs[KEY_CUSTOM_WEAVES] = CustomWeaveCodec.encodeList(updated)
        }
    }

    companion object {
        const val MAX_WEAVER_NAME_LENGTH = 32
        const val MAX_CUSTOM_TITLE_LENGTH = 28
        const val DEFAULT_CUSTOM_TITLE = "My Korvai Border"
        private const val MAX_CUSTOM_WEAVES = 40
        private val KEY_LAST_ACTIVE_SAREE = stringPreferencesKey("last_active_saree")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_WEAVER_NAME = stringPreferencesKey("weaver_name")
        private val KEY_CUSTOM_WEAVES = stringPreferencesKey("custom_weaves")
        private val WEAVE_KEYS: List<Pair<String, Preferences.Key<String>>> =
            PuzzleCatalog.allLevels.map { it.id to stringPreferencesKey("weave_${it.id}") }
        private val WEAVE_KEY_BY_ID: Map<String, Preferences.Key<String>> = WEAVE_KEYS.toMap()

        private fun weaveKey(levelId: String): Preferences.Key<String> =
            WEAVE_KEY_BY_ID[levelId] ?: stringPreferencesKey("weave_$levelId")

        fun create(context: Context): ProgressRepository {
            return ProgressRepository(context.applicationContext.korvaiDataStore)
        }
    }
}
