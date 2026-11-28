package pl.bzzz.app.data

/**
 * Orientacyjny wykaz preparatów i środków. Lista leków na podstawie zestawień pozwoleń
 * na dopuszczenie do obrotu w Polsce (stan wiedzy 2025/2026). Status może się zmieniać –
 * aktualność zawsze sprawdzaj w Rejestrze Produktów Leczniczych.
 */
enum class RemedyKind(val label: String) {
    DRUG("Lek weterynaryjny"),
    METHOD("Metoda / zabieg"),
    HYGIENE("Higiena i dezynfekcja"),
    SUPPORT("Wsparcie rodziny")
}

data class Remedy(
    val name: String,
    val kind: RemedyKind,
    val substance: String,
    val form: String,
    val targets: Set<DiseaseType>,
    val whenToUse: String,
    val notes: String,
    val organic: Boolean = false
)

object Medicines {

    private val V = setOf(DiseaseType.VARROA)

    val all: List<Remedy> = listOf(
        // -------------------------------------------------- leki przeciwwarrozowe
        Remedy("Apiwarol", RemedyKind.DRUG, "amitraza", "tabletki do odymiania", V,
            "Zabiegi wczesnowiosenne i jesienne, poza pożytkiem.",
            "Polski preparat (Biowet Puławy). Działa na roztocze na pszczołach – nie dociera do czerwiu zasklepionego."),
        Remedy("Biowar 500", RemedyKind.DRUG, "amitraza", "paski do zawieszenia w gnieździe", V,
            "Długotrwały zabieg po miodobraniu (zwykle od późnego lata).",
            "Polski preparat (Biowet Puławy). Paski usuwa się po czasie wskazanym w ulotce."),
        Remedy("Apivar", RemedyKind.DRUG, "amitraza", "paski", V,
            "Po ostatnim miodobraniu.",
            "Paski działające kilka tygodni; po zabiegu oceń osyp."),
        Remedy("Bayvarol", RemedyKind.DRUG, "flumetryna", "paski", V,
            "Po miodobraniu.",
            "Opisywana jest oporność roztoczy na pyretroidy – sprawdź skuteczność i rotuj substancje."),
        Remedy("PolyVar Yellow", RemedyKind.DRUG, "flumetryna", "taśma zakładana w wylotku", V,
            "Okres poza pożytkiem, zgodnie z ulotką.",
            "Pszczoły ocierają się o taśmę przy wylotku. Oporność na pyretroidy – rotuj substancje."),
        Remedy("Apiguard", RemedyKind.DRUG, "tymol", "żel w tacce", V,
            "Latem po miodobraniu, w zakresie temperatur z ulotki.",
            "Zwykle dwie aplikacje w odstępie. Dopuszczony w pasiekach ekologicznych.", organic = true),
        Remedy("Thymovar", RemedyKind.DRUG, "tymol", "płytki nasączone", V,
            "Latem po miodobraniu; skuteczność zależy od temperatury.",
            "Dopuszczony w pasiekach ekologicznych. W upale może niepokoić pszczoły.", organic = true),
        Remedy("ApiLife Var", RemedyKind.DRUG, "tymol + olejki eteryczne (eukaliptol, mentol, kamfora)", "płytki", V,
            "Latem po miodobraniu, kilka płytek w odstępach.",
            "Dopuszczony w pasiekach ekologicznych.", organic = true),
        Remedy("Api-Bioxal", RemedyKind.DRUG, "kwas szczawiowy", "proszek – do skrapiania lub sublimacji", V,
            "Okres bezczerwiowy (zima) lub rój/odkład bez czerwiu zasklepionego.",
            "Nie działa na roztocze w czerwiu zasklepionym. Przy sublimacji stosuj ochronę dróg oddechowych. Dopuszczony w pasiekach ekologicznych.", organic = true),
        Remedy("Oxybee", RemedyKind.DRUG, "kwas szczawiowy + olejki eteryczne", "roztwór do skrapiania", V,
            "Okres bezczerwiowy.",
            "Dopuszczony w pasiekach ekologicznych.", organic = true),
        Remedy("VarroMed", RemedyKind.DRUG, "kwas mrówkowy + kwas szczawiowy", "roztwór do skrapiania", V,
            "Wg ulotki – także w okresach z czerwiem.",
            "Dostępność w Polsce bywała ograniczona – sprawdź u lekarza weterynarii.", organic = true),
        Remedy("Preparaty z kwasem mrówkowym (paski)", RemedyKind.DRUG, "kwas mrówkowy", "paski żelowe", V,
            "Latem po miodobraniu, tylko w zakresie temperatur z ulotki.",
            "Kwas mrówkowy działa także na roztocze w czerwiu zasklepionym. W upale ryzyko strat matki i czerwiu.", organic = true),

        // ---------------------------------------------------- metody biotechniczne
        Remedy("Ramka pracy", RemedyKind.METHOD, "—", "wycinanie czerwiu trutowego", V,
            "Maj–czerwiec, co ok. 7–9 dni.",
            "Roztocze chętnie rozmnażają się w czerwiu trutowym – wycięcie zasklepionego czerwiu trutowego usuwa je z rodziny."),
        Remedy("Przerwa w czerwieniu", RemedyKind.METHOD, "—", "izolator matki, odkład, rój sztuczny", V,
            "Latem, po pożytku.",
            "Brak czerwiu zasklepionego sprawia, że zabieg kwasem szczawiowym działa na prawie wszystkie roztocze."),
        Remedy("Monitoring osypu", RemedyKind.METHOD, "—", "wkładka dennicowa, próba cukru pudru lub alkoholowa", V,
            "Od wiosny do jesieni, regularnie.",
            "Orientacyjnie: latem ok. 3 roztocza na 100 pszczół oznacza potrzebę pilnego działania."),
        Remedy("Przesiedlenie na węzę (strząsanie)", RemedyKind.METHOD, "—", "przeniesienie pszczół na nowe ramki", setOf(DiseaseType.EFB, DiseaseType.NOSEMA, DiseaseType.CHALKBROOD),
            "W sezonie, przy pożytku.",
            "Usuwa z rodziny skażone plastry. Przy zgnilcu amerykańskim decyzję podejmuje wyłącznie Powiatowy Lekarz Weterynarii."),
        Remedy("Wymiana matki", RemedyKind.METHOD, "—", "matka z linii o dobrym zachowaniu higienicznym", setOf(DiseaseType.CHALKBROOD, DiseaseType.SACBROOD, DiseaseType.EFB, DiseaseType.DWV, DiseaseType.CBPV),
            "Sezon, najlepiej z pewnej hodowli.",
            "Pszczoły higieniczne szybciej usuwają chory czerw."),
        Remedy("Osłony wylotków", RemedyKind.METHOD, "—", "kagańce, zwężki", setOf(DiseaseType.VESPA_VELUTINA),
            "Od lata do jesieni.",
            "Utrudniają polowanie szerszeni. Nie stosuj nieselektywnych pułapek."),

        // ------------------------------------------------------------- higiena
        Remedy("Opalanie palnikiem", RemedyKind.HYGIENE, "—", "korpusy, dennice, ramki drewniane", setOf(DiseaseType.EFB, DiseaseType.NOSEMA, DiseaseType.CHALKBROOD, DiseaseType.WAX_MOTH),
            "Przy każdej wymianie sprzętu.",
            "Przy zgnilcu amerykańskim sposób dezynfekcji wskazuje Powiatowy Lekarz Weterynarii."),
        Remedy("Opary kwasu octowego", RemedyKind.HYGIENE, "kwas octowy 80%", "odkażanie przechowywanych plastrów", setOf(DiseaseType.NOSEMA, DiseaseType.WAX_MOTH),
            "Po sezonie, w szczelnym magazynie.",
            "Substancja żrąca – rękawice, okulary, wietrzenie. Plastry przewietrz przed użyciem."),
        Remedy("Mrożenie plastrów", RemedyKind.HYGIENE, "—", "zamrażarka", setOf(DiseaseType.WAX_MOTH),
            "Przed przechowaniem plastrów.",
            "Co najmniej 24 h – zabija wszystkie stadia barciaka."),
        Remedy("Regularna wymiana plastrów", RemedyKind.HYGIENE, "—", "min. 1/3 plastrów rocznie", setOf(DiseaseType.AFB, DiseaseType.EFB, DiseaseType.NOSEMA, DiseaseType.CHALKBROOD),
            "Każdy sezon.",
            "Stare, ciemne plastry gromadzą zarodniki i przetrwalniki."),

        // ------------------------------------------------------------- wsparcie
        Remedy("Podkarmianie", RemedyKind.SUPPORT, "syrop cukrowy / ciasto", "podkarmiaczka", setOf(DiseaseType.NOSEMA, DiseaseType.EFB, DiseaseType.CBPV),
            "Przy braku zapasów, po pożytku, przed zimą.",
            "Nigdy nie podawaj obcego miodu – to droga zawleczenia zgnilca."),
        Remedy("Dobre stanowisko", RemedyKind.SUPPORT, "—", "suche, osłonięte od wiatru, nasłonecznione", setOf(DiseaseType.NOSEMA, DiseaseType.CHALKBROOD),
            "Przy zakładaniu lub przenoszeniu pasieki.",
            "Wilgoć i chłód sprzyjają grzybicom i nosemozie.")
    )

