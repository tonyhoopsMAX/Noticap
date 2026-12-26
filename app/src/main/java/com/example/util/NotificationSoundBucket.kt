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
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

enum class SoundBucketPack(val label: String, val subtitle: String) {
    CLASSIC_BELL("Classic Bell", "Crisp, clear glass chimes"),
    CALM_ZEN("Calm Zen", "Warm soft pentatonic bowls"),
    RETRO_ARCADE("Retro Arcade", "Playful bouncy chiptune blips"),
    HOLIDAY_BOX("Holiday Box", "Festive music-box sparkles"),
}

enum class SoundAction(val label: String, val description: String) {
    SERVICE_STARTED("Started protecting", "Plays when NotiCap activates & guards your status bar"),
    NOTIF_HELD("Notification held", "Subtle optional blip when a noisy alert is quietly saved"),
    DAILY_MILESTONE("Daily max milestone", "Celebrates when Held collects a big daily total"),
    LEADERBOARD_WIN("Leaderboard rank-up", "Fanfare when you sync a new score or lead the board"),
}

/**
 * In-built zero-asset Notification Sound Bucket synthesizer.
 * Generates clean polyphonic tones for NotiCap lifecycle & competition actions
 * using MODE_STATIC exact-frame tracking so audio never clips or cuts off prematurely.
 */
object NotificationSoundBucket {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private const val SAMPLE_RATE = 24000
    private const val TAIL_PAD_MS = 320

    private val activeJob = AtomicReference<Job?>(null)
    @Volatile private var lastHeldBlipMs = 0L

    private data class Tone(
        val freq: Double,
        val startMs: Int,
        val durMs: Int,
        val gain: Double = 0.22,
        val bright: Double = 0.14,
    )

    fun play(
        context: Context,
        enabled: Boolean,
        pack: SoundBucketPack,
        action: SoundAction,
        respectRinger: Boolean = true,
    ) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        // Never spam held blips during a notification burst
        if (action == SoundAction.NOTIF_HELD) {
            if (now - lastHeldBlipMs < 1800L) return
            lastHeldBlipMs = now
        }
        val appCtx = context.applicationContext
        if (respectRinger) {
            val am = runCatching { appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
            if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        }
        activeJob.get()?.cancel()
        val job = scope.launch {
            runCatching {
                val tones = tonesFor(pack, action)
                renderAndPlay(tones)
            }
        }
        activeJob.set(job)
    }

