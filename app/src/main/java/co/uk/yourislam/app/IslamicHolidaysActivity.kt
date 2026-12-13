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

class IslamicHolidaysActivity : AppCompatActivity() {
 private val worker=Executors.newSingleThreadExecutor()
 private lateinit var status:TextView
 private lateinit var yearLabel:TextView
 private lateinit var list:LinearLayout
 private var theme="midnight"
 private var selectedYear=1448
 private data class P(val bg:Int,val deep:Int,val gold:Int,val ink:Int,val muted:Int,val surface:Int,val line:Int)
 private fun p()=when(theme){
  "emerald"->P(Color.rgb(247,244,235),Color.rgb(11,45,37),Color.rgb(197,161,91),Color.rgb(38,51,46),Color.rgb(104,117,111),Color.WHITE,Color.rgb(228,232,226))
  "classic"->P(Color.rgb(248,250,247),Color.rgb(36,75,57),Color.rgb(167,125,54),Color.rgb(38,53,44),Color.rgb(104,119,109),Color.WHITE,Color.rgb(221,230,222))
  "desert"->P(Color.rgb(245,235,221),Color.rgb(78,57,40),Color.rgb(177,138,80),Color.rgb(60,48,37),Color.rgb(130,113,95),Color.rgb(255,249,240),Color.rgb(230,216,197))
  else->P(Color.rgb(16,26,24),Color.rgb(5,29,25),Color.rgb(214,182,111),Color.rgb(240,242,236),Color.rgb(176,189,181),Color.rgb(27,48,42),Color.rgb(66,91,81))
 }
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun panel(fill:Int,stroke:Int,r:Int=16)=GradientDrawable().apply{setColor(fill);cornerRadius=dp(r).toFloat();setStroke(dp(1),stroke)}
 private fun label(s:String,size:Float,color:Int,bold:Boolean=false)=TextView(this).apply{text=s;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD)}

 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  theme=getSharedPreferences("yourislam_home",MODE_PRIVATE).getString("appearance","midnight")?:"midnight"
  if(theme !in listOf("emerald","midnight","classic","desert"))theme="midnight"
  val x=p();WindowCompat.setDecorFitsSystemWindows(window,false);window.statusBarColor=Color.TRANSPARENT;window.navigationBarColor=x.deep
  WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=theme!="midnight"
  val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(x.bg)}
  ViewCompat.setOnApplyWindowInsetsListener(root){v,i->val b=i.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(0,b.top,0,b.bottom);i}
  val header=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(8),dp(16),dp(8));setBackgroundColor(x.deep)}
  header.addView(label("‹",34f,Color.WHITE,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(44),dp(48));contentDescription="Back";setOnClickListener{finish()}})
  header.addView(label("Islamic Calendar",21f,Color.WHITE,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(0,-2,1f);typeface=Typeface.SERIF})
  header.addView(label(" ",20f,x.gold).apply{layoutParams=LinearLayout.LayoutParams(dp(44),dp(48))});root.addView(header)
  val scroll=ScrollView(this)
  val body=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(14),dp(16),dp(24))};scroll.addView(body)
  val hero=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(16),dp(20),dp(16),dp(18));background=panel(x.deep,x.gold,20)}
  hero.addView(label("☾",30f,x.gold,true).apply{gravity=Gravity.CENTER})
  hero.addView(label("Islamic Holidays",24f,x.gold,true).apply{gravity=Gravity.CENTER;typeface=Typeface.SERIF;setPadding(0,dp(3),0,dp(4))})
  hero.addView(label("Key Islamic dates for the Hijri year",13f,Color.rgb(220,228,220)).apply{gravity=Gravity.CENTER})
  body.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(14)})
  val yearBox=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER;setPadding(dp(8),dp(8),dp(8),dp(8));background=panel(x.deep,x.gold,16)}
  yearBox.addView(label("‹",32f,x.gold,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(48),dp(42));setOnClickListener{if(selectedYear>1300){selectedYear--;loadYear()}}})
  yearLabel=label("1448 AH",17f,Color.WHITE,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(0,-2,1f)};yearBox.addView(yearLabel)
  yearBox.addView(label("›",32f,x.gold,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(48),dp(42));setOnClickListener{if(selectedYear<1600){selectedYear++;loadYear()}}})
  body.addView(yearBox,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})
  status=label("Loading Islamic holidays…",13f,x.muted).apply{gravity=Gravity.CENTER;setPadding(dp(8),dp(12),dp(8),dp(12))};body.addView(status)
  list=LinearLayout(this).apply{orientation=1};body.addView(list)
  body.addView(label("Dates are based on the calculated Hijri calendar (HJCoSA) and may vary by local moon sighting.",11f,x.muted).apply{gravity=Gravity.CENTER;setPadding(dp(8),dp(18),dp(8),0)})
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);loadCurrentYear()
 }
 private fun loadCurrentYear(){worker.execute{try{
  val c=URL("https://api.aladhan.com/v1/currentIslamicYear").openConnection() as HttpURLConnection;c.connectTimeout=15000;c.readTimeout=20000
  val j=JSONObject(c.inputStream.bufferedReader().use{it.readText()});c.disconnect();val v=j.opt("data")
  val y=when(v){is Number->v.toInt();is String->v.toIntOrNull()?:1448;else->1448}
  runOnUiThread{selectedYear=y;loadYear()}
 }catch(_:Exception){runOnUiThread{loadYear()}}}}
 private fun loadYear(){
  val year=selectedYear;runOnUiThread{yearLabel.text="$year AH";status.text="Loading holidays…";list.removeAllViews()}
  val prefs=getSharedPreferences("yourislam_holidays",MODE_PRIVATE);val key="holidays_$year";val cached=prefs.getString(key,null)
  if(!cached.isNullOrBlank())try{render(JSONArray(cached),true,year)}catch(_:Exception){}
  worker.execute{var c:HttpURLConnection?=null;try{
   c=URL("https://api.aladhan.com/v1/islamicHolidaysByHijriYear/$year?calendarMethod=HJCoSA").openConnection() as HttpURLConnection
   c.connectTimeout=15000;c.readTimeout=20000;c.setRequestProperty("Accept","application/json")
   if(c.responseCode !in 200..299)throw Exception("HTTP "+c.responseCode)
   val j=JSONObject(c.inputStream.bufferedReader().use{it.readText()});if(j.optInt("code")!=200)throw Exception("API")
   val data=j.optJSONArray("data")?:JSONArray();prefs.edit().putString(key,data.toString()).apply()
   runOnUiThread{if(selectedYear==year)render(data,false,year)}
  }catch(_:Exception){runOnUiThread{if(selectedYear==year&&cached.isNullOrBlank()){status.text="Couldn't load holidays. Check your connection and tap here to retry.";status.setOnClickListener{loadYear()}}else if(selectedYear==year)status.text="Offline mode · Showing saved holidays"}}
  finally{c?.disconnect()}}
 }
 private fun render(data:JSONArray,cached:Boolean,year:Int){
  if(selectedYear!=year)return
  val x=p();val events=mutableListOf<JSONObject>()
  fun isWanted(name:String):Boolean {
   val n=name.lowercase().replace("-"," ").replace("’","\'").replace("  "," ").trim()
   return (n.contains("ramadan") && (n.contains("beginning") || n.contains("start"))) ||
    n.contains("eid al fitr") || n.contains("eid ul fitr") ||
    n.contains("ashura") || n.contains("aashura") ||
    n.contains("laylat al qadr") || n.contains("lailat al qadr") || n.contains("laylatul qadr") ||
    n.contains("mawlid") || n.contains("milad un nabi") ||
    n.contains("eid al adha") || n.contains("eid ul adha")
  }
  val seen=mutableSetOf<String>()
  for(i in 0 until data.length()){
   val a=data.optJSONObject(i)?:continue
   val h=a.optJSONObject("hijri")?:continue
   val names=h.optJSONArray("holidays")?:continue
   val matched=(0 until names.length()).map{names.optString(it).trim()}.filter{isWanted(it)}.distinct()
   if(matched.isEmpty())continue
   val month=h.optJSONObject("month")?.optInt("number")?:0
   val day=h.optString("day","")
   val gregDate=a.optJSONObject("gregorian")?.optString("date","")?:""
   val key="$month|$day|$gregDate|"+matched.map{it.lowercase()}.sorted().joinToString("|")
   if(seen.add(key))events.add(a)
  }
  events.sortWith(compareBy<JSONObject>{it.optJSONObject("hijri")?.optJSONObject("month")?.optInt("number")?:0}.thenBy{it.optJSONObject("hijri")?.optString("day")?.toIntOrNull()?:0})
  list.removeAllViews()
  if(events.isEmpty()){status.text="No holiday dates were returned for $year AH.";return}
  val years=events.mapNotNull{it.optJSONObject("gregorian")?.optString("year")?.toIntOrNull()}.distinct().sorted()
  yearLabel.text=if(years.size>=2)"$year AH (${years.first()}–${years.last()})" else "$year AH"
  status.text=if(cached)"Saved · $year AH" else ""
  events.forEach{a->
   val h=a.optJSONObject("hijri")?:JSONObject();val g=a.optJSONObject("gregorian")?:JSONObject();val m=h.optJSONObject("month")?:JSONObject()
   val names=h.optJSONArray("holidays")?:JSONArray()
   val occasion=(0 until names.length()).map{names.optString(it).trim()}.filter{isWanted(it)}.distinct().joinToString(" · ")
   val rawDate=g.optString("date","");val parts=rawDate.split("-")
   val monthText=if(parts.size==3)listOf("","Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec").getOrNull(parts[1].toIntOrNull()?:0)?:parts[1] else ""
   val weekday=g.optJSONObject("weekday")?.optString("en","")?:""
   val shown=if(parts.size==3)"${parts[0]} $monthText ${parts[2]} (${weekday.take(3)})" else rawDate
   val card=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(10),dp(9),dp(10),dp(9));background=panel(x.surface,x.line,15)}
   val badge=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(5),dp(8),dp(5),dp(8));background=panel(x.deep,x.gold,13);layoutParams=LinearLayout.LayoutParams(dp(94),dp(66))}
   badge.addView(label(h.optString("day","?"),21f,x.gold,true).apply{gravity=Gravity.CENTER})
   badge.addView(label(m.optString("en",""),10f,x.gold,true).apply{gravity=Gravity.CENTER});card.addView(badge)
   val details=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),0,dp(2),0);layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
   details.addView(label(occasion,15f,x.ink,true));details.addView(label("▦  $shown",12f,x.muted).apply{setPadding(0,dp(6),0,0)})
   card.addView(details);card.addView(label("›",25f,x.gold,true))
   list.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
  }
 }
 override fun onDestroy(){worker.shutdownNow();super.onDestroy()}
}
