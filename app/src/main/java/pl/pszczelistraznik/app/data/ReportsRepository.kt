package pl.pszczelistraznik.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * Zgłoszenia ostrzeżeń.
 *  • Tryb sieciowy – Supabase (PostgREST), wspólna baza wszystkich pszczelarzy.
 *  • Tryb lokalny – gdy serwer nie jest skonfigurowany; zgłoszenia zostają w telefonie.
 */
class ReportsRepository(context: Context, private val prefs: Prefs) {

    private val localFile = File(context.filesDir, "local_reports.json")

    val isOnline: Boolean get() = prefs.serverConfig() != null

    suspend fun fetch(days: Int): List<Report> {
        val cfg = prefs.serverConfig() ?: return loadLocal(days)
        val (url, key) = cfg
        val since = Instant.now().minus(days.toLong(), ChronoUnit.DAYS).toString()
        val q = "select=id,created_at,disease,severity,lat,lon,precision_km,note,confirmations" +
            "&created_at=gte.${enc(since)}&order=created_at.desc&limit=3000"
        val text = Http.request("$url/rest/v1/reports?$q", headers = authHeaders(key))
        val arr = JSONArray(text)
        val list = ArrayList<Report>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list += Report(
                id = o.getString("id"),
                createdAt = parseInstant(o.getString("created_at")),
                disease = DiseaseType.fromId(o.getString("disease")),
                severity = Severity.fromLevel(o.optInt("severity", 2)),
                lat = o.getDouble("lat"),
                lon = o.getDouble("lon"),
                precisionKm = o.optInt("precision_km", 5),
                note = o.optString("note").takeIf { !o.isNull("note") && it.isNotBlank() },
                confirmations = o.optInt("confirmations", 0)
            )
        }
        return list
    }

    suspend fun submit(r: NewReport) {
        val cfg = prefs.serverConfig()
        if (cfg == null) {
            saveLocal(r)
            return
        }
        val (url, key) = cfg
        val body = JSONObject().apply {
            put("disease", r.disease.name)
            put("severity", r.severity.level)
            put("lat", r.lat)
            put("lon", r.lon)
            put("precision_km", r.precisionKm)
            if (!r.note.isNullOrBlank()) put("note", r.note.take(280))
            put("device_id", prefs.deviceId)
        }.toString()
        val text = Http.request(
            "$url/rest/v1/reports?select=id",
            method = "POST",
            headers = authHeaders(key) + ("Prefer" to "return=representation"),
            body = body
        )
        // Zapamiętujemy id własnego zgłoszenia, żeby można je było wycofać.
        try {
            val id = JSONArray(text).getJSONObject(0).getString("id")
            prefs.myReportIds = prefs.myReportIds + id
        } catch (_: Exception) { /* serwer nie zwrócił id – trudno */ }
    }

    /** Zwraca nową liczbę potwierdzeń. */
    suspend fun confirm(reportId: String): Int {
        val (url, key) = prefs.serverConfig() ?: return 0
        val body = JSONObject().put("rid", reportId).put("did", prefs.deviceId).toString()
        val text = Http.request("$url/rest/v1/rpc/confirm_report", "POST", authHeaders(key), body)
        prefs.confirmedIds = prefs.confirmedIds + reportId
        return text.trim().toIntOrNull() ?: 0
    }

    suspend fun delete(report: Report) {
        if (report.isLocal) {
            deleteLocal(report.id)
            return
        }
        val (url, key) = prefs.serverConfig() ?: return
        val body = JSONObject().put("rid", report.id).put("did", prefs.deviceId).toString()
        Http.request("$url/rest/v1/rpc/delete_report", "POST", authHeaders(key), body)
        prefs.myReportIds = prefs.myReportIds - report.id
    }

    /** Sprawdzenie połączenia z serwerem (dla Ustawień). */
    suspend fun testConnection(): String {
        val (url, key) = prefs.serverConfig() ?: return "Brak konfiguracji – tryb lokalny."
        Http.request("$url/rest/v1/reports?select=id&limit=1", headers = authHeaders(key))
        return "Połączono z serwerem ostrzeżeń ✓"
    }

    // ---------------------------------------------------------------- helpers

    private fun authHeaders(key: String): Map<String, String> {
        val h = mutableMapOf("apikey" to key)
        // Klucze „legacy anon” to JWT (eyJ…) – wymagają też nagłówka Authorization.
        // Nowe klucze „sb_publishable_…” wystarczają w nagłówku apikey.
        if (key.startsWith("eyJ")) h["Authorization"] = "Bearer $key"
        return h
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun parseInstant(s: String): Instant = try {
        java.time.OffsetDateTime.parse(s).toInstant()
    } catch (_: Exception) {
        try { Instant.parse(s) } catch (_: Exception) { Instant.now() }
    }

    private suspend fun loadLocal(days: Int): List<Report> = withContext(Dispatchers.IO) {
        val limit = Instant.now().minus(days.toLong(), ChronoUnit.DAYS)
        readLocalArray().let { arr ->
            (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
                Report(
                    id = o.getString("id"),
                    createdAt = Instant.ofEpochMilli(o.getLong("t")),
                    disease = DiseaseType.fromId(o.getString("disease")),
                    severity = Severity.fromLevel(o.optInt("severity", 2)),
                    lat = o.getDouble("lat"),
                    lon = o.getDouble("lon"),
                    precisionKm = o.optInt("precision_km", 5),
                    note = o.optString("note").ifBlank { null },
                    confirmations = 0,
                    isLocal = true
                )
            }.filter { it.createdAt.isAfter(limit) }.sortedByDescending { it.createdAt }
        }
    }

    private suspend fun saveLocal(r: NewReport) = withContext(Dispatchers.IO) {
        val arr = readLocalArray()
        val id = UUID.randomUUID().toString()
        arr.put(JSONObject().apply {
            put("id", id)
            put("t", System.currentTimeMillis())
            put("disease", r.disease.name)
            put("severity", r.severity.level)
            put("lat", r.lat)
            put("lon", r.lon)
            put("precision_km", r.precisionKm)
            put("note", r.note ?: "")
        })
        localFile.writeText(arr.toString())
        prefs.myReportIds = prefs.myReportIds + id
    }

    private suspend fun deleteLocal(id: String) = withContext(Dispatchers.IO) {
        val arr = readLocalArray()
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.getString("id") != id) out.put(o)
        }
        localFile.writeText(out.toString())
        prefs.myReportIds = prefs.myReportIds - id
    }

    private fun readLocalArray(): JSONArray = try {
        if (localFile.exists()) JSONArray(localFile.readText()) else JSONArray()
    } catch (_: Exception) {
        JSONArray()
    }
}
