// In-page runner for the Gemini web app (gemini.google.com), pasted into the page by the coding agent.
//
// - Sends every prompt in ONE chat (never opens a new chat).
// - Keeps each generated image in the page's IndexedDB (no per-file download dialog).
//   Gemini's CSP blocks fetch/script/iframe to localhost, so images leave the page only as a download.
// - At the end, __ganpanZip('ganpan-photos.zip') downloads everything as ONE zip (one save dialog);
//   unzip it into design/photos/ai/.
//
//   __runGanpan(list)          start; list = [[cardId, prompt], ...] (tools/ai-photos/gemini-queue.json)
//                              the list is also kept in localStorage 'ganpanQueue' for restarts:
//                              __runGanpan(JSON.parse(localStorage.ganpanQueue))
//   __G                        progress {done, fail, cur, running}; __G.running = false stops after the current image
//   __idbAll()                 [[cardId, Blob], ...] stored so far (survives page reloads)
//   __ganpanZip(name)          one zip download of all stored images
//
// Pitfall fixed: match the send button by its exact label "메시지 보내기" — "공유 및 내보내기"
// (share & export) also contains "보내기" and opens a menu instead of sending.

window.__idb = () => new Promise((res, rej) => { const r = indexedDB.open('ganpan', 1); r.onupgradeneeded = () => r.result.createObjectStore('imgs'); r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error); });
window.__idbPut = async (id, blob) => { const db = await __idb(); await new Promise((res, rej) => { const tx = db.transaction('imgs', 'readwrite'); tx.objectStore('imgs').put(blob, id); tx.oncomplete = res; tx.onerror = () => rej(tx.error); }); };
window.__idbAll = async () => { const db = await __idb(); return new Promise((res, rej) => { const out = []; const cur = db.transaction('imgs').objectStore('imgs').openCursor(); cur.onsuccess = () => { const c = cur.result; if (c) { out.push([c.key, c.value]); c.continue(); } else res(out); }; cur.onerror = () => rej(cur.error); }); };

window.__ganpanZip = async (name = 'ganpan-photos.zip') => {
  const T = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? (c >>> 1) ^ 0xEDB88320 : c >>> 1; T[n] = c >>> 0; }
  const crc = b => { let c = 0xFFFFFFFF; for (let i = 0; i < b.length; i++) c = T[(c ^ b[i]) & 0xFF] ^ (c >>> 8); return (c ^ 0xFFFFFFFF) >>> 0; };
  const enc = new TextEncoder(), parts = [], central = []; let off = 0;
  for (const [id, blob] of await __idbAll()) {
    const data = new Uint8Array(await blob.arrayBuffer()), fn = enc.encode(id + '.png'), c = crc(data);
    const lh = new DataView(new ArrayBuffer(30)); lh.setUint32(0, 0x04034b50, true); lh.setUint16(4, 20, true); lh.setUint32(14, c, true); lh.setUint32(18, data.length, true); lh.setUint32(22, data.length, true); lh.setUint16(26, fn.length, true);
    const ch = new DataView(new ArrayBuffer(46)); ch.setUint32(0, 0x02014b50, true); ch.setUint16(4, 20, true); ch.setUint16(6, 20, true); ch.setUint32(16, c, true); ch.setUint32(20, data.length, true); ch.setUint32(24, data.length, true); ch.setUint16(28, fn.length, true); ch.setUint32(42, off, true);
    parts.push(lh.buffer, fn, data); central.push(ch.buffer, fn); off += 30 + fn.length + data.length;
  }
  const csize = central.reduce((s, x) => s + x.byteLength, 0), count = central.length / 2;
  const end = new DataView(new ArrayBuffer(22)); end.setUint32(0, 0x06054b50, true); end.setUint16(8, count, true); end.setUint16(10, count, true); end.setUint32(12, csize, true); end.setUint32(16, off, true);
  const zip = new Blob([...parts, ...central, end.buffer], { type: 'application/zip' });
  const a = document.createElement('a'); a.href = URL.createObjectURL(zip); a.download = name; document.body.appendChild(a); a.click(); a.remove();
  return count + ' files, ' + Math.round(zip.size / 1e6) + ' MB';
};

