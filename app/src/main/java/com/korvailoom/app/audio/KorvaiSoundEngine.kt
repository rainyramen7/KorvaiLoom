package com.korvailoom.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Low-latency, zero-churn offline sound player for Korvai Loom powered by Android SoundPool.
 * Synthesizes tiny procedural WAV clips into app cache once on a background thread and plays
 * them with zero per-event AudioTrack allocation, zero blocking sleeps, and clean pause/release.
 */
class KorvaiSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val initExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "korvai-sfx-init").apply { isDaemon = true }
    }
    private val released = AtomicBoolean(false)
    private val lastTickNanos = AtomicLong(0L)
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    private val soundPool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0 && !released.get()) {
                        loadedIds.add(sampleId)
                    }
                }
            }
    } catch (_: Throwable) {
        null
    }

    @Volatile
    private var tickId: Int = 0

    @Volatile
    private var chimeIds: IntArray = IntArray(0)

    @Volatile
    private var beatId: Int = 0

    @Volatile
    private var bloomId: Int = 0

    init {
        if (soundPool != null) {
            initExecutor.execute { preloadClips(soundPool) }
        }
    }

    private fun preloadClips(pool: SoundPool) {
        if (released.get()) return
        try {
            val sfxDir = File(appContext.cacheDir, "korvai_sfx_v1").apply { mkdirs() }
            fun loadClip(name: String, pcmProvider: () -> ShortArray): Int {
                if (released.get()) return 0
                val file = File(sfxDir, "$name.wav")
                if (!file.exists() || file.length() <= 44L) {
                    val wav = CarnaticWaveSynth.encodeWav(pcmProvider())
                    val tmp = File(sfxDir, "$name.wav.tmp")
                    tmp.writeBytes(wav)
                    if (!tmp.renameTo(file)) {
                        file.writeBytes(wav)
                        tmp.delete()
                    }
                }
                if (released.get()) return 0
                return pool.load(file.absolutePath, 1)
            }

            tickId = loadClip("shuttle_tick") { CarnaticWaveSynth.synthesizeShuttleTick() }
            val loadedChimes = IntArray(CarnaticWaveSynth.MOHANAM_FREQS.size) { idx ->
                loadClip("mohanam_$idx") { CarnaticWaveSynth.synthesizeMohanamChime(idx) }
            }
            chimeIds = loadedChimes
            beatId = loadClip("reed_beat") { CarnaticWaveSynth.synthesizeReedBeatUp() }
            bloomId = loadClip("border_bloom") { CarnaticWaveSynth.synthesizeBorderBloom() }
        } catch (_: Throwable) {
            // Safe no-op on storage/audio-restricted devices
        } finally {
            initExecutor.shutdown()
        }
    }

    fun playShuttleTick() {
        val now = System.nanoTime()
        val prev = lastTickNanos.get()
        if (now - prev < 42_000_000L) return
        if (!lastTickNanos.compareAndSet(prev, now)) return
        playLoaded(tickId, volume = 0.85f)
    }

    fun playShuttleConnect(index: Int) {
        val ids = chimeIds
        if (ids.isEmpty()) return
        val safeIdx = ((index % ids.size) + ids.size) % ids.size
        playLoaded(ids[safeIdx], volume = 0.92f)
    }

    fun playReedBeatUp() {
        playLoaded(beatId, volume = 1.0f)
    }

    fun playBorderBloom() {
        playLoaded(bloomId, volume = 1.0f)
    }

    fun onPause() {
        if (released.get()) return
        try {
            soundPool?.autoPause()
        } catch (_: Throwable) {
            // Ignore lifecycle audio errors
        }
    }

    fun onResume() {
        if (released.get()) return
        try {
            soundPool?.autoResume()
        } catch (_: Throwable) {
            // Ignore lifecycle audio errors
        }
    }

    fun release() {
        if (released.compareAndSet(false, true)) {
            loadedIds.clear()
            initExecutor.shutdownNow()
            try {
                soundPool?.release()
            } catch (_: Throwable) {
                // Ignore cleanup exceptions
            }
        }
    }

    private fun playLoaded(sampleId: Int, volume: Float) {
        if (released.get() || sampleId <= 0) return
        if (sampleId !in loadedIds) return
        try {
            soundPool?.play(sampleId, volume, volume, 1, 0, 1.0f)
        } catch (_: Throwable) {
            // Safe no-op if audio pool is releasing
        }
    }
}
