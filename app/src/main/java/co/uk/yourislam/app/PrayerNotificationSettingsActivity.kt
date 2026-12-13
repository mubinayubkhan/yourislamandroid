package co.uk.yourislam.app

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class PrayerNotificationSettingsActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("yourislam_prayer_alerts", Context.MODE_PRIVATE) }
    private val prayerNames = listOf("Fajr","Dhuhr","Asr","Maghrib","Isha")
    private val switches = mutableMapOf<String,Switch>()
    private lateinit var root: LinearLayout
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { render() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun render() {
        val bg=Color.rgb(16,26,24); val deep=Color.rgb(9,27,25); val gold=Color.rgb(214,182,111)
        val ink=Color.rgb(240,242,236); val muted=Color.rgb(176,189,181); val line=Color.rgb(52,68,61)
        root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(18),dp(20),dp(24)); setBackgroundColor(bg) }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        val back=TextView(this).apply { text="‹"; textSize=34f; setTextColor(gold); setPadding(0,0,dp(18),0); setOnClickListener{finish()} }
        header.addView(back)
        header.addView(label("Prayer Notifications",24f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
        root.addView(header)
        root.addView(label("Get a reminder when each prayer time begins.",14f,muted,false).apply{setPadding(0,dp(8),0,dp(18))})
        val scroll=ScrollView(this); val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val enabled=addSwitch(body,"Enable prayer notifications","Show a notification when a selected prayer begins.","enabled",false)
        addSwitch(body,"Play full Adhan audio","Play the Allahu Akbar recording when a prayer notification arrives. Audio is optional.","audio",false)
        body.addView(label("SELECT PRAYERS",12f,gold,true).apply{setPadding(0,dp(22),0,dp(8))})
        prayerNames.forEach { addSwitch(body,it,"Notify at "+it+" time.","prayer_$it",true) }
        val exact=label("Exact alarm access",15f,ink,true).apply { setPadding(0,dp(18),0,dp(8)) }; body.addView(exact)
        body.addView(label("Android may require permission to deliver prayer reminders at the exact time. If exact alarms are unavailable, reminders may be delayed by the system.",12f,muted,false))
        val alarmButton=actionButton("Allow exact alarms",gold,deep) {
            if(Build.VERSION.SDK_INT>=31) {
                val am=getSystemService(Context.ALARM_SERVICE) as AlarmManager
                if(!am.canScheduleExactAlarms()) startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                else android.widget.Toast.makeText(this,"Exact alarms are already allowed.",android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        body.addView(alarmButton)
        body.addView(actionButton("Test notification",gold,deep) {
            PrayerAlarmReceiver.showTestNotification(this)
        })
        body.addView(actionButton("Test Adhan audio",gold,deep) {
            if(prefs.getBoolean("audio",false)) PrayerAdhanService.start(this)
            else android.widget.Toast.makeText(this,"Turn on Play full Adhan audio first.",android.widget.Toast.LENGTH_SHORT).show()
        })
        setContentView(root)
        switches["enabled"]?.isEnabled=true
        switches.filterKeys{it.startsWith("prayer_")}.values.forEach{it.isEnabled=prefs.getBoolean("enabled",true)}
        enabled.setOnCheckedChangeListener { _,checked ->
            prefs.edit().putBoolean("enabled",checked).apply()
            switches.filterKeys{it.startsWith("prayer_")}.values.forEach{it.isEnabled=checked}
            if(!checked) PrayerAlarmScheduler.cancelAll(this)
            else PrayerAlarmScheduler.rescheduleFromCache(this)
        }
    }

    private fun addSwitch(parent:LinearLayout,title:String,subtitle:String,key:String,default:Boolean):Switch {
        val row=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(14),dp(12),dp(14),dp(12)); background=rounded(Color.rgb(27,41,37),Color.rgb(52,68,61)) }
        val line=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        line.addView(label(title,16f,Color.rgb(240,242,236),true),LinearLayout.LayoutParams(0,-2,1f))
        val sw=Switch(this).apply { isChecked=prefs.getBoolean(key,default); setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(key,v).apply(); if(key.startsWith("prayer_")) PrayerAlarmScheduler.rescheduleFromCache(this@PrayerNotificationSettingsActivity); if(key=="enabled"){switches.filterKeys{it.startsWith("prayer_")}.values.forEach{it.isEnabled=v};if(!v)PrayerAlarmScheduler.cancelAll(this@PrayerNotificationSettingsActivity)else PrayerAlarmScheduler.rescheduleFromCache(this@PrayerNotificationSettingsActivity)} } }
        line.addView(sw); switches[key]=sw; row.addView(line)
        row.addView(label(subtitle,12f,Color.rgb(176,189,181),false).apply{setPadding(0,dp(4),dp(38),0)})
        parent.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
        return sw
    }
    private fun label(value:String,size:Float,color:Int,bold:Boolean)=TextView(this).apply{text=value;textSize=size;setTextColor(color);typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT}
    private fun actionButton(value:String,stroke:Int,fill:Int,action:()->Unit)=TextView(this).apply{text=value;textSize=15f;gravity=Gravity.CENTER;setTextColor(stroke);setPadding(dp(14),dp(14),dp(14),dp(14));background=rounded(fill,stroke);setOnClickListener{action()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(12)}}
    private fun rounded(fill:Int,stroke:Int)=android.graphics.drawable.GradientDrawable().apply{setColor(fill);setStroke(dp(1),stroke);cornerRadius=dp(16).toFloat()}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}