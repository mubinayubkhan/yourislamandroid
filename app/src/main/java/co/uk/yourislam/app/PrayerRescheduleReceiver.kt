package co.uk.yourislam.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerRescheduleReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val p=context.getSharedPreferences("yourislam_prayer_alerts",Context.MODE_PRIVATE)
        if(!p.getBoolean("enabled",false))return
        val pending=goAsync()
        Thread {
            try { PrayerAlarmScheduler.refreshTodayFromSavedLocation(context.applicationContext) }
            finally { pending.finish() }
        }.start()
    }
    companion object { const val ACTION_REFRESH="co.uk.yourislam.ACTION_REFRESH_PRAYER_ALARMS" }
}