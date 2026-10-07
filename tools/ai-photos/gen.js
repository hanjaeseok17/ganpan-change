// Generates raw AI scene photos (sign left blank) with FLUX.1-schnell on Hugging Face.
// The exact Hangul is added afterwards by compose.html, because image models misspell Korean.
//
//   node tools/ai-photos/gen.js              # every card in prompts.json without a raw image yet
//   node tools/ai-photos/gen.js sikdang ...  # only these ids (overwrites)
//
// Anonymous use gets only a couple of images per day. With a free Hugging Face account,
// create a read token and set it before running (the script never stores it):
//   PowerShell:  $env:HF_TOKEN = "hf_..."
const fs = require('fs');
const path = require('path');

const API = 'https://black-forest-labs-flux-1-schnell.hf.space/gradio_api';
const dir = __dirname;
const rawDir = path.join(dir, 'raw');
const items = JSON.parse(fs.readFileSync(path.join(dir, 'prompts.json'), 'utf8'));
const only = process.argv.slice(2);

const STYLE = 'Realistic smartphone photo, natural light, real textures and slight imperfections, not an illustration, not a 3D render. No readable text or letters anywhere in the image, no people\'s faces, no logos, no license plates.';

async function generate(item) {
  const prompt = `${item.scene} ${item.sign} The sign face is completely blank with no letters, facing the camera, clearly visible. ${STYLE}`;
  const auth = process.env.HF_TOKEN ? { Authorization: `Bearer ${process.env.HF_TOKEN}` } : {};
  const res = await fetch(`${API}/call/infer`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...auth },
    body: JSON.stringify({ data: [prompt, item.seed ?? 7, false, 768, 1024, 4] })
  });
  if (!res.ok) throw new Error(`request ${res.status}: ${await res.text()}`);
  const { event_id } = await res.json();
  const stream = await (await fetch(`${API}/call/infer/${event_id}`, { headers: auth })).text();
  const events = [...stream.matchAll(/event: (\w+)\ndata: (.*)/g)];
  const last = events[events.length - 1];
  // The Space hides the reason ("data: null"); in practice this is the free GPU quota.
  if (last && last[1] === 'error' && last[2] === 'null') throw new Error('GPU quota exceeded');
  if (!last || last[1] !== 'complete') throw new Error(`generation failed: ${last ? last[2] : stream.slice(0, 200)}`);
  const image = JSON.parse(last[2])[0];
  const file = await fetch(image.url);
  if (!file.ok) throw new Error(`download ${file.status}`);
  const ext = path.extname(new URL(image.url).pathname) || '.webp';
  const target = path.join(rawDir, item.id + ext);
  fs.writeFileSync(target, Buffer.from(await file.arrayBuffer()));
  return target;
}

(async () => {
  fs.mkdirSync(rawDir, { recursive: true });
  const existing = new Set(fs.readdirSync(rawDir).map(f => path.parse(f).name));
  const todo = items.filter(i => only.length ? only.includes(i.id) : !existing.has(i.id));
  for (const item of todo) {
    try {
      console.log(`ok   ${item.id} -> ${path.relative(process.cwd(), await generate(item))}`);
    } catch (e) {
      console.log(`FAIL ${item.id}: ${e.message}`);
      if (/quota|exceeded|GPU/i.test(e.message)) { console.log('Stopping: free GPU quota reached. Try again later.'); break; }
    }
  }
})();
