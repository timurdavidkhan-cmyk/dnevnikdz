package com.example.data

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.util.Log
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val TAG = "CommuteHelper"

enum class TransportMode(
    val labelRu: String,
    val shortRu: String,
    val mapsTravelMode: String,
    val avgSpeedKmh: Double,
    val waitAndTransferMin: Int
) {
    TRAM("Трамвай", "Трамвай", "transit", 17.5, 7),
    MARSHRUTKA("Маршрутка / Автобус", "Маршрутка", "transit", 21.0, 6),
    METRO("Метро + транспорт", "Метро", "transit", 27.0, 8),
    WALK("Пешком", "Пешком", "walking", 4.6, 0),
    CAR("На машине", "Машина", "driving", 30.0, 3);

    companion object {
        fun fromName(name: String): TransportMode =
            entries.firstOrNull { it.name == name } ?: TRAM
    }
}

data class CommuteSettings(
    val homeLabel: String = "",
    val homeLat: Double? = null,
    val homeLng: Double? = null,
    val schoolName: String = "",
    val schoolAddress: String = "",
    val schoolLat: Double? = null,
    val schoolLng: Double? = null,
    val transportMode: TransportMode = TransportMode.TRAM,
    val prepMinutes: Int = 35,
    val overrideLessonTime: String = ""
)

data class NearbyStop(
    val name: String,
    val kind: String,
    val distanceMeters: Int,
    val lat: Double,
    val lng: Double
)

data class GeoPointResult(
    val lat: Double,
    val lng: Double,
    val displayName: String
)

data class CommutePlan(
    val distanceKm: Double,
    val walkToStopMin: Int,
    val rideMin: Int,
    val walkToSchoolMin: Int,
    val bufferMin: Int,
    val totalCommuteMin: Int,
    val lessonStartTime: String,
    val lessonDayHint: String,
    val leaveHomeTime: String,
    val wakeUpTime: String,
    val wakeHour: Int,
    val wakeMinute: Int,
    val nearbyHomeStops: List<NearbyStop>,
    val nearbySchoolStops: List<NearbyStop>,
    val routeSourceNote: String
)

object CommutePrefsStore {
    private fun prefsName(sessionKey: String): String {
        val safe = sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "doska_dz_commute_$safe"
    }

    fun load(context: Context, sessionKey: String): CommuteSettings {
        val prefs = context.applicationContext.getSharedPreferences(prefsName(sessionKey), Context.MODE_PRIVATE)
        val homeLatRaw = prefs.getString("home_lat", null)?.toDoubleOrNull()
        val homeLngRaw = prefs.getString("home_lng", null)?.toDoubleOrNull()
        val schoolLatRaw = prefs.getString("school_lat", null)?.toDoubleOrNull()
        val schoolLngRaw = prefs.getString("school_lng", null)?.toDoubleOrNull()

        return CommuteSettings(
            homeLabel = prefs.getString("home_label", "").orEmpty(),
            homeLat = homeLatRaw,
            homeLng = homeLngRaw,
            schoolName = prefs.getString("school_name", "").orEmpty(),
            schoolAddress = prefs.getString("school_address", "").orEmpty(),
            schoolLat = schoolLatRaw,
            schoolLng = schoolLngRaw,
            transportMode = TransportMode.fromName(prefs.getString("transport_mode", TransportMode.TRAM.name).orEmpty()),
            prepMinutes = prefs.getInt("prep_minutes", 35).coerceIn(10, 120),
            overrideLessonTime = prefs.getString("override_lesson_time", "").orEmpty()
        )
    }

    fun save(context: Context, sessionKey: String, settings: CommuteSettings) {
        val prefs = context.applicationContext.getSharedPreferences(prefsName(sessionKey), Context.MODE_PRIVATE)
        prefs.edit()
            .putString("home_label", settings.homeLabel)
            .putString("home_lat", settings.homeLat?.toString())
            .putString("home_lng", settings.homeLng?.toString())
            .putString("school_name", settings.schoolName)
            .putString("school_address", settings.schoolAddress)
            .putString("school_lat", settings.schoolLat?.toString())
            .putString("school_lng", settings.schoolLng?.toString())
            .putString("transport_mode", settings.transportMode.name)
            .putInt("prep_minutes", settings.prepMinutes)
            .putString("override_lesson_time", settings.overrideLessonTime)
            .apply()
    }
}

object CommuteHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Location? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val fresh = withTimeoutOrNull(8_000L) {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
            }
            fresh ?: withTimeoutOrNull(3_000L) {
                client.lastLocation.await()
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Missing location permission", se)
            null
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get current location", e)
            null
        }
    }

    suspend fun geocodeAddress(context: Context, query: String): GeoPointResult? = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty() || !Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale("ru", "RU"))
        try {
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<Address>> { cont ->
                    geocoder.getFromLocationName(clean, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(results: MutableList<Address>) {
                            if (cont.isActive) cont.resume(results)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(clean, 1).orEmpty()
            }
            val first = addresses.firstOrNull() ?: return@withContext null
            val label = formatAddress(first).ifBlank { clean }
            GeoPointResult(
                lat = first.latitude,
                lng = first.longitude,
                displayName = label
            )
        } catch (e: Exception) {
            Log.w(TAG, "Geocode failed for '$clean'", e)
            null
        }
    }

    suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext formatCoords(lat, lng)
        val geocoder = Geocoder(context, Locale("ru", "RU"))
        try {
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<Address>> { cont ->
                    geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(results: MutableList<Address>) {
                            if (cont.isActive) cont.resume(results)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1).orEmpty()
            }
            val first = addresses.firstOrNull()
            first?.let(::formatAddress)?.ifBlank { formatCoords(lat, lng) } ?: formatCoords(lat, lng)
        } catch (e: Exception) {
            Log.w(TAG, "Reverse geocode failed", e)
            formatCoords(lat, lng)
        }
    }

    private fun formatAddress(addr: Address): String {
        val parts = listOfNotNull(
            addr.thoroughfare,
            addr.subThoroughfare,
            addr.locality ?: addr.subAdminArea
        ).filter { it.isNotBlank() }
        return if (parts.isNotEmpty()) {
            parts.joinToString(", ")
        } else {
            (0..addr.maxAddressLineIndex).mapNotNull { addr.getAddressLine(it) }.joinToString(", ")
        }
    }

    private fun formatCoords(lat: Double, lng: Double): String =
        String.format(Locale.US, "%.4f, %.4f", lat, lng)

    suspend fun calculateCommutePlan(
        settings: CommuteSettings,
        lessonStartTime: String,
        lessonDayHint: String
    ): CommutePlan? = withContext(Dispatchers.IO) {
        val hLat = settings.homeLat ?: return@withContext null
        val hLng = settings.homeLng ?: return@withContext null
        val sLat = settings.schoolLat ?: return@withContext null
        val sLng = settings.schoolLng ?: return@withContext null

        val lessonMinutes = ScheduleTimeUtils.parseMinutes(lessonStartTime) ?: (8 * 60 + 30)

        val directResults = FloatArray(1)
        Location.distanceBetween(hLat, hLng, sLat, sLng, directResults)
        val straightMeters = directResults[0].toDouble().coerceAtLeast(100.0)

        val osrmRoute = fetchOsrmDistanceAndSeconds(
            startLat = hLat,
            startLng = hLng,
            endLat = sLat,
            endLng = sLng,
            profile = if (settings.transportMode == TransportMode.WALK) "foot" else "driving"
        )

        val roadMeters = osrmRoute?.first ?: (straightMeters * 1.24)
        val distanceKm = ((roadMeters / 1000.0) * 10.0).roundToInt() / 10.0

        val homeStops = if (settings.transportMode in listOf(TransportMode.TRAM, TransportMode.MARSHRUTKA, TransportMode.METRO)) {
            fetchNearbyStops(hLat, hLng, settings.transportMode)
        } else {
            emptyList()
        }
        val schoolStops = if (settings.transportMode in listOf(TransportMode.TRAM, TransportMode.MARSHRUTKA, TransportMode.METRO)) {
            fetchNearbyStops(sLat, sLng, settings.transportMode)
        } else {
            emptyList()
        }

        val walkToStopMin: Int
        val walkToSchoolMin: Int
        val rideMin: Int
        val bufferMin = 5

        when (settings.transportMode) {
            TransportMode.WALK -> {
                walkToStopMin = 0
                walkToSchoolMin = 0
                val osrmWalkMin = osrmRoute?.second?.let { ceil(it / 60.0).toInt() }
                rideMin = (osrmWalkMin ?: ceil((roadMeters / 1000.0) / 4.6 * 60.0).toInt()).coerceAtLeast(3)
            }
            TransportMode.CAR -> {
                walkToStopMin = 2
                walkToSchoolMin = 3
                val osrmDriveMin = osrmRoute?.second?.let { ceil(it / 60.0).toInt() }
                rideMin = ((osrmDriveMin ?: ceil((roadMeters / 1000.0) / 28.0 * 60.0).toInt()) + 2).coerceAtLeast(5)
            }
            TransportMode.TRAM, TransportMode.MARSHRUTKA, TransportMode.METRO -> {
                val nearestHomeStopM = homeStops.firstOrNull()?.distanceMeters ?: 320
                val nearestSchoolStopM = schoolStops.firstOrNull()?.distanceMeters ?: 280
                walkToStopMin = ceil(nearestHomeStopM / 75.0).toInt().coerceIn(2, 18)
                walkToSchoolMin = ceil(nearestSchoolStopM / 75.0).toInt().coerceIn(2, 18)
                val netTransitMeters = (roadMeters - nearestHomeStopM - nearestSchoolStopM).coerceAtLeast(roadMeters * 0.65)
                val inVehicleMin = ceil((netTransitMeters / 1000.0) / settings.transportMode.avgSpeedKmh * 60.0).toInt()
                rideMin = (inVehicleMin + settings.transportMode.waitAndTransferMin).coerceAtLeast(6)
            }
        }

        val totalCommuteMin = (walkToStopMin + rideMin + walkToSchoolMin + bufferMin).coerceAtLeast(8)
        val leaveTotalMin = lessonMinutes - totalCommuteMin
        val wakeTotalMin = leaveTotalMin - settings.prepMinutes

        val wrappedWake = ((wakeTotalMin % 1440) + 1440) % 1440
        val sourceNote = buildString {
            append(if (osrmRoute != null) "По дорожной сети" else "По координатам GPS")
            if (homeStops.isNotEmpty() || schoolStops.isNotEmpty()) {
                append(" • остановки найдены")
            }
        }

        CommutePlan(
            distanceKm = distanceKm,
            walkToStopMin = walkToStopMin,
            rideMin = rideMin,
            walkToSchoolMin = walkToSchoolMin,
            bufferMin = bufferMin,
            totalCommuteMin = totalCommuteMin,
            lessonStartTime = lessonStartTime,
            lessonDayHint = lessonDayHint,
            leaveHomeTime = ScheduleTimeUtils.formatMinutes(leaveTotalMin),
            wakeUpTime = ScheduleTimeUtils.formatMinutes(wakeTotalMin),
            wakeHour = wrappedWake / 60,
            wakeMinute = wrappedWake % 60,
            nearbyHomeStops = homeStops,
            nearbySchoolStops = schoolStops,
            routeSourceNote = sourceNote
        )
    }

    private fun fetchOsrmDistanceAndSeconds(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        profile: String
    ): Pair<Double, Double>? {
        var conn: HttpURLConnection? = null
        return try {
            val urlStr = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/%s/%.6f,%.6f;%.6f,%.6f?overview=false",
                profile,
                startLng,
                startLat,
                endLng,
                endLat
            )
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "DoskaDZ-Android/1.0")
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return null
            val first = routes.optJSONObject(0) ?: return null
            val dist = first.optDouble("distance", -1.0)
            val dur = first.optDouble("duration", -1.0)
            if (dist > 0 && dur > 0) dist to dur else null
        } catch (e: Exception) {
            Log.d(TAG, "OSRM unavailable, using geodetic distance", e)
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchNearbyStops(
        lat: Double,
        lng: Double,
        mode: TransportMode
    ): List<NearbyStop> {
        var conn: HttpURLConnection? = null
        return try {
            val filterClause = when (mode) {
                TransportMode.TRAM -> """node(around:700,$lat,$lng)["railway"="tram_stop"];node(around:700,$lat,$lng)["highway"="bus_stop"];"""
                TransportMode.METRO -> """node(around:1200,$lat,$lng)["station"="subway"];node(around:600,$lat,$lng)["highway"="bus_stop"];"""
                else -> """node(around:650,$lat,$lng)["highway"="bus_stop"];node(around:650,$lat,$lng)["railway"="tram_stop"];"""
            }
            val query = "[out:json][timeout:4];($filterClause);out body 12;"
            val encoded = URLEncoder.encode(query, "UTF-8")
            conn = (URL("https://overpass-api.de/api/interpreter?data=$encoded").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "DoskaDZ-Android/1.0")
            }
            if (conn.responseCode != 200) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val elements = JSONObject(body).optJSONArray("elements") ?: return emptyList()
            val stops = mutableListOf<NearbyStop>()
            val seenNames = mutableSetOf<String>()
            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val sLat = el.optDouble("lat", Double.NaN)
                val sLng = el.optDouble("lon", Double.NaN)
                if (sLat.isNaN() || sLng.isNaN()) continue
                val tags = el.optJSONObject("tags")
                val name = tags?.optString("name").orEmpty().ifBlank { "Остановка" }
                val kind = when {
                    tags?.optString("railway") == "tram_stop" -> "Трамвай"
                    tags?.optString("station") == "subway" -> "Метро"
                    else -> "Автобус / Маршрутка"
                }
                if (!seenNames.add("$kind:$name")) continue
                val distBuf = FloatArray(1)
                Location.distanceBetween(lat, lng, sLat, sLng, distBuf)
                stops.add(
                    NearbyStop(
                        name = name,
                        kind = kind,
                        distanceMeters = distBuf[0].roundToInt(),
                        lat = sLat,
                        lng = sLng
                    )
                )
            }
            stops.sortedBy { it.distanceMeters }.take(4)
        } catch (e: Exception) {
            Log.d(TAG, "Overpass stops lookup skipped", e)
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    fun openGoogleMapsDirections(context: Context, settings: CommuteSettings): Boolean {
        val originParam = if (settings.homeLat != null && settings.homeLng != null) {
            "${settings.homeLat},${settings.homeLng}"
        } else {
            settings.homeLabel.trim()
        }
        val destParam = if (settings.schoolLat != null && settings.schoolLng != null) {
            "${settings.schoolLat},${settings.schoolLng}"
        } else {
            settings.schoolAddress.ifBlank { settings.schoolName }.trim()
        }
        if (destParam.isBlank()) return false

        val uriBuilder = Uri.parse("https://www.google.com/maps/dir/").buildUpon()
            .appendQueryParameter("api", "1")
            .appendQueryParameter("destination", destParam)
            .appendQueryParameter("travelmode", settings.transportMode.mapsTravelMode)
        if (originParam.isNotBlank()) {
            uriBuilder.appendQueryParameter("origin", originParam)
        }
        val uri = uriBuilder.build()

        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(mapsIntent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }

    fun openGoogleMapsNearbyStops(
        context: Context,
        lat: Double?,
        lng: Double?,
        queryText: String
    ): Boolean {
        val encodedQuery = Uri.encode(queryText)
        val geoUri = if (lat != null && lng != null) {
            Uri.parse("geo:$lat,$lng?q=$encodedQuery")
        } else {
            Uri.parse("geo:0,0?q=$encodedQuery")
        }
        val webUri = if (lat != null && lng != null) {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedQuery&center=$lat,$lng")
        } else {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedQuery")
        }
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }

    fun setSystemAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        schoolName: String,
        leaveTime: String
    ): Boolean {
        val label = if (schoolName.isNotBlank()) {
            "Пора в школу ($schoolName) • выход в $leaveTime"
        } else {
            "Пора собираться в школу • выход в $leaveTime"
        }
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
