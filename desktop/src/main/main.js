'use strict';
const { app, BrowserWindow, ipcMain, dialog, shell, Notification, Tray, Menu, nativeImage, nativeTheme, safeStorage, session } = require('electron');
const path = require('path');
const fs = require('fs');

const { Store } = require('./store');
const { ClaudeAccount } = require('./claude-account');
const { ClaudeCodeProvider, ApiProvider, findClaude } = require('./ai/providers');
const { GeminiProvider, OpenAIProvider } = require('./ai/vision');
const { Reports } = require('./bee/reports');
const weather = require('./bee/weather');
const geo = require('./bee/geo');
const { diagnose } = require('./bee/diagnosis');
const K = require('../shared/knowledge.json');
const BUILD = require('../shared/build-config.json');

const APP_NAME = 'bzzz';
const UA = 'bzzz-desktop/' + app.getVersion() + ' (aplikacja dla pszczelarzy; Electron)';

app.setName(APP_NAME);
app.commandLine.appendSwitch('lang', 'pl');
if (process.platform === 'win32') app.setAppUserModelId('pl.bzzz.desktop');

// Wersja portable (Windows): dane obok pliku .exe
const portableDir = process.env.PORTABLE_EXECUTABLE_DIR;
const dataDir = process.env.BZZZ_DATA_DIR || (portableDir ? path.join(portableDir, 'bzzz - dane') : path.join(app.getPath('userData'), 'dane'));

if (!app.requestSingleInstanceLock()) app.quit();

let win = null;
let tray = null;
let quitting = false;
let store, account, reports;
let guardianTimer = null;

// ─────────────────────────── klucze API (szyfrowane) ───────────────────────────
const keyFile = (name) => path.join(dataDir, `klucz-${name}.bin`);
function getKey(name) {
  try {
    const raw = fs.readFileSync(keyFile(name));
    if (raw.slice(0, 4).toString() === 'b64:') return Buffer.from(raw.slice(4).toString(), 'base64').toString('utf8');
    return safeStorage.decryptString(raw);
  } catch (_) { return null; }
}
function setKey(name, key) {
  if (!key) { try { fs.unlinkSync(keyFile(name)); } catch (_) { /* brak */ } return; }
  if (safeStorage.isEncryptionAvailable()) fs.writeFileSync(keyFile(name), safeStorage.encryptString(key));
  else fs.writeFileSync(keyFile(name), 'b64:' + Buffer.from(key, 'utf8').toString('base64'));
}
const hasKeys = () => ({ claude: !!getKey('claude'), gemini: !!getKey('gemini'), openai: !!getKey('openai') });

function getProvider() {
  const s = store.settings;
  switch (s.ai.provider) {
    case 'api': return new ApiProvider({ ai: { ...s.ai, apiModel: s.ai.apiModel } }, () => getKey('claude'));
    case 'gemini': return new GeminiProvider(s, () => getKey('gemini'));
    case 'openai': return new OpenAIProvider(s, () => getKey('openai'));
    default: return new ClaudeCodeProvider(s);
  }
}
function providerModel() {
  const a = store.settings.ai;
  return { 'claude-code': a.model, api: a.apiModel, gemini: a.geminiModel, openai: a.openaiModel }[a.provider];
}
function aiReady() {
  const p = store.settings.ai.provider;
  if (p === 'claude-code') return !!findClaude(store.settings.ai.claudePath);
  return !!getKey(p === 'api' ? 'claude' : p);
}

function serverConfig() {
  const s = store.settings.server;
  const url = (s.url || BUILD.supabaseUrl || '').trim().replace(/\/+$/, '');
  const key = (s.key || BUILD.supabaseKey || '').trim();
  return /^https:\/\//.test(url) && key ? { url, key } : null;
}

// ─────────────────────────── okno, zasobnik, powiadomienia ───────────────────────────
function emit(channel, payload) {
  if (win && !win.isDestroyed()) win.webContents.send(channel, payload);
}
function iconPath() { return path.join(__dirname, '..', 'assets', 'icon.png'); }

