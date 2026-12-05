package com.ahmetm4.hyperislandpro

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 8, 13); window.navigationBarColor = Color.rgb(8, 8, 13)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(30), dp(22), dp(24)); setBackgroundColor(Color.rgb(8,8,13)) }
        root.addView(TextView(this).apply { text = "HYPERISLAND PRO"; setTextColor(Color.rgb(190,165,255)); textSize=13f; letterSpacing=.18f; typeface=Typeface.DEFAULT_BOLD })
        root.addView(TextView(this).apply { text="A smarter island.\nBuilt for HyperOS."; setTextColor(Color.WHITE); textSize=30f; typeface=Typeface.create("sans-serif",Typeface.BOLD); setPadding(0,dp(14),0,dp(8)) })
        root.addView(TextView(this).apply { text="HyperOS 2 · Android 15 · Redmi 12"; setTextColor(Color.LTGRAY); textSize=14f; setPadding(0,0,0,dp(22)) })
        status = TextView(this).apply { setTextColor(Color.rgb(190,165,255)); textSize=13f; typeface=Typeface.DEFAULT_BOLD; setPadding(0,dp(8),0,dp(14)) }; root.addView(status)
        fun button(label:String, action:()->Unit) { root.addView(Button(this).apply { text=label; isAllCaps=false; textSize=14f; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(48,40,68)); setOnClickListener{action()}; layoutParams=LinearLayout.LayoutParams(-1,dp(52)).apply{bottomMargin=dp(10)} }) }
        button("1 · Allow display over other apps") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        button("2 · Enable notification access") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        button("3 · Allow notifications") { if(Build.VERSION.SDK_INT>=33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),33) }
        button("START HYPERISLAND") {
            if (!Settings.canDrawOverlays(this)) { status.text="Overlay permission is required"; return@button }
            val i=Intent(this,IslandOverlayService::class.java)
            if(Build.VERSION.SDK_INT>=26) startForegroundService(i) else startService(i)
            status.text="Island is running · Tap the pill to expand"
        }
        button("STOP HYPERISLAND") { stopService(Intent(this,IslandOverlayService::class.java)); status.text="Island stopped" }
        root.addView(TextView(this).apply { text="Notification access is used only to show notification previews. Media controls use Android media sessions. Both permissions are controlled by you in system settings."; setTextColor(Color.GRAY); textSize=12f; setPadding(0,dp(18),0,0) })
        setContentView(root)
    }
    override fun onResume(){super.onResume(); if(::status.isInitialized){ val overlay=Settings.canDrawOverlays(this); status.text=if(overlay) "OVERLAY READY · Notification access: ${isListenerEnabled()}" else "SETUP REQUIRED · Enable overlay permission" }}
    private fun isListenerEnabled():Boolean { val enabled=android.provider.Settings.Secure.getString(contentResolver,"enabled_notification_listeners") ?: return false; return enabled.contains(packageName) }
}
