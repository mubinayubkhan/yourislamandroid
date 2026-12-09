package co.uk.yourislam.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.view.Gravity
import android.view.Surface
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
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

class QiblaActivity : AppCompatActivity(), SensorEventListener, LocationListener {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager
    private lateinit var compass: QiblaCompassView
    private lateinit var status: TextView
    private lateinit var bearingText: TextView
    private lateinit var locationText: TextView
    private var qiblaBearing: Float? = null
    private var currentAzimuth = 0f
    private var themeKey = "midnight"
    private var lastLocation: Location? = null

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
        WindowCompat.setDecorFitsSystemWindows(window,false)
        buildPage()
        if (hasLocationPermission()) startLocation() else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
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
        compass=QiblaCompassView(this,p.gold,p.deep,p.ink).apply { layoutParams=LinearLayout.LayoutParams(-1,0,1f).apply { topMargin=dp(8); bottomMargin=dp(8) } }
        body.addView(compass)
        locationText=label("Finding your location…",14f,p.ink,true).apply { gravity=Gravity.CENTER; setPadding(0,dp(8),0,dp(4)) }
        body.addView(locationText)
        status=label("Waiting for location and compass…",12f,p.muted).apply { gravity=Gravity.CENTER; setPadding(dp(8),dp(5),dp(8),dp(10)) }
        body.addView(status)
        val tip=label("Hold your phone flat and rotate until the Qibla marker points to the top.",12f,p.muted).apply { gravity=Gravity.CENTER; setPadding(dp(8),dp(10),dp(8),0) }
        body.addView(tip)
        root.addView(body,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun startLocation() {
        if(!hasLocationPermission()) return
        try {
            val providers=locationManager.getProviders(true).filter { it==LocationManager.GPS_PROVIDER||it==LocationManager.NETWORK_PROVIDER }
            val cached=providers.mapNotNull { locationManager.getLastKnownLocation(it) }.maxByOrNull { it.time }
            if(cached!=null) onLocationChanged(cached)
            providers.forEach { locationManager.requestLocationUpdates(it,1500L,20f,this) }
            if(cached==null) status.text="Waiting for a GPS location fix…"
        } catch (_:Exception) { status.text="Unable to access your location. Check location settings." }
    }

    override fun onLocationChanged(location:Location) {
        lastLocation=location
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
                    bearingText.text=String.format(Locale.UK,"%.0f°  ·  %s",bearing,compassPoint(bearing))
                    compass.setDirections(bearing,currentAzimuth)
                    status.text="Qibla direction found · Keep the phone flat for best results"
                }
            } catch (_:Exception) { runOnUiThread { status.text="Couldn't calculate Qibla. Check your connection and try again." } }
            finally { connection?.disconnect() }
        }
    }

    private fun compassPoint(degrees:Float):String {
        val points=arrayOf("N","NE","E","SE","S","SW","W","NW")
        return points[((degrees/45f).toInt()+0)%8]
    }

    override fun onSensorChanged(event:SensorEvent) {
        if(event.sensor.type!=Sensor.TYPE_ROTATION_VECTOR)return
        val matrix=FloatArray(9)
        SensorManager.getRotationMatrixFromVector(matrix,event.values)
        val adjusted=FloatArray(9)
        val rotation=if(android.os.Build.VERSION.SDK_INT>=30) display?.rotation ?: Surface.ROTATION_0 else @Suppress("DEPRECATION") windowManager.defaultDisplay.rotation
        val axis=when(rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(matrix,axis.first,axis.second,adjusted)
        val orientation=FloatArray(3)
        SensorManager.getOrientation(adjusted,orientation)
        currentAzimuth=(Math.toDegrees(orientation[0].toDouble()).toFloat()+360f)%360f
        if(qiblaBearing!=null)compass.setDirections(qiblaBearing!!,currentAzimuth)
    }

    override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {
        if(accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE)status.text="Compass accuracy is low. Move your phone in a figure-eight to calibrate."
    }

    override fun onResume() {
        super.onResume()
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { sensorManager.registerListener(this,it,SensorManager.SENSOR_DELAY_UI) }
        if(hasLocationPermission()&&::locationManager.isInitialized)startLocation()
        else if(!hasLocationPermission()&&::status.isInitialized)permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    override fun onPause() {
        sensorManager.unregisterListener(this)
        if(::locationManager.isInitialized)try { locationManager.removeUpdates(this) } catch (_:Exception) { }
        super.onPause()
    }
    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }

    private class QiblaCompassView(context:Context,private val gold:Int,private val deep:Int,private val textColor:Int):View(context) {
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        private var bearing=0f
        private var azimuth=0f
        private val density=resources.displayMetrics.density
        fun setDirections(qibla:Float,heading:Float) { bearing=qibla; azimuth=heading; invalidate() }
        override fun onDraw(canvas:Canvas) {
            super.onDraw(canvas)
            val cx=width/2f; val cy=height/2f
            val radius=(minOf(width,height)*.43f).coerceAtLeast(20f)
            paint.style=Paint.Style.FILL; paint.color=deep
            canvas.drawCircle(cx,cy,radius,paint)
            paint.style=Paint.Style.STROKE; paint.strokeWidth=2.2f*density; paint.color=gold
            canvas.drawCircle(cx,cy,radius,paint)
            paint.strokeWidth=1f*density; paint.color=gold
            for(i in 0 until 72) {
                val a=Math.toRadians(i*5.0)
                val major=i%6==0
                val r1=radius-(if(major)18f else 9f)*density
                val r2=radius-3f*density
                canvas.drawLine(cx+cos(a).toFloat()*r1,cy+sin(a).toFloat()*r1,cx+cos(a).toFloat()*r2,cy+sin(a).toFloat()*r2,paint)
            }
            canvas.save()
            canvas.rotate(-azimuth,cx,cy)
            paint.style=Paint.Style.FILL; paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER; paint.typeface=Typeface.create("sans-serif",Typeface.BOLD); paint.textSize=15f*density
            canvas.drawText("N",cx,cy-radius+34f*density,paint)
            paint.color=gold; canvas.drawText("E",cx+radius-34f*density,cy+5f*density,paint); canvas.drawText("S",cx,cy+radius-22f*density,paint); canvas.drawText("W",cx-radius+34f*density,cy+5f*density,paint)
            val angle=Math.toRadians(bearing.toDouble())
            val tipX=cx+sin(angle).toFloat()*(radius*.68f)
            val tipY=cy-cos(angle).toFloat()*(radius*.68f)
            paint.color=gold; paint.style=Paint.Style.STROKE; paint.strokeWidth=5f*density; paint.strokeCap=Paint.Cap.ROUND
            canvas.drawLine(cx,cy,tipX,tipY,paint)
            paint.style=Paint.Style.FILL
            val path=android.graphics.Path().apply { moveTo(tipX,tipY); lineTo(tipX-10f*density,tipY+18f*density); lineTo(tipX+10f*density,tipY+18f*density); close() }
            canvas.drawPath(path,paint)
            canvas.restore()
            paint.style=Paint.Style.FILL; paint.color=gold
            canvas.drawCircle(cx,cy,8f*density,paint)
            paint.color=deep; canvas.drawCircle(cx,cy,3f*density,paint)
        }
    }
}
