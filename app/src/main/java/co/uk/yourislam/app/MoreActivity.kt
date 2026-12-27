package co.uk.yourislam.app

import android.content.Intent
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

class MoreActivity : AppCompatActivity() {
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun round(fill:Int,stroke:Int)=GradientDrawable().apply { setColor(fill); cornerRadius=dp(18).toFloat(); setStroke(dp(1),stroke) }
    private fun label(value:String,size:Float,color:Int,bold:Boolean=false)=TextView(this).apply { text=value; textSize=size; setTextColor(color); if(bold)setTypeface(typeface,Typeface.BOLD) }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val key=getSharedPreferences("yourislam_home",MODE_PRIVATE).getString("appearance","midnight") ?: "midnight"
        val midnight=key=="midnight"
        val bg=when(key) { "emerald"->Color.rgb(247,244,235); "classic"->Color.rgb(248,250,247); "desert"->Color.rgb(245,235,221); else->Color.rgb(16,26,24) }
        val deep=when(key) { "emerald"->Color.rgb(11,45,37); "classic"->Color.rgb(36,75,57); "desert"->Color.rgb(78,57,40); else->Color.rgb(5,29,25) }
        val gold=when(key) { "emerald"->Color.rgb(197,161,91); "classic"->Color.rgb(167,125,54); "desert"->Color.rgb(177,138,80); else->Color.rgb(214,182,111) }
        val ink=if(midnight) Color.rgb(240,242,236) else Color.rgb(38,51,46)
        val muted=if(midnight) Color.rgb(176,189,181) else Color.rgb(104,117,111)
        WindowCompat.setDecorFitsSystemWindows(window,false); window.statusBarColor=Color.TRANSPARENT; window.navigationBarColor=deep
        WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=!midnight
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(bg) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v,i -> val b=i.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(0,b.top,0,b.bottom); i }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(dp(16),dp(14),dp(16),dp(14)); setBackgroundColor(deep) }
        val back=label("‹  Home",16f,Color.WHITE,true).apply { setOnClickListener { finish() } }
        header.addView(back); header.addView(label("More",20f,gold,true).apply { gravity=Gravity.END; layoutParams=LinearLayout.LayoutParams(0,-2,1f) })
        root.addView(header)
        val scroll=ScrollView(this)
        val body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(18),dp(20),dp(18),dp(24)) }
        body.addView(label("Explore YourIslam",26f,ink,true).apply { typeface=Typeface.SERIF })
        body.addView(label("More tools and Islamic learning resources",13f,muted).apply { setPadding(0,dp(4),0,dp(18)) })
        fun tile(icon:String,title:String,subtitle:String,action:()->Unit) {
            val card=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(dp(16),dp(17),dp(16),dp(17)); background=round(deep,gold); isClickable=true; isFocusable=true; setOnClickListener { action() } }
            card.addView(label(icon,27f,gold,true).apply { gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(dp(48),dp(48)) })
            val words=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
            words.addView(label(title,17f,Color.WHITE,true))
            words.addView(label(subtitle,12f,Color.rgb(220,228,220)).apply { setPadding(0,dp(4),0,0) })
            card.addView(words); card.addView(label("›",28f,gold,true))
            body.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })
        }
        tile("۞","The Holy Quran","Read the Quran · 114 Surahs") { startActivity(Intent(this,QuranActivity::class.java)) }
        tile("☪","Islamic Calendar","Hijri dates, holidays and events") { startActivity(Intent(this,IslamicHolidaysActivity::class.java)) }
        tile("✧","99 Names of Allah","Asma Al-Husna · meanings and favourites") { startActivity(Intent(this,AsmaAlHusnaActivity::class.java)) }
        tile("▤","Local Masjid","Your selected masjid and prayer timetable") { startActivity(Intent(this,MainActivity::class.java)) }
        body.addView(label("More features will be added here over time.",12f,muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(12),0,0) })
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
    }
}
