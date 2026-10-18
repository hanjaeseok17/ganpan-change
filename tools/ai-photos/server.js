// Local server for the design tools.
//   node tools/ai-photos/server.js [port]
// Serves the repo root as static files and accepts composed photos from compose.html:
//   POST /api/save?id=<card id>   body = PNG bytes  ->  design/photos/ai/<id>.png
// and reads sign text for the prototype's photo-translate screen with the Windows OCR engine:
//   POST /api/ocr                 body = PNG/JPEG bytes  ->  {"lines":["..."]}  (tools/ocr/win-ocr.ps1)
const http = require('http');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFile } = require('child_process');

const root = path.resolve(__dirname, '..', '..');
const outDir = path.join(root, 'design', 'photos', 'ai');
const port = +process.argv[2] || 5173;
const types = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.webp': 'image/webp', '.svg': 'image/svg+xml', '.md': 'text/plain; charset=utf-8' };

// Pages on other sites (e.g. an AI image tool open in the browser) may hand images to /api/save.
const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
  'Access-Control-Allow-Headers': 'Content-Type',
  'Access-Control-Allow-Private-Network': 'true'
};

// Pages whose CSP blocks fetch() to localhost (e.g. gemini.google.com) can still load scripts,
// so they hand over a PNG as base64url pieces through <script src> GETs:
//   GET /api/chunk?id=<card id>&i=<n>&n=<total>&d=<base64url>  ->  design/photos/ai/<id>.png when complete
// The response is a script that calls window.__ganpanAck(id, i, saved) in the page.
const pending = new Map();
function handleChunk(url, res) {
  const id = url.searchParams.get('id') || '';
  const i = +url.searchParams.get('i'), n = +url.searchParams.get('n');
  const ack = (saved, err) => {
    res.writeHead(200, { 'Content-Type': 'text/javascript', 'Cache-Control': 'no-store' });
    res.end(`window.__ganpanAck&&window.__ganpanAck(${JSON.stringify(id)},${i},${JSON.stringify(saved || '')},${JSON.stringify(err || '')});`);
  };
  if (!/^[a-z0-9-]+$/.test(id) || !(n > 0) || !(i >= 0 && i < n)) return ack('', 'bad request');
  const parts = pending.get(id) || Array(n).fill(null);
  parts[i] = url.searchParams.get('d') || '';
  pending.set(id, parts);
  if (parts.some(p => p === null)) return ack('');
  pending.delete(id);
  const body = Buffer.from(parts.join(''), 'base64url');
  if (body.length < 8 || body.readUInt32BE(0) !== 0x89504e47) return ack('', 'not a PNG');
  fs.mkdirSync(outDir, { recursive: true });
  fs.writeFileSync(path.join(outDir, id + '.png'), body);
  console.log(`saved ${id} (${body.length} bytes)`);
  ack(`design/photos/ai/${id}.png`);
}

function handleOcr(req, res) {
  const chunks = []; let size = 0;
  const reply = (code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json; charset=utf-8', ...CORS }); res.end(JSON.stringify(obj)); };
  req.on('data', c => { size += c.length; if (size <= 20e6) chunks.push(c); });
  req.on('end', () => {
    const body = Buffer.concat(chunks);
    const png = body.length > 8 && body.readUInt32BE(0) === 0x89504e47, jpg = body.length > 3 && body[0] === 0xff && body[1] === 0xd8;
    if (size > 20e6 || (!png && !jpg)) return reply(400, { error: 'send a PNG or JPEG under 20 MB' });
    const tmp = path.join(os.tmpdir(), `ganpan-ocr-in-${Date.now()}-${Math.random().toString(36).slice(2)}.${png ? 'png' : 'jpg'}`);
    fs.writeFileSync(tmp, body);
    execFile('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', path.join(root, 'tools', 'ocr', 'win-ocr.ps1'), tmp],
      { timeout: 30000, windowsHide: true, maxBuffer: 1 << 20 }, (err, stdout) => {
        fs.unlink(tmp, () => {});
        if (err) return reply(500, { error: String(err.message).slice(0, 300) });
        try { reply(200, JSON.parse(stdout)); } catch { reply(500, { error: 'bad OCR output' }); }
      });
  });
}

http.createServer({ maxHeaderSize: 4 * 1024 * 1024 }, (req, res) => {
  const url = new URL(req.url, 'http://localhost');
  if (req.method === 'GET' && url.pathname === '/api/chunk') return handleChunk(url, res);
  if ((url.pathname === '/api/save' || url.pathname === '/api/ocr') && req.method === 'OPTIONS') { res.writeHead(204, CORS); return res.end(); }
  if (req.method === 'POST' && url.pathname === '/api/ocr') return handleOcr(req, res);
  if (req.method === 'POST' && url.pathname === '/api/save') {
    const id = url.searchParams.get('id') || '';
    if (!/^[a-z0-9-]+$/.test(id)) { res.writeHead(400, CORS); return res.end('bad id'); }
    const chunks = [];
    req.on('data', c => chunks.push(c));
    req.on('end', () => {
      const body = Buffer.concat(chunks);
      if (body.length < 8 || body.readUInt32BE(0) !== 0x89504e47) { res.writeHead(400, CORS); return res.end('not a PNG'); }
      fs.mkdirSync(outDir, { recursive: true });
      fs.writeFileSync(path.join(outDir, id + '.png'), body);
      res.writeHead(200, { 'Content-Type': 'application/json', ...CORS });
      res.end(JSON.stringify({ saved: `design/photos/ai/${id}.png`, bytes: body.length }));
    });
    return;
  }
  let p = decodeURIComponent(url.pathname);
  if (p === '/') p = '/design/prototype.html';
  const file = path.join(root, path.normalize(p));
  if (!file.startsWith(root)) { res.writeHead(403); return res.end(); }
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); return res.end('Not found'); }
    res.writeHead(200, { 'Content-Type': types[path.extname(file).toLowerCase()] || 'application/octet-stream', 'Cache-Control': 'no-store' });
    res.end(data);
  });
}).listen(port, '127.0.0.1', () => console.log(`http://localhost:${port}  (root: ${root})`));
