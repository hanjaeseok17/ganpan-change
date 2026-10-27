#!/usr/bin/env node
/*
 * Builds the app's card data from the prototype, so nothing is copied by hand
 * (docs/IMPLEMENTATION_DESIGN.md §7.5).
 *
 *   in : design/prototype3.html  (CATS, SIGNS, NOTE_KO, CAT_KO, GLOSS)
 *        design/i18n.js          (langs, cats, cards, gloss for es / ja / zh)
 *   out: app/src/main/assets/content/signs.json
 *        app/src/main/assets/content/languages.json
 *        app/src/main/assets/content/i18n/<tag>.json   (en, ko, es, ja, zh-CN)
 *
 * Usage: node tools/export/export-content.js
 * Then run the app's ContentIntegrityTest (./gradlew :app:testDebugUnitTest).
 */
'use strict';
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..', '..');
const out = path.join(root, 'app', 'src', 'main', 'assets', 'content');

// ---- read the prototype's data -------------------------------------------------------------
const html = fs.readFileSync(path.join(root, 'design', 'prototype3.html'), 'utf8');
function slice(start, end) {
  const a = html.indexOf(start);
  const b = html.indexOf(end, a);
  if (a < 0 || b < 0) throw new Error(`prototype3.html: cannot find "${start}"`);
  return html.slice(a, b);
}
const dataCode = slice('const CATS=[', 'const KEY=');                 // CATS, SIGNS, S, H, V, P, K
const noteKoCode = slice('const CAT_KO=', '\n/* ===== Helpers');      // CAT_KO, NOTE_KO
const glossCode = slice('const GLOSS={', '\n// glossary word in the UI language');
const brandCode = slice('const BRANDS=[', '\nfunction brandHits(');            // chain brands -> card (photo translate)
const proto = new Function(`${dataCode}\n${noteKoCode}\n${glossCode}\n${brandCode}\nreturn {CATS, SIGNS, CAT_KO, NOTE_KO, GLOSS, BRANDS};`)();

global.window = {};
require(path.join(root, 'design', 'i18n.js'));
const L10N = global.window.GANPAN_I18N;

// ---- decisions that the prototype data does not carry (docs/IMPLEMENTATION_DESIGN.md §12) ----
/** Prototype language codes → BCP-47 tags used by the app. */
const TAG = { ko: 'ko', en: 'en', es: 'es', ja: 'ja', zh: 'zh-CN' };
/** Glossary word order: es puts the word first ("Mercado Gwangyang"). */
const GLOSS_PATTERN = { en: '{name} {word}', ko: '{name} {word}', es: '{word} {name}', ja: '{name} {word}', zh: '{name} {word}' };
/** Korean UI shows English meanings (the meaning in Korean would give the answer away, §8.4). */
const MEANING_FROM = { ko: 'en' };

// ---- signs.json ----------------------------------------------------------------------------
const STYLE_TYPE = { storefront: 'storefront', vertical: 'vertical', public: 'public', sticker: 'sticker' };
function style(st) {
  const s = { type: STYLE_TYPE[st.t], background: st.bg, foreground: st.fg };
  if (!s.type) throw new Error(`unknown style ${st.t}`);
  if (st.bd) s.border = st.bd;
  if (st.icon) s.icon = st.icon;
  if (st.shape) s.shape = st.shape;
  if (st.sub) s.subText = st.sub;
  return s;
}
const signs = {
  version: 1,
  categories: proto.CATS.map((c, i) => ({ id: c.id, order: i + 1 })),
  signs: proto.SIGNS.map((s) => ({
    id: s.id,
    korean: s.korean,
    pronunciation: s.pron || null,
    romanization: s.roman,
    category: s.category,
    loanword: s.loan ? { word: s.loan, language: s.loanLang || 'en' } : null,   // prototype3 LOAN_LANG
    style: style(s.style),
    photoFocus: s.focus || null,
  })),
  // GS25 / 스타벅스 -> the card that says what kind of shop it is (photo translate)
  brands: proto.BRANDS.map((b) => ({ name: b.name, sign: b.sign, aliases: b.aliases })),
};

// ---- languages.json ------------------------------------------------------------------------
const languages = L10N.langs.map(([code, nativeName, englishName]) => {
  const lang = { tag: TAG[code], nativeName, englishName };
  if (MEANING_FROM[code]) lang.meaningFrom = MEANING_FROM[code];
  return lang;
});

// ---- i18n/<tag>.json -----------------------------------------------------------------------
const glossIndex = { es: 0, ja: 1, zh: 2 };
function pack(code) {
  const categories = {};
  const signTexts = {};
  const words = {};
  for (const c of proto.CATS) {
    categories[c.id] = code === 'en' ? c.title : code === 'ko' ? proto.CAT_KO[c.id] : L10N.cats[code][c.id];
  }
  for (const s of proto.SIGNS) {
    if (code === 'en') signTexts[s.id] = { meaning: s.meaning, note: s.note };
    else if (code === 'ko') signTexts[s.id] = { note: proto.NOTE_KO[s.id] };
    else {
      const [meaning, note] = L10N.cards[code][s.id];
      signTexts[s.id] = { meaning, note };
    }
  }
  for (const k of Object.keys(proto.GLOSS)) {
    // Korean UI uses the English glossary, like the prototype does.
    words[k] = code in glossIndex ? L10N.gloss[k][glossIndex[code]] : proto.GLOSS[k];
  }
  return { tag: TAG[code], categories, signs: signTexts, gloss: { pattern: GLOSS_PATTERN[code], words } };
}

// ---- write ---------------------------------------------------------------------------------
function write(file, data) {
  const p = path.join(out, file);
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, JSON.stringify(data, null, 2) + '\n');
  console.log(`wrote ${path.relative(root, p)}`);
}
write('signs.json', signs);
write('languages.json', languages);
for (const code of ['en', 'ko', 'es', 'ja', 'zh']) write(`i18n/${TAG[code]}.json`, pack(code));
console.log(`${signs.signs.length} signs, ${signs.categories.length} categories, ${languages.length} languages`);
