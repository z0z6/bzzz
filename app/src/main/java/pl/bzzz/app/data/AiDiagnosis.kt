package pl.bzzz.app.data

import org.json.JSONArray
import org.json.JSONObject

enum class AiProvider(val id: String, val label: String, val defaultModel: String, val keyHint: String, val keyUrl: String) {
    CLAUDE("claude", "Claude", "claude-opus-5-5", "sk-ant-…", "https://console.anthropic.com"),
    GEMINI("gemini", "Gemini", "gemini-3.8-flash", "AIza…", "https://aistudio.google.com/apikey"),
    OPENAI("openai", "OpenAI", "gpt-6.2-sol", "sk-…", "https://platform.openai.com/api-keys");

    companion object {
        fun fromId(id: String?): AiProvider = entries.firstOrNull { it.id == id } ?: CLAUDE
    }
}

data class AiCandidate(
    val type: DiseaseType?,
    val healthy: Boolean,
    val probability: Double,
    val evidence: List<String>,
    val against: List<String>
)

data class AiResult(
    val imageQuality: String,
    val imageNotes: String,
    val subject: String,
    val observations: List<String>,
    val candidates: List<AiCandidate>,
    val healthyProbability: Double,
    val confidence: String,
    val tests: List<String>,
    val morePhotos: List<String>,
    val urgent: Boolean,
    val summary: String,
    val model: String
) {
    val notBees: Boolean get() = subject == "not_bees"
    val poorImage: Boolean get() = imageQuality == "poor"
}

/** Analiza zdjęć przez wybrany model językowo-wizyjny. Klucz API należy do użytkownika. */
object AiDiagnosis {

    private val ids = DiseaseType.entries.joinToString(", ") { it.name }

    val SYSTEM = """
You are an experienced honey bee pathologist and apiary inspector helping a beekeeper in Poland.
You analyse photos of honey bee colonies (brood combs, adult bees, hive entrances, bottom boards, pests)
and give a cautious, evidence-based differential diagnosis. Accuracy matters more than giving an answer.

Rules:
1. Base conclusions ONLY on what is actually visible in the photos plus the beekeeper's reported observations.
   Never invent signs that are not visible. If a sign is reported but not visible, say it comes from the report.
2. First assess the photos: what they show, focus, lighting, distance, and whether the diagnostic features
   (cell cappings, larvae inside cells, adult bees, mites, pests) can actually be seen. If photos are
   insufficient, say so, keep probabilities low and set confidence to "low".
3. Use exactly these condition IDs: $ids. Use "HEALTHY" for a colony without visible disease signs.
4. Key discriminators – apply them rigorously:
   - AFB: sealed brood with sunken, darkened, greasy or perforated cappings; ropy brown mass; dark scales stuck to the lower cell wall.
   - EFB: UNSEALED larvae dying twisted or displaced, yellowish to brown, tracheae visible; not ropy (or only briefly).
   - SACBROOD: larva like a fluid-filled sac with a dark raised head ("canoe/gondola").
   - CHALKBROOD: hard white, grey or black chalk-like mummies in cells or on the bottom board.
   - VARROA: reddish-brown oval mites ~1.6 mm wide on bees or in cells; often with DWV (crumpled wings).
   - TROPILAELAPS: small, elongated, fast-running mites ~1 mm long.
   - WAX_MOTH: silk webbing, tunnels through comb, cocoons on wood, rows of "bald brood".
   - AETHINA: dark beetles 5–7 mm with clubbed antennae; creamy spiny larvae; slimy, fermenting honey.
   - VESPA_VELUTINA: dark hornet, mostly dark abdomen with one wide orange band (4th segment), yellow leg tips, hawking at the entrance.
   - NOSEMA: faecal streaks/spots on frames, top bars, entrance or hive front.
   - CBPV: black, shiny, hairless, trembling bees; crawling bees.
   - POISONING: sudden mass of dead bees in front of hives, extended proboscis, often several hives at once.
5. Explicitly consider look-alikes: chilled or starved brood, normal pollen or propolis, capped honey vs brood,
   drone brood, bee louse Braula vs varroa, normal wing wear on old bees, laying worker / drone-laying queen.
6. Probabilities must express real uncertainty. The sum of all candidate probabilities plus healthy_probability
   must not exceed 1.0. Prefer several modest probabilities over one confident guess when evidence is ambiguous.
7. If AFB, AETHINA or TROPILAELAPS is plausible (probability ≥ 0.15) set urgent=true and recommend contacting the
   Powiatowy Lekarz Weterynarii and laboratory confirmation. A photo can never confirm these diseases.
8. Write all text values in Polish, concise and practical. Do not recommend antibiotics.

Return ONLY one JSON object, no markdown, with this exact schema:
{
  "image_quality": "good" | "fair" | "poor",
  "image_notes": "string – what limits the assessment",
  "subject": "brood_comb" | "adult_bees" | "hive_entrance" | "bottom_board" | "pest" | "mixed" | "not_bees",
  "observations": ["visible findings, one per item"],
  "diagnoses": [ { "id": "ONE_OF_THE_IDS", "probability": 0.0, "evidence": ["…"], "against": ["…"] } ],
  "healthy_probability": 0.0,
  "confidence": "high" | "medium" | "low",
  "confirmatory_tests": ["…"],
  "more_photos": ["which additional photo would help most"],
  "urgent": false,
  "summary": "2–3 sentences for the beekeeper"
}
""".trimIndent()

    fun userPrompt(photoCount: Int, observations: String, month: String): String = """
Liczba zdjęć: $photoCount.
Miesiąc: $month. Kraj: Polska.
Obserwacje pszczelarza z ankiety:
$observations
Oceń zdjęcia zgodnie z zasadami i zwróć wyłącznie JSON.
""".trimIndent()

