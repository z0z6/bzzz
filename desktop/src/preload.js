'use strict';
const { contextBridge, ipcRenderer } = require('electron');

const call = async (channel, ...args) => {
  const r = await ipcRenderer.invoke(channel, ...args);
  if (!r.ok) throw new Error(r.error);
  return r.data;
};

contextBridge.exposeInMainWorld('api', {
  info: () => call('app:info'),
  windowControl: (a) => call('window:control', a),
  knowledge: () => call('knowledge:get'),
  getSettings: () => call('settings:get'),
  setSettings: (patch) => call('settings:set', patch),
  setKey: (name, key) => call('key:set', name, key),
  testAi: () => call('ai:test'),
  claudeStatus: () => call('claude:status'),
  claudeInstall: () => call('claude:install'),
  claudeLogin: () => call('claude:login'),
  claudeCode: (code) => call('claude:code', code),
  claudeCancel: () => call('claude:cancel'),
  claudeLogout: () => call('claude:logout'),
  browseClaude: () => call('ai:browseClaude'),
  weather: () => call('weather:get'),
  geocode: (q) => call('geocode', q),
  reports: () => call('reports:list'),
  submitReport: (draft) => call('reports:submit', draft),
  confirmReport: (id) => call('reports:confirm', id),
  deleteReport: (r) => call('reports:delete', r),
  testServer: () => call('server:test'),
  diagnose: (payload) => call('diagnosis:run', payload),
  testNotification: (kind) => call('notify:test', kind),
  runGuardian: () => call('guardian:run'),
  openExternal: (u) => call('shell:openExternal', u),
  on: (channel, fn) => {
    const allowed = ['window:state', 'claude:log', 'claude:login', 'sound:play', 'nav', 'toast', 'weather:updated', 'reports:updated'];
    if (!allowed.includes(channel)) return () => {};
    const h = (_e, payload) => fn(payload);
    ipcRenderer.on(channel, h);
    return () => ipcRenderer.removeListener(channel, h);
  }
});
