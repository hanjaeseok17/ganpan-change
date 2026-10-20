# Ganpan Change (간판체인지) — 구현 계획서

| 항목 | 내용 |
|---|---|
| 문서 버전 | v1.0 |
| 작성일 | 2026-10-21 |
| 근거 | `design/prototype3.html`(최우선 기준) · `docs/PRD_SRS.md` v1.0 · `docs/IMPLEMENTATION_DESIGN.md` v1.0 |
| 인원 | 개발자 **1명** |
| 단위 | **1 man-day**(하루) — **Phase 하나 = 3 man-day** |
| 전체 | **Phase 1 ~ Phase 8, 24 man-day** |
| 목표 | prototype3에 있는 모든 화면·기능과 SRS의 모든 요구사항을 Android(Kotlin + Jetpack Compose) 앱으로 구현한다 |

---

## 0. 계획 원칙

### 0.1 우선순위
1. **prototype3.html이 최우선이다.** 화면 모양·동작·문구는 prototype3와 똑같이 만든다. 매일 끝에 해당 화면을 prototype3와 나란히 놓고 비교한다.
2. SRS(PRD)는 prototype3로는 보이지 않는 부분을 정한다. 저장 방식, 권한, 접근성, 오프라인, 앱 아이콘·스플래시 같은 안드로이드 규격이 여기에 해당한다.
3. 순서는 **"사용자가 가장 먼저 보는 것 → 핵심 학습 흐름 → 퀴즈 → 시작·언어 → 사진 번역 → 품질"**이다. Phase가 끝날 때마다 앱이 실행되고, 그때까지 만든 기능을 시연할 수 있다.

### 0.2 매일 지키는 규칙 (구현 설계서 1장)
| 규칙 | 매일 하는 일 |
|---|---|
| TDD (T1~T3) | 그날의 **"먼저 쓸 테스트"**를 먼저 쓴다. 실패(Red)를 확인한 뒤 구현하고(Green), 정리한다(Refactor) |
| 경량 헥사고날 (H1~H8) | 규칙은 `:domain`, 안드로이드는 `:app/adapter`, 화면은 `:app/ui`에 둔다. 아키텍처 테스트(TC-ARCH)가 매일 돈다 |
| 수동 DI (D1~D6) | 새 클래스는 생성자로 의존성을 받고, `AppContainer`에서만 조립한다 |
| 다국어 (L1~L6) | 새 문구는 그날 바로 5개 언어 `strings.xml`에 넣는다(최소 영어·한국어는 확정본, es·ja·zh는 i18n.js에서 옮김). 다국어 테스트(TC-L10N)가 매일 돈다 |
| 완료 (T7) | 하루가 끝나면 `./gradlew check`를 통과시키고, prototype3와 화면을 비교하고, 커밋한다(메시지에 FR·TC 번호) |

### 0.3 표기
- **D1~D24**: 개발 날짜(man-day) 순번.
- **TC-…**: 구현 설계서 §9.3의 테스트 케이스 ID.
- **S1~S10**: 구현 설계서 §10의 단계. 이 계획서는 그 단계를 날짜 단위로 쪼갠 것이다.

---

## 1. 전체 일정 한눈에 보기

| Phase | 기간 | 주제 | Phase가 끝나면 볼 수 있는 것 |
|---|---|---|---|
| **Phase 1** | D1–D3 | 프로젝트 뼈대 · 콘텐츠 데이터 | 앱이 실행되어 60장 콘텐츠를 읽음. 실패하면 오류 화면(SCR-90) |
| **Phase 2** | D4–D6 | 디자인 시스템 · 저장소 · 화면 이동 틀 | 분홍 디자인 부품(버튼·칩·간판·하트 등)과 하단 탭 3개가 prototype3처럼 보임 |
| **Phase 3** | D7–D9 | Learn 탭 · 카드 뷰어 | 카테고리를 골라 카드를 넘기고 뒤집기. 순서 기억, 섞기, 완료 페이지 |
| **Phase 4** | D10–D12 | 저장 · Saved 탭 · 발음 · 설정 | ♡ 저장과 되돌리기, Saved 탭, 🔊 발음, 설정 화면 |
| **Phase 5** | D13–D15 | 퀴즈 | Quiz 탭 → 10문제 → 결과, 이어 풀기 (**중간고사 시연 가능**) |
| **Phase 6** | D16–D18 | 스플래시 · 온보딩 · 언어 선택 · 5개 언어 | 첫 실행 흐름 전체, 5개 언어 전환 |
| **Phase 7** | D19–D21 | 사진 번역 | 촬영·사진 올리기 → 간판 찾기·사전 풀이·로마자·번역 |
| **Phase 8** | D22–D24 | 접근성 · 확장성 · 실기기 · prototype3 최종 비교 | 출시 후보 1.0.0 |

