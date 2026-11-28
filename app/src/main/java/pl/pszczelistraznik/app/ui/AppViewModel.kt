package pl.pszczelistraznik.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pszczelistraznik.app.data.DiseaseType
import pl.pszczelistraznik.app.data.Forecast
import pl.pszczelistraznik.app.data.LocationHelper
import pl.pszczelistraznik.app.data.NewReport
import pl.pszczelistraznik.app.data.Prefs
import pl.pszczelistraznik.app.data.Report
import pl.pszczelistraznik.app.data.ReportsRepository
import pl.pszczelistraznik.app.data.Settings
import pl.pszczelistraznik.app.data.Severity
import pl.pszczelistraznik.app.data.Threat
import pl.pszczelistraznik.app.data.WeatherRepository
import pl.pszczelistraznik.app.domain.Geo
import pl.pszczelistraznik.app.domain.ThreatAnalyzer

enum class Tab { HOME, MAP, WEATHER, ADVICE, SETTINGS }

enum class PickMode { NONE, APIARY, REPORT }

enum class LocationSource { APIARY, MAP, GPS }

data class ReportDraft(
    val disease: DiseaseType = DiseaseType.VARROA,
    val severity: Severity = Severity.MEDIUM,
    val note: String = "",
    val source: LocationSource = LocationSource.APIARY,
    /** Punkt wskazany na mapie / z GPS (przed rozmyciem). */
    val point: Pair<Double, Double>? = null
)

