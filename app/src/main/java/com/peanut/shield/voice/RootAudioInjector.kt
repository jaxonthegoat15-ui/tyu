package com.peanut.shield.voice

import com.topjohnwu.superuser.Shell

/**
 * System-wide voice injection into OTHER apps (VRChat etc.) genuinely
 * requires root - there's no sandbox-respecting way around that on stock
 * Android. This class is a stub: it only checks whether root is available
 * right now, so the Voice tab can show/hide the "inject system-wide" option
 * honestly instead of promising something that can't work.
 *
 * Once your Quest is rooted again (Magisk/whatever "tirumisu" ships), the
 * actual injection path is:
 *   - a Magisk module or audio HAL hook that exposes a virtual input device
 *     (similar in spirit to desktop tools like VB-Cable), OR
 *   - an LD_PRELOAD / audioserver hook that substitutes the pitch-shifted
 *     stream for the raw mic stream system-wide.
 * Both are real projects on their own - this stub is just the on/off switch
 * and detection logic, ready to wire up to whichever approach once root
 * is back.
 */
object RootAudioInjector {

    fun isRootAvailable(): Boolean {
        return try {
            Shell.getShell().isRoot
        } catch (e: Exception) {
            false
        }
    }

    /** Not implemented yet - returns false until a real injection backend is wired in. */
    fun startSystemWideInjection(): Boolean {
        if (!isRootAvailable()) return false
        // TODO: once root is available again, wire this up to the Magisk
        // module / audio HAL hook described above.
        return false
    }

    fun stopSystemWideInjection() {
        // no-op until startSystemWideInjection is implemented
    }
}
