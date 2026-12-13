package co.uk.yourislam.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class PrayerAlarmReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val prayer=intent.getStringExtra("prayer")?:return
        val p=context.getSharedPreferences("yourislam_prayer_alerts",Context.MODE_PRIVATE)
        if(!p.getBoolean("enabled",false)||!p.getBoolean("prayer_$prayer",true))return
        showNotification(context,prayer)
        if(p.getBoolean("audio",false)) PrayerAdhanService.start(context)
    }
    companion object {
        private const val CHANNEL="yourislam_prayer_times"
        fun showTestNotification(context:Context)=showNotification(context,"Prayer reminder test")
        private fun showNotification(context:Context,prayer:String) {
            val manager=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if(Build.VERSION.SDK_INT>=26 && manager.getNotificationChannel(CHANNEL)==null) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL,"Prayer reminders",NotificationManager.IMPORTANCE_HIGH).apply{description="YourIslam prayer time reminders";setSound(null,null)})
            }
            val notification=NotificationCompat.Builder(context,CHANNEL)
                .setSmallIcon(R.mipmap.ic_yourislam)
                .setContentTitle(if(prayer=="Prayer reminder test")"YourIslam notification test" else "$prayer prayer time")
                .setContentText(if(prayer=="Prayer reminder test")"Prayer notifications are working." else "It is time for $prayer.")
                .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).build()
            try { NotificationManagerCompat.from(context).notify(prayer.hashCode(),notification) } catch (_:SecurityException) {}
        }
    }
}