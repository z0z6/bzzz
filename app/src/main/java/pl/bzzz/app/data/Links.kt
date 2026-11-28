package pl.bzzz.app.data

data class UsefulLink(val title: String, val description: String, val url: String, val group: String)

/** Przydatne strony dla pszczelarzy. */
object Links {
    const val REGISTRY = "https://rejestry.ezdrowie.gov.pl/rpl/search/public"

    val all: List<UsefulLink> = listOf(
        UsefulLink("Główny Inspektorat Weterynarii", "Komunikaty o chorobach, przepisy, kontakty do powiatowych lekarzy weterynarii", "https://www.wetgiw.gov.pl", "Urzędy i zgłoszenia"),
        UsefulLink("Rejestr produktów leczniczych", "Aktualnie dopuszczone leki: Rodzaj produktu → weterynaryjne, gatunek → pszczoła", REGISTRY, "Urzędy i zgłoszenia"),
        UsefulLink("Inspekcja Ochrony Roślin (PIORiN)", "Zgłaszanie podejrzenia zatrucia pszczół środkami ochrony roślin – wojewódzkie inspektoraty", "https://piorin.gov.pl", "Urzędy i zgłoszenia"),
        UsefulLink("GDOŚ – gatunki inwazyjne", "Lista gatunków obcych, m.in. szerszeń azjatycki (Vespa velutina)", "https://www.gov.pl/web/gdos/lista-igo-stwarzajacych-zagrozenie-dla-uniipolski", "Urzędy i zgłoszenia"),
        UsefulLink("iNaturalist", "Zgłaszanie obserwacji szerszenia azjatyckiego i innych gatunków", "https://www.inaturalist.org", "Urzędy i zgłoszenia"),
        UsefulLink("ARiMR", "Wsparcie i dopłaty dla pszczelarzy, Platforma Usług Elektronicznych", "https://www.gov.pl/web/arimr", "Urzędy i zgłoszenia"),
        UsefulLink("PIWet-PIB w Puławach", "Państwowy Instytut Weterynaryjny – badania, instrukcje pobierania próbek (np. przy zatruciach)", "https://www.piwet.pulawy.pl", "Nauka i diagnostyka"),
        UsefulLink("Instytut Ogrodnictwa – PIB", "Zakład Pszczelnictwa w Puławach: badania, poradniki, szkolenia", "https://www.inhort.pl", "Nauka i diagnostyka"),
        UsefulLink("EFSA – zdrowie pszczół", "Europejski Urząd ds. Bezpieczeństwa Żywności: raporty o zdrowiu pszczół", "https://www.efsa.europa.eu/en/topics/topic/bee-health", "Nauka i diagnostyka"),
        UsefulLink("Polski Związek Pszczelarski", "Ogólnopolska organizacja pszczelarzy", "https://www.zwiazek-pszczelarski.pl", "Społeczność i wiedza"),
        UsefulLink("Portal Pszczelarski", "Aktualności, porady i artykuły dla pszczelarzy", "https://www.portalpszczelarski.pl", "Społeczność i wiedza"),
        UsefulLink("Pasieka24", "Portal i biblioteczka pszczelarza, m.in. kompendium o warrozie", "https://www.pasieka24.pl", "Społeczność i wiedza"),
        UsefulLink("IMGW – ostrzeżenia meteo", "Oficjalne ostrzeżenia meteorologiczne dla Polski", "https://meteo.imgw.pl", "Pogoda"),
        UsefulLink("Open-Meteo", "Źródło prognozy używanej w aplikacji", "https://open-meteo.com", "Pogoda")
    )
}
