package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Warm, polyphonic, zero-asset holiday music-box synthesizer.
 * Uses MODE_STATIC with exact short-count frame tracking (no premature /2 cutoff)
 * and a generous silent tail pad so every melody rings out completely.
 */
object HolidaySoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private const val SAMPLE_RATE = 24000
    private const val TAIL_PAD_MS = 450

    private val activeJob = AtomicReference<Job?>(null)
    private val activePriority = AtomicInteger(0)
    @Volatile private var lastTapMs = 0L

    enum class Chime(val priority: Int) {
        TAB_SOFT(1),        // Gentle sleigh-chime dyad
        GAME_COIN(2),       // Sparkly music-box arpeggio
        COSMETIC_EQUIP(2),  // Twinkly chord shimmer
        GAME_WIN(3),        // Joyful short holiday phrase
        FOCUS_JINGLE(3),    // "We Wish You a Merry Christmas" music-box motif
        INTRO_MELODY(4),    // Full warm "Jingle Bells" chorus phrase
    }

    private data class NoteEvent(
        val freq: Double,
        val startMs: Int,
        val durMs: Int,
        val gain: Double = 0.22,
    )

    fun play(context: Context, enabled: Boolean, chime: Chime) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (chime == Chime.TAB_SOFT && now - lastTapMs < 180L) return
        if (chime == Chime.TAB_SOFT) lastTapMs = now

        val current = activeJob.get()
        if (current != null && current.isActive && chime.priority < activePriority.get()) {
            return
        }

        val appCtx = context.applicationContext
        val am = runCatching { appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
        if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

        current?.cancel()
        activePriority.set(chime.priority)

        val job = scope.launch {
            runCatching {
                val events = melodyFor(chime)
                playPolyphonic(events)
            }
            activePriority.set(0)
        }
        activeJob.set(job)
    }

    fun stopAll() {
        activeJob.getAndSet(null)?.cancel()
        activePriority.set(0)
    }

    private fun melodyFor(chime: Chime): List<NoteEvent> = when (chime) {
        Chime.TAB_SOFT -> listOf(
            NoteEvent(659.25, 0, 420, 0.14),   // E5
            NoteEvent(987.77, 45, 420, 0.08),  // B5
        )

        Chime.GAME_COIN -> listOf(
            NoteEvent(783.99, 0, 340, 0.16),   // G5
            NoteEvent(987.77, 70, 360, 0.15),  // B5
            NoteEvent(1174.66, 140, 420, 0.15),// D6
            NoteEvent(1567.98, 210, 560, 0.13),// G6
        )

        Chime.COSMETIC_EQUIP -> listOf(
            NoteEvent(523.25, 0, 620, 0.14),   // C5
            NoteEvent(659.25, 75, 580, 0.14),  // E5
            NoteEvent(783.99, 150, 560, 0.14), // G5
            NoteEvent(1046.50, 225, 700, 0.12),// C6
        )

        Chime.GAME_WIN -> listOf(
            NoteEvent(261.63, 0, 950, 0.08),    // C4 bass
            NoteEvent(392.00, 450, 520, 0.08),  // G4 bass
            NoteEvent(523.25, 0, 340, 0.16),    // C5
            NoteEvent(659.25, 130, 340, 0.16),  // E5
            NoteEvent(783.99, 260, 380, 0.17),  // G5
            NoteEvent(880.00, 420, 320, 0.16),  // A5
            NoteEvent(783.99, 580, 380, 0.16),  // G5
            NoteEvent(659.25, 740, 380, 0.15),  // E5
            NoteEvent(523.25, 920, 880, 0.10),  // C5 harmony
            NoteEvent(1046.50, 920, 880, 0.19), // C6
        )

        Chime.FOCUS_JINGLE -> listOf(
            NoteEvent(261.63, 210, 950, 0.08),  // C4
            NoteEvent(293.66, 1020, 850, 0.08), // D4
            NoteEvent(392.00, 0, 400, 0.16),    // G4
            NoteEvent(523.25, 210, 460, 0.18),  // C5
            NoteEvent(523.25, 430, 300, 0.16),  // C5
            NoteEvent(587.33, 590, 300, 0.16),  // D5
            NoteEvent(523.25, 750, 300, 0.16),  // C5
            NoteEvent(493.88, 910, 340, 0.16),  // B4
            NoteEvent(440.00, 1070, 520, 0.17), // A4
            NoteEvent(440.00, 1340, 540, 0.16), // A4
            NoteEvent(523.25, 1600, 820, 0.16), // C5 resolve
        )

        // Cozy "Jingle Bells" chorus box phrase (~3.4s including soft ring-out)
        Chime.INTRO_MELODY -> listOf(
            NoteEvent(261.63, 0, 1180, 0.08),   // C4
            NoteEvent(261.63, 1220, 920, 0.08), // C4
            NoteEvent(293.66, 2120, 480, 0.07), // D4
            NoteEvent(392.00, 2400, 860, 0.08), // G4
            // Jingle bells
            NoteEvent(659.25, 0, 440, 0.17),    // E5
            NoteEvent(659.25, 230, 440, 0.17),  // E5
            NoteEvent(659.25, 460, 700, 0.18),  // E5
            // Jingle bells
            NoteEvent(659.25, 900, 440, 0.17),  // E5
            NoteEvent(659.25, 1130, 440, 0.17), // E5
            NoteEvent(659.25, 1360, 700, 0.18), // E5
            // Jingle all the way!
            NoteEvent(659.25, 1800, 420, 0.17), // E5
            NoteEvent(783.99, 2020, 460, 0.18), // G5
            NoteEvent(523.25, 2240, 480, 0.17), // C5
            NoteEvent(587.33, 2450, 420, 0.16), // D5
            NoteEvent(659.25, 2620, 980, 0.19), // E5
            NoteEvent(1046.50, 2620, 960, 0.09),// C6 sparkle
        )
    }

    private suspend fun playPolyphonic(events: List<NoteEvent>) {
        if (events.isEmpty()) return
        val maxEndMs = events.maxOf { it.startMs + it.durMs } + TAIL_PAD_MS
        val totalSamples = (SAMPLE_RATE * maxEndMs) / 1000
        if (totalSamples <= 0) return

        val mix = FloatArray(totalSamples)
        for (ev in events) {
            val startIdx = (SAMPLE_RATE * ev.startMs) / 1000
            val count = (SAMPLE_RATE * ev.durMs) / 1000
            val endIdx = (startIdx + count).coerceAtMost(totalSamples)
            val durSec = ev.durMs / 1000.0
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / SAMPLE_RATE
                val attack = 1.0 - exp(-t * 110.0)
                val decay = exp(-t * (2.5 / durSec.coerceAtLeast(0.32)))
                val release = if (t > durSec - 0.045) {
                    ((durSec - t) / 0.045).coerceIn(0.0, 1.0)
                } else 1.0
                val env = attack * decay * release
                val tone = sin(2.0 * PI * ev.freq * t) * 0.68 +
                    sin(2.0 * PI * (ev.freq * 1.003) * t) * 0.14 +
                    sin(2.0 * PI * ev.freq * 2.0 * t) * 0.14 +
                    sin(2.0 * PI * ev.freq * 3.0 * t) * 0.04
                mix[i] += (tone * env * ev.gain).toFloat()
            }
        }

        val pcm = ShortArray(totalSamples)
        var peak = 0f
        for (i in mix.indices) {
            val a = abs(mix[i])
            if (a > peak) peak = a
        }
        val norm = if (peak > 0.85f) 0.85f / peak else 1f
        for (i in mix.indices) {
            val s = (mix[i] * norm * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = s.toShort()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)
        val bufferBytes = maxOf(pcm.size * 2, minBuf)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            // AudioTrack.write(ShortArray, ...) returns SHORTS written (1 frame per short for mono 16-bit), NOT bytes!
            val writtenFrames = track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
            if (writtenFrames <= 0) return
            track.play()

            val expectedDurationMs = (writtenFrames * 1000L) / SAMPLE_RATE
            val maxWaitMs = expectedDurationMs + 900L
            val startedAt = System.currentTimeMillis()
            while (System.currentTimeMillis() - startedAt < maxWaitMs) {
                delay(50L)
                val head = runCatching { track.playbackHeadPosition }.getOrDefault(0)
                if (head >= writtenFrames) break
            }
            // Safe hardware pipeline flush margin before stopping
            delay(160L)
        } finally {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
