# 🐝 bzzz

Aplikacja na Androida dla pszczelarzy — wspólna sieć ostrzeżeń o chorobach i szkodnikach,
ostrzeżenia przed groźną pogodą i baza sprawdzonych sposobów ochrony uli.
Interfejs w stylu macOS (półprzezroczyste karty, „światła” okna, dok, kolorowe kafelki ikon,
tryb jasny i ciemny).

## Funkcje

| | |
|---|---|
| **Mapa ostrzeżeń (OpenStreetMap)** | Pszczelarz zaznacza stwierdzoną chorobę/szkodnika. Na mapie pojawia się **obszar**, nie punkt. Inni mogą potwierdzić zgłoszenie („Też mam”), autor może je wycofać. Filtry według chorób. |
| **Prywatność lokalizacji** | Mapa jest podzielona na **stałą siatkę** kratek 2 / 5 / 10 km. Do serwera trafia tylko środek kratki, w której leży wskazany punkt. Siatka nie jest losowa, więc kilka zgłoszeń z jednej pasieki nie pozwala „uśrednić” jej położenia. Dokładne położenie pasieki zostaje w telefonie. Aplikacja prosi tylko o *przybliżoną* lokalizację. |
| **Pogoda dla pszczół (Open-Meteo)** | Prognoza 7 dni + analiza zagrożeń: przymrozki w sezonie, silny mróz, upał, wichura, burza/grad, ulewa, śnieg, długi okres bez lotów, odwilż zimą, a także **okno do zabiegów** przeciwwarrozowych. Ocena warunków lotów na każdy dzień. |
| **Powiadomienia w tle** | Co ~3 godziny: groźna pogoda na 2 dni naprzód i nowe zgłoszenia chorób w promieniu alarmowym (10–100 km). |
| **Diagnoza ze zdjęcia** | Do 3 zdjęć z aparatu lub galerii + ankieta objawów (czerw, zapach, pszczoły dorosłe, szkodniki, okoliczności). Zdjęcia analizuje wybrany model AI (Claude, Gemini lub OpenAI – Twój klucz API) z rygorystycznym promptem: najpierw ocena jakości zdjęcia, potem diagnoza różnicowa z prawdopodobieństwami, dowodami „za” i „przeciw”. Wynik łączony jest z ankietą (70% zdjęcie / 30% objawy), a zgodność obu źródeł podnosi pewność. Ankieta działa też bez internetu i bez klucza. |
| **Pomoc po rozpoznaniu** | Dla każdej choroby: co zrobić teraz (krok po kroku), leki i środki, jak potwierdzić rozpoznanie, obowiązek zgłoszenia z linkami do urzędów, przycisk „Ostrzeż sąsiednie pasieki”. |
| **Wyszukiwarka leków i środków** | Leki przeciwwarrozowe dopuszczone w Polsce (substancja, postać, kiedy stosować, EKO), metody biotechniczne, higiena, wsparcie rodziny. Link do Rejestru Produktów Leczniczych. |
| **Dźwięki powiadomień** | Własne dźwięki „Bzzz”, „Dzwonek”, „Alarm” (albo systemowy / cichy) – osobno dla pogody i chorób, z odsłuchem i powiadomieniem testowym. |
| **Ciekawostki i linki** | Ponad 40 ciekawostek o pszczołach i pszczelarstwie (ciekawostka dnia na ekranie głównym) oraz zbiór przydatnych stron: urzędy, rejestr leków, inspekcje, instytuty, portale. |
| **Porady** | 15 chorób i szkodników (warroza, zgnilec amerykański i europejski, nosemoza, grzybica wapienna, wirusy, barciak, Aethina, Tropilaelaps, szerszeń azjatycki, zatrucia…): objawy, profilaktyka, postępowanie, informacja o obowiązku zgłoszenia. Kalendarz prac na każdy miesiąc i zalecenia pogodowe. |

## Kompilacja w GitHub Actions

1. Utwórz repozytorium na GitHubie i wypchnij do niego zawartość tego folderu.
2. Workflow `.github/workflows/build.yml` uruchomi się sam przy każdym `push` (albo ręcznie: **Actions → Build bzzz (Android + Windows) → Run workflow**) i zbuduje naraz obie wersje.
3. Gotowe pliki pobierzesz z zakładki **Actions → (ostatni przebieg) → Artifacts**:
   - **bzzz-android-apk** – plik `.apk` na telefon,
   - **bzzz-windows-portable** – plik `bzzz-…-portable.exe` (działa bez instalacji).
4. Tag `v*` (np. `v1.0.0`) publikuje oba pliki w zakładce **Releases**.
4. Wypchnięcie tagu, np. `git tag v1.0.0 && git push --tags`, utworzy też **Release** z APK.

Bez żadnych sekretów aplikacja się zbuduje i będzie działać w **trybie lokalnym**
(pogoda, porady, mapa — ale zgłoszenia zostają tylko w telefonie).

### Sekrety repozytorium (Settings → Secrets and variables → Actions)

| Sekret | Do czego |
|---|---|
| `SUPABASE_URL` | adres projektu, np. `https://abcd1234.supabase.co` |
| `SUPABASE_KEY` | klucz **publiczny** (*publishable* `sb_publishable_…` albo starszy *anon*) |
| `SIGNING_KEYSTORE_BASE64` | (opcjonalnie) własny klucz podpisu w base64 |
| `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` | (opcjonalnie) hasła do klucza |

