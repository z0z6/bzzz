package pl.pszczelistraznik.app.data

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

/** Prognoza z Open-Meteo (bez klucza API, dane CC BY 4.0). */
class WeatherRepository(private val prefs: Prefs) {

    suspend fun forecast(lat: Double, lon: Double, allowCache: Boolean = true): Forecast {
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f" +
                "&current=temperature_2m,relative_humidity_2m,is_day,weather_code,wind_speed_10m,wind_gusts_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum," +
                "precipitation_probability_max,snowfall_sum,wind_speed_10m_max,wind_gusts_10m_max" +
                "&timezone=auto&forecast_days=7",
            lat, lon
        )
        return try {
            val text = Http.request(url)
            val f = parse(text, Instant.now())
            prefs.cachedForecastJson = JSONObject()
                .put("t", System.currentTimeMillis()).put("lat", lat).put("lon", lon).put("body", text)
                .toString()
            f
        } catch (e: Exception) {
            if (!allowCache) throw e
            cached(lat, lon) ?: throw e
        }
    }

    /** Ostatnia zapisana prognoza (gdy brak internetu), jeśli dotyczy podobnego miejsca. */
    fun cached(lat: Double, lon: Double): Forecast? = try {
        val c = JSONObject(prefs.cachedForecastJson ?: return null)
        val near = kotlin.math.abs(c.getDouble("lat") - lat) < 0.2 && kotlin.math.abs(c.getDouble("lon") - lon) < 0.2
        if (near) parse(c.getString("body"), Instant.ofEpochMilli(c.getLong("t"))) else null
    } catch (_: Exception) {
        null
    }

    private fun parse(text: String, fetchedAt: Instant): Forecast {
        val o = JSONObject(text)
        val c = o.getJSONObject("current")
        val current = CurrentWeather(
            temperature = c.optDouble("temperature_2m", 0.0),
            humidity = c.optInt("relative_humidity_2m", 0),
            windSpeed = c.optDouble("wind_speed_10m", 0.0),
            windGusts = c.optDouble("wind_gusts_10m", 0.0),
            weatherCode = c.optInt("weather_code", 0),
            isDay = c.optInt("is_day", 1) == 1
        )
        val d = o.getJSONObject("daily")
        val time = d.getJSONArray("time")
        fun arr(name: String) = d.optJSONArray(name)
        val code = arr("weather_code")
        val tMax = arr("temperature_2m_max")
        val tMin = arr("temperature_2m_min")
        val prec = arr("precipitation_sum")
        val prob = arr("precipitation_probability_max")
        val snow = arr("snowfall_sum")
        val wind = arr("wind_speed_10m_max")
        val gust = arr("wind_gusts_10m_max")
        val days = (0 until time.length()).map { i ->
            DailyWeather(
                date = LocalDate.parse(time.getString(i)),
                weatherCode = code?.optInt(i, 0) ?: 0,
                tMax = tMax?.optDouble(i, 0.0) ?: 0.0,
                tMin = tMin?.optDouble(i, 0.0) ?: 0.0,
                precipitation = prec?.optDouble(i, 0.0) ?: 0.0,
                precipitationProbability = prob?.optInt(i, 0) ?: 0,
                snowfallCm = snow?.optDouble(i, 0.0) ?: 0.0,
                windMax = wind?.optDouble(i, 0.0) ?: 0.0,
                gustsMax = gust?.optDouble(i, 0.0) ?: 0.0
            )
        }
        return Forecast(fetchedAt, o.optDouble("latitude"), o.optDouble("longitude"), current, days)
    }
}

/** Opisy kodów pogodowych WMO po polsku. */
object WeatherCodes {
    fun describe(code: Int): String = when (code) {
        0 -> "Bezchmurnie"
        1 -> "Przeważnie pogodnie"
        2 -> "Częściowe zachmurzenie"
        3 -> "Pochmurno"
        45, 48 -> "Mgła"
        51, 53, 55 -> "Mżawka"
        56, 57 -> "Marznąca mżawka"
        61 -> "Słaby deszcz"
        63 -> "Deszcz"
        65 -> "Ulewny deszcz"
        66, 67 -> "Marznący deszcz"
        71 -> "Słaby śnieg"
        73 -> "Śnieg"
        75 -> "Intensywny śnieg"
        77 -> "Ziarna śniegu"
        80, 81 -> "Przelotne opady"
        82 -> "Gwałtowne ulewy"
        85, 86 -> "Przelotny śnieg"
        95 -> "Burza"
        96, 99 -> "Burza z gradem"
        else -> "—"
    }

    enum class Kind { SUN, PARTLY, CLOUD, FOG, RAIN, SNOW, STORM }

    fun kind(code: Int): Kind = when (code) {
        0, 1 -> Kind.SUN
        2 -> Kind.PARTLY
        3 -> Kind.CLOUD
        45, 48 -> Kind.FOG
        in 51..67, in 80..82 -> Kind.RAIN
        in 71..77, 85, 86 -> Kind.SNOW
        in 95..99 -> Kind.STORM
        else -> Kind.CLOUD
    }
}
