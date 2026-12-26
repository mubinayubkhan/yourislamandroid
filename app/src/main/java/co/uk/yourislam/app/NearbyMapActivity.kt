package co.uk.yourislam.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors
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
import android.widget.Toast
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
    private var recenterPending = false
    private var recenterRequestedAt = 0L
    private var mapReady = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val discoveryExecutor = Executors.newSingleThreadExecutor()
    private var hasLoadedNearbyMasjids = false
    private var latestMasjidPayload = "[]"
    private var searchVisibleAreaAfterMapReady = false

    private val csvPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importDirectoryCsv(uri)
    }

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
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.rgb(18, 61, 50))
            setPadding(dp(12), 0, dp(16), 0)
        }
        val backButton = TextView(this).apply {
            text = "‹  Home"
            textSize = 16f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.rgb(247, 244, 235))
            contentDescription = "Return to Home screen"
            setPadding(dp(4), 0, dp(18), 0)
            setOnClickListener { finish() }
        }
        val heading = TextView(this).apply {
            text = "Masjid Finder"
            textSize = 16f
            setTextColor(Color.rgb(197, 161, 91))
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
        header.addView(backButton)
        header.addView(heading)
        root.addView(header, LinearLayout.LayoutParams(-1, dp(54)))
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
            settings.userAgentString = "YourIslam/2.7.3 (Android; https://www.yourislam.co.uk/) " + settings.userAgentString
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
                    statusView.text = "Getting a fresh location…"
                    recenterPending = true
                    recenterRequestedAt = System.currentTimeMillis()
                    startLocationUpdates()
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
        val importButton = Button(this).apply {
            text = "Import CSV"
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.rgb(247, 244, 235))
            background = roundedBackground(Color.rgb(18, 61, 50), Color.rgb(197, 161, 91), 1)
            minHeight = dp(48)
            setPadding(dp(6), 0, dp(6), 0)
            setOnClickListener { csvPicker.launch(arrayOf("text/*", "application/vnd.ms-excel", "application/octet-stream")) }
        }
        // CSV import is a development/testing utility only. Keep it in debug builds,
        // but do not expose the unlicensed directory importer in release builds.
        if (BuildConfig.DEBUG) {
            controls.addView(importButton, LinearLayout.LayoutParams(0, -2, 0.9f).apply { marginEnd = dp(6) })
        }
        controls.addView(recenter, LinearLayout.LayoutParams(0, -2, if (BuildConfig.DEBUG) 1.1f else 1.6f).apply { marginEnd = dp(6) })
        controls.addView(settingsButton, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(statusView)
        root.addView(mapView, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(controls)
        setContentView(root)
        if (hasLocationPermission()) startLocationUpdates() else requestLocationPermission()
    }

    private fun savedStore() = getSharedPreferences("nearby_masjids", Context.MODE_PRIVATE)

    private fun readDirectoryData(): JSONArray = try {
        openFileInput("mosque_directory.json").bufferedReader().use { JSONArray(it.readText()) }
    } catch (_: Exception) { JSONArray() }

    private fun showDirectoryImportToast(message: String) {
        val toastText = TextView(this).apply {
            text = "✓  $message"
            textSize = 14f
            setTextColor(Color.rgb(247, 232, 184))
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(14), dp(22), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.argb(238, 10, 55, 43))
                setStroke(dp(1), Color.rgb(197, 161, 91))
                cornerRadius = dp(24).toFloat()
            }
            elevation = dp(8).toFloat()
        }
        Toast(this).apply {
            duration = Toast.LENGTH_SHORT
            view = toastText
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, dp(88))
        }.show()
    }

    private fun importDirectoryCsv(uri: android.net.Uri) {
        statusView.text = "Importing mosque directory…"
        discoveryExecutor.execute {
            try {
                val input = contentResolver.openInputStream(uri) ?: throw IllegalStateException("Unable to open selected file")
                val result = MosqueDirectoryCsv.read(input)
                if (result.entries.isEmpty()) throw IllegalStateException("No valid mosque records found")
                val array = JSONArray()
                result.entries.forEach { array.put(it.toJson()) }
                openFileOutput("mosque_directory.json", Context.MODE_PRIVATE).bufferedWriter().use { it.write(array.toString()) }
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    statusView.text = "Imported ${result.entries.size} directory records" +
                        if (result.rejectedRows > 0) " · ${result.rejectedRows} rows skipped" else ""
                    statusView.text = "CSV imported · searching the visible map area…"
                    val importedCount = result.entries.size
                    val skippedCount = result.rejectedRows
                    showDirectoryImportToast(
                        if (skippedCount > 0) "CSV imported · $importedCount records · $skippedCount skipped"
                        else "CSV import successful · $importedCount records"
                    )
                    searchVisibleAreaAfterMapReady = true
                    if (mapReady) {
                        searchVisibleAreaAfterMapReady = false
                        mapView.evaluateJavascript("window.searchCurrentMapArea && window.searchCurrentMapArea();", null)
                    }
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (!isFinishing && !isDestroyed) statusView.text = "CSV import failed: ${error.message ?: "Please check the file"}"
                }
            }
        }
    }

    private fun savedArray(key: String): JSONArray = try { JSONArray(savedStore().getString(key, "[]")) } catch (_: Exception) { JSONArray() }
    private fun saveArray(key: String, value: JSONArray) { savedStore().edit().putString(key, value.toString()).apply() }
    private fun upsertSaved(key: String, item: JSONObject, limit: Int) {
        val old = savedArray(key); val next = JSONArray(); next.put(JSONObject(item.toString()))
        for (i in 0 until old.length()) { val candidate = old.optJSONObject(i) ?: continue; if (candidate.optString("id") != item.optString("id") && next.length() < limit) next.put(candidate) }
        saveArray(key, next)
    }
    private fun removeSaved(key: String, id: String) {
        val old = savedArray(key); val next = JSONArray()
        for (i in 0 until old.length()) { val item = old.optJSONObject(i) ?: continue; if (item.optString("id") != id) next.put(item) }
        saveArray(key, next)
    }
    private fun isFavourite(id: String): Boolean { val a = savedArray("favourites"); for (i in 0 until a.length()) if (a.optJSONObject(i)?.optString("id") == id) return true; return false }
    private fun recordViewed(item: JSONObject) = upsertSaved("recent", item, 20)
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
            var freshestCached: Location? = null
            providers.filter { it == LocationManager.GPS_PROVIDER || it == LocationManager.NETWORK_PROVIDER }
                .forEach { provider ->
                    locationManager.getLastKnownLocation(provider)?.let { candidate ->
                        val ageMs = System.currentTimeMillis() - candidate.time
                        if (ageMs in 0..60000L && (freshestCached == null || candidate.time > freshestCached!!.time)) {
                            freshestCached = candidate
                        }
                    }
                    locationManager.requestLocationUpdates(provider, 1000L, 0f, this)
                }
            if (freshestCached != null) {
                latestLocation = freshestCached
                showLocation(freshestCached!!)
            } else if (latestLocation == null || System.currentTimeMillis() - latestLocation!!.time > 60000L) {
                latestLocation = null
                statusView.text = "Waiting for a fresh GPS fix…"
            }
        } catch (_: SecurityException) {
            statusView.text = "Location permission is unavailable. Please allow it and try again."
        } catch (_: Exception) {
            statusView.text = "Unable to access location right now. Please try again."
        }
    }

    private fun showLocation(location: Location) {
        latestLocation = location
        val accuracy = location.accuracy.toInt().coerceAtLeast(1)
        if (recenterPending && location.time >= recenterRequestedAt) {
            recenterPending = false
            if (mapReady) mapView.evaluateJavascript("window.centerOnUser && window.centerOnUser();", null)
        }
        statusView.text = String.format(Locale.UK, "Location found · accuracy about %d m", accuracy)
        if (mapReady) {
            val js = "window.showUserLocation(" + location.latitude + "," + location.longitude + "," + accuracy + ");"
            mapView.evaluateJavascript(js, null)
        }
        if (!hasLoadedNearbyMasjids) {
            hasLoadedNearbyMasjids = true
            loadNearbyMasjids(location.latitude, location.longitude)
        }
    }

    private fun loadNearbyMasjids(latitude: Double, longitude: Double) {
        statusView.text = "Finding nearby Masjids…"
        discoveryExecutor.execute {
            try {
                val query = "[out:json][timeout:25];(nwr(around:5000,$latitude,$longitude)[\"amenity\"=\"place_of_worship\"][\"religion\"~\"muslim|islam\",i];nwr(around:5000,$latitude,$longitude)[\"amenity\"=\"mosque\"];nwr(around:5000,$latitude,$longitude)[\"building\"=\"mosque\"];);out center tags;"
                val encoded = URLEncoder.encode(query, "UTF-8")
                val connection = URL("https://ovp.dresel.systems/api/interpreter").openConnection() as HttpURLConnection
                val body: String
                try {
                    connection.requestMethod = "POST"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 30000
                    connection.doOutput = true
                    connection.setRequestProperty("User-Agent", "YourIslam/2.7.3 (Android; https://www.yourislam.co.uk/)")
                    connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    connection.setRequestProperty("Accept", "application/json")
                    connection.outputStream.use { it.write(("data=" + encoded).toByteArray(Charsets.UTF_8)) }
                    val code = connection.responseCode
                    if (code !in 200..299) throw IllegalStateException("HTTP $code")
                    body = connection.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    connection.disconnect()
                }
                val parsed = parseMasjids(body, Location("user").apply { this.latitude = latitude; this.longitude = longitude })
                val enriched = mergeDirectoryRecords(parsed) { _, _ ->
                    // Initial nearby load enriches OSM results only. Directory-only pins
                    // are added after an explicit visible-map-area search.
                    false
                }
                val payload = enriched.toString()
                latestMasjidPayload = payload
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    statusView.text = if (enriched.length() == 0) {
                        "No Masjids found in this area. Pan or zoom, then search again."
                    } else {
                        "Found " + enriched.length() + " nearby Masjid" + (if (enriched.length() == 1) "" else "s")
                    }
                    if (mapReady) sendMasjidsToMap(payload)
                }
            } catch (error: Exception) {
                val directoryOnly = mergeDirectoryRecords(JSONArray()) { _, _ -> false }
                val fallbackPayload = directoryOnly.toString()
                latestMasjidPayload = fallbackPayload
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    statusView.text = if (directoryOnly.length() > 0)
                        "Showing ${directoryOnly.length()} imported directory locations · live map search unavailable"
                    else "Couldn't load nearby Masjids. Please tap Search this area to retry."
                    if (mapReady && directoryOnly.length() > 0) sendMasjidsToMap(fallbackPayload)
                    mapView.evaluateJavascript("window.showSearchAreaButton && window.showSearchAreaButton();", null)
                    // Do not automatically retry on every GPS update; the user can retry manually.
                }
            }
        }
    }

    private fun searchVisibleArea(south: Double, west: Double, north: Double, east: Double, centerLat: Double, centerLon: Double) {
        val heightMetres = (north - south) * 111320.0
        val widthMetres = (east - west) * 111320.0 * kotlin.math.cos(Math.toRadians(centerLat))
        val diagonalMetres = kotlin.math.sqrt(heightMetres * heightMetres + widthMetres * widthMetres)
        if (diagonalMetres > 25000.0) {
            statusView.text = "Please zoom in a little before searching this area."
            return
        }
        statusView.text = "Searching this area for Masjids…"
        val userLocationForDistance = latestLocation?.let { Location(it) }
        discoveryExecutor.execute {
            try {
                val box = "$south,$west,$north,$east"
                val query = "[out:json][timeout:25];(nwr($box)[\"amenity\"=\"place_of_worship\"][\"religion\"~\"muslim|islam\",i];nwr($box)[\"amenity\"=\"mosque\"];nwr($box)[\"building\"=\"mosque\"];);out center tags;"
                val encoded = URLEncoder.encode(query, "UTF-8")
                val connection = URL("https://ovp.dresel.systems/api/interpreter").openConnection() as HttpURLConnection
                val body: String
                try {
                    connection.requestMethod = "POST"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 30000
                    connection.doOutput = true
                    connection.setRequestProperty("User-Agent", "YourIslam/2.7.3 (Android; https://www.yourislam.co.uk/)")
                    connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    connection.setRequestProperty("Accept", "application/json")
                    connection.outputStream.use { it.write(("data=" + encoded).toByteArray(Charsets.UTF_8)) }
                    val code = connection.responseCode
                    if (code !in 200..299) throw IllegalStateException("HTTP $code")
                    body = connection.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    connection.disconnect()
                }
                val parsed = parseMasjids(body, userLocationForDistance)
                val enriched = mergeDirectoryRecords(parsed) { lat, lon ->
                    lat in south..north && lon in west..east
                }
                val payload = enriched.toString()
                latestMasjidPayload = payload
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    statusView.text = if (enriched.length() == 0) {
                        "No Masjids found in this area. Try a nearby area."
                    } else {
                        "Found " + enriched.length() + " Masjid" + (if (enriched.length() == 1) "" else "s") + " in this area"
                    }
                    if (mapReady) sendMasjidsToMap(payload)
                }
            } catch (error: Exception) {
                val directoryOnly = mergeDirectoryRecords(JSONArray()) { lat, lon ->
                    lat in south..north && lon in west..east
                }
                val fallbackPayload = directoryOnly.toString()
                latestMasjidPayload = fallbackPayload
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    statusView.text = if (directoryOnly.length() > 0)
                        "Showing ${directoryOnly.length()} imported directory locations · live map search unavailable"
                    else "Search failed. Please try again in a moment."
                    if (mapReady && directoryOnly.length() > 0) sendMasjidsToMap(fallbackPayload)
                    mapView.evaluateJavascript("window.showSearchAreaButton && window.showSearchAreaButton();", null)
                }
            }
        }
    }

    private fun parseMasjids(raw: String, userLocation: Location?): JSONArray {
        val elements = JSONObject(raw).optJSONArray("elements") ?: JSONArray()
        val unique = LinkedHashMap<String, JSONObject>()
        for (i in 0 until elements.length()) {
            val element = elements.optJSONObject(i) ?: continue
            val tags = element.optJSONObject("tags") ?: JSONObject()
            val lat = if (element.has("lat")) element.optDouble("lat", Double.NaN)
                else element.optJSONObject("center")?.optDouble("lat", Double.NaN) ?: Double.NaN
            val lon = if (element.has("lon")) element.optDouble("lon", Double.NaN)
                else element.optJSONObject("center")?.optDouble("lon", Double.NaN) ?: Double.NaN
            if (!lat.isFinite() || !lon.isFinite()) continue
            val target = Location("masjid").apply { latitude = lat; longitude = lon }
            val distance = userLocation?.distanceTo(target)?.toInt()
            val street = tags.optString("addr:street")
            val town = tags.optString("addr:city").ifBlank { tags.optString("addr:town") }
            val address = listOf(street, town).filter { it.isNotBlank() }.distinct().joinToString(", ")
            val id = element.optString("type") + "/" + element.optLong("id")
            unique[id] = JSONObject().apply {
                put("id", id)
                put("name", tags.optString("name").ifBlank { "Unnamed Masjid" })
                put("lat", lat)
                put("lon", lon)
                if (distance != null) put("distance", distance)
                put("address", address)
                put("phone", tags.optString("contact:phone").ifBlank { tags.optString("phone") })
                put("website", tags.optString("contact:website").ifBlank { tags.optString("website") })
                put("openingHours", tags.optString("opening_hours"))
                put("email", tags.optString("contact:email").ifBlank { tags.optString("email") })
                put("capacity", tags.optString("capacity"))
                put("womenFacilities", tags.optString("female").ifBlank { tags.optString("women") })
                put("jumuah", tags.optString("jumuah").ifBlank { tags.optString("jummah") })
                put("dailyPrayers", tags.optString("prayer_times").ifBlank { tags.optString("daily_prayers") })
                put("source", "OpenStreetMap")
            }
        }
        return JSONArray(unique.values.sortedWith(compareBy<JSONObject> { if (it.has("distance")) 0 else 1 }.thenBy { it.optInt("distance") }))
    }

    private fun normaliseMosqueName(value: String): String {
        return value.lowercase(java.util.Locale.UK)
            .replace("&", " and ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\b(masjid|mosque|muslim|islamic|centre|center)\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun mergeDirectoryRecords(osm: JSONArray, includeLocation: (Double, Double) -> Boolean): JSONArray {
        val directory = readDirectoryData()
        if (directory.length() == 0) return osm
        val merged = LinkedHashMap<String, JSONObject>()
        for (i in 0 until osm.length()) {
            val item = osm.optJSONObject(i) ?: continue
            merged[item.optString("id")] = JSONObject(item.toString())
        }
        val usedDirectory = HashSet<Int>()
        for (i in 0 until directory.length()) {
            val record = directory.optJSONObject(i) ?: continue
            val lat = record.optDouble("lat", Double.NaN)
            val lon = record.optDouble("lon", Double.NaN)
            if (!lat.isFinite() || !lon.isFinite()) continue
            // Enrichment searches the complete imported directory, independent of the
            // user's location. The visible-map predicate is only for adding unmatched pins.
            val recordIsInsideVisibleArea = includeLocation(lat, lon)
            val accuracy = record.optString("locationAccuracy")
            // Do not auto-attach an explicitly approximate pin to a different OSM feature.
            // Match by proximity first, but also use a normalised exact name match.
            // OSM and directory coordinates can legitimately differ by several hundred metres.
            val matchLimit = when {
                accuracy.startsWith("Precise") -> 500f
                accuracy == "Not specified" -> 250f
                else -> 0f
            }
            val directoryName = normaliseMosqueName(record.optString("name"))
            var nearest: JSONObject? = null
            var nearestDistance = Float.MAX_VALUE
            var nearestNameMatch = false
            val point = Location("directory").apply { latitude = lat; longitude = lon }
            merged.values.forEach { candidate ->
                val target = Location("osm").apply {
                    latitude = candidate.optDouble("lat")
                    longitude = candidate.optDouble("lon")
                }
                val distance = point.distanceTo(target)
                val nameMatch = directoryName.isNotBlank() &&
                    directoryName == normaliseMosqueName(candidate.optString("name")) &&
                    distance <= 2000f
                val proximityMatch = matchLimit > 0f && distance <= matchLimit
                if ((nameMatch || proximityMatch) &&
                    (nearest == null || (nameMatch && !nearestNameMatch) ||
                        (nameMatch == nearestNameMatch && distance < nearestDistance))) {
                    nearestDistance = distance
                    nearest = candidate
                    nearestNameMatch = nameMatch
                }
            }
            val enriched = nearest
            if (enriched != null) {
                // Preserve populated OSM values; directory data only fills missing fields.
                if (enriched.optString("capacity").isBlank() && record.has("capacity"))
                    enriched.put("capacity", record.optInt("capacity"))
                if ((!enriched.has("womenFacilities") || enriched.isNull("womenFacilities") ||
                        enriched.optString("womenFacilities").isBlank()) && record.has("womenFacilities"))
                    enriched.put("womenFacilities", record.optBoolean("womenFacilities"))
                enriched.put("directoryUsage", record.optString("directoryUsage"))
                enriched.put("directoryTheme", record.optString("directoryTheme"))
                enriched.put("directoryManagement", record.optString("directoryManagement"))
                enriched.put("directoryPlaceType", record.optString("directoryPlaceType"))
                enriched.put("locationAccuracy", record.optString("locationAccuracy"))
                enriched.put("directoryInfoUncertain", record.optBoolean("directoryInfoUncertain"))
                if (record.optString("phone").isNotBlank() && enriched.optString("phone").isBlank())
                    enriched.put("phone", record.optString("phone"))
                if (record.optString("address").isNotBlank() && enriched.optString("address").isBlank())
                    enriched.put("address", record.optString("address"))
                enriched.put("directoryMatched", true)
                enriched.put("directoryMatchedName", record.optString("name"))
                enriched.put("directoryMatchedId", record.optString("id"))
                enriched.put("source", "OpenStreetMap + MuslimsInBritain directory")
                usedDirectory.add(i)
            } else if (recordIsInsideVisibleArea) {
                val copy = JSONObject(record.toString())
                copy.put("id", "mib/" + record.optString("id"))
                copy.put("directoryMatched", false)
                copy.put("directoryOnly", true)
                latestLocation?.let { user ->
                    val target = Location("directory").apply { latitude = lat; longitude = lon }
                    copy.put("distance", user.distanceTo(target).toInt())
                }
                merged[copy.optString("id")] = copy
            }
        }
        // Collapse duplicate map features for the same named mosque when their
        // coordinates are effectively identical. Keep the richer OSM-backed entry.
        val unique = mutableListOf<JSONObject>()
        merged.values.forEach { candidate ->
            val name = normaliseMosqueName(candidate.optString("name"))
            val lat = candidate.optDouble("lat", Double.NaN)
            val lon = candidate.optDouble("lon", Double.NaN)
            val point = Location("dedupe").apply { latitude = lat; longitude = lon }
            val duplicateIndex = unique.indexOfFirst { existing ->
                val existingName = normaliseMosqueName(existing.optString("name"))
                if (name.isBlank() || name != existingName) false else {
                    val other = Location("dedupe").apply {
                        latitude = existing.optDouble("lat")
                        longitude = existing.optDouble("lon")
                    }
                    point.distanceTo(other) <= 75f
                }
            }
            if (duplicateIndex < 0) unique.add(candidate)
            else {
                val existing = unique[duplicateIndex]
                val candidateScore = listOf("phone", "website", "capacity", "address").count { candidate.optString(it).isNotBlank() } +
                    (if (candidate.optBoolean("directoryMatched")) 2 else 0)
                val existingScore = listOf("phone", "website", "capacity", "address").count { existing.optString(it).isNotBlank() } +
                    (if (existing.optBoolean("directoryMatched")) 2 else 0)
                candidate.keys().forEach { key ->
                    val current = existing.opt(key)
                    val missing = current == null || current == JSONObject.NULL ||
                        (current is String && current.isBlank())
                    if (missing && candidate.opt(key) != null && candidate.opt(key) != JSONObject.NULL) {
                        existing.put(key, candidate.opt(key))
                    }
                }
                if (candidateScore > existingScore && existing.optString("id").startsWith("mib/")) {
                    existing.put("id", candidate.optString("id"))
                    existing.put("source", candidate.optString("source", existing.optString("source")))
                }
            }
        }
        val result = JSONArray()
        unique.forEach { result.put(it) }
        return result
    }

    private fun sendMasjidsToMap(payload: String) {
        mapView.evaluateJavascript("window.showNearbyMasjids(JSON.parse(" + JSONObject.quote(payload) + "));", null)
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
        discoveryExecutor.shutdownNow()
        super.onDestroy()
    }

    inner class MapBridge {
        @JavascriptInterface
        fun getSavedData(): String = JSONObject().apply { put("favourites", savedArray("favourites")); put("recent", savedArray("recent")) }.toString()
        @JavascriptInterface
        fun toggleFavourite(itemJson: String): Boolean { val item=JSONObject(itemJson); val id=item.optString("id"); if(id.isBlank()) return false; if(isFavourite(id)) removeSaved("favourites",id) else upsertSaved("favourites",item,500); return isFavourite(id) }
        @JavascriptInterface
        fun recordViewed(itemJson: String) { try { recordViewed(JSONObject(itemJson)) } catch (_: Exception) { } }
        @JavascriptInterface
        fun navigateTo(latitude: Double, longitude: Double, label: String) {
            runOnUiThread {
                val uri = android.net.Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(" + label.replace(")", "") + ")")
                val intent = Intent(Intent.ACTION_VIEW, uri)
                try {
                    startActivity(intent)
                } catch (_: Exception) {
                    val webUri = android.net.Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
                    startActivity(Intent(Intent.ACTION_VIEW, webUri))
                }
            }
        }

        @JavascriptInterface
        fun callPhone(number: String) {
            runOnUiThread {
                val intent = Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + number))
                try { startActivity(intent) } catch (_: Exception) { }
            }
        }

        @JavascriptInterface
        fun openWebsite(address: String) {
            runOnUiThread {
                val safe = address.trim()
                if (safe.startsWith("https://") || safe.startsWith("http://")) {
                    try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(safe))) } catch (_: Exception) { }
                }
            }
        }

        @JavascriptInterface
        fun searchArea(south: Double, west: Double, north: Double, east: Double, centerLat: Double, centerLon: Double) {
            runOnUiThread {
                searchVisibleArea(south, west, north, east, centerLat, centerLon)
            }
        }

        @JavascriptInterface
        fun onMapReady() {
            runOnUiThread {
                mapReady = true
                latestLocation?.let { showLocation(it) }
                if (latestMasjidPayload != "[]") sendMasjidsToMap(latestMasjidPayload)
                if (searchVisibleAreaAfterMapReady) {
                    searchVisibleAreaAfterMapReady = false
                    mapView.evaluateJavascript("window.searchCurrentMapArea && window.searchCurrentMapArea();", null)
                }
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
#location-search{position:absolute;z-index:1003;top:14px;left:14px;right:132px;font-family:Arial,sans-serif}
#location-search-bar{height:46px;display:flex;align-items:center;gap:8px;padding:0 12px;background:#FFFEFA;border:1px solid #C5A15B;border-radius:13px;box-shadow:0 2px 8px #0004;box-sizing:border-box}
#location-search-icon{font-size:17px;color:#176B55;flex:0 0 auto}
#location-search-input{min-width:0;flex:1;border:0;outline:0;background:transparent;color:#123D32;font-size:14px}
#location-search-input::placeholder{color:#78847D}
#location-search-clear{display:none;border:0;background:transparent;color:#53645C;font-size:23px;line-height:1;padding:3px 0 5px 7px}
#location-suggestions{display:none;margin-top:6px;background:#FFFEFA;border:1px solid #D7C28F;border-radius:12px;overflow:hidden;box-shadow:0 3px 12px #0004;max-height:240px;overflow-y:auto}
.location-suggestion{display:block;width:100%;padding:12px;text-align:left;border:0;border-bottom:1px solid #E7E5DC;background:#FFFEFA;color:#123D32;font-size:13px;line-height:1.35}
.location-suggestion:last-child{border-bottom:0}
.location-suggestion:active{background:#E8F0EB}
.location-search-message{padding:12px;color:#68756F;font-size:13px}
body.list-mode #location-search{display:none}
@media(max-width:360px){#location-search{right:122px}#location-search-bar{padding:0 8px}#location-search-input{font-size:13px}}
#view-switch{position:absolute;z-index:1001;top:14px;right:14px;display:flex;overflow:hidden;border:1px solid #C5A15B;border-radius:22px;background:#123D32;box-shadow:0 2px 8px #0004}
body.list-mode #view-switch{top:0;left:0;right:0;width:100%;height:58px;box-sizing:border-box;display:flex;align-items:center;justify-content:flex-end;padding:8px 14px;background:#F7F4EB;border:0;border-radius:0;box-shadow:none;overflow:visible}
body.list-mode #view-switch .view-tab{background:#123D32;border:1px solid #C5A15B}
body.list-mode #view-switch .view-tab:first-child{border-radius:20px 0 0 20px}
body.list-mode #view-switch .view-tab:last-child{border-radius:0 20px 20px 0}
body.list-mode #view-switch .view-tab.active{background:#C5A15B;color:#0B2D25}
.view-tab{border:0;background:transparent;color:#F7F4EB;font-size:13px;font-weight:600;padding:9px 15px}
.view-tab.active{background:#C5A15B;color:#0B2D25}
#masjid-list{display:none;position:absolute;inset:0;z-index:900;background:#F7F4EB;overflow-y:auto;padding:58px 12px 12px;box-sizing:border-box}
.masjid-row{background:#FFFEFA;border:1px solid #E4E8E2;border-radius:12px;padding:13px;margin-bottom:9px;box-shadow:0 1px 3px #0001}
.masjid-row:active{background:#E8F0EB}
.masjid-row-top{display:flex;align-items:center;gap:8px}
.masjid-row-top .masjid-name{flex:1}
.masjid-fav{border:1px solid #C5A15B;border-radius:50%;background:#123D32;color:#C5A15B;padding:0;width:42px;height:42px;font-size:20px;display:flex;align-items:center;justify-content:center;box-shadow:0 2px 5px #0002}
.masjid-name{font-size:15px;font-weight:700;color:#123D32;margin-bottom:5px}
.masjid-meta{font-size:13px;color:#68756F;line-height:1.4}
.masjid-distance{font-size:13px;color:#68756F;margin-top:5px}
.masjid-empty{padding:24px 12px;text-align:center;color:#68756F;font-size:14px}
.leaflet-popup-content{margin:13px 15px;min-width:190px}
.yi-popup-actions{display:flex;flex-wrap:wrap;gap:7px;margin-top:10px}
.yi-popup-action{appearance:none;-webkit-appearance:none;border:1px solid #C5A15B;border-radius:9px;background:#123D32;color:#F7F4EB;font-size:13px;font-weight:600;padding:9px 12px;min-height:38px;box-shadow:0 1px 2px #0002}
.yi-popup-action:active{background:#0B2D25}
.yi-popup-action-primary{background:#C5A15B;color:#0B2D25;border-color:#C5A15B;flex:1 1 100%}
.yi-popup-action-primary:active{background:#B38F4D}
.user-dot{width:16px;height:16px;border-radius:50%;background:#176B55;border:3px solid white;box-shadow:0 1px 7px #333}
#saved-subtabs{display:flex;gap:7px;margin:0 0 8px;padding:8px 0 10px;background:#F7F4EB;border-radius:0;position:sticky;top:0;z-index:1002;box-sizing:border-box}
.saved-subtab{flex:1;border:1px solid #C5A15B;border-radius:20px;background:#123D32;color:#F7F4EB;font-size:13px;font-weight:700;padding:10px 5px;box-shadow:0 2px 5px #0002}
.saved-subtab.active{background:#C5A15B;color:#0B2D25;border-color:#C5A15B}
#search-area{display:block;position:absolute;z-index:1002;bottom:18px;top:auto;left:50%;transform:translateX(-50%);border:1px solid #C5A15B;border-radius:22px;background:#123D32;color:#F7F4EB;font-size:14px;font-weight:600;padding:11px 18px;box-shadow:0 2px 8px #0005;white-space:nowrap}
#search-area:active{background:#0B2D25}
#masjid-sheet{display:none;position:absolute;z-index:1200;left:0;right:0;bottom:0;max-height:72%;overflow-y:auto;box-sizing:border-box;padding:9px 18px calc(18px + env(safe-area-inset-bottom));background:#002d23;color:#f7f4eb;border:1px solid #c5a15b;border-bottom:0;border-radius:28px 28px 0 0;box-shadow:0 -8px 30px #0007;font-family:Arial,sans-serif}
#masjid-sheet:before{content:'';display:block;width:54px;height:6px;border-radius:9px;background:#aebeb6;margin:0 auto 17px}
.sheet-close{position:absolute;right:16px;top:13px;width:42px;height:42px;border:1px solid #315b4e;border-radius:50%;background:#103e32;color:#fff;font-size:27px}
.sheet-head{display:flex;gap:14px;align-items:center;padding:12px 38px 18px 0;border-bottom:1px solid #42675b}
.sheet-mosque-icon{width:82px;height:82px;flex:0 0 82px;border:2px solid #d7b96e;border-radius:17px;display:flex;align-items:center;justify-content:center;background:#073a2c;font-size:43px}
.sheet-title{font-family:Georgia,serif;font-size:25px;font-weight:bold;line-height:1.15;color:#f4e6bc;margin-bottom:8px}
.sheet-address{font-size:15px;line-height:1.35;color:#f4f4ed}
.sheet-distance{display:inline-block;margin-top:8px;padding:6px 10px;border-radius:18px;background:#104638;border:1px solid #315b4e;font-size:13px}
.sheet-badges{display:grid;grid-template-columns:1fr 1fr;gap:9px;padding:14px 0}
.sheet-badge{border:1px solid #8e8051;border-radius:13px;padding:10px 8px;color:#f7f1df;font-weight:700;font-size:14px;text-align:center;background:#07372b}
.sheet-badge small{display:block;font-weight:400;color:#c7c9bd;margin-top:4px}
.sheet-info{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:13px 2px;border-bottom:1px solid #315b4e;font-size:14px}
.sheet-info strong{font-weight:600}.sheet-info span{color:#c6c9c2;text-align:right}
.sheet-actions{display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px;padding:18px 0 12px}
.sheet-action{min-width:0;border:1px solid #d7b96e;border-radius:13px;background:transparent;color:#f7f4eb;font-size:14px;font-weight:700;padding:13px 4px}
.sheet-action.primary{background:#e6bd61;color:#062d23}
.sheet-action:disabled{opacity:.42}
.sheet-source{border:1px solid #315b4e;background:#064333;border-radius:15px;padding:12px;font-size:12px;color:#e5e8df;margin-top:5px}
@media(max-width:380px){.sheet-title{font-size:21px}.sheet-mosque-icon{width:68px;height:68px;flex-basis:68px}.sheet-action{font-size:12px}}
</style></head><body><div id="map"></div><div id="masjid-sheet" role="dialog" aria-modal="false"><button id="sheet-close" class="sheet-close" type="button" aria-label="Close">×</button><div id="sheet-content"></div></div><div id="location-search"><div id="location-search-bar"><span id="location-search-icon">⌕</span><input id="location-search-input" type="search" autocomplete="off" autocapitalize="words" placeholder="Search city or postcode" aria-label="Search for a city, town or postcode"><button id="location-search-clear" type="button" aria-label="Clear search">×</button></div><div id="location-suggestions" role="listbox"></div></div><div id="view-switch"><button id="map-tab" class="view-tab active" type="button">Map</button><button id="list-tab" class="view-tab" type="button">List</button></div><div id="masjid-list"></div><button id="search-area" type="button">Search this area</button>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
var map=L.map('map').setView([51.4545,-2.5879],13);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{
 minZoom:0, maxZoom:19, attribution:'&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
}).addTo(map);
var marker=null,accuracyCircle=null,masjidLayer=L.layerGroup().addTo(map);
var locationInput=document.getElementById('location-search-input');
var locationClear=document.getElementById('location-search-clear');
var locationSuggestions=document.getElementById('location-suggestions');
var locationDebounce=null,locationRequest=0;
function hideLocationSuggestions(){locationSuggestions.style.display='none';locationSuggestions.innerHTML='';}
function showLocationMessage(message){locationSuggestions.innerHTML='';var row=document.createElement('div');row.className='location-search-message';row.textContent=message;locationSuggestions.appendChild(row);locationSuggestions.style.display='block';}
function chooseLocation(place){
 var lat=parseFloat(place.lat),lon=parseFloat(place.lon);
 if(!isFinite(lat)||!isFinite(lon))return;
 locationInput.value=(place.name||place.display_name||'').split(',')[0];
 locationClear.style.display='block';hideLocationSuggestions();
 map.flyTo([lat,lon],Math.max(map.getZoom(),13),{animate:true,duration:1.1});
}
function searchLocations(query){
 var requestId=++locationRequest;
 showLocationMessage('Searching locations…');
 fetch('https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=5&q='+encodeURIComponent(query),{headers:{'Accept':'application/json','Accept-Language':'en-GB'}})
 .then(function(response){if(!response.ok)throw new Error('Search unavailable');return response.json();})
 .then(function(results){
  if(requestId!==locationRequest)return;
  locationSuggestions.innerHTML='';
  if(!results.length){showLocationMessage('No matching places found. Try another name or postcode.');return;}
  results.forEach(function(place){
   var button=document.createElement('button');button.type='button';button.className='location-suggestion';button.setAttribute('role','option');
   button.textContent=place.display_name||place.name||'Unnamed location';
   button.addEventListener('click',function(){chooseLocation(place);});
   locationSuggestions.appendChild(button);
  });
  locationSuggestions.style.display='block';
 })
 .catch(function(){if(requestId===locationRequest)showLocationMessage('Could not search right now. Please try again.');});
}
locationInput.addEventListener('input',function(){
 var query=locationInput.value.trim();locationClear.style.display=query?'block':'none';
 clearTimeout(locationDebounce);locationRequest++;
 if(query.length<2){hideLocationSuggestions();return;}
 locationDebounce=setTimeout(function(){searchLocations(query);},450);
});
locationInput.addEventListener('keydown',function(event){
 if(event.key==='Escape'){hideLocationSuggestions();locationInput.blur();}
 if(event.key==='Enter'){
  event.preventDefault();
  var first=locationSuggestions.querySelector('.location-suggestion');
  if(first)first.click();else if(locationInput.value.trim().length>=2)searchLocations(locationInput.value.trim());
 }
});
locationClear.addEventListener('click',function(){
 locationInput.value='';locationClear.style.display='none';locationRequest++;clearTimeout(locationDebounce);hideLocationSuggestions();locationInput.focus();
});
document.addEventListener('click',function(event){if(!document.getElementById('location-search').contains(event.target))hideLocationSuggestions();});
var searchButton=document.getElementById('search-area');
var listPanel=document.getElementById('masjid-list');
var mapTab=document.getElementById('map-tab'),listTab=document.getElementById('list-tab');
var currentMasjids=[],masjidMarkers={},savedData={favourites:[],recent:[]},currentMode='map',savedMode='favourites';
function setViewMode(mode){
 currentMode=mode;
 var isList=mode==='list';
 document.body.classList.toggle('list-mode',isList);
 document.getElementById('map').style.display=isList?'none':'block';
 listPanel.style.display=isList?'block':'none';
 mapTab.classList.toggle('active',!isList);listTab.classList.toggle('active',isList);
 if(isList){searchButton.style.display='none';renderSavedList();}
 else{searchButton.style.display='block';setTimeout(function(){map.invalidateSize();},80);}
}
mapTab.addEventListener('click',function(){setViewMode('map');});
listTab.addEventListener('click',function(){setViewMode('list');});
function distanceLabel(item){
 if(item.distance===undefined||item.distance===null)return '';
 return item.distance<1000?item.distance+' m from you':(item.distance/1000).toFixed(1)+' km from you';
}
function isFavourite(id){return savedData.favourites.some(function(x){return x.id===id;});}
function renderSavedList(){
 listPanel.innerHTML='';
 var tabs=document.createElement('div');tabs.id='saved-subtabs';
 [['favourites','Favourites'],['history','History'],['nearby','Nearby']].forEach(function(entry){
  var tab=document.createElement('button');tab.type='button';tab.className='saved-subtab'+(savedMode===entry[0]?' active':'');tab.textContent=entry[1];
  tab.addEventListener('click',function(){savedMode=entry[0];renderSavedList();});tabs.appendChild(tab);
 });
 listPanel.appendChild(tabs);
 var content=document.createElement('div');listPanel.appendChild(content);
 var items=savedMode==='favourites'?savedData.favourites:(savedMode==='history'?savedData.recent:currentMasjids);
 var emptyText=savedMode==='favourites'?'No favourites yet. Tap the heart on a mosque to save it.':(savedMode==='history'?'No recently viewed Masjids yet. Open a mosque on the map to add it here.':'No nearby Masjids yet. Return to the map and search this area.');
 renderMasjidRows(content,items,emptyText);
}
function renderMasjidList(items){listPanel.innerHTML='';renderMasjidRows(listPanel,items,'No mapped Masjids found. Return to the map and search another area.');}
function renderMasjidRows(container,items,emptyText){
 if(!items.length){var empty=document.createElement('div');empty.className='masjid-empty';empty.textContent=emptyText;container.appendChild(empty);return;}
 items.forEach(function(item){
  var row=document.createElement('div');row.className='masjid-row';
  var top=document.createElement('div');top.className='masjid-row-top';var name=document.createElement('div');name.className='masjid-name';name.textContent=item.name;top.appendChild(name);var heart=document.createElement('button');heart.className='masjid-fav';heart.textContent=isFavourite(item.id)?'♥':'♡';heart.setAttribute('aria-label','Toggle favourite');heart.addEventListener('click',function(ev){ev.stopPropagation();toggleFavourite(item);});top.appendChild(heart);row.appendChild(top);
  if(item.address){var address=document.createElement('div');address.className='masjid-meta';address.textContent=item.address;row.appendChild(address);}
  var distance=distanceLabel(item);if(distance){var dist=document.createElement('div');dist.className='masjid-distance';dist.textContent=distance;row.appendChild(dist);}
  row.addEventListener('click',function(){setViewMode('map');var pin=masjidMarkers[item.id];if(pin){map.setView(pin.getLatLng(),Math.max(map.getZoom(),16),{animate:true});setTimeout(function(){pin.openPopup();},250);}});
  container.appendChild(row);
 });
}
function safeText(value,fallback){return value&&String(value).trim()?String(value):fallback;}
function showMasjidSheet(item){
 var sheet=document.getElementById('masjid-sheet'),content=document.getElementById('sheet-content');
 var distance=item.distance===undefined?'':(item.distance<1000?item.distance+' m away':(item.distance/1000).toFixed(1)+' km away');
 var address=safeText(item.address,'Address not provided');
 var phone=safeText(item.phone,'Not provided');
 var capacity=item.capacity!==undefined&&item.capacity!==null&&String(item.capacity).trim()!==''?String(item.capacity).trim()+' people':'Not provided';
 var women=typeof item.womenFacilities==='boolean'?(item.womenFacilities?'Yes':'No'):safeText(item.womenFacilities,'Not provided');
 var usage=item.directoryUsage||'';
 var jumuah=safeText(item.jumuah,usage.indexOf('No Jumu')===0?'No':(usage.indexOf('Jumu’ah only')===0||usage.indexOf("Jumu'ah only")===0?'Yes · Jumu’ah only':'Not specified'));
 var daily=safeText(item.dailyPrayers,usage.indexOf('Irregular')===0?'Irregular':((usage.indexOf('Jumu’ah only')===0||usage.indexOf("Jumu'ah only")===0)?'No · Jumu’ah only':'Not specified'));
 var theme=safeText(item.directoryTheme,'Not provided');
 var management=safeText(item.directoryManagement,'Not provided');
 var placeType=safeText(item.directoryPlaceType,'');
 var locationAccuracy=safeText(item.locationAccuracy,'');

 content.innerHTML='';
 var head=document.createElement('div');head.className='sheet-head';
 var icon=document.createElement('div');icon.className='sheet-mosque-icon';icon.textContent='🕌';head.appendChild(icon);
 var details=document.createElement('div');details.style.minWidth='0';
 var title=document.createElement('div');title.className='sheet-title';title.textContent=safeText(item.name,'Masjid');details.appendChild(title);
 var addr=document.createElement('div');addr.className='sheet-address';addr.textContent='📍 '+address;details.appendChild(addr);
 if(distance){var dist=document.createElement('div');dist.className='sheet-distance';dist.textContent='➤ '+distance;details.appendChild(dist);}
 head.appendChild(details);content.appendChild(head);
 var badges=document.createElement('div');badges.className='sheet-badges';
 [['Jumu’ah prayer',jumuah],['Five daily prayers',daily]].forEach(function(entry){var badge=document.createElement('div');badge.className='sheet-badge';badge.textContent=entry[0];var small=document.createElement('small');small.textContent=entry[1];badge.appendChild(small);badges.appendChild(badge);});
 content.appendChild(badges);
 [['Women’s facilities',women],['Capacity',capacity],['Phone',phone],['Theme',theme],['Management',management]].forEach(function(entry){if(entry[1]==='Not provided'&&entry[0]!=='Women’s facilities'&&entry[0]!=='Capacity'&&entry[0]!=='Phone')return;var row=document.createElement('div');row.className='sheet-info';var label=document.createElement('strong');label.textContent=entry[0];var value=document.createElement('span');value.textContent=entry[1];row.appendChild(label);row.appendChild(value);content.appendChild(row);});
 if(placeType){var row=document.createElement('div');row.className='sheet-info';var label=document.createElement('strong');label.textContent='Location type';var value=document.createElement('span');value.textContent=placeType;row.appendChild(label);row.appendChild(value);content.appendChild(row);}
 if(locationAccuracy){var row=document.createElement('div');row.className='sheet-info';var label=document.createElement('strong');label.textContent='Location accuracy';var value=document.createElement('span');value.textContent=locationAccuracy;row.appendChild(label);row.appendChild(value);content.appendChild(row);}
 if(item.directoryInfoUncertain){var note=document.createElement('div');note.className='sheet-source';note.textContent='Directory note: some information in this listing may be inaccurate.';content.appendChild(note);}

 var actions=document.createElement('div');actions.className='sheet-actions';
 var call=document.createElement('button');call.className='sheet-action';call.textContent='☎ Call';call.disabled=!item.phone;call.onclick=function(){if(window.MapHost)window.MapHost.callPhone(item.phone);};
 var website=document.createElement('button');website.className='sheet-action';website.textContent='◎ Website';website.disabled=!item.website;website.onclick=function(){if(window.MapHost)window.MapHost.openWebsite(item.website);};
 var nav=document.createElement('button');nav.className='sheet-action primary';nav.textContent='➤ Navigate';nav.onclick=function(){if(window.MapHost)window.MapHost.navigateTo(item.lat,item.lon,item.name);};
 actions.appendChild(call);actions.appendChild(website);actions.appendChild(nav);content.appendChild(actions);
 var source=document.createElement('div');source.className='sheet-source';source.textContent='ⓘ  Data source: '+safeText(item.source,'OpenStreetMap');content.appendChild(source);
 sheet.style.display='block';
 if(window.MapHost){window.MapHost.recordViewed(JSON.stringify(item));refreshSavedData();if(currentMode==='list'&&savedMode==='history')renderSavedList();}
}
document.getElementById('sheet-close').addEventListener('click',function(){document.getElementById('masjid-sheet').style.display='none';});
function toggleFavourite(item){if(window.MapHost){var result=window.MapHost.toggleFavourite(JSON.stringify(item));if(result){savedData.favourites=savedData.favourites.filter(function(x){return x.id!==item.id;});savedData.favourites.unshift(item);}else{savedData.favourites=savedData.favourites.filter(function(x){return x.id!==item.id;});}if(currentMode==='list')renderSavedList();}}
function refreshSavedData(){try{savedData=JSON.parse(window.MapHost.getSavedData());}catch(e){savedData={favourites:[],recent:[]};}}

window.showSearchAreaButton=function(){if(currentMode==='map')searchButton.style.display='block';};
window.searchCurrentMapArea=function(){
 if(currentMode!=='map')setViewMode('map');
 var bounds=map.getBounds(),center=map.getCenter();
 searchButton.style.display='none';
 if(window.MapHost&&window.MapHost.searchArea){
  window.MapHost.searchArea(bounds.getSouth(),bounds.getWest(),bounds.getNorth(),bounds.getEast(),center.lat,center.lng);
 }
};
searchButton.style.display='block';
var mapChangedByUser=false;
map.on('dragstart zoomstart',function(){mapChangedByUser=true;});
map.on('moveend zoomend',function(){
 if(currentMode==='map') searchButton.style.display='block';
});
searchButton.addEventListener('click',function(){
 var bounds=map.getBounds(),center=map.getCenter();
 searchButton.style.display='none';
 if(window.MapHost&&window.MapHost.searchArea){
  window.MapHost.searchArea(bounds.getSouth(),bounds.getWest(),bounds.getNorth(),bounds.getEast(),center.lat,center.lng);
 }
 mapChangedByUser=false;
});
window.showUserLocation=function(lat,lon,accuracy){
 var point=[lat,lon];
 if(!marker){
  marker=L.marker(point,{icon:L.divIcon({className:'',html:'<div class="user-dot"></div>',iconSize:[22,22],iconAnchor:[11,11]})}).addTo(map).bindPopup('You are here');
  accuracyCircle=L.circle(point,{radius:accuracy,color:'#176B55',weight:1,fillOpacity:.10}).addTo(map);
 }else{
  marker.setLatLng(point); accuracyCircle.setLatLng(point); accuracyCircle.setRadius(accuracy);
 }
 if(!window.__yiInitialCenterDone){
  map.setView(point,Math.max(map.getZoom(),15),{animate:true});
  window.__yiInitialCenterDone=true;
 }
};
window.centerOnUser=function(){
 if(marker){map.setView(marker.getLatLng(),Math.max(map.getZoom(),15),{animate:true});}
};
window.showNearbyMasjids=function(items){
 currentMasjids=items||[];masjidMarkers={};if(currentMode==='list'&&savedMode==='nearby')renderSavedList();
 masjidLayer.clearLayers();
 items.forEach(function(item){
  var icon=L.divIcon({className:'',html:'<div style="width:30px;height:30px;border-radius:50% 50% 50% 0;transform:rotate(-45deg);background:#123D32;border:2px solid #C5A15B;box-shadow:0 2px 5px #555;display:flex;align-items:center;justify-content:center"><span style="transform:rotate(45deg);font-size:16px">🕌</span></div>',iconSize:[34,34],iconAnchor:[17,30]});
  var pin=L.marker([item.lat,item.lon],{icon:icon}).addTo(masjidLayer);
  masjidMarkers[item.id]=pin;
  pin.on('click',function(){showMasjidSheet(item);});
 });
};
refreshSavedData();
if(window.MapHost&&window.MapHost.onMapReady) window.MapHost.onMapReady();
</script></body></html>
""".trimIndent()
}
