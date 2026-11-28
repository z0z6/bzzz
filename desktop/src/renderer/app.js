'use strict';
/* global UI, icon, L */
const { h, iconEl, toast, sheet, toggle, segmented, select, spinner, group, row, busy } = UI;
// window.api – most z procesem głównym (preload.js)

const MONTHS_GEN = ['stycznia', 'lutego', 'marca', 'kwietnia', 'maja', 'czerwca', 'lipca', 'sierpnia', 'września', 'października', 'listopada', 'grudnia'];
const WD = ['niedziela', 'poniedziałek', 'wtorek', 'środa', 'czwartek', 'piątek', 'sobota'];
const SOUNDS = { buzz: '../assets/sounds/bzzz_buzz.ogg', chime: '../assets/sounds/bzzz_chime.ogg', alert: '../assets/sounds/bzzz_alert.ogg' };
const SOUND_OPTS = [{ value: 'buzz', label: 'Bzzz' }, { value: 'chime', label: 'Dzwonek' }, { value: 'alert', label: 'Alarm' }, { value: 'system', label: 'Systemowy' }, { value: 'silent', label: 'Cichy' }];

const C = {
  red: '#ff3b30', orange: '#ff9500', yellow: '#ffcc00', green: '#34c759', mint: '#00c7be', teal: '#30b0c7', cyan: '#32ade6',
  blue: '#007aff', indigo: '#5856d6', purple: '#af52de', pink: '#ff2d55', brown: '#a2845e', gray: '#8e8e93', honey: '#f6a623', honeyDeep: '#e07b0a'
};

const state = {
  info: null, K: null, settings: null, keys: {}, claudePath: null, online: false, builtInServer: false, aiReady: false,
  view: 'home',
  weather: null, weatherErr: null, weatherLoading: false,
  reports: [], myReports: [], confirmed: [], reportsErr: null, reportsLoading: false,
  mapFilter: new Set(), selected: null, pick: null, centerOn: null,
  draft: { disease: 'VARROA', severity: 2, note: '', source: 'apiary', point: null },
  diag: { photos: [], symptoms: new Set(), running: false, result: null, help: null },
  disease: null, adviceQuery: '', medQuery: '', medKind: '', factTag: null,
  settingsTab: 'apiary', placeResults: null,
  claude: { status: null, login: null, installing: false, log: '', advanced: false },
  factIndex: 0,
  lastGuardian: null
};

// ───────────────────────── narzędzia ─────────────────────────
const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const pct = (v) => Math.round((v || 0) * 100) + '%';
const plural = (n, a, b, c) => { if (n === 1) return a; const d = n % 10, t = n % 100; return d >= 2 && d <= 4 && !(t >= 12 && t <= 14) ? b : c; };
function errToast(e) { toast(e.message || String(e), 'error', 7000); }
const disease = (id) => state.K.diseases.find((d) => d.id === id) || state.K.diseases[state.K.diseases.length - 1];
const fmtTemp = (v) => Math.round(v) + '°';
function longToday() { const d = new Date(); const s = `${WD[d.getDay()]}, ${d.getDate()} ${MONTHS_GEN[d.getMonth()]}`; return s[0].toUpperCase() + s.slice(1); }
function dayName(date) {
  const today = isoDay(new Date());
  const tomorrow = isoDay(new Date(Date.now() + 86400000));
  if (date === today) return 'Dziś';
  if (date === tomorrow) return 'Jutro';
  const d = new Date(date + 'T12:00:00');
  const s = WD[d.getDay()];
  return s[0].toUpperCase() + s.slice(1);
}
const shortDate = (date) => { const d = new Date(date + 'T12:00:00'); return `${d.getDate()} ${MONTHS_GEN[d.getMonth()].slice(0, 3)}`; };
function timeAgo(iso) {
  const min = Math.round((Date.now() - Date.parse(iso)) / 60000);
  if (min < 2) return 'przed chwilą';
  if (min < 60) return `${min} min temu`;
  const hr = Math.round(min / 60);
  if (hr < 24) return `${hr} godz. temu`;
  const d = Math.round(hr / 24);
  if (d === 1) return 'wczoraj';
  if (d < 30) return `${d} dni temu`;
  return new Date(iso).toLocaleDateString('pl-PL');
}
function distanceKm(lat1, lon1, lat2, lon2) {
  const r = (x) => (x * Math.PI) / 180;
  const a = Math.sin(r(lat2 - lat1) / 2) ** 2 + Math.cos(r(lat1)) * Math.cos(r(lat2)) * Math.sin(r(lon2 - lon1) / 2) ** 2;
  return 2 * 6371.0088 * Math.asin(Math.sqrt(Math.min(1, a)));
}
const formatKm = (km) => (km < 1 ? '< 1 km' : km < 10 ? km.toFixed(1).replace('.', ',') + ' km' : Math.round(km) + ' km');
function snapToGrid(lat, lon, cellKm) {
  const latStep = cellKm / 111.32;
  const cLat = (Math.floor(lat / latStep) + 0.5) * latStep;
  const lonStep = cellKm / (111.32 * Math.max(0.05, Math.cos((cLat * Math.PI) / 180)));
  const cLon = (Math.floor(lon / lonStep) + 0.5) * lonStep;
  return [Math.round(cLat * 1000) / 1000, Math.round(cLon * 1000) / 1000];
}
const hasApiary = () => state.settings.apiary.lat != null && state.settings.apiary.lon != null;

function tile(name, color, size = 28, radius) {
  return h('span', { class: 'tile', style: { width: size + 'px', height: size + 'px', background: color, borderRadius: (radius || Math.round(size * 0.27)) + 'px' }, html: icon(name, Math.round(size * 0.62)) });
}
const pill = (text, color, ic) => h('span', { class: 'pill', style: { background: color + '26', color } }, ic ? iconEl(ic, 11) : null, text);
const bullets = (items, color) => h('div', null, items.map((t) => h('div', { class: 'bul', style: '--bul:' + (color || C.honey) }, h('span', null, t))));
function banner(ic, color, title, text, onClick) {
  return h('div', { class: 'banner', style: { background: color + '1a', borderColor: color + '55', cursor: onClick ? 'pointer' : 'default' }, onclick: onClick || null },
    h('span', { style: { color }, html: icon(ic, 18) }),
    h('div', { style: { flex: 1 } }, h('div', { class: 'bt' }, title), h('div', { class: 'bs' }, text)));
}
function chipBtn(label, on, color, onClick) {
  return h('button', { class: 'chipbtn' + (on ? ' on' : ''), style: on ? { background: color } : null, onclick: onClick }, label);
}
function pageHead(title, sub, ...right) {
  return h('div', { class: 'page-head' }, h('div', { class: 'grow' }, h('h1', null, title), sub ? h('div', { class: 'sub' }, sub) : null), ...right);
}
function sectionLabel(t) { return h('div', { class: 'section-label' }, t); }
function playSound(s) { if (SOUNDS[s]) new Audio(SOUNDS[s]).play().catch(() => {}); }

function diseaseIcon(id) {
  const d = disease(id);
  if (id === 'WAX_MOTH') return 'bMoth';
  if (id === 'AETHINA') return 'bBeetle';
  if (id === 'VESPA_VELUTINA') return 'bHornet';
  return { PARASITE: 'bMite', BACTERIAL: 'bBacteria', FUNGAL: 'bSpore', VIRAL: 'bVirus', PEST: 'bBeetle', PREDATOR: 'bHornet', TOXIC: 'bSpray', OTHER: 'bWarning' }[d.category] || 'bWarning';
}
const wxIcon = (kind) => ({ sun: 'bSun', partly: 'bCloudSun', cloud: 'bCloud', fog: 'bFog', rain: 'bRain', snow: 'bSnow', storm: 'bStorm' }[kind] || 'bCloud');
function skyColors(kind, isDay) {
  if (!isDay) return ['#2b3a67', '#151b33'];
  return ({ sun: ['#4fa8ff', '#1c6fe0'], partly: ['#6aa9e9', '#3c77c2'], cloud: ['#8c9bae', '#5c6b80'], fog: ['#8c9bae', '#5c6b80'], rain: ['#5f7489', '#34465a'], snow: ['#9fb4cc', '#6b84a3'], storm: ['#4b4f6b', '#262839'] })[kind] || ['#8c9bae', '#5c6b80'];
}
const threatIcon = (t) => ({ SPRING_FROST: 'bSnowflake', HARD_FROST: 'bSnowflake', HEAT: 'bThermometer', WIND: 'bWind', STORM: 'bStorm', HAIL: 'bStorm', HEAVY_RAIN: 'bRain', SNOW: 'bSnow', NO_FLIGHT_SPELL: 'bBee', WINTER_THAW: 'bSun', TREATMENT_WINDOW: 'bFlask' })[t] || 'bWarning';
const levelColor = (l) => ({ INFO: C.blue, WARNING: C.orange, DANGER: C.red })[l];
const levelLabel = (l) => ({ INFO: 'Informacja', WARNING: 'Ostrzeżenie', DANGER: 'Zagrożenie' })[l];
function threatColor(type, level) {
  if (['SPRING_FROST', 'HARD_FROST', 'SNOW'].includes(type)) return level === 'DANGER' ? C.indigo : C.cyan;
  return ({ HEAT: level === 'DANGER' ? C.red : C.orange, WIND: C.teal, STORM: C.purple, HAIL: C.purple, HEAVY_RAIN: C.blue, NO_FLIGHT_SPELL: C.brown, WINTER_THAW: C.yellow, TREATMENT_WINDOW: C.green })[type] || C.gray;
}

// ───────────────────────── start ─────────────────────────
async function init() {
  state.info = await api.info();
  document.body.classList.add('platform-' + state.info.platform);
  state.K = await api.knowledge();
  const start = new Date(new Date().getFullYear(), 0, 0);
  state.factIndex = Math.floor((Date.now() - start) / 86400000) % state.K.facts.length;
  await loadSettings();

  document.querySelectorAll('#traffic .tl').forEach((b) => b.addEventListener('click', async () => {
    const maximized = await api.windowControl(b.dataset.act);
    if (b.dataset.act === 'maximize') b.title = maximized ? 'Przywróć' : 'Maksymalizuj';
  }));
  document.querySelector('.titlebar').addEventListener('dblclick', (e) => { if (!e.target.closest('.traffic')) api.windowControl('maximize'); });
  window.addEventListener('blur', () => document.body.classList.add('window-blur'));
  window.addEventListener('focus', () => document.body.classList.remove('window-blur'));

  api.on('sound:play', playSound);
  api.on('nav', (v) => go(v));
  api.on('toast', (t) => toast(t, 'success', 2500));
  api.on('weather:updated', () => loadWeather());
  api.on('reports:updated', () => loadReports());
  api.on('claude:log', (t) => { state.claude.log = (state.claude.log + t).slice(-4000); const el = document.querySelector('.acc-log'); if (el) el.textContent = state.claude.log.split('\n').slice(-6).join('\n'); });
  api.on('claude:login', (ev) => {
    const CL = state.claude;
    if (ev.stage === 'url' || ev.stage === 'code') { CL.login = { ...(CL.login || {}), stage: ev.stage, url: ev.url || (CL.login && CL.login.url) }; if (state.view === 'settings') render(); }
    if (ev.stage === 'done') { CL.login = null; CL.status = ev.status; loadSettings().then(render); toast('Połączono z kontem Claude', 'success'); }
    if (ev.stage === 'error') { CL.login = null; errToast(new Error(ev.error)); render(); }
  });
  render();
  loadWeather();
  loadReports();
  if (state.settings.ai.provider === 'claude-code') refreshClaude();
  if (!state.settings.app.onboarded) setTimeout(onboarding, 400);
}