function notifyBee(kind, title, body, view) {
  const s = store.settings;
  if (!s.app.notifications || !Notification.isSupported()) return;
  const sound = kind === 'weather' ? s.alerts.soundWeather : s.alerts.soundOutbreak;
  const n = new Notification({ title, body, icon: iconPath(), silent: sound !== 'system' });
  n.on('click', () => { showWindow(); if (view) emit('nav', view); });
  n.show();
  if (['buzz', 'chime', 'alert'].includes(sound)) emit('sound:play', sound);
}

function createWindow() {
  const isMac = process.platform === 'darwin';
  win = new BrowserWindow({
    width: 1300, height: 860, minWidth: 1000, minHeight: 660, show: false,
    frame: isMac, titleBarStyle: isMac ? 'hiddenInset' : undefined,
    backgroundColor: nativeTheme.shouldUseDarkColors ? '#1e1e1e' : '#f5f5f7',
    icon: iconPath(),
    webPreferences: { preload: path.join(__dirname, '..', 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true, spellcheck: true }
  });
  win.setMenuBarVisibility(false);
  win.loadFile(path.join(__dirname, '..', 'renderer', 'index.html'));
  win.once('ready-to-show', () => { if (!process.argv.includes('--hidden')) win.show(); });
  if (process.env.BZZZ_SHOTS) win.webContents.on('console-message', (...a) => { const e = a[0]; console.log('[renderer]', e && e.message ? e.message : a.slice(1).join(' ')); });
  if (process.env.BZZZ_SHOTS) win.webContents.once('did-finish-load', () => devScreenshots(process.env.BZZZ_SHOTS));
  win.on('close', (e) => {
    if (!quitting && store.settings.app.runInBackground && tray) {
      e.preventDefault();
      win.hide();
      if (!store.data.trayHint) {
        store.data.trayHint = true; store.save();
        notifyBee('weather', 'bzzz działa w tle', 'Dalej pilnuję pogody i ostrzeżeń z okolicy. Aplikację zamkniesz z menu ikony w zasobniku.');
      }
    }
  });
  win.on('maximize', () => emit('window:state', { maximized: true }));
  win.on('unmaximize', () => emit('window:state', { maximized: false }));
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:\/\//.test(url)) shell.openExternal(url); return { action: 'deny' }; });
  win.webContents.on('will-navigate', (e) => e.preventDefault());
}

// Tryb deweloperski: zrzuty ekranu (BZZZ_SHOTS=katalog, BZZZ_STEPS="nazwa=JS,...")
async function devScreenshots(dir) {
  const wait = (ms) => new Promise((r) => setTimeout(r, ms));
  fs.mkdirSync(dir, { recursive: true });
  const steps = (process.env.BZZZ_STEPS || 'home').split(',');
  await wait(2500);
  for (const step of steps) {
    const [name, js] = step.split('=');
    if (js) await win.webContents.executeJavaScript(decodeURIComponent(js)).catch((e) => console.error(e));
    await wait(Number(process.env.BZZZ_WAIT || 1500));
    const img = await win.webContents.capturePage();
    fs.writeFileSync(path.join(dir, name + '.png'), img.toPNG());
  }
  quitting = true;
  app.quit();
}

function showWindow() {
  if (!win || win.isDestroyed()) createWindow();
  win.show();
  win.focus();
}

function createTray() {
  try {
    const img = nativeImage.createFromPath(iconPath()).resize({ width: 22, height: 22 });
    tray = new Tray(img);
    tray.setToolTip('bzzz – strażnik pasieki');
    tray.setContextMenu(Menu.buildFromTemplate([
      { label: 'Otwórz bzzz', click: showWindow },
      { label: 'Sprawdź pogodę i ostrzeżenia teraz', click: () => guardianTick(true) },
      { type: 'separator' },
      { label: 'Zakończ', click: () => { quitting = true; app.quit(); } }
    ]));
    tray.on('click', showWindow);
  } catch (_) { tray = null; }
}

// ─────────────────────────── strażnik w tle ───────────────────────────
async function guardianTick(manual) {
  const s = store.settings;
  const d = store.data;
  if (s.apiary.lat == null || s.apiary.lon == null) return { skipped: 'Brak lokalizacji pasieki' };
  const result = { weather: 0, outbreaks: 0 };
  if (s.alerts.weather) {
    try {
      const f = await weather.fetchForecast(s.apiary.lat, s.apiary.lon);
      d.forecastCache = { lat: s.apiary.lat, lon: s.apiary.lon, forecast: f };
      const horizon = new Date(Date.now() + 2 * 86400000).toISOString().slice(0, 10);
      const threats = weather.analyze(f.daily).filter((t) => t.level !== 'INFO' && t.date <= horizon);
      const fresh = threats.filter((t) => !d.notifiedThreats.includes(t.key));
      fresh.slice(0, 3).forEach((t) => notifyBee('weather', `${t.title} – ${dayLabel(t.date)}`, t.details, 'weather'));
      d.notifiedThreats = [...d.notifiedThreats.filter((k) => threats.some((t) => t.key === k)), ...fresh.map((t) => t.key)];
      result.weather = fresh.length;
      emit('weather:updated', null);
    } catch (_) { /* brak sieci – spróbujemy później */ }
  }
  if (s.alerts.outbreaks && reports.online) {
    try {
      const since = d.lastOutbreakCheck || 0;
      const list = (await reports.fetch(14)).filter((r) => Date.parse(r.createdAt) > since && !d.myReports.includes(r.id) &&
        geo.distanceKm(s.apiary.lat, s.apiary.lon, r.lat, r.lon) <= s.alerts.radiusKm);
      if (since > 0 && list.length) {
        const nearest = list.map((r) => ({ r, km: geo.distanceKm(s.apiary.lat, s.apiary.lon, r.lat, r.lon) })).sort((a, b) => a.km - b.km)[0];
        const dis = K.diseases.find((x) => x.id === nearest.r.disease) || { shortName: 'Zagrożenie' };
        notifyBee('outbreak', list.length === 1 ? 'Nowe ostrzeżenie w okolicy' : `${list.length} nowe ostrzeżenia w okolicy`,
          `${dis.shortName} – ok. ${geo.formatKm(nearest.km)} od pasieki${dis.notifiable ? '. Choroba objęta obowiązkiem zgłoszenia.' : '.'}`, 'map');
        emit('reports:updated', null);
      }
      d.lastOutbreakCheck = Date.now();
      result.outbreaks = list.length;
    } catch (_) { /* brak sieci */ }
  }
  store.save();
  if (manual) emit('toast', 'Sprawdzono pogodę i ostrzeżenia');
  return result;
}

function dayLabel(date) {
  const today = new Date().toISOString().slice(0, 10);
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  if (date === today) return 'dziś';
  if (date === tomorrow) return 'jutro';
  return `${Number(date.slice(8, 10))}.${date.slice(5, 7)}`;
}

function startGuardian() {
  if (guardianTimer) clearInterval(guardianTimer);
  guardianTimer = setInterval(() => guardianTick(false), 3 * 60 * 60 * 1000);
  setTimeout(() => guardianTick(false), 60 * 1000);
}

// ─────────────────────────── IPC ───────────────────────────
function handle(channel, fn) {
  ipcMain.handle(channel, async (_e, ...args) => {
    try { return { ok: true, data: await fn(...args) }; } catch (err) { return { ok: false, error: err.message || String(err) }; }
  });
}

function settingsPayload() {
  return {
    settings: store.settings,
    keys: hasKeys(),
    claudePath: findClaude(store.settings.ai.claudePath),
    online: !!serverConfig(),
    builtInServer: !!(BUILD.supabaseUrl && BUILD.supabaseKey),
    aiReady: aiReady()
  };
}

function registerIpc() {
  handle('app:info', () => ({ version: app.getVersion(), platform: process.platform, dataDir, portable: !!portableDir, today: new Date().toISOString() }));
  handle('window:control', (action) => {
    if (!win) return false;
    if (action === 'close') { win.close(); return false; }
    if (action === 'minimize') { win.minimize(); return win.isMaximized(); }
    if (action === 'maximize') { const target = !win.isMaximized(); if (target) win.maximize(); else win.unmaximize(); return target; }
    return win.isMaximized();
  });
  handle('knowledge:get', () => K);

  handle('settings:get', settingsPayload);
  handle('settings:set', (patch) => {
    store.updateSettings(patch);
    if (patch && patch.ui && patch.ui.theme) nativeTheme.themeSource = patch.ui.theme;
    return settingsPayload();
  });
  handle('key:set', (name, key) => { setKey(name, (key || '').trim()); return settingsPayload(); });
  handle('ai:test', async () => getProvider().test());
  handle('claude:status', () => account.status());
  handle('claude:install', () => account.install());
  handle('claude:login', () => { store.updateSettings({ ai: { provider: 'claude-code' } }); return account.startLogin(); });
  handle('claude:code', (code) => account.submitCode(code));
  handle('claude:cancel', () => { account.cancelLogin(); return true; });
  handle('claude:logout', () => account.logout());
  handle('ai:browseClaude', async () => {
    const r = await dialog.showOpenDialog(win, { title: 'Wskaż program Claude Code', properties: ['openFile'] });
    if (r.canceled || !r.filePaths[0]) return null;
    store.updateSettings({ ai: { claudePath: r.filePaths[0] } });
    return r.filePaths[0];
  });

  handle('weather:get', async () => {
    const s = store.settings.apiary;
    if (s.lat == null) return null;
    try {
      const f = await weather.fetchForecast(s.lat, s.lon);
      store.data.forecastCache = { lat: s.lat, lon: s.lon, forecast: f };
      store.save();
      return { forecast: f, threats: weather.analyze(f.daily), cached: false };
    } catch (e) {
      const c = store.data.forecastCache;
      if (c && Math.abs(c.lat - s.lat) < 0.2 && Math.abs(c.lon - s.lon) < 0.2) {
        return { forecast: c.forecast, threats: weather.analyze(c.forecast.daily), cached: true, error: e.message };
      }
      throw new Error('Nie udało się pobrać prognozy. Sprawdź internet.');
    }
  });
  handle('geocode', (q) => weather.geocode(q));

  handle('reports:list', async () => {
    const d = store.data;
    return { reports: await reports.fetch(store.settings.alerts.historyDays), online: reports.online, myReports: d.myReports, confirmed: d.confirmed };
  });
  handle('reports:submit', async (draft) => {
    const p = store.settings.privacy.precisionKm;
    const [lat, lon] = geo.snapToGrid(draft.lat, draft.lon, p);
    const r = await reports.submit({ disease: draft.disease, severity: draft.severity, note: draft.note, lat, lon, precisionKm: p });
    return { ...r, lat, lon };
  });
  handle('reports:confirm', (id) => reports.confirm(id));
  handle('reports:delete', (report) => reports.remove(report));
  handle('server:test', () => reports.test());

  handle('diagnosis:run', async ({ images, symptoms }) => {
    const provider = images && images.length && aiReady() ? getProvider() : null;
    return diagnose({ provider, model: providerModel(), images, symptoms });
  });

  handle('notify:test', (kind) => {
    notifyBee(kind, kind === 'weather' ? 'Przymrozek – jutro' : 'Nowe ostrzeżenie w okolicy', 'To jest powiadomienie testowe bzzz.', kind === 'weather' ? 'weather' : 'map');
    return true;
  });
  handle('guardian:run', () => guardianTick(true));
  handle('shell:openExternal', (url) => { if (/^https:\/\//.test(url)) shell.openExternal(url); return true; });
}

app.on('second-instance', () => showWindow());

app.whenReady().then(() => {
  store = new Store(dataDir);
  nativeTheme.themeSource = store.settings.ui.theme || 'system';
  account = new ClaudeAccount({ getSettings: () => store.settings, emit });
  reports = new Reports({ store, serverConfig });
  // Zasady korzystania z kafelków OpenStreetMap: aplikacja przedstawia się własnym User-Agentem
  session.defaultSession.webRequest.onBeforeSendHeaders({ urls: ['https://tile.openstreetmap.org/*', 'https://*.tile.openstreetmap.org/*'] }, (details, cb) => {
    details.requestHeaders['User-Agent'] = UA;
    cb({ requestHeaders: details.requestHeaders });
  });
  registerIpc();
  createWindow();
  createTray();
  startGuardian();
  app.on('activate', showWindow);
});

app.on('before-quit', () => { quitting = true; if (account) account.cancelLogin(); });
app.on('window-all-closed', () => {
  if (!store || !store.settings.app.runInBackground || !tray) app.quit();
});
