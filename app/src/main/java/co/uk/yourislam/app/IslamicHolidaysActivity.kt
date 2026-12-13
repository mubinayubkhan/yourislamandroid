package co.uk.yourislam.app
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class IslamicHolidaysActivity:AppCompatActivity(){
 private val worker=Executors.newSingleThreadExecutor()
 private lateinit var list:LinearLayout
 private lateinit var status:TextView
 private var theme="midnight"
 private val months=listOf("","Muharram","Safar","Rabi al-Awwal","Rabi al-Thani","Jumada al-Awwal","Jumada al-Thani","Rajab","Sha'ban","Ramadan","Shawwal","Dhu al-Qi'dah","Dhu al-Hijjah")
 private data class C(val bg:Int,val deep:Int,val gold:Int,val ink:Int,val muted:Int,val surface:Int,val line:Int,val soft:Int)
 private fun c()=when(theme){
  "emerald"->C(Color.rgb(247,244,235),Color.rgb(11,45,37),Color.rgb(197,161,91),Color.rgb(38,51,46),Color.rgb(104,117,111),Color.WHITE,Color.rgb(228,232,226),Color.rgb(232,240,235))
  "classic"->C(Color.rgb(248,250,247),Color.rgb(36,75,57),Color.rgb(167,125,54),Color.rgb(38,53,44),Color.rgb(104,119,109),Color.WHITE,Color.rgb(221,230,222),Color.rgb(228,238,229))
  "desert"->C(Color.rgb(245,235,221),Color.rgb(78,57,40),Color.rgb(177,138,80),Color.rgb(60,48,37),Color.rgb(130,113,95),Color.rgb(255,249,240),Color.rgb(230,216,197),Color.rgb(240,227,208))
  else->C(Color.rgb(16,26,24),Color.rgb(5,29,25),Color.rgb(214,182,111),Color.rgb(240,242,236),Color.rgb(176,189,181),Color.rgb(27,48,42),Color.rgb(66,91,81),Color.rgb(30,62,53))
 }
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun shape(fill:Int,stroke:Int,r:Int=16)=GradientDrawable().apply{setColor(fill);cornerRadius=dp(r).toFloat();setStroke(dp(1),stroke)}
 private fun t(s:String,n:Float,color:Int,b:Boolean=false)=TextView(this).apply{text=s;textSize=n;setTextColor(color);if(b)setTypeface(typeface,Typeface.BOLD)}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  theme=getSharedPreferences("yourislam_home",MODE_PRIVATE).getString("appearance","midnight")?:"midnight"
  if(theme !in listOf("emerald","midnight","classic","desert"))theme="midnight"
  val x=c();WindowCompat.setDecorFitsSystemWindows(window,false);window.statusBarColor=Color.TRANSPARENT;window.navigationBarColor=x.deep
  WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=theme!="midnight"
  val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(x.bg)}
  ViewCompat.setOnApplyWindowInsetsListener(root){v,i->val b=i.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(0,b.top,0,b.bottom);i}
  val header=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(10),dp(16),dp(10));setBackgroundColor(x.deep)}
  header.addView(t("‹",34f,Color.WHITE,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(44),dp(46));contentDescription="Back";setOnClickListener{finish()}})
  val title=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  title.addView(t("YourIslam",21f,Color.WHITE,true).apply{gravity=Gravity.CENTER})
  title.addView(t("ISLAMIC CALENDAR",9f,x.gold,true).apply{gravity=Gravity.CENTER;letterSpacing=.18f})
  header.addView(title);header.addView(t(" ",20f,x.gold).apply{layoutParams=LinearLayout.LayoutParams(dp(44),dp(46))});root.addView(header)
  val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(16),dp(16),dp(24))};scroll.addView(body)
  val hero=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(18),dp(20),dp(18),dp(18));background=shape(x.deep,x.gold,22)}
  hero.addView(t("HIJRI CALENDAR",10f,x.gold,true).apply{gravity=Gravity.CENTER})
  hero.addView(t("Special Islamic Days",24f,Color.WHITE,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(5),0,dp(3))})
  hero.addView(t("Important days throughout the Islamic year",12f,Color.rgb(220,228,220)).apply{gravity=Gravity.CENTER})
  body.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(14)})
  status=t("Loading special days…",13f,x.muted).apply{gravity=Gravity.CENTER;setPadding(dp(8),dp(14),dp(8),dp(14))};body.addView(status)
  list=LinearLayout(this).apply{orientation=1};body.addView(list)
  body.addView(t("These are recurring dates in the Hijri calendar. Their Gregorian dates change each year, and observance may vary by local moon sighting.",11f,x.muted).apply{gravity=Gravity.CENTER;setPadding(dp(3),dp(16),dp(3),0)})
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);loadDays()
 }
 private fun loadDays(){
  val prefs=getSharedPreferences("yourislam_holidays",MODE_PRIVATE);val cached=prefs.getString("special_days",null)
  if(!cached.isNullOrBlank())try{render(JSONArray(cached),true)}catch(_:Exception){}
  worker.execute{var q:HttpURLConnection?=null
   try{q=URL("https://api.aladhan.com/v1/specialDays").openConnection() as HttpURLConnection;q.connectTimeout=15000;q.readTimeout=20000;q.setRequestProperty("Accept","application/json")
    if(q.responseCode !in 200..299)throw Exception("HTTP "+q.responseCode)
    val j=JSONObject(q.inputStream.bufferedReader().use{it.readText()});if(j.optInt("code")!=200)throw Exception("API")
    val data=j.optJSONArray("data")?:JSONArray();prefs.edit().putString("special_days",data.toString()).apply()
    runOnUiThread{render(data,false)}
   }catch(e:Exception){runOnUiThread{if(cached.isNullOrBlank()){status.text="Couldn't load special days. Check your connection and tap here to retry.";status.setOnClickListener{loadDays()}}else status.text="Offline mode · Showing saved special days"}}
   finally{q?.disconnect()}
  }
 }
 private fun render(data:JSONArray,cached:Boolean){
  val x=c();val days=mutableListOf<JSONObject>()
  for(i in 0 until data.length()){val a=data.optJSONObject(i)?:continue;if(a.optInt("month") in 1..12&&a.optInt("day") in 1..30&&a.optString("name").isNotBlank())days.add(a)}
  days.sortWith(compareBy<JSONObject>{it.optInt("month")}.thenBy{it.optInt("day")}.thenBy{it.optString("name")})
  list.removeAllViews()
  if(days.isEmpty()){status.text="No special days were returned.";return}
  status.text=days.size.toString()+" special days · "+if(cached)"Saved copy" else "AlAdhan"
  var activeMonth=0
  days.forEach{a->
   val month=a.optInt("month");val day=a.optInt("day")
   if(month!=activeMonth){activeMonth=month
    list.addView(t(months[month].uppercase(),11f,x.gold,true).apply{setPadding(dp(4),dp(14),dp(4),dp(7));letterSpacing=.1f})
   }
   val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(14),dp(12),dp(14),dp(12));background=shape(x.surface,x.line,14)}
   row.addView(t(day.toString(),19f,x.gold,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(42),-2)})
   row.addView(t(a.optString("name"),15f,x.ink,true).apply{setPadding(dp(10),0,0,0)})
   list.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
  }
 }
 override fun onDestroy(){worker.shutdownNow();super.onDestroy()}
}
