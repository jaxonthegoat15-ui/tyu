package com.peanut.shield.firewall

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.peanut.shield.R
import com.peanut.shield.ui.SoundManager
import com.topjohnwu.superuser.Shell

/**
 * Blocks an individual app's network access by UID, using a root iptables
 * OUTPUT rule - the same mechanism commercial "per-app firewall" tools use,
 * just invoked directly instead of through adb.
 */
class FirewallFragment : Fragment(R.layout.fragment_firewall) {

    private val prefsName = "firewall_blocklist"
    private lateinit var blocked: MutableSet<String>
    private lateinit var apps: List<ApplicationInfo>

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        blocked = (prefs.getStringSet("blocked", emptySet()) ?: emptySet()).toMutableSet()

        val pm = requireContext().packageManager
        apps = pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null } // user-facing apps only
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }

        val adapter = object : ArrayAdapter<ApplicationInfo>(requireContext(), 0, apps) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_app_row, parent, false)
                val info = apps[position]
                val label = row.findViewById<TextView>(R.id.rowLabel)
                val action = row.findViewById<MaterialButton>(R.id.rowAction)

                label.text = pm.getApplicationLabel(info).toString()
                val isBlocked = info.packageName in blocked
                action.text = if (isBlocked) "Unblock" else "Block"

                action.setOnClickListener {
                    val willBlock = info.packageName !in blocked
                    toggleBlock(info)
                    if (willBlock) SoundManager.toggleOn(action) else SoundManager.toggleOff(action)
                    notifyDataSetChanged()
                }
                return row
            }
        }
        view.findViewById<ListView>(R.id.firewallList).adapter = adapter
    }

    private fun toggleBlock(info: ApplicationInfo) {
        val uid = info.uid
        val pkg = info.packageName
        if (pkg in blocked) {
            Shell.cmd("iptables -D OUTPUT -m owner --uid-owner $uid -j DROP").submit()
            blocked.remove(pkg)
        } else {
            Shell.cmd("iptables -A OUTPUT -m owner --uid-owner $uid -j DROP").submit()
            blocked.add(pkg)
        }
        requireContext().getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .edit().putStringSet("blocked", blocked).apply()
    }
}