async function loadSettings() {
  const r = await api.getSettings();
  Object.assign(state, { settings: r.settings, keys: r.keys, claudePath: r.claudePath, online: r.online, builtInServer: r.builtInServer, aiReady: r.aiReady });
}
async function saveSettings(patch, quiet) {
  try {
    const r = await api.setSettings(patch);
    Object.assign(state, { settings: r.settings, keys: r.keys, claudePath: r.claudePath, online: r.online, aiReady: r.aiReady });
    if (!quiet) toast('Zapisano ustawienia', 'success', 1600);
  } catch (e) { errToast(e); }
}
async function loadWeather() {
  if (!hasApiary()) { state.weather = null; return; }
  state.weatherLoading = true;
  if (['home', 'weather'].includes(state.view)) render();
  try { state.weather = await api.weather(); state.weatherErr = state.weather && state.weather.cached ? 'Brak internetu – pokazuję ostatnią prognozę.' : null; } catch (e) { state.weatherErr = e.message; }
  state.weatherLoading = false;
  if (['home', 'weather'].includes(state.view)) render();
}
async function loadReports() {
  state.reportsLoading = true;
  try {
    const r = await api.reports();
    Object.assign(state, { reports: r.reports, online: r.online, myReports: r.myReports, confirmed: r.confirmed, reportsErr: null });
  } catch (e) { state.reportsErr = e.message; }
  state.reportsLoading = false;
  if (['home', 'map'].includes(state.view)) render();
  renderSidebar();
}

function nearby() {
  if (!hasApiary()) return [];
  const { lat, lon } = state.settings.apiary;
  return state.reports.map((r) => ({ r, km: distanceKm(lat, lon, r.lat, r.lon) }))
    .filter((x) => x.km <= state.settings.alerts.radiusKm).sort((a, b) => a.km - b.km);
}

function go(view, opts = {}) {
  if (view !== 'advice') state.disease = null;
  if (view !== 'diagnosis') state.diag.help = null;
  state.view = view;
  if (opts.disease) state.disease = opts.disease;
  render();
  document.getElementById('content').scrollTop = 0;
}

// ───────────────────────── pasek boczny ─────────────────────────
function renderSidebar() {
  const sb = document.getElementById('sidebar');
  const near = nearby().length;
  const threats = state.weather ? state.weather.threats.filter((t) => t.level !== 'INFO').length : 0;
  const nav = (v, ic, label, badge) => h('div', { class: 'nav-item' + (state.view === v ? ' active' : ''), onclick: () => go(v) },
    h('span', { html: icon(ic, 17) }), label, badge ? h('span', { class: 'nav-badge' }, badge) : null);
  const s = state.settings;
  const ok = hasApiary();
  sb.replaceChildren(
    h('div', { class: 'brand' },
      h('div', { class: 'brand-logo bee', html: icon('bBee', 20) }),
      h('div', null, h('div', { class: 'brand-name' }, 'bzzz'), h('div', { class: 'brand-sub' }, s.apiary.name || 'Strażnik pasieki'))),
    h('div', { class: 'nav-section' }, 'Pasieka'),
    nav('home', 'bHive', 'Pulpit'),
    nav('map', 'bMap', 'Mapa ostrzeżeń', near || null),
    nav('diagnosis', 'bStethoscope', 'Diagnoza'),
    nav('weather', 'bCloudSun', 'Pogoda', threats || null),
    h('div', { class: 'nav-section' }, 'Wiedza'),
    nav('advice', 'bBook', 'Choroby i porady'),
    nav('meds', 'bPill', 'Leki i środki'),
    nav('facts', 'bBulb', 'Ciekawostki'),
    nav('links', 'bLink', 'Przydatne linki'),
    h('div', { class: 'nav-section' }, 'Aplikacja'),
    nav('settings', 'gear', 'Ustawienia'),
    h('div', { class: 'sidebar-spacer' }),
    h('div', { class: 'agent-pill', title: 'Sprawdź teraz pogodę i ostrzeżenia', onclick: runGuardian },
      h('span', { class: 'agent-dot ' + (ok ? '' : 'off') }),
      h('div', { style: { minWidth: 0 } },
        h('div', { class: 't1' }, ok ? 'Strażnik aktywny' : 'Ustaw lokalizację pasieki'),
        h('div', { class: 't2' }, ok ? (state.online ? 'Sieć ostrzeżeń: połączono' : 'Tryb lokalny (bez serwera)') : 'Ustawienia → Pasieka')))
  );
}

async function runGuardian() {
  try { const r = await api.runGuardian(); if (r && r.skipped) toast(r.skipped, 'info'); await Promise.all([loadWeather(), loadReports()]); } catch (e) { errToast(e); }
}

// ───────────────────────── render ─────────────────────────
const TITLES = { home: 'Pulpit', map: 'Mapa ostrzeżeń', diagnosis: 'Diagnoza', weather: 'Pogoda', advice: 'Choroby i porady', meds: 'Leki i środki', facts: 'Ciekawostki', links: 'Przydatne linki', settings: 'Ustawienia' };
function render() {
  renderSidebar();
  const c = document.getElementById('content');
  const views = { home: viewHome, map: viewMap, diagnosis: viewDiagnosis, weather: viewWeather, advice: viewAdvice, meds: viewMeds, facts: viewFacts, links: viewLinks, settings: viewSettings };
  const el = views[state.view]();
  el.classList.add('fade-in');
  c.replaceChildren(el);
  c.style.overflowY = state.view === 'map' ? 'hidden' : 'auto';
  document.getElementById('window-title').textContent = TITLES[state.view] + ' — bzzz';
  if (state.view === 'map') mountMap();
}

// ───────────────────────── PULPIT ─────────────────────────
function locationCard() {
  const input = h('input', { class: 'input', style: { flex: 1 }, placeholder: 'Wpisz miejscowość, np. Puławy' });
  const results = h('div');
  const search = async (btn) => busy(btn, async () => {
    try {
      const r = await api.geocode(input.value.trim());
      results.replaceChildren(...(r.length ? r.map((p) => h('div', { class: 'list-row clickable', onclick: () => setApiary(p.lat, p.lon, p.label) },
        tile('bPin', C.orange, 24), h('div', { class: 'grow' }, h('div', { class: 't' }, p.name), h('div', { class: 's' }, p.label)))) : [h('div', { class: 'muted', style: { padding: '8px 0' } }, 'Nic nie znaleziono.')]));
    } catch (e) { errToast(e); }
  }, 'Szukam…');
  const btn = h('button', { class: 'btn primary' }, iconEl('bSearch', 14), 'Szukaj');
  btn.addEventListener('click', () => search(btn));
  input.addEventListener('keydown', (e) => { if (e.key === 'Enter') search(btn); });
  return h('div', { class: 'card card-pad' },
    h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile('bPin', C.orange, 40, 11),
      h('div', null, h('div', { class: 'card-title', style: { margin: 0 } }, 'Ustaw lokalizację pasieki'),
        h('div', { class: 'muted' }, 'Potrzebna do prognozy i ostrzeżeń z okolicy. Zostaje tylko na tym komputerze.'))),
    h('div', { style: { display: 'flex', gap: '8px', marginTop: '14px' } }, input, btn,
      h('button', { class: 'btn', onclick: () => { state.pick = 'apiary'; go('map'); } }, iconEl('bMap', 14), 'Wskaż na mapie')),
    results);
}

async function setApiary(lat, lon, place) {
  await saveSettings({ apiary: { lat, lon, place: place || '' } }, true);
  toast('Zapisano lokalizację pasieki', 'success');
  state.placeResults = null;
  await Promise.all([loadWeather(), loadReports()]);
  render();
}

function weatherHero(w) {
  const f = w.forecast;
  const today = f.daily[0];
  const [a, b] = skyColors(f.current.kind, f.current.isDay);
  return h('div', { class: 'sky', style: { background: `linear-gradient(135deg, ${a}, ${b})` }, onclick: () => go('weather') },
    h('span', { class: 'wx', html: icon(wxIcon(f.current.kind), 64) }),
    h('div', { style: { opacity: 0.85, fontWeight: 600, fontSize: '12px' } }, 'Teraz w pasiece'),
    h('div', { class: 'big' }, fmtTemp(f.current.temperature)),
    h('div', { style: { fontWeight: 650, fontSize: '15px' } }, f.current.description),
    today ? h('div', { style: { opacity: 0.85, marginTop: '2px' } }, `Maks. ${fmtTemp(today.tMax)} · Min. ${fmtTemp(today.tMin)}`) : null,
    h('div', { style: { display: 'flex', gap: '8px', marginTop: '14px', flexWrap: 'wrap' } },
      h('span', { class: 'glass', html: icon('bWind', 13) + ` ${Math.round(f.current.windSpeed)} km/h` }),
      h('span', { class: 'glass', html: icon('bDrop', 13) + ` ${Math.round(f.current.humidity)}%` }),
      today ? h('span', { class: 'glass', html: icon('bBee', 13) + ' ' + today.flight }) : null));
}

function viewHome() {
  const s = state.settings;
  const w = state.weather;
  const near = nearby();
  const month = state.K.calendar[new Date().getMonth()];
  const fact = state.K.facts[state.factIndex % state.K.facts.length];

  const weatherCol = [];
  if (!hasApiary()) weatherCol.push(locationCard());
  else if (w) {
    weatherCol.push(weatherHero(w));
    const serious = w.threats.filter((t) => t.level !== 'INFO');
    const shown = (serious.length ? serious : w.threats).slice(0, 4);
    weatherCol.push(h('div', { class: 'card', style: { cursor: 'default' }, onclick: () => go('weather') },
      h('div', { class: 'card-title', style: { padding: '14px 14px 0' } }, 'Zagrożenia pogodowe'),
      shown.length ? shown.map((t) => h('div', { class: 'list-row' }, tile(threatIcon(t.type), threatColor(t.type, t.level), 30),
        h('div', { class: 'grow' }, h('div', { class: 't' }, `${t.title} · ${dayName(t.date)}`), h('div', { class: 's' }, t.details)), pill(levelLabel(t.level), levelColor(t.level))))
        : h('div', { class: 'list-row' }, tile('bShield', C.green, 30), h('div', { class: 'grow' }, h('div', { class: 't' }, 'Spokojna pogoda'), h('div', { class: 's' }, 'Brak zagrożeń dla rodzin w najbliższych 7 dniach')))));
  } else {
    weatherCol.push(h('div', { class: 'card card-pad', style: { display: 'flex', gap: '10px', alignItems: 'center' } },
      state.weatherLoading ? spinner(18) : iconEl('bCloud', 20), state.weatherLoading ? 'Pobieram prognozę…' : (state.weatherErr || 'Brak danych pogodowych')));
  }

  const notif = near.filter((x) => disease(x.r.disease).notifiable).length;
  const outbreaks = h('div', { class: 'card' },
    h('div', { class: 'card-title', style: { padding: '14px 14px 4px' } }, hasApiary() ? `W promieniu ${s.alerts.radiusKm} km · ostatnie ${s.alerts.historyDays} dni` : 'Ostrzeżenia od pszczelarzy'),
    !state.online ? h('div', { style: { padding: '6px 14px' } }, banner('bServer', C.orange, 'Tryb lokalny', 'Serwer ostrzeżeń nie jest skonfigurowany – zgłoszenia nie trafiają do innych pszczelarzy. Zobacz Ustawienia → Serwer.', () => { state.settingsTab = 'server'; go('settings'); })) : null,
    notif ? h('div', { style: { padding: '6px 14px' } }, banner('bWarning', C.red, 'Choroba zwalczana z urzędu w okolicy', 'Zachowaj czujność, przejrzyj czerw i nie przemieszczaj sprzętu.')) : null,
    state.reportsLoading && !state.reports.length ? h('div', { class: 'list-row' }, spinner(16), 'Wczytuję ostrzeżenia…')
      : !hasApiary() ? h('div', { class: 'list-row clickable', onclick: () => go('map') }, tile('bMap', C.blue, 30), h('div', { class: 'grow' }, h('div', { class: 't' }, `${state.reports.length} ${plural(state.reports.length, 'zgłoszenie', 'zgłoszenia', 'zgłoszeń')} na mapie`), h('div', { class: 's' }, 'Ustaw pasiekę, aby widzieć zagrożenia w swojej okolicy')))
        : !near.length ? h('div', { class: 'list-row' }, tile('bShield', C.green, 30), h('div', { class: 'grow' }, h('div', { class: 't' }, 'Brak zgłoszeń w okolicy'), h('div', { class: 's' }, state.reportsErr || 'Żaden pszczelarz nie zgłosił choroby w Twoim promieniu')))
          : near.slice(0, 5).map(({ r, km }) => h('div', { class: 'list-row clickable', onclick: () => { state.selected = r; state.centerOn = [r.lat, r.lon]; go('map'); } },
            tile(diseaseIcon(r.disease), disease(r.disease).color, 30),
            h('div', { class: 'grow' }, h('div', { class: 't' }, disease(r.disease).shortName), h('div', { class: 's' }, `${formatKm(km)} od pasieki · ${timeAgo(r.createdAt)}${r.confirmations ? ' · potwierdzeń: ' + r.confirmations : ''}`)),
            h('span', { class: 'muted', html: icon('chevronR', 12) }))),
    h('div', { style: { display: 'flex', gap: '8px', padding: '12px 14px' } },
      h('button', { class: 'btn primary', onclick: openReportSheet }, iconEl('plus', 14), 'Zgłoś chorobę'),
      h('button', { class: 'btn', onclick: () => go('map') }, iconEl('bMap', 14), 'Mapa')));

  return h('div', { class: 'page' },
    pageHead(s.apiary.name || 'Moja pasieka', longToday() + (s.apiary.place ? ' · ' + s.apiary.place : ''),
      h('button', { class: 'btn', onclick: runGuardian }, iconEl('refresh', 14), 'Odśwież')),
    h('div', { class: 'cols-2' },
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '16px' } }, ...weatherCol,
        h('div', { class: 'card card-pad', onclick: () => go('diagnosis') },
          h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile('bStethoscope', C.purple, 40, 11),
            h('div', { style: { flex: 1 } }, h('div', { class: 'card-title', style: { margin: 0 } }, 'Coś niepokoi Cię w ulu?'),
              h('div', { class: 'muted' }, 'Dodaj zdjęcie plastra i zaznacz objawy – podpowiemy, co to może być i jak pomóc pszczołom.')),
            h('span', { class: 'muted', html: icon('chevronR', 14) })))),
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '16px' } }, outbreaks,
        h('div', { class: 'card card-pad' },
          h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center', marginBottom: '8px' } }, tile('bCalendar', C.red, 34, 10),
            h('div', null, h('div', { class: 'muted small' }, 'Prace w pasiece · ' + month.name.toLowerCase()), h('div', { class: 'card-title', style: { margin: 0 } }, month.focus))),
          bullets(month.tasks)),
        h('div', { class: 'card card-pad' },
          h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center', marginBottom: '8px' } }, tile('bBulb', C.yellow, 34, 10),
            h('div', { style: { flex: 1 } }, h('div', { class: 'muted small' }, 'Ciekawostka dnia · ' + fact.tag), h('div', { class: 'card-title', style: { margin: 0 } }, fact.title))),
          h('p', { style: { lineHeight: 1.5 } }, fact.text),
          h('div', { style: { display: 'flex', gap: '8px', marginTop: '12px' } },
            h('button', { class: 'btn', onclick: () => { state.factIndex++; render(); } }, iconEl('refresh', 13), 'Następna'),
            h('button', { class: 'btn plain', onclick: () => go('facts') }, 'Wszystkie ciekawostki'))))));
}

