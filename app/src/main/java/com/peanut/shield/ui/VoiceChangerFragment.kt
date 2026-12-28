package com.peanut.shield.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.peanut.shield.R
import com.peanut.shield.voice.PitchShifter
import com.peanut.shield.voice.RootAudioInjector
import com.peanut.shield.voice.VoicePresets

class VoiceChangerFragment : Fragment(R.layout.fragment_voice) {

    private val shifter = PitchShifter()
    private var running = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pitchLabel = view.findViewById<TextView>(R.id.pitchValueLabel)
        val seekBar = view.findViewById<SeekBar>(R.id.pitchSeekBar)
        val toggleBtn = view.findViewById<Button>(R.id.btnToggleVoice)
        val rootStatusLabel = view.findViewById<TextView>(R.id.rootStatusLabel)
        val systemWideBtn = view.findViewById<Button>(R.id.btnSystemWide)
        val presetSpinner = view.findViewById<Spinner>(R.id.presetSpinner)

        presetSpinner.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item,
            VoicePresets.all.map { it.label }
        )
        presetSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                val preset = VoicePresets.all[position]
                shifter.applyPreset(preset)
                val semis = preset.semitones.toInt()
                seekBar.progress = (semis + 12).coerceIn(0, 24)
                pitchLabel.text = "$semis semitones" + if (preset.effect.name != "NONE") " + ${preset.effect.name.lowercase().replace('_', ' ')}" else ""
                SoundManager.click(presetSpinner)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // SeekBar 0..24 maps to -12..+12 semitones - manual tweaks switch the preset to "Custom"
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val semitones = progress - 12
                pitchLabel.text = "$semitones semitones"
                shifter.setPitchSemitones(semitones.toFloat())
                if (fromUser) presetSpinner.setSelection(0, false) // "Custom"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        toggleBtn.setOnClickListener {
            if (!running) {
                if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(
                        requireActivity(), arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MIC
                    )
                    return@setOnClickListener
                }
                shifter.start()
                running = true
                toggleBtn.text = "Stop live monitor"
                SoundManager.toggleOn(toggleBtn)
            } else {
                shifter.stop()
                running = false
                toggleBtn.text = "Start live monitor"
                SoundManager.toggleOff(toggleBtn)
            }
        }

        // Honest root check - only unlocks the system-wide option if root
        // is genuinely available right now.
        val hasRoot = RootAudioInjector.isRootAvailable()
        rootStatusLabel.text = if (hasRoot)
            "System-wide injection (VRChat etc.): root detected"
        else
            "System-wide injection (VRChat etc.): root not detected - this tab only affects Peanut Shield's own mic monitor until your Quest is rooted again"
        systemWideBtn.isEnabled = hasRoot
        systemWideBtn.setOnClickListener {
            if (!RootAudioInjector.startSystemWideInjection()) {
                SoundManager.error(systemWideBtn)
                Toast.makeText(requireContext(), "System-wide injection backend isn't wired up yet - see RootAudioInjector.kt", Toast.LENGTH_LONG).show()
            } else {
                SoundManager.success(systemWideBtn)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (running) shifter.stop()
    }

    companion object {
        private const val REQUEST_MIC = 2001
    }
}
