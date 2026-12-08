package co.uk.yourislam.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.graphics.Color
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import android.content.Intent
import android.provider.Settings
import java.util.Locale

class NearbyMapActivity : AppCompatActivity(), LocationListener {
    private lateinit var locationManager: LocationManager
    private lateinit var mapView: WebView
    private lateinit var statusView: TextView
    private var latestLocation: Location? = null
    private var mapReady = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (hasLocationPermission()) startLocationUpdates()
        else statusView.text = "Location permission was not granted. Allow location access to show your position."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        window.statusBarColor = Color.rgb(11, 45, 37)
        window.navigationBarColor = Color.rgb(11, 45, 37)
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 244, 235))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 61, 50))
            setPadding(dp(14), dp(8), dp(18), dp(12))
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val backButton = TextView(this).apply {
            text = "‹"
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(247, 244, 235))
            background = roundedBackground(Color.rgb(18, 61, 50), Color.rgb(197, 161, 91), 1)
            contentDescription = "Back"
            setOnClickListener { finish() }
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(12) }
        }
        val heading = TextView(this).apply {
            text = "Nearby Masjids"
            textSize = 22f
            setTextColor(Color.rgb(197, 161, 91))
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(backButton)
        titleRow.addView(heading)
        val subtitle = TextView(this).apply {
            text = "Your location"
            textSize = 13f
            setTextColor(Color.rgb(247, 244, 235))
            setPadding(dp(56), dp(2), 0, 0)
        }
        header.addView(titleRow)
        header.addView(subtitle)
        statusView = TextView(this).apply {
            text = "Waiting for location permission…"
            textSize = 13f
            setTextColor(Color.rgb(38, 51, 46))
            setBackgroundColor(Color.rgb(247, 244, 235))
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        mapView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            // Identify the native app to the OSM tile service instead of sending
            // the generic Android WebView browser User-Agent.
            settings.userAgentString = "YourIslam/2.6.2 (Android; https://www.yourislam.co.uk/) " + settings.userAgentString
            addJavascriptInterface(MapBridge(), "MapHost")
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
            loadDataWithBaseURL("https://www.openstreetmap.org/", mapHtml(), "text/html", "UTF-8", null)
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(18, 61, 50))
        }
        val recenter = Button(this).apply {
            text = "Recenter on me"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.rgb(11, 45, 37))
            background = roundedBackground(Color.rgb(197, 161, 91), Color.rgb(197, 161, 91), 1)
            minHeight = dp(48)
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener {
                if (hasLocationPermission()) {
                    statusView.text = "Finding your current location…"
                    startLocationUpdates()
                    latestLocation?.let { showLocation(it) }
                } else requestLocationPermission()
            }
        }
        val settingsButton = Button(this).apply {
            text = "Location settings"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.rgb(247, 244, 235))
            background = roundedBackground(Color.rgb(18, 61, 50), Color.rgb(197, 161, 91), 1)
            minHeight = dp(48)
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener {
                try { startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } catch (_: Exception) { }
            }
        }
        controls.addView(recenter, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(10) })
        controls.addView(settingsButton)
        root.addView(header)
        root.addView(statusView)
        root.addView(mapView, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(controls)
        setContentView(root)
        if (hasLocationPermission()) startLocationUpdates() else requestLocationPermission()
    }

    private fun roundedBackground(fill: Int, stroke: Int, strokeWidthDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            setCornerRadius(dp(10).toFloat())
            setStroke(dp(strokeWidthDp), stroke)
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun requestLocationPermission() {
        permissionLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (!hasLocationPermission()) {
            requestLocationPermission()
            return
        }
        val enabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (!enabled) {
            statusView.text = "Location is turned off. Enable GPS/location services, then tap Recenter on me."
            return
        }
        statusView.text = "Finding your location…"
        try {
            val providers = locationManager.getProviders(true)
            providers.filter { it == LocationManager.GPS_PROVIDER || it == LocationManager.NETWORK_PROVIDER }
                .forEach { provider ->
                    locationManager.getLastKnownLocation(provider)?.let { candidate ->
                        if (latestLocation == null || candidate.accuracy < latestLocation!!.accuracy) latestLocation = candidate
                    }
                    locationManager.requestLocationUpdates(provider, 2000L, 2f, this)
                }
            latestLocation?.let { showLocation(it) }
        } catch (_: SecurityException) {
            statusView.text = "Location permission is unavailable. Please allow it and try again."
        } catch (_: Exception) {
            statusView.text = "Unable to access location right now. Please try again."
        }
    }

    private fun showLocation(location: Location) {
        latestLocation = location
        val accuracy = location.accuracy.toInt().coerceAtLeast(1)
        statusView.text = String.format(Locale.UK, "Location found · accuracy about %d m", accuracy)
        if (mapReady) {
            val js = "window.showUserLocation(" + location.latitude + "," + location.longitude + "," + accuracy + ");"
            mapView.evaluateJavascript(js, null)
        }
    }

    override fun onLocationChanged(location: Location) = showLocation(location)

    override fun onResume() {
        super.onResume()
        if (::locationManager.isInitialized && hasLocationPermission()) startLocationUpdates()
    }

    override fun onPause() {
        if (::locationManager.isInitialized) {
            try { locationManager.removeUpdates(this) } catch (_: Exception) { }
        }
        super.onPause()
    }

    override fun onDestroy() {
        if (::mapView.isInitialized) {
            mapView.removeJavascriptInterface("MapHost")
            mapView.stopLoading()
            mapView.destroy()
        }
        super.onDestroy()
    }

    inner class MapBridge {
        @JavascriptInterface
        fun onMapReady() {
            runOnUiThread {
                mapReady = true
                latestLocation?.let { showLocation(it) }
            }
        }
    }

    private fun mapHtml(): String = """
<!doctype html>
<html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<style>
html,body,#map{height:100%;width:100%;margin:0;padding:0;background:#F7F4EB}
.leaflet-control-attribution{font-size:10px}
.user-dot{width:16px;height:16px;border-radius:50%;background:#176B55;border:3px solid white;box-shadow:0 1px 7px #333}
</style></head><body><div id="map"></div>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
var map=L.map('map').setView([51.4545,-2.5879],13);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{
 minZoom:0, maxZoom:19, attribution:'&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
}).addTo(map);
var marker=null,accuracyCircle=null;
window.showUserLocation=function(lat,lon,accuracy){
 var point=[lat,lon];
 if(!marker){
  marker=L.marker(point,{icon:L.divIcon({className:'',html:'<div class="user-dot"></div>',iconSize:[22,22],iconAnchor:[11,11]})}).addTo(map).bindPopup('You are here');
  accuracyCircle=L.circle(point,{radius:accuracy,color:'#176B55',weight:1,fillOpacity:.10}).addTo(map);
 }else{
  marker.setLatLng(point); accuracyCircle.setLatLng(point); accuracyCircle.setRadius(accuracy);
 }
 map.setView(point,Math.max(map.getZoom(),15),{animate:true});
};
if(window.MapHost&&window.MapHost.onMapReady) window.MapHost.onMapReady();
</script></body></html>
""".trimIndent()
}