```
D  1  2  3 | 4  5  6 | 7  8  9 |10 11 12 |13 14 15 |16 17 18 |19 20 21 |22 23 24
   [Phase1 ][Phase2 ][Phase3 ][Phase4 ][Phase5 ][Phase6 ][Phase7 ][Phase8 ]
   뼈대·콘텐츠 디자인·틀  학습·뷰어  저장·음성  퀴즈     시작·언어  사진번역  품질·출시
                                             ▲ 중간고사 시연 (Phase 5 끝)
```

---

## 2. Phase별 상세 계획

### Phase 1 — 프로젝트 뼈대 · 콘텐츠 데이터 (D1–D3) · 설계서 S1·S2

**목표**: 원칙을 강제하는 프로젝트 구조를 세우고, prototype3의 카드 60장을 앱 데이터로 옮겨 읽는다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D1** 뼈대 | TC-ARCH-01~07 (빈 프로젝트에서 통과하도록 규칙 검사 코드부터) | Android Studio 새 프로젝트(`com.ganpanchange.app`, minSdk 26). `settings.gradle.kts`에 `:app`·`:domain`(kotlin-jvm + `java-test-fixtures`), `gradle/libs.versions.toml`, `gradle.properties`(`android.overridePathCheck=true`). `GanpanApplication`(`createContainer()`), `AppContainer`·`DefaultAppContainer` 빈 틀, `MainActivity`(AppCompatActivity + `setContent`), 빈 `GanpanTheme`. `buildConfigField DEFAULT_LANGUAGE`(debug `ko` / release `en`), 의사 언어(pseudo-locale) 켜기. `.gitignore`(build, .gradle) | `./gradlew check` 통과, 에뮬레이터에서 빈 화면 실행, 커밋 |
| **D2** 콘텐츠 변환 · 도메인 모델 | TC-CNT-01~13 (`ContentValidator`), TC-L10N-05·06 (언어 팩 완전성·언어 목록 일치) | `tools/export/export-content.js`: prototype3(`SIGNS`, `CATS`, `NOTE_KO`, `CAT_KO`, `GLOSS`) + `design/i18n.js` → `assets/content/signs.json`, `languages.json`, `i18n/{en,ko,es,ja,zh-CN}.json`. 이때 **외래어 원어 언어(카페 = fr)**와 **☆ → ♡**를 바로잡는다(설계서 §12). `:domain` 모델(`Sign`, `Category`, `DeckId`, `Language`, `LanguagePack`, `Content`, `UserData` …), `ContentValidator`. 사진 `design/photos/ai/*.png` 60장 → `assets/photos/ai/*.webp`(896×1200), 음성 `assets/audio/`(있는 것만) | 실제 assets로 CNT-01(카드 60, 카테고리 6, 언어 5, 건너뜀 0) 통과 |
| **D3** 콘텐츠 어댑터 · 문구 고르기 | TC-PHO-01~10, TC-TXT-01~06, TC-PRON-01~04 | `AssetLister`(seam), `AssetContentSource`(kotlinx.serialization DTO → 도메인), `PhotoResolver`(실제 > AI, `-2` `-3` 규칙) + `AssetPhotoCatalog`, `TextResolver`(뜻 언어·`en` 대체), `PronunciationLine`, `ContentService`. `AppViewModel` 시작 상태(로딩 → 준비 / 실패) + **SCR-90 오류 화면**(CMP-15, "Couldn't load signs" + Try again) | 앱이 콘텐츠를 읽고, JSON을 일부러 깨뜨리면 SCR-90이 뜸 |

**Phase 1 완료 기준**: 모듈 경계·아키텍처·다국어·콘텐츠 무결성 테스트가 매번 자동으로 돈다. 카드·언어 데이터는 손으로 옮겨 적지 않고 변환 스크립트로만 만든다.

---

### Phase 2 — 디자인 시스템 · 저장소 · 화면 이동 틀 (D4–D6) · 설계서 S3 (+S4 일부)

