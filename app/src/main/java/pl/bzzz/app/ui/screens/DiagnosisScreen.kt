package pl.bzzz.app.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.bzzz.app.data.AiResult
import pl.bzzz.app.data.DiagPhoto
import pl.bzzz.app.data.DiseaseType
import pl.bzzz.app.data.Photos
import pl.bzzz.app.domain.SymptomChecker
import pl.bzzz.app.domain.SymptomMatch
import pl.bzzz.app.ui.AppViewModel
import pl.bzzz.app.ui.DiagState
import pl.bzzz.app.ui.DockSpace
import pl.bzzz.app.ui.Tab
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
import pl.bzzz.app.ui.components.ToolbarButton
import pl.bzzz.app.ui.icon
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.pct
import pl.bzzz.app.ui.theme.BeeType
import pl.bzzz.app.ui.theme.LocalPalette
import pl.bzzz.app.ui.theme.Mac
import pl.bzzz.app.ui.uiColor

/** Połączony wynik: zdjęcie (AI) + ankieta objawów. */
private data class Combined(
    val type: DiseaseType,
    val score: Double,
    val aiProb: Double?,
    val symShare: Double?,
    val evidence: List<String>,
    val against: List<String>,
    val matched: List<String>
)

private fun combine(ai: AiResult?, sym: List<SymptomMatch>): List<Combined> {
    val types = (ai?.candidates?.mapNotNull { it.type } ?: emptyList()) + sym.map { it.type }
    val hasSym = sym.isNotEmpty()
    return types.distinct().map { t ->
        val a = ai?.candidates?.firstOrNull { it.type == t }
        val s = sym.firstOrNull { it.type == t }
        val aiP = if (ai != null) a?.probability ?: 0.0 else null
        val sP = if (hasSym) s?.share ?: 0.0 else null
        val score = when {
            aiP != null && sP != null -> 0.7 * aiP + 0.3 * sP
            aiP != null -> aiP
            else -> sP ?: 0.0
        }
        Combined(t, score, aiP, sP, a?.evidence ?: emptyList(), a?.against ?: emptyList(), s?.matched ?: emptyList())
    }.filter { it.score >= 0.03 }.sortedByDescending { it.score }.take(5)
}

@Composable
fun DiagnosisScreen(vm: AppViewModel, st: UiState) {
    val d = st.diag
    val help = d.openHelp
    if (help != null) {
        DiseaseHelp(vm, st, help, onBack = { vm.openHelp(null) })
        return
    }
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var captureUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = captureUri
        if (ok && u != null) vm.addPhoto(u)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.addPhoto(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        MacTitleBar("Diagnoza", subtitle = "Zdjęcie + objawy = trafniejsza ocena") {
            ToolbarButton(BeeIcons.Refresh, "Od nowa", onClick = vm::resetDiagnosis)
        }
        Column(Modifier.padding(horizontal = 16.dp)) {

            // ------------------------------------------------------ 1. zdjęcia
            SectionLabel("1 · Zdjęcia (do 3)")
            GlassCard {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    d.photos.forEach { PhotoThumb(it) { vm.removePhoto(it.id) } }
                    if (d.photos.size < 3) {
                        AddTile(BeeIcons.Camera, "Aparat") {
                            try {
                                val u = Photos.newCaptureUri(ctx)
                                captureUri = u
                                camera.launch(u)
                            } catch (_: ActivityNotFoundException) {
                                vm.toast("Brak aplikacji aparatu – wybierz zdjęcie z galerii")
                            } catch (_: Exception) {
                                vm.toast("Nie udało się uruchomić aparatu")
                            }
                        }
                        AddTile(BeeIcons.Image, "Galeria") {
                            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                    if (d.loadingPhoto) {
                        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = p.accent)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                PhotoTips()
            }
            if (!vm.aiConfigured) {
                Spacer(Modifier.height(10.dp))
                Banner(
                    BeeIcons.Sparkles, Mac.Purple, "Analiza zdjęć jest wyłączona",
                    "Dodaj klucz API (Claude, Gemini lub OpenAI) w Ustawieniach. Bez klucza działa ankieta objawów.",
                    onClick = { vm.selectTab(Tab.SETTINGS) }
                )
            }

            // ------------------------------------------------------ 2. objawy
            SectionLabel("2 · Co widzisz? (zaznacz wszystko, co pasuje)")
            SymptomChecker.groups.forEach { g ->
                SymptomGroupCard(g.title, g.hint, g.items.map { it.id to it.label }, d.symptoms, vm::toggleSymptom)
                Spacer(Modifier.height(10.dp))
            }

            // ------------------------------------------------------ 3. analiza
            Spacer(Modifier.height(6.dp))
            MacButton(
                when {
                    d.running -> "Analizuję…"
                    d.photos.isNotEmpty() && vm.aiConfigured -> "Analizuj zdjęcia i objawy"
                    else -> "Oceń objawy"
                },
                vm::runDiagnosis,
                Modifier.fillMaxWidth(),
                icon = BeeIcons.Stethoscope,
                enabled = !d.running && (d.photos.isNotEmpty() || d.symptoms.isNotEmpty())
            )
            if (d.running) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = p.accent)
                    Spacer(Modifier.width(10.dp))
                    Text("Model analizuje zdjęcia – to może potrwać do minuty.", style = BeeType.Callout, color = p.textSecondary)
                }
            }

            if (d.analyzed && !d.running) {
                Results(vm, d)
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Ocena ma charakter pomocniczy i nie zastępuje badania laboratoryjnego ani lekarza weterynarii. " +
                    "Zdjęcia są wysyłane wyłącznie do wybranego dostawcy AI, bez danych o lokalizacji.",
                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(Modifier.height(DockSpace))
        }
    }
}

