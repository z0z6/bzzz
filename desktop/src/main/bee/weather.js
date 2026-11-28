'use strict';
// Prognoza Open-Meteo (bez klucza, CC BY 4.0) i reguły zagrożeń dla pszczół
// – port z aplikacji Android (WeatherRepository.kt, ThreatAnalyzer.kt).

const UA = 'bzzz-desktop/1.0 (aplikacja dla pszczelarzy)';

const THREAT_TITLES = {
  SPRING_FROST: 'Przymrozek w sezonie',
  HARD_FROST: 'Silny mróz',
  HEAT: 'Upał',
  WIND: 'Silny wiatr',
  STORM: 'Burza',
  HAIL: 'Burza z gradem',
  HEAVY_RAIN: 'Ulewny deszcz',
  SNOW: 'Opady śniegu',
  NO_FLIGHT_SPELL: 'Długi okres bez lotów',
  WINTER_THAW: 'Ocieplenie zimą',
  TREATMENT_WINDOW: 'Dobre warunki do zabiegu'
};
const LEVELS = { INFO: 0, WARNING: 1, DANGER: 2 };

function describe(code) {
  if (code === 0) return 'Bezchmurnie';
  if (code === 1) return 'Przeważnie pogodnie';
  if (code === 2) return 'Częściowe zachmurzenie';
  if (code === 3) return 'Pochmurno';
  if (code === 45 || code === 48) return 'Mgła';
  if ([51, 53, 55].includes(code)) return 'Mżawka';
  if (code === 56 || code === 57) return 'Marznąca mżawka';
  if (code === 61) return 'Słaby deszcz';
  if (code === 63) return 'Deszcz';
  if (code === 65) return 'Ulewny deszcz';
  if (code === 66 || code === 67) return 'Marznący deszcz';
  if (code === 71) return 'Słaby śnieg';
  if (code === 73) return 'Śnieg';
  if (code === 75) return 'Intensywny śnieg';
  if (code === 77) return 'Ziarna śniegu';
  if (code === 80 || code === 81) return 'Przelotne opady';
  if (code === 82) return 'Gwałtowne ulewy';
  if (code === 85 || code === 86) return 'Przelotny śnieg';
  if (code === 95) return 'Burza';
  if (code === 96 || code === 99) return 'Burza z gradem';
  return '—';
}

function kind(code) {
  if (code === 0 || code === 1) return 'sun';
  if (code === 2) return 'partly';
  if (code === 3) return 'cloud';
  if (code === 45 || code === 48) return 'fog';
  if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return 'rain';
  if ((code >= 71 && code <= 77) || code === 85 || code === 86) return 'snow';
  if (code >= 95 && code <= 99) return 'storm';
  return 'cloud';
}

const goodFlight = (d) => d.tMax >= 12 && d.precipitation < 2 && d.gustsMax < 40;

function flightSummary(d) {
  if (goodFlight(d) && d.tMax >= 18) return 'Dobre warunki lotów';
  if (goodFlight(d)) return 'Umiarkowane warunki lotów';
  if (d.tMax < 10) return 'Za zimno na loty';
  if (d.precipitation >= 2) return 'Deszcz ogranicza loty';
  return 'Wiatr ogranicza loty';
}

async function fetchForecast(lat, lon) {
  const url = 'https://api.open-meteo.com/v1/forecast?latitude=' + lat.toFixed(3) + '&longitude=' + lon.toFixed(3) +
    '&current=temperature_2m,relative_humidity_2m,is_day,weather_code,wind_speed_10m,wind_gusts_10m' +
    '&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,snowfall_sum,wind_speed_10m_max,wind_gusts_10m_max' +
    '&timezone=auto&forecast_days=7';
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error('Open-Meteo: błąd ' + res.status);
  return parseForecast(await res.json());
}

function parseForecast(o) {
  const c = o.current || {};
  const d = o.daily || {};
  const n = (arr, i) => (arr && arr[i] != null ? Number(arr[i]) : 0);
  const days = (d.time || []).map((date, i) => ({
    date,
    weatherCode: n(d.weather_code, i),
    tMax: n(d.temperature_2m_max, i),
    tMin: n(d.temperature_2m_min, i),
    precipitation: n(d.precipitation_sum, i),
    precipitationProbability: n(d.precipitation_probability_max, i),
    snowfallCm: n(d.snowfall_sum, i),
    windMax: n(d.wind_speed_10m_max, i),
    gustsMax: n(d.wind_gusts_10m_max, i)
  }));
  days.forEach((x) => { x.goodFlight = goodFlight(x); x.flight = flightSummary(x); x.description = describe(x.weatherCode); x.kind = kind(x.weatherCode); });
  return {
    fetchedAt: new Date().toISOString(),
    current: {
      temperature: Number(c.temperature_2m || 0),
      humidity: Number(c.relative_humidity_2m || 0),
      windSpeed: Number(c.wind_speed_10m || 0),
      windGusts: Number(c.wind_gusts_10m || 0),
      weatherCode: Number(c.weather_code || 0),
      isDay: Number(c.is_day == null ? 1 : c.is_day) === 1,
      description: describe(Number(c.weather_code || 0)),
      kind: kind(Number(c.weather_code || 0))
    },
    daily: days
  };
}