**목표**: prototype3의 "밝은 분홍" 부품을 모두 만들어 이후 화면을 조립만 하면 되게 한다. 사용자 데이터 저장소와 화면 이동·뒤로가기의 틀을 세운다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D4** 토큰 · 기본 부품 | TC-ARCH-06(화면 코드에 색 코드 금지) · 부품별 Compose 테스트(누름 상태, 비활성 상태) | `ui/theme`: `GanpanColors`(PRD §4.2.1 토큰 전부), `GanpanTypography`(Nunito·Jua 내장 + 시스템 한글), `GanpanShapes`, **입체 테두리 `Modifier.edge`**(누르면 3dp 내려감 80ms). 부품: CMP-06 Filled · CMP-07 Tonal · CMP-08 Outline · CMP-09 Text 버튼, CMP-18 흰 원형 아이콘 버튼, CMP-14 칩(발음·카테고리·외래어 색), CMP-10 진행 막대(8dp·퀴즈 12dp·타일 3dp), CMP-19 스위치, CMP-17 힌트 알약 | 각 부품 `@Preview`(ko·en·ja, 글꼴 200%)가 prototype3와 같아 보임 |
| **D5** 간판 · 카드 부품 | 간판 그리기 크기 계산 테스트(4종 비율·글자 크기·subText 숨김 조건) | CMP-03 `SignBoard` 그린 간판 4종(storefront·vertical·public·sticker, PRD §4.5) + `SignImage`(사진 cover/contain, `focus`, 150ms 페이드, 로딩 배경), CMP-04 썸네일, CMP-11 `HeartButton`(♡/♥, 튕김 200ms, 3가지 모양), CMP-12 `SpeakButton`(모양만), CMP-15 빈 상태, CMP-16 이어서 보기 카드, CMP-05 카테고리 사진 타일(그림자막·글자·3dp 막대), CMP-01 상단 앱 바(탭형: 제목+✦ / 하위형), CMP-02 하단 탭 바(Learn·Quiz·Saved, 알약) | 사진 없는 카드도 그린 간판으로 보임, 부품 미리보기 비교 완료 |
| **D6** 저장소 · 화면 이동 · 오버레이 | TC-STORE-01~06 (실제 DataStore를 임시 파일로) | `UserDataCodec` + `DataStoreUserDataStore`(키 이름 PRD §6.1, `schemaVersion`), `FakeUserDataStore` 등 testFixtures Fake 전부(설계서 §9.2). Navigation 틀: `@Serializable` 경로 전부(PRD §4.3.4), `Tabs`(Learn·Quiz·Saved 크로스페이드 150ms), 하위 화면 슬라이드 300ms, `BackHandler` 뒤로가기 규칙(PRD §4.3.3). `UiText`, `UiEffect` 처리기: CMP-13 스낵바(화면별 위치 112/120/24/32dp, 4초, 동작 버튼), 대화상자(모서리 28, scrim), 바텀시트 | 탭 이동·뒤로가기 규칙이 동작, 앱을 재시작해도 저장값 유지 |

**Phase 2 완료 기준**: PRD §4.4의 CMP-01~19가 모두 있다(CMP-12의 재생 동작은 Phase 4). 하단 탭 3개 사이를 오가고 뒤로가기 규칙대로 움직인다.

---

### Phase 3 — Learn 탭 · 카드 뷰어 (D7–D9) · 설계서 S4

**목표**: 앱의 핵심인 "카테고리 고르기 → 카드 넘기기 → 탭해서 뒤집기"를 prototype3와 똑같이 만든다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D7** 순서 규칙 · Learn 데이터 | TC-DECK-01~15·20·21, TC-HOME-01~09 | `DeckOrderPolicy`(순서 기억, 새 카드 끝에 붙이기, 삭제 카드 빼기, 섞기, 완료 판정, 다 본 카테고리 새로 섞기), `DeckService`(open·moveTo·toggleShuffle·restartShuffled·learnHome), `LearnViewModel`(TC-VM-10) | 도메인 테스트 전부 통과 |
| **D8** Learn 탭 · 카드 앞면 | TC-VM-01, TC-UI-01·02 | **SCR-10 Learn 탭**: 사진 번역 버튼 2개(이동만, 화면은 Phase 7), 이어서 보기 카드, "Categories · 60 signs" 줄, **카테고리 사진 격자**(All 넓은 타일 140dp + 카테고리 168dp). **SCR-11 앞면**: 하위형 앱 바(✕·제목·🔀 섞기), `HorizontalPager`(LTR 고정, 30%·0.5px/ms 규칙, 경계 고무줄), **흰 테두리 12dp 안 3:4 사진 카드**(가장 큰 3:4 상자 계산), "Tap to reveal the meaning" 칩(1.4초 깜빡임), ‹ 이전(외곽선) · "5 / 12" 알약 · › 다음(분홍) 버튼, 8dp 진행 막대, 섞기 스낵바 | 카테고리를 열어 좌우로 넘기고, 다시 열면 보던 카드부터 |
| **D9** 뒤집기 · 뒷면 · 완료 페이지 | TC-DECK-16~19·22·23, TC-VM-02, TC-UI-03·04·13 | 카드 뒤집기(Y축 300ms, **회전 중에만 3D**, 끝나면 평면), **뒷면**(위 3:4 사진 + 단어 Jua 30sp + 🔊 자리 + 발음 칩 + 뜻 21sp 분홍 + 외래어 칩 + 설명 + 카테고리 칩, 카드 안 스크롤), 넘기면 300ms 뒤 앞면으로 복귀, 힌트 "Tap to flip · Swipe for next"(뒤집기+스와이프 후 영구 숨김), **SCR-12 완료 페이지**(🎉 원·장식 점, "You've seen all N signs!", Take quiz 자리 · Shuffle & start over · Back to categories, 위치 "Done") | Learn → 카드 넘기기 → 뒤집기 → 완료 → 섞어서 처음부터, prototype3와 나란히 비교 |

