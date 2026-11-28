package pl.pszczelistraznik.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.pszczelistraznik.app.data.DiseaseType
import pl.pszczelistraznik.app.data.Knowledge
import pl.pszczelistraznik.app.data.ThreatLevel
import pl.pszczelistraznik.app.data.ThreatType
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.DockSpace
import pl.pszczelistraznik.app.ui.UiState
import pl.pszczelistraznik.app.ui.color
import pl.pszczelistraznik.app.ui.components.Banner
import pl.pszczelistraznik.app.ui.components.Bullet
import pl.pszczelistraznik.app.ui.components.ButtonStyle
import pl.pszczelistraznik.app.ui.components.GlassCard
import pl.pszczelistraznik.app.ui.components.IconTile
import pl.pszczelistraznik.app.ui.components.ListRow
import pl.pszczelistraznik.app.ui.components.MacButton
import pl.pszczelistraznik.app.ui.components.MacTextField
import pl.pszczelistraznik.app.ui.components.MacTitleBar
import pl.pszczelistraznik.app.ui.components.Pill
import pl.pszczelistraznik.app.ui.components.SectionLabel
import pl.pszczelistraznik.app.ui.components.Segmented
import pl.pszczelistraznik.app.ui.icon
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac
import pl.pszczelistraznik.app.ui.uiColor
import java.time.LocalDate

@Composable
fun AdviceScreen(vm: AppViewModel, st: UiState) {
    val open = st.openDisease
    if (open != null) {
        DiseaseDetail(vm, st, open)
        return
    }
    val p = LocalPalette.current
    var section by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar("Porady", subtitle = "Choroby, kalendarz prac i sprawdzone sposoby ochrony uli")
        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(6.dp))
            Segmented(listOf("Choroby", "Kalendarz", "Ochrona"), section, { section = it })

            when (section) {
                0 -> {
                    Spacer(Modifier.height(12.dp))
                    MacTextField(query, { query = it }, "Szukaj choroby lub objawu", leading = BeeIcons.Search)
                    val q = query.trim().lowercase()
                    val list = Knowledge.diseases.filter { d ->
                        q.isEmpty() || d.type.shortName.lowercase().contains(q) || d.type.latin.lowercase().contains(q) ||
                            d.symptoms.any { it.lowercase().contains(q) }
                    }
                    val groups = list.groupBy { it.type.notifiable }
                    groups[true]?.let { g ->
                        SectionLabel("Zwalczane z urzędu / do zgłoszenia")
                        GlassCard(padding = PaddingValues(0.dp)) {
                            g.forEachIndexed { i, d ->
                                ListRow(
                                    d.type.shortName, subtitle = d.type.latin,
                                    icon = d.type.icon(), iconColor = d.type.uiColor,
                                    showDivider = i < g.lastIndex, showChevron = true,
                                    onClick = { vm.openDisease(d.type) }
                                ) { Pill("Zgłoś", Mac.Red) }
                            }
                        }
                    }
                    groups[false]?.let { g ->
                        SectionLabel("Choroby i szkodniki")
                        GlassCard(padding = PaddingValues(0.dp)) {
                            g.forEachIndexed { i, d ->
                                ListRow(
                                    d.type.shortName, subtitle = "${d.type.category.label} · ${d.type.latin}",
                                    icon = d.type.icon(), iconColor = d.type.uiColor,
                                    showDivider = i < g.lastIndex, showChevron = true,
                                    onClick = { vm.openDisease(d.type) }
                                )
                            }
                        }
                    }
                    if (list.isEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text("Nic nie znaleziono.", style = BeeType.Body, color = p.textSecondary)
                    }
                }
                1 -> {
                    val now = LocalDate.now().monthValue
                    Spacer(Modifier.height(4.dp))
                    val ordered = Knowledge.calendar.sortedBy { (it.month - now + 12) % 12 }
                    ordered.forEach { m ->
                        val current = m.month == now
                        SectionLabel(if (current) "${m.name} · teraz" else m.name)
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconTile(BeeIcons.Calendar, if (current) Mac.Red else Mac.Gray, size = 30.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(m.focus, style = BeeType.Headline, color = p.text)
                            }
                            Spacer(Modifier.height(6.dp))
                            m.tasks.forEach { Bullet(it, if (current) Mac.Honey else Mac.Gray) }
                        }
                    }
                }
                else -> {
                    SectionLabel("Sprawdzone zasady")
                    GlassCard(padding = PaddingValues(0.dp)) {
                        practices.forEachIndexed { i, pr ->
                            ListRow(pr.title, subtitle = pr.text, icon = pr.icon, iconColor = pr.color, showDivider = i < practices.lastIndex)
                        }
                    }
                    SectionLabel("Ochrona przed pogodą")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThreatType.entries.forEach { t ->
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconTile(t.icon(), t.color(ThreatLevel.WARNING), size = 30.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(t.title, style = BeeType.Headline, color = p.text)
                                }
                                Spacer(Modifier.height(6.dp))
                                Knowledge.weatherAdvice(t).forEach { Bullet(it, t.color(ThreatLevel.WARNING)) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Porady mają charakter informacyjny i nie zastępują konsultacji z lekarzem weterynarii. " +
                    "Leki stosuj wyłącznie dopuszczone do obrotu w Polsce, zgodnie z ulotką.",
                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(Modifier.height(DockSpace))
        }
    }
}

