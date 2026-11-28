package pl.pszczelistraznik.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.pszczelistraznik.app.BuildConfig
import pl.pszczelistraznik.app.domain.Geo
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.DockSpace
import pl.pszczelistraznik.app.ui.PickMode
import pl.pszczelistraznik.app.ui.UiState
import pl.pszczelistraznik.app.ui.components.Banner
import pl.pszczelistraznik.app.ui.components.ButtonStyle
import pl.pszczelistraznik.app.ui.components.GlassCard
import pl.pszczelistraznik.app.ui.components.ListRow
import pl.pszczelistraznik.app.ui.components.MacButton
import pl.pszczelistraznik.app.ui.components.MacSwitch
import pl.pszczelistraznik.app.ui.components.MacTextField
import pl.pszczelistraznik.app.ui.components.MacTitleBar
import pl.pszczelistraznik.app.ui.components.SectionLabel
import pl.pszczelistraznik.app.ui.components.Segmented
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac

private val RADII = listOf(10, 25, 50, 100)
private val HISTORY = listOf(30, 90, 180, 365)
private val PRECISION = listOf(2, 5, 10)

@Composable
fun SettingsScreen(vm: AppViewModel, st: UiState, onLocate: () -> Unit) {
    val p = LocalPalette.current
    val s = st.settings
    var name by rememberSaveable { mutableStateOf(s.apiaryName) }
    var url by rememberSaveable { mutableStateOf(s.serverUrl) }
    var key by rememberSaveable { mutableStateOf(s.serverKey) }
    var testResult by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar("Ustawienia", subtitle = "Pasieka, ostrzeżenia i prywatność")
        Column(Modifier.padding(horizontal = 16.dp)) {

            // ----------------------------------------------------- pasieka
            SectionLabel("Pasieka")
            GlassCard {
                Text("Nazwa", style = BeeType.Caption, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                MacTextField(name, {
                    name = it.take(40)
                    vm.saveSettings(st.settings.copy(apiaryName = name.ifBlank { "Moja pasieka" }))
                }, "Moja pasieka", leading = BeeIcons.Hive)
                Spacer(Modifier.height(14.dp))
                Text("Lokalizacja (tylko w telefonie)", style = BeeType.Caption, color = p.textSecondary)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (s.hasApiary) Geo.formatCoord(s.apiaryLat!!, s.apiaryLon!!) else "Nie ustawiono",
                    style = BeeType.Headline, color = p.text
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacButton(if (st.locating) "Szukam…" else "Moja lokalizacja", onLocate, Modifier.weight(1f), icon = BeeIcons.Crosshair, enabled = !st.locating)
                    MacButton("Na mapie", { vm.startPick(PickMode.APIARY) }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Map)
                }
            }

            // ------------------------------------------------- ostrzeżenia
            SectionLabel("Ostrzeżenia")
            GlassCard {
                Text("Promień alarmowy wokół pasieki", style = BeeType.Caption, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Segmented(
                    RADII.map { "$it km" },
                    RADII.indexOf(s.alertRadiusKm).coerceAtLeast(0),
                    { vm.saveSettings(s.copy(alertRadiusKm = RADII[it])) }
                )
                Spacer(Modifier.height(14.dp))
                Text("Pokazuj zgłoszenia z ostatnich", style = BeeType.Caption, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Segmented(
                    HISTORY.map { "$it dni" },
                    HISTORY.indexOf(s.historyDays).coerceAtLeast(0),
                    { vm.saveSettings(s.copy(historyDays = HISTORY[it])) }
                )
            }
            Spacer(Modifier.height(10.dp))
            GlassCard(padding = PaddingValues(0.dp)) {
                ListRow(
                    "Groźna pogoda",
                    subtitle = "Przymrozki, upał, wichury, burze – na 2 dni naprzód",
                    icon = BeeIcons.CloudSun, iconColor = Mac.Blue
                ) { MacSwitch(s.notifyWeather) { vm.saveSettings(s.copy(notifyWeather = it)) } }
                ListRow(
                    "Choroby w okolicy",
                    subtitle = "Nowe zgłoszenia w promieniu ${s.alertRadiusKm} km",
                    icon = BeeIcons.Bell, iconColor = Mac.Red, showDivider = false
                ) { MacSwitch(s.notifyOutbreaks) { vm.saveSettings(s.copy(notifyOutbreaks = it)) } }
            }

            // ------------------------------------------------- prywatność
            SectionLabel("Prywatność zgłoszeń")
            GlassCard {
                Text("Dokładność publikowanej lokalizacji", style = BeeType.Caption, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Segmented(
                    PRECISION.map { "$it km" },
                    PRECISION.indexOf(s.precisionKm).coerceAtLeast(1),
                    { vm.saveSettings(s.copy(precisionKm = PRECISION[it])) }
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Mapa dzielona jest na stałe kratki o boku ${s.precisionKm} km. Do serwera trafia wyłącznie środek kratki, " +
                        "w której leży wskazany punkt – nigdy dokładne położenie pasieki. Stała siatka sprawia, że nawet " +
                        "kilka zgłoszeń z tej samej pasieki nie zdradza jej położenia. Aplikacja nie wysyła też nazwy pasieki " +
                        "ani żadnych danych konta.",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                )
            }

            // ---------------------------------------------- serwer ostrzeżeń
            SectionLabel("Serwer ostrzeżeń")
            GlassCard {
                if (st.online) {
                    Banner(
                        BeeIcons.Check, Mac.Green, "Połączono",
                        if (vm.usesBuildConfigServer) "Używany jest serwer wbudowany w tę wersję aplikacji."
                        else "Używany jest serwer z ustawień poniżej."
                    )
                } else {
                    Banner(
                        BeeIcons.Server, Mac.Orange, "Tryb lokalny",
                        "Aby dzielić się ostrzeżeniami, wpisz adres i klucz publiczny projektu Supabase (instrukcja w README)."
                    )
                }
                Spacer(Modifier.height(12.dp))
                MacTextField(url, { url = it }, "https://xxxx.supabase.co", keyboardType = KeyboardType.Uri, leading = BeeIcons.Server)
                Spacer(Modifier.height(8.dp))
                MacTextField(key, { key = it }, "Klucz publiczny (anon / publishable)", leading = BeeIcons.Shield)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacButton("Zapisz", {
                        vm.saveSettings(st.settings.copy(serverUrl = url.trim(), serverKey = key.trim()))
                        testResult = null
                    }, Modifier.weight(1f))
                    MacButton("Sprawdź", { vm.testServer { testResult = it } }, Modifier.weight(1f), style = ButtonStyle.Secondary)
                }
                testResult?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = BeeType.Callout, color = p.text)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pozostaw puste, aby używać serwera wbudowanego w aplikację (jeśli został skonfigurowany przy kompilacji).",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
                )
            }

            // ----------------------------------------------------- o aplikacji
            SectionLabel("O aplikacji")
            GlassCard(padding = PaddingValues(0.dp)) {
                ListRow("Pszczeli Strażnik", subtitle = "Wersja ${BuildConfig.VERSION_NAME}", icon = BeeIcons.Bee, iconColor = Mac.Honey)
                ListRow("Mapa", subtitle = "© współtwórcy OpenStreetMap (ODbL)", icon = BeeIcons.Map, iconColor = Mac.Green)
                ListRow("Pogoda", subtitle = "Open-Meteo.com (CC BY 4.0)", icon = BeeIcons.CloudSun, iconColor = Mac.Blue)
                ListRow(
                    "Zastrzeżenie",
                    subtitle = "Porady nie zastępują lekarza weterynarii. Zgłoszenia pochodzą od użytkowników i nie są weryfikowane urzędowo.",
                    icon = BeeIcons.Info, iconColor = Mac.Gray, showDivider = false
                )
            }
            Spacer(Modifier.height(DockSpace))
        }
    }
}
