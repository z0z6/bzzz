package pl.bzzz.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.bzzz.app.data.DiseaseType
import pl.bzzz.app.data.Knowledge
import pl.bzzz.app.data.Links
import pl.bzzz.app.data.Medicines
import pl.bzzz.app.data.Remedy
import pl.bzzz.app.data.RemedyKind
import pl.bzzz.app.domain.SymptomChecker
import pl.bzzz.app.ui.AppViewModel
import pl.bzzz.app.ui.DockSpace
import pl.bzzz.app.ui.UiState
import pl.bzzz.app.ui.components.Banner
import pl.bzzz.app.ui.components.Bullet
import pl.bzzz.app.ui.components.ButtonStyle
import pl.bzzz.app.ui.components.GlassCard
import pl.bzzz.app.ui.components.IconTile
import pl.bzzz.app.ui.components.MacButton
import pl.bzzz.app.ui.components.MacTitleBar
import pl.bzzz.app.ui.components.Pill
import pl.bzzz.app.ui.components.SectionLabel
import pl.bzzz.app.ui.icon
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.openUrl
import pl.bzzz.app.ui.theme.BeeType
import pl.bzzz.app.ui.theme.LocalPalette
import pl.bzzz.app.ui.theme.Mac
import pl.bzzz.app.ui.uiColor

/** Moduł pomocy dla rozpoznanej (lub podejrzewanej) choroby. */
@Composable
fun DiseaseHelp(vm: AppViewModel, st: UiState, type: DiseaseType, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val info = Knowledge.info(type)
    val nearby = st.nearby.count { it.first.disease == type }
    val remedies = Medicines.forDisease(type)
    val drugs = remedies.filter { it.kind == RemedyKind.DRUG }
    val other = remedies.filter { it.kind != RemedyKind.DRUG }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar(type.shortName, subtitle = "${type.category.label} · ${type.latin}", onBack = onBack)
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

            // --------------------------------------------- obowiązek zgłoszenia
            if (info.officialReport != null) {
                Spacer(Modifier.height(12.dp))
                Banner(BeeIcons.Warning, Mac.Red, "Obowiązek zgłoszenia", info.officialReport)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (type) {
                        DiseaseType.VESPA_VELUTINA -> {
                            MacButton("iNaturalist", { openUrl(ctx, "https://www.inaturalist.org") }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Link)
                            MacButton("GDOŚ", { openUrl(ctx, "https://www.gov.pl/web/gdos") }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Link)
                        }
                        DiseaseType.POISONING -> {
                            MacButton("PIORiN", { openUrl(ctx, "https://piorin.gov.pl") }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Link)
                            MacButton("Weterynaria", { openUrl(ctx, "https://www.wetgiw.gov.pl") }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Link)
                        }
                        else -> MacButton("Inspekcja Weterynaryjna", { openUrl(ctx, "https://www.wetgiw.gov.pl") }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Link)
                    }
                }
            }

            // ------------------------------------------------- co zrobić teraz
            SectionLabel("Co zrobić teraz")
            GlassCard {
                info.actions.forEachIndexed { i, a -> NumberedStep(i + 1, a, Mac.Blue) }
            }

            // ------------------------------------------------ leki i środki
            SectionLabel("Leki i środki")
            Medicines.noDrugNote(type)?.let {
                Banner(BeeIcons.Info, Mac.Orange, "Ważne", it)
                Spacer(Modifier.height(10.dp))
            }
            if (drugs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { drugs.forEach { RemedyCard(it) } }
                Spacer(Modifier.height(8.dp))
                MacButton(
                    "Sprawdź aktualny status w rejestrze",
                    { openUrl(ctx, Links.REGISTRY) },
                    Modifier.fillMaxWidth(), style = ButtonStyle.Secondary, icon = BeeIcons.Search
                )
                Spacer(Modifier.height(10.dp))
            }
            if (other.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { other.forEach { RemedyCard(it) } }
            }
            if (remedies.isEmpty() && Medicines.noDrugNote(type) == null) {
                Text("Brak swoistych środków – postępuj zgodnie z zaleceniami powyżej.", style = BeeType.Callout, color = p.textSecondary)
            }

            // --------------------------------------------- potwierdzenie
            val tests = SymptomChecker.confirmatoryTests(type)
            if (tests.isNotEmpty()) {
                SectionLabel("Jak potwierdzić rozpoznanie")
                GlassCard { tests.forEach { Bullet(it, Mac.Indigo) } }
            }

            Expandable("Objawy", BeeIcons.Search, Mac.Orange, info.symptoms)
            Expandable("Profilaktyka", BeeIcons.Leaf, Mac.Green, info.prevention)

            Spacer(Modifier.height(16.dp))
            MacButton(
                "Ostrzeż sąsiednie pasieki",
                {
                    vm.updateDraft(st.draft.copy(disease = type))
                    vm.openReportSheet()
                },
                Modifier.fillMaxWidth(), icon = BeeIcons.Map
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Informacje poradnikowe. W razie podejrzenia choroby skontaktuj się z lekarzem weterynarii. " +
                    "Produkty lecznicze stosuj wyłącznie dopuszczone do obrotu, zgodnie z ulotką, i odnotuj w dokumentacji leczenia.",
                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(Modifier.height(DockSpace))
        }
    }
}

@Composable
fun NumberedStep(n: Int, text: String, color: Color) {
    val p = LocalPalette.current
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(22.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$n", style = BeeType.Caption.copy(fontWeight = FontWeight.Bold), color = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = BeeType.Callout, color = p.text, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun Expandable(title: String, icon: ImageVector, color: Color, items: List<String>) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    SectionLabel(title)
    GlassCard(Modifier.animateContentSize(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, color, size = 26.dp, corner = 7.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, style = BeeType.Headline, color = p.text, modifier = Modifier.weight(1f))
            Text(if (open) "Zwiń" else "Rozwiń", style = BeeType.Caption, color = p.accent)
        }
        if (open) {
            Spacer(Modifier.height(6.dp))
            items.forEach { Bullet(it, color) }
        }
    }
}

@Composable
fun RemedyCard(r: Remedy) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val (icon, color) = when (r.kind) {
        RemedyKind.DRUG -> BeeIcons.Pill to Mac.Blue
        RemedyKind.METHOD -> BeeIcons.Hive to Mac.Orange
        RemedyKind.HYGIENE -> BeeIcons.Flask to Mac.Teal
        RemedyKind.SUPPORT -> BeeIcons.Leaf to Mac.Green
    }
    GlassCard(Modifier.fillMaxWidth().animateContentSize(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, color, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.name, style = BeeType.Headline, color = p.text)
                Text(
                    if (r.substance == "—") r.form else "${r.substance} · ${r.form}",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                )
            }
            if (r.organic) Pill("EKO", Mac.Green)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Text("Kiedy", style = BeeType.Section, color = p.textSecondary)
            Text(r.whenToUse, style = BeeType.Callout, color = p.text)
            Spacer(Modifier.height(6.dp))
            Text("Uwagi", style = BeeType.Section, color = p.textSecondary)
            Text(r.notes, style = BeeType.Callout, color = p.text)
            if (r.kind == RemedyKind.DRUG) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Dawkowanie i warunki stosowania – wyłącznie wg ulotki. Część leków wydawana jest na receptę.",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(r.kind.label, color)
                r.targets.take(3).forEach { Pill(it.shortName, it.uiColor) }
            }
        }
    }
}
