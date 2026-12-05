package com.ahmetm4.hyperislandpro

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.*
import android.view.*
import android.widget.*

class IslandOverlayService : Service() {

    private lateinit var wm: WindowManager
    private var island: LinearLayout? = null
    private var expanded = false
    private var timerStart = 0L
    private var media: MediaController? = null
    private var visible = false

    private val handler = Handler(Looper.getMainLooper())

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshContent()
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            refreshContent()
            handler.postDelayed(this, 1000)
        }
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                "island_active",
                "HyperIsland Pro",
                NotificationManager.IMPORTANCE_MIN
            )
        )

        val notification = Notification.Builder(this, "island_active")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("HyperIsland Pro active")
            .setContentText("Island service is running")
            .build()

        startForeground(41, notification)

        registerReceiver(
            receiver,
            IntentFilter(ACTION_REFRESH),
            RECEIVER_NOT_EXPORTED
        )

        showIsland()
        refreshContent()
        handler.post(tick)
    }

    private fun pillBg(expand: Boolean) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(if (expand) 28 else 30).toFloat()
            setColor(Color.rgb(8, 8, 13))
            setStroke(dp(1), Color.argb(150, 133, 105, 205))
        }

    private fun label(
        value: String,
        size: Float = 12f,
        color: Int = Color.WHITE
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        typeface = Typeface.create(
            "sans-serif-medium",
            Typeface.NORMAL
        )
    }

    private fun showIsland() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = pillBg(false)
            setPadding(dp(15), dp(9), dp(15), dp(9))
        }

        box.setOnClickListener {
            expanded = !expanded
            refreshContent()
        }

        island = box
        box.visibility = View.GONE

        val params = WindowManager.LayoutParams(
            dp(190),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(10)
        }

        wm.addView(box, params)
    }

    private fun refreshMedia() {
        try {
            val manager =
                getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager

            val component =
                ComponentName(this, IslandNotificationListener::class.java)

            val sessions = manager.getActiveSessions(component)

            media = sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: sessions.firstOrNull()

        } catch (_: Exception) {
            media = null
        }
    }

    private fun refreshContent() {
        val root = island ?: return

        refreshMedia()

        val battery = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = battery?.getIntExtra("level", -1) ?: -1
        val status = battery?.getIntExtra("status", -1) ?: -1
        val charging = status == 2 || status == 5

        val controller = media
        val metadata = controller?.metadata
        val state = controller?.playbackState

        val playing = state?.state == PlaybackState.STATE_PLAYING

        val song = metadata
            ?.getString(MediaMetadata.METADATA_KEY_TITLE)
            .orEmpty()

        val artist = metadata
            ?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            .orEmpty()

        val prefs = getSharedPreferences("island", MODE_PRIVATE)

        val notificationTitle =
            prefs.getString("notification_title", "").orEmpty()

        val notificationBody =
            prefs.getString("notification_body", "").orEmpty()

        val notificationTime =
            prefs.getLong("notification_time", 0L)

        val freshNotification =
            System.currentTimeMillis() - notificationTime < 12000 &&
                notificationTitle.isNotBlank()

        val active = playing || freshNotification || charging

        if (!active) {
            if (visible) {
                root.animate()
                    .alpha(0f)
                    .setDuration(180)
                    .withEndAction {
                        root.visibility = View.GONE
                    }
                    .start()
                visible = false
            }
            return
        }

        if (!visible) {
            root.visibility = View.VISIBLE
            root.alpha = 0f
            root.animate().alpha(1f).setDuration(220).start()
            visible = true
        }

        root.removeAllViews()
        root.background = pillBg(expanded)

        val headline = when {
            playing && song.isNotBlank() -> "♫  ${song.take(24)}"
            playing -> "♫  Now Playing"
            freshNotification -> "●  ${notificationTitle.take(24)}"
            charging -> "⚡  $level%"
            else -> ""
        }

        root.addView(label(headline, 12f))

        if (expanded) {
            root.addView(
                label(
                    if (playing) "NOW PLAYING" else "QUICK STATUS",
                    9f,
                    Color.rgb(174, 151, 225)
                )
            )

            if (song.isNotBlank()) {
                root.addView(label(song, 13f))
                if (artist.isNotBlank()) {
                    root.addView(label(artist, 11f, Color.LTGRAY))
                }
            }

            val controls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            fun control(symbol: String, action: () -> Unit) {
                val view = label(
                    symbol,
                    19f,
                    Color.rgb(210, 190, 255)
                )

                view.setPadding(dp(13), dp(8), dp(13), dp(8))
                view.setOnClickListener { action() }
                controls.addView(view)
            }

            control("|◀") {
                controller?.transportControls?.skipToPrevious()
            }

            control(if (playing) "Ⅱ" else "▶") {
                if (playing) {
                    controller?.transportControls?.pause()
                } else {
                    controller?.transportControls?.play()
                }
            }

            control("▶|") {
                controller?.transportControls?.skipToNext()
            }

            root.addView(controls)

            root.addView(
                label(
                    "BATTERY  $level%${if (charging) " · CHARGING" else ""}",
                    10f,
                    Color.LTGRAY
                )
            )

            if (freshNotification) {
                root.addView(
                    label(
                        notificationTitle,
                        12f
                    )
                )

                root.addView(
                    label(
                        notificationBody.take(100),
                        10f,
                        Color.LTGRAY
                    )
                )
            }

            val elapsed = if (timerStart == 0L) {
                "Timer stopped"
            } else {
                "Timer · ${(System.currentTimeMillis() - timerStart) / 1000}s"
            }

            root.addView(label(elapsed, 10f, Color.LTGRAY))

            val timer = label(
                if (timerStart == 0L) "START TIMER" else "STOP TIMER",
                10f,
                Color.rgb(210, 190, 255)
            )

            timer.setPadding(0, dp(7), 0, dp(3))

            timer.setOnClickListener {
                timerStart =
                    if (timerStart == 0L) System.currentTimeMillis()
                    else 0L

                refreshContent()
            }

            root.addView(timer)
        }

        val params = root.layoutParams as? WindowManager.LayoutParams

        if (params != null) {
            params.width = dp(if (expanded) 300 else 190)
            wm.updateViewLayout(root, params)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ) = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacks(tick)

        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
        }

        try {
            island?.let { wm.removeView(it) }
        } catch (_: Exception) {
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_REFRESH =
            "com.ahmetm4.hyperislandpro.REFRESH"
    }
}
