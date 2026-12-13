package co.uk.yourislam.app

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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

class AsmaAlHusnaActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private var names = JSONArray()
    private var query = ""
    private var favouritesOnly = false
    private var themeKey = "midnight"
    private var audioPlayer: MediaPlayer? = null
    private var audioButton: TextView? = null
    private var audioPreparing = false
    private var activeNameNumber: Int? = null
    private var activeNameButton: TextView? = null
    private var reciterSelector: TextView? = null
    private var recitationMode = "community"

    private data class Palette(val bg:Int,val deep:Int,val green:Int,val gold:Int,val ink:Int,val muted:Int,val surface:Int,val line:Int,val soft:Int)
    private val palettes = mapOf(
        "midnight" to Palette(Color.rgb(16,26,24),Color.rgb(5,29,25),Color.rgb(24,60,53),Color.rgb(214,182,111),Color.rgb(240,242,236),Color.rgb(176,189,181),Color.rgb(27,48,42),Color.rgb(66,91,81),Color.rgb(30,62,53)),
        "emerald" to Palette(Color.rgb(247,244,235),Color.rgb(11,45,37),Color.rgb(18,61,50),Color.rgb(197,161,91),Color.rgb(38,51,46),Color.rgb(104,117,111),Color.WHITE,Color.rgb(228,232,226),Color.rgb(232,240,235)),
        "classic" to Palette(Color.rgb(248,250,247),Color.rgb(36,75,57),Color.rgb(53,107,80),Color.rgb(167,125,54),Color.rgb(38,53,44),Color.rgb(104,119,109),Color.WHITE,Color.rgb(221,230,222),Color.rgb(228,238,229)),
        "desert" to Palette(Color.rgb(245,235,221),Color.rgb(78,57,40),Color.rgb(118,86,56),Color.rgb(177,138,80),Color.rgb(60,48,37),Color.rgb(130,113,95),Color.rgb(255,249,240),Color.rgb(230,216,197),Color.rgb(240,227,208))
    )

    private fun p() = palettes[themeKey] ?: palettes.getValue("midnight")
    private fun dp(v:Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(fill:Int, stroke:Int, radius:Int=16) = GradientDrawable().apply {
        setColor(fill); cornerRadius=dp(radius).toFloat(); setStroke(dp(1),stroke)
    }
    private fun label(value:String,size:Float,color:Int,bold:Boolean=false,family:Typeface?=null) = TextView(this).apply {
        text=value; textSize=size; setTextColor(color)
        if(family!=null) typeface=family else if(bold) setTypeface(typeface,Typeface.BOLD)
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        themeKey=getSharedPreferences("yourislam_home",MODE_PRIVATE).getString("appearance","midnight") ?: "midnight"
        recitationMode=getSharedPreferences("yourislam_asma",MODE_PRIVATE).getString("recitation_mode","community") ?: "community"
        if(!palettes.containsKey(themeKey)) themeKey="midnight"
        WindowCompat.setDecorFitsSystemWindows(window,false)
        window.statusBarColor=Color.TRANSPARENT
        window.navigationBarColor=p().deep
        WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=themeKey=="emerald"||themeKey=="classic"||themeKey=="desert"
        buildPage()
        loadNames()
    }

    private fun buildPage() {
        val c=p()
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(c.bg) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v,insets ->
            val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0,bars.top,0,bars.bottom); insets
        }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(dp(16),dp(12),dp(16),dp(12)); setBackgroundColor(c.deep) }
        val back=label("‹",34f,Color.WHITE,true).apply { gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(dp(42),dp(44)); setOnClickListener { finish() }; contentDescription="Back" }
        val heading=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        heading.addView(label("YourIslam",21f,Color.WHITE,true,Typeface.SERIF).apply { gravity=Gravity.CENTER })
        heading.addView(label("ISLAMIC KNOWLEDGE",9f,c.gold,true).apply { gravity=Gravity.CENTER; letterSpacing=.18f })
        val bookmark=label("☆",27f,c.gold,true).apply { gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(dp(42),dp(44)); setOnClickListener { favouritesOnly=!favouritesOnly; renderList() }; contentDescription="Toggle favourites" }
        header.addView(back); header.addView(heading); header.addView(bookmark)
        root.addView(header)

        val scroll=ScrollView(this).apply { clipToPadding=false }
        content=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(12),dp(16),dp(24)) }
        scroll.addView(content)
        val hero=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(dp(18),dp(22),dp(18),dp(20)); background=rounded(c.deep,c.gold,22) }
        hero.addView(label("أَسْمَاءُ اللَّهِ الْحُسْنَى",31f,c.gold,true,Typeface.SERIF).apply { gravity=Gravity.CENTER; textDirection=android.view.View.TEXT_DIRECTION_RTL })
        hero.addView(label("The 99 Beautiful Names",23f,Color.WHITE,true,Typeface.SERIF).apply { gravity=Gravity.CENTER; setPadding(0,dp(5),0,0) })
        hero.addView(label("Explore the names, pronunciation and meanings",12f,Color.rgb(222,231,224)).apply { gravity=Gravity.CENTER; setPadding(0,dp(8),0,0) })
        content.addView(hero,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })

        content.addView(label("FULL RECITATION",10f,c.muted,true).apply {
            letterSpacing=.12f; setPadding(dp(2),dp(2),0,dp(6))
        })
        reciterSelector=label("",13f,c.ink,true).apply {
            gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(14),dp(12),dp(14),dp(12))
            background=rounded(c.surface,c.line,14)
            isClickable=true; isFocusable=true
            setOnClickListener { showReciterPicker() }
        }
        content.addView(reciterSelector,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
        audioButton=label("",14f,c.gold,true).apply {
            gravity=Gravity.CENTER
            setPadding(dp(14),dp(14),dp(14),dp(14))
            background=rounded(c.surface,c.gold,16)
            isClickable=true; isFocusable=true
            setOnClickListener { playSelectedRecitation() }
        }
        content.addView(audioButton,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(14) })
        updateRecitationControls()

        search=EditText(this).apply {
            hint="Search names or meanings"; textSize=15f; setSingleLine(true)
            setTextColor(c.ink); setHintTextColor(c.muted); setPadding(dp(14),dp(10),dp(14),dp(10))
            background=rounded(c.surface,c.line,16)
        }
        content.addView(search,LinearLayout.LayoutParams(-1,dp(50)).apply { bottomMargin=dp(10) })
        search.addTextChangedListener(object:TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { query=s?.toString()?.trim()?.lowercase(Locale.ROOT) ?: ""; renderList() }
            override fun afterTextChanged(s:Editable?) {}
        })
        status=label("Loading the 99 Names…",12f,c.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(8),0,dp(8)) }
        content.addView(status)
        list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        content.addView(list)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }

    private fun loadNames() {
        val prefs=getSharedPreferences("yourislam_asma",MODE_PRIVATE)
        val cached=prefs.getString("names_json",null)
        if(!cached.isNullOrBlank()) {
            try { names=JSONArray(cached); renderList(); status.text="99 names · Saved for offline access" } catch (_:Exception) {}
        }
        executor.execute {
            var connection:HttpURLConnection?=null
            try {
                connection=(URL("https://api.aladhan.com/v1/asmaAlHusna").openConnection() as HttpURLConnection).apply {
                    requestMethod="GET"; connectTimeout=15000; readTimeout=15000; setRequestProperty("Accept","application/json")
                }
                if(connection.responseCode !in 200..299) throw IllegalStateException("HTTP "+connection.responseCode)
                val response=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if(response.optInt("code")!=200) throw IllegalStateException("API response was not successful")
                val result=response.getJSONArray("data")
                if(result.length()!=99) throw IllegalStateException("Expected 99 names")
                prefs.edit().putString("names_json",result.toString()).apply()
                runOnUiThread { names=result; status.text="99 names · Updated from AlAdhan"; renderList() }
            } catch (_:Exception) {
                runOnUiThread {
                    if(names.length()==0) status.text="Couldn't load the names. Please check your connection and try again."
                    else status.text="Offline mode · Showing saved names"
                }
            } finally { connection?.disconnect() }
        }
    }

    private fun favouriteSet() = getSharedPreferences("yourislam_asma",MODE_PRIVATE)
        .getStringSet("favourites",emptySet())?.toMutableSet() ?: mutableSetOf()

    private fun renderList() {
        if(!::list.isInitialized) return
        val c=p(); list.removeAllViews()
        var shown=0
        for(i in 0 until names.length()) {
            val item=names.optJSONObject(i) ?: continue
            val number=item.optInt("number",i+1)
            val arabic=item.optString("name")
            val transliteration=item.optString("transliteration")
            val meaning=item.optJSONObject("en")?.optString("meaning").orEmpty()
            val key=number.toString()
            if(favouritesOnly && key !in favouriteSet()) continue
            val haystack="$arabic $transliteration $meaning $number".lowercase(Locale.ROOT)
            if(query.isNotBlank() && !haystack.contains(query)) continue
            shown++
            val card=LinearLayout(this).apply {
                orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
                setPadding(dp(12),dp(12),dp(12),dp(12)); background=rounded(c.surface,c.line,16)
                isClickable=true; isFocusable=true; setOnClickListener { showDetail(item) }
            }
            val numberBadge=label(number.toString(),13f,c.gold,true).apply {
                gravity=Gravity.CENTER; background=rounded(c.deep,c.gold,12)
                layoutParams=LinearLayout.LayoutParams(dp(38),dp(38)).apply { marginEnd=dp(12) }
            }
            val words=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
            words.addView(label(transliteration,16f,c.ink,true))
            words.addView(label(meaning,12f,c.muted).apply { setPadding(0,dp(3),0,0) })
            val arabicText=label(arabic,24f,c.gold,true,Typeface.SERIF).apply {
                gravity=Gravity.CENTER; textDirection=android.view.View.TEXT_DIRECTION_RTL
                layoutParams=LinearLayout.LayoutParams(dp(104),-2).apply { marginStart=dp(4) }
            }
            val speaker=label(if(activeNameNumber==number) "Ⅱ" else "▶",18f,c.gold,true).apply {
                gravity=Gravity.CENTER
                layoutParams=LinearLayout.LayoutParams(dp(38),dp(42)).apply { marginStart=dp(4) }
                contentDescription="Play pronunciation for $transliteration"
                setOnClickListener { playNameAudio(number,this) }
            }
            card.addView(numberBadge); card.addView(words); card.addView(arabicText); card.addView(speaker)
            list.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(9) })
        }
        if(shown==0) list.addView(label(if(favouritesOnly) "No favourites yet. Open a name and save it." else "No matching names found.",13f,c.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(22),0,dp(22)) })
    }

    private fun showDetail(item:JSONObject) {
        val c=p(); val number=item.optInt("number")
        val arabic=item.optString("name")
        val transliteration=item.optString("transliteration")
        val meaning=item.optJSONObject("en")?.optString("meaning").orEmpty()
        val favs=favouriteSet(); val saved=number.toString() in favs
        val body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(dp(18),dp(16),dp(18),dp(8)) }
        body.addView(label("NAME $number OF 99",11f,c.gold,true).apply { gravity=Gravity.CENTER })
        body.addView(label(arabic,38f,c.gold,true,Typeface.SERIF).apply { gravity=Gravity.CENTER; textDirection=android.view.View.TEXT_DIRECTION_RTL; setPadding(0,dp(10),0,dp(10)) })
        body.addView(label(transliteration,21f,c.ink,true,Typeface.SERIF).apply { gravity=Gravity.CENTER })
        body.addView(label(meaning,16f,c.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(8),0,dp(10)) })
        body.addView(label("English meaning provided by AlAdhan. Transliteration is a pronunciation aid.",11f,c.muted).apply { gravity=Gravity.CENTER })
        body.addView(label("Use the player above to listen to the complete recitation.",11f,c.gold).apply { gravity=Gravity.CENTER; setPadding(0,dp(8),0,0) })
        body.setBackgroundColor(c.surface)
        val dialog=AlertDialog.Builder(this).setView(body)
            .setPositiveButton(if(saved) "Remove favourite" else "Save favourite") { _,_ ->
                val updated=favouriteSet()
                if(saved) updated.remove(number.toString()) else updated.add(number.toString())
                getSharedPreferences("yourislam_asma",MODE_PRIVATE).edit().putStringSet("favourites",updated).apply()
                renderList()
            }
            .setNegativeButton("Close",null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(rounded(c.surface,c.line,20))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(c.gold)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(c.gold)
        }
        dialog.show()
    }

    private fun playNameAudio(number:Int, button:TextView) {
        if(activeNameNumber==number && audioPlayer!=null) {
            val current=audioPlayer!!
            if(current.isPlaying) {
                current.pause()
                button.text="▶"
            } else {
                current.start()
                button.text="Ⅱ"
            }
            return
        }
        releaseAudio()
        updateRecitationControls()
        activeNameNumber=number
        activeNameButton=button
        button.text="…"
        val player=MediaPlayer()
        audioPlayer=player
        try {
            player.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            player.setDataSource("https://raw.githubusercontent.com/soachishti/Asma-ul-Husna/master/audio/$number.mp3")
            player.setOnPreparedListener {
                audioPreparing=false
                it.start()
                button.text="Ⅱ"
            }
            player.setOnCompletionListener {
                releaseAudio()
                button.text="▶"
            }
            player.setOnErrorListener { _,_,_ ->
                releaseAudio()
                button.text="▶"
                Toast.makeText(this,"This pronunciation couldn't be played. Please try again.",Toast.LENGTH_LONG).show()
                true
            }
            audioPreparing=true
            player.prepareAsync()
        } catch (_:Exception) {
            releaseAudio()
            button.text="▶"
            Toast.makeText(this,"This pronunciation couldn't be loaded. Please check your connection.",Toast.LENGTH_LONG).show()
        }
    }

    private fun updateRecitationControls() {
        if(!::content.isInitialized || audioButton==null) return
        val c=p()
        if(recitationMode=="atif") {
            reciterSelector?.text="Atif Aslam · Coke Studio  ▾"
            audioButton?.text="▶  Play Atif Aslam recitation on YouTube"
            audioButton?.setTextColor(c.gold)
        } else {
            reciterSelector?.text="Community recitation · CC0 audio  ▾"
            if(audioPlayer==null && !audioPreparing) audioButton?.text="▶  Listen to all 99 Names  ·  3:31"
        }
    }

    private fun showReciterPicker() {
        val c=p()
        val panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(20),dp(18),dp(20),dp(12))
            setBackgroundColor(c.surface)
        }
        panel.addView(label("Choose full recitation",20f,c.ink,true,Typeface.SERIF).apply {
            setPadding(0,0,0,dp(14))
        })

        var dialogRef:AlertDialog?=null
        fun option(title:String, subtitle:String, mode:String, enabled:Boolean=true) {
            val selected=recitationMode==mode
            val row=LinearLayout(this).apply {
                orientation=LinearLayout.HORIZONTAL
                gravity=Gravity.CENTER_VERTICAL
                setPadding(dp(12),dp(12),dp(12),dp(12))
                background=rounded(if(selected) c.soft else c.surface,if(selected) c.gold else c.line,14)
                isClickable=true; isFocusable=true
            }
            val words=LinearLayout(this).apply {
                orientation=LinearLayout.VERTICAL
                layoutParams=LinearLayout.LayoutParams(0,-2,1f)
            }
            words.addView(label(title,14f,if(enabled)c.ink else c.muted,true))
            words.addView(label(subtitle,11f,c.muted).apply { setPadding(0,dp(4),0,0) })
            row.addView(words)
            row.addView(label(if(selected) "●" else "○",19f,if(selected)c.gold else c.muted,true).apply {
                gravity=Gravity.CENTER
                layoutParams=LinearLayout.LayoutParams(dp(30),dp(34))
            })
            row.setOnClickListener {
                if(!enabled) {
                    Toast.makeText(this,"Atif Aslam audio can be added once we have permission to host the recording.",Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                recitationMode=mode
                getSharedPreferences("yourislam_asma",MODE_PRIVATE).edit().putString("recitation_mode",recitationMode).apply()
                if(audioPlayer!=null && activeNameNumber==null) releaseAudio()
                updateRecitationControls()
                dialogRef?.dismiss()
            }
            panel.addView(row,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(9) })
        }

        option("Community recitation","Complete recording · plays inside the app","community")
        option("Atif Aslam · Coke Studio","Original complete performance · YouTube","atif",true)
        val dialog=AlertDialog.Builder(this).setView(panel)
            .setNegativeButton("Close",null)
            .create()
        dialogRef=dialog
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(rounded(c.surface,c.line,20))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(c.gold)
        }
        dialog.show()
    }

    private fun playSelectedRecitation() {
        if(recitationMode=="atif") {
            try {
                startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://youtu.be/lgm3puP3tMA?is=l3mQZv2mnTgh9ENI")))
            } catch (_:Exception) {
                Toast.makeText(this,"Couldn't open the Coke Studio video. Please try again.",Toast.LENGTH_LONG).show()
            }
        } else {
            toggleFullRecitation()
        }
    }

    private fun toggleFullRecitation() {
        val current=audioPlayer
        if(current!=null) {
            if(current.isPlaying) {
                current.pause()
                audioButton?.text="▶  Resume recitation"
            } else {
                current.start()
                audioButton?.text="Ⅱ  Pause recitation"
            }
            return
        }
        if(audioPreparing) return
        audioPreparing=true
        audioButton?.text="Loading recitation…"
        val player=MediaPlayer()
        audioPlayer=player
        try {
            player.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            player.setDataSource("https://upload.wikimedia.org/wikipedia/commons/5/54/Asma_Ul_Husna.ogg")
            player.setOnPreparedListener {
                audioPreparing=false
                it.start()
                audioButton?.text="Ⅱ  Pause recitation"
            }
            player.setOnCompletionListener {
                releaseAudio()
                audioButton?.text="▶  Listen to all 99 Names  ·  3:31"
            }
            player.setOnErrorListener { _,_,_ ->
                releaseAudio()
                audioButton?.text="▶  Retry recitation"
                Toast.makeText(this,"Audio couldn't be played. Please try again.",Toast.LENGTH_LONG).show()
                true
            }
            player.prepareAsync()
        } catch (_:Exception) {
            releaseAudio()
            audioButton?.text="▶  Retry recitation"
            Toast.makeText(this,"Audio couldn't be loaded. Please check your connection.",Toast.LENGTH_LONG).show()
        }
    }

    private fun releaseAudio() {
        audioPreparing=false
        try { audioPlayer?.release() } catch (_:Exception) {}
        audioPlayer=null
    }

    override fun onDestroy() { releaseAudio(); super.onDestroy(); executor.shutdownNow() }
}
