package pl.bzzz.app.domain

import pl.bzzz.app.data.DiseaseType
import pl.bzzz.app.data.DiseaseType.ACARAPIS
import pl.bzzz.app.data.DiseaseType.AETHINA
import pl.bzzz.app.data.DiseaseType.AFB
import pl.bzzz.app.data.DiseaseType.CBPV
import pl.bzzz.app.data.DiseaseType.CHALKBROOD
import pl.bzzz.app.data.DiseaseType.DWV
import pl.bzzz.app.data.DiseaseType.EFB
import pl.bzzz.app.data.DiseaseType.NOSEMA
import pl.bzzz.app.data.DiseaseType.POISONING
import pl.bzzz.app.data.DiseaseType.SACBROOD
import pl.bzzz.app.data.DiseaseType.TROPILAELAPS
import pl.bzzz.app.data.DiseaseType.VARROA
import pl.bzzz.app.data.DiseaseType.VESPA_VELUTINA
import pl.bzzz.app.data.DiseaseType.WAX_MOTH

data class Symptom(val id: String, val label: String, val weights: Map<DiseaseType, Double>)

data class SymptomGroup(val title: String, val hint: String, val items: List<Symptom>)

data class SymptomMatch(val type: DiseaseType, val score: Double, val share: Double, val matched: List<String>) {
    val strength: String
        get() = when {
            score >= 4.5 -> "Silne dopasowanie"
            score >= 2.5 -> "Umiarkowane dopasowanie"
            else -> "Słabe dopasowanie"
        }
}

/**
 * Ankieta objawów działająca bez internetu. Wagi odzwierciedlają, jak bardzo dany objaw
 * jest charakterystyczny (5 = niemal patognomoniczny, 1 = mało swoisty, ujemne = przemawia przeciw).
 */
object SymptomChecker {

    val groups: List<SymptomGroup> = listOf(
        SymptomGroup(
            "Czerw", "Wyjmij plaster z czerwiem i obejrzyj go pod światło",
            listOf(
                Symptom("brood_ok", "Czerw zwarty, larwy perłowobiałe, wieczka wypukłe",
                    mapOf(AFB to -2.5, EFB to -2.0, SACBROOD to -1.5, CHALKBROOD to -1.5, VARROA to -0.5, TROPILAELAPS to -1.0)),
                Symptom("brood_spotty", "Czerw rozstrzelony (dużo pustych komórek między zasklepionymi)",
                    mapOf(AFB to 1.0, EFB to 1.0, VARROA to 1.0, SACBROOD to 0.7, CHALKBROOD to 0.7, TROPILAELAPS to 1.0, DWV to 0.5)),
                Symptom("caps_sunken", "Wieczka zapadnięte, ciemniejsze, z dziurkami",
                    mapOf(AFB to 3.0, SACBROOD to 0.7, VARROA to 0.3)),
                Symptom("ropy", "Test zapałki: masa w komórce ciągnie się brązową nitką (1–3 cm)",
                    mapOf(AFB to 5.0, EFB to 0.5)),
                Symptom("scales", "Ciemne strupy mocno przyklejone do dolnej ścianki komórki",
                    mapOf(AFB to 3.0, EFB to 0.5)),
                Symptom("twisted", "Larwy w czerwiu otwartym skręcone, żółte lub brązowe, giną przed zasklepieniem",
                    mapOf(EFB to 4.0, SACBROOD to 0.5)),
                Symptom("sac", "Larwa jak woreczek z płynem, ciemna główka („łódeczka”)",
                    mapOf(SACBROOD to 4.5, EFB to 0.3)),
                Symptom("mummies", "Twarde białe, szare lub czarne „mumie” w komórkach albo na dennicy",
                    mapOf(CHALKBROOD to 5.0)),
                Symptom("bald", "„Łysy czerw” w rzędach (odsłonięte poczwarki), oprzędy",
                    mapOf(WAX_MOTH to 3.0, VARROA to 0.3))
            )
        ),
        SymptomGroup(
            "Zapach", "Powąchaj otwarty ul lub wyjęty plaster",
            listOf(
                Symptom("smell_glue", "Zapach kleju stolarskiego / zgnilizny",
                    mapOf(AFB to 2.0, EFB to 0.8)),
                Symptom("smell_sour", "Kwaśny zapach",
                    mapOf(EFB to 2.0)),
                Symptom("smell_ferment", "Zapach fermentacji lub zgniłych owoców, wyciekający miód",
                    mapOf(AETHINA to 3.0))
            )
        ),
        SymptomGroup(
            "Pszczoły dorosłe", "Obejrzyj pszczoły na plastrach i przed ulem",
            listOf(
                Symptom("mites", "Owalne, brązowe roztocza (ok. 1,6 mm) na pszczołach lub w komórkach",
                    mapOf(VARROA to 5.0)),
                Symptom("fast_mites", "Drobne, wydłużone, szybko biegające roztocza (ok. 1 mm)",
                    mapOf(TROPILAELAPS to 5.0, VARROA to 0.5)),
                Symptom("wings", "Młode pszczoły ze zdeformowanymi, pomarszczonymi skrzydłami",
                    mapOf(DWV to 4.0, VARROA to 2.5)),
                Symptom("black", "Czarne, błyszczące, bezwłose, drżące pszczoły",
                    mapOf(CBPV to 4.5)),
                Symptom("crawling", "Pszczoły pełzają, nie mogą latać, skrzydła rozstawione (K)",
                    mapOf(ACARAPIS to 3.0, CBPV to 1.5, NOSEMA to 1.0, POISONING to 1.0)),
                Symptom("diarrhea", "Ślady kału na ramkach, wylotku lub przedniej ściance ula",
                    mapOf(NOSEMA to 4.0)),
                Symptom("mass_dead", "Nagle wiele martwych pszczół przed ulami, często w kilku ulach naraz",
                    mapOf(POISONING to 4.0, CBPV to 1.5)),
                Symptom("proboscis", "Martwe lub drgające pszczoły z wysuniętym języczkiem",
                    mapOf(POISONING to 3.0)),
                Symptom("weak_spring", "Rodzina słabnie lub wolno rozwija się wiosną",
                    mapOf(NOSEMA to 1.5, VARROA to 1.0, ACARAPIS to 0.7)),
                Symptom("collapse", "Gwałtowne wyludnienie rodziny późnym latem lub jesienią",
                    mapOf(VARROA to 3.0, DWV to 1.5))
            )
        ),
        SymptomGroup(
            "Szkodniki i drapieżniki", "Sprawdź plastry, dennicę i okolice wylotka",
            listOf(
                Symptom("galleries", "Oprzędy, chodniki w plastrach, kokony na ramkach",
                    mapOf(WAX_MOTH to 5.0)),
                Symptom("beetles", "Małe ciemne chrząszcze (5–7 mm) uciekające od światła lub larwy z kolcami",
                    mapOf(AETHINA to 5.0)),
                Symptom("hawking", "Szerszenie zawisają przed wylotkiem i łapią pszczoły",
                    mapOf(VESPA_VELUTINA to 3.0)),
                Symptom("dark_hornet", "Szerszeń ciemny, z pomarańczowym pasem na odwłoku i żółtymi końcówkami nóg",
                    mapOf(VESPA_VELUTINA to 5.0))
            )
        ),
        SymptomGroup(
            "Okoliczności", "Co działo się w pasiece i okolicy",
            listOf(
                Symptom("spraying", "Niedawne opryski pól lub sadów w okolicy",
                    mapOf(POISONING to 2.5)),
                Symptom("no_treat", "W tym roku nie było zabiegu przeciwwarrozowego lub osyp jest wysoki",
                    mapOf(VARROA to 2.5, DWV to 1.0)),
                Symptom("wet", "Ul wilgotny i chłodny, rodzina słaba",
                    mapOf(CHALKBROOD to 1.5, NOSEMA to 1.0, EFB to 0.5)),
                Symptom("bought", "Niedawny zakup pszczół, matek lub używanego sprzętu",
                    mapOf(AFB to 1.0, AETHINA to 0.5, TROPILAELAPS to 0.5))
            )
        )
    )

