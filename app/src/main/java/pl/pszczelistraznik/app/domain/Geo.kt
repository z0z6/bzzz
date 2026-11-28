package pl.pszczelistraznik.app.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    private const val EARTH_KM = 6371.0088
    private const val KM_PER_DEG_LAT = 111.32

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * Prywatność: zamiast dokładnego położenia pasieki wysyłamy ŚRODEK kratki
     * o boku [cellKm]. Kratka jest stała (nie losowa), więc kilka zgłoszeń z tej
     * samej pasieki nie pozwala „uśrednić” prawdziwego położenia.
     */
    fun snapToGrid(lat: Double, lon: Double, cellKm: Int): Pair<Double, Double> {
        val latStep = cellKm / KM_PER_DEG_LAT
        val latIdx = floor(lat / latStep)
        val centerLat = (latIdx + 0.5) * latStep
        val lonStep = cellKm / (KM_PER_DEG_LAT * cos(Math.toRadians(centerLat)).coerceAtLeast(0.05))
        val lonIdx = floor(lon / lonStep)
        val centerLon = (lonIdx + 0.5) * lonStep
        return round3(centerLat) to round3(normalizeLon(centerLon))
    }

    /** Promień okręgu rysowanego na mapie – obejmuje całą kratkę. */
    fun displayRadiusMeters(cellKm: Int): Double = cellKm * 1000.0 * 0.75

    fun round3(v: Double): Double = (v * 1000.0).roundToLong() / 1000.0

    private fun normalizeLon(lon: Double): Double {
        var l = lon
        while (l > 180) l -= 360
        while (l < -180) l += 360
        return l
    }

    fun formatKm(km: Double): String = when {
        km < 1 -> "< 1 km"
        km < 10 -> String.format(java.util.Locale("pl", "PL"), "%.1f km", km)
        else -> "${km.roundToLong()} km"
    }

    fun formatCoord(lat: Double, lon: Double): String =
        String.format(java.util.Locale.US, "%.3f°, %.3f°", lat, lon)
}
