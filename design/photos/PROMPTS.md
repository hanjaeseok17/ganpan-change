# AI 간판 사진 프롬프트 (임시 사진용)

카드 60장에 넣을 **AI 임시 사진**을 만드는 프롬프트입니다. 직접 찍은 실제 사진이 생기면 그 카드는 자동으로 실제 사진이 우선 표시됩니다(요구사항 §6.4).

## 사용 방법

1. **ChatGPT**(이미지 생성) 또는 **Gemini**를 엽니다. 둘 다 한글을 비교적 정확하게 그립니다.
2. 아래에서 카드의 프롬프트를 복사해 붙여 넣고 이미지를 만듭니다.
3. **검수**합니다. 하나라도 틀리면 다시 만듭니다.
   - [ ] 간판 글자가 카드 단어와 **한 글자도 다르지 않다** (AI가 가장 자주 틀리는 부분)
   - [ ] 간판에 영어가 없다
   - [ ] 사람 얼굴·차량 번호판이 보이지 않는다
   - [ ] 실존 브랜드 로고가 없다
   - [ ] 세로 사진이다
4. 글자가 틀렸으면 이렇게 다시 요청합니다: `The sign text is wrong. Regenerate so the sign reads exactly "식당" in Hangul.`
5. 이미지를 내려받아 **파일 이름을 카드 ID로** 바꾸고 `design/photos/ai/` 폴더에 넣습니다.
   - 예: 식당 → `design/photos/ai/sikdang.png`
6. 프로토타입(`design/prototype.html`)을 새로 고침하면 바로 반영됩니다. 왼쪽 패널에 사진 개수가 표시됩니다.

## 실제 사진을 넣을 때

- 폴더: `design/photos/` (AI 폴더가 아닌 바로 위 폴더)
- 이름: `sikdang.jpg`, 같은 단어 두 번째 사진부터 `sikdang-2.jpg`, `sikdang-3.jpg` …
- 실제 사진이 1장이라도 있으면 그 카드의 AI 사진은 더 이상 쓰이지 않습니다.
- 촬영 기준(세로 3:4, 단어가 가장 크게, 영어 번역은 잘라내기, 얼굴·번호판 피하기)은 요구사항 §6.4.2를 참고하세요.

---

## 프롬프트

모든 프롬프트는 같은 규칙을 포함합니다: **실제로 찍은 듯한 사진(그림·3D 렌더 금지)**, 세로 3:4, 간판에는 지정한 한글만 정확하게, 영어·얼굴·번호판·브랜드 로고 없음.

> 결과가 그림처럼 나오면 이렇게 다시 요청하세요: `Make it look like a real photo taken on a phone, not an illustration.`

### Food & Drink