    private fun tonesFor(pack: SoundBucketPack, action: SoundAction): List<Tone> = when (pack) {
        SoundBucketPack.CLASSIC_BELL -> when (action) {
            SoundAction.SERVICE_STARTED -> listOf(
                Tone(587.33, 0, 320, 0.18),
                Tone(880.00, 120, 520, 0.20),
                Tone(1174.66, 260, 620, 0.14),
            )
            SoundAction.NOTIF_HELD -> listOf(
                Tone(740.00, 0, 180, 0.10),
            )
            SoundAction.DAILY_MILESTONE -> listOf(
                Tone(523.25, 0, 260, 0.18),
                Tone(659.25, 110, 280, 0.18),
                Tone(783.99, 220, 320, 0.18),
                Tone(1046.50, 340, 740, 0.22),
                Tone(1567.98, 420, 620, 0.11),
            )
            SoundAction.LEADERBOARD_WIN -> listOf(
                Tone(523.25, 0, 240, 0.18),
                Tone(659.25, 100, 240, 0.18),
                Tone(783.99, 200, 260, 0.18),
                Tone(1046.50, 320, 420, 0.20),
                Tone(1318.51, 480, 720, 0.22),
            )
        }

        SoundBucketPack.CALM_ZEN -> when (action) {
            SoundAction.SERVICE_STARTED -> listOf(
                Tone(392.00, 0, 700, 0.16, bright = 0.05),
                Tone(523.25, 180, 780, 0.15, bright = 0.05),
                Tone(659.25, 360, 880, 0.13, bright = 0.04),
            )
            SoundAction.NOTIF_HELD -> listOf(
                Tone(440.00, 0, 240, 0.08, bright = 0.03),
            )
            SoundAction.DAILY_MILESTONE -> listOf(
                Tone(261.63, 0, 1050, 0.12, bright = 0.04),
                Tone(392.00, 140, 920, 0.13, bright = 0.05),
                Tone(523.25, 290, 900, 0.14, bright = 0.06),
                Tone(659.25, 440, 950, 0.15, bright = 0.06),
                Tone(783.99, 600, 1000, 0.13, bright = 0.05),
            )
            SoundAction.LEADERBOARD_WIN -> listOf(
                Tone(329.63, 0, 700, 0.14, bright = 0.05),
                Tone(440.00, 160, 680, 0.15, bright = 0.05),
                Tone(523.25, 320, 720, 0.15, bright = 0.06),
                Tone(659.25, 480, 950, 0.16, bright = 0.06),
            )
        }

        SoundBucketPack.RETRO_ARCADE -> when (action) {
            SoundAction.SERVICE_STARTED -> listOf(
                Tone(523.25, 0, 110, 0.17, bright = 0.30),
                Tone(659.25, 90, 110, 0.17, bright = 0.30),
                Tone(783.99, 180, 130, 0.18, bright = 0.32),
                Tone(1046.50, 290, 280, 0.19, bright = 0.28),
            )
            SoundAction.NOTIF_HELD -> listOf(
                Tone(880.00, 0, 95, 0.11, bright = 0.28),
                Tone(659.25, 65, 110, 0.09, bright = 0.24),
            )
            SoundAction.DAILY_MILESTONE -> listOf(
                Tone(523.25, 0, 110, 0.16, bright = 0.30),
                Tone(659.25, 85, 110, 0.16, bright = 0.30),
                Tone(783.99, 170, 110, 0.16, bright = 0.30),
                Tone(1046.50, 255, 130, 0.18, bright = 0.30),
                Tone(987.77, 360, 100, 0.15, bright = 0.28),
                Tone(1046.50, 445, 420, 0.20, bright = 0.28),
            )
            SoundAction.LEADERBOARD_WIN -> listOf(
                Tone(587.33, 0, 120, 0.16, bright = 0.30),
                Tone(783.99, 100, 120, 0.16, bright = 0.30),
                Tone(987.77, 200, 120, 0.17, bright = 0.30),
                Tone(1174.66, 300, 140, 0.18, bright = 0.30),
                Tone(1567.98, 420, 480, 0.20, bright = 0.26),
            )
        }

        SoundBucketPack.HOLIDAY_BOX -> when (action) {
            SoundAction.SERVICE_STARTED -> listOf(
                Tone(659.25, 0, 260, 0.16),
                Tone(783.99, 140, 280, 0.16),
                Tone(1046.50, 280, 560, 0.18),
            )
            SoundAction.NOTIF_HELD -> listOf(
                Tone(1318.51, 0, 180, 0.09),
            )
            SoundAction.DAILY_MILESTONE -> listOf(
                Tone(659.25, 0, 220, 0.16),
                Tone(659.25, 160, 220, 0.16),
                Tone(659.25, 320, 340, 0.17),
                Tone(783.99, 520, 260, 0.18),
                Tone(1046.50, 700, 680, 0.20),
            )
            SoundAction.LEADERBOARD_WIN -> listOf(
                Tone(523.25, 0, 220, 0.16),
                Tone(659.25, 110, 220, 0.16),
                Tone(783.99, 220, 240, 0.17),
                Tone(1046.50, 340, 520, 0.19),
                Tone(1318.51, 460, 620, 0.12),
            )
        }
    }

    private suspend fun renderAndPlay(tones: List<Tone>) {
        if (tones.isEmpty()) return
        val maxEndMs = tones.maxOf { it.startMs + it.durMs } + TAIL_PAD_MS
        val totalSamples = (SAMPLE_RATE * maxEndMs) / 1000
        if (totalSamples <= 0) return

        val mix = FloatArray(totalSamples)
        for (tone in tones) {
            val startIdx = (SAMPLE_RATE * tone.startMs) / 1000
            val count = (SAMPLE_RATE * tone.durMs) / 1000
            val endIdx = (startIdx + count).coerceAtMost(totalSamples)
            val durSec = tone.durMs / 1000.0
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / SAMPLE_RATE
                val attack = 1.0 - exp(-t * 120.0)
                val decay = exp(-t * (2.6 / durSec.coerceAtLeast(0.18)))
                val release = if (t > durSec - 0.035) {
                    ((durSec - t) / 0.035).coerceIn(0.0, 1.0)
                } else 1.0
                val env = attack * decay * release
                val sample = sin(2.0 * PI * tone.freq * t) * (1.0 - tone.bright) +
                    sin(2.0 * PI * tone.freq * 2.0 * t) * (tone.bright * 0.72) +
                    sin(2.0 * PI * tone.freq * 3.0 * t) * (tone.bright * 0.28)
                mix[i] += (sample * env * tone.gain).toFloat()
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
            pcm[i] = (mix[i] * norm * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
            val writtenFrames = track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
            if (writtenFrames <= 0) return
            track.play()
            val expectedMs = (writtenFrames * 1000L) / SAMPLE_RATE
            val startedAt = System.currentTimeMillis()
            while (System.currentTimeMillis() - startedAt < expectedMs + 700L) {
                delay(40L)
                val head = runCatching { track.playbackHeadPosition }.getOrDefault(0)
                if (head >= writtenFrames) break
            }
            delay(120L)
        } finally {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
