package com.example.autoconnect

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class MonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val CHANNEL_ID = "autoconnect_monitor"
    private val CHECK_INTERVAL_MS = 2 * 60 * 1000L

    private val KEEP_WIFI_ON = true
    private val KEEP_DATA_ON = true
    private val KEEP_HOTSPOT_ON = true

    private val checkRunnable = object : Runnable {
        override fun run() {
            checkAndFix()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    private val hotspotReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val state = intent?.getIntExtra("wifi_state", -1) ?: -1
            val on = state == 13
            getSharedPreferences("autoconnect", Context.MODE_PRIVATE)
                .edit().putBoolean("hotspot_on", on).apply()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(1, buildNotification("Monitoring WiFi / Data / Hotspot"))
        try {
            registerReceiver(hotspotReceiver, IntentFilter("android.net.wifi.WIFI_AP_STATE_CHANGED"))
        } catch (e: Exception) { }
        handler.post(checkRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkRunnable)
        try { unregisterReceiver(hotspotReceiver) } catch (e: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun checkAndFix() {
        val svc = ToggleAccessibilityService.instance ?: return

        if (KEEP_WIFI_ON && !isWifiOn()) {
            openAndFix("android.settings.panel.action.INTERNET_CONNECTIVITY", wantOn = true)
            return
        }
        if (KEEP_DATA_ON && !isMobileDataOn()) {
            openAndFix(android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS, wantOn = true)
            return
        }
        if (KEEP_HOTSPOT_ON && !isHotspotOn()) {
            openAndFix("android.settings.TETHER_SETTINGS", wantOn = true)
            return
        }
    }

    private fun openAndFix(action: String, wantOn: Boolean) {
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            return
        }
        handler.postDelayed({
            ToggleAccessibilityService.instance?.trySetFirstToggle(wantOn)
            handler.postDelayed({
                ToggleAccessibilityService.instance?.performGlobalAction(
                    android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
                )
            }, 1200)
        }, 900)
    }

    private fun isWifiOn(): Boolean {
        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return wm.isWifiEnabled
    }

    private fun isMobileDataOn(): Boolean {
        val cm = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    private fun isHotspotOn(): Boolean {
        val prefs = getSharedPreferences("autoconnect", Context.MODE_PRIVATE)
        return prefs.getBoolean("hotspot_on", false)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Auto Connect", NotificationManager.IMPORTANCE_MIN)
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Auto Connect running")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setOngoing(true)
            .build()
    }
}