**식당** → `sikdang.png`
```
Photorealistic smartphone photo of a small Korean restaurant storefront on a Seoul side street in the evening, warm light from inside. The main signboard above the door reads exactly "식당" in large, bold, correctly spelled Korean Hangul. No other words on the sign and no English anywhere. No people anywhere in the scene, no license plates, no real brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**전주비빔밥** → `jeonju-bibimbap.png`
```
Photorealistic smartphone photo: a bibimbap restaurant in a beautifully kept hanok-style building on a clean street in Korea — dark curved roof tiles, warm wooden beams and pillars, paper-lattice windows glowing softly, a low stone wall and a neat wooden entrance. A large dark wooden signboard above the entrance reads exactly "전주비빔밥" in large, correctly spelled Hangul (nothing else on the sign). Through the window, a brass bowl of colorful bibimbap on a low wooden table. Traditional but well maintained and recently restored, not run-down. No English, no people anywhere in the scene, no license plates, no brand logos. Warm late-afternoon light, candid phone snapshot — not an illustration or 3D render. Vertical 3:4.
```

**분식** → `bunsik.png`
```
Photorealistic smartphone photo of a Korean snack shop front with a yellow signboard that reads exactly "분식" in large, bold, correctly spelled Hangul. Through the window you can see tteokbokki and gimbap. Daytime street in Seoul. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**고깃집** → `gogitjip.png`
```
Photorealistic smartphone photo of a Korean BBQ restaurant at night in Seoul, smoke and warm light from inside, a dark wooden signboard that reads exactly "고깃집" in large, bold, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no license plates, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**치킨** → `chikin.png`
```
Photorealistic smartphone photo of a Korean fried chicken shop at night in Seoul with a bright yellow and red signboard that reads exactly "치킨" in large, bold, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos or mascots. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**카페** → `kape.png`
```
Photorealistic smartphone photo of a cozy café storefront on a Seoul street with plants and large windows, a minimal signboard that reads exactly "카페" in large, clear, correctly spelled Hangul. Soft afternoon light. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**빵집** → `ppangjip.png`
```
Photorealistic smartphone photo of a small neighborhood bakery in Seoul with bread visible in the window, a cream-colored signboard that reads exactly "빵집" in large, bold, correctly spelled Hangul. Morning light. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**포장마차** → `pojangmacha.png`
```
Photorealistic smartphone photo of an orange Korean street food tent (pojangmacha) at night in Seoul, glowing from inside, with the words "포장마차" printed large on the tent in bold, correctly spelled Hangul. No other text, no English, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**국밥** → `gukbap.png`
```
Photorealistic smartphone photo of a traditional Korean soup restaurant in Seoul, white signboard with the word "국밥" in large, bold, black, correctly spelled Hangul. Steam visible through the door, early morning. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**횟집** → `hoetjip.png`
```
Photorealistic smartphone photo of a Korean raw fish restaurant near a harbor, fish tanks out front, a blue signboard that reads exactly "횟집" in large, bold, correctly spelled Hangul. Evening. No other words on the sign, no English, no people anywhere in the scene, no license plates, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

### Convenience & Shopping

**편의점** → `pyeonuijeom.png`
```
Photorealistic smartphone photo of a generic Korean convenience store at night in Seoul, bright interior lights, a signboard that reads exactly "편의점" in large, bold, correctly spelled Hangul. Not a real chain: no brand names, no brand colors, no logos. No English, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**면세점** → `myeonsejeom.png`
```
Photorealistic smartphone photo of a modern duty-free shop entrance inside a Seoul shopping building, an elegant gold signboard that reads exactly "면세점" in large, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos or products with logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**화장품** → `hwajangpum.png`
```
Photorealistic smartphone photo of a Korean cosmetics shop front in Myeongdong style, pink and white interior, a signboard that reads exactly "화장품" in large, clear, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos or brand packaging. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**전통시장** → `jeontongsijang.png`
```
Photorealistic smartphone photo of the entrance gate of a traditional Korean market, food stalls and lanterns inside, a large arch sign that reads exactly "전통시장" in bold, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**야시장** → `yasijang.png`
```
Photorealistic smartphone photo of a Korean night market with food stalls and string lights, a glowing banner sign that reads exactly "야시장" in large, bold, correctly spelled Hangul. Night. No other words on the sign, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**백화점** → `baekhwajeom.png`
```
Photorealistic smartphone photo of the front of a large modern department store building in Seoul, with the word "백화점" in large, elegant, correctly spelled Hangul letters on the facade. Dusk, city lights. No other words, no English, no brand names or logos, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**기념품** → `ginyeompum.png`
```
Photorealistic smartphone photo of a small souvenir shop in Insadong, Seoul, with magnets, keychains and traditional fans in the window, a wooden signboard that reads exactly "기념품" in large, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**안경점** → `angyeongjeom.png`
```
Photorealistic smartphone photo of an eyeglasses shop front in Seoul with frames displayed in a bright window, a white signboard that reads exactly "안경점" in large, bold, blue, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**할인** → `harin.png`
```
Photorealistic smartphone close-up photo of a shop's glass window in Seoul with a big yellow sale sticker that reads exactly "할인" in large, bold, red, correctly spelled Hangul. Clothes blurred in the background. No other words, no numbers, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**영업중** → `yeongeopjung.png`
```
Photorealistic smartphone close-up photo of a small hanging sign on a café's glass door in Seoul, the sign reads exactly "영업중" in clear, correctly spelled Hangul. Warm interior blurred behind. No other words, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

### Hot Places

**노래방** → `noraebang.png`
```
Photorealistic smartphone photo of a real Korean noraebang (karaoke) entrance at night on a lively but clean street in Hongdae: a big glowing neon sign with a microphone and music-note icons reads exactly "노래방" in large, correctly spelled Hangul (3 syllables, nothing else on the sign); colorful LED strip lights around a doorway with stairs going up, and through a window a karaoke room with a big lyrics screen, a tambourine, microphones and a disco mirror ball lit in pink and blue. Modern and well kept. No English, no other readable words, no people anywhere in the scene. Vertical 3:4.
```

**공방** → `gongbang.png`
```
Photorealistic smartphone photo of a charming craft workshop (one-day class studio) on the ground floor of a renovated building in Seongsu-dong, Seoul: a big window shows a long wooden worktable with handmade rings, scented candles, small pottery cups and leather wallets on display, plants and warm pendant lights inside; a neat wooden signboard above the door reads exactly "공방" in large, correctly spelled Hangul (2 syllables, nothing else on the sign). Clean and well kept, modern and cozy. No English, no other readable words, no people anywhere in the scene. Vertical 3:4.
```

**찜질방** → `jjimjilbang.png`
```
Photorealistic smartphone photo of a Korean sauna and spa building entrance at dusk, a large orange signboard that reads exactly "찜질방" in bold, correctly spelled Hangul, steam-themed decor. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**방탈출** → `bangtalchul.png`
```
Photorealistic smartphone photo of an escape room café entrance in Hongdae, Seoul, dark mysterious decor, a black signboard with red letters that read exactly "방탈출" in large, bold, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**셀프 사진관** → `selpeu-sajingwan.png`
```
Photorealistic smartphone photo of a bright self photo booth studio storefront in Seoul with props and colorful backdrops visible inside, a white signboard that reads exactly "셀프 사진관" in large, bold, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**만화카페** → `manhwakape.png`
```
Photorealistic smartphone photo of a comic book café entrance in Seoul with shelves of comics visible through the window, a yellow signboard that reads exactly "만화카페" in large, bold, correctly spelled Hangul. No other words on the sign, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**한복대여점** → `hanbok-daeyeojeom.png`
```
Photorealistic smartphone photo of a hanbok rental shop on a clean street near a royal palace in Seoul: through a large glass shop front, racks full of colorful silk hanbok (pink, sky blue, yellow, red) and a mirror, a mannequin wearing a beautiful hanbok in the window; the shop has a tidy hanok-style tiled eave and wooden frame; a sign above the door reads exactly "한복대여점" in large, correctly spelled Hangul (5 syllables, nothing else on the sign). Bright daytime, well kept. No English, no other readable words, no people anywhere in the scene. Vertical 3:4.
```

**전망대** → `jeonmangdae.png`
```
Photorealistic smartphone photo of a blue public direction sign at a Seoul tourist spot that reads exactly "전망대" in large, white, correctly spelled Hangul with a mountain viewpoint pictogram, city view in the background. No English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**한옥마을** → `hanongmaeul.png`
```
Photorealistic smartphone photo of a brown tourist sign at the entrance of a traditional hanok village street in Seoul, tiled roofs behind, the sign reads exactly "한옥마을" in large, white, correctly spelled Hangul. No English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**박물관** → `bangmulgwan.png`
```
Photorealistic smartphone photo of a modern museum entrance in Seoul with a large stone sign that reads exactly "박물관" in elegant, correctly spelled Hangul. Clear daytime sky. No other words, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

