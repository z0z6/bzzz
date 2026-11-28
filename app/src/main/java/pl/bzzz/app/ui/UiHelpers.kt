package pl.bzzz.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import pl.bzzz.app.data.DiseaseCategory
import pl.bzzz.app.data.DiseaseType
import pl.bzzz.app.data.ThreatLevel
import pl.bzzz.app.data.ThreatType
import pl.bzzz.app.data.WeatherCodes
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.theme.Mac
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val PL: Locale = Locale("pl", "PL")

fun DiseaseType.icon(): ImageVector = when (this) {
    DiseaseType.WAX_MOTH -> BeeIcons.Moth
    DiseaseType.AETHINA -> BeeIcons.Beetle
    DiseaseType.VESPA_VELUTINA -> BeeIcons.Hornet
    else -> when (category) {
        DiseaseCategory.PARASITE -> BeeIcons.Mite
        DiseaseCategory.BACTERIAL -> BeeIcons.Bacteria
        DiseaseCategory.FUNGAL -> BeeIcons.Spore
        DiseaseCategory.VIRAL -> BeeIcons.Virus
        DiseaseCategory.PEST -> BeeIcons.Beetle
        DiseaseCategory.PREDATOR -> BeeIcons.Hornet
        DiseaseCategory.TOXIC -> BeeIcons.Spray
        DiseaseCategory.OTHER -> BeeIcons.Warning
    }
}

val DiseaseType.uiColor: Color get() = Color(color)

fun weatherIcon(code: Int): ImageVector = when (WeatherCodes.kind(code)) {
    WeatherCodes.Kind.SUN -> BeeIcons.Sun
    WeatherCodes.Kind.PARTLY -> BeeIcons.CloudSun
    WeatherCodes.Kind.CLOUD -> BeeIcons.Cloud
    WeatherCodes.Kind.FOG -> BeeIcons.Fog
    WeatherCodes.Kind.RAIN -> BeeIcons.Rain
    WeatherCodes.Kind.SNOW -> BeeIcons.Snow
    WeatherCodes.Kind.STORM -> BeeIcons.Storm
}

/** Kolory „nieba” do karty pogody. */
fun skyColors(code: Int, isDay: Boolean): Pair<Color, Color> = when {
    !isDay -> Color(0xFF2B3A67) to Color(0xFF151B33)
    else -> when (WeatherCodes.kind(code)) {
        WeatherCodes.Kind.SUN -> Color(0xFF4FA8FF) to Color(0xFF1C6FE0)
        WeatherCodes.Kind.PARTLY -> Color(0xFF6AA9E9) to Color(0xFF3C77C2)
        WeatherCodes.Kind.CLOUD, WeatherCodes.Kind.FOG -> Color(0xFF8C9BAE) to Color(0xFF5C6B80)
        WeatherCodes.Kind.RAIN -> Color(0xFF5F7489) to Color(0xFF34465A)
        WeatherCodes.Kind.SNOW -> Color(0xFF9FB4CC) to Color(0xFF6B84A3)
        WeatherCodes.Kind.STORM -> Color(0xFF4B4F6B) to Color(0xFF262839)
    }
}

fun ThreatType.icon(): ImageVector = when (this) {
    ThreatType.SPRING_FROST, ThreatType.HARD_FROST -> BeeIcons.Snowflake
    ThreatType.HEAT -> BeeIcons.Thermometer
    ThreatType.WIND -> BeeIcons.Wind
    ThreatType.STORM, ThreatType.HAIL -> BeeIcons.Storm
    ThreatType.HEAVY_RAIN -> BeeIcons.Rain
    ThreatType.SNOW -> BeeIcons.Snow
    ThreatType.NO_FLIGHT_SPELL -> BeeIcons.Bee
    ThreatType.WINTER_THAW -> BeeIcons.Sun
    ThreatType.TREATMENT_WINDOW -> BeeIcons.Flask
}

val ThreatLevel.color: Color
    get() = when (this) {
        ThreatLevel.INFO -> Mac.Blue
        ThreatLevel.WARNING -> Mac.Orange
        ThreatLevel.DANGER -> Mac.Red
    }

fun ThreatType.color(level: ThreatLevel): Color = when (this) {
    ThreatType.SPRING_FROST, ThreatType.HARD_FROST, ThreatType.SNOW -> if (level == ThreatLevel.DANGER) Mac.Indigo else Mac.Cyan
    ThreatType.HEAT -> if (level == ThreatLevel.DANGER) Mac.Red else Mac.Orange
    ThreatType.WIND -> Mac.Teal
    ThreatType.STORM, ThreatType.HAIL -> Mac.Purple
    ThreatType.HEAVY_RAIN -> Mac.Blue
    ThreatType.NO_FLIGHT_SPELL -> Mac.Brown
    ThreatType.WINTER_THAW -> Mac.Yellow
    ThreatType.TREATMENT_WINDOW -> Mac.Green
}

fun timeAgo(t: Instant): String {
    val d = Duration.between(t, Instant.now())
    val min = d.toMinutes()
    return when {
        min < 2 -> "przed chwilą"
        min < 60 -> "$min min temu"
        d.toHours() < 24 -> "${d.toHours()} godz. temu"
        d.toDays() == 1L -> "wczoraj"
        d.toDays() < 30 -> "${d.toDays()} dni temu"
        else -> DateTimeFormatter.ofPattern("d MMM yyyy", PL).format(t.atZone(java.time.ZoneId.systemDefault()))
    }
}

fun dayName(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Dziś"
        today.plusDays(1) -> "Jutro"
        else -> d.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, PL).replaceFirstChar { it.uppercase() }
    }
}

fun shortDate(d: LocalDate): String = DateTimeFormatter.ofPattern("d MMM", PL).format(d)

fun longToday(): String =
    DateTimeFormatter.ofPattern("EEEE, d MMMM", PL).format(LocalDate.now()).replaceFirstChar { it.uppercase() }

fun fmtTemp(v: Double): String = "${Math.round(v)}°"

fun openUrl(ctx: android.content.Context, url: String) {
    try {
        ctx.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        android.widget.Toast.makeText(ctx, "Brak aplikacji do otwarcia linku", android.widget.Toast.LENGTH_SHORT).show()
    }
}

fun pct(v: Double): String = "${Math.round(v * 100)}%"
