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
import pl.bzzz.app.data.DiseaseType
import pl.bzzz.app.data.Knowledge
import pl.bzzz.app.data.ThreatLevel
import pl.bzzz.app.data.ThreatType
import pl.bzzz.app.ui.AppViewModel
import pl.bzzz.app.ui.DockSpace
import pl.bzzz.app.ui.UiState
import pl.bzzz.app.ui.color
import pl.bzzz.app.ui.components.Banner
import pl.bzzz.app.ui.components.Bullet
import pl.bzzz.app.ui.components.ButtonStyle
import pl.bzzz.app.ui.components.GlassCard
import pl.bzzz.app.ui.components.IconTile
import pl.bzzz.app.ui.components.ListRow
import pl.bzzz.app.ui.components.MacButton
import pl.bzzz.app.ui.components.MacTextField
import pl.bzzz.app.ui.components.MacTitleBar
import pl.bzzz.app.ui.components.Pill
import pl.bzzz.app.ui.components.SectionLabel
import pl.bzzz.app.ui.components.Segmented
import pl.bzzz.app.ui.icon
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.theme.BeeType
import pl.bzzz.app.ui.theme.LocalPalette
import pl.bzzz.app.ui.theme.Mac
import pl.bzzz.app.ui.uiColor
import java.time.LocalDate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import pl.bzzz.app.data.Facts
import pl.bzzz.app.data.Links
import pl.bzzz.app.data.Medicines
import pl.bzzz.app.data.RemedyKind
import pl.bzzz.app.ui.components.Chip
import pl.bzzz.app.ui.openUrl

@Composable
fun AdviceScreen(vm: AppViewModel, st: UiState) {
    val open = st.openDisease
    if (open != null) {
        DiseaseHelp(vm, st, open, onBack = vm::closeDisease)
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
        MacTitleBar("Porady", subtitle = "Choroby, leki, kalendarz prac, ciekawostki i linki")
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Choroby", "Leki i środki", "Kalendarz", "Ochrona", "Ciekawostki", "Linki").forEachIndexed { i, label ->
                Chip(label, section == i, Mac.HoneyDeep) { section = i }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp)) {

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
                1 -> MedicinesSection(query = query, onQuery = { query = it })
                2 -> {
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
                4 -> FactsSection()
                5 -> LinksSection()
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
private fun MedicinesSection(query: String, onQuery: (String) -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var kind by rememberSaveable { mutableIntStateOf(0) }
    val kinds = listOf<RemedyKind?>(null) + RemedyKind.entries
    Spacer(Modifier.height(8.dp))
    MacTextField(query, onQuery, "Szukaj: nazwa, substancja, choroba…", leading = BeeIcons.Search)
    Spacer(Modifier.height(10.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        kinds.forEachIndexed { i, k ->
            Chip(k?.label ?: "Wszystko", kind == i, Mac.Blue) { kind = i }
        }
    }
    Spacer(Modifier.height(10.dp))
    Banner(
        BeeIcons.Info, Mac.Blue, "Lista orientacyjna",
        "Leki dopuszczone w Polsce według zestawień pozwoleń (stan 2025/2026). Status się zmienia – przed zakupem sprawdź rejestr i ulotkę.",
        onClick = { openUrl(ctx, Links.REGISTRY) }
    )
    Spacer(Modifier.height(10.dp))
    val list = Medicines.search(query, kinds[kind])
    if (list.isEmpty()) {
        Text("Nic nie znaleziono.", style = BeeType.Body, color = p.textSecondary)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { list.forEach { RemedyCard(it) } }
    }
    Spacer(Modifier.height(10.dp))
    MacButton("Otwórz Rejestr Produktów Leczniczych", { openUrl(ctx, Links.REGISTRY) }, Modifier.fillMaxWidth(), style = ButtonStyle.Secondary, icon = BeeIcons.Link)
    Text(
        "W rejestrze wybierz: Rodzaj produktu → weterynaryjne, gatunek → pszczoła.",
        style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp)
    )
}

@Composable
private fun FactsSection() {
    val p = LocalPalette.current
    val tags = Facts.all.map { it.tag }.distinct()
    var tag by rememberSaveable { mutableStateOf<String?>(null) }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip("Wszystkie", tag == null, Mac.Yellow) { tag = null }
        tags.forEach { t -> Chip(t, tag == t, Mac.Orange) { tag = t } }
    }
    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Facts.all.filter { tag == null || it.tag == tag }.forEach { f ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(BeeIcons.Bulb, Mac.Yellow, size = 28.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(f.title, style = BeeType.Headline, color = p.text, modifier = Modifier.weight(1f))
                    Pill(f.tag, Mac.Orange)
                }
                Spacer(Modifier.height(6.dp))
                Text(f.text, style = BeeType.Callout, color = p.text)
            }
        }
    }
}

@Composable
private fun LinksSection() {
    val ctx = LocalContext.current
    Links.all.groupBy { it.group }.forEach { (group, items) ->
        SectionLabel(group)
        GlassCard(padding = PaddingValues(0.dp)) {
            items.forEachIndexed { i, l ->
                ListRow(
                    l.title, subtitle = l.description,
                    icon = BeeIcons.Link, iconColor = linkColor(group),
                    showDivider = i < items.lastIndex, showChevron = true,
                    onClick = { openUrl(ctx, l.url) }
                )
            }
        }
    }
}

private fun linkColor(group: String): Color = when (group) {
    "Urzędy i zgłoszenia" -> Mac.Red
    "Nauka i diagnostyka" -> Mac.Indigo
    "Społeczność i wiedza" -> Mac.Orange
    else -> Mac.Blue
}