### Landmarks

명소 카드는 **그 명소를 배경으로 한 사실적인 사진**에, 그 이름이 적힌 한글 표지판이 들어가게 합니다. 참고로 궁궐 정문 현판은 한자(光化門 등)라서, 한글 이름은 관광 안내 표지판이나 표지석에 들어가게 했습니다.

**경복궁** → `gyeongbokgung.png`
```
Realistic smartphone photo at Gyeongbokgung Palace in Seoul: Gwanghwamun gate and the curved tiled palace roofs with Bugaksan mountain behind, clear blue sky. In the foreground stands a brown tourist information sign with the name "경복궁" in large white, correctly spelled Korean Hangul. No other words on the sign, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**창덕궁** → `changdeokgung.png`
```
Realistic smartphone photo at Changdeokgung Palace in Seoul: the wooden Donhwamun gate and green trees, soft autumn light. In the foreground a stone marker engraved with "창덕궁" in large, correctly spelled Korean Hangul. No other words, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**명동** → `myeongdong.png`
```
Realistic smartphone photo of the busy Myeongdong shopping street in Seoul in the evening, rows of shops with glowing lights and street food carts. A tall brown tourist street sign in the foreground shows "명동" in large white, correctly spelled Korean Hangul. No other legible words, no English, no brand logos, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**인사동** → `insadong.png`
```
Realistic smartphone photo of Insadong street in Seoul with traditional-style shops, paper lanterns and craft stalls. A brown tourist sign in the foreground shows "인사동" in large white, correctly spelled Korean Hangul. No other legible words, no English, no brand logos, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**남산공원** → `namsangongwon.png`
```
Realistic smartphone photo on a walking path in Namsan Park, Seoul, with N Seoul Tower rising on the hilltop behind the trees. A brown park entrance sign in the foreground shows "남산공원" in large white, correctly spelled Korean Hangul. No other words on the sign, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**광장시장** → `gwangjangsijang.png`
```
Realistic smartphone photo of the entrance of Gwangjang Market in Seoul, a big arched gate over a crowded food alley with steaming food stalls. The arch sign shows "광장시장" in large, correctly spelled Korean Hangul. No other legible words, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**동대문** → `dongdaemun.png`
```
Realistic smartphone photo at night near Dongdaemun in Seoul, the historic Heunginjimun gate lit up with modern shopping buildings behind it. A brown tourist sign in the foreground shows "동대문" in large white, correctly spelled Korean Hangul. No other words on the sign, no English, no brand logos, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**홍대입구** → `hongdaeipgu.png`
```
Realistic smartphone photo of a subway station exit in the Hongdae area of Seoul at night, lively street with neon shops behind. Above the stairs a station sign shows "홍대입구" in large white, correctly spelled Korean Hangul on a dark green panel. No line numbers, no English, no brand logos, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**이태원** → `itaewon.png`
```
Realistic smartphone photo of a hillside street in Itaewon, Seoul, with international restaurants and colorful storefronts. A brown tourist street sign in the foreground shows "이태원" in large white, correctly spelled Korean Hangul. No other legible words, no English, no brand logos, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**한강공원** → `hanganggongwon.png`
```
Realistic smartphone photo of a riverside park on the Han River in Seoul at sunset, grass, bicycles and the city skyline across the water. A park sign in the foreground shows "한강공원" in large white, correctly spelled Korean Hangul on a dark blue panel. No other words on the sign, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

