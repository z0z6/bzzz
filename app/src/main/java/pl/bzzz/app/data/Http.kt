package pl.bzzz.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int, message: String) : IOException(message)

/** Minimalny klient HTTP (bez dodatkowych bibliotek). */
object Http {
    private const val UA = "bzzz/1.0 (Android; open-source beekeeping app)"

    suspend fun request(
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        timeoutMs: Int = 15_000
    ): String = withContext(Dispatchers.IO) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw HttpException(code, extractMessage(text) ?: "Błąd serwera ($code)")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun extractMessage(text: String): String? = try {
        val o = org.json.JSONObject(text)
        o.optJSONObject("error")?.optString("message")?.ifBlank { null }
            ?: o.optString("message").ifBlank { null }
            ?: o.optString("reason").ifBlank { null }
            ?: o.optString("error").ifBlank { null }
    } catch (_: Exception) {
        text.take(200).ifBlank { null }
    }
}
