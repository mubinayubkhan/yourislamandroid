package co.uk.yourislam.app

import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.SpannableStringBuilder
import android.text.style.ImageSpan
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.media.MediaPlayer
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
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var surahList: LinearLayout
    private lateinit var readerScroll: ScrollView
    private lateinit var continueTitle: TextView
    private lateinit var continueSubtitle: TextView
    private var surahs = JSONArray()
    private var query = ""
    private var themeKey = "midnight"
    private var selectedSurah = 1
    private var currentPage = 1
    private var translationVisible = true
    private var readerMode = "modern"
    private var activeScreen = "index"
    private var requestToken = 0
    private var currentArabicAyahs = JSONArray()
    private var currentTranslations: Map<Int,String> = emptyMap()
    private var audioPlayer: MediaPlayer? = null
    private var audioSessionActive = false
    private var audioPlaybackToken = 0
    private var audioRequestToken = 0
    private var reciterAudioUrls: Map<Int,List<String>> = emptyMap()
    private var reciterAudioEdition: String? = null
    private var reciterAudioSurah: Int? = null
    private var selectedReciter = "ar.alafasy"
    private var selectedReciterName = "Mishary Rashid Alafasy"
    private var audioStatus: TextView? = null
    private var audioControl: TextView? = null
    private var audioPanel: LinearLayout? = null
    private var audioSeekBar: SeekBar? = null
    private var audioSeekLabel: TextView? = null
    private var currentAudioTitle: String? = null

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
        selectedReciter=normaliseReciterId(getSharedPreferences("yourislam_quran",MODE_PRIVATE).getString("audio_reciter","ar.alafasy") ?: "ar.alafasy")
        selectedReciterName=reciterName(selectedReciter)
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
        root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(p.bg) }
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
        body.addView(label("♡   My Quran · Bookmarks and recent reading",13f,p.ink,true).apply { gravity=Gravity.CENTER; setPadding(dp(12),dp(13),dp(12),dp(13)); background=panel(p.surface,p.gold,14); setOnClickListener { showMyQuran() } },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(14) })
        body.addView(label("♫   Reciter: $selectedReciterName  ·  Change",12f,p.gold,true).apply { gravity=Gravity.CENTER; setPadding(dp(12),dp(11),dp(12),dp(11)); background=panel(p.deep,p.gold,14); setOnClickListener { showReciterPicker() } },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(14) })
        body.addView(label("۞   Experimental verse-count comparison  ·  Al-Kahf",13f,p.gold,true).apply { gravity=Gravity.CENTER; setPadding(dp(12),dp(13),dp(12),dp(13)); background=panel(p.surface,p.gold,14); setOnClickListener { showAyahCountComparison() } },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(14) })

        val continueCard=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(14),dp(13),dp(14),dp(13)); background=panel(p.surface,p.line,16)
        }
        val continueWords=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        continueWords.addView(label("YOUR READING JOURNEY",10f,p.gold,true).apply { letterSpacing=.1f })
        continueTitle=label("Start your reading journey",17f,p.ink,true).apply { setPadding(0,dp(4),0,dp(2)) }
        continueSubtitle=label("Choose a Surah to begin",12f,p.muted)
        continueWords.addView(continueTitle)
        continueWords.addView(continueSubtitle)
        refreshContinueCard()
        continueCard.isClickable=true
        continueCard.isFocusable=true
        continueCard.setOnClickListener {
            val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
            val savedSurah=prefs.getInt("last_surah",0)
            val savedPage=prefs.getInt("last_page",1)
            val savedMode=prefs.getString("last_mode","modern") ?: "modern"
            if(savedSurah>0) {
                selectedSurah=savedSurah
                readerMode=savedMode
                currentPage=savedPage.coerceIn(1,604)
                if(savedMode=="mushaf") { showMushafReader(); loadMushafPage(currentPage) }
                else { showModernReader(); loadSurahText(savedSurah) }
            } else if(surahs.length()>0) openSurah(1)
        }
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
        if(audioSessionActive) addAudioMiniPlayer()

        setContentView(root)
        ViewCompat.requestApplyInsets(root)
    }

    private fun showAyahCountComparison() {
        activeScreen="comparison"
        requestToken++
        root.removeAllViews()
        readerHeader("Verse-count comparison","Experimental · Read-only · Surah Al-Kahf")
        val scroll=ScrollView(this)
        readerScroll=scroll
        body=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(16),dp(16),dp(16),dp(24))
        }
        readerScroll.addView(body)
        root.addView(readerScroll,LinearLayout.LayoutParams(-1,0,1f))
        addAudioMiniPlayer()
        val p=palette()
        body.addView(label("A different way of marking verse endings",20f,p.ink,true,Typeface.SERIF).apply {
            setPadding(0,0,0,dp(8))
        })
        body.addView(label("The Quranic wording is unchanged. These traditions differ in whether a particular phrase is treated as the end of an Ayah.",13f,p.muted).apply {
            setLineSpacing(dp(4).toFloat(),1f)
            setPadding(0,0,0,dp(16))
        })
        fun example(reference:String,phrase:String,first:Boolean,later:Boolean,kufan:Boolean) {
            val card=LinearLayout(this).apply {
                orientation=LinearLayout.VERTICAL
                setPadding(dp(14),dp(14),dp(14),dp(14))
                background=panel(p.surface,p.line,15)
            }
            card.addView(label(reference,12f,p.gold,true))
            card.addView(label(phrase,23f,p.ink,false,Typeface.SERIF).apply {
                gravity=Gravity.END
                textDirection=View.TEXT_DIRECTION_RTL
                setPadding(0,dp(10),0,dp(12))
            })
            fun status(name:String,counted:Boolean) {
                card.addView(label("$name  ·  "+if(counted) "Verse ending" else "Not a verse ending",12f,if(counted) p.gold else p.muted,true).apply {
                    setPadding(0,dp(4),0,dp(4))
                })
            }
            status("First Medinan",first)
            status("Later Medinan",later)
            status("Kufan",kufan)
            body.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(10) })
        }
        example("Example 1 · Kufan reference 18:22","مَا يَعْلَمُهُمْ إِلَّا قَلِيل",false,true,true)
        example("Example 2 · Kufan reference 18:23","إِنِّي فَاعِلٌ ذَٰلِكَ غَدًا",true,false,true)

        body.addView(label("Try the experimental reader",17f,p.ink,true,Typeface.SERIF).apply {
            setPadding(0,dp(16),0,dp(8))
        })
        body.addView(label("These are complete 105-Ayah sequences reconstructed from the validated word boundaries. The default Quran reader remains Kufan.",12f,p.muted).apply {
            setPadding(0,0,0,dp(10))
        })
        fun readerButton(caption:String,which:String) {
            body.addView(label(caption,13f,p.gold,true).apply {
                gravity=Gravity.CENTER
                setPadding(dp(12),dp(12),dp(12),dp(12))
                background=panel(p.deep,p.gold,13)
                setOnClickListener { showMedinanReader(which) }
            },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
        }
        readerButton("Read Al-Kahf · First Medinan (105)","firstMedinan")
        readerButton("Read Al-Kahf · Later Medinan (105)","laterMedinan")
        readerButton("Read Hud · First Medinan (122)","hudFirstMedinan")
        readerButton("Read Hud · Later Medinan (121)","hudLaterMedinan")
        body.addView(label("What this tells us",17f,p.ink,true,Typeface.SERIF).apply {
            setPadding(0,dp(10),0,dp(6))
        })
        body.addView(label("At Kufan reference 18:22, the Later Medinan count marks an ending after the complete phrase “mā yaʿlamuhum illā qalīl”; the First Medinan count does not, while Kufan does. At “ghadan”, the First Medinan and Kufan counts mark an ending, while the Later Medinan count does not. These are sourced examples, not the complete set of differences in Al-Kahf.",13f,p.muted).apply {
            setLineSpacing(dp(4).toFloat(),1f)
        })
        body.addView(label("Important: this is a small, sourced illustration—not a complete numbering system. The reader, audio, bookmarks and reading progress continue to use the existing Kufan/API Ayah IDs.",12f,p.gold,true).apply {
            setLineSpacing(dp(4).toFloat(),1f)
            setPadding(0,dp(14),0,dp(8))
        })
        body.addView(label("Source: Muhammad Riyaadh Obaray, The Verse-Terminals: A Simplified Study of the Nāẓimat al-Zuhr (al-Tanzil Institute, 2023), Surah Al-Kahf, pp. 47–48; based on al-Shāṭibī’s Nāẓimat al-Zuhr and al-Dānī’s al-Bayān.",10f,p.muted).apply {
            setPadding(0,dp(6),0,0)
        })
    }



    private fun playMedinanSurah(surah:Int=selectedSurah,startIndex:Int=currentSurahAyahIndex) {
        // Freeze the exact source Ayah before requesting another reciter. Otherwise the
        // outgoing MediaPlayer can complete during the network request and advance the
        // shared index while the replacement stream is being prepared.
        val sourceCount=if(surah==11) 123 else 110
        val resumeIndex=startIndex.coerceIn(0,sourceCount-1)
        audioPlaybackToken++
        try { audioPlayer?.release() } catch (_:Exception) {}
        audioPlayer=null
        selectedSurah=surah
        currentAudioSurah=surah
        currentAudioAyah=null
        currentAudioIsSurah=true
        continuousSurahPlayback=true
        currentSurahAyahIndex=resumeIndex
        audioStatus?.text="Preparing the original Surah audio sequence…"
        audioControl?.text="▶"
        loadReciterAudio(surah) { audioReady ->
            if(!audioReady || !continuousSurahPlayback || selectedSurah!=surah || currentAudioSurah!=surah) return@loadReciterAudio
            // Reuse the loaded canonical source list when changing reciters.
            if(currentArabicAyahs.length()==sourceCount) {
                currentSurahAyahIndex=resumeIndex
                syncAudioSeekBar()
                playSurahAyahAtIndex(resumeIndex)
                return@loadReciterAudio
            }
            worker.execute {
                var connection:HttpURLConnection?=null
                try {
                    connection=(URL("https://api.alquran.cloud/v1/surah/$surah/quran-uthmani").openConnection() as HttpURLConnection).apply {
                        connectTimeout=20000; readTimeout=25000; setRequestProperty("Accept","application/json")
                    }
                    if(connection.responseCode !in 200..299) throw IllegalStateException("HTTP " + connection.responseCode)
                    val response=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    if(response.optInt("code")!=200) throw IllegalStateException("Quran text API response unsuccessful")
                    val ayahs=response.getJSONObject("data").getJSONArray("ayahs")
                    if(ayahs.length()!=sourceCount) throw IllegalStateException("Unexpected source Ayah count")
                    runOnUiThread {
                        if(continuousSurahPlayback && selectedSurah==surah && currentAudioSurah==surah) {
                            currentArabicAyahs=ayahs
                            currentSurahAyahIndex=resumeIndex
                            syncAudioSeekBar()
                            playSurahAyahAtIndex(resumeIndex)
                        }
                    }
                } catch(e:Exception) {
                    runOnUiThread {
                        continuousSurahPlayback=false
                        audioStatus?.text="Couldn't prepare Surah playback: " + (e.message ?: "Please try again.")
                        audioControl?.text="▶"
                    }
                } finally { connection?.disconnect() }
            }
        }
    }

    // Keep runtime token boundaries identical to scripts/validate_verse_count_fixture.py.
    // Display tokens retain the untouched Uthmani source text.
    private fun medinanNormaliseArabic(value:String):String {
        val text=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFKC).replace("\u0640","")
        val normalized=StringBuilder()
        for(ch in text) {
            if(ch=='\u0670') { normalized.append('\u0627'); continue }
            when(Character.getType(ch)) {
                Character.NON_SPACING_MARK.toInt(),
                Character.ENCLOSING_MARK.toInt(),
                Character.FORMAT.toInt() -> continue
            }
            val mapped=when(ch) {
                '\u0671','\u0622','\u0623','\u0625' -> '\u0627'
                '\u0649' -> '\u064A'
                '\u0621' -> '\u0627'
                '\u0626' -> '\u064A'
                '\u0624' -> '\u0648'
                else -> ch
            }
            normalized.append(mapped)
        }
        return normalized.toString().replace(Regex("ا{2,}"),"ا").replace(Regex("([يو])\\1+"),"$1")
    }

    private fun medinanTokenCount(value:String):Int =
        Regex("[\\u0621-\\u063A\\u0641-\\u064A\\u066E-\\u06D3\\u06FA-\\u06FC]+")
            .findAll(medinanNormaliseArabic(value)).count()

    private fun medinanDisplayTokens(value:String):List<String> =
        value.trim().split(Regex("\\s+")).filter { it.isNotBlank() && medinanTokenCount(it)>0 }

    private data class MedinanWord(val text:String,val globalAyah:Int,val ayahInSurah:Int)
    private data class MedinanSegment(
        val number:Int,val text:String,val globalAyah:Int,val ayahInSurah:Int,
        val canPlay:Boolean,val translation:String
    )

    private fun showMedinanReader(sequenceName:String) {
        val surahNumber=when(sequenceName) {
            "firstMedinan","laterMedinan" -> 18
            "hudFirstMedinan","hudLaterMedinan" -> 11
            else -> return
        }
        val hud=surahNumber==11
        val sequenceKey=if(sequenceName=="hudFirstMedinan") "firstMedinan"
            else if(sequenceName=="hudLaterMedinan") "laterMedinan" else sequenceName
        selectedSurah=surahNumber
        currentArabicAyahs=JSONArray()
        currentTranslations=emptyMap()
        readerMode="medinan-experimental"
        pendingMedinanSourceAyahNumber=null
        highlightedMedinanPlayingAyahs=emptySet()
        activeScreen="medinan"
        requestToken++
        val token=requestToken
        root.removeAllViews()
        val displayCount=if(hud) if(sequenceKey=="firstMedinan") 122 else 121 else 105
        val surahTitle=if(hud) "Hud" else "Al-Kahf"
        medinanDisplayCount=displayCount
        medinanDisplayAyahBySourceAyah=emptyMap()
        currentSurahAyahIndex=0
        lastMedinanPlaybackIndex=0
        readerHeader("$surahTitle · " + if(sequenceKey=="firstMedinan") "First Medinan" else "Later Medinan","Experimental numbering · $displayCount Ayahs")
        readerScroll=ScrollView(this).apply { clipToPadding=false; isFillViewport=true }
        body=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(16),dp(14),dp(16),dp(24))
        }
        readerScroll.addView(body)
        root.addView(readerScroll,LinearLayout.LayoutParams(-1,0,1f))
        addAudioMiniPlayer()
        val p=palette()
        body.addView(label("Experimental Arabic reader",19f,p.ink,true,Typeface.SERIF))
        body.addView(label("The Arabic text is reconstructed from the canonical Uthmani source using the validated word-end offsets. This view does not change your normal reader, bookmarks or reading progress.",12f,p.muted).apply {
            setPadding(0,dp(6),0,dp(12)); setLineSpacing(dp(3).toFloat(),1f)
        })
        body.addView(label("▶  Play entire Surah",13f,p.gold,true).apply {
            gravity=Gravity.CENTER
            setPadding(dp(12),dp(11),dp(12),dp(11))
            background=panel(p.deep,p.gold,13)
            setOnClickListener { playMedinanSurah(surahNumber) }
        },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
        body.addView(label("Individual audio is available only when a displayed segment exactly matches one complete source Ayah. Split or multi-Ayah segments are deliberately disabled to prevent incorrect recitation. Complete English source translations are shown beneath the Medinan segments; bookmarking remains disabled in this experimental view.",11f,p.muted).apply {
            setPadding(dp(10),dp(10),dp(10),dp(12)); background=panel(p.surface,p.line,12)
        })
        val loading=label("Loading and verifying the $surahTitle text…",12f,p.muted).apply {
            gravity=Gravity.CENTER; setPadding(0,dp(20),0,dp(20))
        }
        body.addView(loading)
        worker.execute {
            var connection:HttpURLConnection?=null
            try {
                val boundaryPath=if(hud) "quran/verse-counts/medinan_hud_boundaries.generated.json" else "quran/verse-counts/medinan_al_kahf_boundaries.json"
                val boundary=JSONObject(assets.open(boundaryPath).bufferedReader().use { it.readText() })
                val ends=JSONArray()
                val endingGlobals=JSONArray()
                if(hud) {
                    if(boundary.optString("status")!="generated_validation_artifact_not_runtime_data" || !boundary.getJSONObject("contentIntegrity").optBoolean("boundaryOnly"))
                        throw IllegalStateException("Hud boundary data has not passed its validation safeguards")
                    val sequence=boundary.getJSONObject("sequences").getJSONArray(sequenceKey)
                    for(i in 0 until sequence.length()) {
                        val row=sequence.getJSONObject(i)
                        ends.put(row.optInt("wordIndex"))
                        endingGlobals.put(row.optInt("sourceGlobalAyah"))
                    }
                } else {
                    if(boundary.optString("status")!="validated_research_data_not_yet_consumed_by_app") throw IllegalStateException("Unexpected boundary dataset status")
                    val sequence=boundary.getJSONObject("sequences").getJSONObject(sequenceKey)
                    val sourceEnds=sequence.getJSONArray("wordEndOffsets")
                    val sourceGlobals=sequence.getJSONArray("sourceGlobalAyahAtEnd")
                    for(i in 0 until sourceEnds.length()) { ends.put(sourceEnds.optInt(i)); endingGlobals.put(sourceGlobals.optInt(i)) }
                }
                if(ends.length()!=displayCount || endingGlobals.length()!=displayCount) throw IllegalStateException("Expected $displayCount verse boundaries")
                val endpoint="https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-uthmani,en.sahih"
                connection=(URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout=20000; readTimeout=25000; setRequestProperty("Accept","application/json")
                }
                if(connection.responseCode !in 200..299) throw IllegalStateException("HTTP "+connection.responseCode)
                val response=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if(response.optInt("code")!=200) throw IllegalStateException("Quran text API response unsuccessful")
                val editions=response.getJSONArray("data")
                val arabic=editions.getJSONObject(0).getJSONArray("ayahs")
                val english=editions.getJSONObject(1).getJSONArray("ayahs")
                val sourceCount=if(hud) 123 else 110
                if(arabic.length()!=sourceCount || english.length()!=sourceCount) throw IllegalStateException("Unexpected Arabic or translation source Ayah count")
                val translationByGlobal=mutableMapOf<Int,String>()
                for(i in 0 until english.length()) {
                    val ayah=english.getJSONObject(i)
                    val global=ayah.optInt("number")
                    val text=cleanTranslation(ayah.optString("text"))
                    if(global<=0 || text.isBlank() || translationByGlobal.put(global,text)!=null)
                        throw IllegalStateException("Invalid or duplicate translation source Ayah")
                }
                val words=mutableListOf<MedinanWord>()
                val sourceRanges=mutableMapOf<Int,IntRange>()
                val openingBasmala="بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
                val openingBasmalaWords=openingBasmala.split(Regex("\\s+"))
                val displayAyahBySourceAyah=mutableMapOf<Int,MutableList<Int>>()
                for(i in 0 until arabic.length()) {
                    val ayah=arabic.getJSONObject(i)
                    val global=ayah.optInt("number")
                    val ayahNo=ayah.optInt("numberInSurah")
                    var tokens=medinanDisplayTokens(ayah.optString("text"))
                    if(ayahNo==1) {
                        if(tokens.size<5 || tokens.take(4).joinToString("") { medinanNormaliseArabic(it) } != openingBasmalaWords.joinToString("") { medinanNormaliseArabic(it) })
                            throw IllegalStateException("Opening Bismillah could not be safely identified")
                        tokens=tokens.drop(4)
                    }
                    val start=words.size
                    tokens.forEach { rawToken ->
                        repeat(medinanTokenCount(rawToken)) { words.add(MedinanWord(rawToken,global,ayahNo)) }
                    }
                    if(words.size==start) throw IllegalStateException("Empty source Ayah " + ayahNo)
                    sourceRanges[global]=start until words.size
                }
                val sourceWordCount=if(hud) boundary.getJSONObject("sourceCounts").optInt("totalWords") else boundary.getJSONObject("source").optInt("wordCount")
                if(words.size+4!=sourceWordCount) throw IllegalStateException("Canonical word count does not match validated data after separating the opening Bismillah")
                val adjustedEnds=(0 until ends.length()).map { ends.optInt(it)-4 }
                if(adjustedEnds.last()!=words.size) throw IllegalStateException("Final boundary does not cover the Surah after separating the opening Bismillah")
                if(sourceRanges.keys!=translationByGlobal.keys) throw IllegalStateException("Arabic and translation source Ayah IDs do not match")
                val segments=mutableListOf<MedinanSegment>()
                var translatedSourceCount=0
                var previous=0
                for(i in 0 until ends.length()) {
                    val end=adjustedEnds[i]
                    if(end<=previous || end>words.size) throw IllegalStateException("Invalid boundary order at Ayah " + (i+1))
                    val slice=words.subList(previous,end)
                    slice.map { it.ayahInSurah }.distinct().forEach { sourceAyah -> displayAyahBySourceAyah.getOrPut(sourceAyah) { mutableListOf() }.add(i+1) }
                    val globalSet=slice.map { it.globalAyah }.distinct()
                    val declaredGlobal=endingGlobals.optInt(i)
                    if(slice.last().globalAyah!=declaredGlobal) throw IllegalStateException("Source Ayah mapping mismatch at displayed Ayah " + (i+1))
                    val onlyGlobal=globalSet.singleOrNull()
                    val range=onlyGlobal?.let { sourceRanges[it] }
                    val completeSourceAyah=onlyGlobal!=null && range!=null &&
                        previous==range.first && end==range.last+1
                    // Keep each complete source translation intact. If a source Ayah is
                    // split by a Medinan boundary, attach its translation only to the
                    // displayed segment containing that source Ayah's final word.
                    val completedSourceGlobals=sourceRanges.entries
                        .filter { it.value.last < end && it.value.last >= previous }
                        .sortedBy { it.value.first }
                        .map { it.key }
                    val translationParts=completedSourceGlobals.map { global ->
                        translationByGlobal[global] ?: throw IllegalStateException("Missing translation for source Ayah ID " + global)
                    }
                    translatedSourceCount+=completedSourceGlobals.size
                    segments.add(MedinanSegment(i+1,slice.joinToString(" ") { it.text },
                        if(completeSourceAyah) onlyGlobal!! else declaredGlobal,
                        if(completeSourceAyah) slice.first().ayahInSurah else 0,
                        completeSourceAyah,translationParts.joinToString("\n\n")))
                    previous=end
                }
                if(previous!=words.size || segments.size!=displayCount || translatedSourceCount!=sourceCount || translationByGlobal.size!=sourceCount)
                    throw IllegalStateException("Arabic boundary or translation coverage check failed")
                runOnUiThread {
                    if(token!=requestToken || activeScreen!="medinan") return@runOnUiThread
                    body.removeView(loading)
                    // Retain the canonical source Ayah array for individual playback,
                    // reciter changes and seek navigation in both experimental Surahs.
                    currentArabicAyahs=arabic
                    medinanDisplayAyahBySourceAyah=displayAyahBySourceAyah.mapValues { it.value.toList() }
                    // Re-render the seek position using the selected Medinan display count
                    // as soon as the source-to-display crosswalk becomes available.
                    syncAudioSeekBar()
                    // Playback may have started before this crosswalk was available. Keep the
                    // source Ayah request and apply it after the display cards are mounted.
                    if(continuousSurahPlayback && currentAudioSurah==surahNumber) {
                        currentArabicAyahs.optJSONObject(currentSurahAyahIndex)?.let { activeAyah ->
                            pendingMedinanSourceAyahNumber=activeAyah.optInt("numberInSurah",currentSurahAyahIndex+1)
                        }
                    }
                    body.addView(label(openingBasmala,27f,p.gold,false,Typeface.SERIF).apply {
                        gravity=Gravity.CENTER
                        textDirection=View.TEXT_DIRECTION_RTL
                        textAlignment=View.TEXT_ALIGNMENT_CENTER
                        layoutDirection=View.LAYOUT_DIRECTION_RTL
                        setPadding(0,dp(12),0,dp(16))
                    })
                    for(segment in segments) {
                        val card=LinearLayout(this).apply {
                            tag="ayah_card_${segment.number}"
                            orientation=LinearLayout.VERTICAL
                            layoutDirection=View.LAYOUT_DIRECTION_RTL
                            setPadding(dp(14),dp(13),dp(14),dp(13))
                            background=ayahCardBackground(segment.number,p)
                        }
                        card.addView(label("AYAH  " + segment.number,10f,p.gold,true))
                        card.addView(label(segment.text,24f,p.ink,false,Typeface.SERIF).apply {
                            gravity=Gravity.RIGHT
                            textDirection=View.TEXT_DIRECTION_RTL
                            textAlignment=View.TEXT_ALIGNMENT_GRAVITY
                            layoutDirection=View.LAYOUT_DIRECTION_RTL
                            setLineSpacing(dp(8).toFloat(),1f)
                            setPadding(0,dp(10),0,dp(8))
                        })
                        if(segment.translation.isNotBlank()) {
                            card.addView(label(segment.translation,15f,p.ink).apply {
                                gravity=Gravity.START
                                textDirection=View.TEXT_DIRECTION_LTR
                                textAlignment=View.TEXT_ALIGNMENT_TEXT_START
                                layoutDirection=View.LAYOUT_DIRECTION_LTR
                                setLineSpacing(dp(4).toFloat(),1f)
                                setPadding(0,dp(8),0,dp(4))
                            })
                        }
                        if(segment.canPlay) {
                            card.addView(label("▶  Play Ayah",12f,p.gold,true).apply {
                                setPadding(0,dp(8),0,dp(2))
                                setOnClickListener { playAyah(segment.globalAyah,surahNumber,segment.ayahInSurah) }
                            })
                        } else {
                            card.addView(label("Individual playback unavailable · this displayed boundary does not match one complete source recording.",11f,p.muted).apply {
                                setPadding(0,dp(8),0,dp(2))
                            })
                        }
                        body.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
                    }
                    body.addView(label("Verified: $displayCount displayed Ayahs · " + words.size + " Arabic word tokens · complete Surah coverage.",10f,p.muted).apply {
                        gravity=Gravity.CENTER; setPadding(0,dp(12),0,dp(8))
                    })
                    // Re-apply only after all tagged cards exist. This covers both continuous
                    // playback and a single-Ayah tap that raced the boundary-data request.
                    pendingMedinanSourceAyahNumber?.let { highlightPlayingAyah(it) }
                }
            } catch(e:Exception) {
                runOnUiThread {
                    if(token==requestToken && activeScreen=="medinan") {
                        loading.text="This experimental sequence could not be verified, so it has not been displayed. " + (e.message ?: "Please try again later.")
                    }
                }
            } finally { connection?.disconnect() }
        }
    }

    private fun refreshContinueCard() {
        if(!::continueTitle.isInitialized || !::continueSubtitle.isInitialized) return
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val surahNumber=prefs.getInt("last_surah",0)
        val ayahNumber=prefs.getInt("last_ayah",1)
        val pageNumber=prefs.getInt("last_page",1)
        val mode=prefs.getString("last_mode","modern") ?: "modern"
        val surahName=(0 until surahs.length()).mapNotNull { surahs.optJSONObject(it) }
            .firstOrNull { it.optInt("number")==surahNumber }?.optString("englishName")
        continueTitle.text=if(surahNumber>0) "Continue reading" else "Start your reading journey"
        continueSubtitle.text=if(surahNumber>0) {
            val name=surahName?.takeIf { it.isNotBlank() } ?: "Surah $surahNumber"
            "$name · Ayah $ayahNumber" + if(mode=="mushaf") " · Page $pageNumber" else ""
        } else "Choose a Surah to begin"
    }
    private fun loadSurahs() {
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val cached=prefs.getString("surah_index",null)
        if(!cached.isNullOrBlank()) try {
            surahs=JSONArray(cached); renderSurahs(); refreshContinueCard()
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
                runOnUiThread { surahs=data; status.text="114 Surahs · Updated"; renderSurahs(); refreshContinueCard() }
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
                setOnClickListener { openSurah(number) }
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


    private fun themedDialog(title:String,message:String,positive:String,negative:String,content:View?=null,onPositive:()->Unit):AlertDialog {
        val p=palette()
        val box=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(22),dp(20),dp(22),dp(18))
            background=GradientDrawable().apply {
                setColor(p.deep); cornerRadius=dp(22).toFloat()
                setStroke(dp(1),p.gold)
            }
        }
        box.addView(label(title,20f,p.gold,true,Typeface.SERIF).apply { gravity=Gravity.CENTER; setPadding(0,0,0,dp(10)) })
        box.addView(label(message,14f,Color.rgb(230,235,229)).apply { gravity=Gravity.CENTER; setPadding(0,0,0,dp(14)) })
        if(content!=null) {
            val holder=FrameLayout(this).apply {
                setPadding(dp(12),dp(4),dp(12),dp(4))
                background=panel(Color.rgb(25,59,50),Color.rgb(84,114,103),13)
                addView(content,FrameLayout.LayoutParams(-1,-2))
            }
            box.addView(holder,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(16) })
        }
        val buttons=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER; }
        fun action(text:String,fill:Int,textColor:Int,callback:()->Unit) {
            buttons.addView(label(text,13f,textColor,true).apply {
                gravity=Gravity.CENTER; setPadding(dp(8),dp(13),dp(8),dp(13))
                background=panel(fill,if(fill==p.deep) p.gold else fill,12)
                setOnClickListener { callback() }
            },LinearLayout.LayoutParams(0,-2,1f).apply { marginStart=dp(4); marginEnd=dp(4) })
        }
        val dialog=AlertDialog.Builder(this).create()
        action(negative,Color.rgb(25,59,50),Color.WHITE) { dialog.dismiss() }
        action(positive,p.gold,p.deep) { dialog.dismiss(); onPositive() }
        box.addView(buttons)
        dialog.setView(box)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout((resources.displayMetrics.widthPixels*0.88f).toInt(),-2)
        return dialog
    }

    private fun getBookmarks():JSONArray {
        val raw=getSharedPreferences("yourislam_quran",MODE_PRIVATE).getString("bookmarks","[]") ?: "[]"
        return try { JSONArray(raw) } catch (_:Exception) { JSONArray() }
    }

    private fun saveBookmarks(list:JSONArray) {
        getSharedPreferences("yourislam_quran",MODE_PRIVATE).edit().putString("bookmarks",list.toString()).apply()
    }

    private fun isBookmarked(surah:Int,ayah:Int):Boolean {
        val list=getBookmarks()
        for(i in 0 until list.length()) {
            val item=list.optJSONObject(i) ?: continue
            if(item.optInt("surah")==surah && item.optInt("ayah")==ayah) return true
        }
        return false
    }

    private fun refreshAyahBookmarkAppearance(ayahNumber:Int) {
        if(activeScreen!="modern") return
        val p=palette()
        val card=findTagged(body,"ayah_card_$ayahNumber") as? LinearLayout ?: return
        val bookmarked=isBookmarked(selectedSurah,ayahNumber)
        card.background=if(bookmarked) {
            panel(if(themeKey=="midnight") Color.rgb(58,53,38) else Color.rgb(250,244,224),p.gold,15)
        } else panel(p.surface,p.line,15)
        val action=card.getChildAt(card.childCount-1) as? TextView ?: return
        action.text=if(bookmarked) "★ Bookmarked" else "☆ Bookmark"
    }

    private fun toggleBookmark(ayah:JSONObject,translation:String) {
        val number=ayah.optInt("numberInSurah")
        val old=getBookmarks()
        val revised=JSONArray()
        var found=false
        for(i in 0 until old.length()) {
            val item=old.optJSONObject(i) ?: continue
            if(item.optInt("surah")==selectedSurah && item.optInt("ayah")==number) found=true else revised.put(item)
        }
        if(found) {
            saveBookmarks(revised)
            refreshAyahBookmarkAppearance(number)
            Toast.makeText(this,"Bookmark removed",Toast.LENGTH_SHORT).show()
        } else {
            val note=EditText(this).apply {
                hint="Your note…"; minLines=1; maxLines=3; textSize=14f
                setTextColor(Color.WHITE); setHintTextColor(Color.rgb(174,195,184))
                setPadding(dp(8),dp(8),dp(8),dp(8)); background=null
            }
            themedDialog("Save Ayah $number","Add a personal note to this bookmark (optional).","Save bookmark","Cancel",note) {
                revised.put(JSONObject().apply {
                    put("surah",selectedSurah); put("ayah",number); put("arabic",ayah.optString("text"))
                    put("translation",translation); put("note",note.text.toString().trim())
                })
                saveBookmarks(revised)
                refreshAyahBookmarkAppearance(number)
                Toast.makeText(this,"Ayah bookmarked",Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun rememberRecentSurah(number:Int) {
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val old=try { JSONArray(prefs.getString("recent_surahs","[]") ?: "[]") } catch (_:Exception) { JSONArray() }
        val recent=JSONArray().apply {
            put(number)
            for(i in 0 until old.length()) { val item=old.optInt(i); if(item!=number && length()<7) put(item) }
        }
        prefs.edit().putString("recent_surahs",recent.toString()).apply()
    }

    private fun showMyQuran() {
        activeScreen="myquran"
        requestToken++
        root.removeAllViews()
        readerHeader("My Quran","Bookmarks · Recently read")
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(16),dp(16),dp(24)) }
        scroll.addView(body)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        addAudioMiniPlayer()
        val p=palette()
        body.addView(label("Recently read",21f,p.ink,true,Typeface.SERIF).apply { setPadding(0,0,0,dp(10)) })
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val recent=try { JSONArray(prefs.getString("recent_surahs","[]") ?: "[]") } catch (_:Exception) { JSONArray() }
        if(recent.length()==0) body.addView(label("Recently opened Surahs will appear here.",13f,p.muted))
        for(i in 0 until recent.length()) {
            val number=recent.optInt(i)
            val name=(0 until surahs.length()).mapNotNull { surahs.optJSONObject(it) }.firstOrNull { it.optInt("number")==number }?.optString("englishName") ?: "Surah $number"
            body.addView(label("$name   ›",15f,p.ink,true).apply {
                setPadding(dp(12),dp(13),dp(12),dp(13)); background=panel(p.surface,p.line,13)
                setOnClickListener { openSurah(number) }
            },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(7) })
        }
        body.addView(label("Bookmarked Ayahs",21f,p.ink,true,Typeface.SERIF).apply { setPadding(0,dp(20),0,dp(10)) })
        val saved=getBookmarks()
        if(saved.length()==0) body.addView(label("No bookmarks yet. Open a Surah and tap ☆ Bookmark on an Ayah.",13f,p.muted))
        for(i in saved.length()-1 downTo 0) {
            val item=saved.optJSONObject(i) ?: continue
            val surahNo=item.optInt("surah")
            val ayahNo=item.optInt("ayah")
            val name=(0 until surahs.length()).mapNotNull { surahs.optJSONObject(it) }.firstOrNull { it.optInt("number")==surahNo }?.optString("englishName") ?: "Surah $surahNo"
            val card=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(13),dp(12),dp(13),dp(12)); background=panel(p.surface,p.line,14) }
            card.addView(label("$name · Ayah $ayahNo",13f,p.gold,true))
            card.addView(label(item.optString("arabic"),22f,p.ink,false,Typeface.SERIF).apply { gravity=Gravity.END; textDirection=View.TEXT_DIRECTION_RTL; setPadding(0,dp(8),0,dp(8)) })
            if(item.optString("translation").isNotBlank()) card.addView(label(item.optString("translation"),13f,p.muted))
            if(item.optString("note").isNotBlank()) card.addView(label("Note: "+item.optString("note"),12f,p.gold).apply { setPadding(0,dp(7),0,0) })
            val actions=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.END }
            actions.addView(label("Remove",12f,p.gold,true).apply {
                setPadding(dp(10),dp(10),dp(4),dp(4))
                setOnClickListener {
                    themedDialog("Remove bookmark?","Are you sure you want to remove this bookmarked Ayah?","Yes, remove","No, keep it") {
                        val current=getBookmarks(); val remaining=JSONArray()
                        for(j in 0 until current.length()) {
                            val b=current.optJSONObject(j) ?: continue
                            if(!(b.optInt("surah")==surahNo && b.optInt("ayah")==ayahNo)) remaining.put(b)
                        }
                        saveBookmarks(remaining); showMyQuran()
                    }
                }
            })
            actions.addView(label("Open ›",12f,p.gold,true).apply {
                setPadding(dp(10),dp(10),dp(4),dp(4))
                setOnClickListener {
                    selectedSurah=surahNo
                    prefs.edit().putInt("last_surah",surahNo).putInt("last_ayah",ayahNo).putString("last_mode","modern").apply()
                    showModernReader(); loadSurahText(surahNo)
                }
            })
            card.addView(actions)
            body.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
        }
    }


    private fun normaliseReciterId(id:String):String = when(id) {
        "ar.abdulbasit" -> "ar.abdulbasitmurattal"
        "ar.sudais" -> "ar.abdurrahmaansudais"
        "ar.shuraim" -> "ar.saoodshuraym"
        else -> id
    }
    private fun reciterName(id:String)=when(id) {
        "ar.husary" -> "Mahmoud Khalil Al-Husary"
        "ar.minshawi" -> "Mohamed Siddiq Al-Minshawi"
        "ar.abdulbasitmurattal" -> "Abdul Basit Abdul Samad"
        "ar.abdurrahmaansudais" -> "Abdul Rahman Al-Sudais"
        "ar.saoodshuraym" -> "Saud Al-Shuraim"
        else -> "Mishary Rashid Alafasy"
    }
    private fun showReciterPicker() {
        val names=arrayOf("Mishary Rashid Alafasy","Mahmoud Khalil Al-Husary","Mohamed Siddiq Al-Minshawi","Abdul Basit Abdul Samad","Abdul Rahman Al-Sudais","Saud Al-Shuraim")
        val ids=arrayOf("ar.alafasy","ar.husary","ar.minshawi","ar.abdulbasitmurattal","ar.abdurrahmaansudais","ar.saoodshuraym")
        AlertDialog.Builder(this).setTitle("Choose Quran reciter")
            .setSingleChoiceItems(names,ids.indexOf(selectedReciter).coerceAtLeast(0)) { dialog,which ->
                selectedReciter=ids[which]; selectedReciterName=names[which]
                getSharedPreferences("yourislam_quran",MODE_PRIVATE).edit().putString("audio_reciter",selectedReciter).apply()
                audioStatus?.text="Reciter: $selectedReciterName"; dialog.dismiss(); replayCurrentAudioWithSelectedReciter()
            }.setNegativeButton("Cancel",null).show()
    }
    private fun addAudioMiniPlayer() {
        val p=palette()
        val panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(14),dp(8),dp(14),dp(8))
            background=GradientDrawable().apply { setColor(p.deep); cornerRadius=dp(18).toFloat(); setStroke(dp(1),p.gold) }
        }
        val controls=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
        }
        val words=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        words.addView(label("QURAN AUDIO",9f,p.gold,true))
        val activePlayer=audioPlayer
        val initialStatus=when {
            activePlayer!=null && runCatching { activePlayer.isPlaying }.getOrDefault(false) -> "Playing · ${currentAudioTitle ?: selectedReciterName}"
            activePlayer!=null && currentAudioSurah!=null -> "Paused · ${currentAudioTitle ?: selectedReciterName}"
            currentAudioSurah!=null && currentAudioIsSurah -> "Surah audio ready · $selectedReciterName"
            currentAudioSurah!=null -> "Ayah audio ready · $selectedReciterName"
            else -> "Choose an Ayah or play a whole Surah"
        }
        audioStatus=label(initialStatus,11f,Color.WHITE)
        words.addView(audioStatus)
        controls.addView(words)
        audioControl=label("▶",22f,p.gold,true).apply {
            gravity=Gravity.CENTER; setPadding(dp(14),dp(8),dp(8),dp(8))
            text=if(activePlayer!=null && runCatching { activePlayer.isPlaying }.getOrDefault(false)) "Ⅱ" else "▶"
            setOnClickListener {
                val player=audioPlayer
                if(player==null) {
                    if(readerMode=="medinan-experimental") playMedinanSurah() else playSurah(selectedSurah)
                } else {
                    try {
                        if(player.isPlaying) player.pause()
                        else {
                            if(player.currentPosition>=player.duration && player.duration>0) player.seekTo(0)
                            player.start()
                            audioStatus?.text="Playing · ${currentAudioTitle ?: selectedReciterName}"
                        }
                        text=if(player.isPlaying) "Ⅱ" else "▶"
                        if(!player.isPlaying) audioStatus?.text="Paused · ${currentAudioTitle ?: selectedReciterName}"
                    } catch (_:Exception) { playSurah(selectedSurah) }
                }
            }
        }
        controls.addView(audioControl)
        controls.addView(label("♬",18f,p.gold,true).apply {
            gravity=Gravity.CENTER; setPadding(dp(12),dp(8),dp(4),dp(8))
            contentDescription="Change reciter"; setOnClickListener { showReciterPicker() }
        })
        panel.addView(controls)
        val seekRow=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            visibility=View.GONE
            setPadding(0,dp(3),0,0)
        }
        audioSeekLabel=label("Ayah 1 / 110",10f,p.gold,true)
        seekRow.addView(audioSeekLabel)
        audioSeekBar=SeekBar(this).apply {
            max=109
            progress=0
            // Keep the full seek track in the app's gold palette, not the default green.
            progressTintList=android.content.res.ColorStateList.valueOf(p.gold)
            thumbTintList=android.content.res.ColorStateList.valueOf(p.gold)
            progressBackgroundTintList=android.content.res.ColorStateList.valueOf(p.gold)
            // Keep the thumb and track comfortably inset from the mini-player edges.
            setPadding(dp(12),0,dp(12),0)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar:SeekBar?,progress:Int,fromUser:Boolean) {
                    if(fromUser) {
                        val medinan=readerMode=="medinan-experimental" && medinanDisplayAyahBySourceAyah.isNotEmpty()
                        val count=if(medinan) medinanDisplayCount else currentArabicAyahs.length()
                        audioSeekLabel?.text=if(medinan) "Medinan Ayah ${progress+1} / ${count}" else "Ayah ${progress+1} / ${count}"
                    }
                }
                override fun onStartTrackingTouch(seekBar:SeekBar?) {}
                override fun onStopTrackingTouch(seekBar:SeekBar?) {
                    val target=seekBar?.progress ?: return
                    if(currentArabicAyahs.length()==0) return
                    val medinan=readerMode=="medinan-experimental" && medinanDisplayAyahBySourceAyah.isNotEmpty()
                    if(medinan) {
                        val displayNumber=target+1
                        val sourceNumber=(1..currentArabicAyahs.length()).firstOrNull { displayNumber in (medinanDisplayAyahBySourceAyah[it] ?: emptyList()) } ?: return
                        val sourceIndex=sourceNumber-1
                        if(continuousSurahPlayback) {
                            playSurahAyahAtIndex(sourceIndex)
                        } else {
                            val sourceAyah=currentArabicAyahs.optJSONObject(sourceIndex) ?: return
                            playAyah(sourceAyah.optInt("number"),selectedSurah,sourceAyah.optInt("numberInSurah",sourceNumber))
                        }
                        scrollToPlayingAyah()
                    } else if(continuousSurahPlayback) {
                        playSurahAyahAtIndex(target)
                        scrollToPlayingAyah()
                    }
                }
            })
        }
        seekRow.addView(audioSeekBar,LinearLayout.LayoutParams(-1,dp(34)))
        panel.addView(seekRow)
        audioPanel=panel
        panel.tag="quran_audio_panel"
        seekRow.tag="quran_audio_seek_row"
        root.addView(panel,LinearLayout.LayoutParams(-1,-2).apply { setMargins(dp(12),dp(6),dp(12),dp(8)) })
        syncAudioSeekBar()
    }

    private fun scrollToPlayingAyah() {
        // The Medinan crosswalk is keyed by the source Ayah's Surah-local number,
        // not the global AlQuran Cloud Ayah ID stored in currentAudioAyah.
        val sourceAyahNumber=currentArabicAyahs.optJSONObject(currentSurahAyahIndex)
            ?.optInt("numberInSurah") ?: return
        val displayNumbers=if(readerMode=="medinan-experimental") {
            // Do not guess a displayed verse number before the Medinan crosswalk
            // has loaded: source Kufan numbering is not the same as display numbering.
            medinanDisplayAyahBySourceAyah[sourceAyahNumber] ?: return
        } else {
            listOf(sourceAyahNumber)
        }
        val target=displayNumbers.firstNotNullOfOrNull { number -> findTagged(body,"ayah_card_$number") } ?: return
        readerScroll.post {
            // Convert the card's bounds into ScrollView coordinates before
            // scrolling. View.top is relative to its immediate parent and can
            // be misleading when the reader body is taller than the viewport.
            val bounds=android.graphics.Rect()
            target.getDrawingRect(bounds)
            readerScroll.offsetDescendantRectToMyCoords(target,bounds)
            val desiredY=(bounds.top-dp(18)).coerceAtLeast(0)
            readerScroll.smoothScrollTo(0,desiredY)
        }
    }

    private fun syncAudioSeekBar() {
        val bar=audioSeekBar ?: return
        // Show the Surah-position indicator for both continuous and individual Ayah
        // playback. In individual mode it marks the selected Ayah; it is not clip progress.
        val available=currentAudioSurah!=null && currentArabicAyahs.length()>0
        val row=findTagged(audioPanel ?: return,"quran_audio_seek_row") ?: return
        row.visibility=if(available) View.VISIBLE else View.GONE
        if(!available) return
        val medinanMapReady=readerMode=="medinan-experimental" && medinanDisplayAyahBySourceAyah.isNotEmpty()
        if(medinanMapReady) {
            val sourceAyahNumber=currentSurahAyahIndex+1
            val displayAyahNumber=medinanDisplayAyahBySourceAyah[sourceAyahNumber]?.firstOrNull()
            if(displayAyahNumber!=null) {
                bar.max=(medinanDisplayCount-1).coerceAtLeast(0)
                bar.progress=(displayAyahNumber-1).coerceIn(0,bar.max)
                audioSeekLabel?.text="Medinan Ayah ${displayAyahNumber} / ${medinanDisplayCount}"
            } else {
                bar.max=(currentArabicAyahs.length()-1).coerceAtLeast(0)
                bar.progress=currentSurahAyahIndex.coerceIn(0,bar.max)
                audioSeekLabel?.text="Source Ayah ${currentSurahAyahIndex+1} / ${currentArabicAyahs.length()}"
            }
        } else {
            val last=(currentArabicAyahs.length()-1).coerceAtLeast(0)
            bar.max=last
            bar.progress=currentSurahAyahIndex.coerceIn(0,last)
            audioSeekLabel?.text="Ayah ${currentSurahAyahIndex+1} / ${currentArabicAyahs.length()}"
        }
        // In Medinan mode the slider also selects individual Ayahs; in other
        // reader modes retain the existing continuous-playback-only behaviour.
        bar.isEnabled=continuousSurahPlayback || medinanMapReady
    }
    private var currentAudioAyah:Int? = null
    private var currentAudioSurah:Int? = null
    // Preserve the Surah-local number as well as the global API Ayah ID.
    // The experimental Medinan reader intentionally has no currentArabicAyahs
    // array, so deriving this number from that array incorrectly falls back to 1.
    private var currentAudioAyahInSurah:Int? = null
    private var currentAudioIsSurah:Boolean = false
    private var surahAudioRequestToken=0
    private var continuousSurahPlayback=false
    private var currentSurahAyahIndex=0
    // Keep the Medinan source position separately from the shared seek-bar/player
    // state. Reciter changes rebuild that state, so this is the stable resume point.
    private var lastMedinanPlaybackIndex=0
    private var highlightedPlayingAyah=0
    private fun replayCurrentAudioWithSelectedReciter() {
        val surah=currentAudioSurah ?: return
        if(currentAudioIsSurah) {
            val resumeIndex=if(readerMode=="medinan-experimental") {
                lastMedinanPlaybackIndex.coerceIn(0,(if(surah==11) 122 else 109))
            } else currentSurahAyahIndex
            if(readerMode=="medinan-experimental") playMedinanSurah(surah,resumeIndex) else playSurah(surah,resumeIndex)
        } else {
            val global=currentAudioAyah ?: return
            val ayahNo=currentAudioAyahInSurah ?: (0 until currentArabicAyahs.length())
                .mapNotNull { currentArabicAyahs.optJSONObject(it) }
                .firstOrNull { it.optInt("number")==global }
                ?.optInt("numberInSurah") ?: 1
            playAyah(global,surah,ayahNo)
        }
    }

    // The API supplies the canonical audio URL and any alternative CDN bitrates
    // for each Ayah. Keep the URLs keyed by the global Ayah number.
    private fun loadReciterAudio(surah:Int,onLoaded:(Boolean)->Unit) {
        val reciter=selectedReciter
        if(reciterAudioEdition==reciter && reciterAudioSurah==surah && reciterAudioUrls.isNotEmpty()) {
            onLoaded(true)
            return
        }
        val token=++audioRequestToken
        worker.execute {
            var connection:HttpURLConnection?=null
            try {
                val endpoint="https://api.alquran.cloud/v1/surah/$surah/$reciter"
                connection=(URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod="GET"; connectTimeout=20000; readTimeout=25000
                    setRequestProperty("Accept","application/json")
                }
                if(connection.responseCode !in 200..299) throw IllegalStateException("HTTP "+connection.responseCode)
                val response=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if(response.optInt("code")!=200) throw IllegalStateException("Audio edition unavailable")
                val ayahs=response.getJSONObject("data").getJSONArray("ayahs")
                val urls=mutableMapOf<Int,List<String>>()
                for(i in 0 until ayahs.length()) {
                    val ayah=ayahs.optJSONObject(i) ?: continue
                    val candidates=mutableListOf<String>()
                    val primary=ayah.optString("audio")
                    if(primary.startsWith("https://")) candidates.add(primary)
                    val secondary=ayah.optJSONArray("audioSecondary")
                    if(secondary!=null) for(j in 0 until secondary.length()) {
                        val alternative=secondary.optString(j)
                        if(alternative.startsWith("https://") && alternative !in candidates) candidates.add(alternative)
                    }
                    val global=ayah.optInt("number")
                    if(global>0 && candidates.isNotEmpty()) urls[global]=candidates
                }
                if(urls.isEmpty()) throw IllegalStateException("No Ayah audio URLs returned")
                runOnUiThread {
                    if(token==audioRequestToken && selectedReciter==reciter && selectedSurah==surah) {
                        reciterAudioUrls=urls
                        reciterAudioEdition=reciter
                        reciterAudioSurah=surah
                        onLoaded(true)
                    } else onLoaded(false)
                }
            } catch(e:Exception) {
                runOnUiThread {
                    if(token==audioRequestToken && selectedReciter==reciter && selectedSurah==surah) {
                        audioStatus?.text="Couldn't load audio for $selectedReciterName. Please try again."
                        audioControl?.text="▶"
                    }
                    onLoaded(false)
                }
            } finally { connection?.disconnect() }
        }
    }

    private fun playAyah(globalAyah:Int,surah:Int,ayahInSurah:Int) {
        if(globalAyah !in 1..6236) return
        continuousSurahPlayback=false
        currentAudioAyah=globalAyah; currentAudioSurah=surah; currentAudioAyahInSurah=ayahInSurah; currentAudioIsSurah=false
        // Keep the Surah-position indicator aligned with an individually selected Ayah.
        // The slider is a Surah Ayah navigator, not the elapsed time of the audio clip.
        currentSurahAyahIndex=(ayahInSurah-1).coerceAtLeast(0)
        syncAudioSeekBar()
        highlightPlayingAyah(ayahInSurah)
        loadReciterAudio(surah) { ready ->
            if(!ready || currentAudioAyah!=globalAyah || currentAudioSurah!=surah || currentAudioIsSurah) return@loadReciterAudio
            val urls=reciterAudioUrls[globalAyah]
            if(urls.isNullOrEmpty()) {
                audioStatus?.text="This Ayah has no audio recording for $selectedReciterName."
                audioControl?.text="▶"
            } else playQuranAudio(urls,"$selectedReciterName · Surah $surah, Ayah $ayahInSurah")
        }
    }

    private fun playSurah(surah:Int,startIndex:Int=0) {
        if(surah !in 1..114) return
        selectedSurah=surah
        currentAudioSurah=surah; currentAudioAyah=null; currentAudioIsSurah=true
        continuousSurahPlayback=true
        currentSurahAyahIndex=startIndex.coerceAtLeast(0)
        if(currentArabicAyahs.length()==0) {
            audioStatus?.text="Loading Surah text and reciter audio…"
            loadSurahText(surah)
        }
        loadReciterAudio(surah) { ready ->
            if(ready && continuousSurahPlayback && currentAudioSurah==surah && currentArabicAyahs.length()>0) {
                syncAudioSeekBar()
                playSurahAyahAtIndex(currentSurahAyahIndex)
            }
        }
    }

    private fun playSurahAyahAtIndex(index:Int) {
        if(!continuousSurahPlayback) return
        if(index>=currentArabicAyahs.length()) {
            continuousSurahPlayback=false
            audioStatus?.text="Surah recitation completed"
            audioControl?.text="▶"
            return
        }
        currentSurahAyahIndex=index
        if(readerMode=="medinan-experimental") lastMedinanPlaybackIndex=index.coerceIn(0,(currentArabicAyahs.length()-1).coerceAtLeast(0))
        syncAudioSeekBar()
        val ayah=currentArabicAyahs.optJSONObject(index) ?: return
        val ayahNumber=ayah.optInt("numberInSurah",index+1)
        val globalNumber=ayah.optInt("number")
        highlightPlayingAyah(ayahNumber)
        currentAudioSurah=selectedSurah
        currentAudioAyah=globalNumber
        currentAudioAyahInSurah=ayahNumber
        currentAudioIsSurah=true
        val urls=reciterAudioUrls[globalNumber]
        if(urls.isNullOrEmpty()) {
            continuousSurahPlayback=false
            audioStatus?.text="Audio unavailable for Ayah $ayahNumber with $selectedReciterName."
            audioControl?.text="▶"
            return
        }
        playQuranAudio(urls,"$selectedReciterName · Surah $selectedSurah · Ayah $ayahNumber")
    }

    private fun playNextSurahAyah() {
        if(continuousSurahPlayback) playSurahAyahAtIndex(currentSurahAyahIndex+1)
    }

    private fun playQuranAudio(urls:List<String>,title:String) {
        currentAudioTitle=title
        audioSessionActive=true
        val token=++audioPlaybackToken
        playQuranAudioCandidate(urls,title,0,token)
    }

    private fun restoreActivePlaybackHighlight() {
        if(currentAudioIsSurah && continuousSurahPlayback) {
            val ayah=currentArabicAyahs.optJSONObject(currentSurahAyahIndex) ?: return
            highlightPlayingAyah(ayah.optInt("numberInSurah",currentSurahAyahIndex+1))
            return
        }
        val global=currentAudioAyah ?: return
        val ayah=(0 until currentArabicAyahs.length())
            .mapNotNull { currentArabicAyahs.optJSONObject(it) }
            .firstOrNull { it.optInt("number")==global } ?: return
        highlightPlayingAyah(ayah.optInt("numberInSurah"))
    }

    private fun playQuranAudioCandidate(urls:List<String>,title:String,index:Int,token:Int) {
        if(token!=audioPlaybackToken) return
        if(index>=urls.size) {
            audioSessionActive=false
            if(activeScreen=="index") audioPanel?.let { root.removeView(it); audioPanel=null }
            audioStatus?.text="Could not play this recording. No working audio source was returned."
            audioControl?.text="▶"
            if(continuousSurahPlayback) continuousSurahPlayback=false
            return
        }
        val url=urls[index]
        try {
            try { audioPlayer?.release() } catch (_:Exception) {}
            audioPlayer=MediaPlayer().apply {
                setOnPreparedListener { player ->
                    if(token==audioPlaybackToken) {
                        // Reapply after the replacement stream is prepared: reciter changes
                        // can rebuild playback state while the reader cards remain mounted.
                        restoreActivePlaybackHighlight()
                        audioStatus?.text="Playing · $title"; audioControl?.text="Ⅱ"; player.start()
                    }
                }
                setOnCompletionListener {
                    if(token==audioPlaybackToken) {
                        if(continuousSurahPlayback) playNextSurahAyah()
                        else {
                            audioSessionActive=false
                            audioStatus?.text="Finished · ${currentAudioTitle ?: "Quran audio"}"
                            audioControl?.text="▶"
                            if(activeScreen=="index") audioPanel?.let { root.removeView(it); audioPanel=null }
                        }
                    }
                }
                setOnErrorListener { _,what,extra ->
                    android.util.Log.w("QuranAudio","Playback error what=$what extra=$extra url=$url")
                    if(token==audioPlaybackToken && index+1<urls.size) {
                        audioStatus?.text="Trying an alternative audio stream…"
                        playQuranAudioCandidate(urls,title,index+1,token)
                    } else if(token==audioPlaybackToken) {
                        audioSessionActive=false
                        if(activeScreen=="index") audioPanel?.let { root.removeView(it); audioPanel=null }
                        audioStatus?.text="Could not play this recording (audio error $what/$extra)."
                        audioControl?.text="▶"
                        if(continuousSurahPlayback) continuousSurahPlayback=false
                    }
                    true
                }
                audioStatus?.text=if(index==0) "Loading · $title" else "Trying alternative · $title"
                setDataSource(url)
                prepareAsync()
            }
        } catch(e:Exception) {
            android.util.Log.w("QuranAudio","Unable to prepare audio url=$url",e)
            if(index+1<urls.size) playQuranAudioCandidate(urls,title,index+1,token)
            else {
                audioSessionActive=false
                if(activeScreen=="index") audioPanel?.let { root.removeView(it); audioPanel=null }
                audioStatus?.text="Unable to start audio playback."
                audioControl?.text="▶"
                if(continuousSurahPlayback) continuousSurahPlayback=false
            }
        }
    }

    private fun releaseAudio() {
        audioSessionActive=false
        audioPlaybackToken++
        try { audioPlayer?.release() } catch (_:Exception) {}
        audioPlayer=null
    }
    private fun showIndex() {
        activeScreen="index"
        requestToken++
        buildPage()
        if(surahs.length()>0) renderSurahs()
    }

    private fun openSurah(number:Int) {
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val savedAyah=if(prefs.getInt("last_surah",0)==number) prefs.getInt("last_ayah",1) else 1
        selectedSurah=number
        currentArabicAyahs=JSONArray()
        currentTranslations=emptyMap()
        // Stop audio from the previous Surah so the player cannot resume a stale Ayah.
        releaseAudio()
        currentAudioAyah=null
        currentAudioSurah=null
        currentAudioIsSurah=false
        continuousSurahPlayback=false
        audioStatus?.text="Ready · $selectedReciterName"
        audioControl?.text="▶"
        prefs.edit().putInt("last_surah",number).putInt("last_ayah",savedAyah).putString("last_mode","modern").apply()
        readerMode="modern"
        rememberRecentSurah(number)
        translationVisible=true
        showModernReader()
        loadSurahText(number)
    }

    private fun readerHeader(title:String,subtitle:String) {
        val p=palette()
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(dp(14),dp(9),dp(14),dp(9)); setBackgroundColor(p.deep) }
        header.addView(label("‹",34f,Color.WHITE,true).apply { gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(dp(42),dp(46)); setOnClickListener { showIndex() } })
        val titleBox=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; layoutParams=LinearLayout.LayoutParams(0,-2,1f) }
        titleBox.addView(label(title,19f,Color.WHITE,true,Typeface.SERIF).apply { gravity=Gravity.CENTER })
        titleBox.addView(label(subtitle,12f,p.gold,true).apply { gravity=Gravity.CENTER })
        header.addView(titleBox)
        header.addView(label(" ",18f,p.gold).apply { layoutParams=LinearLayout.LayoutParams(dp(42),dp(46)) })
        root.addView(header)
    }

    private fun readerBase(title:String,subtitle:String) {
        activeScreen=if(readerMode=="modern") "modern" else "mushaf"
        requestToken++
        root.removeAllViews()
        readerHeader(title,subtitle)
        readerScroll=ScrollView(this).apply { clipToPadding=false; isFillViewport=true }
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(14),dp(16),dp(24)) }
        readerScroll.addView(body)
        root.addView(readerScroll,LinearLayout.LayoutParams(-1,0,1f))
        addAudioMiniPlayer()
        ViewCompat.setOnApplyWindowInsetsListener(root) { v,insets ->
            val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0,bars.top,0,bars.bottom)
            insets
        }
        setContentView(root)
        ViewCompat.requestApplyInsets(root)
    }

    private fun addReaderModeButtons() {
        val p=palette()
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        fun option(caption:String,mode:String) {
            val selected=readerMode==mode
            row.addView(label(caption,12f,if(selected) Color.WHITE else p.ink,true).apply {
                gravity=Gravity.CENTER; setPadding(dp(10),dp(10),dp(10),dp(10))
                background=panel(if(selected)p.deep else p.surface,if(selected)p.gold else p.line,13)
                setOnClickListener {
                    if(readerMode!=mode) {
                        readerMode=mode
                        if(mode=="modern") { showModernReader(); loadSurahText(selectedSurah) }
                        else { currentPage=1; showMushafReader(); loadMushafPage(currentPage) }
                    }
                }
            },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(5) })
        }
        option("Modern reader","modern")
        option("Mushaf pages","mushaf")
        body.addView(row,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })
    }

    private fun addTranslationToggle(onChange:()->Unit) {
        val p=palette()
        body.addView(label(if(translationVisible) "English translation  ·  ON" else "English translation  ·  OFF",12f,p.ink,true).apply {
            gravity=Gravity.CENTER; setPadding(dp(12),dp(10),dp(12),dp(10))
            background=panel(p.surface,p.line,13); setOnClickListener { translationVisible=!translationVisible; onChange() }
        },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })
    }

    private fun showModernReader() {
        val meta=(0 until surahs.length()).mapNotNull { surahs.optJSONObject(it) }.firstOrNull { it.optInt("number")==selectedSurah }
        readerMode="modern"
        readerBase(meta?.optString("englishName") ?: "Surah $selectedSurah",meta?.optString("name") ?: "")
        val p=palette()
        val ayahContent=body
        val pinnedControls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(16),dp(8),dp(16),dp(8))
            setBackgroundColor(p.deep)
        }
        body=pinnedControls
        addReaderModeButtons()
        pinnedControls.addView(label("▶  Play entire Surah",13f,p.gold,true).apply {
            gravity=Gravity.CENTER
            setPadding(dp(12),dp(11),dp(12),dp(11))
            background=panel(p.deep,p.gold,14)
            setOnClickListener { playSurah(selectedSurah) }
        },LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) })
        addTranslationToggle { showModernReader(); loadSurahText(selectedSurah) }
        body=ayahContent
        root.addView(pinnedControls,1,LinearLayout.LayoutParams(-1,-2))
        status=label("Loading Arabic text and Sahih International translation…",13f,p.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(24),0,dp(24)) }
        body.addView(status)
    }

    private fun cleanTranslation(value:String):String = value
        .replace(Regex("<[^>]*>"),"")
        .replace("&nbsp;"," ").replace("&amp;","&").replace("&quot;","\"")
        .replace("&#39;","'")
        .replace("\\n"," ").replace("\\r"," ")
        .replace("\n"," ").replace("\r"," ")
        .replace(Regex("\\s+")," ").trim()

    private fun loadSurahText(number:Int) {
        val token=++requestToken
        worker.execute {
            var connection:HttpURLConnection?=null
            try {
                val url="https://api.alquran.cloud/v1/surah/$number/editions/quran-uthmani,en.sahih"
                connection=(URL(url).openConnection() as HttpURLConnection).apply { connectTimeout=20000; readTimeout=25000; setRequestProperty("Accept","application/json") }
                if(connection.responseCode !in 200..299) throw IllegalStateException("HTTP "+connection.responseCode)
                val json=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if(json.optInt("code")!=200) throw IllegalStateException("API response unsuccessful")
                val editions=json.getJSONArray("data")
                val arabic=editions.getJSONObject(0).getJSONArray("ayahs")
                val english=editions.getJSONObject(1).getJSONArray("ayahs")
                val translations=mutableMapOf<Int,String>()
                for(i in 0 until english.length()) {
                    val a=english.getJSONObject(i)
                    translations[a.optInt("number")]=cleanTranslation(a.optString("text"))
                }
                runOnUiThread { if(token==requestToken && activeScreen=="modern") { currentArabicAyahs=arabic; currentTranslations=translations; renderModernAyahs(arabic,translations); if(continuousSurahPlayback && currentAudioSurah==number && reciterAudioEdition==selectedReciter && reciterAudioSurah==number) playSurahAyahAtIndex(0) } }
            } catch (_:Exception) {
                runOnUiThread { if(token==requestToken && activeScreen=="modern") status.text="Couldn't load this Surah. Check your connection and try again." }
            } finally { connection?.disconnect() }
        }
    }

    private fun ayahCardBackground(ayahNumber:Int,p:Palette):android.graphics.drawable.Drawable {
        return when {
            (if(readerMode=="medinan-experimental") ayahNumber in highlightedMedinanPlayingAyahs else highlightedPlayingAyah==ayahNumber) -> panel(if(themeKey=="midnight") Color.rgb(76,65,35) else Color.rgb(255,242,196),p.gold,15)
            isBookmarked(selectedSurah,ayahNumber) -> panel(if(themeKey=="midnight") Color.rgb(58,53,38) else Color.rgb(250,244,224),p.gold,15)
            else -> panel(p.surface,p.line,15)
        }
    }

    private var medinanDisplayAyahBySourceAyah:Map<Int,List<Int>> = emptyMap()
    private var medinanDisplayCount=105
    private var highlightedMedinanPlayingAyahs:Set<Int> = emptySet()
    // Retain the source numbering request even when audio starts before the crosswalk loads.
    private var pendingMedinanSourceAyahNumber:Int? = null

    private fun highlightPlayingAyah(ayahNumber:Int) {
        if(readerMode=="medinan-experimental") {
            pendingMedinanSourceAyahNumber=ayahNumber
            // Wait for the validated source-to-display crosswalk; falling back to
            // source numbering can highlight an unrelated Medinan card.
            val displayNumbers=medinanDisplayAyahBySourceAyah[ayahNumber] ?: return
            val targetNumbers=displayNumbers.toSet()
            highlightedMedinanPlayingAyahs=targetNumbers
            // Refresh the complete card set after the UI has processed the current
            // playback event. This avoids stale card backgrounds when audio advances
            // while the crosswalk or the reader layout is still settling.
            body.post {
                if(activeScreen!="medinan" || readerMode!="medinan-experimental" ||
                    pendingMedinanSourceAyahNumber!=ayahNumber ||
                    highlightedMedinanPlayingAyahs!=targetNumbers) return@post
                for(number in 1..medinanDisplayCount) {
                    findTagged(body,"ayah_card_$number")?.background=ayahCardBackground(number,palette())
                }
                val target=targetNumbers.sorted().firstNotNullOfOrNull { number ->
                    findTagged(body,"ayah_card_$number")
                } ?: return@post
                val bounds=android.graphics.Rect()
                target.getDrawingRect(bounds)
                readerScroll.offsetDescendantRectToMyCoords(target,bounds)
                readerScroll.smoothScrollTo(0,(bounds.top-dp(18)).coerceAtLeast(0))
            }
            return
        }
        val previous=highlightedPlayingAyah
        highlightedPlayingAyah=ayahNumber
        if(previous>0) findTagged(body,"ayah_card_$previous")?.background=ayahCardBackground(previous,palette())
        val current=findTagged(body,"ayah_card_$ayahNumber")
        if(current!=null) {
            current.background=ayahCardBackground(ayahNumber,palette())
            readerScroll.post {
                val top=current.top
                val bottom=current.bottom
                val visibleTop=readerScroll.scrollY
                val visibleBottom=visibleTop+readerScroll.height
                if(top<visibleTop || bottom>visibleBottom) readerScroll.smoothScrollTo(0,(top-dp(18)).coerceAtLeast(0))
            }
        }
    }

    private fun renderModernAyahs(arabic:JSONArray,translations:Map<Int,String>) {
        if(activeScreen!="modern") return
        val p=palette()
        body.removeView(status)
        for(i in 0 until arabic.length()) {
            val ayah=arabic.optJSONObject(i) ?: continue
            val ayahNumber=ayah.optInt("numberInSurah")
            val card=LinearLayout(this).apply { tag="ayah_card_$ayahNumber"; orientation=LinearLayout.VERTICAL; setPadding(dp(14),dp(13),dp(14),dp(13)); background=ayahCardBackground(ayahNumber,p) }
            card.addView(label("AYAH  " + ayah.optInt("numberInSurah"),10f,p.gold,true))
            card.addView(label(ayah.optString("text"),25f,p.ink,false,Typeface.SERIF).apply {
                // Resolve both paragraph direction and gravity as RTL; textDirection alone
                // does not change END gravity when the view layout direction remains LTR.
                layoutDirection=View.LAYOUT_DIRECTION_RTL
                gravity=Gravity.RIGHT
                textDirection=View.TEXT_DIRECTION_RTL
                textAlignment=View.TEXT_ALIGNMENT_GRAVITY
                setLineSpacing(dp(8).toFloat(),1f); setPadding(0,dp(10),0,dp(8))
            })
            if(translationVisible) card.addView(label(translations[ayah.optInt("number")].orEmpty(),15f,p.muted).apply {
                setLineSpacing(dp(3).toFloat(),1f)
            })
            card.addView(label("▶  Play Ayah",12f,p.gold,true).apply { gravity=Gravity.START; setPadding(0,dp(10),0,dp(3)); setOnClickListener { playAyah(ayah.optInt("number"),selectedSurah,ayahNumber) } })
            card.addView(label(if(isBookmarked(selectedSurah,ayahNumber)) "★ Bookmarked" else "☆ Bookmark",12f,p.gold,true).apply { gravity=Gravity.END; setPadding(0,dp(10),dp(3),dp(2)); setOnClickListener { toggleBookmark(ayah,translations[ayah.optInt("number")].orEmpty()) } })
            body.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(9) })
        }
        body.addView(label("Quran text: AlQuran Cloud  ·  Translation: Sahih International",10f,p.muted).apply { gravity=Gravity.CENTER; setPadding(0,dp(14),0,dp(8)) })
        val prefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        val resumeAyah=prefs.getInt("last_ayah",1).coerceAtLeast(1)
        readerScroll.setOnScrollChangeListener { _,_,scrollY,_,_ ->
            var visibleAyah=1
            for(i in 0 until body.childCount) {
                val child=body.getChildAt(i)
                val number=(child.tag as? String)?.removePrefix("ayah_card_")?.toIntOrNull() ?: continue
                if(child.bottom>scrollY) { visibleAyah=number; break }
            }
            prefs.edit().putInt("last_surah",selectedSurah).putInt("last_ayah",visibleAyah).putString("last_mode","modern").apply()
        }
        readerScroll.post {
            val target=findTagged(body,"ayah_card_$resumeAyah")
            if(target!=null) readerScroll.scrollTo(0,target.top)
        }
    }

    private fun showMushafReader() {
        readerMode="mushaf"
        val mushafPrefs=getSharedPreferences("yourislam_quran",MODE_PRIVATE)
        mushafPrefs.edit().putString("last_mode","mushaf").putInt("last_page",currentPage).apply()
        readerBase("Mushaf reader","Madinah Mushaf · 604 pages")
        val p=palette()
        val pinnedControls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(12),dp(7),dp(12),dp(7))
            setBackgroundColor(p.deep)
        }
        body=pinnedControls
        addReaderModeButtons()
        val nav=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        fun pageButton(caption:String,delta:Int) {
            nav.addView(label(caption,12f,Color.WHITE,true).apply {
                gravity=Gravity.CENTER; setPadding(dp(10),dp(9),dp(10),dp(9)); background=panel(p.deep,p.gold,11)
                setOnClickListener {
                    val next=(currentPage+delta).coerceIn(1,604)
                    if(next!=currentPage) { currentPage=next; showMushafReader(); loadMushafPage(next) }
                }
            },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(5) })
        }
        pageButton("‹ Previous",-1)
        nav.addView(label("Page $currentPage / 604",11f,p.gold,true).apply {
            tag="mushaf_nav_page"; gravity=Gravity.CENTER; setPadding(dp(5),dp(8),dp(5),dp(8))
        },LinearLayout.LayoutParams(0,-2,1.2f))
        pageButton("Next ›",1)
        pinnedControls.addView(nav,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(5) })
        val jumpRow=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        fun jumpButton(caption:String,callback:()->Unit) {
            jumpRow.addView(label(caption,11f,p.gold,true).apply {
                gravity=Gravity.CENTER; setPadding(dp(9),dp(7),dp(9),dp(7))
                background=panel(p.deep,p.gold,10)
                setOnClickListener { callback() }
            },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(5) })
        }
        jumpButton("Page…") { showPageJumpDialog() }
        jumpButton("Juz…") { showJuzJumpDialog() }
        jumpButton(if(translationVisible) "Translation: On" else "Translation: Off") {
            translationVisible=!translationVisible
            showMushafReader()
            loadMushafPage(currentPage)
        }
        pinnedControls.addView(jumpRow,LinearLayout.LayoutParams(-1,-2))

        // Keep the two reading panes fixed in place, with independent internal scrolling.
        root.removeView(readerScroll)
        root.addView(pinnedControls,1,LinearLayout.LayoutParams(-1,-2))
        val split=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(12),dp(8),dp(12),dp(10))
        }
        val paper=if(themeKey=="midnight") Color.rgb(35,43,37) else Color.rgb(255,252,242)
        val ink=if(themeKey=="midnight") Color.rgb(246,239,216) else Color.rgb(47,54,43)
        val page=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_HORIZONTAL
            setPadding(dp(15),dp(18),dp(15),dp(18))
            background=GradientDrawable().apply { setColor(paper); cornerRadius=dp(8).toFloat(); setStroke(dp(2),p.gold) }
        }
        page.addView(label("The Holy Quran",18f,p.deep,true,Typeface.SERIF).apply {
            tag="mushaf_surah_heading"
            gravity=Gravity.CENTER
            setTextColor(if(themeKey=="midnight")p.gold else p.deep)
            setPadding(0,0,0,dp(2))
        })
        page.addView(label("Loading page $currentPage…",24f,ink,false,Typeface.SERIF).apply {
            tag="mushaf_arabic"; gravity=Gravity.CENTER; textAlignment=TextView.TEXT_ALIGNMENT_CENTER
            textDirection=android.view.View.TEXT_DIRECTION_RTL
            setLineSpacing(dp(10).toFloat(),1.08f); setPadding(0,dp(15),0,dp(15))
        },LinearLayout.LayoutParams(-1,-2))
        page.addView(label("Page $currentPage of 604",12f,p.gold,true).apply {
            tag="mushaf_page_label"; gravity=Gravity.CENTER; setPadding(0,dp(10),0,dp(2))
        })
        val arabicScroll=ScrollView(this).apply {
            isFillViewport=true; clipToPadding=false
            addView(page)
        }
        split.addView(arabicScroll,LinearLayout.LayoutParams(-1,0,if(translationVisible) 1.15f else 1f))

        val translationScroll=ScrollView(this).apply { isFillViewport=true; clipToPadding=false }
        val translationContent=LinearLayout(this).apply {
            tag="mushaf_translation"; orientation=LinearLayout.VERTICAL
            setPadding(dp(5),dp(10),dp(5),dp(12))
        }
        translationContent.addView(label("ENGLISH TRANSLATION",10f,p.gold,true).apply {
            gravity=Gravity.CENTER; setPadding(0,0,0,dp(8))
        })
        translationScroll.addView(translationContent)
        if(translationVisible) {
            split.addView(label("Translation",11f,p.gold,true).apply {
                gravity=Gravity.CENTER_VERTICAL; setPadding(dp(5),dp(5),dp(5),dp(3))
            })
            split.addView(translationScroll,LinearLayout.LayoutParams(-1,0,0.85f))
        }
        root.addView(split,LinearLayout.LayoutParams(-1,0,1f))
        body=translationContent
    }

    private fun showPageJumpDialog() {
        val field=EditText(this).apply {
            inputType=android.text.InputType.TYPE_CLASS_NUMBER
            hint="Page 1–604"
            setText(currentPage.toString())
            setSelection(text.length)
            textSize=18f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(174,195,184))
            setPadding(dp(8),dp(10),dp(8),dp(10))
            background=null
        }
        themedDialog(
            "Go to Mushaf page",
            "Enter a page number between 1 and 604.",
            "Go",
            "Cancel",
            field
        ) {
            val page=field.text.toString().toIntOrNull()
            if(page==null || page !in 1..604) {
                Toast.makeText(this,"Please enter a page from 1 to 604.",Toast.LENGTH_SHORT).show()
            } else {
                currentPage=page
                showMushafReader()
                loadMushafPage(page)
            }
        }
    }

    private fun showJuzJumpDialog() {
        val field=EditText(this).apply {
            inputType=android.text.InputType.TYPE_CLASS_NUMBER
            hint="Juz 1–30"
            textSize=18f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(174,195,184))
            setPadding(dp(8),dp(10),dp(8),dp(10))
            background=null
        }
        themedDialog(
            "Go to Juz",
            "Enter a Juz number between 1 and 30.",
            "Go",
            "Cancel",
            field
        ) {
            val juz=field.text.toString().toIntOrNull()
            if(juz==null || juz !in 1..30) {
                Toast.makeText(this,"Please enter a Juz from 1 to 30.",Toast.LENGTH_SHORT).show()
            } else jumpToJuz(juz)
        }
    }

    private fun jumpToJuz(juz:Int) {
        Toast.makeText(this,"Finding the start of Juz $juz…",Toast.LENGTH_SHORT).show()
        worker.execute {
            try {
                val url="https://api.alquran.cloud/v1/juz/$juz/quran-uthmani"
                val connection=(URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout=20000; readTimeout=25000
                }
                val response=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                connection.disconnect()
                if(response.optInt("code")!=200) throw IllegalStateException("Juz lookup failed")
                val ayahs=response.getJSONObject("data").getJSONArray("ayahs")
                val first=ayahs.optJSONObject(0) ?: throw IllegalStateException("Juz is empty")
                val page=first.optInt("page",0)
                if(page !in 1..604) throw IllegalStateException("Page information unavailable")
                runOnUiThread {
                    currentPage=page
                    showMushafReader()
                    loadMushafPage(page)
                    Toast.makeText(this,"Juz $juz · Page $page",Toast.LENGTH_SHORT).show()
                }
            } catch (_:Exception) {
                runOnUiThread { Toast.makeText(this,"Couldn't find that Juz. Please check your connection.",Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun loadMushafPage(pageNumber:Int) {
        val token=++requestToken
        worker.execute {
            try {
                fun fetch(edition:String):JSONObject {
                    val c=URL("https://api.alquran.cloud/v1/page/$pageNumber/$edition").openConnection() as HttpURLConnection
                    c.connectTimeout=20000; c.readTimeout=25000
                    val response=c.inputStream.bufferedReader().use { it.readText() }; c.disconnect()
                    val json=JSONObject(response)
                    if(json.optInt("code")!=200) throw IllegalStateException("API error")
                    return json.getJSONObject("data")
                }
                val arabic=fetch("quran-uthmani")
                val english=if(translationVisible) fetch("en.sahih") else null
                val firstAyah=arabic.optJSONArray("ayahs")?.optJSONObject(0)
                val firstSurah=firstAyah?.optJSONObject("surah")?.optInt("number") ?: 1
                val firstVerse=firstAyah?.optInt("numberInSurah") ?: 1
                getSharedPreferences("yourislam_quran",MODE_PRIVATE).edit()
                    .putString("mushaf_page_$pageNumber",arabic.toString())
                    .putInt("last_page",pageNumber).putInt("last_surah",firstSurah)
                    .putInt("last_ayah",firstVerse).putString("last_mode","mushaf").apply()
                runOnUiThread { if(token==requestToken && activeScreen=="mushaf") renderMushafPage(arabic,english,pageNumber) }
            } catch (_:Exception) {
                runOnUiThread { if(token==requestToken && activeScreen=="mushaf") {
                    val view=findTagged(root,"mushaf_arabic") as? TextView
                    view?.text="Couldn't load this page. Please check your connection and retry."
                } }
            }
        }
    }

    private inner class AyahMarkerDrawable(private val bitmap:Bitmap, private val number:Int):Drawable() {
        private val imagePaint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val numberPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color=Color.rgb(25,59,50)
            textAlign=Paint.Align.CENTER
            typeface=Typeface.create("serif",Typeface.BOLD)
            textSize=dp(when(number.toString().length) {
                1 -> 14
                2 -> 12
                else -> 10
            }).toFloat()
        }

        override fun draw(canvas:Canvas) {
            val area=bounds
            canvas.drawBitmap(bitmap,null,RectF(area),imagePaint)
            val metrics=numberPaint.fontMetrics
            val baseline=area.exactCenterY()-(metrics.ascent+metrics.descent)/2f
            canvas.drawText(number.toString(),area.exactCenterX(),baseline,numberPaint)
        }
        override fun setAlpha(alpha:Int) { imagePaint.alpha=alpha; numberPaint.alpha=alpha }
        override fun setColorFilter(colorFilter:android.graphics.ColorFilter?) { imagePaint.colorFilter=colorFilter }
        override fun getOpacity():Int = PixelFormat.TRANSLUCENT
    }

    private fun renderMushafPage(arabicData:JSONObject,englishData:JSONObject?,pageNumber:Int) {
        val p=palette()
        val ayahs=arabicData.optJSONArray("ayahs") ?: JSONArray()
        val translated=mutableMapOf<Int,String>()
        val english=englishData?.optJSONArray("ayahs")
        if(english!=null) for(i in 0 until english.length()) {
            val a=english.optJSONObject(i) ?: continue
            translated[a.optInt("number")]=cleanTranslation(a.optString("text"))
        }
        val arabicText=SpannableStringBuilder()
        val markerBitmap=android.graphics.BitmapFactory.decodeResource(resources,R.drawable.ayah_pointer)
        val translations=mutableListOf<Pair<String,String>>()
        var firstSurahName:String?=null
        var lastSurahName:String?=null
        for(i in 0 until ayahs.length()) {
            val a=ayahs.optJSONObject(i) ?: continue
            val currentSurahName=a.optJSONObject("surah")?.optString("englishName")?.takeIf { it.isNotBlank() }
            if(firstSurahName==null && currentSurahName!=null) firstSurahName=currentSurahName
            if(currentSurahName!=null) lastSurahName=currentSurahName
            val verseNumber=a.optInt("numberInSurah")
            if(arabicText.isNotEmpty()) arabicText.append("   ")
            arabicText.append(a.optString("text"))
            arabicText.append(" ")
            if(markerBitmap!=null) {
                val marker=AyahMarkerDrawable(markerBitmap,verseNumber)
                val markerSize=dp(36)
                marker.setBounds(0,0,markerSize,markerSize)
                val start=arabicText.length
                arabicText.append("\uFFFC")
                arabicText.setSpan(ImageSpan(marker,ImageSpan.ALIGN_BASELINE),start,arabicText.length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                arabicText.append("۞$verseNumber۞")
            }
            if(translationVisible) translated[a.optInt("number")]?.let {
                translations.add(Pair("${a.optJSONObject("surah")?.optInt("number") ?: 0}:$verseNumber",it))
            }
        }
        (findTagged(root,"mushaf_arabic") as? TextView)?.text=arabicText
        val heading=when {
            firstSurahName==null -> "The Holy Quran"
            lastSurahName!=null && lastSurahName!=firstSurahName -> "$firstSurahName → $lastSurahName"
            else -> firstSurahName
        }
        (findTagged(root,"mushaf_surah_heading") as? TextView)?.text=heading
        (findTagged(root,"mushaf_page_label") as? TextView)?.text="$heading · Page $pageNumber of 604"
        (findTagged(root,"mushaf_nav_page") as? TextView)?.text="Page $pageNumber / 604"
        val translationContent=findTagged(root,"mushaf_translation") as? LinearLayout
        if(translationContent!=null) {
            translationContent.removeViews(1,(translationContent.childCount-1).coerceAtLeast(0))
            for((reference,translation) in translations) {
                val row=LinearLayout(this).apply {
                    orientation=LinearLayout.VERTICAL
                    setPadding(dp(9),dp(8),dp(9),dp(8))
                    background=panel(p.surface,p.line,10)
                }
                row.addView(label(reference,10f,p.gold,true))
                row.addView(label(translation,13f,p.muted).apply {
                    setLineSpacing(dp(3).toFloat(),1f); setPadding(0,dp(4),0,0)
                })
                translationContent.addView(row,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(7) })
            }
        }
    }

    private fun findTagged(view:View,tagValue:String):View? {
        if(view.tag==tagValue) return view
        if(view is android.view.ViewGroup) for(i in 0 until view.childCount) findTagged(view.getChildAt(i),tagValue)?.let { return it }
        return null
    }

    override fun onDestroy() {
        releaseAudio()
        worker.shutdownNow()
        super.onDestroy()
    }
}