'use strict';
// Diagnoza: ankieta objawów (bez internetu) + analiza zdjęć modelem AI + połączenie wyników.
// Treści i wagi pochodzą z aplikacji Android (shared/knowledge.json).

const K = require('../../shared/knowledge.json');
const { extractJson } = require('../ai/providers');

const IDS = K.diseases.map((d) => d.id);
const SYSTEM = K.aiSystemPrompt.replace('$ids', IDS.join(', '));
const MONTHS = ['styczeń', 'luty', 'marzec', 'kwiecień', 'maj', 'czerwiec', 'lipiec', 'sierpień', 'wrzesień', 'październik', 'listopad', 'grudzień'];

const SYMPTOMS = Object.fromEntries(K.symptomGroups.flatMap((g) => g.items).map((s) => [s.id, s]));

function evaluateSymptoms(selected) {
  const sel = (selected || []).map((id) => SYMPTOMS[id]).filter(Boolean);
  if (!sel.length) return [];
  const scores = Object.fromEntries(IDS.map((d) => [d, sel.reduce((a, s) => a + (s.weights[d] || 0), 0)]));
  const positive = Math.max(1e-6, Object.values(scores).filter((v) => v > 0).reduce((a, b) => a + b, 0));
  return Object.entries(scores)
    .filter(([, v]) => v > 0)
    .map(([type, score]) => ({
      type, score, share: score / positive,
      strength: score >= 4.5 ? 'Silne dopasowanie' : score >= 2.5 ? 'Umiarkowane dopasowanie' : 'Słabe dopasowanie',
      matched: sel.filter((s) => (s.weights[type] || 0) > 0).map((s) => s.label)
    }))
    .sort((a, b) => b.score - a.score)
    .slice(0, 5);
}

function describeSymptoms(selected) {
  const set = new Set(selected || []);
  if (!set.size) return 'Pszczelarz nie zaznaczył objawów w ankiecie.';
  return K.symptomGroups.map((g) => {
    const chosen = g.items.filter((s) => set.has(s.id));
    return chosen.length ? `${g.title}: ${chosen.map((s) => s.label).join('; ')}` : '';
  }).filter(Boolean).join('\n');
}

function userPrompt(photoCount, observations, monthName) {
  return `Liczba zdjęć: ${photoCount}.\nMiesiąc: ${monthName}. Kraj: Polska.\nObserwacje pszczelarza z ankiety:\n${observations}\nOceń zdjęcia zgodnie z zasadami i zwróć wyłącznie JSON.`;
}

const clamp = (v) => Math.min(1, Math.max(0, Number(v) || 0));
const strList = (a) => (Array.isArray(a) ? a.map(String).filter((s) => s.trim()) : []);

/** Normalizacja odpowiedzi modelu – nie ufamy formatowi. */
function parseAi(text, model) {
  const o = extractJson(text);
  let cands = (Array.isArray(o.diagnoses) ? o.diagnoses : [])
    .map((d) => ({ id: String(d.id || '').toUpperCase().trim(), probability: clamp(d.probability), evidence: strList(d.evidence), against: strList(d.against) }))
    .filter((d) => d.id === 'HEALTHY' || IDS.includes(d.id));
  let healthy = clamp(o.healthy_probability);
  const hc = cands.find((c) => c.id === 'HEALTHY');
  if (hc) healthy = Math.max(healthy, hc.probability);
  cands = cands.filter((c) => c.id !== 'HEALTHY');
  const sum = cands.reduce((a, c) => a + c.probability, 0) + healthy;
  if (sum > 1) { cands = cands.map((c) => ({ ...c, probability: c.probability / sum })); healthy /= sum; }
  return {
    imageQuality: ['good', 'fair', 'poor'].includes(o.image_quality) ? o.image_quality : 'fair',
    imageNotes: String(o.image_notes || ''),
    subject: String(o.subject || 'mixed'),
    observations: strList(o.observations),
    candidates: cands.sort((a, b) => b.probability - a.probability),
    healthyProbability: healthy,
    confidence: ['high', 'medium', 'low'].includes(o.confidence) ? o.confidence : 'low',
    tests: strList(o.confirmatory_tests),
    morePhotos: strList(o.more_photos),
    urgent: o.urgent === true,
    summary: String(o.summary || ''),
    model
  };
}

/** 70% zdjęcie + 30% ankieta (gdy są oba źródła). */
function combine(ai, sym) {
  const types = [...new Set([...(ai ? ai.candidates.map((c) => c.id) : []), ...sym.map((s) => s.type)])];
  return types.map((type) => {
    const a = ai ? ai.candidates.find((c) => c.id === type) : null;
    const s = sym.find((x) => x.type === type);
    const aiP = ai ? (a ? a.probability : 0) : null;
    const sP = sym.length ? (s ? s.share : 0) : null;
    const score = aiP != null && sP != null ? 0.7 * aiP + 0.3 * sP : aiP != null ? aiP : sP || 0;
    return { type, score, aiProb: aiP, symShare: sP, evidence: a ? a.evidence : [], against: a ? a.against : [], matched: s ? s.matched : [] };
  }).filter((c) => c.score >= 0.03).sort((a, b) => b.score - a.score).slice(0, 5);
}

function confidence(ai, agree, hasSym) {
  if (!ai) return { label: hasSym ? 'orientacyjna (bez zdjęcia)' : 'niska', color: 'gray' };
  if (ai.subject === 'not_bees' || ai.imageQuality === 'poor') return { label: 'niska', color: 'orange' };
  if (ai.confidence === 'high') return !hasSym || agree ? { label: 'wysoka', color: 'green' } : { label: 'średnia', color: 'orange' };
  if (ai.confidence === 'medium') return agree ? { label: 'średnia–wysoka', color: 'green' } : { label: 'średnia', color: 'orange' };
  return { label: 'niska', color: 'orange' };
}

async function diagnose({ provider, model, images, symptoms }) {
  const sym = evaluateSymptoms(symptoms);
  let ai = null, aiError = null;
  if (images && images.length && provider) {
    try {
      const prompt = userPrompt(images.length, describeSymptoms(symptoms), MONTHS[new Date().getMonth()]);
      const r = await provider.run({ system: SYSTEM, prompt, images, model, maxTokens: 4000 });
      ai = parseAi(r.text, provider.label + (model ? ' · ' + model : ''));
    } catch (e) {
      aiError = 'Analiza zdjęcia nie powiodła się: ' + (e.message || e) + '. Pokazuję ocenę z ankiety.';
    }
  }
  const combined = combine(ai, sym);
  const topAi = ai && ai.candidates[0] ? ai.candidates[0].id : null;
  const topSym = sym[0] ? sym[0].type : null;
  const agree = !!(topAi && topSym && topAi === topSym);
  const tests = [...new Set([...(ai ? ai.tests : []), ...(combined[0] ? (K.confirmatoryTests[combined[0].type] || []) : [])])];
  return {
    ai, aiError, sym, combined, agree,
    disagree: !!(topAi && topSym && topAi !== topSym),
    confidence: confidence(ai, agree, sym.length > 0),
    urgent: !!(ai && ai.urgent) || combined.some((c) => (K.diseases.find((d) => d.id === c.type) || {}).notifiable && c.score >= 0.15),
    tests
  };
}

module.exports = { SYSTEM, evaluateSymptoms, describeSymptoms, userPrompt, parseAi, combine, diagnose };
