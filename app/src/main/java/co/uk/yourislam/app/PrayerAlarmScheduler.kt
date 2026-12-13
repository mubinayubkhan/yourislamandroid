package co.uk.yourislam.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PrayerAlarmScheduler {
    private val prayers=listOf("Fajr","Dhuhr","Asr","Maghrib","Isha")
    private fun prefs(c:Context)=c.getSharedPreferences("yourislam_prayer_alerts",Context.MODE_PRIVATE)
    private fun dateKey(c:Calendar)=SimpleDateFormat("dd-MM-yyyy",Locale.UK).format(c.time)

    fun scheduleToday(context:Context,times:Map<String,String>,latitude:Double,longitude:Double,method:String,school:Int) {
        val today=Calendar.getInstance()
        val p=prefs(context)
        p.edit().putString("cached_times",JSONObject(times).toString())
            .putLong("latitude_bits",java.lang.Double.doubleToRawLongBits(latitude))
            .putLong("longitude_bits",java.lang.Double.doubleToRawLongBits(longitude))
            .putString("method",method).putInt("school",school)
            .putString("cached_date",dateKey(today)).apply()
        schedule(context,times,today)
        scheduleDailyRefresh(context)
    }

    fun rescheduleFromCache(context:Context) {
        val p=prefs(context)
        val json=p.getString("cached_times",null)?:return
        val cachedDate=p.getString("cached_date","")
        if(cachedDate!=dateKey(Calendar.getInstance())) {
            refreshTodayFromSavedLocation(context)
            return
        }
        try { schedule(context,JSONObject(json).let{j->prayers.mapNotNull{n->j.optString(n).takeIf{it.matches(Regex("\\d{2}:\\d{2}"))}?.let{n to it}}}.toMap(),Calendar.getInstance());scheduleDailyRefresh(context) } catch (_:Exception) {}
    }

    fun refreshTodayFromSavedLocation(context:Context,onComplete:()->Unit = {}) {
        val p=prefs(context)
        if(!p.getBoolean("enabled",false))return
        val lat=java.lang.Double.longBitsToDouble(p.getLong("latitude_bits",0L))
        val lon=java.lang.Double.longBitsToDouble(p.getLong("longitude_bits",0L))
        if(!lat.isFinite()||!lon.isFinite()||(lat==0.0&&lon==0.0))return
        Thread {
            var connection:HttpURLConnection?=null
            try {
                val date=SimpleDateFormat("dd-MM-yyyy",Locale.UK).format(Date())
                val school=p.getInt("school",0);val method=p.getString("method","auto")?:"auto"
                val query="latitude=$lat&longitude=$lon&school=$school"+if(method!="auto")"&method=$method" else ""
                connection=(URL("https://api.aladhan.com/v1/timings/$date?$query").openConnection() as HttpURLConnection).apply{connectTimeout=15000;readTimeout=15000;setRequestProperty("Accept","application/json")}
                if(connection.responseCode !in 200..299)throw IllegalStateException("Prayer API")
                val response=JSONObject(connection.inputStream.bufferedReader().use{it.readText()})
                if(response.optInt("code")!=200)throw IllegalStateException("Prayer API response")
                val raw=response.getJSONObject("data").getJSONObject("timings")
                val times=prayers.associateWith{raw.optString(it).let{v->Regex("(\\d{1,2}:\\d{2})").find(v)?.value?.padStart(5,'0')?: ""}}.filterValues{it.isNotBlank()}
                if(times.size==5) {
                    p.edit().putString("cached_times",JSONObject(times).toString()).putString("cached_date",date).apply()
                    schedule(context,times,Calendar.getInstance())
                }
            } catch (_:Exception) { rescheduleFromCacheIfSameDay(context) }
            finally { connection?.disconnect();scheduleDailyRefresh(context);onComplete() }
        }.start()
    }

    private fun rescheduleFromCacheIfSameDay(context:Context) {
        val p=prefs(context);if(p.getString("cached_date","")!=dateKey(Calendar.getInstance()))return
        try { val j=JSONObject(p.getString("cached_times","{}")?: "{}");schedule(context,prayers.mapNotNull{n->j.optString(n).takeIf{it.matches(Regex("\\d{2}:\\d{2}"))}?.let{n to it}}.toMap(),Calendar.getInstance()) } catch (_:Exception) {}
    }

    fun scheduleDailyRefresh(context:Context) {
        val calendar=Calendar.getInstance().apply{add(Calendar.DAY_OF_YEAR,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,5);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent=Intent(context,PrayerRescheduleReceiver::class.java).setAction(PrayerRescheduleReceiver.ACTION_REFRESH)
        val pi=PendingIntent.getBroadcast(context,2001,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try { if(Build.VERSION.SDK_INT>=31&&alarm.canScheduleExactAlarms())alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,calendar.timeInMillis,pi) else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,calendar.timeInMillis,pi) }
        catch(_:SecurityException){alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,calendar.timeInMillis,pi)}
    }

    private fun schedule(context:Context,times:Map<String,String>,day:Calendar) {
        cancelPrayerAlarms(context)
        val p=prefs(context);if(!p.getBoolean("enabled",false))return
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        prayers.forEachIndexed { index,name ->
            if(!p.getBoolean("prayer_$name",true))return@forEachIndexed
            val value=times[name]?:return@forEachIndexed
            val parts=value.split(":"); if(parts.size!=2)return@forEachIndexed
            val at=(day.clone() as Calendar).apply{set(Calendar.HOUR_OF_DAY,parts[0].toInt());set(Calendar.MINUTE,parts[1].toInt());set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
            if(at<=System.currentTimeMillis())return@forEachIndexed
            val intent=Intent(context,PrayerAlarmReceiver::class.java).setAction("co.uk.yourislam.PRAYER_$name").putExtra("prayer",name)
            val pi=PendingIntent.getBroadcast(context,1000+index,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            try { if(Build.VERSION.SDK_INT>=31&&alarm.canScheduleExactAlarms())alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi) else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi) }
            catch(_:SecurityException){alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)}
        }
    }

    fun cancelAll(context:Context) {
        cancelPrayerAlarms(context)
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi=PendingIntent.getBroadcast(context,2001,Intent(context,PrayerRescheduleReceiver::class.java).setAction(PrayerRescheduleReceiver.ACTION_REFRESH),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarm.cancel(pi)
    }
    private fun cancelPrayerAlarms(context:Context) {
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        prayers.forEachIndexed{index,name->val pi=PendingIntent.getBroadcast(context,1000+index,Intent(context,PrayerAlarmReceiver::class.java).setAction("co.uk.yourislam.PRAYER_$name"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);alarm.cancel(pi)}
    }
}