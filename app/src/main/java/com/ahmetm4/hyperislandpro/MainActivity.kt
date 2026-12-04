package com.ahmetm4.hyperislandpro

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 9, 13)
        window.navigationBarColor = Color.rgb(9, 9, 13)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(34), dp(24), dp(24))
            setBackgroundColor(Color.rgb(9, 9, 13))
        }
        root.addView(TextView(this).apply {
            text = "HYPERISLAND PRO"
            setTextColor(Color.rgb(190, 170, 255)); textSize = 12f
            letterSpacing = .18f; typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Your screen.\nReimagined."
            setTextColor(Color.WHITE); textSize = 32f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(8))
        })
        root.addView(TextView(this).apply {
            text = "Premium floating island for HyperOS 2 · Android 15"
            setTextColor(Color.rgb(160, 160, 175)); textSize = 14f
            setPadding(0, 0, 0, dp(26))
        })
        val status = TextView(this).apply {
            text = "SETUP · 2 PERMISSIONS REQUIRED"
            setTextColor(Color.rgb(190, 170, 255)); textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(14))
        }
        root.addView(status)
        fun addButton(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label; isAllCaps = false; textSize = 15f
                setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(43, 38, 61))
                setOnClickListener { action() }
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)).apply { bottomMargin = dp(12) }
            })
        }
        addButton("1 · Allow display over other apps") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        addButton("2 · Enable notification access") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        addButton("START HYPERISLAND") {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
            }
            if (Settings.canDrawOverlays(this)) {
                val i = Intent(this, IslandOverlayService::class.java)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
                status.text = "ISLAND STARTED · TAP THE PILL"
            } else status.text = "PLEASE ENABLE OVERLAY PERMISSION FIRST"
        }
        root.addView(TextView(this).apply {
            text = "Includes live battery status, charging state, notification summaries, media-session controls when supported, call-state indicator and a built-in timer display. Android requires you to grant overlay and notification access manually."
            setTextColor(Color.rgb(130, 130, 145)); textSize = 12f
            setPadding(0, dp(18), 0, 0)
        })
        setContentView(root)
    }
}
