package com.peanut.shield.voice

/**
 * All presets are free-form parameter sets applied locally on-device -
 * there's no usage counter, credit system, or server check anywhere in
 * this app, so there's nothing to run out of.
 */
enum class VoiceEffect { NONE, RING_MOD, ECHO, RADIO_CRUNCH }

data class VoicePreset(
    val label: String,
    val semitones: Float,
    val effect: VoiceEffect = VoiceEffect.NONE
)

object VoicePresets {
    val all = listOf(
        VoicePreset("Custom", 0f),
        VoicePreset("Deep / Monster", -9f),
        VoicePreset("Demon", -6f, VoiceEffect.RING_MOD),
        VoicePreset("Chipmunk", 9f),
        VoicePreset("Helium", 12f),
        VoicePreset("Robot", -1f, VoiceEffect.RING_MOD),
        VoicePreset("Alien", 4f, VoiceEffect.RING_MOD),
        VoicePreset("Radio / Walkie-talkie", -2f, VoiceEffect.RADIO_CRUNCH),
        VoicePreset("Hall / Echo", 0f, VoiceEffect.ECHO),
        VoicePreset("Giant", -12f, VoiceEffect.ECHO)
    )
}