**Phase 3 완료 기준**: FR-1~8, FR-10~12, FR-20~28, FR-40~46, FR-102 동작. (완료 페이지의 Take quiz는 Phase 5에서 연결)

---

### Phase 4 — 저장 · Saved 탭 · 발음 · 설정 (D10–D12) · 설계서 S5·S6 (+S8 일부)

**목표**: ♡ 저장과 Saved 탭, 🔊 발음 듣기, 설정 화면을 완성한다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D10** 저장 · Saved 탭 | TC-SAVE-01~09, TC-VM-08, TC-UI-05 | `SavedService`(저장·해제·되돌리기·모두 저장), 카드 앞/뒷면 ♡ 연결 + 스낵바 "Saved to your list"/"Removed from Saved" + Undo. **SCR-30 Saved 탭**: 앱 바 "Saved 6 signs", Study(분홍)·Quiz(외곽선) 동작 줄, 2열 흰 타일(사진 96dp + Jua 단어 + 뜻 + ♥), 최신순, 타일 탭 → 그 카드부터 뷰어(섞지 않음), **빈 상태**(분홍 원 ♥ + "Tap ♡ on any card to save it here." + Browse categories) | 저장 → Saved 탭 표시 → Undo → 앱 재시작 후 유지 |
| **D11** 발음 | TC-VM-03·04, TC-SET-08·09, Speaker 상태 전이(FakeSpeaker) | `AndroidSpeaker`: `audio/<id>.mp3` → `MediaPlayer`, 없으면 `TextToSpeech`(ko-KR, 0.9배), 상태 CHECKING→READY/MISSING(1.5초), 재생 중 `graphic_eq` 깜빡임, 다시 누르면 처음부터, 넘기기·앞면으로 뒤집기·화면 나가기에서 정지. CMP-12 연결, 소리 불가 시 흐린 버튼 → **DLG-03**("Korean voice not installed" → 시스템 TTS 설정 열기) | 뒷면 🔊로 발음 재생, TTS 없는 상태에서 DLG-03 |
| **D12** 설정 | TC-SET-01~03, TC-VM-11 | `SettingsService`(로마자 켜기·끄기, 기록 초기화 범위 FR-61, 온보딩 완료 표시). **SCR-40 설정**: 흰 둥근 그룹 + 대문자 섹션 라벨, Show romanization 스위치(즉시 반영), Korean voice(Ready/Not installed/Checking…), Language 행(이동만, 화면은 Phase 6), Replay intro(이동만), Reset progress(빨강) → **DLG-02**, Version "1.0.0", Open-source licenses(Nunito·Jua OFL 포함 라이선스 화면) | 로마자 끄면 카드 칩이 `[식땅]`만, 초기화 후 저장·위치 사라지고 설정은 유지 |

**Phase 4 완료 기준**: FR-13·14, FR-30~32, FR-50~53, FR-60~62 동작.

---

### Phase 5 — 퀴즈 (D13–D15) · 설계서 S7