@Composable
private fun Results(vm: AppViewModel, d: DiagState) {
    val p = LocalPalette.current
    val ai = d.ai
    val sym = SymptomChecker.evaluate(d.symptoms)
    val combined = combine(ai, sym)
    val topAi = ai?.candidates?.firstOrNull()?.type
    val topSym = sym.firstOrNull()?.type
    val agree = topAi != null && topSym != null && topAi == topSym

    SectionLabel("3 · Wynik")

    d.aiError?.let {
        Banner(BeeIcons.Warning, Mac.Orange, "Bez analizy zdjęcia", it)
        Spacer(Modifier.height(10.dp))
    }

    // ------------------------------------------------- nagłówek wyniku
    GlassCard {
        val (confLabel, confColor) = confidence(ai, agree, sym.isNotEmpty())
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(BeeIcons.Stethoscope, confColor, size = 36.dp, corner = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pewność oceny: $confLabel", style = BeeType.Headline, color = p.text)
                Text(
                    when {
                        ai != null && sym.isNotEmpty() -> "Zdjęcie (${ai.model}) + ankieta objawów"
                        ai != null -> "Zdjęcie (${ai.model})"
                        else -> "Tylko ankieta objawów"
                    },
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                )
            }
        }
        if (agree) {
            Spacer(Modifier.height(10.dp))
            Pill("Zdjęcie i objawy wskazują to samo", Mac.Green, icon = BeeIcons.Check)
        } else if (topAi != null && topSym != null) {
            Spacer(Modifier.height(10.dp))
            Pill("Zdjęcie i objawy wskazują różne przyczyny", Mac.Orange, icon = BeeIcons.Warning)
        }
        if (ai != null) {
            if (ai.summary.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(ai.summary, style = BeeType.Callout, color = p.text)
            }
            if (ai.poorImage || ai.imageNotes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Jakość zdjęć: ${qualityLabel(ai.imageQuality)}" + if (ai.imageNotes.isNotBlank()) " – ${ai.imageNotes}" else "",
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                )
            }
        }
    }

    if (ai?.notBees == true) {
        Spacer(Modifier.height(10.dp))
        Banner(BeeIcons.Info, Mac.Gray, "Nie rozpoznano pszczół ani plastra", "Zrób zdjęcie plastra z czerwiem lub pszczół z bliska, w dobrym świetle.")
    }
    if (ai?.urgent == true || combined.any { it.type.notifiable && it.score >= 0.15 }) {
        Spacer(Modifier.height(10.dp))
        Banner(
            BeeIcons.Warning, Mac.Red, "Pilne: możliwa choroba do zgłoszenia",
            "Nie przemieszczaj rodzin ani sprzętu. Skontaktuj się z Powiatowym Lekarzem Weterynarii – tylko badanie laboratoryjne potwierdza rozpoznanie."
        )
    }

    // ---------------------------------------------------------- kandydaci
    Spacer(Modifier.height(12.dp))
    if (combined.isEmpty()) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(BeeIcons.Shield, Mac.Green, size = 32.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (ai != null && ai.healthyProbability >= 0.5) "Nie widać objawów choroby (${pct(ai.healthyProbability)})"
                    else "Brak wyraźnego wskazania. Dodaj zdjęcia z bliska lub zaznacz więcej objawów.",
                    style = BeeType.Body, color = p.text
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            combined.forEachIndexed { i, c -> CandidateCard(c, i == 0) { vm.openHelp(c.type) } }
        }
        if (ai != null && ai.healthyProbability >= 0.1) {
            Spacer(Modifier.height(8.dp))
            Text("Brak choroby (wg zdjęcia): ${pct(ai.healthyProbability)}", style = BeeType.Callout, color = p.textSecondary, modifier = Modifier.padding(start = 6.dp))
        }
    }

    // ------------------------------------------------- jak potwierdzić
    val tests = ((ai?.tests ?: emptyList()) + (combined.firstOrNull()?.let { SymptomChecker.confirmatoryTests(it.type) } ?: emptyList())).distinct()
    if (tests.isNotEmpty()) {
        SectionLabel("Jak to potwierdzić")
        GlassCard { tests.take(6).forEach { Bullet(it, Mac.Indigo) } }
    }
    val obs = ai?.observations ?: emptyList()
    if (obs.isNotEmpty()) {
        SectionLabel("Co widać na zdjęciach")
        GlassCard { obs.take(8).forEach { Bullet(it, Mac.Gray) } }
    }
    val more = ai?.morePhotos ?: emptyList()
    if (more.isNotEmpty()) {
        SectionLabel("Dla trafniejszej oceny dodaj")
        GlassCard { more.take(4).forEach { Bullet(it, Mac.Purple) } }
    }
}

