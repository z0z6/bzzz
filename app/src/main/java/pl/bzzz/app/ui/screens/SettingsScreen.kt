package pl.bzzz.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.bzzz.app.BuildConfig
import pl.bzzz.app.domain.Geo
import pl.bzzz.app.ui.AppViewModel
import pl.bzzz.app.ui.DockSpace
import pl.bzzz.app.ui.PickMode
import pl.bzzz.app.ui.UiState
import pl.bzzz.app.ui.components.Banner
import pl.bzzz.app.ui.components.ButtonStyle
import pl.bzzz.app.ui.components.GlassCard
import pl.bzzz.app.ui.components.ListRow
import pl.bzzz.app.ui.components.Chip
import pl.bzzz.app.ui.components.IconTile
import pl.bzzz.app.ui.components.MacButton
import pl.bzzz.app.ui.components.MacSwitch
import pl.bzzz.app.ui.components.MacTextField
import pl.bzzz.app.ui.components.MacTitleBar
import pl.bzzz.app.ui.components.SectionLabel
import pl.bzzz.app.ui.components.Segmented
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.theme.BeeType
import pl.bzzz.app.ui.theme.LocalPalette
import pl.bzzz.app.ui.theme.Mac
import androidx.compose.ui.platform.LocalContext
import pl.bzzz.app.data.AiProvider
import pl.bzzz.app.ui.Tab
import pl.bzzz.app.ui.openUrl
import pl.bzzz.app.work.NotifKind
import pl.bzzz.app.work.NotifSound
import androidx.compose.foundation.horizontalScroll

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
    var aiKey by rememberSaveable { mutableStateOf(s.aiKey) }
    var aiModel by rememberSaveable(s.aiProvider) { mutableStateOf(s.aiModel) }
    var aiResult by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar("Ustawienia", subtitle = "Pasieka, ostrzeżenia, dźwięki, AI i prywatność", onBack = { vm.selectTab(Tab.HOME) })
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

            // ------------------------------------------------------- dźwięki
            SectionLabel("Dźwięki powiadomień")
            GlassCard {
                SoundPicker(
                    "Ostrzeżenia pogodowe",
                    NotifSound.fromId(s.soundWeather, NotifSound.CHIME),
                    onPick = { vm.setSound(NotifKind.WEATHER, it) },
                    onPreview = { vm.previewSound(it) },
                    onTest = { vm.testNotification(NotifKind.WEATHER) }
                )
                Spacer(Modifier.height(16.dp))
                SoundPicker(
                    "Choroby w okolicy",
                    NotifSound.fromId(s.soundOutbreak, NotifSound.BUZZ),
                    onPick = { vm.setSound(NotifKind.OUTBREAK, it) },
                    onPreview = { vm.previewSound(it) },
                    onTest = { vm.testNotification(NotifKind.OUTBREAK) }
                )
                Spacer(Modifier.height(12.dp))
                MacButton(
                    "Systemowe ustawienia powiadomień",
                    {
                        val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { ctx.startActivity(i) } catch (_: Exception) { }
                    },
                    Modifier.fillMaxWidth(), style = ButtonStyle.Secondary, icon = BeeIcons.Bell
                )
            }

            // ------------------------------------------------------ AI
            SectionLabel("Analiza zdjęć (AI)")
            GlassCard {
                val provider = AiProvider.fromId(s.aiProvider)
                Text("Dostawca modelu", style = BeeType.Caption, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Segmented(
                    AiProvider.entries.map { it.label },
                    provider.ordinal,
                    { vm.saveSettings(st.settings.copy(aiProvider = AiProvider.entries[it].id, aiModel = "")); aiModel = ""; aiResult = null }
                )
                Spacer(Modifier.height(10.dp))
                MacTextField(aiKey, { aiKey = it.trim() }, "Klucz API (${provider.keyHint})", leading = BeeIcons.Shield)
                Spacer(Modifier.height(8.dp))
                MacTextField(aiModel, { aiModel = it.trim() }, "Model (domyślnie ${provider.defaultModel})", leading = BeeIcons.Sparkles)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacButton("Zapisz", {
                        vm.saveSettings(st.settings.copy(aiKey = aiKey, aiModel = aiModel))
                        aiResult = "Zapisano"
                    }, Modifier.weight(1f))
                    MacButton("Sprawdź", {
                        vm.saveSettings(st.settings.copy(aiKey = aiKey, aiModel = aiModel))
                        aiResult = "Sprawdzam…"
                        vm.testAi { aiResult = it }
                    }, Modifier.weight(1f), style = ButtonStyle.Secondary)
                }
                aiResult?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = BeeType.Callout, color = p.text)
                }
                Spacer(Modifier.height(8.dp))
                MacButton("Gdzie wziąć klucz?", { openUrl(ctx, provider.keyUrl) }, style = ButtonStyle.Plain, icon = BeeIcons.Link)
                Text(
                    "Zdjęcia (bez metadanych i lokalizacji) są wysyłane tylko do wybranego dostawcy, na Twój koszt i według jego zasad. " +
                        "Klucz zapisany jest wyłącznie w tym telefonie. Dla największej trafności wybierz najmocniejszy model dostawcy.",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
                )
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
                ListRow("bzzz", subtitle = "Wersja ${BuildConfig.VERSION_NAME}", icon = BeeIcons.Bee, iconColor = Mac.Honey)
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

@Composable
private fun SoundPicker(
    title: String,
    current: NotifSound,
    onPick: (NotifSound) -> Unit,
    onPreview: (NotifSound) -> Unit,
    onTest: () -> Unit
) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(BeeIcons.Speaker, Mac.Pink, size = 28.dp)
        Spacer(Modifier.width(10.dp))
        Text(title, style = BeeType.Headline, color = p.text, modifier = Modifier.weight(1f))
        MacButton("Test", onTest, style = ButtonStyle.Plain, icon = BeeIcons.Bell)
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        NotifSound.entries.forEach { snd ->
            Chip(snd.label, snd == current, Mac.Pink) { if (snd == current) onPreview(snd) else onPick(snd) }
        }
    }
    Spacer(Modifier.height(4.dp))
    Text(
        "Dotknij wybranego dźwięku ponownie, aby go odsłuchać.",
        style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
    )
}
