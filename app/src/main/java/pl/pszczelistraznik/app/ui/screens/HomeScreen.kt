package pl.pszczelistraznik.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.pszczelistraznik.app.data.Knowledge
import pl.pszczelistraznik.app.data.ThreatLevel
import pl.pszczelistraznik.app.data.WeatherCodes
import pl.pszczelistraznik.app.domain.Geo
import pl.pszczelistraznik.app.domain.ThreatAnalyzer
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.DockSpace
import pl.pszczelistraznik.app.ui.PickMode
import pl.pszczelistraznik.app.ui.Tab
import pl.pszczelistraznik.app.ui.UiState
import pl.pszczelistraznik.app.ui.color
import pl.pszczelistraznik.app.ui.components.Banner
import pl.pszczelistraznik.app.ui.components.ButtonStyle
import pl.pszczelistraznik.app.ui.components.GlassCard
import pl.pszczelistraznik.app.ui.components.IconTile
import pl.pszczelistraznik.app.ui.components.ListRow
import pl.pszczelistraznik.app.ui.components.MacButton
import pl.pszczelistraznik.app.ui.components.MacTitleBar
import pl.pszczelistraznik.app.ui.components.Pill
import pl.pszczelistraznik.app.ui.components.SectionLabel
import pl.pszczelistraznik.app.ui.components.ToolbarButton
import pl.pszczelistraznik.app.ui.dayName
import pl.pszczelistraznik.app.ui.fmtTemp
import pl.pszczelistraznik.app.ui.icon
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.longToday
import pl.pszczelistraznik.app.ui.skyColors
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac
import pl.pszczelistraznik.app.ui.timeAgo
import pl.pszczelistraznik.app.ui.uiColor
import pl.pszczelistraznik.app.ui.weatherIcon
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: AppViewModel, st: UiState, onLocate: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar(title = st.settings.apiaryName, subtitle = longToday()) {
            ToolbarButton(BeeIcons.Refresh, "Odśwież", onClick = vm::refreshAll)
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            if (!st.settings.hasApiary) {
                Spacer(Modifier.height(8.dp))
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(BeeIcons.Pin, Mac.Orange, size = 40.dp, corner = 11.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Ustaw lokalizację pasieki", style = BeeType.Headline, color = p.text)
                            Text(
                                "Potrzebna do prognozy i ostrzeżeń z okolicy. Zostaje tylko w telefonie.",
                                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacButton("Moja lokalizacja", onLocate, Modifier.weight(1f), icon = BeeIcons.Crosshair)
                        MacButton("Na mapie", { vm.startPick(PickMode.APIARY) }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Map)
                    }
                }
            }

            // ---------------------------------------------------- pogoda
            val f = st.forecast
            if (f != null) {
                Spacer(Modifier.height(8.dp))
                val (top, bottom) = skyColors(f.current.weatherCode, f.current.isDay)
                val today = f.daily.firstOrNull()
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(top, bottom)))
                        .clickable { vm.selectTab(Tab.WEATHER) }
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text("Teraz w pasiece", style = BeeType.Caption, color = Color.White.copy(alpha = 0.85f))
                            Text(fmtTemp(f.current.temperature), style = BeeType.Huge, color = Color.White)
                            Text(WeatherCodes.describe(f.current.weatherCode), style = BeeType.Headline, color = Color.White)
                            if (today != null) {
                                Text(
                                    "Maks. ${fmtTemp(today.tMax)}  ·  Min. ${fmtTemp(today.tMin)}",
                                    style = BeeType.Callout, color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Icon(weatherIcon(f.current.weatherCode), null, Modifier.size(64.dp), tint = Color.White)
                    }
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassChip(BeeIcons.Wind, "${f.current.windSpeed.roundToInt()} km/h")
                        GlassChip(BeeIcons.Drop, "${f.current.humidity}%")
                        if (today != null) GlassChip(BeeIcons.Bee, ThreatAnalyzer.flightSummary(today))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Szczegóły i 7 dni →",
                        style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                if (st.settings.hasApiary) {
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (st.weatherLoading) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = p.accent)
                                Spacer(Modifier.width(12.dp))
                                Text("Pobieram prognozę…", style = BeeType.Body, color = p.text)
                            } else {
                                Icon(BeeIcons.Cloud, null, Modifier.size(22.dp), tint = p.textSecondary)
                                Spacer(Modifier.width(12.dp))
                                Text(st.weatherError ?: "Brak danych pogodowych", style = BeeType.Body, color = p.text)
                            }
                        }
                    }
                }
            }

            // ------------------------------------------- zagrożenia pogodowe
            if (st.settings.hasApiary && st.forecast != null) {
                SectionLabel("Zagrożenia pogodowe")
                val serious = st.threats.filter { it.level != ThreatLevel.INFO }
                val shown = (serious.ifEmpty { st.threats }).take(3)
                GlassCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp), onClick = { vm.selectTab(Tab.WEATHER) }) {
                    if (shown.isEmpty()) {
                        ListRow(
                            "Spokojna pogoda",
                            subtitle = "Brak zagrożeń dla rodzin w najbliższych 7 dniach",
                            icon = BeeIcons.Shield, iconColor = Mac.Green, showDivider = false
                        )
                    } else {
                        shown.forEachIndexed { i, t ->
                            ListRow(
                                "${t.type.title} · ${dayName(t.date)}",
                                subtitle = t.details,
                                icon = t.type.icon(), iconColor = t.type.color(t.level),
                                showDivider = i < shown.lastIndex, showChevron = true
                            ) {
                                Pill(t.level.label, t.level.color)
                            }
                        }
                    }
                }
            }

            // --------------------------------------------- choroby w okolicy
            SectionLabel(
                if (st.settings.hasApiary) "W promieniu ${st.settings.alertRadiusKm} km · ostatnie ${st.settings.historyDays} dni"
                else "Ostrzeżenia od pszczelarzy"
            )
            GlassCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                val near = st.nearby
                if (!st.online) {
                    Box(Modifier.padding(12.dp)) {
                        Banner(
                            BeeIcons.Server, Mac.Orange, "Tryb lokalny",
                            "Serwer ostrzeżeń nie jest skonfigurowany – zgłoszenia nie trafiają do innych pszczelarzy. Zobacz Ustawienia.",
                            onClick = { vm.selectTab(Tab.SETTINGS) }
                        )
                    }
                }
                when {
                    st.reportsLoading && st.reports.isEmpty() -> Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = p.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Wczytuję ostrzeżenia…", style = BeeType.Body, color = p.text)
                    }
                    !st.settings.hasApiary -> ListRow(
                        "${st.reports.size} zgłoszeń na mapie",
                        subtitle = "Ustaw pasiekę, aby widzieć zagrożenia w swojej okolicy",
                        icon = BeeIcons.Map, iconColor = Mac.Blue, showDivider = true, showChevron = true,
                        onClick = { vm.selectTab(Tab.MAP) }
                    )
                    near.isEmpty() -> ListRow(
                        "Brak zgłoszeń w okolicy",
                        subtitle = st.reportsError ?: "Żaden pszczelarz nie zgłosił choroby w Twoim promieniu",
                        icon = BeeIcons.Shield, iconColor = Mac.Green, showDivider = true
                    )
                    else -> {
                        val notifiable = near.count { it.first.disease.notifiable }
                        if (notifiable > 0) {
                            Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
                                Banner(
                                    BeeIcons.Warning, Mac.Red, "Choroba zwalczana z urzędu w okolicy",
                                    "Zachowaj szczególną czujność, przejrzyj czerw i nie przemieszczaj sprzętu."
                                )
                            }
                        }
                        near.take(4).forEach { (r, km) ->
                            ListRow(
                                r.disease.shortName,
                                subtitle = "${Geo.formatKm(km)} od pasieki · ${timeAgo(r.createdAt)}" +
                                    if (r.confirmations > 0) " · potwierdzeń: ${r.confirmations}" else "",
                                icon = r.disease.icon(), iconColor = r.disease.uiColor,
                                showChevron = true,
                                onClick = {
                                    vm.selectTab(Tab.MAP)
                                    vm.selectReport(r)
                                    vm.centerOn(r.lat, r.lon)
                                }
                            )
                        }
                        if (near.size > 4) {
                            ListRow("Pokaż wszystkie (${near.size})", showDivider = true, showChevron = true, onClick = { vm.selectTab(Tab.MAP) })
                        }
                    }
                }
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MacButton("Zgłoś chorobę", vm::openReportSheet, Modifier.weight(1f), icon = BeeIcons.Plus)
                    MacButton("Mapa", { vm.selectTab(Tab.MAP) }, Modifier.weight(1f), style = ButtonStyle.Secondary, icon = BeeIcons.Map)
                }
            }

            // ------------------------------------------------ kalendarz
            val month = Knowledge.calendar[LocalDate.now().monthValue - 1]
            SectionLabel("Prace w pasiece · ${month.name.lowercase()}")
            GlassCard(onClick = { vm.selectTab(Tab.ADVICE) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(BeeIcons.Calendar, Mac.Red, size = 36.dp, corner = 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(month.focus, style = BeeType.Title, color = p.text)
                }
                Spacer(Modifier.height(8.dp))
                month.tasks.forEach { pl.pszczelistraznik.app.ui.components.Bullet(it) }
            }

            Spacer(Modifier.height(DockSpace))
        }
    }
}

@Composable
private fun GlassChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.2f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(14.dp), tint = Color.White)
        Spacer(Modifier.width(5.dp))
        Text(text, style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1)
    }
}