@Composable
private fun CandidateCard(c: Combined, top: Boolean, onHelp: () -> Unit) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(top) }
    GlassCard(Modifier.fillMaxWidth().animateContentSize(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(c.type.icon(), c.type.uiColor, size = 38.dp, corner = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.type.shortName, style = BeeType.Headline, color = p.text)
                Text(
                    listOfNotNull(
                        c.aiProb?.let { "zdjęcie ${pct(it)}" },
                        c.symShare?.let { "objawy ${pct(it)}" }
                    ).joinToString(" · "),
                    style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                )
            }
            Text(pct(c.score), style = BeeType.Title, color = c.type.uiColor)
        }
        Spacer(Modifier.height(8.dp))
        ScoreBar(c.score, c.type.uiColor)
        if (c.type.notifiable) {
            Spacer(Modifier.height(8.dp))
            Pill("Obowiązek zgłoszenia", Mac.Red, icon = BeeIcons.Warning)
        }
        if (open) {
            if (c.evidence.isNotEmpty() || c.matched.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Za tym przemawia", style = BeeType.Section, color = p.textSecondary)
                c.evidence.take(4).forEach { Bullet(it, Mac.Green) }
                c.matched.take(4).forEach { Bullet("Z ankiety: $it", Mac.Green) }
            }
            if (c.against.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Przeciw", style = BeeType.Section, color = p.textSecondary)
                c.against.take(3).forEach { Bullet(it, Mac.Orange) }
            }
            Spacer(Modifier.height(12.dp))
            MacButton("Co robić, leki i środki", onHelp, Modifier.fillMaxWidth(), icon = BeeIcons.Shield)
        }
    }
}