// ───────────────────────── MAPA ─────────────────────────
let leaflet = null, mapEl = null, layers = null, tileLayer = null;

function viewMap() {
  const s = state.settings;
  const present = [...new Set(state.reports.map((r) => r.disease))];
  const visible = state.reports.filter((r) => !state.mapFilter.size || state.mapFilter.has(r.disease));
  const head = h('div', { class: 'page', style: { paddingBottom: '10px' } },
    pageHead('Mapa ostrzeżeń', `${visible.length} ${plural(visible.length, 'zgłoszenie', 'zgłoszenia', 'zgłoszeń')} · ostatnie ${s.alerts.historyDays} dni${state.online ? '' : ' · tryb lokalny'}`,
      h('button', { class: 'btn', onclick: loadReports }, iconEl('refresh', 14), 'Odśwież'),
      hasApiary() ? h('button', { class: 'btn', onclick: () => { state.centerOn = [s.apiary.lat, s.apiary.lon]; mountMap(); } }, iconEl('bCrosshair', 14), 'Moja pasieka') : null,
      h('button', { class: 'btn primary', onclick: openReportSheet }, iconEl('plus', 14), 'Zgłoś chorobę')),
    present.length ? h('div', { class: 'chips' },
      chipBtn('Wszystkie', !state.mapFilter.size, C.honeyDeep, () => { state.mapFilter.clear(); render(); }),
      present.map((id) => chipBtn(disease(id).shortName, state.mapFilter.has(id), disease(id).color, () => { if (state.mapFilter.has(id)) state.mapFilter.delete(id); else state.mapFilter.add(id); render(); }))) : null);

  const wrap = h('div', { class: 'map-wrap', id: 'map-wrap' });
  if (state.pick) {
    wrap.append(h('div', { class: 'map-pick' }, tile('bPin', C.orange, 32),
      h('div', null, h('div', { style: { fontWeight: 650 } }, state.pick === 'apiary' ? 'Kliknij swoją pasiekę na mapie' : 'Kliknij okolicę wystąpienia choroby'),
        h('div', { class: 'muted small' }, state.pick === 'apiary' ? 'Położenie zostaje tylko na tym komputerze.' : `Wyślemy tylko przybliżony obszar (kratka ${s.privacy.precisionKm} km).`)),
      h('button', { class: 'btn', onclick: () => { const p = state.pick; state.pick = null; render(); if (p === 'report') openReportSheet(true); } }, 'Anuluj')));
  } else if (state.selected) {
    wrap.append(h('div', { class: 'map-side' }, reportCard(state.selected)));
  }
  return h('div', null, head, wrap);
}

function mountMap() {
  const wrap = document.getElementById('map-wrap');
  if (!wrap) return;
  const s = state.settings;
  if (!mapEl) {
    mapEl = h('div', { id: 'map' });
    leaflet = L.map(mapEl, { zoomControl: true, attributionControl: true }).setView(hasApiary() ? [s.apiary.lat, s.apiary.lon] : [52.07, 19.48], hasApiary() ? 10 : 6);
    tileLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 18, attribution: '© współtwórcy <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>' }).addTo(leaflet);
    layers = L.layerGroup().addTo(leaflet);
    leaflet.on('click', (e) => onMapClick(e.latlng.lat, e.latlng.lng));
  }
  wrap.prepend(mapEl);
  mapEl.classList.toggle('dark-tiles', window.matchMedia('(prefers-color-scheme: dark)').matches);
  mapEl.style.cursor = state.pick ? 'crosshair' : '';
  setTimeout(() => leaflet.invalidateSize(), 0);
  if (state.centerOn) { leaflet.flyTo(state.centerOn, 11, { duration: 0.7 }); state.centerOn = null; }
  drawLayers();
}

function drawLayers() {
  if (!layers) return;
  const s = state.settings;
  layers.clearLayers();
  if (hasApiary()) {
    L.circle([s.apiary.lat, s.apiary.lon], { radius: s.alerts.radiusKm * 1000, color: C.honeyDeep, weight: 2, dashArray: '8 6', fillColor: C.honey, fillOpacity: 0.05, interactive: false }).addTo(layers);
  }
  const visible = state.reports.filter((r) => !state.mapFilter.size || state.mapFilter.has(r.disease)).sort((a, b) => a.createdAt.localeCompare(b.createdAt));
  for (const r of visible) {
    const col = disease(r.disease).color;
    const sel = state.selected && state.selected.id === r.id;
    L.circle([r.lat, r.lon], { radius: r.precisionKm * 750, color: col, weight: sel ? 4 : 1.6, fillColor: col, fillOpacity: sel ? 0.45 : 0.28, bubblingMouseEvents: false })
      .on('click', () => { if (state.pick) { onMapClick(r.lat, r.lon); return; } state.selected = r; render(); })
      .bindTooltip(disease(r.disease).shortName, { direction: 'top' })
      .addTo(layers);
  }
  const d = state.draft;
  const raw = d.source === 'apiary' ? (hasApiary() ? [s.apiary.lat, s.apiary.lon] : null) : d.point;
  if (state.pick === 'report' && raw) {
    const [a, b] = snapToGrid(raw[0], raw[1], s.privacy.precisionKm);
    L.circle([a, b], { radius: s.privacy.precisionKm * 750, color: C.blue, weight: 2.5, dashArray: '10 7', fillColor: C.blue, fillOpacity: 0.15, interactive: false }).addTo(layers);
  }
  if (hasApiary()) {
    const svg = `<svg class="hive-marker" viewBox="0 0 40 48"><path d="M20,47 C20,47 5,31 5,20 A15,15 0 0,1 35,20 C35,31 20,47 20,47 Z" fill="rgba(0,0,0,.2)"/><path d="M20,45 C20,45 5,30 5,19 A15,15 0 0,1 35,19 C35,30 20,45 20,45 Z" fill="#f6a623" stroke="#fff" stroke-width="2"/><path d="M12,17 L20,11 L28,17 M14,17 V26 H26 V17 M14,21.5 H26 M18,26 V23.5 H22 V26" fill="none" stroke="#fff" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/></svg>`;
    L.marker([s.apiary.lat, s.apiary.lon], { icon: L.divIcon({ html: svg, className: '', iconSize: [34, 42], iconAnchor: [17, 42] }), title: s.apiary.name, interactive: false }).addTo(layers);
  }
}

async function onMapClick(lat, lon) {
  if (state.pick === 'apiary') { state.pick = null; await setApiary(lat, lon, ''); go('map'); return; }
  if (state.pick === 'report') {
    state.pick = null;
    state.draft.source = 'map';
    state.draft.point = [lat, lon];
    render();
    openReportSheet(true);
    return;
  }
  if (state.selected) { state.selected = null; render(); }
}

function reportCard(r) {
  const d = disease(r.disease);
  const mine = state.myReports.includes(r.id);
  const confirmed = state.confirmed.includes(r.id);
  const s = state.settings;
  const km = hasApiary() ? distanceKm(s.apiary.lat, s.apiary.lon, r.lat, r.lon) : null;
  const sevColor = r.severity >= 3 ? C.red : r.severity === 2 ? C.orange : C.yellow;
  const sevLabel = ['Pojedyncze przypadki', 'Kilka rodzin', 'Cała pasieka / masowo'][r.severity - 1] || '';
  return h('div', { class: 'card card-pad' },
    h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile(diseaseIcon(r.disease), d.color, 42, 12),
      h('div', { style: { flex: 1 } }, h('div', { style: { fontWeight: 700, fontSize: '16px' } }, d.shortName), h('div', { class: 'muted small' }, d.latin)),
      h('button', { class: 'icon-btn', onclick: () => { state.selected = null; render(); }, html: icon('x', 14) })),
    h('div', { class: 'chips', style: { marginTop: '12px' } },
      pill(sevLabel, sevColor), pill(timeAgo(r.createdAt), C.blue),
      km != null ? pill(formatKm(km) + ' od Ciebie', C.indigo) : null,
      r.confirmations ? pill('Potwierdzeń: ' + r.confirmations, C.green, 'check') : null,
      mine ? pill('Twoje', C.honeyDeep) : null),
    d.notifiable ? h('div', { style: { marginTop: '12px' } }, banner('bWarning', C.red, 'Obowiązek zgłoszenia', 'Ta choroba lub szkodnik podlega zgłoszeniu do odpowiednich służb.')) : null,
    r.note ? h('p', { style: { marginTop: '12px', lineHeight: 1.45 } }, '„' + r.note + '”') : null,
    h('p', { class: 'muted small', style: { marginTop: '10px' } }, `Obszar przybliżony (±${r.precisionKm} km) – dokładne położenie pasieki nie jest publikowane.`),
    h('div', { style: { display: 'flex', gap: '8px', marginTop: '14px', flexWrap: 'wrap' } },
      h('button', { class: 'btn primary', onclick: () => go('advice', { disease: r.disease }) }, iconEl('bShield', 14), 'Jak chronić ule'),
      mine ? h('button', { class: 'btn danger', onclick: async () => { try { await api.deleteReport(r); toast('Zgłoszenie wycofane', 'success'); state.selected = null; await loadReports(); } catch (e) { errToast(e); } } }, iconEl('trash', 14), 'Wycofaj')
        : state.online && !r.isLocal && !confirmed ? h('button', { class: 'btn', onclick: async (e) => busy(e.currentTarget, async () => { try { const n = await api.confirmReport(r.id); toast('Dziękujemy za potwierdzenie', 'success'); r.confirmations = n; state.confirmed.push(r.id); render(); } catch (er) { errToast(er); } }) }, iconEl('bThumbUp', 14), 'Też mam') : null));
}

