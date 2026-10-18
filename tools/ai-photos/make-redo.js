// Builds tools/ai-photos/gemini-redo.json: new prompts for the food / shopping / hot-place photos
// that came out as the same old alley with only the sign text changed (user feedback 2026-10-18).
// Every card gets its own concrete scene, and the motifs that kept repeating are banned.
// Usage: node tools/ai-photos/make-redo.js
const fs = require('fs');
const path = require('path');

const NOT_SAME = ' Do not use a narrow old alley, red or green plastic stools, potted plants at the door, utility poles or tangled wires in front: this must look like a completely different place from any other photo.';
const RULES = (ko, n) => ` The main sign reads exactly "${ko}" in large, correctly spelled Hangul (${n} syllables, nothing else on the sign). No English, no other readable words, no people anywhere in the scene (inside or outside, not even far away), no license plates, no real brand logos.`;
const P = (id, ko, scene) => [id, 'Photorealistic smartphone photo: ' + scene + RULES(ko, [...ko.replace(/ /g, '')].length) + NOT_SAME];

// Food cards are interleaved with the others so they finish first if Gemini's daily limit hits,
// and so two similar shop fronts never come back to back.
const list = [
  P('sikdang', '식당', 'a bright modern Korean restaurant on the ground floor of a new glass-and-stone office building in Gangnam at lunchtime; a wide clean sidewalk with young street trees; a long horizontal lightbox sign over the entrance; neat wooden tables visible through floor-to-ceiling windows.'),
  P('noraebang', '노래방', 'a karaoke place on the second floor of a sleek modern commercial building in Hongdae at night; the sign is a bright pink-and-blue neon lightbox on the facade, seen from across a wide pedestrian street.'),
  P('matjip', '맛집', 'a trendy restaurant in Seongsu-dong with a minimalist exposed-concrete and black-steel facade; the sign is made of black metal letters mounted on the concrete wall; a wooden waiting bench outside; late afternoon light.'),
  P('myeonsejeom', '면세점', 'the grand entrance of a duty-free shop inside a large modern luxury building, polished dark marble wall with gold metal letters for the sign, revolving glass doors, bright daytime plaza in front.'),
  P('bunsik', '분식', 'a small Korean snack bar inside a brand-new shopping arcade near a university; bright yellow sign over a counter; a steel tray of red tteokbokki and gimbap rolls in a glass display; clean white tiles and bright LED lights.'),
  P('koinnoraebang', '코인노래방', 'the entrance of a coin karaoke inside a modern indoor shopping mall corridor; a colorful LED sign over a glass entrance; rows of small booths with purple and cyan lights visible inside; shiny floor.'),
  P('gogitjip', '고깃집', 'a Korean barbecue restaurant at night on a modern commercial street; a warm wooden-look sign; through the big window you can see round grill tables with silver exhaust hoods and sizzling meat, no diners.'),
  P('hwajangpum', '화장품', 'a modern Korean cosmetics shop on a wide shopping street in Myeongdong, white and pastel-pink facade with a clean white sign, glass front showing neat shelves of skincare bottles; sunny daytime.'),
  P('chikin', '치킨', 'a Korean fried chicken and beer restaurant on the corner of a new building at night; a glowing red sign; a small outdoor terrace with metal tables, a plate of golden fried chicken and a glass of beer on one table.'),
  P('bangtalchul', '방탈출', 'the entrance of an escape-room venue down a few steps in a modern building; a dark mysterious facade with an old wooden door, a big brass keyhole decoration and dramatic spotlights; the sign hangs above in glowing amber letters.'),
  P('kape', '카페', 'a minimalist white café in Yeonnam-dong in soft morning light; small black wall-mounted sign; big arched window showing an espresso machine and pale wood counter; a single white chair and table outside.'),
  P('baekhwajeom', '백화점', 'a huge modern department store building seen from a wide plaza; a curved glass facade several stories tall with the sign in giant illuminated letters near the top; blue sky.'),
  P('ppangjip', '빵집', 'a cozy modern bakery in a new apartment-complex shopping street; cream-colored awning, the sign above it; the front window is full of croissants, baguettes and cream buns on wooden shelves; early morning.'),
  P('selpeu-sajingwan', '셀프 사진관', 'a self photo studio in a trendy modern shopping street; bright pastel-pink interior with photo booths and ring lights visible through the glass front; white sign with pink letters above the door.'),
  P('gukbap', '국밥', 'a clean, newly opened gukbap restaurant on the ground floor of a modern building on a rainy evening; a white sign with black letters; through the window a big steaming stainless-steel pot and a bowl of soup with rice on the counter.'),
  P('manhwakape', '만화카페', 'a comic-book café on the upper floor of a modern building; view from the street of its own glass-walled stairway entrance; inside, tall shelves of colorful comic books and cozy cubby seats; yellow sign above the entrance.'),
  P('hoetjip', '횟집', 'a modern raw-fish restaurant on a seaside street in Korea; big clear water tanks with live fish and crabs along the front; a blue sign above; the sea and a harbor visible in the background; sunny day.'),
  P('yasijang', '야시장', 'an outdoor night market by the Han River in Seoul; rows of modern food trucks and white tents under strings of warm lights; a large arch sign over the entrance; the river and city lights behind.'),
  P('angyeongjeom', '안경점', 'a sleek modern eyewear shop in a new glass building; white walls lined with rows of glasses frames on lit shelves, visible through a spotless glass front; clean white sign with dark blue letters.'),
  P('jjimjilbang', '찜질방', 'a large modern Korean spa building at dusk; a big sign on the facade with a steam symbol; warm light from the lobby, wide steps and a parking lot in front.'),
  P('pyeonuijeom', '편의점', 'a 24-hour convenience store on a corner of a modern residential street at night; bright white interior full of snacks and drinks seen through the glass; a few clean outdoor tables with parasols; generic sign, no brand.'),
  P('rupeutap', '루프탑', 'a rooftop bar terrace at sunset with the Seoul skyline and a mountain in the distance; outdoor sofas and string lights; a wooden sign with the word on the rooftop railing.'),
  P('jeonmangdae', '전망대', 'the outdoor observation deck at the top of a tall tower in Seoul, glass railings and a panorama of the whole city below; the sign hangs above the viewing area; clear blue sky.'),
  P('hanongmaeul', '한옥마을', 'the entrance to a traditional hanok village in Seoul; a large natural stone monument carved with the words, behind it rows of beautiful tiled hanok roofs and stone walls on a gentle slope; clear autumn day.'),
  P('bangmulgwan', '박물관', 'a large modern museum building with a wide stone plaza and a reflecting pool; the sign is carved into a long stone wall in front of the entrance; bright clear day.'),
];

fs.writeFileSync(path.join(__dirname, 'gemini-redo.json'), JSON.stringify(list, null, 1));
console.log(list.length + ' prompts');
