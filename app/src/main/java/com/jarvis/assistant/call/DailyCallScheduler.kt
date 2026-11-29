package com.jarvis.assistant.call

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.jarvis.assistant.data.DailyCallStore
import java.util.Calendar

/** Ayarlardaki her saat için bir sonraki aramayı AlarmManager ile kurar. */
object DailyCallScheduler {
    const val ACTION_RING = "com.jarvis.assistant.action.DAILY_CALL"
    const val EXTRA_TIME = "daily_call_time"
    private const val SNOOZE_CODE = 99999

    private fun requestCode(hour: Int, minute: Int) = hour * 60 + minute

    private fun parse(time: String): Pair<Int, Int>? {
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return h to m
    }

    private fun pending(context: Context, code: Int, time: String?): PendingIntent {
        val intent = Intent(context, DailyCallReceiver::class.java).apply {
            action = ACTION_RING
            if (time != null) putExtra(EXTRA_TIME, time)
        }
        return PendingIntent.getBroadcast(
            context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Özellik açıksa tüm saatleri yeniden kurar; kapalıysa hepsini iptal eder. */
    fun scheduleAll(context: Context) {
        val app = context.applicationContext
        cancelAll(app)
        if (!DailyCallStore.isEnabled(app)) return
        DailyCallStore.getTimes(app).forEach { scheduleNext(app, it, 0L) }
    }

    fun cancelAll(context: Context) {
        DailyCallStore.getTimes(context).forEach { cancelTime(context, it) }
    }

    fun cancelTime(context: Context, time: String) {
        val (h, m) = parse(time) ?: return
        val app = context.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(app, requestCode(h, m), time))
    }

    /**
     * [minLeadMs]: alarm tam vaktinde değil birkaç saniye erken tetiklenirse aynı dakikaya
     * tekrar kurulup iki kere çalmasın diye, çaldıktan sonra yeniden kurarken 60 sn verilir.
     */
    fun scheduleNext(context: Context, time: String, minLeadMs: Long) {
        val (h, m) = parse(time) ?: return
        val app = context.applicationContext
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + minLeadMs) add(Calendar.DAY_OF_MONTH, 1)
        }
        setAlarm(app, cal.timeInMillis, pending(app, requestCode(h, m), time))
    }

    /** "Anımsat" düğmesi: birkaç dakika sonra yeniden ara. */
    fun scheduleSnooze(context: Context, minutes: Int = 10) {
        val app = context.applicationContext
        setAlarm(app, System.currentTimeMillis() + minutes * 60_000L, pending(app, SNOOZE_CODE, null))
    }

    private fun setAlarm(context: Context, triggerAt: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }
}
