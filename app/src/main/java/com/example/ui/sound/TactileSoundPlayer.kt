package com.example.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

enum class SoundType {
    TAP,
    TOGGLE_ON,
    TOGGLE_OFF
}

object TactileSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun play(type: SoundType, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            try {
                val sampleRate = 24000
                val durationSec: Double
                val startFreq: Double
                val endFreq: Double
                val maxGain: Double
                val useTriangle: Boolean

                when (type) {
                    SoundType.TOGGLE_ON -> {
                        durationSec = 0.095
                        startFreq = 420.0
                        endFreq = 760.0
                        maxGain = 0.22
                        useTriangle = false
                    }
                    SoundType.TOGGLE_OFF -> {
                        durationSec = 0.085
                        startFreq = 480.0
                        endFreq = 280.0
                        maxGain = 0.18
                        useTriangle = false
                    }
                    SoundType.TAP -> {
                        durationSec = 0.052
                        startFreq = 340.0
                        endFreq = 520.0
                        maxGain = 0.14
                        useTriangle = true
                    }
                }

                val numSamples = (sampleRate * durationSec).toInt()
                val pcm = ShortArray(numSamples)
                var phase = 0.0

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / numSamples
                    // Exponential frequency ramp matching Web Audio API exponentialRampToValueAtTime
                    val freq = startFreq * (endFreq / startFreq).pow(t)
                    phase += (2.0 * PI * freq) / sampleRate
                    val rawWave = if (useTriangle) {
                        val norm = (phase / (2.0 * PI)) % 1.0
                        4.0 * abs(norm - 0.5) - 1.0
                    } else {
                        sin(phase)
                    }
                    // Exponential amplitude decay
                    val env = maxGain * (0.01 / maxGain).pow(t)
                    pcm[i] = (rawWave * env * Short.MAX_VALUE).toInt().coerceIn(
                        Short.MIN_VALUE.toInt(),
                        Short.MAX_VALUE.toInt()
                    ).toShort()
                }

                val bufferSize = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((durationSec * 1000).toLong() + 30L)
                track.release()
            } catch (_: Exception) {
                // Ignore audio errors on restricted devices or unit test environments
            }
        }
    }
}