**목표**: Quiz 탭 → 퀴즈 10문제(유형 A·B·C) → 결과, 자동 저장과 이어 풀기까지 완성한다. **이 Phase가 끝나면 중간고사 시연 흐름 전체(카테고리 → 카드 → 저장 → 퀴즈)가 된다.**

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D13** 출제 · 채점 규칙 | TC-QGEN-01~15, TC-QSES-01~12 | `QuizGenerator`(10문제, 카드 중복 없음, 유형 A·B·C 고르게, 소리 못 내는 카드는 B로, 같은 카테고리 오답 우선, 같은 글자 보기 제외, 시드 주입), `QuizSession`(답하기·다음·결과), `ScoreGrade`(100/80/50 경계), 최고 기록 규칙(**Retry 회차는 반영 안 함**, 설계서 §12-1) | 도메인 테스트 전부 통과 |
| **D14** 저장 · 이어 풀기 · Quiz 탭 | TC-QSES-13~24 | `QuizService`(home·start·startRetry·resume·startOver·answer·next·quit, 답할 때마다 저장, 사라진 카드·깨진 저장 무시). **SCR-20 Quiz 탭**: 연보라 안내 카드(유형 3줄, 소리 불가 시 "needs Korean voice"), "Choose a category", 항목(썸네일 46dp·이름·부제 "Best 80% · Oct 7"/"Not taken yet"/"Paused at 4/10 · …", Start 토널 버튼), Saved 항목(♥, 0장이면 비활성 + "Save some signs first."). **DLG-04**("Continue your quiz?" → Start over / Continue). 완료 페이지·Saved 탭의 Quiz 버튼 연결 | Quiz 탭에서 시작, 나갔다 들어오면 DLG-04 |
| **D15** 퀴즈 화면 · 결과 화면 | TC-QSES-25~27, TC-VM-05~07, TC-UI-07~10 | **SCR-21**: 앱 바(✕·제목·"3/10"), 12dp 진행 막대, 문제 카드(A: 231×300dp 3:4 사진·무작위 사진 고정 / B: 뜻 28sp 분홍 / C: 96dp 🔊 + 300ms 뒤 자동 재생 1회), 질문 17sp, **보기 4개**(입체 테두리, 누름·정답·오답·나머지 상태, 아이콘 28dp), 진동(정답 1회·오답 2회), **피드백 패널**(정답 초록/오답 빨강 바탕, 단어·발음·뜻·🔊, Next → / See results), **DLG-01**(문구 2종 + "Quiz progress saved" 스낵바). **SCR-22 결과**: Done 알약, 점수 링 160dp(800ms 애니메이션)·장식 점, 메시지 4종, 금색 "New best!" 배지, "Missed (n)" + Save all, 오답 목록(♡ 포함), 만점 시 🎉 문구, Retry mistakes / New quiz(결과 화면을 대체하며 이동). **SHT-01** 오답 미리보기 시트(큰 글자 뒷면 + ♡) | 10문제 완주 → 결과 → 틀린 문제 다시 풀기, 시연 리허설 |

**Phase 5 완료 기준**: FR-5(Take quiz 연결), FR-70~85 동작. 중간고사 시연 가능.

---

### Phase 6 — 스플래시 · 온보딩 · 언어 선택 · 5개 언어 (D16–D18) · 설계서 S8

**목표**: 첫 실행 흐름(스플래시 → 사진 온보딩 → 언어 선택 → Learn)과 5개 언어 전환을 완성한다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D16** 스플래시 · 온보딩 | TC-SET-04·05·10 | **앱 아이콘**(적응형: 분홍 배경 + 흰 간판 + 분홍 "간"), **SCR-00 스플래시**(SplashScreen API, 분홍 배경·흰 둥근 아이콘·앱 이름, 콘텐츠 준비까지 유지 → 첫 실행은 온보딩, 이후는 Learn). **SCR-01 온보딩**: 화면 전체 배경에 카드 사진 4장(`sikdang` → `yakguk` → `pyeonuijeom` → `noraebang` 순으로 사진 있는 앞의 4장) **2.5초마다 0.9초 크로스페이드 + 9초 줌(1.12→1)**, 위쪽 어둡게·아래쪽 크림색으로 이어짐, Skip 흰 알약, 앱 이름 eyebrow + 제목 28sp + 설명, 3페이지 스와이프·Next, 페이지 점(현재 24dp), 마지막 Get started. Replay intro 연결 | 첫 실행 → 온보딩 → (언어 선택 자리) → Learn |
| **D17** 언어 선택 · 앱 언어 | TC-SET-06·07, TC-TXT-07, TC-UI-11·12, TC-EXT-03 | `LanguageMatcher`(ja-JP→ja, es-MX→es, zh-TW→zh-CN, 그 외 기본값), `AppCompatAppLanguage`(`setApplicationLocales`, `locales_config.xml`, API 32 이하 자동 저장 서비스). **SCR-02 언어 선택**: 첫 실행이면 ← 없음, 분홍 원 文A 아이콘, "Choose your language", 5개 행(입체 테두리·선택 표시·라디오), 누르면 **즉시** 언어 변경, Get started → Learn(첫 실행) / 설정으로. 열려 있는 화면의 카드 뜻이 언어에 맞게 바로 바뀜 | 온보딩 → 日本語 선택 → 모든 화면이 일본어 |
| **D18** 5개 언어 문구 완성 | TC-L10N-01~11 | 지금까지 쓴 모든 문구를 es·ja·zh 확정본으로 정리(`design/i18n.js` + prototype3의 일본어 "カテゴリー" 덮어쓰기 반영), `plurals`(signs_count 등), 날짜(`MMMd` 지역 형식), 외래어 칩 문구(원어 언어 이름 자동), 사전 어순(`gloss.pattern`), 따옴표 규칙, 문구마다 맥락 주석. 디버그 의사 언어(en-XA·ar-XB)로 모든 화면 캡처해 잘림 확인. 현지화 가이드(설계서 §8.7) 검수 체크리스트로 1차 자체 검수 | 5개 언어 × 지금까지의 모든 화면 캡처 확인 |

