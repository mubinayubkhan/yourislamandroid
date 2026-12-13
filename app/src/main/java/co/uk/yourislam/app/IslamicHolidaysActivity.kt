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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executors

class IslamicHolidaysActivity:AppCompatActivity(){
 private val worker=Executors.newSingleThreadExecutor()
 private lateinit var list:LinearLayout
 private lateinit var status:TextView
 private lateinit var yearText:TextView
 private var year=0
 private var theme="midnight"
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
  header.addView(t("‹",34f,Color.WHITE,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(44),dp(46));setOnClickListener{finish()}})
  val title=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  title.addView(t("YourIslam",21f,Color.WHITE,true).apply{gravity=Gravity.CENTER})
  title.addView(t("ISLAMIC CALENDAR",9f,x.gold,true).apply{gravity=Gravity.CENTER;letterSpacing=.18f})
  header.addView(title);header.addView(t(" ",20f,x.gold).apply{layoutParams=LinearLayout.LayoutParams(dp(44),dp(46))});root.addView(header)
  val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(16),dp(16),dp(24))};scroll.addView(body)
  val hero=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(18),dp(20),dp(18),dp(18));background=shape(x.deep,x.gold,22)}
  hero.addView(t("HOLY DAYS & OCCASIONS",10f,x.gold,true).apply{gravity=Gravity.CENTER})
  hero.addView(t("Islamic Holidays",25f,Color.WHITE,true).apply{gravity=Gravity.CENTER;setPadding(0,dp(5),0,dp(3))})
  hero.addView(t("A year of important dates in the Hijri calendar",12f,Color.rgb(220,228,220)).apply{gravity=Gravity.CENTER})
  body.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(16)})
  val selector=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(10),dp(12),dp(10));background=shape(x.surface,x.line)}
  selector.addView(t("‹",30f,x.gold,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(46),dp(46));setOnClickListener{if(year>1)loadYear(year-1)}})
  yearText=t("Hijri year",17f,x.ink,true).apply{gravity=Gravity.CENTER};selector.addView(yearText,LinearLayout.LayoutParams(0,-2,1f))
  selector.addView(t("›",30f,x.gold,true).apply{gravity=Gravity.CENTER;layoutParams=LinearLayout.LayoutParams(dp(46),dp(46));setOnClickListener{if(year>0)loadYear(year+1)}})
  body.addView(selector,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(14)})
  status=t("Loading Islamic calendar…",13f,x.muted).apply{gravity=Gravity.CENTER;setPadding(dp(8),dp(18),dp(8),dp(18))};body.addView(status)
  list=LinearLayout(this).apply{orientation=1};body.addView(list)
  body.addView(t("Dates are calculated estimates and may differ from local moon-sighting announcements. Confirm important dates with your local mosque.",11f,x.muted).apply{gravity=Gravity.CENTER;setPadding(dp(3),dp(16),dp(3),0)})
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);loadCurrentYear()
 }
 private fun loadCurrentYear(){status.text="Finding the current Hijri year…";worker.execute{
  var q:HttpURLConnection?=null
  try{q=URL("https://api.aladhan.com/v1/currentIslamicYear?calendarMethod=HJCoSA").openConnection() as HttpURLConnection;q.connectTimeout=15000;q.readTimeout=15000
   val j=JSONObject(q.inputStream.bufferedReader().use{it.readText()});if(j.optInt("code")!=200)throw Exception("API")
   val y=j.optInt("data");if(y<1)throw Exception("Year");runOnUiThread{loadYear(y)}
  }catch(e:Exception){runOnUiThread{status.text="Couldn't retrieve the current Hijri year. Tap to retry.";status.setOnClickListener{loadCurrentYear()}}}finally{q?.disconnect()}
 }}
 private fun loadYear(y:Int){year=y;yearText.text=year.toString()+" AH";status.text="Loading holidays for "+year+" AH…";status.setOnClickListener(null);list.removeAllViews()
  val prefs=getSharedPreferences("yourislam_holidays",MODE_PRIVATE);val key="holidays_"+year;val old=prefs.getString(key,null)
  if(!old.isNullOrBlank())try{render(JSONArray(old),true)}catch(_:Exception){}
  worker.execute{var q:HttpURLConnection?=null
   try{q=URL("https://api.aladhan.com/v1/islamicHolidaysByHijriYear/"+y+"?calendarMethod=HJCoSA").openConnection() as HttpURLConnection;q.connectTimeout=15000;q.readTimeout=20000
    val j=JSONObject(q.inputStream.bufferedReader().use{it.readText()});if(j.optInt("code")!=200)throw Exception("API")
    val data=j.optJSONArray("data")?:JSONArray();prefs.edit().putString(key,data.toString()).apply();runOnUiThread{if(year==y)render(data,false)}
   }catch(e:Exception){runOnUiThread{if(year==y){if(old.isNullOrBlank()){status.text="Couldn't load holidays. Check your connection and tap here to retry.";status.setOnClickListener{loadYear(y)}}else status.text="Offline mode · Showing saved dates for "+year+" AH"}}}finally{q?.disconnect()}
  }
 }
 private fun render(data:JSONArray,cached:Boolean){val x=c();val rows=mutableListOf<JSONObject>()
  for(i in 0 until data.length()){val a=data.optJSONObject(i)?:continue;val h=a.optJSONObject("hijri")?:continue;if((h.optJSONArray("holidays")?:JSONArray()).length()>0)rows.add(a)}
  val parser=SimpleDateFormat("dd-MM-yyyy",Locale.US);rows.sortBy{a->try{parser.parse(a.optJSONObject("gregorian")?.optString("date").orEmpty())?.time?:Long.MAX_VALUE}catch(_:Exception){Long.MAX_VALUE}}
  list.removeAllViews();if(rows.isEmpty()){status.text="No holidays were returned for "+year+" AH.";return}
  status.text=rows.size.toString()+" listed occasions · "+if(cached)"Saved copy" else "AlAdhan calendar"
  rows.forEach{a->val h=a.optJSONObject("hijri")?:JSONObject();val g=a.optJSONObject("gregorian")?:JSONObject();val names=h.optJSONArray("holidays")?:JSONArray()
   val holiday=(0 until names.length()).map{names.optString(it)}.filter{it.isNotBlank()}.joinToString("\n")
   val month=h.optJSONObject("month")?.optString("en").orEmpty();val day=h.optString("day","");val date=if(day.isNotBlank()&&month.isNotBlank())day+" "+month else h.optString("date","")
   val card=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(13),dp(13),dp(13),dp(13));background=shape(x.surface,x.line)}
   val badge=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(8),dp(8),dp(8),dp(8));background=shape(x.soft,x.gold,12);layoutParams=LinearLayout.LayoutParams(dp(94),-2).apply{marginEnd=dp(12)}}
   badge.addView(t(day,20f,x.gold,true).apply{gravity=Gravity.CENTER});badge.addView(t(month,10f,x.muted,true).apply{gravity=Gravity.CENTER})
   val words=LinearLayout(this).apply{orientation=1;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
   words.addView(t(holiday,15f,x.ink,true));words.addView(t(date+" "+h.optString("year")+" AH",11f,x.gold,true).apply{setPadding(0,dp(4),0,0)})
   words.addView(t("Gregorian · "+g.optString("date",""),11f,x.muted).apply{setPadding(0,dp(3),0,0)})
   card.addView(badge);card.addView(words);list.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
  }
 }
 override fun onDestroy(){worker.shutdownNow();super.onDestroy()}
}