### Getting Around

**지하철** → `jihacheol.png`
```
Photorealistic smartphone photo of a Seoul subway station entrance on a sidewalk, stairs going down, a dark overhead sign that reads exactly "지하철" in large, white, correctly spelled Hangul with a train pictogram. No line numbers, no station names, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**공항** → `gonghang.png`
```
Photorealistic smartphone photo of a blue direction sign inside a Korean train station pointing to the airport, with an airplane pictogram and the word "공항" in large, white, correctly spelled Hangul. No other words, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**버스 정류장** → `beoseu-jeongnyujang.png`
```
Photorealistic smartphone photo of a Seoul bus stop shelter on a city street, the roof sign reads exactly "버스 정류장" in large, white, correctly spelled Hangul on a blue background. No route numbers, no English, no ads with text, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**택시** → `taeksi.png`
```
Photorealistic smartphone photo of a taxi stand sign on a Seoul sidewalk, a yellow sign with a taxi pictogram that reads exactly "택시" in large, bold, correctly spelled Hangul. Night street with blurred lights. No English, no other words, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**기차역** → `gichayeok.png`
```
Photorealistic smartphone photo of the front of a modern Korean train station with the word "기차역" in large, correctly spelled Hangul letters on the building, a train pictogram beside it. Daytime. No station name, no other words, no English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**갈아타는 곳** → `garataneun-got.png`
```
Photorealistic smartphone photo of a hanging direction sign in a Seoul subway corridor, green background, the sign reads exactly "갈아타는 곳" in large, white, correctly spelled Hangul with a transfer pictogram. No line numbers, no English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**출구** → `chulgu.png`
```
Photorealistic smartphone photo of a yellow exit sign in a Seoul subway station hallway, the sign reads exactly "출구" in large, black, correctly spelled Hangul with an exit arrow pictogram. No exit numbers, no English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**매표소** → `maepyoso.png`
```
Photorealistic smartphone photo of a ticket office window at a Korean palace or tourist attraction, a dark sign above the window that reads exactly "매표소" in large, white, correctly spelled Hangul with a ticket pictogram. No prices, no English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**관광안내소** → `gwangwangannaeso.png`
```
Photorealistic smartphone photo of a small tourist information booth on a Seoul street, an orange sign with a large "i" pictogram that reads exactly "관광안내소" in bold, correctly spelled Hangul. No English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**물품보관함** → `mulpumbogwanham.png`
```
Photorealistic smartphone photo of a row of coin lockers in a Seoul subway station, a gray sign above them with a luggage pictogram that reads exactly "물품보관함" in large, white, correctly spelled Hangul. No English, no other words, no prices, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

