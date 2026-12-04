package com.ahmetm4.hyperislandpro

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.media.session.MediaSession
import android.media.session.MediaController

class IslandNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        val extras = n.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        if (title.isNotBlank() || text.isNotBlank()) {
            getSharedPreferences("island", MODE_PRIVATE).edit()
                .putString("last_title", title.take(60))
                .putString("last_text", text.take(90))
                .apply()
        }
        val token = n.extras.getParcelable<MediaSession.Token>("android.mediaSession")
        if (token != null) {
            try { IslandMedia.controller = MediaController(this, token) } catch (_: Exception) { }
        }
        IslandOverlayService.refreshRequested = true
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        IslandOverlayService.refreshRequested = true
    }
}

object IslandMedia {
    @Volatile var controller: MediaController? = null
}
