package pl.pszczelistraznik.app.ui.screens

import android.content.Context
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.TilesOverlay
import pl.pszczelistraznik.app.R
import pl.pszczelistraznik.app.data.Report
import pl.pszczelistraznik.app.domain.Geo
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.DockSpace
import pl.pszczelistraznik.app.ui.LocationSource
import pl.pszczelistraznik.app.ui.PickMode
import pl.pszczelistraznik.app.ui.UiState
import pl.pszczelistraznik.app.ui.components.Banner
import pl.pszczelistraznik.app.ui.components.ButtonStyle
import pl.pszczelistraznik.app.ui.components.Chip
import pl.pszczelistraznik.app.ui.components.IconTile
import pl.pszczelistraznik.app.ui.components.MacButton
import pl.pszczelistraznik.app.ui.components.Pill
import pl.pszczelistraznik.app.ui.components.TrafficLights
import pl.pszczelistraznik.app.ui.icon
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac
import pl.pszczelistraznik.app.ui.timeAgo
import pl.pszczelistraznik.app.ui.uiColor

private const val POLAND_LAT = 52.07
private const val POLAND_LON = 19.48

@Composable
fun MapScreen(vm: AppViewModel, st: UiState) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = ctx.resources.displayMetrics.density

    val onTap by rememberUpdatedState { lat: Double, lon: Double -> vm.onMapTap(lat, lon) }

    val mapView = remember {
        MapView(ctx).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 4.0
            maxZoomLevel = 18.0
            val lat = st.settings.apiaryLat ?: POLAND_LAT
            val lon = st.settings.apiaryLon ?: POLAND_LON
            controller.setZoom(if (st.settings.hasApiary) 10.0 else 6.0)
            controller.setCenter(GeoPoint(lat, lon))
            if (p.isDark) overlayManager.tilesOverlay.setColorFilter(TilesOverlay.INVERT_COLORS)
        }
    }
    val events = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(gp: GeoPoint): Boolean {
                onTap(gp.latitude, gp.longitude)
                return true
            }
            override fun longPressHelper(gp: GeoPoint): Boolean = false
        })
    }

    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Przerysowanie warstw przy zmianie danych
    LaunchedEffect(st.visibleReports, st.settings, st.selectedReport?.id, st.pickMode, st.draft, st.showReportSheet) {
        rebuildOverlays(ctx, mapView, events, st, density) { vm.selectReport(it) }
    }

    LaunchedEffect(st.centerOn) {
        st.centerOn?.let { (lat, lon) ->
            mapView.controller.animateTo(GeoPoint(lat, lon), 11.0, 700L)
            vm.consumeCenter()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        // ------------------------------------------------ górny pasek
        Column(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
        ) {
            if (st.pickMode != PickMode.NONE) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.cardStrong)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTile(BeeIcons.Pin, Mac.Orange, size = 36.dp, corner = 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (st.pickMode == PickMode.APIARY) "Wskaż swoją pasiekę" else "Wskaż okolicę wystąpienia",
                            style = BeeType.Headline, color = p.text
                        )
                        Text(
                            if (st.pickMode == PickMode.APIARY) "Dotknij mapy. Położenie zostaje tylko w telefonie."
                            else "Dotknij mapy. Wyślemy tylko przybliżony obszar (${st.settings.precisionKm} km).",
                            style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    MacButton("Anuluj", vm::cancelPick, style = ButtonStyle.Secondary)
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.dock)
                        .border(0.6.dp, p.border, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrafficLights()
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Mapa ostrzeżeń", style = BeeType.Headline, color = p.text)
                            Text(
                                "${st.visibleReports.size} zgłoszeń · ostatnie ${st.settings.historyDays} dni" +
                                    if (!st.online) " · tryb lokalny" else "",
                                style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary
                            )
                        }
                    }
                    val present = st.reports.map { it.disease }.distinct().sortedBy { it.ordinal }
                    if (present.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Chip("Wszystkie", st.mapFilter.isEmpty()) { vm.toggleFilter(null) }
                            present.forEach { d ->
                                Chip(d.shortName, d in st.mapFilter, d.uiColor) { vm.toggleFilter(d) }
                            }
                        }
                    }
                }
            }
        }

        // ------------------------------------------- przyciski po prawej
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapButton(BeeIcons.Plus, "Przybliż") { mapView.controller.zoomIn() }
            MapButton(Minus, "Oddal") { mapView.controller.zoomOut() }
            if (st.settings.hasApiary) {
                MapButton(BeeIcons.Crosshair, "Moja pasieka") {
                    mapView.controller.animateTo(GeoPoint(st.settings.apiaryLat!!, st.settings.apiaryLon!!), 10.0, 600L)
                }
            }
            MapButton(BeeIcons.Refresh, "Odśwież") { vm.refreshReports() }
        }

        // ---------------------------------------------- dół: karta / FAB
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = if (st.pickMode == PickMode.NONE) DockSpace - 16.dp else 16.dp)
                .fillMaxWidth()
        ) {
            AnimatedVisibility(
                visible = st.selectedReport != null && st.pickMode == PickMode.NONE,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                st.selectedReport?.let { ReportCard(vm, st, it) }
            }
            if (st.selectedReport == null && st.pickMode == PickMode.NONE) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    MacButton("Zgłoś chorobę", vm::openReportSheet, icon = BeeIcons.Plus)
                }
            }
        }
    }
}