**Phase 6 완료 기준**: FR-63, FR-100~103, NFR-30·31·34 동작. 앱 아이콘·스플래시 완료.

---

### Phase 7 — 사진 번역 (D19–D21) · 설계서 S9

**목표**: 간판을 찍거나 사진을 올리면 앱 카드·사전 풀이·로마자·번역을 보여주는 SCR-50을 완성한다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D19** 간판 찾기 규칙 | TC-SCAN-01~24, TC-ROM 전부(알려진 한계 포함) | `CommonHangul`(KS X 1001 2,350자, 생성 스크립트 + 개수 테스트), `Romanizer`(연음·ㄹㄹ/ㄹㄴ→ll·ㅁㅇ+ㄹ→n), `SignMatcher`(정확 일치·긴 단어 우선·4음절 이상 한 글자 차이 제안·**명소는 정확 일치만**·잡음 거르기 최대 3), `SignGlossary`(사전 73낱말·가장 긴 낱말·이름 4음절 이하·한 글자 낱말은 이름 2음절 이상·띄어 읽힌 이름 붙이기·최대 4·언어별 어순) | prototype3 실행값과 같은 결과(설계서 §9.3) |
| **D20** 인식 · 번역 어댑터 · 상태 | TC-SCAN-25~27, TC-VM-09 | `ScanService`(인식 → 찾기 → 사전 → 로마자 → 번역), `MlKitTextRecognizer`(한국어 번들 모델, 긴 변 1600px, 실패 → Failed), `MlKitTranslator`(ko → UI 언어, 모델이 있을 때만, 없으면 빈 결과 · Wi-Fi일 때 내려받기), `BitmapScanImage`. `ScanViewModel` 상태: 촬영 / 사진 고르기 / 읽는 중 / 결과 / 못 찾음 | Fake 인식기로 상태 전이 전부, 기기에서 카드 사진 5장 인식 |
| **D21** 사진 번역 화면 | TC-SCAN-28~30, Learn 버튼 2개 연결 | **SCR-50**: 앱 바(✕·"Photo translate"), **촬영**(CameraX 미리보기 cover, 모서리 28dp, 안내 틀·"Fit the sign inside the frame", 하단 108dp: 갤러리 버튼·셔터 76dp·빈 자리, 처음 촬영 때 카메라 권한 요청 → 거부·카메라 없음이면 사진 고르기로 + 안내), **사진 고르기**(Photo Picker 바로 열기, 아이콘·문구·Upload photo), **읽는 중**(사진 + "Reading the text…" 칩), **결과**(사진 최대 300dp, "Signs in this app"·"Is it this sign?"·"Other text found" 섹션, 카드 줄: 썸네일·Jua 단어·발음·뜻·설명·🔊·♡, 그 밖 글자 줄: 원문·로마자·번역·"'시장' means Market", 안내 한 줄, 못 찾음 문구, Retake / Another photo). 결과 카드 탭 → 뷰어(All, 그 카드), 뒤로 → 결과. 사진은 메모리에서만 쓰고 저장하지 않음 | 실기기에서 실제 간판 촬영·갤러리 사진 번역 |

**Phase 7 완료 기준**: FR-110~121 동작, NFR-10·11(오프라인·사진 미저장) 확인.

---

### Phase 8 — 접근성 · 확장성 · 실기기 · prototype3 최종 비교 (D22–D24) · 설계서 S10

**목표**: 보이지 않는 품질(접근성·확장성·성능·오프라인)을 채우고, 모든 화면을 prototype3와 마지막으로 맞춘다.

