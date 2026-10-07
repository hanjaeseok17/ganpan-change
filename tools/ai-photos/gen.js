// Generates raw AI scene photos (sign left blank) with FLUX.1-schnell.
// The exact Hangul is added afterwards by compose.html, because image models misspell Korean.
//
//   node tools/ai-photos/gen.js                    # every card in prompts.json without a raw image yet
//   node tools/ai-photos/gen.js sikdang ...        # only these ids (overwrites)
//   node tools/ai-photos/gen.js --horde [ids...]   # use AI Horde instead of Hugging Face
//
// Providers (both free):
//   Hugging Face Space (default) — fast, but anonymous use gets only a couple of images per day.
//     A free account's read token raises the limit:  PowerShell  $env:HF_TOKEN = "hf_..."
//   AI Horde (--horde) — community GPUs, no daily cap, anonymous; images wait in a queue (~1–5 min each).
const fs = require('fs');
const path = require('path');

const dir = __dirname;
const rawDir = path.join(dir, 'raw');
const items = JSON.parse(fs.readFileSync(path.join(dir, 'prompts.json'), 'utf8'));
const args = process.argv.slice(2);
const useHorde = args.includes('--horde');
const only = args.filter(a => !a.startsWith('--'));

const STYLE = 'Realistic smartphone photo, natural light, real textures and slight imperfections, not an illustration, not a 3D render. No readable text or letters anywhere in the image, no people\'s faces, no logos, no license plates.';
const promptFor = item => `${item.scene} ${item.sign} The sign face is completely blank with no letters, facing the camera, clearly visible. ${STYLE}`;
const sleep = ms => new Promise(r => setTimeout(r, ms));

async function save(item, url) {
  const file = await fetch(url);
  if (!file.ok) throw new Error(`download ${file.status}`);
  const ext = path.extname(new URL(url).pathname) || '.webp';
  for (const old of fs.readdirSync(rawDir)) if (path.parse(old).name === item.id) fs.unlinkSync(path.join(rawDir, old));
  const target = path.join(rawDir, item.id + ext);
  fs.writeFileSync(target, Buffer.from(await file.arrayBuffer()));
  return target;
}

// --- Hugging Face Space (gradio API) ---
const HF = 'https://black-forest-labs-flux-1-schnell.hf.space/gradio_api';
async function viaHuggingFace(item) {
  const auth = process.env.HF_TOKEN ? { Authorization: `Bearer ${process.env.HF_TOKEN}` } : {};
  const res = await fetch(`${HF}/call/infer`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...auth },
    body: JSON.stringify({ data: [promptFor(item), item.seed ?? 7, false, 768, 1024, 4] })
  });
  if (!res.ok) throw new Error(`request ${res.status}: ${await res.text()}`);
  const { event_id } = await res.json();
  const stream = await (await fetch(`${HF}/call/infer/${event_id}`, { headers: auth })).text();
  const events = [...stream.matchAll(/event: (\w+)\ndata: (.*)/g)];
  const last = events[events.length - 1];
  // The Space hides the reason ("data: null"); in practice this is the free GPU quota.
  if (last && last[1] === 'error' && last[2] === 'null') throw new Error('GPU quota exceeded');
  if (!last || last[1] !== 'complete') throw new Error(`generation failed: ${last ? last[2] : stream.slice(0, 200)}`);
  return save(item, JSON.parse(last[2])[0].url);
}

// --- AI Horde (anonymous key 0000000000) ---
const HORDE = 'https://aihorde.net/api/v2';
const HORDE_HEADERS = { apikey: '0000000000', 'Client-Agent': 'ganpan-change-tools:1.0:anonymous', 'Content-Type': 'application/json' };
let submitGate = Promise.resolve();
async function hordeSubmit(body) {
  // The Horde allows 2 submissions per second: serialize them and retry politely on rate limits.
  const turn = submitGate.then(() => sleep(1500));
  submitGate = turn;
  await turn;
  for (let attempt = 0; attempt < 5; attempt++) {
    const job = await (await fetch(`${HORDE}/generate/async`, { method: 'POST', headers: HORDE_HEADERS, body: JSON.stringify(body) })).json();
    if (job.id) return job;
    if (!/per 1 second|rate/i.test(job.message || '')) throw new Error(`horde request failed: ${JSON.stringify(job).slice(0, 200)}`);
    await sleep(3000 * (attempt + 1));
  }
  throw new Error('horde request kept hitting the rate limit');
}
async function viaHorde(item) {
  const job = await hordeSubmit({
    prompt: promptFor(item),
    params: { sampler_name: 'k_euler', cfg_scale: 1, steps: 4, width: 768, height: 1024, n: 1, seed: String(item.seed ?? 7) },
    models: ['Flux.1-Schnell fp8 (Compact)'],
    nsfw: false, censor_nsfw: true, r2: true
  });
  for (let i = 0; i < 120; i++) {           // up to ~20 minutes
    await sleep(10000);
    const check = await (await fetch(`${HORDE}/generate/check/${job.id}`, { headers: HORDE_HEADERS })).json();
    if (check.faulted) throw new Error('horde job faulted');
    if (check.done) {
      const status = await (await fetch(`${HORDE}/generate/status/${job.id}`, { headers: HORDE_HEADERS })).json();
      const gen = status.generations && status.generations[0];
      if (!gen || gen.censored) throw new Error('horde returned no usable image');
      return save(item, gen.img);
    }
  }
  throw new Error('horde timed out');
}

(async () => {
  fs.mkdirSync(rawDir, { recursive: true });
  const existing = new Set(fs.readdirSync(rawDir).map(f => path.parse(f).name));
  const todo = items.filter(i => only.length ? only.includes(i.id) : !existing.has(i.id));
  const run = async item => {
    try {
      console.log(`ok   ${item.id} -> ${path.relative(process.cwd(), await (useHorde ? viaHorde(item) : viaHuggingFace(item)))}`);
    } catch (e) {
      console.log(`FAIL ${item.id}: ${e.message}`);
      if (!useHorde && /quota/i.test(e.message)) throw e;
    }
  };
  try {
    if (useHorde) {
      // a few jobs in flight at once; the queue does the rest
      const queue = todo.slice();
      await Promise.all(Array.from({ length: 3 }, async () => { while (queue.length) await run(queue.shift()); }));
    } else {
      for (const item of todo) await run(item);
    }
  } catch (e) {
    console.log('Stopping: free GPU quota reached. Try --horde, or again later.');
  }
})();
