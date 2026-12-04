package com.ahmetm4.hyperislandpro

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.*
import android.media.session.PlaybackState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IslandOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var pill: LinearLayout? = null
    private var expanded = false
    private var timerStarted = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val update = object : Runnable { override fun run() { refresh(); handler.postDelayed(this, 1500) } }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val channel = "hyper_island_running"
        if (Build.VERSION.SDK_INT >= 26) {
            val c = NotificationChannel(channel, "HyperIsland Pro", NotificationManager.IMPORTANCE_MIN)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(c)
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel)
            .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("HyperIsland Pro is active")
            .setContentText("Your floating island is running").build()
        else Notification.Builder(this).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("HyperIsland Pro is active").build()
        startForeground(7, notification)
        registerReceiver(powerReceiver, IntentFilter().apply { addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED); addAction(Intent.ACTION_BATTERY_CHANGED) })
        showPill(); handler.post(update)
    }

    private val powerReceiver = object : BroadcastReceiver() { override fun onReceive(context: Context?, intent: Intent?) { refresh() } }
    private fun background(expand: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(if (expand) 25 else 30).toFloat()
        setColor(Color.argb(242, 12, 12, 17))
        setStroke(dp(1), Color.argb(110, 150, 125, 220))
    }
    private fun showPill() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = background(false); setPadding(dp(15), dp(9), dp(15), dp(9))
        }
        container.addView(TextView(this).apply {
            tag = "headline"; text = "●  HYPERISLAND"; textSize = 12f
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        container.setOnClickListener { expanded = !expanded; rebuild() }
        pill = container
        val params = WindowManager.LayoutParams(
            dp(190), WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = dp(12) }
        wm.addView(container, params)
    }
    private fun rebuild() {
        val old = pill ?: return
        try { wm.removeView(old) } catch (_: Exception) { }
        showPill(); refresh()
    }
    private fun refresh() {
        val root = pill ?: return
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra("level", -1) ?: -1
        val charging = battery?.getIntExtra("status", -1) == android.os.BatteryManager.BATTERY_STATUS_CHARGING || battery?.getIntExtra("status", -1) == android.os.BatteryManager.BATTERY_STATUS_FULL
        val prefs = getSharedPreferences("island", MODE_PRIVATE)
        val title = prefs.getString("last_title", "")?.takeIf { it.isNotBlank() } ?: "Ready for activity"
        val text = prefs.getString("last_text", "")?.takeIf { it.isNotBlank() } ?: "Tap to expand"
        val headline = root.findViewWithTag<TextView>("headline")
        headline?.text = if (charging) "⚡  $level% CHARGING" else "●  HYPERISLAND  ·  $level%"
        if (expanded && root.childCount == 1) {
            root.background = background(true)
            root.addView(TextView(this).apply { this.text = "${title}\n${text}"; setTextColor(Color.WHITE); textSize = 12f; gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(8)) })
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
            fun action(label: String, callback: () -> Unit) { row.addView(TextView(this).apply { this.text = label; textSize = 17f; setTextColor(Color.rgb(205,190,255)); setPadding(dp(10), dp(7), dp(10), dp(7)); setOnClickListener { callback() } }) }
            action("◀") { IslandMedia.controller?.transportControls?.skipToPrevious() }
            action("▶/Ⅱ") {
                val c = IslandMedia.controller
                if (c?.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c?.transportControls?.play()
            }
            action("▶▶") { IslandMedia.controller?.transportControls?.skipToNext() }
            action("⏱") { if (timerStarted == 0L) timerStarted = System.currentTimeMillis() else timerStarted = 0L; refresh() }
            root.addView(row)
            root.addView(TextView(this).apply {
                this.text = if (timerStarted == 0L) "TIMER  ·  tap ⏱ to start" else "TIMER  ·  ${((System.currentTimeMillis()-timerStarted)/1000)} sec"
                setTextColor(Color.LTGRAY); textSize = 10f; gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(3))
            })
        } else if (!expanded && root.childCount > 1) {
            root.removeViews(1, root.childCount - 1); root.background = background(false)
        }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onDestroy() {
        handler.removeCallbacks(update)
        try { unregisterReceiver(powerReceiver) } catch (_: Exception) { }
        try { pill?.let { wm.removeView(it) } } catch (_: Exception) { }
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
    companion object { @Volatile var refreshRequested = false }
}
