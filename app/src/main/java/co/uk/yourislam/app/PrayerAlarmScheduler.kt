package co.uk.yourislam.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PrayerAlarmScheduler {
    private val prayers=listOf("Fajr","Dhuhr","Asr","Maghrib","Isha")
    private fun prefs(c:Context)=c.getSharedPreferences("yourislam_prayer_alerts",Context.MODE_PRIVATE)

    fun scheduleToday(context:Context,times:Map<String,String>,latitude:Double,longitude:Double,method:String,school:Int) {
        val p=prefs(context)
        p.edit().putString("cached_times",JSONObject(times).toString())
            .putLong("latitude_bits",java.lang.Double.doubleToRawLongBits(latitude))
            .putLong("longitude_bits",java.lang.Double.doubleToRawLongBits(longitude))
            .putString("method",method).putInt("school",school)
            .putString("cached_date",SimpleDateFormat("dd-MM-yyyy",Locale.UK).format(Date())).apply()
        schedule(context,times,Calendar.getInstance())
    }

    fun rescheduleFromCache(context:Context) {
        val p=prefs(context)
        val json=p.getString("cached_times",null)?:return
        try { schedule(context,JSONObject(json).let{j->prayers.mapNotNull{n->j.optString(n).takeIf{it.matches(Regex("\\d{2}:\\d{2}"))}?.let{n to it}}}.toMap(),Calendar.getInstance()) } catch (_:Exception) {}
    }

    private fun schedule(context:Context,times:Map<String,String>,day:Calendar) {
        cancelAll(context)
        val p=prefs(context)
        if(!p.getBoolean("enabled",false))return
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        prayers.forEachIndexed { index,name ->
            if(!p.getBoolean("prayer_$name",true))return@forEachIndexed
            val value=times[name]?:return@forEachIndexed
            val parts=value.split(":"); if(parts.size!=2)return@forEachIndexed
            val at=(day.clone() as Calendar).apply{set(Calendar.HOUR_OF_DAY,parts[0].toInt());set(Calendar.MINUTE,parts[1].toInt());set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
            if(at<=System.currentTimeMillis())return@forEachIndexed
            val intent=Intent(context,PrayerAlarmReceiver::class.java).putExtra("prayer",name)
            val pi=PendingIntent.getBroadcast(context,1000+index,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            try {
                if(Build.VERSION.SDK_INT>=31 && alarm.canScheduleExactAlarms()) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
                else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
            } catch (_:SecurityException) { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi) }
        }
    }

    fun cancelAll(context:Context) {
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        prayers.forEachIndexed{index,_->val pi=PendingIntent.getBroadcast(context,1000+index,Intent(context,PrayerAlarmReceiver::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);alarm.cancel(pi)}
    }
}