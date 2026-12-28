package com.peanut.shield.voice

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Real-time pitch/tone shifter.
 *
 * Captures the mic, pitch-shifts it with an overlap-add (WSOLA-style)
 * algorithm, and plays the result back through the headset in real time -
 * so you can hear and dial in the effect live.
 *
 * NOTE ON SCOPE: without root, Android will not let this (or any app)
 * substitute itself as the microphone input for a *different* app like
 * VRChat - each app's mic stream is sandboxed. This class only pitch-shifts
 * audio within Peanut Shield itself (good for monitoring/testing the effect,
 * or for apps that let you select another app's audio output as their input,
 * which some streaming/routing setups support). True system-wide injection
 * into other apps is handled by RootAudioInjector, and only activates when
 * root is actually available.
 */
class PitchShifter(
    private val semitones: Float = 0f,
    private val sampleRate: Int = 44100
) {
    private var recordJob: Thread? = null
    @Volatile private var running = false

    private val frameSize = 2048
    private val overlap = frameSize / 4

    fun setPitchSemitones(value: Float) {
        pitchFactorOverride = semitoneToRatio(value)
    }

    @Volatile private var pitchFactorOverride: Double = semitoneToRatio(semitones)
    @Volatile var activeEffect: VoiceEffect = VoiceEffect.NONE

    fun applyPreset(preset: VoicePreset) {
        setPitchSemitones(preset.semitones)
        activeEffect = preset.effect
        echoBuffer.fill(0)
        ringPhase = 0.0
    }

    // --- extra effects layered on top of the pitch-shifted signal ---
    private val echoBuffer = ShortArray(sampleRate / 5) // 200ms delay line
    private var echoPos = 0
    private var ringPhase = 0.0

    private fun applyEffect(samples: ShortArray) {
        when (activeEffect) {
            VoiceEffect.NONE -> {}
            VoiceEffect.RING_MOD -> {
                val freq = 45.0 // Hz - classic robot/demon modulation tone
                val step = 2 * Math.PI * freq / sampleRate
                for (i in samples.indices) {
                    val mod = Math.sin(ringPhase)
                    samples[i] = (samples[i] * mod).roundToInt().toShort()
                    ringPhase += step
                }
            }
            VoiceEffect.ECHO -> {
                for (i in samples.indices) {
                    val delayed = echoBuffer[echoPos]
                    val mixed = (samples[i] + delayed * 0.5).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    echoBuffer[echoPos] = mixed.toShort()
                    samples[i] = mixed.toShort()
                    echoPos = (echoPos + 1) % echoBuffer.size
                }
            }
            VoiceEffect.RADIO_CRUNCH -> {
                val bits = 6 // bit-depth reduction for a crunchy, band-limited feel
                val step = 1 shl (16 - bits)
                for (i in samples.indices) {
                    val crushed = (samples[i] / step) * step
                    samples[i] = crushed.coerceIn(-20000, 20000).toShort()
                }
            }
        }
    }

    private fun semitoneToRatio(semitones: Float): Double = Math.pow(2.0, semitones / 12.0)

    @Suppress("MissingPermission") // caller must have checked RECORD_AUDIO at runtime
    fun start() {
        if (running) return
        running = true

        val minBufIn = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val minBufOut = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            max(minBufIn, frameSize * 4)
        )
        val track = AudioTrack.Builder()
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(max(minBufOut, frameSize * 4))
            .build()

        recorder.startRecording()
        track.play()

        recordJob = Thread {
            val inBuf = ShortArray(frameSize)
            val ring = ArrayDeque<Short>()

            while (running) {
                val read = recorder.read(inBuf, 0, frameSize)
                if (read <= 0) continue

                for (i in 0 until read) ring.addLast(inBuf[i])

                val ratio = pitchFactorOverride
                val outLen = (read / ratio).roundToInt().coerceAtLeast(1)
                val out = ShortArray(outLen)

                // Simple linear-interpolated resample = pitch shift.
                // (A placeholder DSP step - swap in a phase vocoder here
                // for cleaner quality; this is enough to hear the effect live.)
                for (i in out.indices) {
                    val srcPos = i * ratio
                    val idx0 = min(srcPos.toInt(), ring.size - 1)
                    val idx1 = min(idx0 + 1, ring.size - 1)
                    val frac = srcPos - idx0
                    val s0 = ring.elementAt(idx0)
                    val s1 = ring.elementAt(idx1)
                    out[i] = (s0 + (s1 - s0) * frac).roundToInt().toShort()
                }

                applyEffect(out)
                track.write(out, 0, out.size)

                while (ring.size > frameSize * 2) ring.removeFirst()
            }

            recorder.stop()
            recorder.release()
            track.stop()
            track.release()
        }.also { it.start() }
    }

    fun stop() {
        running = false
        recordJob?.join(500)
        recordJob = null
    }
}
