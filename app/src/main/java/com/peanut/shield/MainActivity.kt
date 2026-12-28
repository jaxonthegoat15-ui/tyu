package com.peanut.shield

import android.os.Build
import android.os.Bundle
import android.view.PointerIcon
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.peanut.shield.ui.SoundManager
import com.peanut.shield.ui.VoiceChangerFragment
import com.peanut.shield.ui.VpnFragment
import com.peanut.shield.terminal.TerminalFragment
import com.peanut.shield.firewall.FirewallFragment
import com.peanut.shield.tracker.TrackerBlockerFragment
import com.peanut.shield.scanner.ScannerFragment

/**
 * Peanut Shield tabs:
 *   1. VPN       - whole-device WireGuard tunnel (own VPS endpoint)
 *   2. Voice     - real-time pitch/tone voice changer, unlimited presets
 *   3. Firewall  - per-app network blocking (root iptables)
 *   4. Trackers  - hosts-file ad/tracker blocking (root)
 *   5. Scanner   - dangerous-permission audit + revoke (root pm)
 *   6. Terminal  - raw root shell for anything else
 *
 * VPN and Voice work on a stock, unrooted Quest. Firewall, Trackers,
 * Scanner and Terminal all require root and will say so plainly if it
 * isn't available rather than pretending to work.
 */
class MainActivity : AppCompatActivity() {

    private val tabTitles = listOf("VPN", "Voice", "Firewall", "Trackers", "Scanner", "Terminal")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        SoundManager.init(this)

        // Custom glowing-dot cursor for the controller-ray pointer, instead
        // of the stock system arrow, on the whole window.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val customCursor = PointerIcon.load(resources, R.drawable.pointer_custom)
            findViewById<View>(R.id.rootContainer).pointerIcon = customCursor
        }

        val viewPager = findViewById<ViewPager2>(R.id.viewPager)
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)

        viewPager.adapter = object : FragmentStateAdapter(this as FragmentActivity) {
            override fun getItemCount(): Int = tabTitles.size
            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> VpnFragment()
                1 -> VoiceChangerFragment()
                2 -> FirewallFragment()
                3 -> TrackerBlockerFragment()
                4 -> ScannerFragment()
                else -> TerminalFragment()
            }
        }
        viewPager.offscreenPageLimit = tabTitles.size - 1

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()
    }

    override fun onDestroy() {
        super.onDestroy()
        SoundManager.release()
    }
}