    private val byId: Map<String, Symptom> = groups.flatMap { it.items }.associateBy { it.id }

    fun label(id: String): String = byId[id]?.label ?: id

    fun evaluate(selected: Set<String>): List<SymptomMatch> {
        if (selected.isEmpty()) return emptyList()
        val symptoms = selected.mapNotNull { byId[it] }
        val scores = DiseaseType.entries.associateWith { d -> symptoms.sumOf { it.weights[d] ?: 0.0 } }
        val positive = scores.values.filter { it > 0 }.sum().coerceAtLeast(1e-6)
        return scores
            .filter { it.value > 0.0 }
            .map { (d, sc) ->
                SymptomMatch(
                    type = d,
                    score = sc,
                    share = sc / positive,
                    matched = symptoms.filter { (it.weights[d] ?: 0.0) > 0 }.map { it.label }
                )
            }
            .sortedByDescending { it.score }
            .take(5)
    }

    /** Opis obserwacji dla modelu AI. */
    fun describe(selected: Set<String>): String =
        if (selected.isEmpty()) "Pszczelarz nie zaznaczył objawów w ankiecie."
        else groups.joinToString("\n") { g ->
            val chosen = g.items.filter { it.id in selected }
            if (chosen.isEmpty()) "" else "${g.title}: " + chosen.joinToString("; ") { it.label }
        }.trim()

    /** Badania potwierdzające – podpowiedź niezależna od AI. */
    fun confirmatoryTests(t: DiseaseType): List<String> = when (t) {
        VARROA -> listOf("Próba cukru pudru lub alkoholowa na ok. 300 pszczołach", "Osyp naturalny na wkładce dennicowej przez kilka dni")
        AFB -> listOf("Test zapałki w podejrzanej komórce", "Badanie laboratoryjne próbki plastra – zleca Powiatowy Lekarz Weterynarii")
        EFB -> listOf("Badanie laboratoryjne próbki czerwiu (odróżnienie od zgnilca amerykańskiego)")
        NOSEMA -> listOf("Badanie mikroskopowe ok. 30–60 pszczół zbieraczek z wylotka")
        CHALKBROOD -> listOf("Obejrzenie dennicy i komórek – twarde mumie są charakterystyczne")
        ACARAPIS -> listOf("Badanie laboratoryjne tchawek pszczół")
        DWV, CBPV, SACBROOD -> listOf("Badanie laboratoryjne (PCR) – w praktyce rozpoznanie po objawach i wykluczenie innych chorób")
        WAX_MOTH -> listOf("Przegląd plastrów pod światło – oprzędy i chodniki")
        AETHINA, TROPILAELAPS -> listOf("Zabezpiecz okaz w alkoholu; identyfikację prowadzi Inspekcja Weterynaryjna")
        VESPA_VELUTINA -> listOf("Zdjęcie owada z bliska (odwłok i nogi) – do zgłoszenia w RDOŚ / iNaturalist")
        POISONING -> listOf("Próbka martwych pszczół (min. ok. 100 g) zamrożona do badań toksykologicznych", "Próbki roślin z okolicy")
        else -> emptyList()
    }
}