@Composable
private fun MapButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(42.dp)
            .shadow(8.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(p.cardStrong)
            .border(0.6.dp, p.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, Modifier.size(20.dp), tint = p.text)
    }
}

private val Minus: ImageVector by lazy {
    ImageVector.Builder("Minus", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.addPathNodes("M5 12 H19"),
            stroke = androidx.compose.ui.graphics.SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }.build()
}

@Composable
private fun ReportCard(vm: AppViewModel, st: UiState, r: Report) {
    val p = LocalPalette.current
    val mine = r.id in st.myReportIds
    val confirmed = r.id in st.confirmedIds
    val km = if (st.settings.hasApiary) Geo.distanceKm(st.settings.apiaryLat!!, st.settings.apiaryLon!!, r.lat, r.lon) else null
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(p.cardStrong)
            .border(0.6.dp, p.border, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(r.disease.icon(), r.disease.uiColor, size = 42.dp, corner = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.disease.shortName, style = BeeType.Title, color = p.text)
                Text(r.disease.latin, style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
            }
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.field)
                    .clickable { vm.selectReport(null) },
                contentAlignment = Alignment.Center
            ) { Icon(BeeIcons.Close, "Zamknij", Modifier.size(14.dp), tint = p.textSecondary) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(r.severity.label, if (r.severity.level >= 3) Mac.Red else if (r.severity.level == 2) Mac.Orange else Mac.Yellow)
            Pill(timeAgo(r.createdAt), Mac.Blue)
            if (km != null) Pill("${Geo.formatKm(km)} od Ciebie", Mac.Indigo)
            if (r.confirmations > 0) Pill("Potwierdzeń: ${r.confirmations}", Mac.Green, icon = BeeIcons.Check)
            if (mine) Pill("Twoje", Mac.Honey)
        }
        if (r.disease.notifiable) {
            Spacer(Modifier.height(10.dp))
            Banner(BeeIcons.Warning, Mac.Red, "Obowiązek zgłoszenia", "Ta choroba lub szkodnik podlega zgłoszeniu do odpowiednich służb.")
        }
        if (!r.note.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text("„${r.note}”", style = BeeType.Callout, color = p.text)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Obszar przybliżony (±${r.precisionKm} km) – dokładne położenie pasieki nie jest publikowane.",
            style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textTertiary
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacButton("Jak chronić ule", { vm.openDisease(r.disease) }, Modifier.weight(1f), icon = BeeIcons.Shield)
            when {
                mine -> MacButton("Wycofaj", { vm.deleteReport(r) }, style = ButtonStyle.Destructive, icon = BeeIcons.Trash)
                st.online && !r.isLocal && !confirmed -> MacButton("Też mam", { vm.confirmReport(r) }, style = ButtonStyle.Secondary, icon = BeeIcons.ThumbUp)
                else -> Unit
            }
        }
    }
}

