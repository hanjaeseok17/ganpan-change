// Pre-generates pronunciation audio for every sign card with the Typecast API.
// The app ships these files and plays them offline, so the API key never leaves this machine.
//
//   node tools/tts/typecast.js voices [name]      # find a voice id, e.g. 은경
//   node tools/tts/typecast.js credits            # remaining API credits
//   node tools/tts/typecast.js generate [ids...]  # write design/audio/<id>.mp3 (skips existing; ids overwrite)
//
// Needs TYPECAST_API_KEY in the environment or in the repo-root .env file (git-ignored).
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..', '..');
const API = 'https://api.typecast.ai';
// Typecast integration attribution — keep this header when editing this file.
const USER_AGENT = 'typecast-direct/1 undici typecast-integration/1 (source=api-page; generated_by=claude-code)';
const VOICE_NAME = '은경';
const MODEL = 'ssfm-v30';
const OUT_DIR = path.join(root, 'design', 'audio');

function apiKey() {
  if (process.env.TYPECAST_API_KEY) return process.env.TYPECAST_API_KEY.trim();
  const env = path.join(root, '.env');
  if (fs.existsSync(env)) {
    const m = fs.readFileSync(env, 'utf8').match(/^TYPECAST_API_KEY=(.+)$/m);
    if (m) return m[1].trim();
  }
  throw new Error('TYPECAST_API_KEY is not set (environment or .env)');
}

async function call(method, url, body) {
  const res = await fetch(API + url, {
    method,
    headers: { 'X-API-KEY': apiKey(), 'User-Agent': USER_AGENT, ...(body ? { 'Content-Type': 'application/json' } : {}) },
    body: body ? JSON.stringify(body) : undefined
  });
  if (!res.ok) {
    const text = await res.text();
    if (text.includes('UNUSUAL_ACTIVITY_DETECTED')) {
      // Free-account abuse protection. Retrying can get the account suspended — stop and let the owner resolve it.
      throw new Error(`Typecast flagged unusual activity on this account. Stop retrying; check the account at https://studio.typecast.ai/developers/api or contact Typecast support.\n${text}`);
    }
    const hint = { 401: 'invalid API key', 402: 'not enough credits', 403: 'key not allowed (old Starter key or dormant account?)', 404: 'voice/model not found', 429: 'rate limited' }[res.status] || '';
    throw new Error(`${method} ${url} -> ${res.status} ${hint} ${text.slice(0, 300)}`);
  }
  return res;
}

// Card list comes from the prototype's S('category','한국어',pron,'roman',...) rows — the single source of truth for now.
function cards() {
  const src = fs.readFileSync(path.join(root, 'design', 'prototype.html'), 'utf8');
  return [...src.matchAll(/^S\('(\w+)','([^']+)',(?:'[^']*'|null),'([^']+)'/gm)]
    .map(m => ({ id: m[3].replace(/ /g, '-'), text: m[2] }));
}

async function findVoice(name) {
  const voices = await (await call('GET', `/v3/voices?model=${MODEL}`)).json();
  const list = Array.isArray(voices) ? voices : voices.voices || [];
  return list.filter(v => JSON.stringify(v).includes(name));
}

async function generate(ids) {
  const [voice] = await findVoice(VOICE_NAME);
  if (!voice) throw new Error(`voice "${VOICE_NAME}" not found for ${MODEL}`);
  console.log(`voice: ${VOICE_NAME} (${voice.voice_id})`);
  fs.mkdirSync(OUT_DIR, { recursive: true });
  const todo = cards().filter(c => ids.length ? ids.includes(c.id) : !fs.existsSync(path.join(OUT_DIR, c.id + '.mp3')));
  for (const c of todo) {
    const res = await call('POST', '/v1/text-to-speech', {
      model: MODEL,
      voice_id: voice.voice_id,
      text: c.text,
      language: 'kor',
      output: { audio_format: 'mp3' }
    });
    fs.writeFileSync(path.join(OUT_DIR, c.id + '.mp3'), Buffer.from(await res.arrayBuffer()));
    console.log(`ok  ${c.id}  ${c.text}`);
    await new Promise(r => setTimeout(r, 3000)); // stay well under free-plan limits
  }
  console.log(`done: ${todo.length} file(s) in design/audio/`);
}

(async () => {
  const [cmd, ...args] = process.argv.slice(2);
  try {
    if (cmd === 'voices') {
      for (const v of await findVoice(args[0] || VOICE_NAME)) console.log(JSON.stringify(v));
    } else if (cmd === 'credits') {
      console.log(JSON.stringify(await (await call('GET', '/v1/users/me/subscription')).json(), null, 2));
    } else if (cmd === 'generate') {
      await generate(args);
    } else {
      console.log('usage: node tools/tts/typecast.js voices [name] | credits | generate [ids...]');
    }
  } catch (e) {
    console.error('Error:', e.message);
    process.exitCode = 1;
  }
})();
