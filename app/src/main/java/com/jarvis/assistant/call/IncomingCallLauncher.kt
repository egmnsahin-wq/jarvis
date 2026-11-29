package com.jarvis.assistant.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jarvis.assistant.data.DailyCallStore

/**
 * Gelen arama ekranını açar. Kilit ekranında/ekran kapalıyken tam ekran bildirimle, "diğer
 * uygulamaların üzerinde göster" izni varsa doğrudan açılır. Ekran açık ve izin yoksa üstten
 * düşen bir bildirim olarak görünür; dokununca arama ekranı açılır.
 */
object IncomingCallLauncher {
    const val CHANNEL_ID = "jarvis_incoming_call"
    const val NOTIFICATION_ID = 4242
    private const val MISSED_ID = 4243

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(CHANNEL_ID, "Jarvis gelen arama", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(sound, attrs)
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    fun ring(context: Context) {
        val app = context.applicationContext
        val intent = Intent(app, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        ensureChannel(app)
        val pi = PendingIntent.getActivity(
            app, NOTIFICATION_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val caller = DailyCallStore.getCallerName(app)
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(caller)
            .setContentText("Gelen arama")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(true)
            .setTimeoutAfter(45_000)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // bildirim izni yok; aşağıdaki doğrudan açma yolu denenecek
        }
        if (Settings.canDrawOverlays(app)) {
            try { app.startActivity(intent) } catch (e: Exception) { }
        }
    }

    fun cancelRingNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    /** Cevapsız arama / "Mesaj" düğmesi için normal bildirim. */
    fun postTextNotification(context: Context, title: String, text: String) {
        val app = context.applicationContext
        val open = PendingIntent.getActivity(
            app, MISSED_ID,
            Intent(app, com.jarvis.assistant.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(app).notify(MISSED_ID, n)
        } catch (e: SecurityException) { }
    }
}
