package pl.bzzz.app.data

import java.time.Instant
import java.time.LocalDate

/** Kategoria zagrożenia – decyduje o ikonie i kolorze. */
enum class DiseaseCategory(val label: String) {
    PARASITE("Pasożyt"),
    BACTERIAL("Choroba bakteryjna"),
    FUNGAL("Choroba grzybicza"),
    VIRAL("Choroba wirusowa"),
    PEST("Szkodnik"),
    PREDATOR("Drapieżnik inwazyjny"),
    TOXIC("Zatrucie"),
    OTHER("Inne")
}

/**
 * Identyfikatory chorób są zapisywane w bazie – NIE zmieniaj nazw stałych
 * (muszą odpowiadać liście w supabase/schema.sql).
 */
enum class DiseaseType(
    val shortName: String,
    val latin: String,
    val category: DiseaseCategory,
    /** Kolor znacznika na mapie (ARGB). */
    val color: Long,
    /** Choroba objęta obowiązkiem zgłoszenia urzędowego. */
    val notifiable: Boolean
) {
    VARROA("Warroza", "Varroa destructor", DiseaseCategory.PARASITE, 0xFFFF3B30, false),
    AFB("Zgnilec amerykański", "Paenibacillus larvae", DiseaseCategory.BACTERIAL, 0xFFAF2D2D, true),
    EFB("Zgnilec europejski", "Melissococcus plutonius", DiseaseCategory.BACTERIAL, 0xFFD9534F, false),
    NOSEMA("Nosemoza", "Vairimorpha (Nosema) apis / ceranae", DiseaseCategory.FUNGAL, 0xFFAF52DE, false),
    CHALKBROOD("Grzybica wapienna", "Ascosphaera apis", DiseaseCategory.FUNGAL, 0xFF8E8E93, false),
    ACARAPIS("Akarapidoza", "Acarapis woodi", DiseaseCategory.PARASITE, 0xFFFF9500, false),
    DWV("Wirus zdeformowanych skrzydeł", "Deformed wing virus (DWV)", DiseaseCategory.VIRAL, 0xFF5856D6, false),
    CBPV("Paraliż chroniczny", "Chronic bee paralysis virus (CBPV)", DiseaseCategory.VIRAL, 0xFF3A3A9C, false),
    SACBROOD("Choroba woreczkowa czerwiu", "Sacbrood virus (SBV)", DiseaseCategory.VIRAL, 0xFF7D7AFF, false),
    WAX_MOTH("Barciak", "Galleria mellonella / Achroia grisella", DiseaseCategory.PEST, 0xFFA2845E, false),
    AETHINA("Mały chrząszcz ulowy", "Aethina tumida", DiseaseCategory.PEST, 0xFF1C1C1E, true),
    TROPILAELAPS("Roztocz Tropilaelaps", "Tropilaelaps spp.", DiseaseCategory.PARASITE, 0xFFC0392B, true),
    VESPA_VELUTINA("Szerszeń azjatycki", "Vespa velutina nigrithorax", DiseaseCategory.PREDATOR, 0xFFFF9F0A, true),
    POISONING("Zatrucie pestycydami", "—", DiseaseCategory.TOXIC, 0xFF34C759, true),
    OTHER("Inne zagrożenie", "—", DiseaseCategory.OTHER, 0xFF636366, false);

    companion object {
        fun fromId(id: String): DiseaseType = entries.firstOrNull { it.name == id } ?: OTHER
    }
}

enum class Severity(val level: Int, val label: String) {
    LOW(1, "Pojedyncze przypadki"),
    MEDIUM(2, "Kilka rodzin"),
    HIGH(3, "Cała pasieka / masowo");

    companion object {
        fun fromLevel(l: Int): Severity = entries.firstOrNull { it.level == l } ?: MEDIUM
    }
}

/** Zgłoszenie ostrzeżenia – współrzędne są już przybliżone (środek kratki). */
data class Report(
    val id: String,
    val createdAt: Instant,
    val disease: DiseaseType,
    val severity: Severity,
    val lat: Double,
    val lon: Double,
    val precisionKm: Int,
    val note: String?,
    val confirmations: Int,
    val isLocal: Boolean = false
)

data class NewReport(
    val disease: DiseaseType,
    val severity: Severity,
    val lat: Double,
    val lon: Double,
    val precisionKm: Int,
    val note: String?
)

data class CurrentWeather(
    val temperature: Double,
    val humidity: Int,
    val windSpeed: Double,
    val windGusts: Double,
    val weatherCode: Int,
    val isDay: Boolean
)

data class DailyWeather(
    val date: LocalDate,
    val weatherCode: Int,
    val tMax: Double,
    val tMin: Double,
    val precipitation: Double,
    val precipitationProbability: Int,
    val snowfallCm: Double,
    val windMax: Double,
    val gustsMax: Double
) {
    /** Pszczoły zwykle oblatują się przy ≥ 12 °C, bez deszczu i silnego wiatru. */
    val goodFlight: Boolean get() = tMax >= 12.0 && precipitation < 2.0 && gustsMax < 40.0
}

data class Forecast(
    val fetchedAt: Instant,
    val lat: Double,
    val lon: Double,
    val current: CurrentWeather,
    val daily: List<DailyWeather>
)

enum class ThreatLevel(val label: String) { INFO("Informacja"), WARNING("Ostrzeżenie"), DANGER("Zagrożenie") }

enum class ThreatType(val title: String) {
    SPRING_FROST("Przymrozek w sezonie"),
    HARD_FROST("Silny mróz"),
    HEAT("Upał"),
    WIND("Silny wiatr"),
    STORM("Burza"),
    HAIL("Burza z gradem"),
    HEAVY_RAIN("Ulewny deszcz"),
    SNOW("Opady śniegu"),
    NO_FLIGHT_SPELL("Długi okres bez lotów"),
    WINTER_THAW("Ocieplenie zimą"),
    TREATMENT_WINDOW("Dobre warunki do zabiegu")
}

data class Threat(
    val type: ThreatType,
    val level: ThreatLevel,
    val date: LocalDate,
    val details: String
) {
    val key: String get() = "${type.name}_$date"
}

data class Settings(
    val apiaryName: String = "Moja pasieka",
    val apiaryLat: Double? = null,
    val apiaryLon: Double? = null,
    val alertRadiusKm: Int = 25,
    val precisionKm: Int = 5,
    val historyDays: Int = 90,
    val notifyWeather: Boolean = true,
    val notifyOutbreaks: Boolean = true,
    val serverUrl: String = "",
    val serverKey: String = "",
    val soundWeather: String = "chime",
    val soundOutbreak: String = "buzz",
    val aiProvider: String = "claude",
    val aiKey: String = "",
    val aiModel: String = ""
) {
    val hasApiary: Boolean get() = apiaryLat != null && apiaryLon != null
}
