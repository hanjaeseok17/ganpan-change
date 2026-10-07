// Local server for the design tools.
//   node tools/ai-photos/server.js [port]
// Serves the repo root as static files and accepts composed photos from compose.html:
//   POST /api/save?id=<card id>   body = PNG bytes  ->  design/photos/ai/<id>.png
const http = require('http');
const fs = require('fs');
const path = require('path');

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

http.createServer((req, res) => {
  const url = new URL(req.url, 'http://localhost');
  if (url.pathname === '/api/save' && req.method === 'OPTIONS') { res.writeHead(204, CORS); return res.end(); }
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