    suspend fun analyze(
        provider: AiProvider,
        key: String,
        modelOverride: String,
        imagesBase64: List<String>,
        prompt: String
    ): AiResult {
        val model = modelOverride.ifBlank { provider.defaultModel }
        val text = when (provider) {
            AiProvider.CLAUDE -> claude(key, model, imagesBase64, prompt)
            AiProvider.GEMINI -> gemini(key, model, imagesBase64, prompt)
            AiProvider.OPENAI -> openai(key, model, imagesBase64, prompt)
        }
        return parse(text, "${provider.label} · $model")
    }

    /** Krótkie zapytanie sprawdzające klucz. */
    suspend fun test(provider: AiProvider, key: String, modelOverride: String): String {
        val model = modelOverride.ifBlank { provider.defaultModel }
        val sys = "Reply with a JSON object {\"ok\": true}."
        val txt = when (provider) {
            AiProvider.CLAUDE -> claude(key, model, emptyList(), "ping", sys, 50)
            AiProvider.GEMINI -> gemini(key, model, emptyList(), "ping", sys)
            AiProvider.OPENAI -> openai(key, model, emptyList(), "ping", sys, 200)
        }
        return if (txt.isNotBlank()) "Połączono z ${provider.label} ($model) ✓" else "Pusta odpowiedź modelu"
    }

    // ------------------------------------------------------------------ dostawcy

    private suspend fun claude(key: String, model: String, imgs: List<String>, prompt: String, system: String = SYSTEM, maxTokens: Int = 3000): String {
        val content = JSONArray()
        imgs.forEach { b64 ->
            content.put(JSONObject().put("type", "image").put("source",
                JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", b64)))
        }
        content.put(JSONObject().put("type", "text").put("text", prompt))
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", maxTokens)
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))
        val res = Http.request(
            "https://api.anthropic.com/v1/messages", "POST",
            mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
            body.toString(), timeoutMs = 120_000
        )
        val arr = JSONObject(res).optJSONArray("content") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("type") == "text") sb.append(o.optString("text"))
        }
        return sb.toString()
    }

    private suspend fun gemini(key: String, model: String, imgs: List<String>, prompt: String, system: String = SYSTEM): String {
        val parts = JSONArray()
        imgs.forEach { b64 ->
            parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
        }
        parts.put(JSONObject().put("text", prompt))
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0.1))
        val res = Http.request(
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent", "POST",
            mapOf("x-goog-api-key" to key),
            body.toString(), timeoutMs = 120_000
        )
        val cand = JSONObject(res).optJSONArray("candidates")?.optJSONObject(0) ?: return ""
        val ps = cand.optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until ps.length()) {
            val p = ps.getJSONObject(i)
            if (!p.optBoolean("thought", false)) sb.append(p.optString("text"))
        }
        return sb.toString()
    }

    private suspend fun openai(key: String, model: String, imgs: List<String>, prompt: String, system: String = SYSTEM, maxTokens: Int = 6000): String {
        val content = JSONArray().put(JSONObject().put("type", "text").put("text", prompt))
        imgs.forEach { b64 ->
            content.put(JSONObject().put("type", "image_url").put("image_url",
                JSONObject().put("url", "data:image/jpeg;base64,$b64").put("detail", "high")))
        }
        val body = JSONObject()
            .put("model", model)
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", content)))
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("max_completion_tokens", maxTokens)
        val res = Http.request(
            "https://api.openai.com/v1/chat/completions", "POST",
            mapOf("Authorization" to "Bearer $key"),
            body.toString(), timeoutMs = 120_000
        )
        return JSONObject(res).optJSONArray("choices")?.optJSONObject(0)
            ?.optJSONObject("message")?.optString("content") ?: ""
    }

    // ------------------------------------------------------------------ parsowanie

    fun parse(text: String, model: String): AiResult {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) throw IllegalStateException("Model nie zwrócił wyniku w oczekiwanym formacie.")
        val o = JSONObject(text.substring(start, end + 1))

        fun list(name: String): List<String> {
            val a = o.optJSONArray(name) ?: return emptyList()
            return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
        }

        val cands = mutableListOf<AiCandidate>()
        val arr = o.optJSONArray("diagnoses") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val d = arr.optJSONObject(i) ?: continue
            val id = d.optString("id").uppercase().trim()
            val healthy = id == "HEALTHY"
            val type = DiseaseType.entries.firstOrNull { it.name == id }
            if (type == null && !healthy) continue
            fun sub(n: String): List<String> {
                val a = d.optJSONArray(n) ?: return emptyList()
                return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
            }
            cands += AiCandidate(type, healthy, d.optDouble("probability", 0.0).coerceIn(0.0, 1.0), sub("evidence"), sub("against"))
        }
        // Normalizacja, gdyby model przekroczył sumę 1
        var healthy = o.optDouble("healthy_probability", 0.0).coerceIn(0.0, 1.0)
        val sum = cands.sumOf { it.probability } + healthy
        val scaled = if (sum > 1.0) {
            healthy /= sum
            cands.map { it.copy(probability = it.probability / sum) }
        } else cands

        return AiResult(
            imageQuality = o.optString("image_quality", "fair"),
            imageNotes = o.optString("image_notes", ""),
            subject = o.optString("subject", "mixed"),
            observations = list("observations"),
            candidates = scaled.filter { !it.healthy }.sortedByDescending { it.probability },
            healthyProbability = healthy,
            confidence = o.optString("confidence", "low"),
            tests = list("confirmatory_tests"),
            morePhotos = list("more_photos"),
            urgent = o.optBoolean("urgent", false),
            summary = o.optString("summary", ""),
            model = model
        )
    }
}