private data class Practice(val title: String, val text: String, val icon: ImageVector, val color: Color)

private val practices = listOf(
    Practice("Zarejestruj pasiekę", "Każde miejsce utrzymywania pszczół należy zgłosić Powiatowemu Lekarzowi Weterynarii.", BeeIcons.Hive, Mac.Honey),
    Practice("Silne rodziny", "Słabe rodziny łącz jesienią – silna rodzina lepiej broni się przed chorobami i rabunkiem.", BeeIcons.Bee, Mac.Orange),
    Practice("Wymiana plastrów", "Co roku wymieniaj co najmniej 1/3 plastrów – ogranicza to zarodniki i przetrwalniki.", BeeIcons.Honeycomb, Mac.Yellow),
    Practice("Monitoring warrozy", "Licz roztocza regularnie od wiosny do jesieni, nie tylko przed zabiegiem.", BeeIcons.Mite, Mac.Red),
    Practice("Wspólne terminy zabiegów", "Uzgadniaj zabiegi z sąsiadami – ogranicza to reinwazję roztoczy.", BeeIcons.Map, Mac.Blue),
    Practice("Pewne źródło pszczół", "Nie kupuj odkładów, matek i sprzętu bez świadectwa zdrowia i znanego pochodzenia.", BeeIcons.Shield, Mac.Green),
    Practice("Higiena sprzętu", "Opalaj palnikiem korpusy i ramki, myj podkurzacz i dłuto, nie przenoś sprzętu między pasiekami.", BeeIcons.Flask, Mac.Teal),
    Practice("Nie karm obcym miodem", "Obcy miód to najczęstsza droga zawleczenia zgnilca amerykańskiego.", BeeIcons.Drop, Mac.Purple),
    Practice("Dokumentacja leczenia", "Zapisuj każdy zabieg: datę, lek, numer serii, dawkę i rodziny.", BeeIcons.Book, Mac.Indigo),
    Practice("Dobry sąsiad rolnik", "Poznaj rolników z okolicy – poproś o informację o opryskach.", BeeIcons.Leaf, Mac.Mint)
)

@Composable
private fun DiseaseDetail(vm: AppViewModel, st: UiState, type: DiseaseType) {
    val p = LocalPalette.current
    val info = Knowledge.info(type)
    val nearby = st.nearby.count { it.first.disease == type }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar(type.shortName, subtitle = "${type.category.label} · ${type.latin}", onBack = vm::closeDisease)
        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(6.dp))
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(type.icon(), type.uiColor, size = 52.dp, corner = 14.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(info.summary, style = BeeType.Callout, color = p.text, modifier = Modifier.weight(1f))
                }
                if (nearby > 0) {
                    Spacer(Modifier.height(10.dp))
                    Pill("Zgłoszenia w Twojej okolicy: $nearby", Mac.Red, icon = BeeIcons.Warning)
                }
            }
            if (info.officialReport != null) {
                Spacer(Modifier.height(12.dp))
                Banner(BeeIcons.Warning, Mac.Red, "Obowiązek zgłoszenia", info.officialReport)
            }
            Section("Objawy", BeeIcons.Search, Mac.Orange, info.symptoms)
            Section("Profilaktyka", BeeIcons.Leaf, Mac.Green, info.prevention)
            Section("Postępowanie i zwalczanie", BeeIcons.Flask, Mac.Blue, info.actions)

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MacButton(
                    "Zgłoś w okolicy",
                    {
                        vm.updateDraft(st.draft.copy(disease = type))
                        vm.openReportSheet()
                    },
                    Modifier.weight(1f), icon = BeeIcons.Plus
                )
                MacButton("Wróć", vm::closeDisease, style = ButtonStyle.Secondary)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Informacje poradnikowe. W razie podejrzenia choroby skontaktuj się z lekarzem weterynarii. " +
                    "Produkty lecznicze stosuj zgodnie z ulotką i odnotuj w dokumentacji pasieki.",
                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(Modifier.height(DockSpace))
        }
    }
}

@Composable
private fun Section(title: String, icon: ImageVector, color: Color, items: List<String>) {
    val p = LocalPalette.current
    SectionLabel(title)
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, color, size = 26.dp, corner = 7.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = BeeType.Headline, color = p.text)
        }
        Spacer(Modifier.height(6.dp))
        items.forEach { Bullet(it, color) }
    }
}
