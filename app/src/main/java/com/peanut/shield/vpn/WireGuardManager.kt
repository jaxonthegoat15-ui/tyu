package com.peanut.shield.vpn

import android.content.Context
import com.wireguard.android.backend.Backend
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.StringReader

/**
 * Thin wrapper around WireGuard's official Android backend.
 *
 * This is what actually creates the VpnService tunnel and routes all
 * device traffic through whatever WireGuard config you give it - e.g.
 * the peanut-shield-client.conf printed by vps-setup/setup-wireguard-server.sh.
 *
 * Usage from the VPN tab:
 *   val manager = WireGuardManager(context)
 *   manager.setConfigText(pastedConfText)   // from a text box or imported file
 *   manager.connect()                        // prompts the system VPN consent dialog
 *   manager.disconnect()
 */
class WireGuardManager(context: Context) {

    private val backend: Backend = GoBackend(context)
    private var config: Config? = null
    private var tunnel: SimpleTunnel? = null

    private class SimpleTunnel(private val name: String) : Tunnel {
        override fun getName(): String = name
        var onStateChanged: ((Tunnel.State) -> Unit)? = null
        override fun onStateChange(newState: Tunnel.State) {
            onStateChanged?.invoke(newState)
        }
    }

    /** Parse a raw WireGuard .conf file's text (the client config from the VPS script). */
    fun setConfigText(confText: String) {
        config = Config.parse(StringReader(confText))
    }

    fun isConfigured(): Boolean = config != null

    fun connect(onState: (Tunnel.State) -> Unit = {}) {
        val cfg = config ?: error("No WireGuard config loaded yet")
        val t = SimpleTunnel("peanut-shield").also { it.onStateChanged = onState }
        tunnel = t
        backend.setState(t, Tunnel.State.UP, cfg)
    }

    fun disconnect() {
        val t = tunnel ?: return
        backend.setState(t, Tunnel.State.DOWN, config)
    }

    fun currentState(): Tunnel.State {
        val t = tunnel ?: return Tunnel.State.DOWN
        return backend.getState(t)
    }
}
