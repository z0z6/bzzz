'use strict';
// Odległości i siatka prywatności – ta sama logika co w aplikacji Android (domain/Geo.kt).

const EARTH_KM = 6371.0088;
const KM_PER_DEG_LAT = 111.32;
const rad = (d) => (d * Math.PI) / 180;
const round3 = (v) => Math.round(v * 1000) / 1000;

function distanceKm(lat1, lon1, lat2, lon2) {
  const dLat = rad(lat2 - lat1);
  const dLon = rad(lon2 - lon1);
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLon / 2) ** 2;
  return 2 * EARTH_KM * Math.asin(Math.sqrt(Math.min(1, Math.max(0, a))));
}

function normalizeLon(l) {
  while (l > 180) l -= 360;
  while (l < -180) l += 360;
  return l;
}

/**
 * Prywatność: zamiast dokładnego położenia wysyłamy ŚRODEK stałej kratki o boku cellKm.
 * Kratka nie jest losowa, więc kilka zgłoszeń z jednej pasieki nie pozwala „uśrednić” położenia.
 */
function snapToGrid(lat, lon, cellKm) {
  const latStep = cellKm / KM_PER_DEG_LAT;
  const centerLat = (Math.floor(lat / latStep) + 0.5) * latStep;
  const lonStep = cellKm / (KM_PER_DEG_LAT * Math.max(0.05, Math.cos(rad(centerLat))));
  const centerLon = (Math.floor(lon / lonStep) + 0.5) * lonStep;
  return [round3(centerLat), round3(normalizeLon(centerLon))];
}

const displayRadiusMeters = (cellKm) => cellKm * 1000 * 0.75;

function formatKm(km) {
  if (km < 1) return '< 1 km';
  if (km < 10) return km.toFixed(1).replace('.', ',') + ' km';
  return Math.round(km) + ' km';
}

module.exports = { distanceKm, snapToGrid, displayRadiusMeters, formatKm, round3 };
