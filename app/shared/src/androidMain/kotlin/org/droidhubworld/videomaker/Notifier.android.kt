package org.droidhubworld.videomaker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.app.Notification

/** MainActivity ek baar `NotifierHost.init(applicationContext)` bulati hai. */
object NotifierHost {
    @Volatile var context: Context? = null
    fun init(c: Context) { context = c.applicationContext }
}

actual fun showSystemNotification(title: String, body: String) {
    val c = NotifierHost.context ?: return
    // Android 13+ me anumati chahiye; na mili to chupchap chhod do (ऐप ke andar wala sandesh phir bhi dikhta hai)
    if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("videomaker-news", "VideoMaker", NotificationManager.IMPORTANCE_DEFAULT))
    @Suppress("DEPRECATION")
    val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "videomaker-news") else Notification.Builder(c)
    val n = b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(body)
        .setStyle(Notification.BigTextStyle().bigText(body)).setAutoCancel(true).build()
    nm.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
}
