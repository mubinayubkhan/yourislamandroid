package co.uk.yourislam.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale

/**
 * Reader for the Garmin POI CSV exported by MuslimsInBritain.
 *
 * This parser is deliberately data-source agnostic: it accepts an InputStream so the
 * directory can be imported by the user, without bundling/re-distributing the CSV.
 */
internal object MosqueDirectoryCsv {
    data class Entry(
        val id: String,
        val latitude: Double,
        val longitude: Double,
        val name: String,
        val address: String,
        val phone: String?,
        val capacity: Int?,
        val womenFacilities: Boolean?,
        val usage: String?,
        val theme: String?,
        val management: String?,
        val placeType: String?,
        val locationAccuracy: String,
        val informationMayBeInaccurate: Boolean
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("id", id)
            put("lat", latitude)
            put("lon", longitude)
            put("name", name)
            put("address", address)
            put("phone", phone ?: "")
            if (capacity != null) put("capacity", capacity)
            if (womenFacilities != null) put("womenFacilities", womenFacilities)
            put("directoryUsage", usage ?: "")
            put("directoryTheme", theme ?: "")
            put("directoryManagement", management ?: "")
            put("directoryPlaceType", placeType ?: "")
            put("locationAccuracy", locationAccuracy)
            put("directoryInfoUncertain", informationMayBeInaccurate)
            put("source", "MuslimsInBritain directory")
        }
    }

    data class ImportResult(val entries: List<Entry>, val rejectedRows: Int)

    fun read(input: InputStream): ImportResult {
        val entries = mutableListOf<Entry>()
        var rejected = 0
        BufferedReader(InputStreamReader(input, java.nio.charset.Charset.forName("windows-1252"))).use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val columns = parseCsvLine(line)
                if (columns.size < 3) { rejected++; return@forEachLine }
                val longitude = columns[0].trim().toDoubleOrNull()
                val latitude = columns[1].trim().toDoubleOrNull()
                if (longitude == null || latitude == null ||
                    !latitude.isFinite() || !longitude.isFinite() ||
                    latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
                    rejected++; return@forEachLine
                }
                val parsed = parseDescription(columns[2], latitude, longitude)
                if (parsed == null) rejected++ else entries.add(parsed)
            }
        }
        return ImportResult(entries.distinctBy { it.id }, rejected)
    }

    private fun parseCsvLine(line: String): List<String> {
        val values = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> {
                    field.append('"'); i++
                }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> {
                    values.add(field.toString()); field.setLength(0)
                }
                else -> field.append(c)
            }
            i++
        }
        values.add(field.toString())
        return values
    }

    private fun parseDescription(raw: String, latitude: Double, longitude: Double): Entry? {
        var text = raw.trim()
        if (text.isEmpty()) return null

        val locationAccuracy = when {
            text.startsWith("*") -> { text = text.drop(1); "Precise (within a few metres)" }
            text.startsWith("?") -> { text = text.drop(1); "Approximate (may be over 100 metres)" }
            else -> "Not specified"
        }

        val open = text.indexOf('[')
        val close = if (open >= 0) text.indexOf(']', open + 1) else -1
        val rawMetadata = if (open >= 0 && close >= 0) text.substring(open + 1, close) else ""
        val uncertain = rawMetadata.startsWith("?")
        val metadata = if (uncertain) rawMetadata.drop(1) else rawMetadata
        val detail = if (open >= 0 && close >= 0)
            (text.substring(0, open) + text.substring(close + 1)).trim()
        else text.trim()

        val capacity = Regex("^\\d+").find(metadata)?.value?.toIntOrNull()
        var remainder = if (capacity != null) metadata.drop(capacity.toString().length) else metadata

        val women: Boolean? = when {
            remainder.startsWith("NoW", true) -> { remainder = remainder.drop(3); false }
            remainder.startsWith("W", true) -> { remainder = remainder.drop(1); true }
            else -> null
        }

        val usage = when {
            remainder.startsWith("Irreg", true) -> { remainder = remainder.drop(5); "Irregular (not all five daily prayers)" }
            remainder.startsWith("NJ", true) -> { remainder = remainder.drop(2); "No Jumu'ah at this location" }
            remainder.startsWith("J", true) -> { remainder = remainder.drop(1); "Jumu'ah only" }
            else -> null
        }
        val placeType = if (remainder.startsWith("multi", true)) {
            remainder = remainder.drop(5)
            "Multi-faith / shared prayer space"
        } else null

        val themeCodes = listOf(
            "Arab" to "Arab mainstream", "Deob" to "Deobandi", "Maud" to "Maudoodi",
            "Salf" to "Salafi", "Shia" to "Shia", "Brel" to "Barelvi",
            "Sufi" to "Sufi", "Qad" to "Qadiani"
        )
        val theme = themeCodes.firstOrNull { remainder.startsWith(it.first, true) }?.let {
            remainder = remainder.drop(it.first.length); it.second
        }

        val managementCodes = listOf(
            "Pkstn" to "Pakistani", "Bangla" to "Bangladeshi", "Bang" to "Bangladeshi",
            "Gujrti" to "Gujarati", "Guje" to "Gujarati", "Stdnt" to "Student-managed",
            "Stud" to "Student-managed", "Tami" to "Tamil", "Turk" to "Turkish",
            "Arab" to "Arab-managed"
        )
        val management = managementCodes.firstOrNull { remainder.startsWith(it.first, true) }?.let { it.second }

        val parts = detail.split(Regex("\\.\\s+")).map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        val name = parts.first().trim()
        val phonePattern = Regex("""(?:\+?44\s?\(?0?\d{2,5}\)?[\s.-]?[\d\s.-]{5,}|0\d{2,5}[\s.-]?[\d\s.-]{5,})""")
        val phone = phonePattern.find(detail)?.value?.trim()
        val addressParts = parts.drop(1).toMutableList()
        if (addressParts.isNotEmpty() && phone != null) {
            val last = addressParts.last()
            if (last.contains(phone)) addressParts[addressParts.lastIndex] = last.replace(phone, "").trim()
        }
        val address = addressParts.filter { it.isNotBlank() }.joinToString(", ")
        val stableId = String.format(Locale.US, "%.6f,%.6f", latitude, longitude)
        return Entry(stableId, latitude, longitude, name, address, phone, capacity, women,
            usage, theme, management, placeType, locationAccuracy, uncertain)
    }
}