private fun rebuildOverlays(
    ctx: Context,
    mv: MapView,
    events: MapEventsOverlay,
    st: UiState,
    density: Float,
    onSelect: (Report) -> Unit
) {
    mv.overlays.clear()
    mv.overlays.add(events)
    val picking = st.pickMode != PickMode.NONE

    // promień alarmowy wokół pasieki
    val aLat = st.settings.apiaryLat
    val aLon = st.settings.apiaryLon
    if (aLat != null && aLon != null) {
        val ring = Polygon(mv).apply {
            setPoints(Polygon.pointsAsCircle(GeoPoint(aLat, aLon), st.settings.alertRadiusKm * 1000.0))
            fillPaint.color = Mac.Honey.copy(alpha = 0.06f).toArgb()
            outlinePaint.color = Mac.HoneyDeep.copy(alpha = 0.8f).toArgb()
            outlinePaint.strokeWidth = 2f * density
            outlinePaint.pathEffect = DashPathEffect(floatArrayOf(10f * density, 7f * density), 0f)
            setOnClickListener { _, _, _ -> false }
        }
        mv.overlays.add(ring)
    }

    // zgłoszenia – rysowane jako obszary, nie punkty
    st.visibleReports.sortedBy { it.createdAt }.forEach { r ->
        val c = Color(r.disease.color)
        val selected = st.selectedReport?.id == r.id
        val poly = Polygon(mv).apply {
            setPoints(Polygon.pointsAsCircle(GeoPoint(r.lat, r.lon), Geo.displayRadiusMeters(r.precisionKm)))
            fillPaint.color = c.copy(alpha = if (selected) 0.45f else 0.28f).toArgb()
            fillPaint.style = Paint.Style.FILL
            outlinePaint.color = c.toArgb()
            outlinePaint.strokeWidth = (if (selected) 3.5f else 1.6f) * density
            setOnClickListener { _, _, _ ->
                if (picking) false else { onSelect(r); true }
            }
        }
        mv.overlays.add(poly)
    }

    // podgląd rozmytego obszaru nowego zgłoszenia
    if (st.showReportSheet || picking) {
        val raw = when (st.draft.source) {
            LocationSource.APIARY -> if (aLat != null && aLon != null) aLat to aLon else null
            else -> st.draft.point
        }
        if (raw != null && st.pickMode != PickMode.APIARY) {
            val (sLat, sLon) = Geo.snapToGrid(raw.first, raw.second, st.settings.precisionKm)
            val prev = Polygon(mv).apply {
                setPoints(Polygon.pointsAsCircle(GeoPoint(sLat, sLon), Geo.displayRadiusMeters(st.settings.precisionKm)))
                fillPaint.color = Mac.Blue.copy(alpha = 0.18f).toArgb()
                outlinePaint.color = Mac.Blue.toArgb()
                outlinePaint.strokeWidth = 2.5f * density
                outlinePaint.pathEffect = DashPathEffect(floatArrayOf(12f * density, 8f * density), 0f)
                setOnClickListener { _, _, _ -> false }
            }
            mv.overlays.add(prev)
        }
    }

    // własna pasieka (tylko lokalnie, nigdy nie wysyłana)
    if (aLat != null && aLon != null) {
        val m = Marker(mv).apply {
            position = GeoPoint(aLat, aLon)
            icon = ContextCompat.getDrawable(ctx, R.drawable.ic_marker_hive)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = st.settings.apiaryName
            setOnMarkerClickListener { _, _ -> false }
        }
        mv.overlays.add(m)
    }

    mv.overlays.add(CopyrightOverlay(ctx))
    mv.invalidate()
}
