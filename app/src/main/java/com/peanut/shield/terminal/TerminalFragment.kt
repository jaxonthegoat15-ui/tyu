package com.peanut.shield.terminal

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.peanut.shield.R
import com.peanut.shield.ui.SoundManager
import com.peanut.shield.voice.RootAudioInjector
import com.topjohnwu.superuser.Shell

/**
 * A real root shell, in-app. Anything you could run over `adb shell`
 * (as root) runs here directly on-device - useful for the privacy-related
 * commands the other tabs don't cover yet: custom iptables rules, `pm`
 * permission commands, `settings put` tweaks, `ip`/`netstat` inspection,
 * mounting /system read-write, etc.
 *
 * This is a thin, honest wrapper - it does not sandbox, confirm, or filter
 * commands. Root shells can break your device if misused; that's true of
 * any terminal and isn't specific to this app.
 */
class TerminalFragment : Fragment(R.layout.fragment_terminal) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rootStatus = view.findViewById<TextView>(R.id.terminalRootStatus)
        val output = view.findViewById<TextView>(R.id.terminalOutput)
        val scroll = view.findViewById<ScrollView>(R.id.terminalScroll)
        val input = view.findViewById<EditText>(R.id.terminalInput)
        val runBtn = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnRunCmd)

        val hasRoot = RootAudioInjector.isRootAvailable()
        rootStatus.text = if (hasRoot) "Root shell ready" else "No root detected - commands will likely fail"

        fun appendLine(text: String) {
            output.append("\n$text")
            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        }

        fun runCommand() {
            val cmd = input.text.toString().trim()
            if (cmd.isEmpty()) return
            appendLine("$ $cmd")
            input.text.clear()

            Shell.cmd(cmd).submit { result ->
                result.out.forEach { appendLine(it) }
                result.err.forEach { appendLine("! $it") }
                appendLine("[exit ${result.code}]\n$ ")
                if (result.isSuccess) SoundManager.click(runBtn) else SoundManager.error(runBtn)
            }
        }

        runBtn.setOnClickListener { runCommand() }
        input.setOnEditorActionListener { _, _, _ -> runCommand(); true }
    }
}