| 날짜 | 먼저 쓸 테스트 | 구현 | 완료 확인 |
|---|---|---|---|
| **D22** 접근성 | TC-UI-14·15 | 모든 아이콘 버튼 설명(PRD §4.16, 5개 언어), 카드 앞면 "Sign: 식당. Double-tap to reveal meaning.", ♡ 상태 설명, 퀴즈 보기 결과 설명, 점수 링 설명, 장식은 읽지 않기, 카드 뷰어 이전/다음 접근성 동작, 터치 영역 48dp, 글꼴 200%에서 뒷면 스크롤·버튼 잘림 없음, **시스템 애니메이션 줄이기**(뒤집기·슬라이드 즉시/페이드, 칩 깜빡임·온보딩 줌 끔, NFR-25), 대비 4.5:1 확인 | TalkBack으로 카드 넘기기·퀴즈 풀기 |
| **D23** 확장성 · 성능 · 오프라인 · 실기기 | TC-EXT-01~04 | 카드 1장·카테고리 1개·언어 1개(fr 시험 파일) 추가 시 코드 수정 없이 반영 확인, 카드 삭제 후 기존 사용자 데이터 유지(FR-94). 성능: 콜드 스타트 2초 이내, 스와이프·뒤집기 60fps(NFR-1·2, 사진 크기 줄이기·캐시 점검), 설치 용량(NFR-3). 비행기 모드 전 기능(NFR-10), 기기 다크 모드에서도 밝은 테마(NFR-32), 세로 고정(NFR-33), 360~480dp·태블릿 가운데 정렬(NFR-41). **Galaxy S20 실기기**(USB 디버깅) 전체 점검 | 수동 체크리스트(설계서 §9.5) 중 기기 항목 통과 |
| **D24** prototype3 최종 비교 · 출시 후보 | 전체 `./gradlew check` + `connectedCheck` | prototype3와 **모든 화면을 나란히 캡처 비교**(SCR-00~90, DLG-01~04, SHT-01, 스낵바), 색·크기·문구·애니메이션 차이 수정. 원어민 검수 전달용 5개 언어 캡처 묶음. 릴리스 빌드(기본 언어 en, `versionName 1.0.0`, R8), 남은 결함 목록 정리 | **출시 후보 1.0.0**, 부록 C 리뷰 체크리스트 전부 통과 |

**Phase 8 완료 기준**: NFR 전부 확인, prototype3와 차이 없음(의도한 차이는 설계서 §12만).

---

## 3. 빠짐없이 구현됐는지 확인하는 표

### 3.1 화면 (prototype3 · PRD §4.3.1)
| 화면 | Phase / 날짜 |
|---|---|
| SCR-00 스플래시 · 앱 아이콘 | P6 · D16 |
| SCR-01 온보딩(사진 배경) | P6 · D16 |
| SCR-02 언어 선택 | P6 · D17 |
| SCR-10 Learn 탭 | P3 · D8 (사진 번역 버튼 연결 P7 · D21) |
| SCR-11 카드 뷰어 앞면 / 뒷면 | P3 · D8 / D9 |
| SCR-12 카테고리 완료 페이지 | P3 · D9 (Take quiz 연결 P5 · D14) |
| SCR-20 Quiz 탭 | P5 · D14 |
| SCR-21 퀴즈 문제 | P5 · D15 |
| SCR-22 퀴즈 결과 | P5 · D15 |
| SCR-30 Saved 탭 | P4 · D10 |
| SCR-40 설정 | P4 · D12 |
| SCR-50 사진 번역 | P7 · D21 |
| SCR-90 데이터 오류 | P1 · D3 |
| SHT-01 카드 미리보기 시트 | P5 · D15 |
| DLG-01 퀴즈 그만두기 / DLG-04 이어서 풀기 | P5 · D15 / D14 |
| DLG-02 기록 초기화 | P4 · D12 |
| DLG-03 한국어 음성 없음 | P4 · D11 |
| 스낵바 전체(저장·해제·Undo·섞기·모두 저장·퀴즈 저장·초기화) | 틀 P2 · D6, 각 기능 날짜 |

### 3.2 공통 구성요소 (PRD §4.4)
| CMP | 날짜 | CMP | 날짜 |
|---|---|---|---|
| 01 상단 앱 바 | D5 | 11 ♡ 저장 버튼 | D5 (동작 D10) |
| 02 하단 탭 바 | D5 | 12 🔊 발음 버튼 | D5 (동작 D11) |
| 03 간판(사진·그린 간판) | D5 | 13 스낵바 | D6 |
| 04 썸네일 | D5 | 14 칩 | D4 |
| 05 카테고리 사진 타일 | D5 | 15 빈 상태 | D5 |
| 06~09 버튼 4종 | D4 | 16 이어서 보기 카드 | D5 |
| 10 진행 막대 | D4 | 17 힌트 알약 | D4 |
| | | 18 흰 원형 아이콘 버튼 | D4 |
| | | 19 스위치 | D4 |

