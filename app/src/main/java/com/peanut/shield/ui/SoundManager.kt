package com.peanut.shield.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import com.peanut.shield.R

/**
 * Tiny UI sound/haptic layer. All five sounds are synthesized sine-wave
 * blips (see the generator used when this project was scaffolded) - no
 * external audio assets, so there's nothing to license or swap out unless
 * you want to.
 *
 * Usage: SoundManager.init(context) once (MainActivity does this), then
 * SoundManager.click() / .toggleOn() / .toggleOff() / .success() / .error()
 * from anywhere, optionally passing the view that was tapped to also fire
 * a short haptic tick.
 */
object SoundManager {

    private var pool: SoundPool? = null
    private var idClick = 0
    private var idToggleOn = 0
    private var idToggleOff = 0
    private var idSuccess = 0
    private var idError = 0

    fun init(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()
        pool = p
        idClick = p.load(context, R.raw.click, 1)
        idToggleOn = p.load(context, R.raw.toggle_on, 1)
        idToggleOff = p.load(context, R.raw.toggle_off, 1)
        idSuccess = p.load(context, R.raw.success, 1)
        idError = p.load(context, R.raw.error, 1)
    }

    private fun play(id: Int) {
        pool?.play(id, 0.9f, 0.9f, 1, 0, 1f)
    }

    fun click(haptic: View? = null) {
        play(idClick)
        haptic?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun toggleOn(haptic: View? = null) {
        play(idToggleOn)
        haptic?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    fun toggleOff(haptic: View? = null) {
        play(idToggleOff)
        haptic?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun success(haptic: View? = null) {
        play(idSuccess)
        haptic?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    fun error(haptic: View? = null) {
        play(idError)
        haptic?.performHapticFeedback(HapticFeedbackConstants.REJECT)
    }

    fun release() {
        pool?.release()
        pool = null
    }
}
