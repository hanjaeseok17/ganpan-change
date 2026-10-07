// In-page runner for the Gemini web app (gemini.google.com), pasted into the page by the coding agent.
// Sends each prompt in ONE chat (no new chats), waits for the generated image and downloads it
// as ganpan_<id>.png. Move the downloads into design/photos/ai/<id>.png afterwards.
//
//   window.__runGanpan([[id, prompt], ...])   start (queue: tools/ai-photos/gemini-queue.json)
//   window.__G                                progress {done, fail, cur, running}
//   window.__G.running = false                stop after the current image
window.__runGanpan = function (list) {
  const SUF = ' Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.';
  const G = window.__G = { done: [], fail: [], cur: null, running: true, startedAt: Date.now() };
  const sleep = ms => new Promise(r => setTimeout(r, ms));
  const blobImgs = () => [...document.querySelectorAll('img')].filter(i => i.src.startsWith('blob:') && i.complete && i.naturalWidth > 300);
  const btn = re => [...document.querySelectorAll('button')].find(b => re.test(b.getAttribute('aria-label') || ''));
  (async () => {
    let streak = 0;
    for (const [id, p] of list) {
      if (!G.running) break;
      G.cur = id;
      try {
        const seen = new Set(blobImgs().map(i => i.src));
        const ed = document.querySelector('rich-textarea .ql-editor');
        if (!ed) throw new Error('no editor');
        ed.focus(); ed.textContent = '이미지를 생성해 줘: ' + p + SUF;
        ed.dispatchEvent(new InputEvent('input', { bubbles: true }));
        await sleep(1000);
        const send = btn(/보내기|Send/);
        if (!send) throw new Error('no send button');
        send.click();
        let img = null; const t0 = Date.now();
        while (Date.now() - t0 < 180000) {
          await sleep(3000);
          const fresh = blobImgs().filter(i => !seen.has(i.src));
          if (fresh.length) { img = fresh[fresh.length - 1]; break; }
        }
        if (!img) { const r = [...document.querySelectorAll('model-response')].pop(); throw new Error('no image: ' + (r ? r.innerText : '').slice(0, 250)); }
        await sleep(1500);
        const c = document.createElement('canvas'); c.width = img.naturalWidth; c.height = img.naturalHeight; c.getContext('2d').drawImage(img, 0, 0);
        const blob = await new Promise(r => c.toBlob(r, 'image/png'));
        const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = 'ganpan_' + id + '.png';
        document.body.appendChild(a); a.click(); a.remove();
        G.done.push(id); streak = 0;
        await sleep(5000);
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
