'use strict';
// Dodatkowi dostawcy modeli wizyjnych (klucz API użytkownika) – ten sam interfejs co providers.js:
// run({ system, prompt, images:[{data, mediaType}], model }) → { text }

async function post(url, headers, body) {
  const res = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json', ...headers }, body: JSON.stringify(body) });
  const text = await res.text();
  if (!res.ok) {
    let msg = text.slice(0, 300);
    try { const o = JSON.parse(text); msg = (o.error && o.error.message) || o.message || msg; } catch (_) { /* tekst */ }
    throw new Error(`Błąd API (${res.status}): ${msg}`);
  }
  return JSON.parse(text);
}

class GeminiProvider {
  constructor(settings, getKey) { this.settings = settings; this.getKey = getKey; }
  get label() { return 'Gemini'; }
  get model() { return this.settings.ai.geminiModel || 'gemini-3.8-flash'; }

  async run({ system, prompt, images = [], model }) {
    const key = this.getKey();
    if (!key) throw new Error('Brak klucza API Gemini. Wklej go w Ustawieniach → Analiza zdjęć.');
    const m = model || this.model;
    const parts = images.map((img) => ({ inline_data: { mime_type: img.mediaType || 'image/jpeg', data: img.data } }));
    parts.push({ text: prompt });
    const o = await post(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(m)}:generateContent`,
      { 'x-goog-api-key': key },
      {
        systemInstruction: { parts: [{ text: system }] },
        contents: [{ role: 'user', parts }],
        generationConfig: { responseMimeType: 'application/json', temperature: 0.1 }
      });
    const ps = (((o.candidates || [])[0] || {}).content || {}).parts || [];
    return { text: ps.filter((p) => !p.thought).map((p) => p.text || '').join('') };
  }

  async test() {
    const r = await this.run({ system: 'Reply with JSON {"ok": true}.', prompt: 'ping' });
    return `Połączono z Gemini (${this.model}): ${r.text.trim().slice(0, 40)}`;
  }
}

class OpenAIProvider {
  constructor(settings, getKey) { this.settings = settings; this.getKey = getKey; }
  get label() { return 'OpenAI'; }
  get model() { return this.settings.ai.openaiModel || 'gpt-6.2-sol'; }

  async run({ system, prompt, images = [], model, maxTokens = 6000 }) {
    const key = this.getKey();
    if (!key) throw new Error('Brak klucza API OpenAI. Wklej go w Ustawieniach → Analiza zdjęć.');
    const content = [{ type: 'text', text: prompt }];
    for (const img of images) {
      content.push({ type: 'image_url', image_url: { url: `data:${img.mediaType || 'image/jpeg'};base64,${img.data}`, detail: 'high' } });
    }
    const o = await post('https://api.openai.com/v1/chat/completions', { Authorization: 'Bearer ' + key }, {
      model: model || this.model,
      messages: [{ role: 'system', content: system }, { role: 'user', content }],
      response_format: { type: 'json_object' },
      max_completion_tokens: maxTokens
    });
    return { text: (((o.choices || [])[0] || {}).message || {}).content || '' };
  }

  async test() {
    const r = await this.run({ system: 'Reply with JSON {"ok": true}.', prompt: 'ping', maxTokens: 200 });
    return `Połączono z OpenAI (${this.model}): ${r.text.trim().slice(0, 40)}`;
  }
}

module.exports = { GeminiProvider, OpenAIProvider };