@Composable
private fun ScoreBar(v: Double, color: Color) {
    val p = LocalPalette.current
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(p.field)
    ) {
        Box(
            Modifier
                .width(maxWidth * v.toFloat().coerceIn(0.02f, 1f))
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
private fun SymptomGroupCard(
    title: String,
    hint: String,
    items: List<Pair<String, String>>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    val p = LocalPalette.current
    val count = items.count { it.first in selected }
    var open by remember { mutableStateOf(title == "Czerw") }
    GlassCard(Modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = BeeType.Headline, color = p.text)
                Text(hint, style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
            }
            if (count > 0) {
                Pill("$count", Mac.Honey)
                Spacer(Modifier.width(8.dp))
            }
            Icon(if (open) BeeIcons.ChevronLeft else BeeIcons.ChevronRight, null, Modifier.size(14.dp), tint = p.textTertiary)
        }
        if (open) {
            items.forEach { (id, label) ->
                val on = id in selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(id) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (on) Mac.HoneyDeep else Color.Transparent)
                            .border(1.4.dp, if (on) Mac.HoneyDeep else p.textTertiary, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (on) Icon(BeeIcons.Check, null, Modifier.size(14.dp), tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = BeeType.Callout, color = p.text)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PhotoThumb(ph: DiagPhoto, onRemove: () -> Unit) {
    val bmp = remember(ph.id) { ph.preview.asImageBitmap() }
    Box(Modifier.size(96.dp)) {
        Image(
            bmp, null,
            Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) { Icon(BeeIcons.Close, "Usuń", Modifier.size(12.dp), tint = Color.White) }
        val q = ph.quality
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(5.dp)
                .clip(RoundedCornerShape(6.dp))
                .background((if (q == "OK") Mac.Green else Mac.Orange).copy(alpha = 0.9f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) { Text(q, style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold), color = Color.White) }
    }
}

@Composable
private fun AddTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.field)
            .border(1.dp, p.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, Modifier.size(28.dp), tint = p.accent)
        Spacer(Modifier.height(6.dp))
        Text(label, style = BeeType.Caption, color = p.text)
    }
}

@Composable
private fun PhotoTips() {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Column(Modifier.animateContentSize()) {
        Row(Modifier.clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Icon(BeeIcons.Bulb, null, Modifier.size(16.dp), tint = Mac.Orange)
            Spacer(Modifier.width(6.dp))
            Text(if (open) "Jak zrobić dobre zdjęcie ›" else "Jak zrobić dobre zdjęcie? ›", style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold), color = p.accent)
        }
        if (open) {
            Spacer(Modifier.height(6.dp))
            listOf(
                "Strząśnij pszczoły z plastra – choroby czerwiu widać w komórkach i na wieczkach.",
                "Fotografuj w świetle dziennym, bez lampy błyskowej, plaster lekko pod kątem do słońca.",
                "Jedno zdjęcie całego plastra + jedno z bliska (10–15 cm) na podejrzane komórki.",
                "Przy roztoczach i szkodnikach – zdjęcie makro z ostrością na owadzie.",
                "Dobrze, gdy na jednym zdjęciu widać też zdrowy fragment czerwiu dla porównania."
            ).forEach { Bullet(it, Mac.Orange, BeeType.Caption.copy(fontWeight = FontWeight.Normal)) }
        }
    }
}

private fun qualityLabel(q: String) = when (q) {
    "good" -> "dobra"
    "fair" -> "średnia"
    "poor" -> "słaba"
    else -> q
}

private fun confidence(ai: AiResult?, agree: Boolean, hasSym: Boolean): Pair<String, Color> {
    if (ai == null) return (if (hasSym) "orientacyjna (bez zdjęcia)" else "niska") to Mac.Gray
    if (ai.notBees || ai.poorImage) return "niska" to Mac.Orange
    return when (ai.confidence) {
        "high" -> if (!hasSym || agree) "wysoka" to Mac.Green else "średnia" to Mac.Orange
        "medium" -> if (agree) "średnia–wysoka" to Mac.Green else "średnia" to Mac.Orange
        else -> "niska" to Mac.Orange
    }
}
