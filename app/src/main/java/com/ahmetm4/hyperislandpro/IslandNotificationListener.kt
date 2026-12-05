package com.ahmetm4.hyperislandpro

import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class IslandNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n=sbn.notification
        if (sbn.packageName == packageName) return
        val extras=n.extras
        val title=extras.getCharSequence("android.title")?.toString().orEmpty()
        val body=(extras.getCharSequence("android.bigText") ?: extras.getCharSequence("android.text"))?.toString().orEmpty()
        if(title.isBlank() && body.isBlank()) return
        getSharedPreferences("island",MODE_PRIVATE).edit()
            .putString("notification_title",title.take(90)).putString("notification_body",body.take(180))
            .putString("notification_package",sbn.packageName).putLong("notification_time",System.currentTimeMillis()).apply()
        sendBroadcast(Intent(IslandOverlayService.ACTION_REFRESH).setPackage(packageName))
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) { sendBroadcast(Intent(IslandOverlayService.ACTION_REFRESH).setPackage(packageName)) }
}