// ───────────────────────── ZGŁOSZENIE ─────────────────────────
function openReportSheet(keepDraft) {
  const s = state.settings;
  if (keepDraft !== true) {
    state.draft = { ...state.draft, note: state.draft.note, source: hasApiary() ? 'apiary' : 'map', point: null };
  }
  const d = state.draft;
  const body = h('div');
  const draw = () => {
    const info = disease(d.disease);
    const raw = d.source === 'apiary' ? (hasApiary() ? [s.apiary.lat, s.apiary.lon] : null) : d.point;
    const snapped = raw ? snapToGrid(raw[0], raw[1], s.privacy.precisionKm) : null;
    body.replaceChildren(...[
      h('div', { class: 'section-label', style: { marginTop: 0 } }, 'Co stwierdzono?'),
      h('div', { class: 'disease-pick' }, state.K.diseases.map((x) => h('div', {
        class: 'disease-opt' + (x.id === d.disease ? ' on' : ''),
        style: x.id === d.disease ? { borderColor: x.color, background: x.color + '1f' } : null,
        onclick: () => { d.disease = x.id; draw(); }
      }, tile(diseaseIcon(x.id), x.color, 22, 6), x.shortName))),
      info.officialReport ? h('div', { style: { marginTop: '10px' } }, banner('bWarning', C.red, 'Pamiętaj o zgłoszeniu urzędowym', info.officialReport)) : null,
      h('div', { class: 'section-label' }, 'Skala'),
      segmented([{ value: 1, label: 'Pojedyncze' }, { value: 2, label: 'Kilka rodzin' }, { value: 3, label: 'Masowo' }], d.severity, (v) => { d.severity = v; }),
      h('div', { class: 'section-label' }, 'Przybliżona lokalizacja'),
      h('div', { style: { display: 'flex', gap: '8px', alignItems: 'center' } },
        segmented([{ value: 'apiary', label: 'Moja pasieka' }, { value: 'map', label: 'Wskaż na mapie' }], d.source, (v) => {
          if (v === 'apiary') { if (!hasApiary()) { toast('Najpierw ustaw pasiekę w Ustawieniach', 'error'); draw(); return; } d.source = 'apiary'; draw(); }
          else { sh.close(); state.pick = 'report'; go('map'); }
        })),
      h('div', { class: 'card', style: { display: 'flex', gap: '12px', padding: '12px', marginTop: '10px', alignItems: 'center', boxShadow: 'none' } }, tile('bEyeSlash', C.indigo, 30),
        h('div', null,
          h('div', { style: { fontWeight: 650 } }, snapped ? `Obszar ok. ${s.privacy.precisionKm} × ${s.privacy.precisionKm} km` : 'Nie wskazano miejsca'),
          snapped ? h('div', { class: 'muted small' }, `Środek: ${snapped[0].toFixed(3)}°, ${snapped[1].toFixed(3)}°`) : null,
          h('div', { class: 'muted small' }, 'Wysyłamy tylko środek kratki – nigdy dokładnego położenia pasieki.'))),
      h('div', { class: 'section-label' }, 'Notatka (opcjonalnie)'),
      h('textarea', { class: 'input', style: { width: '100%' }, maxlength: 280, placeholder: 'Np. objawy, liczba porażonych rodzin, czy powiadomiono lekarza weterynarii…', oninput: (e) => { d.note = e.target.value; } }, d.note),
      h('div', { class: 'muted small', style: { marginTop: '4px' } }, 'Nie podawaj danych osobowych ani adresu.'),
      !state.online ? h('div', { style: { marginTop: '12px' } }, banner('bServer', C.orange, 'Tryb lokalny', 'Brak serwera ostrzeżeń – zgłoszenie zostanie zapisane tylko na tym komputerze.')) : null].filter(Boolean));
  };
  draw();
  const sh = sheet({
    title: 'Nowe ostrzeżenie', subtitle: 'Pomóż sąsiednim pasiekom zareagować na czas', body, wide: true,
    actions: [
      { label: 'Anuluj' },
      {
        label: state.online ? 'Opublikuj ostrzeżenie' : 'Zapisz', kind: 'primary', onClick: async () => {
          const raw = d.source === 'apiary' ? (hasApiary() ? [s.apiary.lat, s.apiary.lon] : null) : d.point;
          if (!raw) { toast('Wskaż przybliżoną lokalizację', 'error'); return false; }
          try {
            const r = await api.submitReport({ disease: d.disease, severity: d.severity, note: d.note, lat: raw[0], lon: raw[1] });
            toast(r.local ? 'Zapisano lokalnie (brak serwera ostrzeżeń).' : 'Dziękujemy! Ostrzeżenie zostało opublikowane.', 'success');
            state.draft = { disease: 'VARROA', severity: 2, note: '', source: 'apiary', point: null };
            state.centerOn = [r.lat, r.lon];
            await loadReports();
            go('map');
          } catch (e) { errToast(e); return false; }
          return true;
        }
      }
    ]
  });
}

// ───────────────────────── DIAGNOZA ─────────────────────────
const photoInput = h('input', { type: 'file', accept: 'image/*', multiple: true, style: { display: 'none' } });
document.body.appendChild(photoInput);
photoInput.addEventListener('change', () => { addPhotos([...photoInput.files]); photoInput.value = ''; });

async function preparePhoto(file) {
  if (!file.type.startsWith('image/')) throw new Error(`${file.name}: to nie jest zdjęcie.`);
  const url = URL.createObjectURL(file);
  try {
    const img = await new Promise((res, rej) => { const i = new Image(); i.onload = () => res(i); i.onerror = () => rej(new Error(`${file.name}: nie mogę otworzyć tego formatu (HEIC zapisz jako JPG).`)); i.src = url; });
    const max = 1600;
    const scale = Math.min(1, max / Math.max(img.naturalWidth, img.naturalHeight));
    const canvas = document.createElement('canvas');
    canvas.width = Math.round(img.naturalWidth * scale);
    canvas.height = Math.round(img.naturalHeight * scale);
    const ctx = canvas.getContext('2d');
    ctx.drawImage(img, 0, 0, canvas.width, canvas.height); // ponowne kodowanie usuwa EXIF (w tym GPS)
    const dataUrl = canvas.toDataURL('image/jpeg', 0.88);
    return { name: file.name, dataUrl, data: dataUrl.split(',')[1], mediaType: 'image/jpeg', quality: measure(canvas) };
  } finally { URL.revokeObjectURL(url); }
}

/** Prosta ocena ostrości (wariancja laplasjanu) i jasności – podpowiedź, nie wyrocznia. */
function measure(src) {
  const w = 160, hgt = Math.max(1, Math.round(src.height * (w / src.width)));
  const c = document.createElement('canvas'); c.width = w; c.height = hgt;
  const ctx = c.getContext('2d'); ctx.drawImage(src, 0, 0, w, hgt);
  const px = ctx.getImageData(0, 0, w, hgt).data;
  const lum = new Float32Array(w * hgt);
  let sum = 0;
  for (let i = 0; i < w * hgt; i++) { lum[i] = (0.299 * px[i * 4] + 0.587 * px[i * 4 + 1] + 0.114 * px[i * 4 + 2]) / 255; sum += lum[i]; }
  let g = 0, n = 0;
  for (let y = 1; y < hgt - 1; y++) for (let x = 1; x < w - 1; x++) { const i = y * w + x; const l = 4 * lum[i] - lum[i - 1] - lum[i + 1] - lum[i - w] - lum[i + w]; g += l * l; n++; }
  const bright = sum / (w * hgt), sharp = n ? g / n : 0;
  if (bright < 0.12) return 'Za ciemne';
  if (bright > 0.92) return 'Prześwietlone';
  if (sharp < 0.0015) return 'Możliwie nieostre';
  return 'OK';
}

async function addPhotos(files) {
  for (const f of files) {
    if (state.diag.photos.length >= 3) { toast('Maksymalnie 3 zdjęcia', 'info'); break; }
    try { state.diag.photos.push(await preparePhoto(f)); } catch (e) { errToast(e); }
  }
  state.diag.result = null;
  render();
}

function viewDiagnosis() {
  const D = state.diag;
  if (D.help) return viewDiseaseHelp(D.help, () => { D.help = null; render(); });
  const providerName = { 'claude-code': 'Claude (Twoje konto)', api: 'Claude (klucz API)', gemini: 'Gemini', openai: 'OpenAI' }[state.settings.ai.provider];

  const drop = h('div', { class: 'dropzone', onclick: () => photoInput.click() },
    h('div', { style: { color: 'var(--accent)' }, html: icon('bCamera', 34) }),
    h('div', { style: { fontWeight: 650, marginTop: '8px' } }, 'Przeciągnij tu zdjęcia lub kliknij, aby wybrać (do 3)'),
    h('div', { class: 'muted small', style: { marginTop: '4px' } }, 'Plaster z czerwiem, pszczoły z bliska, wylotek lub szkodnik'));
  drop.addEventListener('dragover', (e) => { e.preventDefault(); drop.classList.add('over'); });
  drop.addEventListener('dragleave', () => drop.classList.remove('over'));
  drop.addEventListener('drop', (e) => { e.preventDefault(); drop.classList.remove('over'); addPhotos([...e.dataTransfer.files]); });

  const tips = h('details', { style: { marginTop: '12px' } },
    h('summary', { class: 'muted', style: { cursor: 'default', fontWeight: 600 }, html: icon('bBulb', 14) + ' Jak zrobić dobre zdjęcie?' }),
    bullets(['Strząśnij pszczoły z plastra – choroby czerwiu widać w komórkach i na wieczkach.',
      'Fotografuj w świetle dziennym, bez lampy błyskowej, plaster lekko pod kątem do słońca.',
      'Jedno zdjęcie całego plastra + jedno z bliska (10–15 cm) na podejrzane komórki.',
      'Przy roztoczach i szkodnikach – zdjęcie makro z ostrością na owadzie.',
      'Dobrze, gdy na zdjęciu widać też zdrowy fragment czerwiu dla porównania.'], C.orange));

  const symptomCards = state.K.symptomGroups.map((g) => {
    const count = g.items.filter((s) => D.symptoms.has(s.id)).length;
    return h('div', { class: 'card' },
      h('div', { style: { padding: '12px 14px', display: 'flex', alignItems: 'center', gap: '8px' } },
        h('div', { style: { flex: 1 } }, h('div', { style: { fontWeight: 650 } }, g.title), h('div', { class: 'muted small' }, g.hint)),
        count ? pill(String(count), C.honeyDeep) : null),
      g.items.map((s) => h('div', { class: 'check-row' + (D.symptoms.has(s.id) ? ' on' : ''), onclick: () => { if (D.symptoms.has(s.id)) D.symptoms.delete(s.id); else D.symptoms.add(s.id); D.result = null; render(); } },
        h('span', { class: 'check-box', html: D.symptoms.has(s.id) ? icon('check', 12) : '' }), h('span', null, s.label))));
  });

  const canAi = D.photos.length && state.aiReady;
  const runBtn = h('button', { class: 'btn primary lg', disabled: D.running || (!D.photos.length && !D.symptoms.size) || null, onclick: runDiagnosis },
    D.running ? spinner(14) : iconEl('bStethoscope', 15), D.running ? 'Analizuję…' : canAi ? 'Analizuj zdjęcia i objawy' : 'Oceń objawy');

  return h('div', { class: 'page' },
    pageHead('Diagnoza', 'Zdjęcie + objawy = trafniejsza ocena',
      h('button', { class: 'btn', onclick: () => { state.diag = { photos: [], symptoms: new Set(), running: false, result: null, help: null }; render(); } }, iconEl('refresh', 14), 'Od nowa')),
    sectionLabel('1 · Zdjęcia'),
    h('div', { class: 'card card-pad' },
      D.photos.length < 3 ? drop : null,
      D.photos.length ? h('div', { class: 'thumbs' }, D.photos.map((p, i) => h('div', { class: 'photo-thumb' },
        h('img', { src: p.dataUrl }),
        h('button', { class: 'rm', title: 'Usuń', onclick: () => { D.photos.splice(i, 1); D.result = null; render(); }, html: icon('x', 12) }),
        h('span', { class: 'q', style: { background: p.quality === 'OK' ? C.green : C.orange } }, p.quality)))) : null,
      tips),
    !state.aiReady ? h('div', { style: { marginTop: '12px' } }, banner('bSparkles', C.purple, 'Analiza zdjęć nie jest skonfigurowana',
      'Połącz konto Claude albo dodaj klucz API (Claude, Gemini, OpenAI) w Ustawieniach → Analiza zdjęć. Bez tego działa ankieta objawów.', () => { state.settingsTab = 'ai'; go('settings'); }))
      : h('div', { class: 'muted small', style: { margin: '10px 4px 0' } }, 'Zdjęcia przeanalizuje: ' + providerName),
    sectionLabel('2 · Co widzisz? (zaznacz wszystko, co pasuje)'),
    h('div', { class: 'cols' }, symptomCards),
    h('div', { style: { marginTop: '18px', display: 'flex', alignItems: 'center', gap: '12px' } }, runBtn,
      D.running ? h('span', { class: 'muted' }, 'Model analizuje zdjęcia – to może potrwać do minuty.') : null),
    D.result ? diagnosisResults(D.result) : null,
    h('p', { class: 'muted small', style: { marginTop: '20px' } }, 'Ocena ma charakter pomocniczy i nie zastępuje badania laboratoryjnego ani lekarza weterynarii. Zdjęcia są wysyłane wyłącznie do wybranego dostawcy AI, bez metadanych i lokalizacji.'));
}

