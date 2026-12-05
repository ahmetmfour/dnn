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
import android.provider.Settings
import android.view.*
import android.widget.*

class IslandOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var island: LinearLayout?=null
    private var expanded=false
    private var timerStart=0L
    private val handler=Handler(Looper.getMainLooper())
    private var media:MediaController?=null
    private val receiver=object:BroadcastReceiver(){ override fun onReceive(c:Context?,i:Intent?){ refreshContent() } }
    private val tick=object:Runnable { override fun run(){ refreshContent(); handler.postDelayed(this,1000) } }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    override fun onCreate(){super.onCreate(); wm=getSystemService(WINDOW_SERVICE) as WindowManager
        val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("island_active","HyperIsland Pro",NotificationManager.IMPORTANCE_MIN))
        val notification=Notification.Builder(this,"island_active").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("HyperIsland Pro active").setContentText("Floating island is running").build()
        startForeground(41,notification)
        registerReceiver(receiver,IntentFilter(ACTION_REFRESH),RECEIVER_NOT_EXPORTED)
        showIsland(); refreshMedia(); handler.post(tick)
    }
    private fun pillBg(expand:Boolean)=GradientDrawable().apply{shape=GradientDrawable.RECTANGLE;cornerRadius=dp(if(expand)26 else 30).toFloat();setColor(Color.argb(248,9,9,14));setStroke(dp(1),Color.argb(150,133,105,205))}
    private fun label(value:String,size:Float=12f,color:Int=Color.WHITE)=TextView(this).apply{text=value;textSize=size;setTextColor(color);gravity=Gravity.CENTER;typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)}
    private fun showIsland(){
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;background=pillBg(false);setPadding(dp(16),dp(9),dp(16),dp(9))}
        box.addView(label("●  HYPERISLAND PRO",11f))
        box.setOnClickListener{expanded=!expanded;refreshContent();animateSize()}
        island=box
        val params=WindowManager.LayoutParams(dp(190),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL;y=dp(10)}
        wm.addView(box,params)
    }
    private fun animateSize(){ island?.animate()?.scaleX(if(expanded)1.04f else 1f)?.scaleY(if(expanded)1.04f else 1f)?.setDuration(180)?.start() }
    private fun refreshMedia(){ try { val mgr=getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager; val cn=ComponentName(this,IslandNotificationListener::class.java); media=mgr.getActiveSessions(cn).firstOrNull{it.playbackState?.state==PlaybackState.STATE_PLAYING} ?: mgr.getActiveSessions(cn).firstOrNull() } catch(_:Exception){media=null} }
    private fun refreshContent(){
        val root=island?:return; refreshMedia(); root.removeAllViews(); root.background=pillBg(expanded)
        val battery=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED)); val level=battery?.getIntExtra("level",-1)?:-1; val charging=battery?.getIntExtra("status",-1)==2 || battery?.getIntExtra("status",-1)==5
        val controller=media; val metadata=controller?.metadata; val state=controller?.playbackState
        val playing=state?.state==PlaybackState.STATE_PLAYING
        val song=metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(); val artist=metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val prefs=getSharedPreferences("island",MODE_PRIVATE); val nTitle=prefs.getString("notification_title","").orEmpty(); val nBody=prefs.getString("notification_body","").orEmpty(); val nTime=prefs.getLong("notification_time",0L)
        val freshNotification=System.currentTimeMillis()-nTime<12000 && nTitle.isNotBlank()
        val headline=when { playing && song.isNotBlank() -> "♫  ${song.take(22)}"; charging -> "⚡  Charging · $level%"; freshNotification -> "●  ${nTitle.take(24)}"; else -> "●  HYPERISLAND · $level%" }
        root.addView(label(headline,12f))
        if(expanded){
            root.addView(label(if(playing) "NOW PLAYING" else if(song.isNotBlank()) "MEDIA" else "QUICK STATUS",9f,Color.rgb(174,151,225)))
            if(song.isNotBlank()) { root.addView(label(song,13f)); if(artist.isNotBlank()) root.addView(label(artist,11f,Color.LTGRAY)) }
            val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
            fun control(s:String,action:()->Unit){val v=label(s,19f,Color.rgb(210,190,255));v.setPadding(dp(13),dp(8),dp(13),dp(8));v.setOnClickListener{action()};controls.addView(v)}
            control("|◀"){controller?.transportControls?.skipToPrevious()}
            control(if(playing)"Ⅱ" else "▶"){if(playing)controller?.transportControls?.pause() else controller?.transportControls?.play()}
            control("▶|"){controller?.transportControls?.skipToNext()}
            root.addView(controls)
            root.addView(label("BATTERY  $level%${if(charging) " · CHARGING" else ""}",10f,Color.LTGRAY))
            if(freshNotification){root.addView(label("LATEST NOTIFICATION",9f,Color.rgb(174,151,225)));root.addView(label(nTitle,12f));root.addView(label(nBody.take(100),10f,Color.LTGRAY))}
            val elapsed=if(timerStart==0L) "Timer stopped · tap START" else "Timer · ${(System.currentTimeMillis()-timerStart)/1000}s"
            root.addView(label(elapsed,10f,Color.LTGRAY))
            val timer=label(if(timerStart==0L)"START TIMER" else "STOP TIMER",10f,Color.rgb(210,190,255));timer.setPadding(0,dp(7),0,dp(3));timer.setOnClickListener{timerStart=if(timerStart==0L)System.currentTimeMillis() else 0L;refreshContent()};root.addView(timer)
        }
        val params=root.layoutParams as? WindowManager.LayoutParams
        if(params!=null){params.width=dp(if(expanded)300 else 190);wm.updateViewLayout(root,params)}
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int)=START_STICKY
    override fun onDestroy(){handler.removeCallbacks(tick);try{unregisterReceiver(receiver)}catch(_:Exception){};try{island?.let{wm.removeView(it)}}catch(_:Exception){};super.onDestroy()}
    override fun onBind(intent:Intent?):IBinder?=null
    companion object { const val ACTION_REFRESH="com.ahmetm4.hyperislandpro.REFRESH" }
}
