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
import kotlin.math.roundToInt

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
        return points[(degrees/45f).roundToInt()%8]
    }

    override fun onSensorChanged(event:SensorEvent) {
        if(event.sensor.type!=Sensor.TYPE_ROTATION_VECTOR)return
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
        private fun px(v:Float)=v*density
        fun setDirections(qibla:Float,heading:Float) { bearing=qibla; azimuth=heading; invalidate() }

        override fun onDraw(canvas:Canvas) {
            super.onDraw(canvas)
            val cx=width/2f; val cy=height/2f
            val r=(minOf(width,height)*.455f).coerceAtLeast(px(90f))
            val dial=r*.91f
            paint.style=Paint.Style.FILL
            paint.color=Color.BLACK
            paint.setShadowLayer(px(12f),0f,px(5f),0x66000000)
            canvas.drawCircle(cx,cy,r,paint)
            paint.clearShadowLayer()
            paint.shader=android.graphics.LinearGradient(cx-r,cy-r,cx+r,cy+r,intArrayOf(0xFFFFE7A0.toInt(),gold,0xFF8C6428.toInt(),0xFFFFE7A0.toInt()),null,android.graphics.Shader.TileMode.CLAMP)
            canvas.drawCircle(cx,cy,r,paint); paint.shader=null
            paint.color=deep; canvas.drawCircle(cx,cy,r-px(5f),paint)
            paint.shader=android.graphics.RadialGradient(cx,cy,dial,intArrayOf(0xFF145B46.toInt(),deep,0xFF071D19.toInt()),null,android.graphics.Shader.TileMode.CLAMP)
            canvas.drawCircle(cx,cy,dial,paint); paint.shader=null

            paint.style=Paint.Style.STROKE; paint.strokeWidth=px(1.5f); paint.color=gold
            canvas.drawCircle(cx,cy,dial-px(2f),paint)
            paint.strokeWidth=px(1f); paint.color=0x887ED0A0.toInt()
            canvas.drawCircle(cx,cy,dial*.70f,paint); canvas.drawCircle(cx,cy,dial*.48f,paint)

            // Subtle geometric lattice
            paint.color=0x247CC49A; paint.strokeWidth=px(.75f)
            for(i in 0 until 16) {
                val a=Math.toRadians(i*22.5); val b=Math.toRadians(i*22.5+45.0); val pr=dial*.67f
                canvas.drawLine(cx+kotlin.math.cos(a).toFloat()*pr,cy+kotlin.math.sin(a).toFloat()*pr,cx+kotlin.math.cos(b).toFloat()*pr,cy+kotlin.math.sin(b).toFloat()*pr,paint)
            }

            // Graduated scale
            for(i in 0 until 72) {
                val a=Math.toRadians(i*5.0-90.0); val major=i%3==0
                val inner=dial-(if(major)px(19f) else px(9f)); val outer=dial-px(3f)
                paint.color=if(major)gold else 0x99E6D6A6.toInt()
                paint.strokeWidth=if(major)px(1.8f) else px(1f)
                canvas.drawLine(cx+kotlin.math.cos(a).toFloat()*inner,cy+kotlin.math.sin(a).toFloat()*inner,cx+kotlin.math.cos(a).toFloat()*outer,cy+kotlin.math.sin(a).toFloat()*outer,paint)
            }

            canvas.save()
            canvas.rotate(-azimuth,cx,cy)
            paint.style=Paint.Style.FILL; paint.color=0xFFE9D9AD.toInt(); paint.textAlign=Paint.Align.CENTER
            paint.typeface=Typeface.create("sans-serif",Typeface.NORMAL); paint.textSize=px(10f)
            for(deg in 0 until 360 step 30) {
                val a=Math.toRadians(deg-90.0); val pr=dial-px(39f)
                canvas.drawText(deg.toString()+"°",cx+kotlin.math.cos(a).toFloat()*pr,cy+kotlin.math.sin(a).toFloat()*pr+px(3.5f),paint)
            }

            // Eight-point rose
            val rose=dial*.43f
            for(i in 0 until 8) {
                val a=Math.toRadians(i*45.0-90.0)
                val sideA=a+Math.toRadians(22.5); val sideB=a-Math.toRadians(22.5)
                val path=android.graphics.Path().apply {
                    moveTo(cx+kotlin.math.cos(a).toFloat()*rose,cy+kotlin.math.sin(a).toFloat()*rose)
                    lineTo(cx+kotlin.math.cos(sideA).toFloat()*rose*.48f,cy+kotlin.math.sin(sideA).toFloat()*rose*.48f)
                    lineTo(cx,cy)
                    lineTo(cx+kotlin.math.cos(sideB).toFloat()*rose*.48f,cy+kotlin.math.sin(sideB).toFloat()*rose*.48f)
                    close()
                }
                paint.color=if(i%2==0)0xBFD9B56E.toInt() else 0xAA1A7658.toInt()
                canvas.drawPath(path,paint)
            }

            val dirs=arrayOf("N","NE","E","SE","S","SW","W","NW")
            paint.textSize=px(13f); paint.typeface=Typeface.create("serif",Typeface.BOLD)
            for(i in dirs.indices) {
                val a=Math.toRadians(i*45.0-90.0); val pr=dial*.79f
                paint.color=if(i==0)Color.WHITE else 0xFFE5D2A0.toInt()
                canvas.drawText(dirs[i],cx+kotlin.math.cos(a).toFloat()*pr,cy+kotlin.math.sin(a).toFloat()*pr+px(4f),paint)
            }

            // Qibla arrow, with a gold head and emerald tail
            val a=Math.toRadians(bearing.toDouble()-90.0)
            val ux=kotlin.math.cos(a).toFloat(); val uy=kotlin.math.sin(a).toFloat()
            val tipX=cx+ux*dial*.57f; val tipY=cy+uy*dial*.57f
            val backX=cx-ux*dial*.25f; val backY=cy-uy*dial*.25f
            val pxv=-uy; val pyv=ux
            val arrow=android.graphics.Path().apply {
                moveTo(tipX,tipY); lineTo(cx+pxv*px(9f),cy+pyv*px(9f)); lineTo(backX,backY); lineTo(cx-pxv*px(9f),cy-pyv*px(9f)); close()
            }
            paint.shader=android.graphics.LinearGradient(cx,cy,tipX,tipY,0xFFFFE7A0.toInt(),gold,android.graphics.Shader.TileMode.CLAMP)
            canvas.drawPath(arrow,paint); paint.shader=null
            val tail=android.graphics.Path().apply { moveTo(backX,backY); lineTo(cx+pxv*px(7f),cy+pyv*px(7f)); lineTo(cx-pxv*px(7f),cy-pyv*px(7f)); close() }
            paint.color=0xFF2C9A70.toInt(); canvas.drawPath(tail,paint)

            // Small Kaaba marker on the Qibla pointer
            val kx=cx+ux*dial*.43f; val ky=cy+uy*dial*.43f; val cube=px(9f)
            paint.color=0xFF101A17.toInt(); canvas.drawRect(kx-cube,ky-cube*.65f,kx+cube,ky+cube*.65f,paint)
            paint.color=gold; paint.strokeWidth=px(2f); canvas.drawLine(kx-cube,ky-cube*.15f,kx+cube,ky-cube*.15f,paint)
            canvas.restore()

            // Central gold hub
            paint.style=Paint.Style.FILL; paint.color=0xFF071D19.toInt(); canvas.drawCircle(cx,cy,px(18f),paint)
            paint.style=Paint.Style.STROKE; paint.strokeWidth=px(2.2f); paint.color=gold; canvas.drawCircle(cx,cy,px(18f),paint)
            paint.style=Paint.Style.FILL; canvas.drawCircle(cx,cy,px(3.5f),paint)
        }
    }
}
