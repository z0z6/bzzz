package pl.pszczelistraznik.app.domain

import pl.pszczelistraznik.app.data.DailyWeather
import pl.pszczelistraznik.app.data.Threat
import pl.pszczelistraznik.app.data.ThreatLevel
import pl.pszczelistraznik.app.data.ThreatType
import kotlin.math.roundToInt

/**
 * Reguły dopasowane do pszczół i klimatu Europy Środkowej.
 * Progi są orientacyjne – mają zwrócić uwagę pszczelarza, nie zastępują obserwacji.
 */
object ThreatAnalyzer {

    fun analyze(days: List<DailyWeather>): List<Threat> {
        val out = mutableListOf<Threat>()

        for (d in days) {
            val m = d.date.monthValue

            // Przymrozki w sezonie (czerw, kwitnienie, pożytek)
            if (m in 3..5 || m == 9 || m == 10) {
                if (d.tMin <= -2.0 && m in 4..5) {
                    out += Threat(ThreatType.SPRING_FROST, ThreatLevel.DANGER, d.date,
                        "Prognozowana temp. minimalna ${t(d.tMin)} – groźna dla czerwiu i kwiatów.")
                } else if (d.tMin <= 0.0) {
                    out += Threat(ThreatType.SPRING_FROST, ThreatLevel.WARNING, d.date,
                        "Możliwy przymrozek: ${t(d.tMin)}.")
                }
            }

            // Silny mróz zimą
            if ((m >= 11 || m <= 2) && d.tMin <= -18.0) {
                out += Threat(ThreatType.HARD_FROST, ThreatLevel.WARNING, d.date,
                    "Silny mróz: ${t(d.tMin)}. Słabe rodziny mogą nie utrzymać kłębu.")
            }

            // Upał
            if (d.tMax >= 35.0) {
                out += Threat(ThreatType.HEAT, ThreatLevel.DANGER, d.date,
                    "Upał ${t(d.tMax)} – ryzyko przegrzania gniazda i obrywania plastrów.")
            } else if (d.tMax >= 30.0) {
                out += Threat(ThreatType.HEAT, ThreatLevel.WARNING, d.date,
                    "Wysoka temperatura: ${t(d.tMax)}.")
            }

            // Wiatr
            if (d.gustsMax >= 75.0) {
                out += Threat(ThreatType.WIND, ThreatLevel.DANGER, d.date,
                    "Porywy wiatru do ${d.gustsMax.roundToInt()} km/h – ryzyko zerwania daszków i przewrócenia uli.")
            } else if (d.gustsMax >= 50.0) {
                out += Threat(ThreatType.WIND, ThreatLevel.WARNING, d.date,
                    "Porywy wiatru do ${d.gustsMax.roundToInt()} km/h.")
            }

            // Burze (kody WMO 95–99)
            when (d.weatherCode) {
                96, 99 -> out += Threat(ThreatType.HAIL, ThreatLevel.DANGER, d.date,
                    "Prognozowana burza z możliwym gradem.")
                95 -> out += Threat(ThreatType.STORM, ThreatLevel.WARNING, d.date,
                    "Prognozowana burza.")
            }

            // Ulewy
            if (d.precipitation >= 30.0) {
                out += Threat(ThreatType.HEAVY_RAIN, ThreatLevel.DANGER, d.date,
                    "Suma opadu ok. ${d.precipitation.roundToInt()} mm – ryzyko podtopienia pasieki.")
            } else if (d.precipitation >= 15.0) {
                out += Threat(ThreatType.HEAVY_RAIN, ThreatLevel.WARNING, d.date,
                    "Suma opadu ok. ${d.precipitation.roundToInt()} mm.")
            }

            // Śnieg
            if (d.snowfallCm >= 10.0) {
                out += Threat(ThreatType.SNOW, ThreatLevel.INFO, d.date,
                    "Opad śniegu ok. ${d.snowfallCm.roundToInt()} cm – sprawdź drożność wylotków.")
            }

            // Odwilż zimą
            if ((m == 12 || m <= 2) && d.tMax >= 10.0) {
                out += Threat(ThreatType.WINTER_THAW, ThreatLevel.INFO, d.date,
                    "Temperatura do ${t(d.tMax)} – możliwy oblot oczyszczający.")
            }
        }

        // Ciąg ≥ 3 dni bez lotów w sezonie aktywnym (IV–VIII)
        var streakStart = -1
        var streak = 0
        days.forEachIndexed { i, d ->
            val inSeason = d.date.monthValue in 4..8
            val noFlight = d.tMax < 13.0 || d.precipitation >= 5.0
            if (inSeason && noFlight) {
                if (streak == 0) streakStart = i
                streak++
            } else {
                if (streak >= 3) out += noFlightThreat(days, streakStart, streak)
                streak = 0
            }
        }
        if (streak >= 3) out += noFlightThreat(days, streakStart, streak)

        // Okno do zabiegów przeciwwarrozowych (lato) – 3 kolejne dni 10–29 °C
        val summer = days.filter { it.date.monthValue in 7..9 }
        if (summer.size >= 3) {
            for (i in 0..summer.size - 3) {
                val w = summer.subList(i, i + 3)
                val ok = w.all { it.tMax in 10.0..29.0 } &&
                    w.zipWithNext().all { (a, b) -> b.date == a.date.plusDays(1) }
                if (ok) {
                    out += Threat(ThreatType.TREATMENT_WINDOW, ThreatLevel.INFO, w.first().date,
                        "Przez 3 dni temp. maks. ${t(w.minOf { it.tMax })}–${t(w.maxOf { it.tMax })}. " +
                            "Dogodne warunki dla preparatów z kwasem mrówkowym lub tymolem (sprawdź ulotkę).")
                    break
                }
            }
        }

        return out.sortedWith(compareBy<Threat> { it.date }.thenByDescending { it.level.ordinal })
    }

    private fun noFlightThreat(days: List<DailyWeather>, start: Int, len: Int): Threat {
        val first = days[start]
        val last = days[start + len - 1]
        return Threat(ThreatType.NO_FLIGHT_SPELL, ThreatLevel.WARNING, first.date,
            "$len dni chłodu lub deszczu (do ${last.date.dayOfMonth}.${"%02d".format(last.date.monthValue)}). " +
                "Pszczoły nie zbierają pokarmu – sprawdź zapasy.")
    }

    private fun t(v: Double): String = "${v.roundToInt()} °C"

    /** Warunki lotów pszczół na dziś (opis). */
    fun flightSummary(d: DailyWeather): String = when {
        d.goodFlight && d.tMax >= 18 -> "Dobre warunki lotów"
        d.goodFlight -> "Umiarkowane warunki lotów"
        d.tMax < 10 -> "Za zimno na loty"
        d.precipitation >= 2 -> "Deszcz ogranicza loty"
        else -> "Wiatr ogranicza loty"
    }
}