async function runDiagnosis() {
  const D = state.diag;
  D.running = true; render();
  try {
    D.result = await api.diagnose({ images: D.photos.map((p) => ({ data: p.data, mediaType: p.mediaType })), symptoms: [...D.symptoms] });
  } catch (e) { errToast(e); }
  D.running = false; render();
}

function diagnosisResults(R) {
  const ai = R.ai;
  const confColor = { green: C.green, orange: C.orange, gray: C.gray }[R.confidence.color];
  const head = h('div', { class: 'card card-pad' },
    h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile('bStethoscope', confColor, 38, 10),
      h('div', null, h('div', { style: { fontWeight: 700, fontSize: '15px' } }, 'Pewność oceny: ' + R.confidence.label),
        h('div', { class: 'muted small' }, ai && R.sym.length ? `Zdjęcie (${ai.model}) + ankieta objawów` : ai ? `Zdjęcie (${ai.model})` : 'Tylko ankieta objawów'))),
    R.agree ? h('div', { style: { marginTop: '10px' } }, pill('Zdjęcie i objawy wskazują to samo', C.green, 'check')) : null,
    R.disagree ? h('div', { style: { marginTop: '10px' } }, pill('Zdjęcie i objawy wskazują różne przyczyny', C.orange, 'warn')) : null,
    ai && ai.summary ? h('p', { style: { marginTop: '10px', lineHeight: 1.5 } }, ai.summary) : null,
    ai && (ai.imageQuality === 'poor' || ai.imageNotes) ? h('p', { class: 'muted small', style: { marginTop: '6px' } }, `Jakość zdjęć: ${{ good: 'dobra', fair: 'średnia', poor: 'słaba' }[ai.imageQuality]}${ai.imageNotes ? ' – ' + ai.imageNotes : ''}`) : null);

  const cands = R.combined.length ? R.combined.map((c, i) => {
    const d = disease(c.type);
    return h('details', { class: 'card card-pad', open: i === 0 || null },
      h('summary', null,
        h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile(diseaseIcon(c.type), d.color, 38, 10),
          h('div', { style: { flex: 1 } }, h('div', { style: { fontWeight: 650 } }, d.shortName),
            h('div', { class: 'muted small' }, [c.aiProb != null ? 'zdjęcie ' + pct(c.aiProb) : null, c.symShare != null ? 'objawy ' + pct(c.symShare) : null].filter(Boolean).join(' · '))),
          h('div', { style: { fontSize: '20px', fontWeight: 700, color: d.color } }, pct(c.score))),
        h('div', { class: 'scorebar' }, h('span', { style: { width: Math.max(2, c.score * 100) + '%', background: d.color } })),
        d.notifiable ? h('div', { style: { marginTop: '8px' } }, pill('Obowiązek zgłoszenia', C.red, 'warn')) : null),
      (c.evidence.length || c.matched.length) ? h('div', { style: { marginTop: '10px' } }, h('div', { class: 'section-label', style: { margin: '4px 0' } }, 'Za tym przemawia'),
        bullets([...c.evidence.slice(0, 4), ...c.matched.slice(0, 4).map((m) => 'Z ankiety: ' + m)], C.green)) : null,
      c.against.length ? h('div', null, h('div', { class: 'section-label', style: { margin: '8px 0 4px' } }, 'Przeciw'), bullets(c.against.slice(0, 3), C.orange)) : null,
      h('button', { class: 'btn primary', style: { marginTop: '12px' }, onclick: () => { state.diag.help = c.type; render(); document.getElementById('content').scrollTop = 0; } }, iconEl('bShield', 14), 'Co robić, leki i środki'));
  }) : [h('div', { class: 'card card-pad', style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile('bShield', C.green, 32),
    ai && ai.healthyProbability >= 0.5 ? `Nie widać objawów choroby (${pct(ai.healthyProbability)})` : 'Brak wyraźnego wskazania. Dodaj zdjęcia z bliska lub zaznacz więcej objawów.')];

  return h('div', null,
    sectionLabel('3 · Wynik'),
    R.aiError ? h('div', { style: { marginBottom: '10px' } }, banner('bWarning', C.orange, 'Bez analizy zdjęcia', R.aiError)) : null,
    h('div', { class: 'cols-2' },
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '12px' } }, head,
        ai && ai.subject === 'not_bees' ? banner('bInfo', C.gray, 'Nie rozpoznano pszczół ani plastra', 'Zrób zdjęcie plastra z czerwiem lub pszczół z bliska, w dobrym świetle.') : null,
        R.urgent ? banner('bWarning', C.red, 'Pilne: możliwa choroba do zgłoszenia', 'Nie przemieszczaj rodzin ani sprzętu. Skontaktuj się z Powiatowym Lekarzem Weterynarii – tylko badanie laboratoryjne potwierdza rozpoznanie.') : null,
        ...cands,
        ai && R.combined.length && ai.healthyProbability >= 0.1 ? h('div', { class: 'muted' }, 'Brak choroby (wg zdjęcia): ' + pct(ai.healthyProbability)) : null),
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '12px' } },
        R.tests.length ? h('div', { class: 'card card-pad' }, h('div', { class: 'card-title' }, 'Jak to potwierdzić'), bullets(R.tests.slice(0, 6), C.indigo)) : null,
        ai && ai.observations.length ? h('div', { class: 'card card-pad' }, h('div', { class: 'card-title' }, 'Co widać na zdjęciach'), bullets(ai.observations.slice(0, 8), C.gray)) : null,
        ai && ai.morePhotos.length ? h('div', { class: 'card card-pad' }, h('div', { class: 'card-title' }, 'Dla trafniejszej oceny dodaj'), bullets(ai.morePhotos.slice(0, 4), C.purple)) : null)));
}

// ───────────────────────── POMOC PRZY CHOROBIE ─────────────────────────
function viewDiseaseHelp(id, back) {
  const d = disease(id);
  const near = nearby().filter((x) => x.r.disease === id).length;
  const rem = state.K.remedies.filter((r) => r.targets.includes(id));
  const drugs = rem.filter((r) => r.kind === 'DRUG');
  const other = rem.filter((r) => r.kind !== 'DRUG');
  const noDrug = state.K.noDrugNote[id];
  const tests = state.K.confirmatoryTests[id] || [];
  const officialLinks = id === 'VESPA_VELUTINA' ? [['iNaturalist', 'https://www.inaturalist.org'], ['GDOŚ', 'https://www.gov.pl/web/gdos']]
    : id === 'POISONING' ? [['PIORiN', 'https://piorin.gov.pl'], ['Inspekcja Weterynaryjna', 'https://www.wetgiw.gov.pl']]
      : [['Inspekcja Weterynaryjna', 'https://www.wetgiw.gov.pl']];
  return h('div', { class: 'page' },
    h('div', { class: 'page-head' },
      h('button', { class: 'btn', onclick: back }, iconEl('chevronL', 13), 'Wstecz'),
      h('div', { class: 'grow' }, h('h1', null, d.shortName), h('div', { class: 'sub' }, `${state.K.categories[d.category]} · ${d.latin}`)),
      h('button', { class: 'btn primary', onclick: () => { state.draft.disease = id; openReportSheet(); } }, iconEl('bMap', 14), 'Ostrzeż sąsiednie pasieki')),
    h('div', { class: 'cols-2' },
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '14px' } },
        h('div', { class: 'card card-pad', style: { display: 'flex', gap: '14px', alignItems: 'center' } }, tile(diseaseIcon(id), d.color, 52, 14),
          h('div', null, h('p', { style: { lineHeight: 1.5 } }, d.summary), near ? h('div', { style: { marginTop: '8px' } }, pill(`Zgłoszenia w Twojej okolicy: ${near}`, C.red, 'warn')) : null)),
        d.officialReport ? h('div', null, banner('bWarning', C.red, 'Obowiązek zgłoszenia', d.officialReport),
          h('div', { style: { display: 'flex', gap: '8px', marginTop: '8px' } }, officialLinks.map(([l, u]) => h('button', { class: 'btn', onclick: () => api.openExternal(u) }, iconEl('bLink', 13), l)))) : null,
        h('div', { class: 'card card-pad' }, h('div', { class: 'card-title' }, tile('bCheck', C.blue, 24, 7), 'Co zrobić teraz'),
          d.actions.map((a, i) => h('div', { class: 'num-step' }, h('span', { class: 'n', style: { background: C.blue } }, String(i + 1)), h('span', { style: { lineHeight: 1.45 } }, a)))),
        tests.length ? h('div', { class: 'card card-pad' }, h('div', { class: 'card-title' }, tile('bSearch', C.indigo, 24, 7), 'Jak potwierdzić rozpoznanie'), bullets(tests, C.indigo)) : null,
        h('details', { class: 'card card-pad' }, h('summary', null, h('div', { class: 'card-title', style: { margin: 0 } }, tile('bSearch', C.orange, 24, 7), 'Objawy')), h('div', { style: { marginTop: '10px' } }, bullets(d.symptoms, C.orange))),
        h('details', { class: 'card card-pad' }, h('summary', null, h('div', { class: 'card-title', style: { margin: 0 } }, tile('bLeaf', C.green, 24, 7), 'Profilaktyka')), h('div', { style: { marginTop: '10px' } }, bullets(d.prevention, C.green)))),
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '12px' } },
        h('div', { class: 'section-label', style: { marginTop: 0 } }, 'Leki i środki'),
        noDrug ? banner('bInfo', C.orange, 'Ważne', noDrug) : null,
        ...drugs.map(remedyCard),
        drugs.length ? h('button', { class: 'btn', onclick: () => api.openExternal('https://rejestry.ezdrowie.gov.pl/rpl/search/public') }, iconEl('bSearch', 13), 'Sprawdź aktualny status w rejestrze leków') : null,
        ...other.map(remedyCard),
        !rem.length && !noDrug ? h('div', { class: 'muted' }, 'Brak swoistych środków – postępuj zgodnie z zaleceniami.') : null)),
    h('p', { class: 'muted small', style: { marginTop: '20px' } }, 'Informacje poradnikowe. W razie podejrzenia choroby skontaktuj się z lekarzem weterynarii. Produkty lecznicze stosuj wyłącznie dopuszczone do obrotu, zgodnie z ulotką, i odnotuj w dokumentacji leczenia.'));
}