### 3.3 기능 요구사항 (PRD §3)
| FR | 내용 | 날짜 |
|---|---|---|
| FR-1~8 | 카드 넘기기·경계·완료 페이지·위치·버튼·스와이프 기준 | D7–D9 |
| FR-10~14 | 앞면·뒤집기·뒷면·외래어·🔊 | D8–D9, D11 (외래어 문구 D18) |
| FR-20~28 | 사진 우선순위·그린 간판·사진 여러 장·3:4·자동 반영·검수 | D2–D3, D5, D15(퀴즈 무작위 사진) |
| FR-30~32 | 내장 음성·TTS 대체·음성 없음·재생 규칙 | D11 |
| FR-40~46 | 하단 탭·카테고리 격자·이어서 보기·순서 기억·섞기·다 보면 새로 섞기 | D6–D9 |
| FR-50~53 | 저장·Saved 탭·Undo·유지 | D10 |
| FR-60~63 | 로마자·초기화·앱 정보·언어 | D12, D17 |
| FR-70~85 | 퀴즈 전체 | D13–D15 |
| FR-90~94 | 60장·데이터만으로 추가·하드코딩 금지·카테고리 추가·기존 데이터 보존 | D2–D3, D23 |
| FR-100~103 | 온보딩·다시 보기·힌트·언어 선택 | D16–D17, D9(힌트) |
| FR-110~121 | 사진 번역 전체 | D19–D21 |
| FR-33 | 0.75배속 천천히 듣기 | **범위 밖** — PRD가 "이후 버전(P2)"으로 정했고 prototype3에도 없다. Speaker는 재생 속도를 값으로 받게 만들어 두어 나중에 화면만 추가하면 된다(D11) |

### 3.4 비기능 요구사항 (PRD §7)
| NFR | 날짜 |
|---|---|
| NFR-1·2·3 성능·시작 시간·용량 | D23 (사진 webp D2) |
| NFR-10·11·12 오프라인·개인정보·기기 저장 | D6, D20–D21, D23 |
| NFR-20~25 접근성·애니메이션 줄이기 | D22 (부품 단계부터 48dp·sp 사용 D4–D5) |
| NFR-30·31·34 다국어·현지화 | D1(틀), D17–D18, 매일 문구 추가 |
| NFR-32·33 밝은 테마만·세로 고정 | D1, D23 |
| NFR-40·41 minSdk 26·화면 폭 | D1, D23 |

### 3.5 테스트 케이스 (설계서 §9.3)
| 테스트 묶음 | 날짜 |
|---|---|
| TC-ARCH | D1 (매일 실행) |
| TC-CNT · TC-L10N-05/06 | D2 |
| TC-PHO · TC-TXT · TC-PRON | D3 |
| TC-STORE | D6 |
| TC-DECK · TC-HOME | D7–D9 |
| TC-SAVE | D10 |
| TC-SET | D11–D12, D16–D17 |
| TC-QGEN · TC-QSES | D13–D15 |
| TC-L10N 전체 | D18 (매일 실행) |
| TC-SCAN · TC-ROM | D19–D21 |
| TC-VM | 각 화면 날짜 |
| TC-UI | 각 화면 날짜, D22 |
| TC-EXT | D17, D23 |

---

## 4. 위험과 대응
| 위험 | 영향 | 대응 |
|---|---|---|
| 한글이 들어간 프로젝트 경로·OneDrive 때문에 빌드 실패·느림 | D1 지연 | `android.overridePathCheck=true`. 그래도 문제면 첫날 프로젝트를 OneDrive 밖(예: `C:\dev\ganpan`)으로 옮긴다 |
| testFixtures가 Android 모듈에 안 붙음 | D6 지연 | Fake를 `:domain-testing` 모듈로 옮긴다(클래스는 그대로, 설계서 §2.3) |
| 에뮬레이터에서 카메라·ML Kit 확인 어려움 | D20–D21 | 사진 고르기 경로로 먼저 확인, 촬영은 Galaxy S20 실기기로 |
| 내장 글꼴(Jua)에 없는 글자 | 화면 깨짐 | 시스템 글꼴로 자동 대체되는지 D4 미리보기에서 확인 |
| 하루 분량 초과 | 일정 밀림 | 그날의 "먼저 쓸 테스트"는 반드시 끝내고, 화면 다듬기는 D24 최종 비교로 넘긴다. 원칙(TDD·구조)은 줄이지 않는다 |
| 중간고사 전에 일정이 모자람 | 시연 범위 축소 | Phase 5(D15)까지가 시연 범위. Phase 6~8은 발표 뒤 진행 가능 |

---

## 5. 매일의 작업 순서 (템플릿)
1. 오늘 날짜의 "먼저 쓸 테스트"를 쓰고 실패를 확인한다(Red).
2. 통과할 만큼만 구현한다(Green). 규칙은 `:domain`, 안드로이드는 어댑터, 화면은 상태만 그린다.
3. 정리한다(Refactor). 새 문구는 5개 언어 `strings.xml`에 넣는다.
4. `./gradlew check` 통과 → prototype3와 오늘 만든 화면을 나란히 비교 → 커밋(FR·TC 번호).
5. 다음 날 할 일과 남은 문제를 이 문서 아래 "진행 기록"에 한 줄 적는다.

## 6. 진행 기록
| 날짜 | 한 일 | 남은 문제 |
|---|---|---|
| D1 | | |
