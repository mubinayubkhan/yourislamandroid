package co.uk.yourislam.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class HomeActivity : AppCompatActivity(), LocationListener {
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var locationManager: LocationManager
    private lateinit var root: LinearLayout
    private lateinit var countdown: TextView
    private lateinit var nextPrayerName: TextView
    private lateinit var prayerTimeText: TextView
    private lateinit var locationText: TextView
    private lateinit var methodText: TextView
    private lateinit var statusText: TextView
    private lateinit var prayerGrid: LinearLayout
    private lateinit var screen: FrameLayout
    private lateinit var headerView: LinearLayout
    private lateinit var heroView: LinearLayout
    private lateinit var navView: LinearLayout
    private lateinit var brandTitle: TextView
    private lateinit var brandSubtitle: TextView
    private lateinit var settingsButton: TextView
    private lateinit var sectionTitle: TextView
    private lateinit var refreshButton: TextView
    private lateinit var calculatedHint: TextView
    private lateinit var disclaimerText: TextView
    private lateinit var appearanceButton: TextView
    private val navItems = mutableListOf<TextView>()
    private var latestLocation: Location? = null
    private var locationLabel = "Your location"
    private var prayerTimes = linkedMapOf<String, String>()
    private var nextPrayerAt: Long? = null
    private var nextPrayerLabel = "—"
    private var selectedMethod = "auto"
    private var asrSchool = 0
    private var themeKey = "midnight"
    private var countdownRunnable: Runnable? = null
    @Volatile private var isLoading = false

    private data class Palette(val background:Int,val surface:Int,val green:Int,val deep:Int,val gold:Int,val ink:Int,val muted:Int,val line:Int,val soft:Int)
    private val palettes = mapOf(
        "emerald" to Palette(Color.rgb(247,244,235),Color.WHITE,Color.rgb(18,61,50),Color.rgb(11,45,37),Color.rgb(197,161,91),Color.rgb(38,51,46),Color.rgb(104,117,111),Color.rgb(228,232,226),Color.rgb(232,240,235)),
        "midnight" to Palette(Color.rgb(16,26,24),Color.rgb(27,41,37),Color.rgb(24,60,53),Color.rgb(9,27,25),Color.rgb(214,182,111),Color.rgb(240,242,236),Color.rgb(176,189,181),Color.rgb(52,68,61),Color.rgb(41,69,62)),
        "classic" to Palette(Color.rgb(248,250,247),Color.WHITE,Color.rgb(53,107,80),Color.rgb(36,75,57),Color.rgb(167,125,54),Color.rgb(38,53,44),Color.rgb(104,119,109),Color.rgb(221,230,222),Color.rgb(228,238,229)),
        "desert" to Palette(Color.rgb(245,235,221),Color.rgb(255,249,240),Color.rgb(118,86,56),Color.rgb(78,57,40),Color.rgb(177,138,80),Color.rgb(60,48,37),Color.rgb(130,113,95),Color.rgb(230,216,197),Color.rgb(240,227,208))
    )

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasLocationPermission()) acquireLocation() else {
            showStatus("Location permission is off. Enter a town or city instead.")
            showLocationChoice()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val prefs = getSharedPreferences("yourislam_home", Context.MODE_PRIVATE)
        selectedMethod = prefs.getString("calculation_method", "auto") ?: "auto"
        asrSchool = prefs.getInt("asr_school", 0)
        themeKey = prefs.getString("appearance", "midnight") ?: "midnight"
        if (!palettes.containsKey(themeKey)) themeKey = "midnight"
        WindowCompat.setDecorFitsSystemWindows(window, false)
        applySystemBars()
        buildScreen()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { finish() }
        })
        if (!hasLocationPermission()) permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private fun palette() = palettes[themeKey] ?: palettes.getValue("midnight")

    private fun applySystemBars() {
        val p = palette()
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = p.deep
        val bars = WindowInsetsControllerCompat(window, window.decorView)
        bars.isAppearanceLightStatusBars = themeKey == "emerald" || themeKey == "classic" || themeKey == "desert"
        bars.isAppearanceLightNavigationBars = false
    }

    private fun buildScreen() {
        val p = palette()
        applySystemBars()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.background)
            setPadding(0, 0, 0, 0)
        }
        headerView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16),dp(8),dp(16),dp(8))
            background = rounded(p.deep,p.deep,0,0)
            // Header is a direct child of the unpadded root, so it is truly
            // edge-to-edge in every palette. The outer frame reserves status-bar space.
            layoutParams = LinearLayout.LayoutParams(-1,-2).apply {
                bottomMargin = dp(16)
            }
        }
        val brandIcon = ImageView(this).apply {
            setImageResource(R.mipmap.ic_yourislam)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "YourIslam app icon"
            layoutParams = LinearLayout.LayoutParams(dp(50),dp(50)).apply { marginEnd = dp(12) }
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(0,-2,1f) }
        brandTitle = text("Your Islam",21f,Color.WHITE,true)
        brandSubtitle = text("Connect to your Masjid",13f,Color.rgb(218,231,224),false).apply { setPadding(0,dp(1),0,0) }
        brand.addView(brandTitle)
        brand.addView(brandSubtitle)
        settingsButton = text("⚙",16f,p.gold,true).apply {
            gravity = Gravity.CENTER
            background = rounded(p.deep,p.gold,1,12)
            contentDescription = "Calculation method and Asr settings"
            setOnClickListener { showSettings() }
            layoutParams = LinearLayout.LayoutParams(dp(32),dp(32))
        }
        headerView.addView(brandIcon); headerView.addView(brand); root.addView(headerView)

        val pageContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18),0,dp(18),0)
        }
        root.addView(pageContent,LinearLayout.LayoutParams(-1,0,1f))
        val scroll = ScrollView(this).apply { clipToPadding = false }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0,0,0,dp(18)) }
        scroll.addView(content)
        heroView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(20),dp(22),dp(20),dp(22)); background = rounded(p.deep,p.gold,1,22)
        }
        heroView.addView(text("NEXT PRAYER",11f,p.gold,true).apply { letterSpacing = 0.16f })
        nextPrayerName = text("Finding prayer times…",29f,Color.WHITE,true,Typeface.SERIF).apply { gravity = Gravity.CENTER; setPadding(0,dp(8),0,0) }
        heroView.addView(nextPrayerName)
        prayerTimeText = text("Prayer time · —:—",17f,Color.WHITE,true).apply { gravity = Gravity.CENTER; setPadding(0,dp(5),0,dp(12)) }
        heroView.addView(prayerTimeText)
        heroView.addView(text("TIME REMAINING",10f,p.gold,true).apply { gravity = Gravity.CENTER; letterSpacing = 0.16f })
        countdown = text("--:--:--",34f,Color.WHITE,true).apply { gravity = Gravity.CENTER; letterSpacing = 0.04f; setPadding(0,dp(3),0,dp(4)) }
        heroView.addView(countdown)
        val heroFooter = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0,dp(2),0,0)
        }
        locationText = text("Finding your location…",12f,Color.rgb(231,224,205),false).apply { gravity = Gravity.CENTER }
        heroFooter.addView(locationText,LinearLayout.LayoutParams(0,-2,1f))
        heroFooter.addView(settingsButton)
        heroView.addView(heroFooter)
        content.addView(heroView,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(16) })

        val section = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        sectionTitle = text("Today's prayer times",19f,p.gold,true,Typeface.SERIF)
        section.addView(sectionTitle,LinearLayout.LayoutParams(0,-2,1f))
        refreshButton = text("Refresh",12f,p.green,true).apply {
            setPadding(dp(10),dp(7),dp(10),dp(7)); background = rounded(p.soft,p.line,1,14)
            setOnClickListener { latestLocation?.let { fetchPrayerTimes(it,true) } ?: showLocationChoice() }
        }
        section.addView(refreshButton)
        content.addView(section)
        calculatedHint = text("Calculated local times · Sunrise is shown for reference",11f,p.muted,false).apply { setPadding(0,dp(3),0,dp(10)) }
        content.addView(calculatedHint)
        prayerGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(prayerGrid)
        renderPrayerCards()
        methodText = text("",11f,p.muted,false).apply { setPadding(dp(2),dp(12),dp(2),dp(2)) }
        content.addView(methodText)
        disclaimerText = text("Prayer times are calculated and may differ from your local mosque's Jamaat timetable.",11f,p.muted,false).apply { setPadding(dp(2),dp(4),dp(2),dp(12)) }
        content.addView(disclaimerText)
        statusText = text("Getting things ready…",11f,p.muted,false).apply { setPadding(dp(2),dp(2),dp(2),dp(10)) }
        content.addView(statusText)
        updateMethodLabel()
        pageContent.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))

        navItems.clear()
        navView = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0,dp(10),0,dp(6)); background = rounded(p.deep,p.gold,1,18) }
        navView.addView(navItem("⌂","Home",true) {})
        navView.addView(navItem("⌖","Masjid Finder",false) { startActivity(Intent(this,NearbyMapActivity::class.java)) })
        navView.addView(navItem("◉","Qibla",false) { startActivity(Intent(this,QiblaActivity::class.java)) })
        navView.addView(navItem("⋯","More",false) { startActivity(Intent(this,MoreActivity::class.java)) })
        pageContent.addView(navView,LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(8) })

        // Match the floating Appearance control used on the Local Masjid page.
        // It sits above the bottom navigation so it remains accessible without
        // covering the Home / Masjid Finder / Local Masjid actions.
        screen = FrameLayout(this).apply { setBackgroundColor(p.background) }
        // Apply system-bar insets to the outer frame, not the content column.
        // This guarantees the complete header starts below the Android status bar
        // while the bottom navigation remains above the system navigation area.
        ViewCompat.setOnApplyWindowInsetsListener(screen) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top + dp(8), 0, bars.bottom)
            insets
        }
        screen.addView(root, FrameLayout.LayoutParams(-1,-1))
        appearanceButton = text("Appearance",11f,Color.WHITE,true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(13),dp(9),dp(13),dp(9))
            background = rounded(p.green,p.gold,1,20)
            elevation = dp(6).toFloat()
            contentDescription = "Change app appearance"
            setOnClickListener { showAppearancePicker() }
        }
        screen.addView(appearanceButton,FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(12)
            bottomMargin = dp(76)
        })
        setContentView(screen)
        applyThemeStyles()
    }

    private fun showAppearancePicker() {
        val labels = arrayOf("Royal Emerald","Midnight Emerald","Classic Light","Desert Sand")
        val keys = arrayOf("emerald","midnight","classic","desert")
        val checked = keys.indexOf(themeKey).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Choose appearance")
            .setSingleChoiceItems(labels,checked) { dialog, which ->
                themeKey = keys[which]
                getSharedPreferences("yourislam_home",Context.MODE_PRIVATE)
                    .edit().putString("appearance",themeKey).apply()
                applyThemeStyles()
                renderPrayerCards()
                if (prayerTimes.isNotEmpty()) updateCountdown()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel",null)
            .show()
    }

    private fun navItem(symbol:String,label:String,selected:Boolean,action:()->Unit):TextView {
        val p = palette()
        return TextView(this).apply {
            text = symbol + "\n" + label
            textSize = 12f; gravity = Gravity.CENTER; setLineSpacing(dp(3).toFloat(),1f)
            setTextColor(if(selected)p.gold else Color.WHITE)
            setTypeface(null,if(selected)Typeface.BOLD else Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(0,-2,1f)
            setPadding(dp(5),dp(3),dp(5),dp(3))
            setOnClickListener { action() }
            navItems.add(this)
        }
    }

    private fun applyThemeStyles() {
        val p = palette()
        applySystemBars()
        screen.setBackgroundColor(p.background)
        root.setBackgroundColor(p.background)
        headerView.background = rounded(p.deep,p.deep,0,0)
        heroView.background = rounded(p.deep,p.gold,1,22)
        navView.background = rounded(p.deep,p.gold,1,18)
        brandTitle.setTextColor(Color.WHITE)
        brandSubtitle.setTextColor(Color.rgb(218,231,224))
        settingsButton.setTextColor(p.gold)
        settingsButton.background = rounded(p.deep,p.gold,1,12)
        sectionTitle.setTextColor(p.gold)
        refreshButton.setTextColor(p.green)
        refreshButton.background = rounded(p.soft,p.line,1,14)
        calculatedHint.setTextColor(p.muted)
        disclaimerText.setTextColor(p.muted)
        methodText.setTextColor(p.muted)
        statusText.setTextColor(p.muted)
        appearanceButton.setTextColor(Color.WHITE)
        appearanceButton.background = rounded(p.green,p.gold,1,20)
        navItems.forEachIndexed { index, item ->
            item.setTextColor(if(index==0) p.gold else Color.WHITE)
        }
        nextPrayerName.setTextColor(Color.WHITE)
        prayerTimeText.setTextColor(Color.WHITE)
        countdown.setTextColor(Color.WHITE)
        locationText.setTextColor(Color.rgb(231,224,205))
    }

    private fun renderPrayerCards() {
        if (!::prayerGrid.isInitialized) return
        val p = palette(); prayerGrid.removeAllViews()
        val names = listOf("Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha")
        for (row in 0..2) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (col in 0..1) {
                val name = names[row*2+col]
                val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14),dp(13),dp(10),dp(13)); background = rounded(p.surface,p.line,1,15) }
                card.addView(text(name,13f,p.muted,true))
                card.addView(text(prayerTimes[name] ?: "—:—",22f,p.ink,true).apply { setPadding(0,dp(4),0,0) })
                line.addView(card,LinearLayout.LayoutParams(0,-2,1f).apply { if(col==0) marginEnd=dp(8) else marginStart=dp(8); bottomMargin=dp(9) })
            }
            prayerGrid.addView(line)
        }
    }

    private fun methodOptions() = listOf(
        "Automatic (AlAdhan)" to "auto","Muslim World League" to "3","ISNA" to "2",
        "University of Islamic Sciences, Karachi" to "1","Umm Al-Qura, Makkah" to "4",
        "Egyptian General Authority" to "5","Gulf Region" to "8","Kuwait" to "9","Qatar" to "10",
        "Moonsighting Committee Worldwide" to "15"
    )

    private fun updateMethodLabel() {
        if (!::methodText.isInitialized) return
        val method = methodOptions().firstOrNull { it.second == selectedMethod }?.first ?: "Automatic (AlAdhan)"
        methodText.text = "Calculation: " + method + " · " + if(asrSchool==1) "Hanafi Asr" else "Shafi'i Asr"
    }

    private fun showSettings() {
        val labels = arrayOf("Automatic (AlAdhan location-based)","Muslim World League","ISNA","University of Islamic Sciences, Karachi","Umm Al-Qura, Makkah","Egyptian General Authority","Gulf Region","Kuwait","Qatar","Moonsighting Committee Worldwide")
        val ids = arrayOf("auto","3","2","1","4","5","8","9","10","15")
        AlertDialog.Builder(this).setTitle("Calculation method")
            .setSingleChoiceItems(labels,ids.indexOf(selectedMethod).coerceAtLeast(0)) { dialog,which ->
                selectedMethod=ids[which]; saveSettings(); updateMethodLabel(); dialog.dismiss()
                latestLocation?.let { fetchPrayerTimes(it,true) }
            }
            .setNeutralButton("Toggle Asr: " + if(asrSchool==1) "Hanafi" else "Shafi'i") { _,_ ->
                asrSchool=if(asrSchool==1)0 else 1; saveSettings(); updateMethodLabel()
                latestLocation?.let { fetchPrayerTimes(it,true) }
            }
            .setPositiveButton("Prayer Alerts") { _,_ -> startActivity(Intent(this,PrayerNotificationSettingsActivity::class.java)) }
            .setNegativeButton("Done",null).show()
    }

    private fun saveSettings() {
        getSharedPreferences("yourislam_home",Context.MODE_PRIVATE).edit()
            .putString("calculation_method",selectedMethod).putInt("asr_school",asrSchool).apply()
    }

    private fun showLocationChoice() {
        AlertDialog.Builder(this).setTitle("Set your location")
            .setMessage("Allow location access for automatic local prayer times, or enter a town or city.")
            .setPositiveButton("Use device location") { _,_ ->
                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
            }
            .setNegativeButton("Enter a town or city") { _,_ -> showManualLocationDialog() }
            .setNeutralButton("Later",null).show()
    }

    private fun showManualLocationDialog() {
        val input=EditText(this).apply { hint="e.g. Bristol, United Kingdom"; setSingleLine(true) }
        AlertDialog.Builder(this).setTitle("Choose a location").setView(input)
            .setPositiveButton("Find timings") { _,_ -> val query=input.text.toString().trim(); if(query.isNotBlank()) geocodeManualLocation(query) }
            .setNegativeButton("Cancel",null).show()
    }

    private fun geocodeManualLocation(query:String) {
        showStatus("Finding " + query + "…")
        executor.execute {
            try {
                @Suppress("DEPRECATION")
                val matches=Geocoder(this,Locale.getDefault()).getFromLocationName(query,1)
                val place=matches?.firstOrNull() ?: throw IllegalArgumentException("Location not found")
                val loc=Location("manual").apply { latitude=place.latitude; longitude=place.longitude }
                val label=place.locality ?: place.subAdminArea ?: place.adminArea ?: query
                runOnUiThread { locationLabel=label; latestLocation=loc; locationText.text=label; fetchPrayerTimes(loc,true) }
            } catch (_:Exception) { runOnUiThread { showStatus("Couldn't find that place. Try a nearby town or city name.") } }
        }
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun acquireLocation() {
        if(!hasLocationPermission()) { showLocationChoice(); return }
        try {
            val providers=locationManager.getProviders(true).filter { it==LocationManager.GPS_PROVIDER || it==LocationManager.NETWORK_PROVIDER }
            val cached=providers.mapNotNull { locationManager.getLastKnownLocation(it) }.maxByOrNull { it.time }
            if(cached!=null) onLocationChanged(cached)
            providers.forEach { locationManager.requestLocationUpdates(it,1000L,100f,this) }
            if(cached==null) showStatus("Waiting for a location fix…")
        } catch (_:SecurityException) { showStatus("Location access isn't available. Enter a town or city instead.") }
        catch (_:Exception) { showStatus("Couldn't access your location. Enter a town or city instead.") }
    }

    override fun onLocationChanged(location:Location) {
        val old=latestLocation; latestLocation=location
        if(old==null || old.distanceTo(location)>1000f || prayerTimes.isEmpty()) {
            resolveLocationLabel(location); fetchPrayerTimes(location,true)
        }
    }

    private fun resolveLocationLabel(location:Location) {
        executor.execute {
            val label=try {
                @Suppress("DEPRECATION")
                val address=Geocoder(this,Locale.getDefault()).getFromLocation(location.latitude,location.longitude,1)?.firstOrNull()
                address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: "Your location"
            } catch (_:Exception) { "Your location" }
            runOnUiThread { locationLabel=label; if(::locationText.isInitialized) locationText.text=label }
        }
    }

    private fun fetchPrayerTimes(location:Location,force:Boolean) {
        if(isLoading)return
        isLoading=true; showStatus("Loading prayer times…")
        val method=selectedMethod; val school=asrSchool
        val date=SimpleDateFormat("dd-MM-yyyy",Locale.UK).format(Date())
        val cacheKey="timings_" + String.format(Locale.US,"%.3f_%.3f",location.latitude,location.longitude) + "_" + date + "_" + method + "_" + school
        executor.execute {
            try {
                val prefs=getSharedPreferences("yourislam_home",Context.MODE_PRIVATE)
                val cached=if(!force)prefs.getString(cacheKey,null) else null
                val timings=if(cached!=null) JSONObject(cached) else {
                    val query="latitude=" + location.latitude + "&longitude=" + location.longitude + "&school=" + school +
                        if(method!="auto") "&method=" + method else ""
                    val connection=(URL("https://api.aladhan.com/v1/timings/" + date + "?" + query).openConnection() as HttpURLConnection).apply {
                        requestMethod="GET"; connectTimeout=15000; readTimeout=15000; setRequestProperty("Accept","application/json")
                    }
                    val body=try {
                        if(connection.responseCode !in 200..299) throw IllegalStateException("Prayer service returned HTTP " + connection.responseCode)
                        connection.inputStream.bufferedReader().use { it.readText() }
                    } finally { connection.disconnect() }
                    val response=JSONObject(body)
                    if(response.optInt("code")!=200) throw IllegalStateException("Prayer service couldn't calculate timings")
                    response.getJSONObject("data").getJSONObject("timings").also { prefs.edit().putString(cacheKey,it.toString()).apply() }
                }
                val parsed=linkedMapOf<String,String>()
                listOf("Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha").forEach { key ->
                    val match=Regex("(\\d{1,2}:\\d{2})").find(timings.optString(key,""))
                    if(match!=null)parsed[key]=match.value.padStart(5,'0')
                }
                if(parsed.keys.count { it!="Sunrise" }<5)throw IllegalStateException("Prayer service returned incomplete timings")
                val next=calculateNextPrayer(parsed)
                runOnUiThread {
                    prayerTimes=parsed; nextPrayerLabel=next.first; nextPrayerAt=next.second
                    PrayerAlarmScheduler.scheduleToday(this,parsed,location.latitude,location.longitude,method,school)
                    renderPrayerCards(); nextPrayerName.text=nextPrayerLabel
                    prayerTimeText.text = "Prayer time · " + (nextPrayerAt?.let { SimpleDateFormat("h:mm a", Locale.UK).format(Date(it)) } ?: "—")
                    locationText.text=locationLabel
                    updateMethodLabel()
                    showStatus("Timings updated · " + SimpleDateFormat("EEE d MMM",Locale.UK).format(Date()))
                    updateCountdown()
                }
            } catch (_:Exception) {
                runOnUiThread {
                    showStatus(if(prayerTimes.isNotEmpty()) "Couldn't refresh. Showing the last available timings." else "Couldn't load timings. Check your connection or choose a location.")
                    if(prayerTimes.isEmpty()) { nextPrayerName.text="Prayer times unavailable"; nextPrayerAt=null }
                }
            } finally { isLoading=false }
        }
    }

    private fun calculateNextPrayer(times:Map<String,String>):Pair<String,Long?> {
        val now=System.currentTimeMillis()
        for(name in listOf("Fajr","Dhuhr","Asr","Maghrib","Isha")) {
            val value=times[name] ?: continue
            val parts=value.split(":")
            val candidate=Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY,parts[0].toInt()); set(Calendar.MINUTE,parts[1].toInt())
                set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0)
            }.timeInMillis
            if(candidate>now)return name to candidate
        }
        val fajr = times["Fajr"] ?: return "Fajr" to null
        val parts = fajr.split(":")
        val tomorrowFajr = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, parts[0].toInt()); set(Calendar.MINUTE, parts[1].toInt())
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return "Fajr" to tomorrowFajr
    }

    private fun updateCountdown() {
        countdownRunnable?.let { handler.removeCallbacks(it) }
        val runnable=object:Runnable {
            override fun run() {
                val target=nextPrayerAt
                if(target==null) countdown.text="Next day · Fajr"
                else {
                    val remaining=(target-System.currentTimeMillis()).coerceAtLeast(0L)/1000L
                    countdown.text=String.format(Locale.UK,"%02d:%02d:%02d",remaining/3600,(remaining%3600)/60,remaining%60)
                    if(remaining==0L)latestLocation?.let { fetchPrayerTimes(it,true) }
                }
                handler.postDelayed(this,1000L)
            }
        }
        countdownRunnable=runnable; handler.post(runnable)
    }

    private fun showStatus(message:String) { if(::statusText.isInitialized)statusText.text=message }

    private fun text(value:String,size:Float,color:Int,bold:Boolean,family:Typeface?=null)=TextView(this).apply {
        text=value; textSize=size; setTextColor(color)
        if(family!=null)typeface=family else if(bold)setTypeface(typeface,Typeface.BOLD)
    }

    private fun rounded(fill:Int,stroke:Int,strokeDp:Int,radiusDp:Int)=GradientDrawable().apply {
        shape=GradientDrawable.RECTANGLE; setColor(fill); cornerRadius=dp(radiusDp).toFloat(); setStroke(dp(strokeDp),stroke)
    }

    private fun dp(value:Int)=(value*resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        if (prayerTimes.isNotEmpty()) {
            val next = calculateNextPrayer(prayerTimes)
            nextPrayerLabel = next.first; nextPrayerAt = next.second
            if (::nextPrayerName.isInitialized) nextPrayerName.text = nextPrayerLabel
            if (::prayerTimeText.isInitialized) prayerTimeText.text = "Prayer time · " + (nextPrayerAt?.let { SimpleDateFormat("h:mm a", Locale.UK).format(Date(it)) } ?: "—")
            if (::countdown.isInitialized) updateCountdown()
        }
        if (hasLocationPermission()) acquireLocation()
    }

    override fun onPause() {
        super.onPause(); countdownRunnable?.let { handler.removeCallbacks(it) }
        try { locationManager.removeUpdates(this) } catch (_:Exception) { }
    }

    override fun onDestroy() { super.onDestroy(); executor.shutdownNow() }
}
