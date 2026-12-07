package com.example.autoconnect

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusText: TextView

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    fun tv(t: String, size: Float = 14f, color: Int = Color.BLACK) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color)
    }

    fun btn(t: String, action: () -> Unit) = Button(this).apply {
        text = t
        setOnClickListener { action() }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(24))
        }

        root.addView(tv("Auto Connect Setup", 22f).apply { setPadding(0, 0, 0, dp(8)) })
        root.addView(tv("3 steps, one time only. Do them in order:", 14f, Color.DKGRAY)
            .apply { setPadding(0, 0, 0, dp(20)) })

        root.addView(tv("Step 1: Enable Accessibility Service", 16f).apply { setPadding(0, dp(12), 0, dp(4)) })
        root.addView(tv("Find \"Auto Connect\" in the list and turn it on.", 12f, Color.GRAY))
        root.addView(btn("Open Accessibility Settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })

        root.addView(tv("Step 2: Allow to run in background", 16f).apply { setPadding(0, dp(20), 0, dp(4)) })
        root.addView(tv("Stops the phone from killing this app to save battery.", 12f, Color.GRAY))
        root.addView(btn("Ignore Battery Optimization") {
            try {
                val pm = getSystemService(POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                    val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    i.data = Uri.parse("package:$packageName")
                    startActivity(i)
                } else {
                    statusText.text = "Already ignoring battery optimization."
                }
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })

        root.addView(tv("Step 3: Start monitoring", 16f).apply { setPadding(0, dp(20), 0, dp(4)) })
        root.addView(tv("Checks every 2 minutes and turns WiFi / Data / Hotspot back on if off.", 12f, Color.GRAY))
        root.addView(btn("Start Auto Connect") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
                }
            }
            val intent = Intent(this, MonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            statusText.text = "Auto Connect is now running."
        })

        statusText = tv("", 13f, Color.parseColor("#2E7D32")).apply { setPadding(0, dp(20), 0, 0) }
        root.addView(statusText)

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
