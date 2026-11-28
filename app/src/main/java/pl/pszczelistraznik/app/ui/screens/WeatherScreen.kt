package pl.pszczelistraznik.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.pszczelistraznik.app.data.DailyWeather
import pl.pszczelistraznik.app.data.Knowledge
import pl.pszczelistraznik.app.data.Threat
import pl.pszczelistraznik.app.data.WeatherCodes
import pl.pszczelistraznik.app.domain.ThreatAnalyzer
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.DockSpace
import pl.pszczelistraznik.app.ui.PickMode
import pl.pszczelistraznik.app.ui.UiState
import pl.pszczelistraznik.app.ui.color
import pl.pszczelistraznik.app.ui.components.Bullet
import pl.pszczelistraznik.app.ui.components.ButtonStyle
import pl.pszczelistraznik.app.ui.components.EmptyState
import pl.pszczelistraznik.app.ui.components.GlassCard
import pl.pszczelistraznik.app.ui.components.IconTile
import pl.pszczelistraznik.app.ui.components.MacButton
import pl.pszczelistraznik.app.ui.components.MacTitleBar
import pl.pszczelistraznik.app.ui.components.Pill
import pl.pszczelistraznik.app.ui.components.SectionLabel
import pl.pszczelistraznik.app.ui.components.ToolbarButton
import pl.pszczelistraznik.app.ui.dayName
import pl.pszczelistraznik.app.ui.fmtTemp
import pl.pszczelistraznik.app.ui.icon
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.shortDate
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac
import pl.pszczelistraznik.app.ui.weatherIcon
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(vm: AppViewModel, st: UiState) {
    val p = LocalPalette.current
    val f = st.forecast
    val updated = f?.let {
        "aktualizacja " + DateTimeFormatter.ofPattern("HH:mm").format(it.fetchedAt.atZone(ZoneId.systemDefault()))
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar("Pogoda dla pszczół", subtitle = updated ?: "Prognoza 7 dni · Open-Meteo") {
            ToolbarButton(BeeIcons.Refresh, "Odśwież", onClick = vm::refreshWeather)
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            when {
                !st.settings.hasApiary -> GlassCard {
                    EmptyState(BeeIcons.Pin, "Brak lokalizacji pasieki", "Ustaw pasiekę, aby otrzymywać prognozę i ostrzeżenia.")
                    MacButton("Wskaż na mapie", { vm.startPick(PickMode.APIARY) }, Modifier.fillMaxWidth(), icon = BeeIcons.Map)
                }
                f == null && st.weatherLoading -> GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = p.accent)
                        Spacer(Modifier.width(12.dp))
                        Text("Pobieram prognozę…", style = BeeType.Body, color = p.text)
                    }
                }
                f == null -> GlassCard {
                    EmptyState(BeeIcons.Cloud, "Brak prognozy", st.weatherError ?: "Spróbuj ponownie później.")
                    MacButton("Spróbuj ponownie", vm::refreshWeather, Modifier.fillMaxWidth(), style = ButtonStyle.Secondary, icon = BeeIcons.Refresh)
                }
                else -> {
                    SectionLabel("Zagrożenia i zalecenia")
                    if (st.threats.isEmpty()) {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconTile(BeeIcons.Shield, Mac.Green, size = 36.dp, corner = 10.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Brak zagrożeń pogodowych", style = BeeType.Headline, color = p.text)
                                    Text("Najbliższe 7 dni nie zapowiadają warunków groźnych dla rodzin.", style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            st.threats.forEach { ThreatCard(it) }
                        }
                    }

                    SectionLabel("Najbliższe dni")
                    GlassCard(padding = PaddingValues(vertical = 6.dp)) {
                        val lo = f.daily.minOfOrNull { it.tMin } ?: 0.0
                        val hi = f.daily.maxOfOrNull { it.tMax } ?: 1.0
                        f.daily.forEachIndexed { i, d ->
                            DayRow(d, lo, hi, showDivider = i < f.daily.lastIndex)
                        }
                    }

                    SectionLabel("Jak czytać prognozę")
                    GlassCard {
                        Bullet("Pszczoły zwykle oblatują się przy temperaturze od ok. 12 °C, bez deszczu i silnego wiatru.", Mac.Green)
                        Bullet("Kropka przy dniu: zielona – dobre warunki lotów, szara – loty ograniczone.", Mac.Gray)
                        Bullet("Ostrzeżenia mają charakter orientacyjny – zawsze obserwuj swoją pasiekę.", Mac.Orange)
                    }
                    Text(
                        "Dane pogodowe: Open-Meteo.com (CC BY 4.0)",
                        style = BeeType.Caption.copy(fontWeight = FontWeight.Normal),
                        color = p.textTertiary,
                        modifier = Modifier.padding(start = 6.dp, top = 10.dp)
                    )
                }
            }
            Spacer(Modifier.height(DockSpace))
        }
    }
}