    /** Choroby, na które nie ma zarejestrowanych leków – kluczowa informacja dla pszczelarza. */
    fun noDrugNote(t: DiseaseType): String? = when (t) {
        DiseaseType.AFB -> "Brak leczenia – antybiotyków u pszczół stosować nie wolno. Zgłoś podejrzenie Powiatowemu Lekarzowi Weterynarii; on decyduje o postępowaniu."
        DiseaseType.EFB -> "Brak zarejestrowanych leków. Podstawą są wzmocnienie rodziny, wymiana plastrów i matki."
        DiseaseType.NOSEMA -> "W UE brak zarejestrowanych leków przeciw nosemozie – podstawą jest profilaktyka i higiena."
        DiseaseType.CHALKBROOD, DiseaseType.SACBROOD -> "Brak leków – pomaga poprawa warunków w ulu i wymiana matki."
        DiseaseType.DWV, DiseaseType.CBPV -> "Na wirusy nie ma leków – zwalczaj warrozę i wzmacniaj rodziny."
        DiseaseType.AETHINA, DiseaseType.TROPILAELAPS -> "Postępowanie określa Inspekcja Weterynaryjna – nie lecz samodzielnie."
        DiseaseType.POISONING -> "Brak antidotum – zabezpiecz próbki i zgłoś zdarzenie inspekcji."
        DiseaseType.VESPA_VELUTINA -> "Nie usuwaj gniazda samodzielnie – zgłoś je do RDOŚ."
        else -> null
    }

    fun forDisease(t: DiseaseType): List<Remedy> = all.filter { t in it.targets }

    fun search(q: String, filter: RemedyKind?): List<Remedy> {
        val s = q.trim().lowercase()
        return all.filter { r ->
            (filter == null || r.kind == filter) &&
                (s.isEmpty() || r.name.lowercase().contains(s) || r.substance.lowercase().contains(s) ||
                    r.form.lowercase().contains(s) || r.targets.any { it.shortName.lowercase().contains(s) })
        }
    }
}