### Travel Essentials

**화장실** → `hwajangsil.png`
```
Photorealistic smartphone photo of a clean public restroom sign in a Seoul subway station, dark gray background with man and woman pictograms and the word "화장실" in large, white, correctly spelled Hangul. No English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**약국** → `yakguk.png`
```
Photorealistic smartphone photo of a Korean pharmacy on a city street, a white vertical sign with the word "약국" in large red correctly spelled Hangul running top to bottom, plus a big red "약" on the window. Daytime. No other words, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**환전** → `hwanjeon.png`
```
Photorealistic smartphone photo of a currency exchange booth in Myeongdong, Seoul, a blue signboard with gold letters that read exactly "환전" in large, bold, correctly spelled Hangul. No exchange rates, no currency symbols, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**은행** → `eunhaeng.png`
```
Photorealistic smartphone photo of a generic Korean bank branch entrance on a Seoul street, a blue signboard that reads exactly "은행" in large, white, correctly spelled Hangul. Not a real bank: no bank names, no logos. No English, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**병원** → `byeongwon.png`
```
Photorealistic smartphone photo of a small neighborhood clinic building in Seoul, a white signboard with green letters that read exactly "병원" in large, bold, correctly spelled Hangul. Daytime. No other words on the sign, no English, no people anywhere in the scene, no license plates. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**호텔** → `hotel.png`
```
Photorealistic smartphone photo of a small city hotel building in Seoul at night, a black vertical sign with gold letters reading exactly "호텔" in large, correctly spelled Hangul running top to bottom. No hotel name, no other words, no English, no people anywhere in the scene, no brand logos. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**무료 와이파이** → `muryo-waipai.png`
```
Photorealistic smartphone close-up photo of a sticker on a café's glass door in Seoul with a Wi-Fi symbol and the words "무료 와이파이" in large, blue, correctly spelled Hangul on two lines. Warm interior blurred behind. No English, no network names, no passwords, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**흡연구역** → `heubyeonguyeok.png`
```
Photorealistic smartphone photo of a designated smoking area booth outside a Seoul office building, a gray sign with a cigarette pictogram that reads exactly "흡연구역" in large, white, correctly spelled Hangul. No English, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**금연** → `geumyeon.png`
```
Photorealistic smartphone close-up photo of a round no-smoking sticker on a building entrance in Seoul, white circle with red border and the word "금연" in large, bold, red, correctly spelled Hangul. No English, no fine print, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```

**충전** → `chungjeon.png`
```
Photorealistic smartphone photo of a phone charging station in a Seoul café or station, a green sign with a battery pictogram that reads exactly "충전" in large, white, correctly spelled Hangul. No English, no brand logos, no other words, no people anywhere in the scene. Wide, straight-on street-level shot like a real smartphone photo; the sign is mounted on the actual building or structure. Real photograph with natural lighting and real textures — not an illustration, painting, cartoon or 3D render. Vertical 3:4.
```
