package pl.pszczelistraznik.app.data

/**
 * Baza wiedzy. Treści mają charakter poradnikowy – nie zastępują lekarza weterynarii
 * ani ulotki produktu leczniczego. Przed użyciem leku sprawdź jego aktualne
 * dopuszczenie do obrotu w Polsce i zapisz zabieg w dokumentacji leczenia pasieki.
 */
data class DiseaseInfo(
    val type: DiseaseType,
    val summary: String,
    val symptoms: List<String>,
    val prevention: List<String>,
    val actions: List<String>,
    val officialReport: String? = null
)

object Knowledge {

    val diseases: List<DiseaseInfo> = listOf(
        DiseaseInfo(
            DiseaseType.VARROA,
            "Najgroźniejszy pasożyt pszczoły miodnej. Roztocze żeruje na czerwiu i dorosłych pszczołach, " +
                "przenosi wirusy (zwłaszcza DWV). Nieleczona rodzina zwykle ginie w ciągu 1–3 lat.",
            symptoms = listOf(
                "Brązowe, owalne roztocza (ok. 1,6 mm) na pszczołach i w komórkach czerwiu trutowego",
                "Młode pszczoły ze zdeformowanymi skrzydłami i skróconym odwłokiem",
                "Rozstrzelony czerw, nadgryzione wieczka",
                "Wysoki osyp naturalny na wkładce dennicowej",
                "Gwałtowne osłabienie rodziny późnym latem i jesienią"
            ),
            prevention = listOf(
                "Monitoruj regularnie: wkładka dennicowa (osyp naturalny) albo próba cukru pudru / alkoholowa na ok. 300 pszczołach",
                "Orientacyjny próg latem: ok. 3 roztocza na 100 pszczół – trzeba działać od razu",
                "Wycinaj czerw trutowy z ramki pracy (maj–czerwiec)",
                "Wykorzystuj przerwę w czerwieniu (izolacja matki, odkłady, rój sztuczny)",
                "Stosuj dennice osiatkowane, utrzymuj silne rodziny i młode matki",
                "Uzgadniaj terminy zabiegów z sąsiednimi pasiekami – reinwazja z okolicy niweczy leczenie"
            ),
            actions = listOf(
                "Zabieg letni zaraz po ostatnim miodobraniu (lipiec–sierpień) – np. preparaty z kwasem mrówkowym albo tymolem; działają tylko w zakresie temperatur z ulotki",
                "Zabieg zimowy w okresie bezczerwiowym (zwykle listopad–grudzień) – preparaty z kwasem szczawiowym",
                "Przy wysokiej inwazji – preparaty z amitrazą (paski, odymianie) lub flumetryną; zmieniaj substancje czynne, by ograniczać oporność",
                "Używaj wyłącznie leków dopuszczonych do obrotu w Polsce, ściśle według ulotki, nie w trakcie pożytku",
                "Każdy zabieg wpisz do dokumentacji leczenia pasieki",
                "Po zabiegu sprawdź skuteczność (osyp na wkładce)"
            )
        ),
        DiseaseInfo(
            DiseaseType.AFB,
            "Bardzo zaraźliwa bakteryjna choroba czerwiu zasklepionego. Przetrwalniki bakterii zachowują " +
                "zakaźność przez dziesiątki lat w sprzęcie, wosku i miodzie.",
            symptoms = listOf(
                "Rozstrzelony czerw, zapadnięte, ciemne, często podziurawione wieczka",
                "Rozkładająca się larwa tworzy brązową, ciągliwą masę – „test zapałki”: wyciąga się nitka na 1–3 cm",
                "Zaschnięte strupy mocno przylegające do dolnej ścianki komórki",
                "Nieprzyjemny zapach przypominający klej stolarski"
            ),
            prevention = listOf(
                "Nie kupuj pszczół, matek ani używanego sprzętu z niepewnego źródła",
                "Nigdy nie podkarmiaj pszczół obcym miodem",
                "Wymieniaj co roku co najmniej 1/3 plastrów",
                "Zapobiegaj rabunkom, zwężaj wylotki w okresach bezpożytkowych",
                "Dezynfekuj sprzęt (opalanie palnikiem), utrzymuj silne rodziny",
                "Okresowo badaj osyp zimowy lub miód na obecność przetrwalników"
            ),
            actions = listOf(
                "Nie lecz samodzielnie – stosowanie antybiotyków u pszczół jest niedozwolone",
                "Nie przenoś rodzin, plastrów, miodu ani sprzętu z pasieki",
                "Zamknij dostęp do porażonych uli, ogranicz rabunki",
                "Dalsze postępowanie (przesiedlenie, spalenie, dezynfekcję) określa Powiatowy Lekarz Weterynarii"
            ),
            officialReport = "Choroba zwalczana z urzędu. Już samo PODEJRZENIE należy niezwłocznie zgłosić " +
                "Powiatowemu Lekarzowi Weterynarii. Brak zgłoszenia jest karany."
        ),
        DiseaseInfo(
            DiseaseType.EFB,
            "Bakteryjna choroba czerwiu otwartego. Często nasila się wiosną przy niedoborze pokarmu i pyłku " +
                "lub w osłabionych rodzinach.",
            symptoms = listOf(
                "Larwy giną przed zasklepieniem, są skręcone, przesunięte w komórce",
                "Barwa larw zmienia się z perłowobiałej na żółtą, potem brązową",
                "Widoczne białe tchawki, kwaśny zapach",
                "Masa rozkładowa słabo ciągliwa (w odróżnieniu od zgnilca amerykańskiego)"
            ),
            prevention = listOf(
                "Utrzymuj silne rodziny z młodymi matkami",
                "Zapewnij pożytek pyłkowy i zapasy wiosną",
                "Regularnie wymieniaj plastry, dbaj o higienę sprzętu"
            ),
            actions = listOf(
                "Objawy łatwo pomylić ze zgnilcem amerykańskim – skonsultuj się z lekarzem weterynarii i oddaj próbkę do badania",
                "Usuń najbardziej porażone plastry z czerwiem",
                "Rozważ przesiedlenie rodziny na nową węzę (metoda strząsania) i wymianę matki",
                "Wzmocnij rodzinę, zapewnij pokarm"
            )
        ),
        DiseaseInfo(
            DiseaseType.NOSEMA,
            "Choroba pszczół dorosłych wywoływana przez mikrosporydia (Vairimorpha/Nosema apis i ceranae). " +
                "Skraca życie pszczół i hamuje wiosenny rozwój.",
            symptoms = listOf(
                "Biegunka: ślady kału na ramkach, wylotku i przedniej ściance ula (zwłaszcza N. apis)",
                "Osłabienie rodziny wiosną, wolny rozwój, osyp zimowy",
                "N. ceranae często przebiega bez biegunki – potrzebne badanie mikroskopowe",
                "Rozpoznanie pewne: badanie laboratoryjne ok. 30–60 pszczół zbieraczek"
            ),
            prevention = listOf(
                "Dobre zapasy zimowe – unikaj zimowania na miodzie spadziowym",
                "Suche, osłonięte, nasłonecznione stanowisko pasieki",
                "Wymiana plastrów i dezynfekcja (np. opary kwasu octowego w przechowalni, z zachowaniem BHP)",
                "Młode matki, ograniczanie stresu (częste przeglądy w chłodzie)"
            ),
            actions = listOf(
                "W UE brak zarejestrowanych leków przeciw nosemozie – podstawą jest profilaktyka",
                "Przesiedl rodzinę na czyste, zdezynfekowane plastry",
                "Słabe, porażone rodziny łącz z silnymi dopiero po potwierdzeniu, że silna jest zdrowa",
                "Zapewnij wiosną pokarm białkowy (pyłek)"
            )
        ),
        DiseaseInfo(
            DiseaseType.CHALKBROOD,
            "Grzybicza choroba czerwiu. Sprzyja jej wilgoć, chłód i słabe rodziny.",
            symptoms = listOf(
                "„Mumie” larw – twarde, białe lub szaroczarne, przypominające kawałki kredy",
                "Mumie w komórkach, na dennicy i przed wylotkiem",
                "Rozstrzelony czerw"
            ),
            prevention = listOf(
                "Suche, przewiewne stanowisko, dobra wentylacja ula",
                "Silne rodziny, ocieplenie gniazda wiosną",
                "Matki z linii o dobrym zachowaniu higienicznym"
            ),
            actions = listOf(
                "Usuń mocno porażone plastry, oczyść dennicę",
                "Wymień matkę na pochodzącą z rodziny odpornej",
                "Popraw wentylację i warunki stanowiska"
            )
        ),
        DiseaseInfo(
            DiseaseType.ACARAPIS,
            "Roztocz (świdraczek) żyjący w tchawkach pszczół dorosłych. Choroba zwykle ujawnia się wiosną.",
            symptoms = listOf(
                "Pszczoły pełzające przed ulem, niezdolne do lotu",
                "Rozstawione skrzydła (w kształcie litery K)",
                "Rozpoznanie wymaga badania laboratoryjnego tchawek"
            ),
            prevention = listOf("Silne rodziny, młode matki", "Unikaj zakupu pszczół z nieznanego źródła"),
            actions = listOf(
                "Potwierdź rozpoznanie w laboratorium",
                "Niektóre zabiegi przeciwwarrozowe ograniczają także świdraczka – skonsultuj z lekarzem weterynarii"
            )
        ),
        DiseaseInfo(
            DiseaseType.DWV,
            "Wirus ściśle powiązany z warrozą – roztocze przenosi go i aktywuje. Bez kontroli warrozy " +
                "staje się główną przyczyną zimowych strat.",
            symptoms = listOf(
                "Młode pszczoły z pomarszczonymi, zdeformowanymi skrzydłami",
                "Skrócony, rozdęty odwłok, pszczoły wyrzucane z ula",
                "Gwałtowny spadek liczebności jesienią"
            ),
            prevention = listOf(
                "Skuteczne i terminowe zwalczanie warrozy",
                "Zdrowe pszczoły zimowe – zabieg letni najpóźniej w sierpniu"
            ),
            actions = listOf(
                "Brak leku na wirusa – natychmiast oceń inwazję warrozy i przeprowadź zabieg",
                "Rozważ wymianę matki i łączenie słabych rodzin (jeśli są zdrowe)"
            )
        ),
        DiseaseInfo(
            DiseaseType.CBPV,
            "Wirusowa choroba pszczół dorosłych, często masowa w okresie dużego zagęszczenia w ulu.",
            symptoms = listOf(
                "Drżące pszczoły, rozstawione skrzydła, pełzanie przed ulem",
                "Czarne, błyszczące, pozbawione włosków pszczoły",
                "Stosy martwych pszczół przy wylotku (objawy podobne do zatrucia!)"
            ),
            prevention = listOf(
                "Unikaj przegęszczenia – poszerzaj gniazdo w porę",
                "Zapewnij ciągły pożytek, nie przetrzymuj rodzin długo bez lotu"
            ),
            actions = listOf(
                "Brak leczenia – wymień matkę, rozładuj zagęszczenie",
                "Przy masowych objawach skonsultuj się z lekarzem weterynarii i wyklucz zatrucie"
            )
        ),
        DiseaseInfo(
            DiseaseType.SACBROOD,
            "Wirusowa choroba czerwiu, zwykle wiosną. Często ustępuje samoistnie przy dobrym pożytku.",
            symptoms = listOf(
                "Larwy w kształcie woreczka wypełnionego płynem, ciemne końce głowowe („łódeczki”)",
                "Pojedyncze nadgryzione wieczka, rozstrzelony czerw"
            ),
            prevention = listOf("Silne rodziny, dobre zaopatrzenie w pyłek", "Matki z rodzin odpornych"),
            actions = listOf("Wzmocnij rodzinę, zapewnij pokarm", "Przy uporczywych objawach wymień matkę")
        ),
        DiseaseInfo(
            DiseaseType.WAX_MOTH,
            "Barciak większy i mniejszy niszczą plastry – szczególnie w słabych rodzinach i w przechowalni.",
            symptoms = listOf(
                "Oprzędy i chodniki w plastrach, kokony przytwierdzone do ramek",
                "Rzędy „łysego czerwiu” (odsłonięte poczwarki)",
                "Odchody gąsienic na dennicy"
            ),
            prevention = listOf(
                "Utrzymuj tylko silne rodziny, nie dawaj im więcej plastrów, niż obsiadają",
                "Przechowuj plastry w chłodnym, jasnym, przewiewnym miejscu",
                "Mrożenie plastrów (co najmniej 24 h) zabija wszystkie stadia",
                "Regularnie przetapiaj stare plastry"
            ),
            actions = listOf(
                "Usuń i przetop zniszczone plastry",
                "Zabezpiecz przechowalnię (np. opary kwasu octowego – z zachowaniem BHP)"
            )
        ),
        DiseaseInfo(
            DiseaseType.AETHINA,
            "Egzotyczny chrząszcz z Afryki, w Europie notowany na południu Włoch. Larwy niszczą plastry " +
                "i powodują fermentację miodu.",
            symptoms = listOf(
                "Ciemnobrązowe lub czarne chrząszcze 5–7 mm z buławkowatymi czułkami, szybko uciekające od światła",
                "Kremowe larwy (do ok. 1 cm) z kolcami na grzbiecie, w plastrach",
                "Śluzowata masa, fermentujący, wyciekający miód o zapachu zgniłych pomarańczy"
            ),
            prevention = listOf(
                "Nie sprowadzaj pszczół, matek i sprzętu z rejonów występowania",
                "Kontroluj przesyłki matek (klateczki, pszczoły towarzyszące)"
            ),
            actions = listOf(
                "Zabezpiecz okaz w zamkniętym pojemniku (np. w alkoholu), nie wynoś sprzętu z pasieki",
                "Nie przemieszczaj rodzin"
            ),
            officialReport = "Choroba zwalczana z urzędu – podejrzenie niezwłocznie zgłoś Powiatowemu Lekarzowi Weterynarii."
        ),
        DiseaseInfo(
            DiseaseType.TROPILAELAPS,
            "Azjatyckie roztocze pasożytujące na czerwiu – rozmnaża się szybciej niż warroza. " +
                "Jego zawleczenie byłoby bardzo groźne dla pasiek w Europie.",
            symptoms = listOf(
                "Małe (ok. 1 mm), wydłużone, czerwonobrązowe roztocza szybko biegające po plastrach",
                "Silnie rozstrzelony czerw, zdeformowane pszczoły",
                "Uciekanie rodzin z ula"
            ),
            prevention = listOf("Nie sprowadzaj pszczół z Azji i rejonów występowania"),
            actions = listOf("Zabezpiecz próbkę, nie przemieszczaj rodzin ani sprzętu"),
            officialReport = "Choroba zwalczana z urzędu – podejrzenie niezwłocznie zgłoś Powiatowemu Lekarzowi Weterynarii."
        ),
        DiseaseInfo(
            DiseaseType.VESPA_VELUTINA,
            "Inwazyjny szerszeń żółtonogi polujący na pszczoły przed wylotkami. W październiku 2026 r. " +
                "pierwsze gniazdo w Polsce znaleziono pod Krakowem – każda obserwacja jest cenna.",
            symptoms = listOf(
                "Szerszeń mniejszy od europejskiego, z ciemnym tułowiem i ciemnym odwłokiem z szerokim żółtopomarańczowym pasem",
                "Charakterystyczne żółte końcówki nóg",
                "Owady „zawisają” w locie przed wylotkami i chwytają powracające zbieraczki",
                "Pszczoły przestają wylatywać (paraliż żerowania), rodzina słabnie",
                "Kuliste gniazda – często wysoko w koronach drzew"
            ),
            prevention = listOf(
                "Zakładaj osłony (kagańce) na wylotki, zwężaj wylotki",
                "Utrzymuj silne rodziny",
                "Nie wieszaj nieselektywnych pułapek – giną w nich rodzime owady"
            ),
            actions = listOf(
                "Zrób zdjęcie owada lub gniazda i zapisz miejsce",
                "Nie usuwaj gniazda samodzielnie",
                "Zgłoś obserwację do Regionalnej Dyrekcji Ochrony Środowiska lub w aplikacji iNaturalist"
            ),
            officialReport = "Gatunek inwazyjny – zgłoś obserwację do RDOŚ (lub GDOŚ) albo w iNaturalist."
        ),
        DiseaseInfo(
            DiseaseType.POISONING,
            "Nagłe masowe upadki pszczół po zabiegach środkami ochrony roślin. Ostrzeżenie sąsiadów " +
                "pozwala im zamknąć lub przenieść ule.",
            symptoms = listOf(
                "Nagle duża liczba martwych i drgających pszczół przed ulami, często w wielu ulach naraz",
                "Pszczoły pełzające, z wysuniętym języczkiem, porażone",
                "Związek czasowy z opryskami pól lub sadów w okolicy"
            ),
            prevention = listOf(
                "Zgłoś lokalizację pasieki w gminie / u sołtysa i poznaj rolników z sąsiedztwa",
                "Poproś o informowanie o planowanych zabiegach – środki szkodliwe dla pszczół stosuje się po zakończeniu ich lotów",
                "W czasie zabiegów w pobliżu zamknij lub przenieś ule (zapewnij wentylację)"
            ),
            actions = listOf(
                "Dokumentuj: zdjęcia, data, godzina, liczba uli, obserwowane opryski",
                "Zbierz próbkę martwych pszczół (min. ok. 100 g), zamroź; zabezpiecz też próbki roślin",
                "Niezwłocznie zgłoś zdarzenie do Wojewódzkiego Inspektoratu Ochrony Roślin i Nasiennictwa oraz Powiatowego Lekarza Weterynarii",
                "Powiadom urząd gminy – pomaga w ustaleniu sprawcy i odszkodowaniu"
            ),
            officialReport = "Podejrzenie zatrucia zgłoś inspekcji ochrony roślin (WIORiN) i Powiatowemu Lekarzowi Weterynarii."
        ),
        DiseaseInfo(
            DiseaseType.OTHER,
            "Inne niepokojące zjawisko – opisz je krótko w notatce przy zgłoszeniu.",
            symptoms = listOf("Nietypowe upadki, zachowanie pszczół lub szkodnik, którego nie ma na liście"),
            prevention = listOf("Regularne przeglądy i notatki z pasieki"),
            actions = listOf("W razie wątpliwości skonsultuj się z lekarzem weterynarii lub kołem pszczelarzy")
        )
    )