@Composable
private fun ThreatCard(t: Threat) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    GlassCard(Modifier.animateContentSize(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(t.type.icon(), t.type.color(t.level), size = 36.dp, corner = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.type.title, style = BeeType.Headline, color = p.text)
                Text("${dayName(t.date)}, ${shortDate(t.date)}", style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
            }
            Pill(t.level.label, t.level.color)
        }
        Spacer(Modifier.height(8.dp))
        Text(t.details, style = BeeType.Callout, color = p.text)
        if (open) {
            Spacer(Modifier.height(10.dp))
            Text("Co zrobić", style = BeeType.Section, color = p.textSecondary)
            Spacer(Modifier.height(4.dp))
            Knowledge.weatherAdvice(t.type).forEach { Bullet(it, t.type.color(t.level)) }
        } else {
            Spacer(Modifier.height(6.dp))
            Text("Pokaż zalecenia ›", style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold), color = p.accent)
        }
    }
}

@Composable
private fun DayRow(d: DailyWeather, lo: Double, hi: Double, showDivider: Boolean) {
    val p = LocalPalette.current
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.width(86.dp)) {
                Text(dayName(d.date), style = BeeType.Headline, color = p.text, maxLines = 1)
                Text(shortDate(d.date), style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
            }
            Box(contentAlignment = Alignment.BottomEnd) {
                Icon(weatherIcon(d.weatherCode), WeatherCodes.describe(d.weatherCode), Modifier.size(26.dp), tint = p.text)
                Box(
                    Modifier
                        .size(8.dp)
                        .offset(x = 2.dp, y = 2.dp)
                        .background(if (d.goodFlight) Mac.Green else Mac.Gray, CircleShape)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fmtTemp(d.tMin), style = BeeType.Callout, color = p.textSecondary, modifier = Modifier.width(34.dp))
                    TempBar(d.tMin, d.tMax, lo, hi, Modifier.weight(1f))
                    Text(fmtTemp(d.tMax), style = BeeType.Callout.copy(fontWeight = FontWeight.SemiBold), color = p.text, modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.height(3.dp))
                val extras = buildList {
                    if (d.precipitation >= 0.5) add("💧 ${"%.1f".format(d.precipitation)} mm")
                    if (d.gustsMax >= 30) add("💨 ${d.gustsMax.roundToInt()} km/h")
                    add(ThreatAnalyzer.flightSummary(d))
                }
                Text(extras.joinToString("  ·  "), style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary, maxLines = 1)
            }
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(0.5.dp).background(p.separator))
        }
    }
}

@Composable
private fun TempBar(tMin: Double, tMax: Double, lo: Double, hi: Double, modifier: Modifier) {
    val p = LocalPalette.current
    val span = (hi - lo).coerceAtLeast(1.0)
    val start = ((tMin - lo) / span).toFloat().coerceIn(0f, 1f)
    val end = ((tMax - lo) / span).toFloat().coerceIn(start, 1f)
    BoxWithConstraints(
        modifier
            .height(5.dp)
            .clip(RoundedCornerShape(50))
            .background(p.field)
    ) {
        val w = maxWidth
        Box(
            Modifier
                .offset(x = w * start)
                .width((w * (end - start)).coerceAtLeast(6.dp))
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Mac.Cyan, Mac.Green, Mac.Yellow, Mac.Orange)))
        )
    }
}
