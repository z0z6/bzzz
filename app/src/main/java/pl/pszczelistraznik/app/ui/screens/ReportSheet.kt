package pl.pszczelistraznik.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.pszczelistraznik.app.data.DiseaseType
import pl.pszczelistraznik.app.data.Knowledge
import pl.pszczelistraznik.app.data.Severity
import pl.pszczelistraznik.app.domain.Geo
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.LocationSource
import pl.pszczelistraznik.app.ui.PickMode
import pl.pszczelistraznik.app.ui.UiState
import pl.pszczelistraznik.app.ui.components.Banner
import pl.pszczelistraznik.app.ui.components.ButtonStyle
import pl.pszczelistraznik.app.ui.components.IconTile
import pl.pszczelistraznik.app.ui.components.MacButton
import pl.pszczelistraznik.app.ui.components.MacTextField
import pl.pszczelistraznik.app.ui.components.SectionLabel
import pl.pszczelistraznik.app.ui.components.Segmented
import pl.pszczelistraznik.app.ui.icon
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac
import pl.pszczelistraznik.app.ui.uiColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportSheet(vm: AppViewModel, st: UiState, onUseGps: () -> Unit) {
    val p = LocalPalette.current
    val d = st.draft
    BackHandler { vm.closeReportSheet() }

    val visible = remember { MutableTransitionState(false).apply { targetState = true } }

    Box(Modifier.fillMaxSize()) {
        // przyciemnienie
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    vm.closeReportSheet()
                }
        )
        AnimatedVisibility(
            visibleState = visible,
            enter = slideInVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .statusBarsPadding()
                    .shadow(24.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(if (p.isDark) Color(0xFF1F1F21) else Color(0xFFF6F4F0))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                    .imePadding()
            ) {
                // uchwyt + nagłówek
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 38.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(p.textTertiary))
                }
                Row(Modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Nowe ostrzeżenie", style = BeeType.Title, color = p.text)
                        Text("Pomóż sąsiednim pasiekom zareagować na czas", style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
                    }
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(50))
                            .background(p.field)
                            .clickable { vm.closeReportSheet() },
                        contentAlignment = Alignment.Center
                    ) { Icon(BeeIcons.Close, "Zamknij", Modifier.size(14.dp), tint = p.textSecondary) }
                }

                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    SectionLabel("Co stwierdzono?")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiseaseType.entries.forEach { t ->
                            DiseaseOption(t, t == d.disease) { vm.updateDraft(d.copy(disease = t)) }
                        }
                    }
                    val info = Knowledge.info(d.disease)
                    if (info.officialReport != null) {
                        Spacer(Modifier.height(10.dp))
                        Banner(BeeIcons.Warning, Mac.Red, "Pamiętaj o zgłoszeniu urzędowym", info.officialReport)
                    }

                    SectionLabel("Skala")
                    Segmented(
                        options = listOf("Pojedyncze", "Kilka rodzin", "Masowo"),
                        selected = d.severity.level - 1,
                        onSelect = { vm.updateDraft(d.copy(severity = Severity.fromLevel(it + 1))) }
                    )

                    SectionLabel("Przybliżona lokalizacja")
                    Segmented(
                        options = listOf("Moja pasieka", "Na mapie", "GPS"),
                        selected = d.source.ordinal,
                        onSelect = {
                            when (it) {
                                0 -> {
                                    if (st.settings.hasApiary) {
                                        vm.updateDraft(d.copy(source = LocationSource.APIARY))
                                    } else {
                                        vm.toast("Najpierw ustaw pasiekę w Ustawieniach")
                                    }
                                }
                                1 -> vm.startPick(PickMode.REPORT)
                                else -> onUseGps()
                            }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    val raw = vm.draftRawPoint(st)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.card)
                            .border(0.6.dp, p.border, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTile(BeeIcons.EyeSlash, Mac.Indigo, size = 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (st.locating) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = p.accent)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Ustalam lokalizację…", style = BeeType.Callout, color = p.text)
                                }
                            } else if (raw == null) {
                                Text("Nie wskazano miejsca", style = BeeType.Callout, color = p.text)
                            } else {
                                val (sLat, sLon) = Geo.snapToGrid(raw.first, raw.second, st.settings.precisionKm)
                                Text("Obszar ok. ${st.settings.precisionKm} × ${st.settings.precisionKm} km", style = BeeType.Headline, color = p.text)
                                Text("Środek: ${Geo.formatCoord(sLat, sLon)}", style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
                            }
                            Text(
                                "Wysyłamy tylko środek kratki – nigdy dokładnego położenia pasieki. Wielkość kratki zmienisz w Ustawieniach.",
                                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
                            )
                        }
                    }

                    SectionLabel("Notatka (opcjonalnie)")
                    MacTextField(
                        value = d.note,
                        onChange = { vm.updateDraft(d.copy(note = it.take(280))) },
                        placeholder = "Np. objawy, liczba porażonych rodzin, czy powiadomiono lekarza weterynarii…",
                        singleLine = false,
                        minLines = 3
                    )
                    Text(
                        "${d.note.length}/280 · nie podawaj danych osobowych ani adresu",
                        style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                    )
                    if (!st.online) {
                        Spacer(Modifier.height(12.dp))
                        Banner(
                            BeeIcons.Server, Mac.Orange, "Tryb lokalny",
                            "Brak serwera ostrzeżeń – zgłoszenie zostanie zapisane tylko w tym telefonie."
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MacButton("Anuluj", vm::closeReportSheet, style = ButtonStyle.Secondary)
                    MacButton(
                        if (st.submitting) "Wysyłanie…" else if (st.online) "Opublikuj ostrzeżenie" else "Zapisz",
                        vm::submitReport,
                        Modifier.weight(1f),
                        icon = BeeIcons.Send,
                        enabled = hasPoint(st, vm) && !st.submitting
                    )
                }
            }
        }
    }
}

private fun hasPoint(st: UiState, vm: AppViewModel): Boolean = vm.draftRawPoint(st) != null

@Composable
private fun DiseaseOption(t: DiseaseType, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val c = t.uiColor
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.copy(alpha = 0.16f) else p.card)
            .border(if (selected) 1.5.dp else 0.6.dp, if (selected) c else p.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(t.icon(), c, size = 24.dp, corner = 7.dp)
        Spacer(Modifier.width(8.dp))
        Text(t.shortName, style = BeeType.Callout.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal), color = p.text)
    }
}