const month = (date) => Number(date.slice(5, 7));
const t = (v) => Math.round(v) + ' °C';
const nextDay = (a, b) => (Date.parse(b + 'T12:00:00Z') - Date.parse(a + 'T12:00:00Z')) === 86400000;

function analyze(days) {
  const out = [];
  const add = (type, level, date, details) => out.push({ type, level, date, details, title: THREAT_TITLES[type], key: `${type}_${date}` });
  for (const d of days) {
    const m = month(d.date);
    if ((m >= 3 && m <= 5) || m === 9 || m === 10) {
      if (d.tMin <= -2 && m >= 4 && m <= 5) add('SPRING_FROST', 'DANGER', d.date, `Prognozowana temp. minimalna ${t(d.tMin)} – groźna dla czerwiu i kwiatów.`);
      else if (d.tMin <= 0) add('SPRING_FROST', 'WARNING', d.date, `Możliwy przymrozek: ${t(d.tMin)}.`);
    }
    if ((m >= 11 || m <= 2) && d.tMin <= -18) add('HARD_FROST', 'WARNING', d.date, `Silny mróz: ${t(d.tMin)}. Słabe rodziny mogą nie utrzymać kłębu.`);
    if (d.tMax >= 35) add('HEAT', 'DANGER', d.date, `Upał ${t(d.tMax)} – ryzyko przegrzania gniazda i obrywania plastrów.`);
    else if (d.tMax >= 30) add('HEAT', 'WARNING', d.date, `Wysoka temperatura: ${t(d.tMax)}.`);
    if (d.gustsMax >= 75) add('WIND', 'DANGER', d.date, `Porywy wiatru do ${Math.round(d.gustsMax)} km/h – ryzyko zerwania daszków i przewrócenia uli.`);
    else if (d.gustsMax >= 50) add('WIND', 'WARNING', d.date, `Porywy wiatru do ${Math.round(d.gustsMax)} km/h.`);
    if (d.weatherCode === 96 || d.weatherCode === 99) add('HAIL', 'DANGER', d.date, 'Prognozowana burza z możliwym gradem.');
    else if (d.weatherCode === 95) add('STORM', 'WARNING', d.date, 'Prognozowana burza.');
    if (d.precipitation >= 30) add('HEAVY_RAIN', 'DANGER', d.date, `Suma opadu ok. ${Math.round(d.precipitation)} mm – ryzyko podtopienia pasieki.`);
    else if (d.precipitation >= 15) add('HEAVY_RAIN', 'WARNING', d.date, `Suma opadu ok. ${Math.round(d.precipitation)} mm.`);
    if (d.snowfallCm >= 10) add('SNOW', 'INFO', d.date, `Opad śniegu ok. ${Math.round(d.snowfallCm)} cm – sprawdź drożność wylotków.`);
    if ((m === 12 || m <= 2) && d.tMax >= 10) add('WINTER_THAW', 'INFO', d.date, `Temperatura do ${t(d.tMax)} – możliwy oblot oczyszczający.`);
  }
  // ≥ 3 dni bez lotów w sezonie (IV–VIII)
  let start = -1, len = 0;
  const flush = () => {
    if (len >= 3) {
      const last = days[start + len - 1].date;
      add('NO_FLIGHT_SPELL', 'WARNING', days[start].date,
        `${len} dni chłodu lub deszczu (do ${Number(last.slice(8, 10))}.${last.slice(5, 7)}). Pszczoły nie zbierają pokarmu – sprawdź zapasy.`);
    }
    len = 0;
  };
  days.forEach((d, i) => {
    const m = month(d.date);
    if (m >= 4 && m <= 8 && (d.tMax < 13 || d.precipitation >= 5)) { if (len === 0) start = i; len++; } else flush();
  });
  flush();
  // okno zabiegowe latem
  const summer = days.filter((d) => month(d.date) >= 7 && month(d.date) <= 9);
  for (let i = 0; i + 3 <= summer.length; i++) {
    const w = summer.slice(i, i + 3);
    if (w.every((d) => d.tMax >= 10 && d.tMax <= 29) && nextDay(w[0].date, w[1].date) && nextDay(w[1].date, w[2].date)) {
      const lo = Math.min(...w.map((d) => d.tMax)), hi = Math.max(...w.map((d) => d.tMax));
      add('TREATMENT_WINDOW', 'INFO', w[0].date, `Przez 3 dni temp. maks. ${t(lo)}–${t(hi)}. Dogodne warunki dla preparatów z kwasem mrówkowym lub tymolem (sprawdź ulotkę).`);
      break;
    }
  }
  return out.sort((a, b) => a.date.localeCompare(b.date) || LEVELS[b.level] - LEVELS[a.level]);
}

async function geocode(name) {
  const url = 'https://geocoding-api.open-meteo.com/v1/search?count=6&language=pl&format=json&name=' + encodeURIComponent(name);
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error('Wyszukiwarka miejscowości: błąd ' + res.status);
  const o = await res.json();
  return (o.results || []).map((r) => ({
    name: r.name, lat: r.latitude, lon: r.longitude,
    label: [r.name, r.admin2, r.admin1, r.country].filter(Boolean).join(', ')
  }));
}

module.exports = { fetchForecast, parseForecast, analyze, describe, kind, flightSummary, geocode, THREAT_TITLES };
