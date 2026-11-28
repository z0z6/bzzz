'use strict';
// Zgłoszenia ostrzeżeń – ta sama baza Supabase co w aplikacji Android (supabase/schema.sql).
// Bez skonfigurowanego serwera zgłoszenia zostają lokalnie.

const crypto = require('crypto');

const COLS = 'id,created_at,disease,severity,lat,lon,precision_km,note,confirmations';

class Reports {
  constructor({ store, serverConfig }) {
    this.store = store;
    this.serverConfig = serverConfig; // () => {url, key} | null
  }

  get online() { return !!this.serverConfig(); }

  headers(key, extra = {}) {
    const h = { apikey: key, 'Content-Type': 'application/json', Accept: 'application/json', ...extra };
    if (key.startsWith('eyJ')) h.Authorization = 'Bearer ' + key; // stary klucz „anon” (JWT)
    return h;
  }

  async request(url, opts) {
    const res = await fetch(url, opts);
    const text = await res.text();
    if (!res.ok) {
      let msg = text.slice(0, 200);
      try { const o = JSON.parse(text); msg = o.message || (o.error && o.error.message) || o.error || msg; } catch (_) { /* tekst */ }
      throw new Error(`Serwer ostrzeżeń (${res.status}): ${msg}`);
    }
    return text ? JSON.parse(text) : null;
  }

  async fetch(days) {
    const since = new Date(Date.now() - days * 86400000).toISOString();
    const cfg = this.serverConfig();
    if (!cfg) {
      return this.store.data.localReports
        .filter((r) => r.createdAt >= since)
        .sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    }
    const q = `select=${COLS}&created_at=gte.${encodeURIComponent(since)}&order=created_at.desc&limit=3000`;
    const arr = await this.request(`${cfg.url}/rest/v1/reports?${q}`, { headers: this.headers(cfg.key) });
    return (arr || []).map((o) => ({
      id: o.id,
      createdAt: new Date(o.created_at).toISOString(),
      disease: o.disease,
      severity: Number(o.severity || 2),
      lat: Number(o.lat),
      lon: Number(o.lon),
      precisionKm: Number(o.precision_km || 5),
      note: o.note || null,
      confirmations: Number(o.confirmations || 0),
      isLocal: false
    }));
  }

  async submit(r) {
    const cfg = this.serverConfig();
    const d = this.store.data;
    if (!cfg) {
      const id = crypto.randomUUID();
      d.localReports.push({ ...r, id, createdAt: new Date().toISOString(), confirmations: 0, isLocal: true });
      d.myReports.push(id);
      this.store.save();
      return { id, local: true };
    }
    const body = {
      disease: r.disease, severity: r.severity, lat: r.lat, lon: r.lon,
      precision_km: r.precisionKm, device_id: d.deviceId
    };
    if (r.note && r.note.trim()) body.note = r.note.trim().slice(0, 280);
    const arr = await this.request(`${cfg.url}/rest/v1/reports?select=id`, {
      method: 'POST', headers: this.headers(cfg.key, { Prefer: 'return=representation' }), body: JSON.stringify(body)
    });
    const id = arr && arr[0] && arr[0].id;
    if (id) { d.myReports.push(id); this.store.save(); }
    return { id, local: false };
  }

  async confirm(id) {
    const cfg = this.serverConfig();
    if (!cfg) return 0;
    const n = await this.request(`${cfg.url}/rest/v1/rpc/confirm_report`, {
      method: 'POST', headers: this.headers(cfg.key), body: JSON.stringify({ rid: id, did: this.store.data.deviceId })
    });
    this.store.data.confirmed.push(id);
    this.store.save();
    return Number(n || 0);
  }

  async remove(report) {
    const d = this.store.data;
    if (report.isLocal) {
      d.localReports = d.localReports.filter((r) => r.id !== report.id);
    } else {
      const cfg = this.serverConfig();
      if (!cfg) return false;
      await this.request(`${cfg.url}/rest/v1/rpc/delete_report`, {
        method: 'POST', headers: this.headers(cfg.key), body: JSON.stringify({ rid: report.id, did: d.deviceId })
      });
    }
    d.myReports = d.myReports.filter((x) => x !== report.id);
    this.store.save();
    return true;
  }

  async test() {
    const cfg = this.serverConfig();
    if (!cfg) return 'Brak konfiguracji – tryb lokalny.';
    await this.request(`${cfg.url}/rest/v1/reports?select=id&limit=1`, { headers: this.headers(cfg.key) });
    return 'Połączono z serwerem ostrzeżeń ✓';
  }
}

module.exports = { Reports };