> **Ważne o podpisie:** bez własnego klucza każdy build jest podpisany losowym kluczem debug,
> więc nowej wersji nie da się zainstalować „na” starą (trzeba odinstalować). Własny klucz zrób raz:
>
> ```bash
> keytool -genkeypair -v -keystore release.jks -alias pszczoly -keyalg RSA -keysize 2048 -validity 10000
> base64 -w0 release.jks > release.jks.b64   # zawartość wklej jako SIGNING_KEYSTORE_BASE64
> ```
> Pliku `release.jks` nie dodawaj do repozytorium i zachowaj kopię.

## Serwer ostrzeżeń (Supabase, darmowy plan)

Żeby zgłoszenia widzieli inni pszczelarze, potrzebna jest wspólna baza:

1. Załóż konto na [supabase.com](https://supabase.com) i nowy projekt (region np. Frankfurt).
2. **SQL Editor → New query** → wklej całą zawartość `supabase/schema.sql` → **Run**.
3. **Project Settings → API**: skopiuj *Project URL* i klucz publiczny.
4. Wpisz je jako sekrety `SUPABASE_URL` / `SUPABASE_KEY` (zostaną wbudowane w APK)
   **albo** wpisz w aplikacji: *Ustawienia → Serwer ostrzeżeń* i naciśnij „Sprawdź”.

Co zabezpiecza schemat:
- tylko odczyt zgłoszeń z ostatnich 365 dni i dodawanie nowych, bez edycji;
- identyfikator urządzenia (losowy UUID instalacji) jest **niewidoczny** dla innych;
- limit 5 zgłoszeń na dobę z jednego urządzenia, serwer sam nadaje datę;
- współrzędne przycinane do 3 miejsc po przecinku, notatka maks. 280 znaków;
- potwierdzenia i usuwanie wyłącznie przez funkcje RPC (`confirm_report`, `delete_report`).

## Wersja na Windows (folder `desktop/`)

Aplikacja okienkowa (Electron) z tymi samymi funkcjami: pulpit, mapa ostrzeżeń (ta sama baza Supabase co Android),
diagnoza ze zdjęcia (przeciągnij zdjęcia do okna), pogoda, choroby i porady, leki i środki, ciekawostki, linki.
Działa w tle w zasobniku obok zegara i co 3 godziny sprawdza pogodę oraz nowe zgłoszenia (z dźwiękami bzzz).

- Build: ten sam workflow `build.yml` → **Actions → Artifacts → bzzz-windows-portable**
  (plik `bzzz-…-portable.exe`, bez instalacji; dane zapisuje w folderze „bzzz - dane” obok pliku .exe).
- Analiza zdjęć: **konto Claude** (Pro/Max – aplikacja jednym kliknięciem instaluje oficjalny Claude Code i otwiera
  logowanie) albo klucz API Claude / Gemini / OpenAI.
- Treści (choroby, leki, ankieta objawów, ciekawostki, ikony) są przenoszone z kodu Androida skryptami
  `desktop/tools/kotlin2json.py` i `desktop/tools/icons2js.py` – po zmianach w Androidzie uruchom je ponownie.
- Lokalnie: `cd desktop && npm install && npm start`, testy: `npm test`.

## Analiza zdjęć AI

Ustawienia → **Analiza zdjęć (AI)** → wybierz dostawcę, wklej klucz API → „Sprawdź”.

| Dostawca | Domyślny model | Klucz |
|---|---|---|
| Claude (Anthropic) | `claude-opus-5-5` | console.anthropic.com |
| Gemini (Google) | `gemini-3.8-flash` | aistudio.google.com/apikey |
| OpenAI | `gpt-6.2-sol` | platform.openai.com/api-keys |

Model można zmienić w polu „Model”. Zdjęcia są przeskalowywane i ponownie kodowane (bez EXIF/GPS),
a klucz zostaje tylko w telefonie (kopia zapasowa aplikacji jest wyłączona).
Wynik AI jest pomocniczy – zgnilca, Aethina czy Tropilaelaps potwierdza wyłącznie laboratorium.

## Uruchomienie lokalne (opcjonalnie)

Android Studio (Ladybug lub nowsze) → *Open* → wskaż folder projektu → Run.
Wymagany JDK 17. Zmienne `SUPABASE_URL` / `SUPABASE_KEY` można podać w `~/.gradle/gradle.properties`.

## Technologia

Kotlin · Jetpack Compose (Material 3, własne komponenty w stylu macOS) · osmdroid (OpenStreetMap) ·
Open-Meteo (bez klucza API) · WorkManager · Supabase REST (PostgREST) · minSdk 26 (Android 8.0), targetSdk 35.
Bez Google Play Services i bez śledzenia.

## Struktura

```
app/src/main/java/pl/bzzz/app/
├── data/        modele, Prefs, repozytoria (pogoda, zgłoszenia), lokalizacja, baza wiedzy
├── domain/      Geo (siatka prywatności, odległości), ThreatAnalyzer (reguły pogodowe)
├── work/        GuardianWorker – powiadomienia w tle
└── ui/          theme, icons (własne ikony liniowe), components (styl macOS), screens
supabase/schema.sql   – baza ostrzeżeń
```

## Zastrzeżenia

Porady mają charakter informacyjny i nie zastępują lekarza weterynarii. Leki stosuj tylko
dopuszczone do obrotu w Polsce, zgodnie z ulotką, i odnotuj w dokumentacji leczenia.
Podejrzenie zgnilca amerykańskiego, Aethina tumida lub Tropilaelaps należy niezwłocznie
zgłosić Powiatowemu Lekarzowi Weterynarii; obserwację szerszenia azjatyckiego — do RDOŚ
lub w iNaturalist. Zgłoszenia w aplikacji pochodzą od użytkowników i nie są weryfikowane urzędowo.

Mapa © współtwórcy OpenStreetMap (ODbL). Dane pogodowe: Open-Meteo.com (CC BY 4.0).
