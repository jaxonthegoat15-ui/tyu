package com.peanut.shield.ui

import android.net.VpnService
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.peanut.shield.R
import com.peanut.shield.vpn.WireGuardManager
import com.peanut.shield.ui.SoundManager
import com.wireguard.android.backend.Tunnel

class VpnFragment : Fragment(R.layout.fragment_vpn) {

    private lateinit var manager: WireGuardManager
    private var connected = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        manager = WireGuardManager(requireContext())

        val statusLabel = view.findViewById<TextView>(R.id.vpnStatusLabel)
        val toggleBtn = view.findViewById<Button>(R.id.btnToggleVpn)
        val configInput = view.findViewById<EditText>(R.id.configInput)
        val saveBtn = view.findViewById<Button>(R.id.btnSaveConfig)

        saveBtn.setOnClickListener {
            val text = configInput.text.toString()
            if (text.isBlank()) {
                Toast.makeText(requireContext(), "Paste a config first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            try {
                manager.setConfigText(text)
                SoundManager.success(saveBtn)
                Toast.makeText(requireContext(), "Config saved", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                SoundManager.error(saveBtn)
                Toast.makeText(requireContext(), "Bad config: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        toggleBtn.setOnClickListener {
            if (!manager.isConfigured()) {
                Toast.makeText(requireContext(), "Save a WireGuard config first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Android requires explicit user consent for any app to act as a VPN.
            val consentIntent = VpnService.prepare(requireContext())
            if (consentIntent != null && !connected) {
                startActivityForResult(consentIntent, REQUEST_VPN_CONSENT)
                return@setOnClickListener
            }

            toggleTunnel(statusLabel, toggleBtn)
        }
    }

    private fun toggleTunnel(statusLabel: TextView, toggleBtn: Button) {
        if (connected) {
            manager.disconnect()
            connected = false
            statusLabel.text = "Disconnected"
            toggleBtn.text = "Connect"
            SoundManager.toggleOff(toggleBtn)
        } else {
            manager.connect { state ->
                activity?.runOnUiThread {
                    statusLabel.text = if (state == Tunnel.State.UP) "Connected - all traffic tunneled"
                    else "Disconnected"
                }
            }
            connected = true
            statusLabel.text = "Connecting..."
            toggleBtn.text = "Disconnect"
            SoundManager.toggleOn(toggleBtn)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VPN_CONSENT && resultCode == -1 /* RESULT_OK */) {
            val view = view ?: return
            toggleTunnel(
                view.findViewById(R.id.vpnStatusLabel),
                view.findViewById(R.id.btnToggleVpn)
            )
        }
    }

    companion object {
        private const val REQUEST_VPN_CONSENT = 1001
    }
}
