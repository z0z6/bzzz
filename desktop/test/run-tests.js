'use strict';
// Testy logiki bez Electrona: node test/run-tests.js
const assert = require('assert');
const geo = require('../src/main/bee/geo');
const weather = require('../src/main/bee/weather');
const diag = require('../src/main/bee/diagnosis');
const K = require('../src/shared/knowledge.json');
const { deepMerge } = require('../src/main/store');

let passed = 0, failed = 0;
function test(name, fn) {
  try { fn(); passed++; console.log('  ✓ ' + name); } catch (e) { failed++; console.log('  ✗ ' + name + '\n    ' + e.message); }
}

console.log('Geo i prywatność');
test('odległość Warszawa–Kraków ≈ 252 km', () => {
  const d = geo.distanceKm(52.2297, 21.0122, 50.0647, 19.945);
  assert.ok(d > 245 && d < 260, d);
});
test('siatka: środek kratki zawsze w promieniu rysowanego okręgu', () => {
  for (const cell of [2, 5, 10]) {
    for (let i = 0; i < 3000; i++) {
      const lat = 49 + Math.random() * 6, lon = 14 + Math.random() * 10;
      const [a, b] = geo.snapToGrid(lat, lon, cell);
      assert.ok(geo.distanceKm(lat, lon, a, b) * 1000 <= geo.displayRadiusMeters(cell), `${cell} km`);
    }
  }
});
test('siatka: ten sam wynik dla punktów z jednej kratki (brak losowości)', () => {
  assert.deepStrictEqual(geo.snapToGrid(52.2297, 21.0122, 5), geo.snapToGrid(52.2297, 21.0122, 5));
  assert.deepStrictEqual(geo.snapToGrid(52.2297, 21.0122, 5), [52.214, 21.002]);
});

console.log('Pogoda');
const day = (date, o) => ({ date, weatherCode: 1, tMax: 20, tMin: 8, precipitation: 0, precipitationProbability: 0, snowfallCm: 0, windMax: 10, gustsMax: 20, ...o });
test('przymrozek w maju = zagrożenie', () => {
  const t = weather.analyze([day('2026-05-10', { tMin: -3 })]);
  assert.strictEqual(t[0].type, 'SPRING_FROST'); assert.strictEqual(t[0].level, 'DANGER');
});
test('upał, wiatr, grad', () => {
  const t = weather.analyze([day('2026-07-01', { tMax: 36, gustsMax: 80, weatherCode: 99 })]).map((x) => x.type);
  assert.ok(t.includes('HEAT') && t.includes('WIND') && t.includes('HAIL'));
});
test('3 dni bez lotów w czerwcu', () => {
  const t = weather.analyze([day('2026-06-01', { tMax: 11 }), day('2026-06-02', { tMax: 10 }), day('2026-06-03', { precipitation: 8 }), day('2026-06-04')]);
  const s = t.find((x) => x.type === 'NO_FLIGHT_SPELL');
  assert.ok(s && s.date === '2026-06-01' && s.details.startsWith('3 dni'));
});
test('okno zabiegowe w sierpniu', () => {
  const t = weather.analyze([day('2026-08-10'), day('2026-08-11'), day('2026-08-12')]);
  assert.ok(t.some((x) => x.type === 'TREATMENT_WINDOW'));
});
test('parsowanie odpowiedzi Open-Meteo', () => {
  const f = weather.parseForecast({ current: { temperature_2m: 5.5, weather_code: 3, is_day: 1 }, daily: { time: ['2026-11-28'], temperature_2m_max: [6], temperature_2m_min: [-1], weather_code: [3], precipitation_sum: [null] } });
  assert.strictEqual(f.daily[0].precipitation, 0); assert.strictEqual(f.current.description, 'Pochmurno');
});

console.log('Baza wiedzy (z Androida)');
test('15 chorób z pełnymi opisami', () => {
  assert.strictEqual(K.diseases.length, 15);
  for (const d of K.diseases) assert.ok(d.summary && d.symptoms.length && d.actions.length, d.id);
});
test('porady pogodowe dla każdego typu zagrożenia', () => {
  for (const t of Object.keys(weather.THREAT_TITLES)) assert.ok(K.weatherAdvice[t] && K.weatherAdvice[t].length, t);
});
test('środki odnoszą się do istniejących chorób', () => {
  const ids = new Set(K.diseases.map((d) => d.id));
  for (const r of K.remedies) for (const t of r.targets) assert.ok(ids.has(t), r.name + ' → ' + t);
});

console.log('Diagnoza');
test('ankieta: test zapałki + strupy → zgnilec amerykański', () => {
  const r = diag.evaluateSymptoms(['ropy', 'scales', 'caps_sunken']);
  assert.strictEqual(r[0].type, 'AFB'); assert.strictEqual(r[0].strength, 'Silne dopasowanie');
});
test('ankieta: mumie → grzybica wapienna', () => {
  assert.strictEqual(diag.evaluateSymptoms(['mummies'])[0].type, 'CHALKBROOD');
});
test('ankieta: zdrowy czerw obniża choroby czerwiu', () => {
  const r = diag.evaluateSymptoms(['brood_ok', 'mites']);
  assert.strictEqual(r[0].type, 'VARROA'); assert.ok(!r.some((x) => x.type === 'AFB'));
});
test('prompt systemowy zawiera listę identyfikatorów', () => {
  assert.ok(diag.SYSTEM.includes('VARROA, AFB, EFB') && !diag.SYSTEM.includes('$ids'));
});
test('parsowanie i normalizacja odpowiedzi modelu', () => {
  const txt = 'Oto wynik:\n```json\n{"image_quality":"good","subject":"brood_comb","diagnoses":[{"id":"afb","probability":0.9},{"id":"EFB","probability":0.5},{"id":"XYZ","probability":0.3}],"healthy_probability":0.2,"confidence":"high","urgent":true}\n```';
  const a = diag.parseAi(txt, 'test');
  assert.strictEqual(a.candidates.length, 2);
  const sum = a.candidates.reduce((s, c) => s + c.probability, 0) + a.healthyProbability;
  assert.ok(Math.abs(sum - 1) < 1e-9, sum);
  assert.strictEqual(a.candidates[0].id, 'AFB');
});
test('łączenie: 70% zdjęcie + 30% objawy', () => {
  const ai = { candidates: [{ id: 'VARROA', probability: 0.6, evidence: [], against: [] }] };
  const sym = diag.evaluateSymptoms(['mites']);
  const c = diag.combine(ai, sym);
  assert.strictEqual(c[0].type, 'VARROA');
  assert.ok(Math.abs(c[0].score - (0.7 * 0.6 + 0.3 * 1)) < 1e-9);
});

console.log('Magazyn');
test('deepMerge zachowuje nowe domyślne pola', () => {
  const m = deepMerge({ a: { x: 1, y: 2 } }, { a: { x: 5 } });
  assert.deepStrictEqual(m, { a: { x: 5, y: 2 } });
});

console.log(`\n${passed} OK, ${failed} błędów`);
process.exit(failed ? 1 : 0);