window.__runGanpan = function (list) {
  localStorage.setItem('ganpanQueue', JSON.stringify(list));
  // Candid tourist snapshot look (reference: real phone photos of 약국 / 나가는 곳 / 호떡 signs).
  // Traditional places keep a historic look; everything else must be a modern, well-kept 2020s building
  // (the user found glasses shops, subway entrances etc. looking too old and run-down).
  const TRAD = new Set(['gyeongbokgung', 'changdeokgung', 'insadong', 'hanongmaeul', 'jeontongsijang', 'gwangjangsijang', 'pojangmacha', 'maepyoso', 'dongdaemun']);
  const SUF_MODERN = ' Candid eye-level snapshot taken on a phone by a tourist in present-day Seoul: the building is modern, clean and recently built (2020s), well maintained, with new materials such as glass, metal panels, clean stone or tiles and bright LED lighting; tidy, contemporary street. Not old, run-down, dirty or weathered. Slightly off-center framing, natural light, realistic colors, like an unedited phone photo. The sign is mounted on the actual building or structure and is the clearest, largest text in the photo; any other text stays small and out of focus. Not an illustration, not a 3D render. Vertical 3:4.';
  const SUF_TRAD = ' Candid eye-level snapshot taken on a phone by a tourist on a real Seoul street: slightly off-center framing, real details, natural light, realistic colors and slight phone-camera grain, like an unedited photo posted online. The sign is mounted on the actual building or structure and is the clearest, largest text in the photo; any other text stays small and out of focus. Not an illustration, not a 3D render, not overly clean or staged. Vertical 3:4.';
  // Each request also gets its own light/angle so consecutive photos don't look alike.
  const VARY = [
    ' Scene: bright sunny late morning, shot from across the street.',
    ' Scene: soft overcast afternoon, close three-quarter view from the left.',
    ' Scene: warm golden-hour evening light, low angle looking slightly up.',
    ' Scene: blue hour just after sunset with the lights on, straight-on view.',
    ' Scene: clear midday, wider shot that shows the surroundings.',
    ' Scene: fresh morning after rain, wet reflective pavement, view from the right.',
  ].map(v => v + ' If the description above already fixes the time of day or puts the scene indoors, keep that and only take the camera angle from here.');
  const G = window.__G = { done: [], fail: [], cur: null, running: true, startedAt: Date.now() };
  const sleep = ms => new Promise(r => setTimeout(r, ms));
  const blobImgs = () => [...document.querySelectorAll('img')].filter(i => i.src.startsWith('blob:') && i.complete && i.naturalWidth > 300);
  const sendBtn = () => [...document.querySelectorAll('button')].find(b => /^(메시지 보내기|Send message)$/.test(b.getAttribute('aria-label') || ''));
  (async () => {
    let streak = 0;
    for (const [n, [id, p]] of list.entries()) {
      if (!G.running) break;
      if ((await __idbAll()).some(x => x[0] === id)) continue;
      G.cur = id;
      try {
        document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
        document.querySelector('.cdk-overlay-backdrop')?.click();
        const seen = new Set(blobImgs().map(i => i.src));
        const ed = document.querySelector('rich-textarea .ql-editor');
        if (!ed) throw new Error('no editor');
        // In one long chat Gemini tends to edit the previous image (same scene, only the sign changes),
        // so every request explicitly asks for a brand-new, unrelated photo.
        ed.focus(); ed.textContent = '이미지를 생성해 줘. 이 대화의 이전 이미지들과 전혀 관련 없는 완전히 새로운 사진을 처음부터 만들어 줘. 이전 사진을 수정하거나 재사용하지 말고, 장소·건물·구도·카메라 각도·조명·시간대를 모두 다르게 해 줘. 간판 글자만 바꾼 비슷한 사진은 안 돼: ' + p + (TRAD.has(id) ? SUF_TRAD : SUF_MODERN) + VARY[n % VARY.length];
        ed.dispatchEvent(new InputEvent('input', { bubbles: true }));
        await sleep(1200);
        const send = sendBtn();
        if (!send) throw new Error('no send button');
        send.click();
        let img = null; const t0 = Date.now();
        while (Date.now() - t0 < 300000) {           // images can take 2–4 minutes
          await sleep(3000);
          const fresh = blobImgs().filter(i => !seen.has(i.src));
          if (fresh.length) { img = fresh[fresh.length - 1]; break; }
        }
        if (!img) { const r = [...document.querySelectorAll('model-response')].pop(); throw new Error('no image: ' + (r ? r.innerText : '').slice(0, 250)); }
        await sleep(1500);
        const c = document.createElement('canvas'); c.width = img.naturalWidth; c.height = img.naturalHeight; c.getContext('2d').drawImage(img, 0, 0);
        await __idbPut(id, await new Promise(r => c.toBlob(r, 'image/png')));
        G.done.push(id); streak = 0;
        await sleep(4000);
      } catch (e) {
        G.fail.push([id, String(e.message).slice(0, 300)]);
        if (++streak >= 3) { G.stopReason = '3 failures in a row (daily limit?)'; break; }
        await sleep(8000);
      }
    }
    G.running = false; G.cur = null; G.endedAt = Date.now();
  })();
  return 'started ' + list.length;
};
