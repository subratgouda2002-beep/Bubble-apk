package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    SHOOT,
    POP,
    COMBO,
    SPECIAL,
    BOSS_HIT,
    VICTORY,
    DEFEAT,
    COIN,
    GEM,
    SHOP,
    CLICK
}

class SoundEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true

    private var musicJob: Job? = null

    fun play(effect: SoundEffect) {
        if (!soundEnabled) return
        scope.launch {
            runCatching {
                when (effect) {
                    SoundEffect.SHOOT -> playSweep(320.0, 740.0, 95, 0.22f)
                    SoundEffect.POP -> playSweep(520.0, 960.0, 75, 0.28f)
                    SoundEffect.COMBO -> {
                        playSweep(523.25, 659.25, 80, 0.25f)
                        playSweep(659.25, 1046.5, 110, 0.28f)
                    }
                    SoundEffect.SPECIAL -> playSweep(880.0, 220.0, 200, 0.32f)
                    SoundEffect.BOSS_HIT -> playSweep(190.0, 90.0, 150, 0.35f)
                    SoundEffect.VICTORY -> {
                        listOf(523.25, 659.25, 783.99, 1046.5).forEach { freq ->
                            playSweep(freq, freq * 1.02, 110, 0.26f)
                        }
                    }
                    SoundEffect.DEFEAT -> {
                        listOf(392.0, 349.23, 311.13).forEach { freq ->
                            playSweep(freq, freq * 0.94, 150, 0.24f)
                        }
                    }
                    SoundEffect.COIN -> playSweep(987.77, 1318.51, 90, 0.22f)
                    SoundEffect.GEM -> playSweep(1174.66, 1760.0, 130, 0.24f)
                    SoundEffect.SHOP -> playSweep(587.33, 880.0, 110, 0.25f)
                    SoundEffect.CLICK -> playSweep(460.0, 540.0, 40, 0.16f)
                }
            }
        }
    }

    fun updateMusicState(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled) {
            startMusicLoopIfNeeded()
        } else {
            musicJob?.cancel()
            musicJob = null
        }
    }

    private fun startMusicLoopIfNeeded() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val melody = listOf(523.25, 659.25, 783.99, 659.25, 587.33, 698.46, 880.0, 783.99)
            var idx = 0
            while (isActive && musicEnabled) {
                runCatching {
                    val f = melody[idx % melody.size]
                    playSweep(f, f, 160, 0.045f)
                }
                idx++
                delay(420L)
            }
        }
    }

    fun vibrate(durationMs: Long = 22L) {
        if (!vibrationEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-3.5 * t)
            val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
            buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(buffer.size * 2)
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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(buffer, 0, buffer.size)
        track.play()
        Thread.sleep(durationMs.toLong() + 15L)
        track.stop()
        track.release()
    }
}
