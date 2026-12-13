package co.uk.yourislam.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerRescheduleReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val p=context.getSharedPreferences("yourislam_prayer_alerts",Context.MODE_PRIVATE)
        if(!p.getBoolean("enabled",false))return
        when(intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ACTION_REFRESH -> PrayerAlarmScheduler.refreshTodayFromSavedLocation(context)
        }
    }
    companion object { const val ACTION_REFRESH="co.uk.yourislam.ACTION_REFRESH_PRAYER_ALARMS" }
}