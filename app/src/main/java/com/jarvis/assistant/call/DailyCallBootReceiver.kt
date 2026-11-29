package com.jarvis.assistant.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Telefon yeniden açılınca ya da uygulama güncellenince günlük arama alarmlarını geri kurar. */
class DailyCallBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            DailyCallScheduler.scheduleAll(context)
        }
    }
}