function remedyCard(r) {
  const kinds = { DRUG: ['bPill', C.blue], METHOD: ['bHive', C.orange], HYGIENE: ['bFlask', C.teal], SUPPORT: ['bLeaf', C.green] };
  const [ic, col] = kinds[r.kind];
  return h('details', { class: 'card card-pad' },
    h('summary', null, h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile(ic, col, 32),
      h('div', { style: { flex: 1 } }, h('div', { style: { fontWeight: 650 } }, r.name), h('div', { class: 'muted small' }, r.substance === '—' ? r.form : `${r.substance} · ${r.form}`)),
      r.organic ? pill('EKO', C.green) : null)),
    h('div', { style: { marginTop: '10px', lineHeight: 1.5 } },
      h('div', { class: 'section-label', style: { margin: '0 0 2px' } }, 'Kiedy'), h('div', null, r.whenToUse),
      h('div', { class: 'section-label', style: { margin: '8px 0 2px' } }, 'Uwagi'), h('div', null, r.notes),
      r.kind === 'DRUG' ? h('div', { class: 'muted small', style: { marginTop: '6px' } }, 'Dawkowanie i warunki stosowania – wyłącznie wg ulotki. Część leków wydawana jest na receptę.') : null,
      h('div', { class: 'chips', style: { marginTop: '8px' } }, pill(state.K.remedyKinds[r.kind], col), r.targets.slice(0, 4).map((t) => pill(disease(t).shortName, disease(t).color)))));
}