    fun info(type: DiseaseType): DiseaseInfo = diseases.first { it.type == type }

    // ------------------------------------------------------------ kalendarz

    data class MonthTip(val month: Int, val name: String, val focus: String, val tasks: List<String>)

    val calendar: List<MonthTip> = listOf(
        MonthTip(1, "Styczeń", "Spokój zimowli", listOf(
            "Nie otwieraj uli; wsłuchaj się w szum kłębu",
            "Sprawdzaj drożność wylotków (śnieg, martwe pszczoły)",
            "Chroń ule przed dzięciołami i myszami",
            "Przygotuj ramki, węzę i plan sezonu")),
        MonthTip(2, "Luty", "Pierwszy oblot", listOf(
            "Obserwuj oblot oczyszczający – ślady biegunki mogą sugerować nosemozę",
            "Oceń osyp na wkładce (martwe pszczoły, roztocza)",
            "Zapewnij poidło w słoneczne dni")),
        MonthTip(3, "Marzec", "Pierwszy przegląd", listOf(
            "Szybki przegląd w ciepły dzień (≥ 12–14 °C): matka, czerw, zapasy",
            "Ścieśnij gniazda, ociepl słabe rodziny",
            "W razie braku zapasów podaj ciasto lub syrop",
            "Wymień dennice na czyste")),
        MonthTip(4, "Kwiecień", "Rozwój rodzin", listOf(
            "Poszerzaj gniazda w miarę rozwoju",
            "Wstaw ramkę pracy do wycinania czerwiu trutowego",
            "Uważaj na przymrozki – nie rozszerzaj gniazda za wcześnie",
            "Sprawdź, czy nie ma objawów zgnilca")),
        MonthTip(5, "Maj", "Nastrój rojowy", listOf(
            "Kontroluj mateczniki co 7–9 dni",
            "Twórz odkłady – to także przerwa w rozwoju warrozy",
            "Wycinaj czerw trutowy",
            "Pierwsze miodobranie (rzepak) przed skrystalizowaniem")),
        MonthTip(6, "Czerwiec", "Główne pożytki", listOf(
            "Dawaj nadstawki z wyprzedzeniem",
            "Monitoruj warrozę (cukier puder / alkohol)",
            "Zapewnij pszczołom wodę i cień w upały")),
        MonthTip(7, "Lipiec", "Koniec pożytków", listOf(
            "Ostatnie miodobranie i od razu zabieg przeciwwarrozowy",
            "Zwężaj wylotki – ryzyko rabunków",
            "Rozpocznij podkarmianie zimowe w odpowiednim terminie")),
        MonthTip(8, "Sierpień", "Pszczoły zimowe", listOf(
            "Dokończ zabieg letni – teraz wychowują się pszczoły zimowe",
            "Sprawdź skuteczność zabiegu (osyp)",
            "Uzupełnij zapasy (ok. 15–20 kg na rodzinę wielkopolską – zależnie od ula i klimatu)",
            "Łącz słabe rodziny")),
        MonthTip(9, "Wrzesień", "Przygotowanie do zimy", listOf(
            "Zakończ podkarmianie",
            "Kontroluj inwazję warrozy i reinwazję z okolicy",
            "Załóż osłony na wylotki (myszy, szerszenie)")),
        MonthTip(10, "Październik", "Spokój", listOf(
            "Ociepl ule, zapewnij wentylację",
            "Zabezpiecz plastry w magazynie przed barciakiem",
            "Obserwuj szerszenie przy wylotkach")),
        MonthTip(11, "Listopad", "Okres bezczerwiowy", listOf(
            "Gdy rodziny są bez czerwiu – zabieg kwasem szczawiowym",
            "Wkładki dennicowe: oceń osyp po zabiegu",
            "Nie niepokój zimującego kłębu")),
        MonthTip(12, "Grudzień", "Zimowla", listOf(
            "Ewentualny zabieg zimowy (jeśli nie wykonano w listopadzie)",
            "Kontrola wylotków po opadach śniegu",
            "Podsumuj sezon, zaplanuj wymianę matek"))
    )