data class UiState(
    val tab: Tab = Tab.HOME,
    val settings: Settings = Settings(),
    val online: Boolean = false,
    val forecast: Forecast? = null,
    val threats: List<Threat> = emptyList(),
    val weatherLoading: Boolean = false,
    val weatherError: String? = null,
    val reports: List<Report> = emptyList(),
    val reportsLoading: Boolean = false,
    val reportsError: String? = null,
    val pickMode: PickMode = PickMode.NONE,
    val showReportSheet: Boolean = false,
    val draft: ReportDraft = ReportDraft(),
    val submitting: Boolean = false,
    val selectedReport: Report? = null,
    val openDisease: DiseaseType? = null,
    val mapFilter: Set<DiseaseType> = emptySet(),
    val centerOn: Pair<Double, Double>? = null,
    val myReportIds: Set<String> = emptySet(),
    val confirmedIds: Set<String> = emptySet(),
    val toast: String? = null,
    val locating: Boolean = false
) {
    /** Zgłoszenia w promieniu alarmowym od pasieki. */
    val nearby: List<Pair<Report, Double>>
        get() {
            val lat = settings.apiaryLat ?: return emptyList()
            val lon = settings.apiaryLon ?: return emptyList()
            return reports.map { it to Geo.distanceKm(lat, lon, it.lat, it.lon) }
                .filter { it.second <= settings.alertRadiusKm }
                .sortedBy { it.second }
        }

    val visibleReports: List<Report>
        get() = if (mapFilter.isEmpty()) reports else reports.filter { it.disease in mapFilter }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val weatherRepo = WeatherRepository(prefs)
    private val reportsRepo = ReportsRepository(app, prefs)

    private val _state = MutableStateFlow(
        UiState(
            settings = prefs.load(),
            online = reportsRepo.isOnline,
            myReportIds = prefs.myReportIds,
            confirmedIds = prefs.confirmedIds
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var weatherJob: Job? = null

    init {
        refreshAll()
    }

    val isFirstRun: Boolean get() = !prefs.onboardingDone
    fun finishOnboarding() { prefs.onboardingDone = true }

    fun refreshAll() {
        refreshWeather()
        refreshReports()
    }

    // ---------------------------------------------------------- nawigacja

    fun selectTab(t: Tab) = _state.update { it.copy(tab = t, openDisease = if (t == Tab.ADVICE) it.openDisease else null) }

    fun openDisease(t: DiseaseType) = _state.update { it.copy(tab = Tab.ADVICE, openDisease = t, selectedReport = null) }
    fun closeDisease() = _state.update { it.copy(openDisease = null) }

    fun toast(msg: String) = _state.update { it.copy(toast = msg) }
    fun clearToast() = _state.update { it.copy(toast = null) }

    // -------------------------------------------------------------- pogoda

    fun refreshWeather() {
        val s = _state.value.settings
        val lat = s.apiaryLat ?: return
        val lon = s.apiaryLon ?: return
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            _state.update { it.copy(weatherLoading = true, weatherError = null) }
            try {
                val f = weatherRepo.forecast(lat, lon)
                _state.update {
                    it.copy(forecast = f, threats = ThreatAnalyzer.analyze(f.daily), weatherLoading = false)
                }
            } catch (e: Exception) {
                _state.update { it.copy(weatherLoading = false, weatherError = "Nie udało się pobrać prognozy. Sprawdź internet.") }
            }
        }
    }

    // ---------------------------------------------------------- zgłoszenia

    fun refreshReports() {
        viewModelScope.launch {
            _state.update { it.copy(reportsLoading = true, reportsError = null, online = reportsRepo.isOnline) }
            try {
                val list = reportsRepo.fetch(_state.value.settings.historyDays)
                _state.update { it.copy(reports = list, reportsLoading = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(reportsLoading = false, reportsError = "Brak połączenia z serwerem ostrzeżeń: ${e.message ?: "błąd"}")
                }
            }
        }
    }

    fun selectReport(r: Report?) = _state.update { it.copy(selectedReport = r) }

    fun toggleFilter(t: DiseaseType?) = _state.update {
        if (t == null) it.copy(mapFilter = emptySet())
        else it.copy(mapFilter = if (t in it.mapFilter) it.mapFilter - t else it.mapFilter + t)
    }

    fun openReportSheet() = _state.update {
        val src = if (it.settings.hasApiary) LocationSource.APIARY else LocationSource.MAP
        it.copy(showReportSheet = true, draft = it.draft.copy(source = src), selectedReport = null)
    }

    fun closeReportSheet() = _state.update { it.copy(showReportSheet = false) }

    fun updateDraft(d: ReportDraft) = _state.update { it.copy(draft = d) }

    fun resetDraft() = _state.update { it.copy(draft = ReportDraft()) }

    fun draftUseGps() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(locating = true) }
            val loc = LocationHelper.current(ctx)
            _state.update {
                if (loc == null) it.copy(locating = false, toast = "Nie udało się ustalić lokalizacji")
                else it.copy(locating = false, draft = it.draft.copy(source = LocationSource.GPS, point = loc.latitude to loc.longitude))
            }
        }
    }

    /** Punkt (przed rozmyciem), z którego powstanie zgłoszenie. */
    fun draftRawPoint(st: UiState = _state.value): Pair<Double, Double>? = when (st.draft.source) {
        LocationSource.APIARY -> st.settings.apiaryLat?.let { la -> st.settings.apiaryLon?.let { lo -> la to lo } }
        LocationSource.MAP, LocationSource.GPS -> st.draft.point
    }

    fun submitReport() {
        val st = _state.value
        val raw = draftRawPoint(st) ?: run { toast("Wskaż przybliżoną lokalizację"); return }
        val (lat, lon) = Geo.snapToGrid(raw.first, raw.second, st.settings.precisionKm)
        val nr = NewReport(
            disease = st.draft.disease,
            severity = st.draft.severity,
            lat = lat,
            lon = lon,
            precisionKm = st.settings.precisionKm,
            note = st.draft.note.trim().ifBlank { null }
        )
        viewModelScope.launch {
            _state.update { it.copy(submitting = true) }
            try {
                reportsRepo.submit(nr)
                _state.update {
                    it.copy(
                        submitting = false, showReportSheet = false, draft = ReportDraft(),
                        myReportIds = prefs.myReportIds, tab = Tab.MAP, centerOn = lat to lon,
                        toast = if (reportsRepo.isOnline) "Dziękujemy! Ostrzeżenie zostało opublikowane."
                        else "Zapisano lokalnie (brak serwera ostrzeżeń)."
                    )
                }
                refreshReports()
            } catch (e: Exception) {
                _state.update { it.copy(submitting = false, toast = "Nie wysłano: ${e.message ?: "błąd sieci"}") }
            }
        }
    }

    fun confirmReport(r: Report) {
        viewModelScope.launch {
            try {
                val n = reportsRepo.confirm(r.id)
                _state.update { st ->
                    val updated = r.copy(confirmations = n)
                    st.copy(
                        reports = st.reports.map { if (it.id == r.id) updated else it },
                        selectedReport = updated,
                        confirmedIds = prefs.confirmedIds,
                        toast = "Dziękujemy za potwierdzenie"
                    )
                }
            } catch (e: Exception) {
                toast("Nie udało się potwierdzić: ${e.message ?: "błąd"}")
            }
        }
    }

    fun deleteReport(r: Report) {
        viewModelScope.launch {
            try {
                reportsRepo.delete(r)
                _state.update { st ->
                    st.copy(
                        reports = st.reports.filterNot { it.id == r.id },
                        selectedReport = null,
                        myReportIds = prefs.myReportIds,
                        toast = "Zgłoszenie wycofane"
                    )
                }
            } catch (e: Exception) {
                toast("Nie udało się usunąć: ${e.message ?: "błąd"}")
            }
        }
    }

    // -------------------------------------------------------- wybór na mapie

    fun startPick(mode: PickMode) = _state.update {
        it.copy(pickMode = mode, tab = Tab.MAP, showReportSheet = false, selectedReport = null)
    }

    fun cancelPick() = _state.update {
        it.copy(pickMode = PickMode.NONE, showReportSheet = it.pickMode == PickMode.REPORT)
    }

    fun onMapTap(lat: Double, lon: Double) {
        when (_state.value.pickMode) {
            PickMode.APIARY -> {
                setApiary(lat, lon)
                _state.update { it.copy(pickMode = PickMode.NONE, toast = "Zapisano lokalizację pasieki") }
            }
            PickMode.REPORT -> _state.update {
                it.copy(
                    pickMode = PickMode.NONE,
                    showReportSheet = true,
                    draft = it.draft.copy(source = LocationSource.MAP, point = lat to lon)
                )
            }
            PickMode.NONE -> _state.update { it.copy(selectedReport = null) }
        }
    }

    fun consumeCenter() = _state.update { it.copy(centerOn = null) }

    fun centerOn(lat: Double, lon: Double) = _state.update { it.copy(centerOn = lat to lon) }

    // ------------------------------------------------------------ ustawienia

    fun saveSettings(s: Settings) {
        val old = _state.value.settings
        prefs.save(s)
        _state.update { it.copy(settings = s, online = reportsRepo.isOnline) }
        if (old.apiaryLat != s.apiaryLat || old.apiaryLon != s.apiaryLon) refreshWeather()
        if (old.historyDays != s.historyDays || old.serverUrl != s.serverUrl || old.serverKey != s.serverKey) refreshReports()
    }

    fun setApiary(lat: Double, lon: Double) {
        saveSettings(_state.value.settings.copy(apiaryLat = lat, apiaryLon = lon))
    }

    fun apiaryFromGps() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(locating = true) }
            val loc = LocationHelper.current(ctx)
            if (loc == null) {
                _state.update { it.copy(locating = false, toast = "Nie udało się ustalić lokalizacji. Wskaż pasiekę na mapie.") }
            } else {
                _state.update { it.copy(locating = false, toast = "Zapisano lokalizację pasieki") }
                setApiary(loc.latitude, loc.longitude)
            }
        }
    }

    fun testServer(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val msg = try {
                reportsRepo.testConnection()
            } catch (e: Exception) {
                "Błąd połączenia: ${e.message ?: "nieznany"}"
            }
            onResult(msg)
        }
    }

    val usesBuildConfigServer: Boolean
        get() = _state.value.settings.serverUrl.isBlank() && prefs.serverConfig() != null
}
