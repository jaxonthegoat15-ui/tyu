package com.peanut.shield.tracker

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.peanut.shield.R
import com.peanut.shield.ui.SoundManager
import com.topjohnwu.superuser.Shell

/**
 * Blocks known tracker/ad domains at the system level by pointing them at
 * 127.0.0.1 in /etc/hosts - the same approach tools like AdAway use.
 * Needs root (to remount /system read-write); marks its own block with
 * START/END markers so "restore" only ever removes what it added.
 */
class TrackerBlockerFragment : Fragment(R.layout.fragment_tracker) {

    private val marker = "# peanut-shield-tracker-block"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val status = view.findViewById<TextView>(R.id.trackerStatus)
        val enableBtn = view.findViewById<MaterialButton>(R.id.btnEnableTracker)
        val disableBtn = view.findViewById<MaterialButton>(R.id.btnDisableTracker)

        enableBtn.setOnClickListener {
            status.text = "Applying..."
            val entries = TrackerList.domains.joinToString("\n") { "127.0.0.1 $it" }
            val script = """
                mount -o rw,remount /system 2>/dev/null || mount -o rw,remount / 2>/dev/null
                if ! grep -q '$marker START' /etc/hosts 2>/dev/null; then
                  { echo '$marker START'; echo '$entries'; echo '$marker END'; } >> /etc/hosts
                fi
            """.trimIndent()
            Shell.cmd(script).submit { result ->
                if (result.isSuccess) {
                    status.text = "Enabled - ${TrackerList.domains.size} domains blocked"
                    SoundManager.success(enableBtn)
                } else {
                    status.text = "Failed (needs root + a /system that can be remounted): ${result.err.joinToString(" ")}"
                    SoundManager.error(enableBtn)
                }
            }
        }

        disableBtn.setOnClickListener {
            status.text = "Restoring..."
            val script = """
                mount -o rw,remount /system 2>/dev/null || mount -o rw,remount / 2>/dev/null
                sed -i '/$marker START/,/$marker END/d' /etc/hosts
            """.trimIndent()
            Shell.cmd(script).submit { result ->
                if (result.isSuccess) {
                    status.text = "Restored"
                    SoundManager.click(disableBtn)
                } else {
                    status.text = "Failed: ${result.err.joinToString(" ")}"
                    SoundManager.error(disableBtn)
                }
            }
        }
    }
}