// ───────────────────────── POGODA ─────────────────────────
function viewWeather() {
  const w = state.weather;
  const head = pageHead('Pogoda dla pszczół', w ? `Aktualizacja ${new Date(w.forecast.fetchedAt).toLocaleTimeString('pl-PL', { hour: '2-digit', minute: '2-digit' })} · Open-Meteo` : 'Prognoza 7 dni',
    h('button', { class: 'btn', onclick: loadWeather }, iconEl('refresh', 14), 'Odśwież'));
  if (!hasApiary()) return h('div', { class: 'page' }, head, locationCard());
  if (!w) return h('div', { class: 'page' }, head, h('div', { class: 'card card-pad', style: { display: 'flex', gap: '10px', alignItems: 'center' } }, state.weatherLoading ? spinner(18) : iconEl('bCloud', 18), state.weatherLoading ? 'Pobieram prognozę…' : (state.weatherErr || 'Brak prognozy')));
  const days = w.forecast.daily;
  const lo = Math.min(...days.map((d) => d.tMin)), hi = Math.max(...days.map((d) => d.tMax));
  const span = Math.max(1, hi - lo);
  return h('div', { class: 'page' }, head,
    state.weatherErr ? banner('bInfo', C.orange, 'Uwaga', state.weatherErr) : null,
    h('div', { class: 'cols-2', style: { marginTop: '8px' } },
      h('div', { style: { display: 'flex', flexDirection: 'column', gap: '12px' } },
        weatherHero(w),
        h('div', { class: 'section-label' }, 'Zagrożenia i zalecenia'),
        w.threats.length ? w.threats.map((t) => h('details', { class: 'card card-pad' },
          h('summary', null, h('div', { style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile(threatIcon(t.type), threatColor(t.type, t.level), 34, 10),
            h('div', { style: { flex: 1 } }, h('div', { style: { fontWeight: 650 } }, t.title), h('div', { class: 'muted small' }, `${dayName(t.date)}, ${shortDate(t.date)}`)),
            pill(levelLabel(t.level), levelColor(t.level))),
          h('p', { style: { marginTop: '8px' } }, t.details),
          h('div', { class: 'muted small', style: { marginTop: '4px', color: 'var(--accent)', fontWeight: 600 } }, 'Pokaż zalecenia ›')),
          h('div', { style: { marginTop: '8px' } }, bullets(state.K.weatherAdvice[t.type] || [], threatColor(t.type, t.level)))))
          : h('div', { class: 'card card-pad', style: { display: 'flex', gap: '12px', alignItems: 'center' } }, tile('bShield', C.green, 34, 10), h('div', null, h('div', { style: { fontWeight: 650 } }, 'Brak zagrożeń pogodowych'), h('div', { class: 'muted small' }, 'Najbliższe 7 dni nie zapowiadają warunków groźnych dla rodzin.')))),
      h('div', null,
        h('div', { class: 'section-label', style: { marginTop: 0 } }, 'Najbliższe dni'),
        h('div', { class: 'card' }, days.map((d) => h('div', { class: 'day-row' },
          h('div', null, h('div', { style: { fontWeight: 650 } }, dayName(d.date)), h('div', { class: 'muted small' }, shortDate(d.date))),
          h('div', { style: { position: 'relative' }, title: d.description }, h('span', { html: icon(wxIcon(d.kind), 24) }),
            h('span', { class: 'flight-dot', style: { position: 'absolute', right: '6px', bottom: '-2px', background: d.goodFlight ? C.green : C.gray } })),
          h('div', null,
            h('div', { style: { display: 'flex', alignItems: 'center', gap: '8px' } }, h('span', { class: 'muted', style: { width: '30px' } }, fmtTemp(d.tMin)),
              h('div', { class: 'tbar', style: { flex: 1 } }, h('span', { style: { left: ((d.tMin - lo) / span * 100) + '%', right: (100 - (d.tMax - lo) / span * 100) + '%' } })),
              h('span', { style: { fontWeight: 650, width: '30px', textAlign: 'right' } }, fmtTemp(d.tMax)))),
          h('div', { class: 'muted small' }, [d.precipitation >= 0.5 ? `💧 ${d.precipitation.toFixed(1).replace('.', ',')} mm` : null, d.gustsMax >= 30 ? `💨 ${Math.round(d.gustsMax)} km/h` : null, d.flight].filter(Boolean).join(' · '))))),
        h('div', { class: 'card card-pad', style: { marginTop: '12px' } }, h('div', { class: 'card-title' }, 'Jak czytać prognozę'),
          bullets(['Pszczoły zwykle oblatują się przy temperaturze od ok. 12 °C, bez deszczu i silnego wiatru.', 'Kropka przy ikonie: zielona – dobre warunki lotów, szara – loty ograniczone.', 'Ostrzeżenia mają charakter orientacyjny – zawsze obserwuj swoją pasiekę.'], C.green)),
        h('p', { class: 'muted small', style: { marginTop: '8px' } }, 'Dane pogodowe: Open-Meteo.com (CC BY 4.0)'))));
}

// ───────────────────────── PORADY ─────────────────────────
function viewAdvice() {
  if (state.disease) return viewDiseaseHelp(state.disease, () => { state.disease = null; render(); });
  const q = state.adviceQuery.trim().toLowerCase();
  const list = state.K.diseases.filter((d) => !q || d.shortName.toLowerCase().includes(q) || d.latin.toLowerCase().includes(q) || d.symptoms.some((s) => s.toLowerCase().includes(q)));
  const search = h('input', { class: 'input', style: { width: '320px' }, placeholder: 'Szukaj choroby lub objawu', value: state.adviceQuery,
    oninput: (e) => { state.adviceQuery = e.target.value; const pos = e.target.selectionStart; render(); const el = document.querySelector('.page-head input'); if (el) { el.focus(); el.setSelectionRange(pos, pos); } } });
  const card = (d) => h('div', { class: 'card list-row clickable', style: { borderTop: '1px solid var(--sep)' }, onclick: () => { state.disease = d.id; render(); document.getElementById('content').scrollTop = 0; } },
    tile(diseaseIcon(d.id), d.color, 34, 9),
    h('div', { class: 'grow' }, h('div', { class: 't' }, d.shortName), h('div', { class: 's' }, `${state.K.categories[d.category]} · ${d.latin}`)),
    d.notifiable ? pill('Zgłoś', C.red) : null, h('span', { class: 'muted', html: icon('chevronR', 12) }));
  const now = new Date().getMonth() + 1;
  const months = [...state.K.calendar].sort((a, b) => ((a.month - now + 12) % 12) - ((b.month - now + 12) % 12));
  return h('div', { class: 'page' },
    pageHead('Choroby i porady', 'Objawy, profilaktyka, postępowanie i kalendarz prac', search),
    list.some((d) => d.notifiable) ? sectionLabel('Zwalczane z urzędu / do zgłoszenia') : null,
    h('div', { class: 'cols' }, list.filter((d) => d.notifiable).map(card)),
    list.some((d) => !d.notifiable) ? sectionLabel('Choroby i szkodniki') : null,
    h('div', { class: 'cols' }, list.filter((d) => !d.notifiable).map(card)),
    !list.length ? h('div', { class: 'empty' }, 'Nic nie znaleziono.') : null,
    sectionLabel('Kalendarz prac pasiecznych'),
    h('div', { class: 'cols' }, months.map((m) => h('div', { class: 'card card-pad' },
      h('div', { style: { display: 'flex', gap: '10px', alignItems: 'center', marginBottom: '6px' } }, tile('bCalendar', m.month === now ? C.red : C.gray, 28),
        h('div', null, h('div', { class: 'muted small' }, m.name + (m.month === now ? ' · teraz' : '')), h('div', { style: { fontWeight: 650 } }, m.focus))),
      bullets(m.tasks, m.month === now ? C.honey : C.gray)))),
    sectionLabel('Ochrona przed pogodą'),
    h('div', { class: 'cols' }, Object.entries(state.K.weatherAdvice).map(([t, items]) => h('div', { class: 'card card-pad' },
      h('div', { style: { display: 'flex', gap: '10px', alignItems: 'center', marginBottom: '6px' } }, tile(threatIcon(t), threatColor(t, 'WARNING'), 28), h('div', { style: { fontWeight: 650 } }, threatTitle(t))),
      bullets(items, threatColor(t, 'WARNING'))))),
    h('p', { class: 'muted small', style: { marginTop: '20px' } }, 'Porady mają charakter informacyjny i nie zastępują konsultacji z lekarzem weterynarii. Leki stosuj wyłącznie dopuszczone do obrotu w Polsce, zgodnie z ulotką.'));
}
const threatTitle = (t) => ({ SPRING_FROST: 'Przymrozek w sezonie', HARD_FROST: 'Silny mróz', HEAT: 'Upał', WIND: 'Silny wiatr', STORM: 'Burza', HAIL: 'Burza z gradem', HEAVY_RAIN: 'Ulewny deszcz', SNOW: 'Opady śniegu', NO_FLIGHT_SPELL: 'Długi okres bez lotów', WINTER_THAW: 'Ocieplenie zimą', TREATMENT_WINDOW: 'Dobre warunki do zabiegu' })[t] || t;

function viewMeds() {
  const q = state.medQuery.trim().toLowerCase();
  const list = state.K.remedies.filter((r) => (!state.medKind || r.kind === state.medKind) &&
    (!q || [r.name, r.substance, r.form, ...r.targets.map((t) => disease(t).shortName)].some((x) => x.toLowerCase().includes(q))));
  const search = h('input', { class: 'input', style: { width: '320px' }, placeholder: 'Szukaj: nazwa, substancja, choroba…', value: state.medQuery,
    oninput: (e) => { state.medQuery = e.target.value; const pos = e.target.selectionStart; render(); const el = document.querySelector('.page-head input'); if (el) { el.focus(); el.setSelectionRange(pos, pos); } } });
  return h('div', { class: 'page' },
    pageHead('Leki i środki', 'Leki dopuszczone w Polsce, metody biotechniczne, higiena i wsparcie rodziny', search),
    h('div', { class: 'chips', style: { marginBottom: '12px' } },
      chipBtn('Wszystko', !state.medKind, C.blue, () => { state.medKind = ''; render(); }),
      Object.entries(state.K.remedyKinds).map(([k, l]) => chipBtn(l, state.medKind === k, C.blue, () => { state.medKind = k; render(); }))),
    banner('bInfo', C.blue, 'Lista orientacyjna', 'Leki dopuszczone w Polsce według zestawień pozwoleń (stan 2025/2026). Status się zmienia – przed zakupem sprawdź rejestr i ulotkę. Kliknij, aby otworzyć Rejestr Produktów Leczniczych.', () => api.openExternal('https://rejestry.ezdrowie.gov.pl/rpl/search/public')),
    h('div', { class: 'cols', style: { marginTop: '14px' } }, list.map(remedyCard)),
    !list.length ? h('div', { class: 'empty' }, 'Nic nie znaleziono.') : null,
    h('p', { class: 'muted small', style: { marginTop: '14px' } }, 'W rejestrze wybierz: Rodzaj produktu → weterynaryjne, gatunek → pszczoła.'));
}

function viewFacts() {
  const tags = [...new Set(state.K.facts.map((f) => f.tag))];
  return h('div', { class: 'page' },
    pageHead('Ciekawostki', `${state.K.facts.length} ciekawostek o pszczołach i pszczelarstwie`),
    h('div', { class: 'chips', style: { marginBottom: '14px' } },
      chipBtn('Wszystkie', !state.factTag, C.yellow, () => { state.factTag = null; render(); }),
      tags.map((t) => chipBtn(t, state.factTag === t, C.orange, () => { state.factTag = t; render(); }))),
    h('div', { class: 'cols' }, state.K.facts.filter((f) => !state.factTag || f.tag === state.factTag).map((f) => h('div', { class: 'card card-pad' },
      h('div', { style: { display: 'flex', gap: '10px', alignItems: 'center', marginBottom: '6px' } }, tile('bBulb', C.yellow, 26), h('div', { style: { fontWeight: 650, flex: 1 } }, f.title), pill(f.tag, C.orange)),
      h('p', { style: { lineHeight: 1.5 } }, f.text)))));
}

function viewLinks() {
  const groups = {};
  for (const l of state.K.links) (groups[l.group] = groups[l.group] || []).push(l);
  const col = { 'Urzędy i zgłoszenia': C.red, 'Nauka i diagnostyka': C.indigo, 'Społeczność i wiedza': C.orange };
  return h('div', { class: 'page' },
    pageHead('Przydatne linki', 'Urzędy, rejestr leków, instytuty i portale dla pszczelarzy'),
    h('div', { class: 'cols' }, Object.entries(groups).map(([g, items]) => h('div', null, sectionLabel(g),
      h('div', { class: 'card' }, items.map((l) => h('div', { class: 'list-row clickable', onclick: () => api.openExternal(l.url) }, tile('bLink', col[g] || C.blue, 28),
        h('div', { class: 'grow' }, h('div', { class: 't' }, l.title), h('div', { class: 's' }, l.description)), h('span', { class: 'muted', html: icon('chevronR', 12) }))))))));
}

// ───────────────────────── USTAWIENIA ─────────────────────────
function viewSettings() {
  const tabs = [
    { value: 'apiary', label: 'Pasieka', icon: 'bHive' },
    { value: 'alerts', label: 'Ostrzeżenia i dźwięki', icon: 'bell' },
    { value: 'ai', label: 'Analiza zdjęć', icon: 'bSparkles' },
    { value: 'server', label: 'Serwer', icon: 'bServer' },
    { value: 'app', label: 'Aplikacja', icon: 'gear' }
  ];
  const body = { apiary: settingsApiary, alerts: settingsAlerts, ai: settingsAi, server: settingsServer, app: settingsApp }[state.settingsTab]();
  return h('div', { class: 'page' },
    pageHead('Ustawienia', 'Pasieka, ostrzeżenia, dźwięki, AI i prywatność'),
    h('div', { class: 'settings-tabs' }, segmented(tabs, state.settingsTab, (v) => { state.settingsTab = v; render(); })),
    body);
}
function textInput(value, onSave, attrs = {}) {
  return h('input', { class: 'input', style: { width: attrs.width || '300px' }, value: value || '', placeholder: attrs.placeholder || '', type: attrs.type || 'text', onchange: (e) => onSave(e.target.value) });
}

function settingsApiary() {
  const s = state.settings;
  return h('div', null,
    group('Pasieka', [
      row('Nazwa', textInput(s.apiary.name, (v) => saveSettings({ apiary: { name: v || 'Moja pasieka' } }), { placeholder: 'Moja pasieka' }), { icon: 'bHive', color: C.honey }),
      row('Lokalizacja', h('div', { style: { display: 'flex', gap: '8px', alignItems: 'center' } },
        h('span', { class: 'muted' }, hasApiary() ? `${s.apiary.lat.toFixed(3)}°, ${s.apiary.lon.toFixed(3)}°${s.apiary.place ? ' · ' + s.apiary.place.split(',')[0] : ''}` : 'Nie ustawiono'),
        h('button', { class: 'btn', onclick: () => { state.pick = 'apiary'; go('map'); } }, iconEl('bMap', 13), 'Na mapie')), { icon: 'bPin', color: C.orange, hint: 'Zostaje tylko na tym komputerze.' })
    ]),
    h('div', { class: 'group' }, locationCard()),
    group('Ostrzeżenia z okolicy', [
      row('Promień alarmowy', segmented([10, 25, 50, 100].map((v) => ({ value: v, label: v + ' km' })), s.alerts.radiusKm, (v) => saveSettings({ alerts: { radiusKm: v } }, true)), { icon: 'bCrosshair', color: C.red }),
      row('Pokazuj zgłoszenia z ostatnich', segmented([30, 90, 180, 365].map((v) => ({ value: v, label: v + ' dni' })), s.alerts.historyDays, async (v) => { await saveSettings({ alerts: { historyDays: v } }, true); loadReports(); }), { icon: 'bCalendar', color: C.indigo })
    ]),
    group('Prywatność zgłoszeń', [
      row('Dokładność publikowanej lokalizacji', segmented([2, 5, 10].map((v) => ({ value: v, label: v + ' km' })), s.privacy.precisionKm, (v) => saveSettings({ privacy: { precisionKm: v } }, true)), { icon: 'bEyeSlash', color: C.indigo })
    ], `Mapa dzielona jest na stałe kratki. Do serwera trafia wyłącznie środek kratki, w której leży wskazany punkt – nigdy dokładne położenie pasieki. Stała siatka sprawia, że nawet kilka zgłoszeń z tej samej pasieki nie zdradza jej położenia. Nazwa pasieki nie jest wysyłana.`));
}

function soundRow(label, key, kind) {
  const s = state.settings;
  return row(label, h('div', { style: { display: 'flex', gap: '6px', alignItems: 'center' } },
    segmented(SOUND_OPTS, s.alerts[key], (v) => { saveSettings({ alerts: { [key]: v } }, true); playSound(v); }),
    h('button', { class: 'icon-btn', title: 'Odsłuchaj', onclick: () => playSound(state.settings.alerts[key]), html: icon('bPlay', 14) }),
    h('button', { class: 'btn sm', onclick: () => api.testNotification(kind).catch(errToast) }, 'Test')), { icon: 'bSpeaker', color: C.pink });
}

function settingsAlerts() {
  const s = state.settings;
  return h('div', null,
    group('Powiadomienia', [
      row('Groźna pogoda', toggle(s.alerts.weather, (v) => saveSettings({ alerts: { weather: v } }, true)), { icon: 'bCloudSun', color: C.blue, hint: 'Przymrozki, upał, wichury, burze – na 2 dni naprzód.' }),
      row('Choroby w okolicy', toggle(s.alerts.outbreaks, (v) => saveSettings({ alerts: { outbreaks: v } }, true)), { icon: 'bell', color: C.red, hint: `Nowe zgłoszenia w promieniu ${s.alerts.radiusKm} km.` }),
      row('Powiadomienia systemowe', toggle(s.app.notifications, (v) => saveSettings({ app: { notifications: v } }, true)), { icon: 'bell', color: C.orange }),
      row('Działaj w tle po zamknięciu okna', toggle(s.app.runInBackground, (v) => saveSettings({ app: { runInBackground: v } }, true)), { icon: 'moon', color: C.indigo, hint: 'Aplikacja zostaje w zasobniku obok zegara i co 3 godziny sprawdza pogodę i ostrzeżenia.' })
    ]),
    group('Dźwięki powiadomień', [soundRow('Ostrzeżenia pogodowe', 'soundWeather', 'weather'), soundRow('Choroby w okolicy', 'soundOutbreak', 'outbreak')],
      'Dźwięki „Bzzz”, „Dzwonek” i „Alarm” są odtwarzane przez aplikację; „Systemowy” używa dźwięku Windows.'));
}

function accountCard() {
  const CL = state.claude;
  const st = CL.status;
  const wrap = h('div', { class: 'account' });
  if (!st) { wrap.append(h('div', { class: 'acc-row' }, spinner(18), h('span', { class: 'muted' }, 'Sprawdzam połączenie z kontem Claude…'))); return wrap; }
  const logo = (cls) => h('div', { class: 'acc-logo ' + (cls || ''), html: icon(st.loggedIn ? 'checkCircle' : 'person', 24) });
  if (st.loggedIn) {
    wrap.append(h('div', { class: 'acc-row' }, logo('ok'),
      h('div', { style: { flex: 1 } }, h('div', { class: 'acc-title' }, 'Połączono z kontem Claude'),
        h('div', { class: 'muted small' }, [st.email, st.plan ? `plan ${st.plan}` : null].filter(Boolean).join(' · ') || 'Aplikacja korzysta z Twojego planu Claude.')),
      h('button', { class: 'btn', onclick: (e) => busy(e.currentTarget, async () => { try { toast(await api.testAi(), 'success', 5000); } catch (er) { errToast(er); } }, 'Testuję…') }, iconEl('bolt', 14), 'Testuj'),
      h('button', { class: 'btn danger', onclick: async () => { try { CL.status = await api.claudeLogout(); await loadSettings(); render(); } catch (er) { errToast(er); } } }, 'Wyloguj')));
    return wrap;
  }
  if (!st.installed) {
    wrap.append(h('div', { class: 'acc-row' }, logo(),
      h('div', { style: { flex: 1 } }, h('div', { class: 'acc-title' }, 'Połącz aplikację ze swoim kontem Claude'),
        h('div', { class: 'muted small' }, 'Jednorazowo zainstaluję oficjalny program Claude Code od Anthropic (ok. 1 minuty), a potem otworzę stronę logowania Claude.')),
      h('button', { class: 'btn primary lg', disabled: CL.installing || null, onclick: installAndLogin }, CL.installing ? spinner(14) : iconEl('upload', 15), CL.installing ? 'Instaluję…' : 'Zainstaluj i połącz')));
    if (CL.installing || CL.log) wrap.append(h('pre', { class: 'acc-log' }, (CL.log || '').split('\n').slice(-6).join('\n')));
    return wrap;
  }
  const Lg = CL.login;
  if (!Lg) {
    wrap.append(h('div', { class: 'acc-row' }, logo(),
      h('div', { style: { flex: 1 } }, h('div', { class: 'acc-title' }, 'Zaloguj się swoim kontem Claude'),
        h('div', { class: 'muted small' }, 'Otworzy się strona logowania Claude w przeglądarce – zaloguj się tak samo jak na claude.ai.')),
      h('button', { class: 'btn primary lg', onclick: startLogin }, iconEl('key', 15), 'Zaloguj się')));
    return wrap;
  }
  const code = h('input', { class: 'input', style: { flex: 1 }, placeholder: 'Wklej kod ze strony logowania (jeśli się pojawił)' });
  wrap.append(
    h('div', { class: 'acc-row' }, h('div', { class: 'acc-logo' }, spinner(20)),
      h('div', { style: { flex: 1 } }, h('div', { class: 'acc-title' }, 'Czekam na zalogowanie w przeglądarce…'),
        h('div', { class: 'muted small' }, 'Zaloguj się na stronie Claude, która otworzyła się w przeglądarce. Po zalogowaniu aplikacja połączy się sama.')),
      h('button', { class: 'btn', onclick: async () => { await api.claudeCancel(); CL.login = null; render(); } }, 'Anuluj')),
    h('div', { class: 'acc-sub' },
      Lg.url ? h('button', { class: 'btn plain sm', onclick: () => api.openExternal(Lg.url) }, iconEl('globe', 12), 'Przeglądarka się nie otworzyła? Otwórz stronę logowania') : null,
      h('div', { style: { display: 'flex', gap: '8px', marginTop: '8px' } }, code,
        h('button', { class: 'btn primary', onclick: async () => { if (!code.value.trim()) return; try { await api.claudeCode(code.value); toast('Przekazano kod – trwa łączenie…', 'info', 3000); } catch (er) { errToast(er); } } }, 'Zatwierdź kod'))));
  return wrap;
}
async function refreshClaude() {
  try { state.claude.status = await api.claudeStatus(); } catch (e) { state.claude.status = { installed: false, loggedIn: false }; }
  await loadSettings();
  if (state.view === 'settings' || state.view === 'diagnosis') render();
}
async function installAndLogin() {
  const CL = state.claude;
  CL.installing = true; CL.log = ''; render();
  try {
    CL.status = await api.claudeInstall();
    CL.installing = false; render();
    if (CL.status.installed && !CL.status.loggedIn) await startLogin();
  } catch (e) { CL.installing = false; errToast(e); render(); }
}
async function startLogin() {
  const CL = state.claude;
  try { CL.login = { stage: 'start' }; render(); await api.claudeLogin(); await loadSettings(); } catch (e) { CL.login = null; errToast(e); render(); }
}

function settingsAi() {
  const s = state.settings;
  const p = s.ai.provider;
  const status = h('div', { class: 'status-line' });
  const testBtn = h('button', { class: 'btn' }, iconEl('bolt', 14), 'Testuj połączenie');
  testBtn.addEventListener('click', () => busy(testBtn, async () => {
    status.className = 'status-line'; status.replaceChildren(spinner(12), ' Łączę…');
    try { const r = await api.testAi(); status.className = 'status-line ok'; status.replaceChildren(iconEl('checkCircle', 14), r); } catch (e) { status.className = 'status-line bad'; status.replaceChildren(iconEl('warn', 14), e.message); }
  }, 'Testuję…'));
  const keyName = p === 'api' ? 'claude' : p;
  const keyInput = h('input', { class: 'input', type: 'password', style: { width: '300px' }, placeholder: state.keys[keyName] ? '•••••••• (zapisany)' : { claude: 'sk-ant-…', gemini: 'AIza…', openai: 'sk-…' }[keyName] });
  const keyUrl = { claude: 'https://platform.claude.com/settings/keys', gemini: 'https://aistudio.google.com/apikey', openai: 'https://platform.openai.com/api-keys' }[keyName];
  const keyGroup = p !== 'claude-code' ? group('Klucz API', [
    row('Klucz', h('div', { style: { display: 'flex', gap: '6px' } }, keyInput,
      h('button', { class: 'btn', onclick: async () => { try { const r = await api.setKey(keyName, keyInput.value); state.keys = r.keys; state.aiReady = r.aiReady; keyInput.value = ''; toast(r.keys[keyName] ? 'Zapisano klucz' : 'Usunięto klucz', 'success'); render(); } catch (e) { errToast(e); } } }, 'Zapisz')), { icon: 'key', color: C.green }),
    row('Pobierz klucz', h('button', { class: 'btn sm', onclick: () => api.openExternal(keyUrl) }, new URL(keyUrl).host), { icon: 'globe', color: C.teal })
  ], 'Klucz jest zaszyfrowany i zapisany tylko na tym komputerze. Zapytania są rozliczane przez dostawcę za faktyczne zużycie.') : null;

  const modelRow = p === 'claude-code'
    ? row('Model Claude', select([{ value: 'opus', label: 'Opus (najtrafniejszy – zalecany do diagnozy)' }, { value: 'sonnet', label: 'Sonnet (szybszy)' }], s.ai.model, (v) => saveSettings({ ai: { model: v } })), { icon: 'bSparkles', color: C.purple })
    : p === 'api'
      ? row('Model Claude', select([{ value: 'claude-opus-5-5', label: 'Claude Opus 5.5 (zalecany)' }, { value: 'claude-sonnet-5-5', label: 'Claude Sonnet 5.5' }], s.ai.apiModel, (v) => saveSettings({ ai: { apiModel: v } })), { icon: 'bSparkles', color: C.purple })
      : row('Model', textInput(p === 'gemini' ? s.ai.geminiModel : s.ai.openaiModel, (v) => saveSettings({ ai: { [p === 'gemini' ? 'geminiModel' : 'openaiModel']: v.trim() || (p === 'gemini' ? 'gemini-3.8-flash' : 'gpt-6.2-sol') } }), { width: '220px' }), { icon: 'bSparkles', color: C.purple, hint: p === 'gemini' ? 'Domyślnie gemini-3.8-flash' : 'Domyślnie gpt-6.2-sol' });

  return h('div', null,
    group('Dostawca modelu', [
      row('Analizę zdjęć wykonuje', segmented([{ value: 'claude-code', label: 'Konto Claude' }, { value: 'api', label: 'Claude (klucz API)' }, { value: 'gemini', label: 'Gemini' }, { value: 'openai', label: 'OpenAI' }], p,
        async (v) => { await saveSettings({ ai: { provider: v } }, true); if (v === 'claude-code') refreshClaude(); render(); }), { icon: 'cpu', color: C.blue })
    ], 'Konto Claude korzysta z Twojego planu Claude (Pro/Max) przez oficjalny program Claude Code. Pozostałe opcje wymagają klucza API.'),
    p === 'claude-code' ? h('div', { class: 'group' }, h('h3', { class: 'group-title' }, 'Konto Claude'), h('div', { class: 'group-body' }, accountCard()),
      h('p', { class: 'group-footer' }, 'Logujesz się na oficjalnej stronie Claude – aplikacja nie widzi Twojego hasła i nie przechowuje danych logowania.')) : null,
    keyGroup,
    group('Model', [modelRow]),
    p === 'claude-code' ? group('Claude Code', [
      row('Program', h('div', { style: { display: 'flex', flexDirection: 'column', gap: '6px', alignItems: 'flex-end' } },
        state.claudePath ? h('div', { class: 'status-line ok' }, iconEl('checkCircle', 14), h('span', { class: 'path' }, state.claudePath)) : h('div', { class: 'status-line bad' }, iconEl('warn', 14), 'Nie znaleziono Claude Code'),
        h('button', { class: 'btn sm', onclick: async () => { try { const r = await api.browseClaude(); if (r) await refreshClaude(); } catch (e) { errToast(e); } } }, 'Wskaż ręcznie…')), { icon: 'cpu', color: C.orange })
    ]) : null,
    h('div', { class: 'group', style: { display: 'flex', alignItems: 'center', gap: '12px' } }, testBtn, status),
    h('p', { class: 'muted small' }, 'Zdjęcia są pomniejszane i ponownie kodowane (bez metadanych i lokalizacji) i trafiają wyłącznie do wybranego dostawcy. Dla największej trafności wybierz najmocniejszy model.'));
}

function settingsServer() {
  const s = state.settings;
  const url = h('input', { class: 'input', style: { width: '340px' }, value: s.server.url, placeholder: 'https://xxxx.supabase.co' });
  const key = h('input', { class: 'input', type: 'password', style: { width: '340px' }, value: s.server.key, placeholder: 'Klucz publiczny (anon / publishable)' });
  const status = h('div', { class: 'status-line' });
  return h('div', null,
    h('div', { class: 'group' }, state.online
      ? banner('bCheck', C.green, 'Połączono z siecią ostrzeżeń', s.server.url ? 'Używany jest serwer z ustawień poniżej.' : 'Używany jest serwer wbudowany w tę wersję aplikacji.')
      : banner('bServer', C.orange, 'Tryb lokalny', 'Aby dzielić się ostrzeżeniami, wpisz adres i klucz publiczny projektu Supabase (ten sam co w aplikacji Android – instrukcja w README).')),
    group('Serwer ostrzeżeń (Supabase)', [
      row('Adres projektu', url, { icon: 'bServer', color: C.blue }),
      row('Klucz publiczny', key, { icon: 'key', color: C.green })
    ], 'Pozostaw puste, aby używać serwera wbudowanego w aplikację (jeśli został skonfigurowany przy kompilacji).'),
    h('div', { class: 'group', style: { display: 'flex', gap: '8px', alignItems: 'center' } },
      h('button', { class: 'btn primary', onclick: async () => { await saveSettings({ server: { url: url.value.trim(), key: key.value.trim() } }); loadReports(); render(); } }, 'Zapisz'),
      h('button', { class: 'btn', onclick: (e) => busy(e.currentTarget, async () => { try { const r = await api.testServer(); status.className = 'status-line ok'; status.replaceChildren(iconEl('checkCircle', 14), r); } catch (er) { status.className = 'status-line bad'; status.replaceChildren(iconEl('warn', 14), er.message); } }, 'Sprawdzam…') }, 'Sprawdź'),
      status));
}

function settingsApp() {
  const s = state.settings;
  return h('div', null,
    group('Wygląd', [
      row('Motyw', segmented([{ value: 'system', label: 'Systemowy' }, { value: 'light', label: 'Jasny' }, { value: 'dark', label: 'Ciemny' }], s.ui.theme, async (v) => { await saveSettings({ ui: { theme: v } }, true); setTimeout(render, 50); }), { icon: 'paint', color: C.pink })
    ]),
    group('Dane', [
      row('Folder danych aplikacji', h('span', { class: 'path', style: { maxWidth: '380px' } }, state.info.dataDir), { icon: 'folder', color: C.orange, hint: state.info.portable ? 'Wersja przenośna – dane leżą obok pliku .exe.' : 'Kopia tego folderu = kopia ustawień i lokalnych zgłoszeń.' }),
      row('Wersja', h('span', { class: 'muted' }, state.info.version), { icon: 'info', color: C.gray })
    ]),
    group('Źródła', [
      row('Mapa', h('span', { class: 'muted' }, '© współtwórcy OpenStreetMap (ODbL)'), { icon: 'bMap', color: C.green }),
      row('Pogoda', h('span', { class: 'muted' }, 'Open-Meteo.com (CC BY 4.0)'), { icon: 'bCloudSun', color: C.blue }),
      row('Zastrzeżenie', h('span', { class: 'muted', style: { maxWidth: '420px', textAlign: 'right' } }, 'Porady nie zastępują lekarza weterynarii. Zgłoszenia pochodzą od użytkowników i nie są weryfikowane urzędowo.'), { icon: 'info', color: C.gray })
    ]));
}

// ───────────────────────── powitanie ─────────────────────────
function onboarding() {
  const body = h('div', null,
    h('div', { style: { display: 'flex', gap: '14px', alignItems: 'center', marginBottom: '14px' } }, h('img', { src: '../assets/icon.png', style: { width: '64px', height: '64px' } }),
      h('p', { style: { lineHeight: 1.5 } }, 'Pszczelarski pomocnik: ostrzeżenia o chorobach w okolicy, groźna pogoda, diagnoza ze zdjęcia i sprawdzone sposoby ochrony uli.')),
    h('div', { class: 'card' },
      [['bMap', C.green, 'Mapa ostrzeżeń', 'Zgłaszaj i przeglądaj ogniska chorób i szkodników na mapie OpenStreetMap'],
        ['bEyeSlash', C.indigo, 'Prywatność', 'Publikujemy tylko przybliżony obszar (kratka 2–10 km), nigdy adres pasieki'],
        ['bStethoscope', C.purple, 'Diagnoza ze zdjęcia', 'Zdjęcie plastra + ankieta objawów, porady, leki i środki'],
        ['bCloudSun', C.blue, 'Pogoda dla pszczół', 'Ostrzeżenia przed przymrozkami, upałem, wichurą i burzą']].map(([ic, c, t, s]) =>
        h('div', { class: 'list-row' }, tile(ic, c, 30), h('div', { class: 'grow' }, h('div', { class: 't' }, t), h('div', { class: 's' }, s))))),
    h('div', { style: { marginTop: '14px' } }, locationCard()));
  sheet({ title: 'Witaj w bzzz', subtitle: 'Zacznij od wskazania swojej pasieki', body, wide: true, onClose: () => saveSettings({ app: { onboarded: true } }, true), actions: [{ label: 'Zaczynamy', kind: 'primary' }] });
}

init().catch((e) => { document.body.innerHTML = '<pre style="padding:20px">Błąd uruchomienia: ' + e.message + '</pre>'; });
