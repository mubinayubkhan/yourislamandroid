package co.uk.yourislam.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.graphics.Canvas
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.GeomagneticField
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Vibrator
import android.os.VibrationEffect
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

class QiblaActivity : AppCompatActivity(), SensorEventListener, LocationListener {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager
    private lateinit var compass: QiblaCompassView
    private lateinit var status: TextView
    private lateinit var bearingText: TextView
    private lateinit var turnText: TextView
    private lateinit var locationText: TextView
    private lateinit var distanceText: TextView
    private lateinit var panelBearingText: TextView
    private lateinit var calibrationText: TextView
    private lateinit var headingDebugText: TextView
    private lateinit var soundToggle: TextView
    private var confirmationPlayer: MediaPlayer? = null
    private var soundEnabled = true
    private var alignmentArmed = false
    private var qiblaBearing: Float? = null
    private var currentAzimuth = 0f
    private var smoothedAzimuth: Float? = null
    private var headingReady = false
    private var magneticDeclination = 0f
    private var locationUpdatesActive = false
    private var lastQiblaRequestLocation: Location? = null
    private var themeKey = "midnight"
    private var lastLocation: Location? = null
    private var qiblaAligned = false

    private data class Colours(val bg:Int,val deep:Int,val green:Int,val gold:Int,val ink:Int,val muted:Int,val surface:Int,val line:Int)
    private val themes = mapOf(
        "midnight" to Colours(Color.rgb(16,26,24),Color.rgb(9,27,25),Color.rgb(24,60,53),Color.rgb(214,182,111),Color.rgb(240,242,236),Color.rgb(176,189,181),Color.rgb(27,41,37),Color.rgb(52,68,61)),
        "emerald" to Colours(Color.rgb(247,244,235),Color.rgb(11,45,37),Color.rgb(18,61,50),Color.rgb(197,161,91),Color.rgb(38,51,46),Color.rgb(104,117,111),Color.WHITE,Color.rgb(228,232,226)),
        "classic" to Colours(Color.rgb(248,250,247),Color.rgb(36,75,57),Color.rgb(53,107,80),Color.rgb(167,125,54),Color.rgb(38,53,44),Color.rgb(104,119,109),Color.WHITE,Color.rgb(221,230,222)),
        "desert" to Colours(Color.rgb(245,235,221),Color.rgb(78,57,40),Color.rgb(118,86,56),Color.rgb(177,138,80),Color.rgb(60,48,37),Color.rgb(130,113,95),Color.rgb(255,249,240),Color.rgb(230,216,197))
    )

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasLocationPermission()) startLocation() else status.text = "Location permission is needed to find your Qibla direction."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        themeKey = getSharedPreferences("yourislam_home", Context.MODE_PRIVATE).getString("appearance","midnight") ?: "midnight"
        if (!themes.containsKey(themeKey)) themeKey = "midnight"
        soundEnabled = getSharedPreferences("yourislam_qibla",Context.MODE_PRIVATE).getBoolean("confirmation_sound_enabled",true)
        WindowCompat.setDecorFitsSystemWindows(window,false)
        buildPage()
    }

    private fun c() = themes[themeKey] ?: themes.getValue("midnight")
    private fun dp(v:Int) = (v*resources.displayMetrics.density).toInt()
    private fun round(fill:Int,stroke:Int=fill) = GradientDrawable().apply { setColor(fill); cornerRadius=dp(18).toFloat(); setStroke(dp(1),stroke) }
    private fun label(value:String,size:Float,color:Int,bold:Boolean=false) = TextView(this).apply { text=value; textSize=size; setTextColor(color); if(bold)setTypeface(typeface,Typeface.BOLD) }

    private fun buildPage() {
        val p=c()
        window.statusBarColor=Color.TRANSPARENT
        window.navigationBarColor=p.deep
        WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=themeKey=="emerald"||themeKey=="classic"||themeKey=="desert"
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(p.bg) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v,insets ->
            val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0,bars.top,0,bars.bottom)
            insets
        }
        val header=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(10),dp(16),dp(14)); setBackgroundColor(p.deep) }
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        val back=TextView(this).apply {
            text="‹ Home"; textSize=16f; gravity=Gravity.CENTER; setTextColor(Color.WHITE)
            background=round(p.deep,p.gold); contentDescription="Return to Home"
            layoutParams=LinearLayout.LayoutParams(dp(82),dp(42)).apply { marginEnd=dp(12) }
            setOnClickListener { finish() }
        }
        val title=label("Qibla Direction",21f,p.gold,true)
        row.addView(back); row.addView(title); header.addView(row)
        header.addView(label("Find the direction of the Kaaba",13f,Color.rgb(225,232,225)).apply { setPadding(dp(94),dp(3),0,0) })
        root.addView(header)
        val body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_HORIZONTAL; setPadding(dp(20),dp(18),dp(20),dp(18)) }
        body.addView(label("FACE TOWARDS THE KAABA",11f,p.gold,true).apply { letterSpacing=.12f })
        bearingText=label("Calculating…",30f,p.ink,true).apply { setPadding(0,dp(6),0,dp(4)) }
        body.addView(bearingText)
        turnText=label("↶  Turn left\n35° to go",22f,p.gold,true).apply {
            gravity=Gravity.CENTER
            setPadding(dp(8),dp(4),dp(8),dp(8))
        }
        body.addView(turnText)
        compass=QiblaCompassView(this).apply { layoutParams=LinearLayout.LayoutParams(-1,dp(320)).apply { topMargin=dp(8); bottomMargin=dp(8) } }
        body.addView(compass)
        val infoPanel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=round(p.surface,p.line)
            setPadding(dp(10),dp(10),dp(10),dp(10))
            layoutParams=LinearLayout.LayoutParams(-1,LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin=dp(8); bottomMargin=dp(6) }
        }
        val metrics=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        val directionCard=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_VERTICAL; setPadding(dp(10),dp(9),dp(10),dp(9)); minimumHeight=dp(82); background=round(p.bg,p.line) }
        directionCard.addView(label("◉  Qibla Direction",11f,p.gold,true).apply { gravity=Gravity.CENTER_VERTICAL; maxLines=1 })
        panelBearingText=label("Calculating…",18f,p.ink,true).apply { setPadding(0,dp(5),0,0) }
        directionCard.addView(panelBearingText)
        val distanceCard=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_VERTICAL; setPadding(dp(10),dp(9),dp(10),dp(9)); minimumHeight=dp(82); background=round(p.bg,p.line) }
        distanceCard.addView(label("▣  Distance to Kaaba",11f,p.gold,true).apply { gravity=Gravity.CENTER_VERTICAL; maxLines=1 })
        distanceText=label("Calculating…",18f,p.ink,true).apply { setPadding(0,dp(5),0,0) }
        distanceCard.addView(distanceText)
        metrics.addView(directionCard,LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(5) })
        metrics.addView(distanceCard,LinearLayout.LayoutParams(0,-2,1f).apply { marginStart=dp(5) })
        infoPanel.addView(metrics)
        locationText=label("⌖  Finding your location…",12f,p.ink,true).apply { setPadding(dp(2),dp(10),dp(4),dp(5)); maxLines=2 }
        infoPanel.addView(locationText)
        calibrationText=label("◎  Compass calibration",11f,p.muted).apply { setPadding(dp(2),dp(3),0,dp(2)) }
        infoPanel.addView(calibrationText)
        headingDebugText=label("Phone heading: waiting  ·  Qibla: waiting  ·  Offset: waiting",10f,p.muted).apply { setPadding(dp(2),dp(5),0,dp(2)); maxLines=2 }
        infoPanel.addView(headingDebugText)
        body.addView(infoPanel)
        soundToggle=label("",12f,p.gold,true).apply {
            gravity=Gravity.CENTER
            setPadding(dp(16),dp(9),dp(16),dp(9))
            background=round(p.surface,p.gold)
            setOnClickListener { toggleConfirmationSound() }
        }
        body.addView(soundToggle,LinearLayout.LayoutParams(-2,dp(40)).apply { topMargin=dp(8); bottomMargin=dp(3) })
        updateSoundToggle()
        status=label("Waiting for location and compass…",12f,p.muted).apply { gravity=Gravity.CENTER; setPadding(dp(8),dp(5),dp(8),dp(5)) }
        body.addView(status)
        val tip=label("Hold your phone flat and turn until the golden Kaaba marker reaches the top.",12f,p.muted).apply { gravity=Gravity.CENTER; setPadding(dp(8),dp(4),dp(8),0) }
        body.addView(tip)
        val scroll=ScrollView(this).apply { addView(body) }
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun startLocation() {
        if(!hasLocationPermission() || locationUpdatesActive) return
        try {
            val providers=locationManager.getProviders(true).filter { it==LocationManager.GPS_PROVIDER||it==LocationManager.NETWORK_PROVIDER }
            val cached=providers.mapNotNull { locationManager.getLastKnownLocation(it) }.maxByOrNull { it.time }
            if(cached!=null) onLocationChanged(cached)
            providers.forEach { locationManager.requestLocationUpdates(it,1500L,20f,this) }
            locationUpdatesActive = true
            if(cached==null) status.text="Waiting for a GPS location fix…"
        } catch (_:Exception) { status.text="Unable to access your location. Check location settings." }
    }

    override fun onLocationChanged(location:Location) {
        lastLocation=location
        magneticDeclination = GeomagneticField(location.latitude.toFloat(), location.longitude.toFloat(), location.altitude.toFloat(), System.currentTimeMillis()).declination
        val previousRequest = lastQiblaRequestLocation
        if (qiblaBearing != null && previousRequest != null && previousRequest.distanceTo(location) < 100f) { updateDistance(location); return }
        lastQiblaRequestLocation = Location(location)
        locationText.text=try {
            @Suppress("DEPRECATION")
            val a=android.location.Geocoder(this,Locale.getDefault()).getFromLocation(location.latitude,location.longitude,1)?.firstOrNull()
            a?.locality ?: a?.subAdminArea ?: "Your location"
        } catch (_:Exception) { "Your location" }
        status.text="Calculating Qibla direction…"
        executor.execute {
            var connection:HttpURLConnection?=null
            try {
                connection=URL("https://api.aladhan.com/v1/qibla/${location.latitude}/${location.longitude}").openConnection() as HttpURLConnection
                connection.connectTimeout=12000; connection.readTimeout=12000
                val code=connection.responseCode
                if(code !in 200..299) throw IllegalStateException("HTTP $code")
                val json=JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                if(json.optInt("code")!=200) throw IllegalStateException("Qibla service unavailable")
                val bearing=json.getJSONObject("data").getDouble("direction").toFloat()
                runOnUiThread {
                    qiblaBearing=bearing
                    updateHeadingDiagnostics()
                    bearingText.text=String.format(Locale.UK,"%.1f°  ·  %s",bearing,compassPoint(bearing))
                    panelBearingText.text=String.format(Locale.UK,"%.1f°  %s",bearing,compassPoint(bearing))
                    updateDistance(location)
                    if(headingReady) {
                        compass.setDirections(bearing,currentAzimuth)
                        updateTurnInstruction()
                        updateAlignmentState()
                    } else {
                        compass.setHeadingReady(false)
                        turnText.text = "Calibrating compass…"
                    }
                    if(!qiblaAligned) status.text="Qibla direction found · Keep the phone flat for best results"
                }
            } catch (_:Exception) { runOnUiThread { status.text="Couldn't calculate Qibla. Check your connection and try again." } }
            finally { connection?.disconnect() }
        }
    }

    private fun updateDistance(location:Location) {
        val result=FloatArray(1)
        Location.distanceBetween(location.latitude,location.longitude,21.4225,39.8262,result)
        val km=result[0]/1000.0
        distanceText.text=if(km>=1000) String.format(Locale.UK,"%,.0f km",km) else String.format(Locale.UK,"%,.1f km",km)
    }

    private fun updateAlignmentState() {
        val target=qiblaBearing ?: return
        val delta=((target-currentAzimuth+540f)%360f)-180f
        val absolute=kotlin.math.abs(delta)
        if(absolute>=8f) alignmentArmed=true
        if(!qiblaAligned && absolute<=3f && alignmentArmed) {
            qiblaAligned=true
            alignmentArmed=false
            compass.setAligned(true)
            giveAlignmentHaptic()
            playConfirmationSound()
            status.text="✓  Qibla aligned"
            status.setTextColor(c().gold)
            turnText.setTextColor(c().gold)
        } else if(qiblaAligned && absolute>=6f) {
            qiblaAligned=false
            compass.setAligned(false)
            status.text="Qibla direction found · Keep the phone flat for best results"
            status.setTextColor(c().muted)
        }
    }


    private fun updateSoundToggle() {
        if(!::soundToggle.isInitialized)return
        soundToggle.text=if(soundEnabled) "♫  Qibla confirmation sound  ·  ON" else "♫  Qibla confirmation sound  ·  OFF"
        soundToggle.alpha=if(soundEnabled) 1f else .72f
        soundToggle.contentDescription=if(soundEnabled) "Turn Qibla confirmation sound off" else "Turn Qibla confirmation sound on"
    }

    private fun toggleConfirmationSound() {
        soundEnabled=!soundEnabled
        getSharedPreferences("yourislam_qibla",Context.MODE_PRIVATE).edit()
            .putBoolean("confirmation_sound_enabled",soundEnabled).apply()
        if(!soundEnabled) {
            try { confirmationPlayer?.stop() } catch (_:Exception) { }
            confirmationPlayer?.release()
            confirmationPlayer=null
        }
        updateSoundToggle()
    }

    private fun playConfirmationSound() {
        if(!soundEnabled)return
        try {
            confirmationPlayer?.release()
            confirmationPlayer=MediaPlayer.create(this,R.raw.qibla_adhan)?.apply {
                setOnCompletionListener { player ->
                    player.release()
                    if(confirmationPlayer===player) confirmationPlayer=null
                }
                start()
            }
        } catch (_:Exception) {
            confirmationPlayer?.release()
            confirmationPlayer=null
        }
    }

    @Suppress("DEPRECATION")
    private fun giveAlignmentHaptic() {
        try {
            if(::compass.isInitialized) {
                compass.isHapticFeedbackEnabled=true
                compass.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            }
            val vibrator=getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if(vibrator?.hasVibrator()==true) {
                if(android.os.Build.VERSION.SDK_INT>=26) vibrator.vibrate(VibrationEffect.createOneShot(110L,VibrationEffect.DEFAULT_AMPLITUDE))
                else vibrator.vibrate(110L)
            }
        } catch (_:Exception) { }
    }
    private fun updateTurnInstruction() {
        val target=qiblaBearing ?: return
        val difference=((target-currentAzimuth+540f)%360f)-180f
        val remaining=kotlin.math.abs(difference).roundToInt()
        turnText.text=when {
            remaining<=3 -> "✓  You're facing Qibla"
            difference>0f -> "↻  Turn right\n$remaining° to go"
            else -> "↶  Turn left\n$remaining° to go"
        }
        turnText.setTextColor(c().gold)
    }

    private fun compassPoint(degrees:Float):String {
        val points=arrayOf("N","NE","E","SE","S","SW","W","NW")
        return points[(degrees/45f).roundToInt()%8]
    }

    override fun onSensorChanged(event:SensorEvent) {
        if(event.sensor.type!=Sensor.TYPE_ROTATION_VECTOR)return
        if(event.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE)return
        val matrix=FloatArray(9)
        SensorManager.getRotationMatrixFromVector(matrix,event.values)
        val adjusted=FloatArray(9)
        @Suppress("DEPRECATION")
        val rotation=if(android.os.Build.VERSION.SDK_INT>=30) display?.rotation ?: Surface.ROTATION_0 else windowManager.defaultDisplay.rotation
        val axis=when(rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(matrix,axis.first,axis.second,adjusted)
        val orientation=FloatArray(3)
        SensorManager.getOrientation(adjusted,orientation)
        val magneticAzimuth=(Math.toDegrees(orientation[0].toDouble()).toFloat()+360f)%360f
        val trueAzimuth=(magneticAzimuth+magneticDeclination+360f)%360f
        val previous=smoothedAzimuth
        smoothedAzimuth=if(previous==null) trueAzimuth else {
            val delta=((trueAzimuth-previous+540f)%360f)-180f
            (previous+delta*0.20f+360f)%360f
        }
        currentAzimuth=smoothedAzimuth!!
        headingReady=true
        updateHeadingDiagnostics()
        if(qiblaBearing!=null) {
            compass.setHeadingReady(true)
            compass.setDirections(qiblaBearing!!,currentAzimuth)
            updateTurnInstruction()
            updateAlignmentState()
        }
    }

    private fun updateHeadingDiagnostics() {
        if(!::headingDebugText.isInitialized)return
        val target=qiblaBearing
        val relative=if(target==null) null else ((target-currentAzimuth+540f)%360f)-180f
        headingDebugText.text=if(target==null) {
            String.format(Locale.UK,"Phone heading: %.0f°  ·  Qibla: waiting",currentAzimuth)
        } else {
            String.format(Locale.UK,"Phone heading: %.0f°  ·  Qibla: %.0f°  ·  Offset: %.0f°",currentAzimuth,target,relative!!)
        }
    }

    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {
        if(!::calibrationText.isInitialized)return
        when(accuracy) {
            SensorManager.SENSOR_STATUS_UNRELIABLE -> { calibrationText.text="⚠  Compass accuracy is low"; status.text="Move your phone in a figure-eight to improve accuracy." }
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> calibrationText.text="✓  Compass accuracy: High"
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> calibrationText.text="◎  Compass accuracy: Medium"
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> calibrationText.text="⚠  Compass accuracy: Low"
        }
    }

    override fun onResume() {
        super.onResume()
        headingReady=false
        smoothedAzimuth=null
        compass.setHeadingReady(false)
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { sensorManager.registerListener(this,it,SensorManager.SENSOR_DELAY_UI) }
        if(hasLocationPermission()&&::locationManager.isInitialized)startLocation()
        else if(!hasLocationPermission()&&::status.isInitialized)permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    override fun onPause() {
        sensorManager.unregisterListener(this)
        headingReady=false
        smoothedAzimuth=null
        locationUpdatesActive=false
        if(::locationManager.isInitialized)try { locationManager.removeUpdates(this) } catch (_:Exception) { }
        super.onPause()
    }
    override fun onDestroy() { confirmationPlayer?.release(); confirmationPlayer=null; executor.shutdownNow(); super.onDestroy() }

    private class QiblaCompassView(context:Context):View(context) {
        private val dial:Bitmap = BitmapFactory.decodeResource(resources,R.drawable.compass_bg)
        private val kaaba:Bitmap = BitmapFactory.decodeResource(resources,R.drawable.golden_kaaba)
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private var relativeQibla=0f
        private var qiblaBearing=0f
        private var heading=0f
        private var headingReady=false
        fun setHeadingReady(ready:Boolean) { headingReady=ready; invalidate() }
        private fun px(v:Float)=v*resources.displayMetrics.density
        fun setAligned(aligned:Boolean) { invalidate() }
        fun setDirections(qibla:Float,deviceHeading:Float) {
            qiblaBearing=((qibla%360f)+360f)%360f
            heading=((deviceHeading%360f)+360f)%360f
            relativeQibla=((qiblaBearing-heading)%360f+360f)%360f
            invalidate()
        }
        override fun onDraw(canvas:Canvas) {
            super.onDraw(canvas)
            val side=minOf(width,height).toFloat()
            if(side<=0f)return
            val left=(width-side)/2f
            val top=(height-side)/2f
            val dst=android.graphics.RectF(left,top,left+side,top+side)
            val cx=dst.centerX()
            val cy=dst.centerY()

            // Artwork, scale and labels rotate together with the handset.
            canvas.save()
            canvas.rotate(-heading,cx,cy)
            canvas.drawBitmap(dial,null,dst,paint)

            val cardinal=arrayOf("N","NE","E","SE","S","SW","W","NW")
            val labelRadius=side*.285f
            paint.shader=null
            paint.style=Paint.Style.FILL
            paint.textAlign=Paint.Align.CENTER
            paint.typeface=Typeface.create("serif",Typeface.BOLD)
            paint.textSize=side*.033f
            for(i in cardinal.indices) {
                val a=Math.toRadians(i*45.0-90.0)
                val x=cx+kotlin.math.cos(a).toFloat()*labelRadius
                val y=cy+kotlin.math.sin(a).toFloat()*labelRadius
                paint.color=if(i%2==0)0xFFFFE6A0.toInt() else 0xFFE9D5A0.toInt()
                // Keep lettering upright while its anchor follows the rotating dial.
                canvas.save()
                canvas.rotate(heading,x,y)
                canvas.drawText(cardinal[i],x,y+paint.textSize*.34f,paint)
                canvas.restore()
            }

            // Degree labels remain aligned with the rotating dial.
            paint.textSize=side*.022f
            paint.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            paint.color=0xFFF4EBDD.toInt()
            val degreeRadius=side*.405f
            for(deg in 0 until 360 step 30) {
                val a=Math.toRadians(deg-90.0)
                val x=cx+kotlin.math.cos(a).toFloat()*degreeRadius
                val y=cy+kotlin.math.sin(a).toFloat()*degreeRadius
                // Counter-rotate glyphs so degree labels never appear upside down.
                canvas.save()
                canvas.rotate(heading,x,y)
                canvas.drawText("${deg}°",x,y+paint.textSize*.34f,paint)
                canvas.restore()
            }
            canvas.restore()

            if(!headingReady) return

            // Upright Kaaba marker travels around the dial to show the Qibla bearing.
            val markerAngle=Math.toRadians(relativeQibla.toDouble()-90.0)
            val markerRadius=side*.365f
            val markerCx=cx+kotlin.math.cos(markerAngle).toFloat()*markerRadius
            val markerCy=cy+kotlin.math.sin(markerAngle).toFloat()*markerRadius
            val markerSize=side*.082f
            val markerRect=android.graphics.RectF(
                markerCx-markerSize/2f,markerCy-markerSize/2f,
                markerCx+markerSize/2f,markerCy+markerSize/2f
            )
            paint.style=Paint.Style.FILL
            paint.color=Color.WHITE
            paint.setShadowLayer(px(3f),0f,px(1.5f),0x99000000.toInt())
            canvas.drawCircle(markerCx,markerCy,markerSize*.56f,paint)
            paint.clearShadowLayer()
            canvas.drawBitmap(kaaba,null,markerRect,paint)

            // One prominent gold Qibla pointer; no opposing green needle.
            val angle=Math.toRadians(relativeQibla.toDouble()-90.0)
            val ux=kotlin.math.cos(angle).toFloat()
            val uy=kotlin.math.sin(angle).toFloat()
            val pxv=-uy
            val pyv=ux
            val tipDistance=side*.315f
            val tailDistance=side*.105f
            val halfWidth=side*.022f
            val tipX=cx+ux*tipDistance
            val tipY=cy+uy*tipDistance
            val tailX=cx-ux*tailDistance
            val tailY=cy-uy*tailDistance
            val needle=android.graphics.Path().apply {
                moveTo(tipX,tipY)
                lineTo(cx+ux*side*.17f+pxv*halfWidth,cy+uy*side*.17f+pyv*halfWidth)
                lineTo(tailX+pxv*halfWidth*.42f,tailY+pyv*halfWidth*.42f)
                lineTo(tailX-pxv*halfWidth*.42f,tailY-pyv*halfWidth*.42f)
                lineTo(cx+ux*side*.17f-pxv*halfWidth,cy+uy*side*.17f-pyv*halfWidth)
                close()
            }
            paint.style=Paint.Style.FILL
            paint.shader=android.graphics.LinearGradient(cx,cy,tipX,tipY,
                intArrayOf(0xFFFFF0BE.toInt(),0xFFE5BD65.toInt(),0xFFB47A2E.toInt()),
                null,android.graphics.Shader.TileMode.CLAMP)
            paint.setShadowLayer(px(4f),0f,px(2f),0xAA000000.toInt())
            canvas.drawPath(needle,paint)
            paint.clearShadowLayer()
            paint.shader=null

            paint.style=Paint.Style.STROKE
            paint.strokeWidth=side*.0035f
            paint.strokeCap=Paint.Cap.ROUND
            paint.color=0xFFFFF1C5.toInt()
            canvas.drawLine(cx+ux*side*.015f,cy+uy*side*.015f,
                cx+ux*side*.245f,cy+uy*side*.245f,paint)

            val hub=side*.031f
            paint.style=Paint.Style.FILL
            paint.color=0xFF082B21.toInt()
            canvas.drawCircle(cx,cy,hub,paint)
            paint.style=Paint.Style.STROKE
            paint.strokeWidth=side*.0045f
            paint.color=0xFFE5BD65.toInt()
            canvas.drawCircle(cx,cy,hub,paint)
            paint.style=Paint.Style.FILL
            paint.color=0xFFFFE7A0.toInt()
            canvas.drawCircle(cx,cy,hub*.24f,paint)
        }
    }
}
