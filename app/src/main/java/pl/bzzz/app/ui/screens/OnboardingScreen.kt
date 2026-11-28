package pl.bzzz.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.bzzz.app.domain.Geo
import pl.bzzz.app.ui.AppViewModel
import pl.bzzz.app.ui.UiState
import pl.bzzz.app.ui.components.ButtonStyle
import pl.bzzz.app.ui.components.GlassCard
import pl.bzzz.app.ui.components.IconTile
import pl.bzzz.app.ui.components.ListRow
import pl.bzzz.app.ui.components.MacButton
import pl.bzzz.app.ui.components.TrafficLights
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.theme.BeeType
import pl.bzzz.app.ui.theme.LocalPalette
import pl.bzzz.app.ui.theme.Mac

@Composable
fun OnboardingScreen(vm: AppViewModel, st: UiState, onUseGps: () -> Unit, onDone: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth()) { TrafficLights() }
        Spacer(Modifier.height(28.dp))
        IconTile(BeeIcons.Bee, Mac.Honey, size = 96.dp, corner = 24.dp)
        Spacer(Modifier.height(18.dp))
        Text("bzzz", style = BeeType.LargeTitle, color = p.text)
        Spacer(Modifier.height(6.dp))
        Text(
            "Pszczelarski pomocnik: ostrzeżenia o chorobach w okolicy, groźna pogoda, diagnoza ze zdjęcia i sprawdzone sposoby ochrony uli.",
            style = BeeType.Body, color = p.textSecondary, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            ListRow("Mapa ostrzeżeń", subtitle = "Zgłaszaj i przeglądaj ogniska chorób i szkodników na mapie OpenStreetMap", icon = BeeIcons.Map, iconColor = Mac.Green)
            ListRow("Prywatność", subtitle = "Publikujemy tylko przybliżony obszar (kratka 2–10 km), nigdy adres pasieki", icon = BeeIcons.EyeSlash, iconColor = Mac.Indigo)
            ListRow("Diagnoza ze zdjęcia", subtitle = "Zdjęcie plastra + ankieta objawów, porady, leki i środki", icon = BeeIcons.Stethoscope, iconColor = Mac.Purple)
            ListRow("Pogoda dla pszczół", subtitle = "Ostrzeżenia przed przymrozkami, upałem, wichurą i burzą", icon = BeeIcons.CloudSun, iconColor = Mac.Blue)
            ListRow("Porady", subtitle = "Objawy, profilaktyka i postępowanie – kalendarz prac pasiecznych", icon = BeeIcons.Book, iconColor = Mac.Orange, showDivider = false)
        }
        Spacer(Modifier.height(20.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("Gdzie jest Twoja pasieka?", style = BeeType.Headline, color = p.text)
            Text(
                "Lokalizacja zostaje w telefonie – służy do prognozy i powiadomień z okolicy.",
                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            if (st.settings.hasApiary) {
                Text("✓ " + Geo.formatCoord(st.settings.apiaryLat!!, st.settings.apiaryLon!!), style = BeeType.Headline, color = Mac.Green)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MacButton(if (st.locating) "Szukam…" else "Użyj lokalizacji", onUseGps, Modifier.weight(1f), icon = BeeIcons.Crosshair, enabled = !st.locating)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Możesz też wskazać pasiekę na mapie później, w Ustawieniach.",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        MacButton(
            "Zaczynamy",
            onDone,
            Modifier.fillMaxWidth(),
            style = if (st.settings.hasApiary) ButtonStyle.Primary else ButtonStyle.Secondary
        )
    }
}
