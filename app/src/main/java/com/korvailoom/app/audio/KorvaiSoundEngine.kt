package com.korvailoom.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight, pre-buffered offline sound player for Korvai Loom.
 * All synthesis and AudioTrack writes happen off the main thread; fails silently on
 * devices/environments without audio output hardware.
 */
class KorvaiSoundEngine {

    private val executor = Executors.newFixedThreadPool(3) { r ->
        Thread(r, "korvai-audio").apply { isDaemon = true }
    }
    private val released = AtomicBoolean(false)

    @Volatile
    private var lastTickNanos = 0L

    @Volatile
    private var tickPcm: ShortArray? = null

    @Volatile
    private var chimesPcm: Array<ShortArray>? = null

    @Volatile
    private var beatPcm: ShortArray? = null

    @Volatile
    private var bloomPcm: ShortArray? = null

    init {
        executor.execute {
            if (released.get()) return@execute
            tickPcm = CarnaticWaveSynth.synthesizeShuttleTick()
            chimesPcm = Array(CarnaticWaveSynth.MOHANAM_FREQS.size) { idx ->
                CarnaticWaveSynth.synthesizeMohanamChime(idx)
            }
            beatPcm = CarnaticWaveSynth.synthesizeReedBeatUp()
            bloomPcm = CarnaticWaveSynth.synthesizeBorderBloom()
        }
    }

    fun playShuttleTick() {
        val now = System.nanoTime()
        if (now - lastTickNanos < 42_000_000L) return
        lastTickNanos = now
        enqueuePlay { tickPcm }
    }

    fun playShuttleConnect(index: Int) {
        enqueuePlay {
            val arr = chimesPcm ?: return@enqueuePlay null
            arr[((index % arr.size) + arr.size) % arr.size]
        }
    }

    fun playReedBeatUp() {
        enqueuePlay { beatPcm }
    }

    fun playBorderBloom() {
        enqueuePlay { bloomPcm }
    }

    fun release() {
        if (released.compareAndSet(false, true)) {
            executor.shutdownNow()
        }
    }

    private fun enqueuePlay(bufferProvider: () -> ShortArray?) {
        if (released.get()) return
        try {
            executor.execute {
                if (released.get()) return@execute
                val pcm = bufferProvider() ?: return@execute
                playStaticBuffer(pcm)
            }
        } catch (_: Throwable) {
            // Executor already shut down
        }
    }

    private fun playStaticBuffer(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = pcm.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                CarnaticWaveSynth.SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(CarnaticWaveSynth.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(maxOf(byteSize, minBuf))
                .build()
            track = audioTrack
            if (audioTrack.state != AudioTrack.STATE_INITIALIZED) return
            audioTrack.write(pcm, 0, pcm.size)
            audioTrack.play()
            // Allow short clips to finish before releasing native AudioTrack
            val durationMs = ((pcm.size.toLong() * 1000L) / CarnaticWaveSynth.SAMPLE_RATE) + 35L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Safe no-op on interrupted or audio-unavailable devices
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
                // Ignore cleanup exceptions
            }
        }
    }
}
