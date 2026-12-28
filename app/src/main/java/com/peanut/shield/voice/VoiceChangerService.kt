package com.peanut.shield.voice

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Placeholder foreground service declaration (required by Android for
 * any service that uses the microphone while the app isn't in the
 * foreground). Not wired up to anything yet - the current PitchShifter
 * runs fine while Peanut Shield is in the foreground; promote the mic
 * loop into this service if you want it to survive backgrounding.
 */
class VoiceChangerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
