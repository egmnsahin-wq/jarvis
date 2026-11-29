package com.jarvis.assistant.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jarvis.assistant.data.DailyCallStore

/** Alarm vakti gelince aramayı başlatır (yalnızca uygulamanın kendi alarmı tetikler). */
class DailyCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            DailyCallScheduler.ACTION_RING -> {
                val time = intent.getStringExtra(DailyCallScheduler.EXTRA_TIME)
                if (time != null) {
                    // Özellik kapatıldıysa ya da saat ayarlardan silindiyse hiçbir şey yapma;
                    // aksi halde yarın için hemen yeniden kur.
                    if (!DailyCallStore.isEnabled(context) || !DailyCallStore.getTimes(context).contains(time)) return
                    DailyCallScheduler.scheduleNext(context, time, 60_000L)
                }
                IncomingCallLauncher.ring(context)
            }
        }
    }
}