    // --------------------------------------------------- porady pogodowe

    fun weatherAdvice(type: ThreatType): List<String> = when (type) {
        ThreatType.SPRING_FROST -> listOf(
            "Nie rozszerzaj gniazd i nie dawaj nadstawek przed przymrozkiem",
            "Ociepl słabe rodziny (maty, ścieśnienie gniazda)",
            "Zapewnij zapasy w pobliżu kłębu – przy chłodzie pszczoły nie przenoszą pokarmu",
            "Po przymrozku sprawdź, czy czerw nie został wychłodzony"
        )
        ThreatType.HARD_FROST -> listOf(
            "Nie otwieraj uli",
            "Sprawdź, czy wylotki nie są zablokowane (lód, osyp)",
            "Zadbaj o wentylację – wilgoć groźniejsza niż mróz",
            "Słabe rodziny osłoń od wiatru"
        )
        ThreatType.HEAT -> listOf(
            "Zapewnij stały dostęp do wody blisko pasieki",
            "Ocień ule (zwłaszcza daszki), rozważ jasne malowanie daszków",
            "Otwórz wentylację, poszerz wylotki",
            "Nie przewoź pszczół i nie przeglądaj uli w największym upale",
            "Nie stosuj w upale preparatów z kwasem mrówkowym ani tymolem – ryzyko strat czerwiu i matki"
        )
        ThreatType.WIND -> listOf(
            "Obciąż daszki lub zepnij ule pasami",
            "Sprawdź stabilność stojaków i podstawek",
            "Usuń luźne przedmioty, które mogą uderzyć w ule",
            "Po wichurze skontroluj pasiekę"
        )
        ThreatType.STORM -> listOf(
            "Zabezpiecz daszki i stojaki",
            "Nie wykonuj przeglądów przed burzą – pszczoły są wtedy drażliwe",
            "Sprawdź pasiekę po przejściu burzy"
        )
        ThreatType.HAIL -> listOf(
            "Zabezpiecz daszki i ule (pasy, obciążenie)",
            "Grad może uszkodzić kwiaty – licz się z przerwą w pożytku",
            "Po burzy sprawdź, czy woda nie dostała się do uli"
        )
        ThreatType.HEAVY_RAIN -> listOf(
            "Sprawdź, czy pasieka nie stoi w miejscu zalewowym",
            "Podnieś ule na wyższe podstawki, odpływ wody od uli",
            "Upewnij się, że daszki są szczelne"
        )
        ThreatType.SNOW -> listOf(
            "Oczyść wylotki z lodu i śniegu, ale nie stukaj w ule",
            "Śnieg na daszkach izoluje – nie zrzucaj go na siłę",
            "Osłoń wylotki przed oślepiającym słońcem odbitym od śniegu (pszczoły wylatują i giną)"
        )
        ThreatType.NO_FLIGHT_SPELL -> listOf(
            "Sprawdź zapasy pokarmu – w sezonie rodzina może szybko zużyć zapasy",
            "Przy braku zapasów podkarm (syrop lub ciasto zależnie od pory roku)",
            "W maju–czerwcu długie zamknięcie w ulu zwiększa nastrój rojowy – obserwuj mateczniki"
        )
        ThreatType.WINTER_THAW -> listOf(
            "Oblot oczyszczający jest korzystny – udrożnij wylotki",
            "Nie rozbieraj gniazda",
            "Obserwuj wylotek: ślady biegunki mogą sugerować nosemozę",
            "Ociepleniu towarzyszy większe zużycie zapasów – oceń wagę ula od zewnątrz"
        )
        ThreatType.TREATMENT_WINDOW -> listOf(
            "Dobry moment na zabieg letni po miodobraniu",
            "Preparaty z kwasem mrówkowym i tymolem mają ściśle określony zakres temperatur – sprawdź ulotkę",
            "Uzgodnij termin zabiegu z sąsiednimi pszczelarzami",
            "Zapisz zabieg w dokumentacji leczenia pasieki"
        )
    }
}
