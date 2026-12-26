package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural audio synthesizer for UI clicks, movement cues, and checkpoint chimes.
 * Respects Master/SFX volume and mute setting cleanly without bundling large audio binaries.
 */
class SoundFeedback {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playTone(freqHz: Double, durationMs: Int, settings: AudioSettings, isSfx: Boolean = true) {
        if (settings.muted) return
        val gain = (settings.masterVolume * if (isSfx) settings.sfxVolume else settings.ambientVolume)
            .coerceIn(0f, 1f)
        if (gain < 0.02f) return

        scope.launch {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
                val samples = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 14.0) * (1.0 - (i.toDouble() / count) * 0.3)
                    val value = sin(2.0 * PI * freqHz * t) * env * gain * 0.35
                    samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 40L)
                track.release()
            }
        }
    }

    fun playUiTap(settings: AudioSettings) = playTone(540.0, 55, settings)
    fun playJump(settings: AudioSettings) = playTone(320.0, 95, settings)
    fun playVault(settings: AudioSettings) = playTone(460.0, 110, settings)
    fun playSlide(settings: AudioSettings) = playTone(190.0, 140, settings)
    fun playLand(settings: AudioSettings) = playTone(125.0, 95, settings)
    fun playFootstep(surface: String, settings: AudioSettings) {
        val (freq, dur) = when (surface) {
            "STONE" -> 215.0 to 36
            "COBBLE" -> 240.0 to 38
            "ASPHALT" -> 185.0 to 32
            "WOOD" -> 285.0 to 44
            "WATER" -> 390.0 to 52
            else -> 145.0 to 34 // GRASS
        }
        playTone(freq, dur, settings)
    }
    fun playCheckpoint(settings: AudioSettings) {
        playTone(660.0, 100, settings)
        scope.launch {
            runCatching { Thread.sleep(85L) }
            playTone(880.0, 140, settings)
        }
    }
    fun playCourseFinish(settings: AudioSettings) {
        scope.launch {
            listOf(523.0, 659.0, 784.0, 1046.0).forEach { freq ->
                playTone(freq, 130, settings)
                runCatching { Thread.sleep(95L) }
            }
        }
    }
}
