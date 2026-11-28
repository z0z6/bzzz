'use strict';
// Trwały magazyn danych w pliku JSON (zapis atomowy) – wzorzec z Dziennika WTZ.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const DEFAULT_SETTINGS = {
  apiary: { name: 'Moja pasieka', lat: null, lon: null, place: '' },
  alerts: { radiusKm: 25, historyDays: 90, weather: true, outbreaks: true, soundWeather: 'chime', soundOutbreak: 'buzz' },
  privacy: { precisionKm: 5 },
  server: { url: '', key: '' },
  ai: {
    provider: 'claude-code', // 'claude-code' | 'api' | 'gemini' | 'openai'
    model: 'opus', // alias dla Claude Code – do diagnozy najlepszy najmocniejszy model
    apiModel: 'claude-opus-5-5',
    geminiModel: 'gemini-3.8-flash',
    openaiModel: 'gpt-6.2-sol',
    claudePath: ''
  },
  app: { runInBackground: true, notifications: true, onboarded: false },
  ui: { theme: 'system' }
};

const DEFAULT_DATA = {
  version: 1,
  settings: DEFAULT_SETTINGS,
  deviceId: '',
  myReports: [],
  confirmed: [],
  localReports: [],
  notifiedThreats: [],
  lastOutbreakCheck: 0,
  forecastCache: null
};

function deepMerge(base, extra) {
  if (Array.isArray(base)) return Array.isArray(extra) ? extra : base;
  if (base && typeof base === 'object') {
    const out = { ...base };
    if (extra && typeof extra === 'object' && !Array.isArray(extra)) {
      for (const k of Object.keys(extra)) out[k] = k in base ? deepMerge(base[k], extra[k]) : extra[k];
    }
    return out;
  }
  return extra === undefined ? base : extra;
}

class Store {
  constructor(dir) {
    this.dir = dir;
    fs.mkdirSync(dir, { recursive: true });
    this.file = path.join(dir, 'bzzz-dane.json');
    this.data = this._load();
    if (!this.data.deviceId) { this.data.deviceId = crypto.randomUUID(); this.save(); }
  }

  _load() {
    try {
      return deepMerge(DEFAULT_DATA, JSON.parse(fs.readFileSync(this.file, 'utf8')));
    } catch (e) {
      if (fs.existsSync(this.file)) {
        try { fs.copyFileSync(this.file, this.file + '.uszkodzony-' + Date.now()); } catch (_) { /* ignore */ }
      }
      return JSON.parse(JSON.stringify(DEFAULT_DATA));
    }
  }

  save() {
    const tmp = this.file + '.tmp';
    fs.writeFileSync(tmp, JSON.stringify(this.data, null, 2), 'utf8');
    fs.renameSync(tmp, this.file);
  }

  get settings() { return this.data.settings; }

  updateSettings(patch) {
    this.data.settings = deepMerge(this.data.settings, patch);
    this.save();
    return this.data.settings;
  }
}

module.exports = { Store, DEFAULT_SETTINGS, deepMerge };
