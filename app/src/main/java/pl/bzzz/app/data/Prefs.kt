package pl.bzzz.app.data

import android.content.Context
import android.content.SharedPreferences
import pl.bzzz.app.BuildConfig
import java.util.UUID

/** Proste ustawienia w SharedPreferences – dostępne także z workera w tle. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("bee_prefs", Context.MODE_PRIVATE)

    fun load(): Settings = Settings(
        apiaryName = sp.getString(K_NAME, null) ?: "Moja pasieka",
        apiaryLat = sp.getString(K_LAT, null)?.toDoubleOrNull(),
        apiaryLon = sp.getString(K_LON, null)?.toDoubleOrNull(),
        alertRadiusKm = sp.getInt(K_RADIUS, 25),
        precisionKm = sp.getInt(K_PRECISION, 5),
        historyDays = sp.getInt(K_HISTORY, 90),
        notifyWeather = sp.getBoolean(K_N_WEATHER, true),
        notifyOutbreaks = sp.getBoolean(K_N_OUTBREAK, true),
        serverUrl = sp.getString(K_URL, null) ?: "",
        serverKey = sp.getString(K_KEY, null) ?: "",
        soundWeather = sp.getString(K_S_WEATHER, null) ?: "chime",
        soundOutbreak = sp.getString(K_S_OUTBREAK, null) ?: "buzz",
        aiProvider = sp.getString(K_AI_PROVIDER, null) ?: "claude",
        aiKey = sp.getString(K_AI_KEY, null) ?: "",
        aiModel = sp.getString(K_AI_MODEL, null) ?: ""
    )

    fun save(s: Settings) {
        sp.edit().apply {
            putString(K_NAME, s.apiaryName)
            if (s.apiaryLat != null && s.apiaryLon != null) {
                putString(K_LAT, s.apiaryLat.toString())
                putString(K_LON, s.apiaryLon.toString())
            } else {
                remove(K_LAT); remove(K_LON)
            }
            putInt(K_RADIUS, s.alertRadiusKm)
            putInt(K_PRECISION, s.precisionKm)
            putInt(K_HISTORY, s.historyDays)
            putBoolean(K_N_WEATHER, s.notifyWeather)
            putBoolean(K_N_OUTBREAK, s.notifyOutbreaks)
            putString(K_URL, s.serverUrl.trim())
            putString(K_KEY, s.serverKey.trim())
            putString(K_S_WEATHER, s.soundWeather)
            putString(K_S_OUTBREAK, s.soundOutbreak)
            putString(K_AI_PROVIDER, s.aiProvider)
            putString(K_AI_KEY, s.aiKey.trim())
            putString(K_AI_MODEL, s.aiModel.trim())
        }.apply()
    }

    /** Losowy identyfikator instalacji (nie jest powiązany z telefonem ani kontem). */
    val deviceId: String
        get() {
            sp.getString(K_DEVICE, null)?.let { return it }
            val id = UUID.randomUUID().toString()
            sp.edit().putString(K_DEVICE, id).apply()
            return id
        }

    /** Adres serwera: z Ustawień, a jeśli pusty – z kompilacji (sekrety GitHub). */
    fun serverConfig(s: Settings = load()): Pair<String, String>? {
        val url = s.serverUrl.ifBlank { BuildConfig.SUPABASE_URL }.trim().trimEnd('/')
        val key = s.serverKey.ifBlank { BuildConfig.SUPABASE_KEY }.trim()
        return if (url.startsWith("https://") && key.isNotEmpty()) url to key else null
    }

    var lastOutbreakCheck: Long
        get() = sp.getLong(K_LAST_CHECK, 0L)
        set(v) { sp.edit().putLong(K_LAST_CHECK, v).apply() }

    var notifiedThreats: Set<String>
        get() = sp.getStringSet(K_NOTIFIED, emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet(K_NOTIFIED, v).apply() }

    var myReportIds: Set<String>
        get() = sp.getStringSet(K_MY_REPORTS, emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet(K_MY_REPORTS, v).apply() }

    var confirmedIds: Set<String>
        get() = sp.getStringSet(K_CONFIRMED, emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet(K_CONFIRMED, v).apply() }

    var onboardingDone: Boolean
        get() = sp.getBoolean(K_ONBOARD, false)
        set(v) { sp.edit().putBoolean(K_ONBOARD, v).apply() }

    var cachedForecastJson: String?
        get() = sp.getString(K_FORECAST, null)
        set(v) { sp.edit().putString(K_FORECAST, v).apply() }

    companion object {
        private const val K_NAME = "apiary_name"
        private const val K_LAT = "apiary_lat"
        private const val K_LON = "apiary_lon"
        private const val K_RADIUS = "alert_radius"
        private const val K_PRECISION = "precision_km"
        private const val K_HISTORY = "history_days"
        private const val K_N_WEATHER = "notify_weather"
        private const val K_N_OUTBREAK = "notify_outbreak"
        private const val K_URL = "server_url"
        private const val K_KEY = "server_key"
        private const val K_DEVICE = "device_id"
        private const val K_LAST_CHECK = "last_outbreak_check"
        private const val K_NOTIFIED = "notified_threats"
        private const val K_MY_REPORTS = "my_reports"
        private const val K_CONFIRMED = "confirmed_reports"
        private const val K_ONBOARD = "onboarding_done"
        private const val K_FORECAST = "forecast_json"
        private const val K_S_WEATHER = "sound_weather"
        private const val K_S_OUTBREAK = "sound_outbreak"
        private const val K_AI_PROVIDER = "ai_provider"
        private const val K_AI_KEY = "ai_key"
        private const val K_AI_MODEL = "ai_model"
    }
}
