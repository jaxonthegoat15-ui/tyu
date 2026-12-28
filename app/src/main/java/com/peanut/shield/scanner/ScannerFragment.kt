package com.peanut.shield.scanner

import android.content.pm.PackageManager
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

private data class Grant(val pkg: String, val label: String, val permission: String, val shortName: String)

private val WATCHED = mapOf(
    "android.permission.CAMERA" to "Camera",
    "android.permission.RECORD_AUDIO" to "Microphone",
    "android.permission.ACCESS_FINE_LOCATION" to "Precise location",
    "android.permission.ACCESS_COARSE_LOCATION" to "Location",
    "android.permission.READ_CONTACTS" to "Contacts",
    "android.permission.READ_SMS" to "SMS",
    "android.permission.READ_CALL_LOG" to "Call log"
)

class ScannerFragment : Fragment(R.layout.fragment_scanner) {

    private val grants = mutableListOf<Grant>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pm = requireContext().packageManager
        grants.clear()

        for (pkgInfo in pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)) {
            val granted = pkgInfo.requestedPermissions ?: continue
            val flags = pkgInfo.requestedPermissionsFlags ?: continue
            for (i in granted.indices) {
                val perm = granted[i]
                val isGranted = (flags[i] and PackageInfoCompatFlag) != 0
                if (isGranted && WATCHED.containsKey(perm)) {
                    val label = pm.getApplicationLabel(pkgInfo.applicationInfo!!).toString()
                    grants.add(Grant(pkgInfo.packageName, label, perm, WATCHED.getValue(perm)))
                }
            }
        }

        val adapter = object : ArrayAdapter<Grant>(requireContext(), 0, grants) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_app_row, parent, false)
                val g = grants[position]
                row.findViewById<TextView>(R.id.rowLabel).text = "${g.label} - ${g.shortName}"
                val action = row.findViewById<MaterialButton>(R.id.rowAction)
                action.text = "Revoke"
                action.setOnClickListener {
                    Shell.cmd("pm revoke ${g.pkg} ${g.permission}").submit { result ->
                        if (result.isSuccess) {
                            SoundManager.success(action)
                            grants.remove(g)
                            notifyDataSetChanged()
                        } else {
                            SoundManager.error(action)
                        }
                    }
                }
                return row
            }
        }
        view.findViewById<ListView>(R.id.scannerList).adapter = adapter
    }

    companion object {
        // PackageInfo.REQUESTED_PERMISSION_GRANTED
        private const val PackageInfoCompatFlag = 0x00000002
    }
}
