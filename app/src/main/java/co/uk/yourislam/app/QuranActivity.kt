package co.uk.yourislam.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class QuranActivity : AppCompatActivity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var body: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var surahList: LinearLayout
    private var surahs = JSONArray()
    private var query = ""
    private var themeKey = "midnight"

    private data class Palette(val bg:Int,val deep:Int,val gold:Int,val ink:Int,val muted:Int,val surface:Int,val line:Int,val soft:Int)
    private fun palette() = when(themeKey) {
        "emerald" -> Palette(Color.rgb(247,244,235),Color.rgb(11,45,37),Color.rgb(197,161,91),Color.rgb(38,51,46),Color.rgb(104,117,111),Color.WHITE,Color.rgb(228,232,226),Color.rgb(232,240,235))
        "classic" -> Palette(Color.rgb(248,250,247),Color.rgb(36,75,57),Color.rgb(167,125,54),Color.rgb(38,53,44),Color.rgb(104,119,109),Color.WHITE,Color.rgb(221,230,222),Color.rgb(228,238,229))
        "desert" -> Palette(Color.rgb(245,235,221),Color.rgb(78,57,40),Color.rgb(177,138,80),Color.rgb(60,48,37),Color.rgb(130,113,95),Color.rgb(255,249,240),Color.rgb(230,216,197),Color.rgb(240,227,208))
        else -> Palette(Color.rgb(16,26,24),Color.rgb(5,29,25),Color.rgb(214,182,111),Color.rgb(240,242,236),Color.rgb(176,189,181),Color.rgb(27,48,42),Color.rgb(66,91,81),Color.rgb(30,62,53))
    }
    private fun dp(v:Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(fill:Int,stroke:Int,radius:Int=16) = GradientDrawable().apply { setColor(fill); cornerRadius=dp(radius).toFloat(); setStroke(dp(1),stroke) }
    private fun label(value:String,size:Float,color:Int,bold:Boolean=false,family:Typeface?=null) = TextView(this).apply {
        text=value; textSize=size; setTextColor(color)
        if(family!=null) typeface=family else if(bold) setTypeface(typeface,Typeface.BOLD)
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        themeKey=getSharedPreferences("yourislam_home",MODE_PRIVATE).getString("appearance","midnight") ?: "midnight"
        if(themeKey !in listOf("emerald","midnight","classic","desert")) themeKey="midnight"
        val p=palette()
        WindowCompat.setDecorFitsSystemWindows(window,false)
        window.statusBarColor=Color.TRANSPARENT
        window.navigationBarColor=p.deep
        WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=themeKey!="midnight"
        buildPage()
        loadSurahs()
    }

    private fun buildPage() {
        val p=palette()
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(p.bg) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v,insets ->
            val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0,bars.top,0,bars.bottom); insets
        }
        val header=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(16),dp(10),dp(16),dp(10)); setBackgroundColor(p.deep)
        }
        header.addView(label("‹",34f,Color.WHITE,true).apply {
            gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(dp(44),dp(46))
            contentDescription="Back"; setOnClickListener { finish() }
        })
        val heading=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        heading.addView(label("The Holy Quran",20f,Color.WHITE,true,Typeface.SERIF).apply { gravity=Gravity.CENTER })
        heading.addView(label("الْقُرْآنُ الْكَرِيم",17f,p.gold,true,Typeface.SERIF).apply { gravity=Gravity.CENTER; setPadding(0,dp(2),0,0) })
        header.addView(heading)
        header.addView(label(" ",20f,p.gold).apply { layoutParams=LinearLayout.LayoutParams(dp(44),dp(46)) })
        root.addView(header)

        val scroll=ScrollView(this).apply { clipToPadding=false }
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(16),dp(16),dp(24)) }
        scroll.addView(body)

        val hero=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER
            setPadding(dp(18),dp(22),dp(18),dp(20)); background=panel(p.deep,p.gold,22)
        }
        hero.addView(label("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",27f,p.gold,true,Typeface.SERIF).apply {
            gravity=Gravity.CENTER; textDirection=android.view.View.TEXT_DIRECTION_RTL
        })
        hero.addView(label("Read · Reflect · Listen",15f,Color.WHITE,true,Typeface.SERIF).apply {
            gravity=Gravity.CENTER; setPadding(0,dp(10),0,dp(3))
        })
        hero.addView(label("Explore all 114 Surahs of the Noble Quran",12f,Color.rgb(220,228,220)).apply { gravity=Gravity.CENTER })
        body.addView(hero,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(14) })

        val continueCard=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(14),dp(13),dp(14),dp(13)); background=panel(p.surface,p.line,16)
        }
        val continueWords=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        continueWords.addView(label("YOUR READING JOURNEY",10f,p.gold,true).apply { letterSpacing=.1f })
        continueWords.addView(label("Continue reading",17f,p.ink,true).apply { setPadding(0,dp(4),0,dp(2)) })
        continueWords.addView(label("Your last-read position will appear here",12f,p.muted))
        continueCard.addView(continueWords)
        continueCard.addView(label("›",28f,p.gold,true))
        body.addView(continueCard,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(18) })

        body.addView(label("Browse Surahs",21f,p.ink,true,Typeface.SERIF).apply { setPadding(dp(2),0,0,dp(3)) })
        body.addView(label("All 114 chapters · Arabic and English names",12f,p.muted).apply { setPadding(dp(2),0,0,dp(12)) })
        search=EditText(this).apply {
            hint="Search by Surah name or number"; textSize=14f; setSingleLine(true)
            setTextColor(p.ink); setHintTextColor(p.muted); setPadding(dp(14),dp(8),dp(14),dp(8))
            background=panel(p.surface,p.line,14)
        }
        body.addView(search,LinearLayout.LayoutParams(-1,dp(50)).apply { bottomMargin=dp(10) })
        search.addTextChangedListener(object:TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { query=s?.toString()?.trim()?.lowercase(Locale.ROOT) ?: ""; renderSurahs() }
            override fun afterTextChanged(s:Editable?) {}
        })
        status=label("Loading the Surah index…",12f,p.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(12),0,dp(12)) }
        body.addView(status)
        surahList=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        body.addView(surahList)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }

    private fun loadSurahs() {
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val cached=prefs.getString("surah_index",null)
        if(!cached.isNullOrBlank()) try {
            surahs=JSONArray(cached); renderSurahs()
            status.text="114 Surahs · Saved on this device"
        } catch (_:Exception) {}
        worker.execute {
            var connection:HttpURLConnection?=null
            try {
                connection=(URL("https://api.alquran.cloud/v1/surah").openConnection() as HttpURLConnection).apply {
                    requestMethod="GET"; connectTimeout=15000; readTimeout=20000
                    setRequestProperty("Accept","application/json")
                }
                if(connection.responseCode !in 200..299) throw IllegalStateException("HTTP "+connection.responseCode)
                val response=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if(response.optInt("code")!=200) throw IllegalStateException("API response unsuccessful")
                val data=response.getJSONArray("data")
                if(data.length()!=114) throw IllegalStateException("Unexpected Surah count")
                prefs.edit().putString("surah_index",data.toString()).apply()
                runOnUiThread { surahs=data; status.text="114 Surahs · Updated"; renderSurahs() }
            } catch (_:Exception) {
                runOnUiThread {
                    if(surahs.length()==0) {
                        status.text="Couldn't load the Surah index. Check your connection and tap here to retry."
                        status.setOnClickListener { loadSurahs() }
                    } else status.text="Offline mode · Showing saved Surah index"
                }
            } finally { connection?.disconnect() }
        }
    }

    private fun renderSurahs() {
        if(!::surahList.isInitialized) return
        val p=palette(); surahList.removeAllViews()
        var shown=0
        for(i in 0 until surahs.length()) {
            val item=surahs.optJSONObject(i) ?: continue
            val number=item.optInt("number",i+1)
            val arabic=item.optString("name")
            val english=item.optString("englishName")
            val meaning=item.optString("englishNameTranslation")
            val ayahs=item.optInt("numberOfAyahs")
            val revelation=item.optString("revelationType")
            val haystack="$number $arabic $english $meaning $revelation".lowercase(Locale.ROOT)
            if(query.isNotBlank() && !haystack.contains(query)) continue
            shown++
            val row=LinearLayout(this).apply {
                orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
                setPadding(dp(11),dp(11),dp(11),dp(11)); background=panel(p.surface,p.line,15)
                isClickable=true; isFocusable=true
                setOnClickListener {
                    Toast.makeText(this@QuranActivity,"The Quran reader is coming in the next foundation update.",Toast.LENGTH_SHORT).show()
                }
            }
            val badge=label(number.toString(),13f,p.gold,true).apply {
                gravity=Gravity.CENTER; background=panel(p.deep,p.gold,12)
                layoutParams=LinearLayout.LayoutParams(dp(40),dp(40)).apply { marginEnd=dp(11) }
            }
            val words=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
            words.addView(label(english,15f,p.ink,true))
            words.addView(label("$meaning · $ayahs Ayahs · $revelation",11f,p.muted).apply { setPadding(0,dp(3),0,0) })
            val arabicText=label(arabic,22f,p.gold,true,Typeface.SERIF).apply {
                gravity=Gravity.CENTER; textDirection=android.view.View.TEXT_DIRECTION_RTL
                layoutParams=LinearLayout.LayoutParams(-2,-2).apply { marginStart=dp(7) }
            }
            row.addView(badge); row.addView(words); row.addView(arabicText)
            surahList.addView(row,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
        }
        if(shown==0) surahList.addView(label("No Surahs match your search.",13f,p.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(20),0,dp(20)) })
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
