# Ganpan Change (간판체인지) — 구현 설계서

| 항목 | 내용 |
|---|---|
| 문서 버전 | v1.0 |
| 작성일 | 2026-10-20 |
| 근거 문서 | `docs/PRD_SRS.md` v1.0 (무엇을 만드는가) · `design/prototype3.html` (어떻게 보이고 동작하는가) |
| 대상 | Android 네이티브 앱 — **Kotlin + Jetpack Compose** |
| 앱 ID | `com.ganpanchange.app` (패키지 루트 `com.ganpanchange`) |
| 최소/대상 SDK | minSdk 26 (Android 8.0) / targetSdk·compileSdk는 개발 시점 최신(현재 개발 PC의 에뮬레이터 API 37) |
| 상태 | 확정 — **이 문서의 1장 "설계 원칙"은 구현할 때 반드시 지켜야 하는 규칙이다** |

---

## 0. 이 문서의 역할과 읽는 법

| 문서 | 답하는 질문 |
|---|---|
| `PRD_SRS.md` | 무엇을 만드는가 (기능 FR, 비기능 NFR, 화면 규격) |
| `prototype3.html` | 어떻게 보이고 어떻게 움직이는가 (색·크기·문구·동작의 기준) |
| **이 문서** | **어떻게 만드는가** — 구조, 규칙, 클래스와 인터페이스, 데이터 파일, 다국어 구조, 테스트 케이스, 만드는 순서 |

- 세 문서가 다르면: 화면 모양·동작·문구는 prototype3 → 기능 범위는 PRD → 코드 구조·규칙·테스트는 이 문서를 따른다. 다른 점을 발견하면 문서를 고쳐 맞춘다.
- 이 문서에서 "프로토타입과 일부러 다르게 하는 점"은 §12에 모았다(버그 수정 등).
- 중간고사 발표 규모에 맞춰 **"가볍지만 원칙은 지키는"** 구조로 정했다. 모듈 2개, 라이브러리 최소, 직접 만든 가짜 객체(Fake)로 테스트한다.

### 0.1 결정 요약
| 영역 | 결정 | 이유 |
|---|---|---|
| UI | Jetpack Compose + Material 3 (토큰은 자체 정의) | 사용자 결정. 입체 버튼·카드 뒤집기·UI 테스트가 쉬움 |
| 구조 | **경량 헥사고날**: 순수 Kotlin `:domain` 모듈 + Android `:app` 모듈 | 규칙(안드로이드 코드가 도메인에 못 들어옴)을 Gradle이 강제. 모듈은 2개만 |
| 의존성 주입 | **수동 생성자 주입 + `AppContainer`**(라이브러리 없음) | 사용자 결정(가볍게). 나중에 Hilt로 옮겨도 클래스는 그대로 |
| 화면 상태 | ViewModel + `StateFlow<UiState>` + 단방향(Action → State) | Compose 표준, 테스트 쉬움 |
| 화면 이동 | Navigation Compose, `@Serializable` 타입 안전 경로 | 인자 실수 방지 |
| 콘텐츠 | `assets/content/` JSON — 언어 중립 `signs.json` + 언어별 `i18n/<언어>.json` + `languages.json` | 카드·언어 추가 시 코드 수정 0 (§7, §8) |
| UI 문구 | `res/values-*/strings.xml` | 안드로이드 표준 다국어 |
| 저장 | Jetpack DataStore (Preferences) — `UserData` 하나로 묶어 읽고 씀 | PRD §6.1 |
| JSON | kotlinx.serialization (`:app`의 어댑터 안에서만) | 도메인은 직렬화 라이브러리를 모름 |
| 이미지 | Coil (`file:///android_asset/...`) | 비동기 로드·크기 줄이기·캐시를 한 줄로 |
| 음성 | `MediaPlayer`(내장 mp3) → 없으면 `TextToSpeech` | 추가 라이브러리 없음 |
| 사진 번역 | CameraX · Photo Picker · ML Kit 한국어 인식(번들) · ML Kit 번역 | PRD §8.1 |
| 테스트 | JUnit4 · kotlin-test · kotlinx-coroutines-test · Turbine · Compose UI Test · (선택) Kover | 안드로이드 기본 도구 위주, 목(mock) 라이브러리 없음 |
| 버전 관리 | Gradle Version Catalog `gradle/libs.versions.toml` — 라이브러리 버전은 Android Studio 새 프로젝트 템플릿의 안정판을 쓴다 | 버전을 한 곳에서 관리 |

---

## 1. 설계 원칙 — 구현 시 반드시 지킬 규칙

각 규칙에는 ID가 있고, 코드 리뷰(부록 C 체크리스트)와 자동 테스트(§9.3 TC-ARCH)로 확인한다.

### 1.1 경량 헥사고날 (Ports & Adapters, 가볍게)

```
                 ┌──────────────────────── :app (Android) ────────────────────────┐
                 │                                                                │
  사용자 ──▶ [UI: Compose 화면] ──Action──▶ [ViewModel] ──호출──┐                    │
                 │        ▲ UiState                            │                    │
                 │        └──────────────────────────────┐     ▼                    │
                 │   ┌────────────── :domain (순수 Kotlin) ──────────────────┐       │
                 │   │  애플리케이션 서비스 (인바운드 포트 역할)              │       │
                 │   │   DeckService · SavedService · QuizService ·         │       │
                 │   │   ScanService · SettingsService · ContentService     │       │
                 │   │        │ 사용                                        │       │
                 │   │  도메인 모델 · 정책(순수 함수)                       │       │
                 │   │   DeckOrderPolicy · QuizGenerator · QuizSession ·    │       │
                 │   │   ScoreGrade · SignMatcher · SignGlossary ·          │       │
                 │   │   Romanizer · TextResolver · PronunciationLine       │       │
                 │   │        │ 필요                                        │       │
                 │   │  아웃바운드 포트 (interface)                         │       │
                 │   │   ContentSource · PhotoCatalog · UserDataStore ·     │       │
                 │   │   Speaker · TextRecognizer ·                          │       │
                 │   │   Translator · AppLanguage · Clock                    │       │
                 │   └───────▲──────────────────────────────────────────────┘       │
                 │           │ 구현                                                 │
                 │   [어댑터] AssetContentSource · AssetPhotoCatalog ·              │
                 │            DataStoreUserDataStore · AndroidSpeaker ·             │
                 │            MlKitTextRecognizer · MlKitTranslator ·               │
                 │            AppCompatAppLanguage · SystemClock                     │
                 │                                                                │
                 │   [di] AppContainer — 위 어댑터를 만들어 서비스에 넣고,           │
                 │        서비스를 ViewModel에 넣는 유일한 곳                        │
                 └────────────────────────────────────────────────────────────────┘
```

| ID | 규칙 |
|---|---|
| **H1** | `:domain`은 **순수 Kotlin(JVM) 모듈**이다. `android.*`, `androidx.*`, Compose, kotlinx.serialization, ML Kit, Coil을 import하지 않는다. 허용: Kotlin 표준 라이브러리, `kotlinx-coroutines-core`(Flow). Gradle `kotlin("jvm")` 모듈이라 안드로이드 의존성을 넣으면 빌드가 실패한다 |
| **H2** | 의존 방향은 **바깥 → 안**만. `:app`은 `:domain`을 안다. `:domain`은 `:app`을 모른다 |
| **H3** | 파일·저장소·카메라·음성·인식·번역·시간·언어 설정 등 **바깥 세계는 전부 아웃바운드 포트(interface) 뒤**에 둔다. 포트는 `domain/port`, 구현(어댑터)은 `app/adapter` |
| **H4** | **인바운드 쪽은 가볍게**: 유스케이스마다 interface를 만들지 않는다. `domain/service`의 애플리케이션 서비스 클래스의 public 함수가 곧 인바운드 포트이고, ViewModel이 그것을 부른다 |
| **H5** | Composable은 `UiState`를 그리고 `Action`을 보내기만 한다. Composable 안에서 서비스·어댑터·DataStore를 직접 부르지 않는다 |
| **H6** | JSON DTO·DataStore 키·ML Kit 객체는 **어댑터 안에서만** 쓴다. 바깥으로는 도메인 모델로 바꿔서 넘긴다 |
| **H7** | 비즈니스 규칙(카드 순서·섞기·완료 판정, 퀴즈 출제·채점·최고 기록, 간판 찾기·사전·로마자, 뜻 언어 대체)은 **모두 도메인**에 둔다. UI에 규칙성 `if`를 두지 않는다(예: "80% 이상이면 Great job"은 `ScoreGrade`) |
| **H8** | "경량"의 한계를 지킨다: 계층은 UI · 도메인 · 어댑터 3개, 모듈은 2개. 매퍼·유스케이스 클래스를 기능마다 쪼개지 않는다 |

### 1.2 의존성 주입 (수동 생성자 주입)

| ID | 규칙 |
|---|---|
| **D1** | 모든 의존성은 **생성자 파라미터**로 받는다. 클래스 안에서 `Context`·싱글턴 `object`·전역 변수를 직접 꺼내 쓰지 않는다(서비스 로케이터 금지) |
| **D2** | 객체 조립은 **`AppContainer` 한 곳**(Composition Root)에서만 한다. `GanpanApplication.onCreate()`에서 만들고, ViewModel은 `viewModelFactory { initializer { … } }`로 컨테이너에서 받는다 |
| **D3** | 시간(`Clock`), 난수(`kotlin.random.Random`), I/O 디스패처(`CoroutineDispatcher`)도 주입한다. 테스트에서 고정 시각·고정 시드로 **항상 같은 결과**가 나와야 한다 |
| **D4** | 테스트는 같은 생성자에 **손으로 만든 Fake**를 넣는다. 목(mock) 라이브러리는 쓰지 않는다. Fake는 `:domain`의 `testFixtures`에 모아 모든 테스트가 같이 쓴다 |
| **D5** | `AppContainer`는 interface, 실제는 `DefaultAppContainer`. UI 테스트는 `TestGanpanApplication`이 `createContainer()`를 덮어써 `TestAppContainer`(Fake로 조립)를 쓴다 |
| **D6** | 수명: 앱 전체에 하나(lazy) — 콘텐츠, `UserDataStore`, `Speaker`, 서비스. 화면마다 — ViewModel. 어댑터는 스스로 스레드를 바꿔 **메인 스레드에서 불러도 안전**(main-safe)하게 만든다 |

### 1.3 TDD (테스트 주도 개발)

| ID | 규칙 |
|---|---|
| **T1** | **Red → Green → Refactor.** 실패하는 테스트를 먼저 쓰고, 통과할 만큼만 구현하고, 정리한다. 테스트 없는 도메인·서비스·ViewModel 코드는 합치지 않는다 |
| **T2** | 만드는 순서: 도메인 정책 테스트 → 서비스 테스트(Fake 사용) → ViewModel 테스트 → 어댑터 테스트 → UI 테스트 |
| **T3** | **버그는 먼저 그 버그를 재현하는 실패 테스트**를 쓰고 고친다. 테스트 ID를 커밋 메시지에 적는다 |
| **T4** | 테스트 이름: JVM 테스트는 한국어 백틱 이름 ``fun `7번째에서 닫고 다시 열면 7번째부터 같은 순서로`()``. 기기(instrumented) 테스트는 영어 camelCase(안드로이드 런타임 제약) |
| **T5** | 테스트는 빠르고 결정적이어야 한다: 실제 시간·네트워크·`Random()`·`Thread.sleep` 금지(D3). 코루틴은 `runTest` + 테스트 디스패처 |
| **T6** | 테스트마다 근거 요구사항을 적는다(`// FR-46`, `// TC-DECK-06`). 부록 A에 FR ↔ 클래스 ↔ 테스트 추적표를 유지한다 |
| **T7** | 완료 기준(Definition of Done): ① 관련 테스트 케이스(§9.3) 전부 통과 ② `./gradlew check` 통과(단위 테스트 + 아키텍처·다국어 테스트 + lint) ③ prototype3와 화면 비교 ④ 새 문구는 5개 언어 모두 있음 ⑤ 부록 C 체크리스트 통과 |
| **T8** | 커버리지 목표(Kover, 선택): `:domain` 라인 90% 이상, 전체 70% 이상. 숫자보다 §9.3 케이스를 빠짐없이 쓰는 것이 우선 |

### 1.4 변경에 강한 코드 — 추가 규칙

| ID | 규칙 |
|---|---|
| **C1** | 카드·카테고리·언어를 추가할 때 **Kotlin 코드를 고치지 않는다.** 데이터 파일과 리소스만 추가한다. 이를 확인하는 테스트를 둔다(TC-EXT) |
| **C2** | 화면 문구는 `strings.xml`, 카드 문구는 `assets/content/i18n/*.json`에만 둔다. 코드에 사용자 문구·카드 수를 쓰지 않는다 |
| **C3** | 모델은 불변(`data class` + `val`, 읽기 전용 `List`/`Map`). 상태를 바꿀 때는 새 객체를 만든다(`copy`) |
| **C4** | 실패는 값으로 돌려준다(`sealed interface …Result`). 예외는 어댑터 경계에서 잡아 도메인 결과로 바꾼다. 앱이 죽지 않는다 |
| **C5** | `!!` 금지. `lateinit`은 테스트 외 금지. 플랫폼 타입(`String!`)은 어댑터에서 바로 null 처리 |
| **C6** | 색·크기·모양·글꼴은 `ui/theme` 토큰으로만 쓴다(PRD §4.2). 화면 코드에 `Color(0xFF…)`·임의 dp 금지(디자인 토큰에 추가 후 사용) |
| **C7** | 한 화면의 상태는 한 곳(ViewModel의 `UiState`)에만 있다. 같은 값을 두 군데 저장하지 않는다(단일 진실 공급원) |
| **C8** | 화면 문구와 접근성 라벨도 문구 리소스로 관리한다(TalkBack 문구 포함) |

---

## 2. 기술 스택과 프로젝트 구성

### 2.1 라이브러리
| 용도 | 라이브러리 | 모듈 |
|---|---|---|
| 언어 | Kotlin (JVM 17 타깃) | 둘 다 |
| 코루틴·Flow | kotlinx-coroutines-core / -android | domain / app |
| UI | Compose BOM, Material 3, `activity-compose`, `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | app |
| 앱별 언어 | `androidx.appcompat` (`AppCompatDelegate.setApplicationLocales`) | app |
| 화면 이동 | `navigation-compose` (타입 안전 경로) | app |
| 직렬화 | kotlinx-serialization-json + Kotlin serialization 플러그인 | app |
| 저장 | `datastore-preferences` | app |
| 이미지 | Coil (Compose) | app |
| 스플래시 | `core-splashscreen` | app |
| 카메라 | CameraX (`camera-camera2`, `camera-lifecycle`, `camera-view`) | app |
| 글자 인식 | ML Kit `text-recognition-korean` (번들 모델, 오프라인) | app |
| 번역 | ML Kit `translate` | app |
| 라이선스 화면 | `play-services-oss-licenses` + 플러그인 | app |
| 테스트 | JUnit4, kotlin-test, kotlinx-coroutines-test, Turbine, `ui-test-junit4`, `androidx.test.ext:junit`, Espresso core(Compose 테스트 의존) | 둘 다 |
| 커버리지(선택) | Kover | 둘 다 |

### 2.2 폴더·모듈 구조
저장소 루트에 Gradle 프로젝트를 둔다(기존 `design/` · `docs/` · `tools/` 옆).
```
간판/
├── settings.gradle.kts          # include(":app", ":domain")
├── build.gradle.kts
├── gradle.properties            # android.overridePathCheck=true (한글 경로, PRD §8.4)
│                                # 빌드 결과물은 ~/.ganpan-build/GanpanChange-<해시>/ (루트 build.gradle.kts, PRD §8.4)
├── gradle/libs.versions.toml
├── domain/                      # 순수 Kotlin(JVM) — kotlin("jvm") + `java-test-fixtures`
│   └── src/
│       ├── main/kotlin/com/ganpanchange/domain/
│       │   ├── model/           # Sign, Category, DeckId, UserData, QuizSession …
│       │   ├── port/            # 아웃바운드 포트 interface
│       │   ├── policy/          # 순수 규칙: DeckOrderPolicy, QuizGenerator, ScoreGrade …
│       │   ├── scan/            # SignMatcher, SignGlossary, Romanizer, CommonHangul
│       │   ├── text/            # TextResolver, PronunciationLine, LanguageMatcher
│       │   └── service/         # 애플리케이션 서비스 (인바운드 포트)
│       ├── testFixtures/kotlin/com/ganpanchange/domain/fake/   # 모든 Fake + 테스트용 콘텐츠 빌더
│       └── test/kotlin/…        # 도메인·서비스 단위 테스트
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/ganpanchange/app/
│       │   │   ├── GanpanApplication.kt     # AppContainer 생성
│       │   │   ├── MainActivity.kt          # AppCompatActivity + setContent
│       │   │   ├── di/                      # AppContainer, DefaultAppContainer, ViewModel 팩토리
│       │   │   ├── adapter/
│       │   │   │   ├── content/             # AssetContentSource, DTO, AssetLister
│       │   │   │   ├── media/               # AssetPhotoCatalog, AndroidSpeaker(음성 파일 + TTS)
│       │   │   │   ├── store/               # DataStoreUserDataStore, UserDataCodec
│       │   │   │   ├── scan/                # MlKitTextRecognizer, MlKitTranslator, BitmapScanImage
│       │   │   │   └── system/              # SystemClock, AppCompatAppLanguage, AndroidHaptics, SystemActions
│       │   │   └── ui/
│       │   │       ├── theme/               # Color, Type(Nunito·Jua), Shape, Edge(입체 테두리), GanpanTheme
│       │   │       ├── component/           # CMP-01~19 (PRD §4.4)
│       │   │       ├── nav/                 # Routes, GanpanNavHost, 하단 탭
│       │   │       └── screen/              # onboarding, language, learn, viewer, quiz, result, saved, settings, scan, error
│       │   ├── assets/
│       │   │   ├── content/                 # signs.json, languages.json, i18n/<tag>.json
│       │   │   ├── photos/ , photos/ai/     # PRD §6.4.1
│       │   │   └── audio/                   # <id>.mp3
│       │   └── res/
│       │       ├── values/ values-ko/ values-es/ values-ja/ values-zh-rCN/   # strings.xml
│       │       ├── font/                    # nunito_variable.ttf(또는 500·600·700·800 정적 4개), jua_regular.ttf
│       │       └── xml/locales_config.xml
│       ├── test/          # JVM: ViewModel·어댑터·아키텍처·다국어·콘텐츠 무결성 테스트
│       └── androidTest/   # 기기: Compose UI 테스트, ML Kit·카메라 연동 테스트
└── tools/export/export-content.js   # prototype3 + i18n.js → assets/content/*.json 변환 (§7.5)
```

### 2.3 빌드 설정 핵심
- `:domain/build.gradle.kts`: `plugins { kotlin("jvm"); `java-test-fixtures` }`, 의존성 `kotlinx-coroutines-core`, 테스트 `kotlin("test")`, `kotlinx-coroutines-test`, `turbine`. testFixtures 쪽에도 coroutines-core.
- `:app` 테스트 의존: `testImplementation(testFixtures(project(":domain")))` — 앱 테스트도 같은 Fake를 쓴다. (빌드 도구 문제로 testFixtures가 안 붙으면 Fake를 별도 `:domain-testing` 모듈로 옮긴다 — 클래스는 그대로.)
- `buildTypes`: `debug { buildConfigField("String", "DEFAULT_LANGUAGE", "\"ko\""); isPseudoLocalesEnabled = true }`, `release { buildConfigField(… "\"en\"") }` — NFR-30(개발은 한국어, 출시는 영어)을 한 줄로 바꿀 수 있게.
- `android.resourceConfigurations`(또는 `androidResources.localeFilters`)에 지원 언어만 넣어 불필요한 라이브러리 번역을 뺀다.
- `./gradlew check` = 단위 테스트 + 아키텍처·다국어·콘텐츠 테스트 + lint. 커밋 전에 항상 실행한다.

---

## 3. 아키텍처 상세

### 3.1 한 번의 동작이 흐르는 길 — 예: 카드 ♡ 저장
```
HeartButton(onClick) ─▶ ViewerViewModel.onAction(ToggleSave(id))
   ─▶ SavedService.toggle(id)                         // 도메인
        ─▶ UserDataStore.update { it.withSaved(id, clock.now()) }   // 포트 → DataStore 어댑터
        ◀─ SaveToggle(nowSaved = true, undo = UndoToken(id, previous = null))
   ─▶ uiState 갱신(♥ 채움) + effect: Snackbar("Saved to your list", Undo)
Snackbar Undo ─▶ ViewerViewModel.onAction(Undo(token)) ─▶ SavedService.undo(token)
```
- ViewModel은 서비스 결과로 `UiState`를 만들고, 한 번만 일어나는 일(스낵바·화면 이동·대화상자)은 `UiEffect`(`Channel` → `Flow`)로 보낸다.
- 저장소의 변화는 `UserDataStore.data: Flow<UserData>`로 모든 화면에 퍼진다(Saved 탭이 자동으로 갱신됨).

### 3.2 스레드 규칙
- 어댑터는 내부에서 `withContext(ioDispatcher)`로 디스크·ML Kit 작업을 한다(main-safe, D6).
- 서비스는 디스패처를 고르지 않는다. 순수 계산(퀴즈 생성, 간판 찾기)은 가볍다. 무거운 인식은 어댑터 안에서 처리한다.
- ViewModel은 `viewModelScope`, 테스트는 `Dispatchers.setMain(StandardTestDispatcher())`(공용 `MainDispatcherRule`).

### 3.3 앱 시작 순서
1. `GanpanApplication.onCreate` → `DefaultAppContainer(this)` 생성(무거운 객체는 lazy).
2. `MainActivity` → `installSplashScreen()`; `keepOnScreenCondition = { !appViewModel.ready }`.
3. `AppViewModel`이 `ContentService.load()`(콘텐츠 JSON + 사진·음성 목록)와 `UserDataStore.data.first()`를 병렬로 읽는다(목표 0.9초, NFR-2 2초 이내).
4. 결과: 콘텐츠 실패 → `Error`(SCR-90). 성공 → `onboardingDone`이면 Learn, 아니면 Onboarding(first=true).

---

## 4. 도메인 설계 (`:domain`)

### 4.1 모델
```kotlin
// 식별자 — 문자열을 감싸 실수(다른 ID를 넣는 것)를 막는다
@JvmInline value class SignId(val value: String)
@JvmInline value class CategoryId(val value: String)
@JvmInline value class LanguageTag(val value: String)        // BCP-47: "ko", "en", "es", "ja", "zh-CN"

sealed interface DeckId {                                   // 문서의 "카테고리"(전체·주제별·저장)
    data object All : DeckId
    data object Saved : DeckId
    data class Of(val category: CategoryId) : DeckId
    val key: String get() = when (this) { All -> "all"; Saved -> "saved"; is Of -> category.value }
    companion object { fun parse(key: String): DeckId = … }   // "all" | "saved" | 카테고리 id
}

data class Sign(
    val id: SignId,
    val korean: String,
    val pronunciation: String?,          // 표기와 같으면 null
    val romanization: String,
    val category: CategoryId,
    val loanword: Loanword?,             // FR-13
    val style: SignStyle,                // 그린 간판 규격 (PRD §4.5)
    val photoFocus: Focus?,              // 썸네일 자르기 기준점
)
data class Loanword(val word: String, val sourceLanguage: LanguageTag?)   // §12-3: 원어의 언어
data class Category(val id: CategoryId, val order: Int)
data class Language(val tag: LanguageTag, val nativeName: String, val englishName: String, val meaningFrom: LanguageTag?)
data class Photo(val assetPath: String, val isAi: Boolean)

data class SignText(val meaning: String, val note: String)    // 한 언어로 확정된 카드 문구
data class LanguagePack(                                       // i18n/<tag>.json 하나
    val tag: LanguageTag,
    val categoryTitles: Map<CategoryId, String>,
    val meanings: Map<SignId, String>,
    val notes: Map<SignId, String>,
    val glossWords: Map<String, String>,                       // "시장" → "Market"
    val glossPattern: String,                                  // "{name} {word}" / "{word} {name}"
)
data class Content(
    val signs: List<Sign>, val categories: List<Category>, val languages: List<Language>,
    val packs: Map<LanguageTag, LanguagePack>,
    val photos: Map<SignId, List<Photo>>,
)

// 사용자 데이터 — DataStore 전체를 하나의 불변 값으로 다룬다
data class UserData(
    val saved: Map<SignId, Long> = emptyMap(),                 // 저장 시각
    val decks: Map<DeckId, DeckProgress> = emptyMap(),
    val lastDeck: DeckId? = null,
    val best: Map<DeckId, BestScore> = emptyMap(),
    val quizzes: Map<DeckId, QuizSession> = emptyMap(),        // 진행 중인 퀴즈 (FR-84)
    val showRomanization: Boolean = true,
    val onboardingDone: Boolean = false,
    val hintFlipped: Boolean = false,
    val hintSwiped: Boolean = false,
)
data class DeckProgress(val order: List<SignId>? = null, val lastPosition: SignId? = null,
                        val finished: Boolean = false, val shuffled: Boolean = false)
data class BestScore(val percent: Int, val atMillis: Long)

// 퀴즈 — 보기는 카드 id만 저장하고, 글자는 그릴 때 현재 언어로 정한다(§12-2)
enum class QuestionType { SIGN_TO_MEANING, MEANING_TO_WORD, LISTEN_TO_WORD }   // A, B, C
data class Question(val sign: SignId, val type: QuestionType, val choices: List<SignId>)
data class QuizSession(
    val deck: DeckId, val questions: List<Question>, val index: Int = 0,
    val answer: Int? = null, val correct: Int = 0, val missed: List<SignId> = emptyList(),
    val retry: Boolean = false,
)
data class QuizResult(val deck: DeckId, val total: Int, val correct: Int, val percent: Int,
                      val grade: ScoreGrade, val missed: List<SignId>, val newBest: Boolean)
enum class ScoreGrade { PERFECT, GREAT, GOOD, KEEP_PRACTICING }
```

### 4.2 아웃바운드 포트
```kotlin
interface ContentSource { suspend fun load(): ContentLoad }          // signs + languages + packs
sealed interface ContentLoad {
    data class Loaded(val content: ContentData, val skipped: List<String>) : ContentLoad   // 잘못된 항목은 건너뜀
    data class Failed(val reason: String) : ContentLoad                                   // SCR-90
}
interface PhotoCatalog { suspend fun photos(ids: Set<SignId>): Map<SignId, List<Photo>> }
interface UserDataStore {
    val data: Flow<UserData>
    suspend fun update(transform: (UserData) -> UserData)            // 원자적 읽기-수정-쓰기
}
interface Speaker {                                                   // 내장 음성 파일(assets/audio)은 어댑터가 직접 관리
    val status: StateFlow<TtsStatus>                                  // CHECKING, READY, MISSING (기기 TTS)
    val playing: StateFlow<String?>                                   // 재생 중인 글자
    fun canSpeak(text: String, sign: SignId? = null): Boolean         // 그 카드의 음성 파일이 있거나 TTS 사용 가능
    fun speak(text: String, sign: SignId? = null)                     // 음성 파일 우선, 재생 중이면 처음부터
    fun stop()
}
interface ScanImage                                                   // 앱이 Bitmap으로 구현하는 표시용 인터페이스
interface TextRecognizer { suspend fun read(image: ScanImage): RecognitionResult }
sealed interface RecognitionResult { data class Lines(val lines: List<String>) : RecognitionResult; data object Failed : RecognitionResult }
interface Translator { suspend fun translate(texts: List<String>, to: LanguageTag): Map<String, String> }   // 못 하면 빈 Map
interface AppLanguage {
    val current: StateFlow<LanguageTag>
    fun set(tag: LanguageTag)
    fun systemPreferred(): List<LanguageTag>                          // 기기 언어 순서
}
fun interface Clock { fun nowMillis(): Long }
```

### 4.3 애플리케이션 서비스 (인바운드 포트)
| 서비스 | 주요 함수 | 요구사항 |
|---|---|---|
| `ContentService(source, photos)` | `load(): ContentState` · `content: StateFlow<Content?>` · `cards(deck, userData)` · `cover(deck)` | FR-20, FR-27, FR-91~93, §6.3 |
| `DeckService(content, store, random)` | `learnHome(lang): Flow<LearnHome>` · `open(deck, startId?): DeckSession?` · `moveTo(session, index, swiped)` · `toggleShuffle(session)` · `restartShuffled(session)` · `markFlipped()` | FR-1~8, FR-41~46, FR-102 |
| `SavedService(store, clock)` | `toggle(id): SaveToggle` · `undo(token)` · `saveAll(ids): Int` · `savedIds: Flow<List<SignId>>` | FR-50~53, FR-80 |
| `QuizService(content, store, speaker, random, clock)` | `home(lang): Flow<QuizHome>` · `start(deck): QuizStart` · `startRetry(deck, ids)` · `resume(deck)` · `startOver(deck)` · `answer(session, i)` · `next(session): QuizStep` · `quit(session): QuitOutcome` | FR-70~85 |
| `ScanService(recognizer, translator, content, matcher, glossary, romanizer)` | `translate(image, lang): ScanReport` | FR-113~121 |
| `SettingsService(store, appLanguage, content)` | `setShowRomanization(b)` · `resetProgress()` · `completeOnboarding()` · `languages()` · `setLanguage(tag)` · `currentLanguage` | FR-60~63, FR-101, FR-103 |

결과 타입(모두 `sealed`/`data`): `DeckSession(deck, ids, index)`, `LearnHome(continueCard?, tiles, totalSigns)`, `SaveToggle(nowSaved, undo)`, `QuizStart = Ready(session) | AskResume(saved, answered, total, correct) | Unavailable`, `QuizStep = Next(session) | Finished(result)`, `QuitOutcome(kept: Boolean)`, `ScanReport(hits, maybe, glossed, others)`.

### 4.4 정책·알고리즘 (순수 함수, prototype3와 같은 동작)

**DeckOrderPolicy** (FR-42, 43, 46)
1. `orderOf(base, progress)`: 저장된 순서가 없으면 원래 순서. 있으면 저장된 순서에서 **지금 없는 카드는 빼고**, 저장된 순서에 없는 새 카드는 **원래 순서대로 끝에 붙인다**.
2. `open(deck, startId?)`: 카드 0장이면 열 수 없음. `startId`가 없고 `finished`면 → 새로 섞고, `order=섞은 순서, shuffled=true, finished=false, lastPosition=첫 카드`. 시작 카드 = `startId ?: lastPosition`, 순서에 없으면 0번. `lastDeck=deck`, `lastPosition=시작 카드`를 저장한다.
3. `moveTo(index, swiped)`: `0..n`(n = 완료 페이지)로 자른다. 같은 위치면 아무것도 저장하지 않는다. 달라지면: 스와이프였으면 `hintSwiped=true`; `index < n`이면 `lastPosition`, `lastDeck` 저장; `index ≥ n−1`이면 `finished=true`.
4. `toggleShuffle`: 켜면 원래 순서를 섞어 저장, 끄면 저장된 순서를 지움. 어느 쪽이든 0번으로, `finished=false`, `lastPosition=첫 카드`.
5. `restartShuffled`: 현재 순서를 새로 섞어 저장, 0번, `shuffled=true`, `finished=false`.
6. Saved 카드 목록: 저장 시각 **최신순**, 데이터에 없는 id는 뺀다.

**LearnHome** (FR-41, 44): 이어서 보기 = `lastDeck`이 있고, 그 순서에서 `lastPosition`의 위치 `i > 0`이며 `finished=false`. 타일 = All + 카드가 1장 이상인 카테고리(`order` 순). 부제 = 방문 전 `n`, 방문 후 `n · (i+1)/n`, 진행률 = (i+1)/n. 커버 = 사진이 있는 첫 카드, 없으면 첫 카드.

**QuizGenerator** (FR-71~76)
1. 범위 카드를 섞어 `min(10, 개수)`장 고른다.
2. 유형 목록 = 소리를 낼 수 있는 카드가 하나라도 있으면 `[A, B, C]`, 아니면 `[A, B]`. 이 목록을 **섞어서 차례로 이어 붙여** 문제 수만큼 유형을 정한다(유형이 고르게 나옴).
3. 유형 C인데 그 카드를 `Speaker.canSpeak(korean, id)`로 읽을 수 없으면 B로 바꾼다.
4. 보기의 비교 글자: A는 현재 언어의 뜻, B·C는 한국어 단어. 오답 후보 = (같은 카테고리 카드 섞은 것) + (다른 카테고리 카드 섞은 것). 앞에서부터 보며 **정답·이미 고른 보기와 글자가 같은 것은 건너뛰고** 3개를 고른다.
5. 정답 + 오답을 섞는다. 전체 카드가 적어 오답이 3개가 안 되면 있는 만큼(보기 2~3개)으로 낸다.
6. 모든 섞기는 주입된 `Random`을 쓴다(같은 시드 → 같은 퀴즈).

**QuizSession 규칙** (FR-77~85)
- `answer(i)`: 이미 답했으면 그대로. 정답이면 `correct+1`, 아니면 `missed += sign`. 일반 회차면 저장.
- `next()`: 답하기 전에는 아무것도 안 함. 마지막이 아니면 `index+1, answer=null` 후 저장. 마지막이면 결과를 만든다.
- 결과: `percent = round(correct × 100 / total)`(0.5는 올림), `grade = ScoreGrade.of(percent)`(100 → PERFECT, 80~99 → GREAT, 50~79 → GOOD, 0~49 → KEEP_PRACTICING). **일반 회차만** 최고 기록을 다룬다: 이전 기록이 없거나 더 높으면 저장, `newBest = 이전 기록이 있고 그보다 높을 때`. 일반 회차를 끝내면 진행 저장을 지운다. **Retry 회차는 최고 기록·진행 저장에 영향 없음**(§12-1).
- 저장 규칙: 첫 문제를 답하기 전이면 저장을 지운다. Retry 회차는 저장하지 않는다.
- `quit()`: `kept = !retry && (index > 0 || answer != null)`. 저장 규칙대로 저장하고 `kept`를 돌려준다(DLG-01 문구·스낵바 결정).
- `start(deck)`: 저장된 퀴즈가 **유효**하면(모든 문제·보기 카드가 데이터에 있음) `AskResume(answered = index + (answer != null ? 1 : 0), total, correct)`, 아니면 저장을 지우고 새로 만든다.

**PronunciationLine** (FR-60, PRD §4.8.2): 발음 있음+로마자 켬 → `[식땅] · sikdang`, 발음 없음 → `sikdang`, 로마자 끔 → `[식땅]`, 둘 다 없음 → `null`(칩 숨김).

**TextResolver** (NFR-31, §8.4): `meaning(sign, lang)` = `pack(뜻 언어).meanings[sign]` → 없으면 `en` 팩. 뜻 언어 = `language.meaningFrom ?: lang` (한국어는 `meaningFrom = en`). `note`, `categoryTitle`도 같은 방식으로 `en`까지 대체. 끝까지 없으면 콘텐츠 검증에서 이미 걸러졌어야 한다(테스트로 보장).

**SignMatcher** (FR-114, 115, 121) — prototype3 `scanMatch`와 같은 규칙
1. 각 줄에서 한글·숫자·영문·공백 외 문자를 공백으로, 연속 공백은 하나로. 한글이 없는 줄은 버린다. 전체를 이어 붙이고 공백을 지운 `flat`을 만든다.
2. 일치(hits) = 카드 단어(공백 제거)가 `flat`에 들어 있는 카드. 그중 **더 긴 일치 카드 단어에 포함된 카드는 뺀다**(셀프 사진관 ⊃ 사진관 같은 경우).
3. 제안(maybe) = 일치하지 않은 카드 중 `landmarks`가 아니고 4음절 이상이며 `flat`의 어느 위치와 **한 글자만 다른** 카드(같은 길이 창). 긴 쪽 우선 규칙 적용 후, 일치 카드에 포함되거나 일치 카드와 같은 길이로 한 글자 차이인 카드는 뺀다.
4. 그 밖의 낱말(words) = 일치·제안이 **하나도 없을 때만**, 공백으로 나눈 2~8음절 한글 낱말 중 모든 글자가 `CommonHangul`(2,350자)에 드는 것, 사전 풀이에 이미 들어간 낱말 제외, 최대 3개.
5. 결과 순서: 일치·제안은 데이터 순서.

**SignGlossary** (FR-120)
1. 낱말 끝이 사전 단어로 끝나면 **가장 긴 사전 단어**를 고른다(지하철역 > 역).
2. 앞부분(이름)이 5음절 이상이면 거부. 사전 단어가 한 글자(역·궁)면 이름이 2음절 이상이어야 한다. 이름 글자는 모두 `CommonHangul`이어야 한다.
3. 이름이 없는 사전 단어 앞에, 사전에 걸리지 않는 4음절 이하 낱말이 있으면 붙여서 다시 본다("광양 시장" → 광양시장).
4. 일치 카드와 똑같은 낱말은 풀이하지 않는다. 같은 글자는 한 번만, 최대 4개.
5. 풀이 = 언어 팩의 `glossPattern`에 `{name}`(이름 로마자, 첫 글자 대문자)과 `{word}`(그 언어의 사전 뜻)를 넣는다. 이름이 없으면 `{word}`만.

**Romanizer** (FR-116) — prototype3 `romanize`와 같은 규칙
- 음절별 국어의 로마자 표기(초성·중성·종성 표). 다음 음절 초성이 `ㅇ`이면 받침을 넘긴다(연음: 음악 eumak, 서울역 seouryeok). `ㄹ + ㄹ/ㄴ` → `ll`(설날 seollal). `ㅁ·ㅇ + ㄹ` → `n`(종로 jongno). 한글이 아닌 글자는 그대로.
- 이 규칙에 없는 비음화·구개음화 등은 현재 **하지 않는다**(§9.3 TC-ROM의 "알려진 한계"로 고정해 두고, 바꿀 때는 prototype3와 함께 바꾼다).

**LanguageMatcher** (§8.3): 기기 언어 목록을 앞에서부터 보며 지원 언어와 맞춘다 — 정확히 같은 태그 → 같은 언어(ja-JP → ja, es-MX → es) → 중국어는 `zh-*` → `zh-CN`. 하나도 없으면 `BuildConfig.DEFAULT_LANGUAGE`.

---

## 5. 어댑터 설계 (`:app/adapter`)

| 어댑터 | 포트 | 구현 요점 | 테스트 |
|---|---|---|---|
| `AssetContentSource` | ContentSource | `assets/content/*.json` → DTO(kotlinx.serialization, `ignoreUnknownKeys=true`) → 검증(`ContentValidator`, 도메인) → 도메인 모델. 잘못된 항목은 건너뛰고 `skipped`에 사유. JSON 자체가 깨졌거나 카드 0장이면 `Failed` | JVM: 문자열 픽스처로 DTO·검증, 실제 assets 파일 무결성(TC-CNT) |
| `AssetLister`(내부 seam) | – | `AssetManager.list(path)`를 감싼 작은 interface. 사진 카탈로그·Speaker가 사용 → JVM 테스트에서 가짜 목록 주입 | – |
| `AssetPhotoCatalog` | PhotoCatalog | `photos/`·`photos/ai/` 파일 목록을 한 번 읽어 PRD §6.4.1 규칙(실제 우선, `-2` `-3` 연속, 확장자 4종)으로 짝짓기. 규칙 자체는 도메인 `PhotoResolver`(순수 함수) | JVM: TC-PHO |
| `DataStoreUserDataStore` | UserDataStore | Preferences 키 ↔ `UserData` 변환은 `UserDataCodec`(순수 함수). `update`는 `dataStore.edit { }` 한 번으로 원자적. 퀴즈 진행은 JSON 문자열 한 키에. 읽기 오류(`IOException`)는 빈 `UserData`로 대체하고 로그. `schemaVersion` 키로 이후 마이그레이션 | JVM: `PreferenceDataStoreFactory.create(produceFile = { 임시 파일 })`로 실제 DataStore 왕복 테스트 |
| `AndroidSpeaker` | Speaker | 시작할 때 `audio/` 목록을 읽어 둔다. 카드 id의 mp3가 있으면 `MediaPlayer`(assets FD). 없으면 `TextToSpeech`(ko-KR, 속도 0.9). TTS 초기화 결과로 `status` 갱신(1.5초 안에 응답 없으면 MISSING 판정 후 늦게 와도 갱신). 재생 시작/끝으로 `playing` 갱신. 화면 이동 시 ViewModel이 `stop()` | 기기 테스트(선택), 상태 전이는 JVM Fake로 |
| `MlKitTextRecognizer` | TextRecognizer | 사진을 긴 변 1600px로 줄여 `InputImage` → 한국어 인식기 → 줄 텍스트 목록. 예외 → `Failed` | 기기 테스트: 카드 사진 5장 인식 |
| `MlKitTranslator` | Translator | ko → 대상 언어 모델이 **이미 있으면** 번역, 없으면 Wi-Fi일 때만 내려받기를 시도하고 이번엔 빈 Map(화면은 로마자만). NFR-10 | 기기 테스트(선택) |
| `AppCompatAppLanguage` | AppLanguage | `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))`; `current`는 `getApplicationLocales()`가 비었으면 `LanguageMatcher` 결과 | 기기 테스트: 언어 바꾸면 문구 즉시 변경 |
| `SystemClock` | Clock | `System.currentTimeMillis()` | – |
| `AndroidHaptics` | (app 내부 interface `Haptics`) | 정답 20ms, 오답 20·60·20ms (`Vibrator`, 시스템 설정 따름) | – |
| `SystemActions` | (app 내부) | TTS 설정 열기(`com.android.settings.TTS_SETTINGS`), 라이선스 화면, 앱 종료 | – |

`BitmapScanImage(bitmap)`이 `ScanImage`를 구현한다. CameraX 촬영·Photo Picker 결과는 화면(UI)에서 Bitmap으로 만든 뒤 `ScanViewModel`에 넘긴다.

---

## 6. UI 설계 (Compose)

### 6.1 화면 하나의 구조 (모든 화면 공통)
```kotlin
data class ViewerUiState(...)                       // 불변, 화면에 그릴 모든 것
sealed interface ViewerAction { data object Flip : ViewerAction; data class Move(val index: Int, val swiped: Boolean) : ViewerAction; … }
sealed interface ViewerEffect { data class Snackbar(val message: UiText, val undo: UndoToken?) : ViewerEffect; data object Close : ViewerEffect }

class ViewerViewModel(savedState: SavedStateHandle, private val decks: DeckService,
                      private val saved: SavedService, private val speaker: Speaker) : ViewModel() {
    val state: StateFlow<ViewerUiState>
    val effects: Flow<ViewerEffect>
    fun onAction(action: ViewerAction)
}

@Composable fun ViewerRoute(vm: ViewerViewModel = viewModel(factory = …)) { … ViewerScreen(state, vm::onAction) }
@Composable fun ViewerScreen(state: ViewerUiState, onAction: (ViewerAction) -> Unit)   // 상태 없음 → 미리보기·UI 테스트 쉬움
```
- `UiText`: 문구 리소스 id + 인자(`UiText.Res(R.string.snack_saved)`, `UiText.Plural(...)`). ViewModel은 `Context` 없이 문구를 정하고, 화면이 `stringResource`로 바꾼다(규칙 D1·C2).
- 카드 뜻·설명처럼 **콘텐츠 문구**는 ViewModel이 `TextResolver`로 현재 언어 글자를 넣는다. 언어가 바뀌면 `AppLanguage.current`를 `combine`해 자동으로 다시 만든다.

### 6.2 화면 ↔ 경로 ↔ ViewModel ↔ 서비스
| PRD 화면 | 경로(`@Serializable`) | ViewModel | 쓰는 서비스·포트 |
|---|---|---|---|
| SCR-00 | (SplashScreen API) | `AppViewModel` | ContentService, UserDataStore |
| SCR-01 | `Onboarding(first: Boolean)` | `OnboardingViewModel` | ContentService(배경 사진 4장), SettingsService |
| SCR-02 | `Language(first: Boolean)` | `LanguageViewModel` | SettingsService |
| SCR-10 | `Tabs` → `Learn` | `LearnViewModel` | DeckService.learnHome |
| SCR-11/12 | `Viewer(deck: String, startId: String?)` | `ViewerViewModel` | DeckService, SavedService, Speaker |
| SCR-20 | `Tabs` → `QuizHome` | `QuizHomeViewModel` | QuizService.home |
| SCR-21 | `Quiz(deck: String, retryIds: List<String>?)` | `QuizViewModel` | QuizService, Speaker, Haptics |
| SCR-22 | `Result(deck, total, correct, missed: List<String>, newBest)` | `ResultViewModel` | SavedService, ContentService |
| SCR-30 | `Tabs` → `Saved` | `SavedViewModel` | SavedService, DeckService |
| SCR-40 | `Settings` | `SettingsViewModel` | SettingsService, Speaker.status |
| SCR-50 | `Scan(mode: ScanMode)` | `ScanViewModel` | ScanService |
| SCR-90 | `Error` | `AppViewModel` | ContentService |

- 결과 화면은 결과 값을 경로 인자로 받는다(퀴즈 화면을 **대체**하며 이동, PRD §4.3.4). 프로세스가 죽었다 살아나도 그대로 그린다.
- 하단 탭 3개는 한 `Tabs` 화면 안의 상태로 두고, 탭 전환은 크로스페이드 150ms.
- 뒤로가기 규칙(PRD §4.3.3)은 `BackHandler`로 구현하고 UI 테스트로 확인한다.

### 6.3 상태 보존
- 화면 회전은 없음(세로 고정, NFR-33). 언어 변경으로 Activity가 다시 만들어져도 ViewModel은 남는다.
- 프로세스가 죽었다 살아나는 경우: 카드 뷰어 위치는 `SavedStateHandle["index"]` + 저장된 `lastPosition`, 퀴즈는 `UserData.quizzes`(FR-84)에서 복원. Retry 회차만 처음으로 돌아갈 수 있다(허용).

### 6.4 디자인 시스템 구현 (`ui/theme`, `ui/component`)
- `GanpanColors`(PRD §4.2.1의 토큰 이름 그대로) · `GanpanTypography`(Nunito·Jua·시스템 한글) · `GanpanShapes` · `Edge`(입체 테두리 두께) · `GanpanTheme { }` → `CompositionLocal`로 제공. `MaterialTheme`의 `colorScheme`도 토큰으로 채워 기본 컴포넌트가 어긋나지 않게 한다.
- 입체 버튼: `Modifier.edge(color, height)` = `drawBehind`로 아래쪽에 같은 모양을 그리고, `interactionSource`의 눌림 상태에서 `offset(y = 3.dp)`·테두리 1~2dp(80ms).
- 공통 컴포넌트(PRD §4.4 CMP 번호와 이름을 맞춘다): `GanpanTopBar`, `GanpanBottomBar`, `SignImage`(사진/그린 간판), `SignBoard`(4종), `FilledEdgeButton`, `TonalEdgeButton`, `OutlineEdgeButton`, `GanpanTextButton`, `GanpanProgressBar`, `HeartButton`, `SpeakButton`, `GanpanChip`, `EmptyState`, `ContinueCard`, `CategoryTile`, `HintPill`, `RoundIconButton`, `GanpanSwitch`.
- 카드 뒤집기: `graphicsLayer { rotationY; cameraDistance = 12 * density }`는 **회전하는 동안만** 적용하고, 끝나면 평면 레이어로 그린다(FR-11, 흐려짐 방지).
- 페이저: `HorizontalPager`(카드 수 + 완료 페이지 1), 뷰어 영역은 `LayoutDirection.Ltr` 고정(PRD §8.3). 경계 고무줄 효과는 Pager 기본 오버스크롤을 쓴다.
- 모든 컴포넌트는 `@Preview`(한국어·영어·일본어, 글꼴 200%)를 둔다.

### 6.5 접근성 구현 규칙
- 아이콘 버튼은 `contentDescription`에 문구 리소스(PRD §4.16). 장식은 `null`.
- ♡는 상태에 따라 `contentDescription`을 "Save sign"/"Remove from saved"로 바꾸고 `toggleableState`로 눌림 상태를 알린다. 퀴즈 보기는 `Role.Button` + 답한 뒤 "correct"/"your answer, incorrect" 설명(PRD §4.16).
- 카드 뷰어: `semantics { customActions(이전/다음) }` + ‹ › 버튼(NFR-24).
- 글꼴 크기는 `sp`, 고정 높이 대신 최소 높이(`heightIn(min = …)`) — 글꼴 200%에서 잘리지 않게(NFR-23).

---

## 7. 데이터 설계

### 7.1 `assets/content/` 구성
```
content/
├── signs.json          # 언어와 무관한 카드·카테고리 데이터
├── languages.json      # 지원 언어 목록 (화면 SCR-02 순서)
└── i18n/
    ├── en.json  ko.json  es.json  ja.json  zh-CN.json   # 언어별 카드·카테고리 문구 + 사전
```
PRD §6.2의 "한 파일에 언어 맵" 예시를 **언어별 파일로 나눈 것**이다(PRD도 함께 갱신). 언어 하나 추가 = 파일 하나 추가.

### 7.2 `signs.json` (언어 중립)
```json
{
  "version": 1,
  "categories": [ { "id": "food", "order": 1 }, … ],
  "signs": [
    { "id": "sikdang", "korean": "식당", "pronunciation": "식땅", "romanization": "sikdang",
      "category": "food", "loanword": null,
      "style": { "type": "storefront", "background": "#B71C1C", "foreground": "#FFFFFF",
                 "border": "#FFD54F", "subText": "☎ 02-123-4567" },
      "photoFocus": null },
    { "id": "kape", …, "loanword": { "word": "café", "language": "fr" } }
  ]
}
```

### 7.3 `i18n/<tag>.json`
```json
{
  "tag": "es",
  "categories": { "food": "Comer y beber", "shopping": "Tiendas y compras", … },
  "signs": {
    "sikdang": { "meaning": "Restaurante", "note": "Es la palabra para «sitio donde comer». …" }
  },
  "gloss": { "pattern": "{word} {name}", "words": { "시장": "Mercado", "공원": "Parque", … } }
}
```
- `ko.json`에는 `meaning`이 없다(한국어 UI는 영어 뜻, `languages.json`의 `meaningFrom: "en"`). 카테고리 이름·설명은 한국어.
- `en.json`은 모든 카드의 `meaning`·`note`, 모든 사전 낱말이 있는 **기준 팩**이다(대체용).

### 7.4 `languages.json`
```json
[
  { "tag": "ko",    "nativeName": "한국어",   "englishName": "Korean",                "meaningFrom": "en" },
  { "tag": "en",    "nativeName": "English", "englishName": "English" },
  { "tag": "es",    "nativeName": "Español", "englishName": "Spanish" },
  { "tag": "ja",    "nativeName": "日本語",   "englishName": "Japanese" },
  { "tag": "zh-CN", "nativeName": "简体中文", "englishName": "Chinese (Simplified)" }
]
```
SCR-02는 이 순서로 보여주고, `englishName == nativeName`이면 영어 이름을 생략한다.

### 7.5 콘텐츠 만들기 — 변환 스크립트
`tools/export/export-content.js`(Node)가 `design/prototype3.html`(`SIGNS`, `CATS`, `NOTE_KO`, `CAT_KO`, `GLOSS`)와 `design/i18n.js`(`cards`, `cats`, `gloss`)를 읽어 `app/src/main/assets/content/*.json`을 만든다. **손으로 옮겨 적지 않는다**(복사 실수 방지). 만든 뒤 `ContentIntegrityTest`를 돌린다. 카드를 고칠 때는 원본(프로토타입 데이터)을 고치고 다시 변환한다.

### 7.6 DataStore 키 (PRD §6.1)
| 키 | 형식 |
|---|---|
| `schemaVersion` | Int (현재 1) |
| `savedIds` | String — `id=시각` 쉼표 목록 (예: `yakguk=1792497684374,chulgu=…`) |
| `lastPosition.<key>` | String (카드 id) |
| `deckOrder.<key>` | String (쉼표로 이은 카드 id 목록) |
| `deckFinished.<key>` · `shuffle.<key>` | Boolean |
| `lastDeck` | String (`all` · `saved` · 카테고리 id) |
| `quizBest.<key>` | String `percent@millis` |
| `quizProgress.<key>` | String — `QuizSession` JSON (어댑터의 DTO로 직렬화) |
| `showRomanization`, `onboardingDone`, `hintFlipped`, `hintSwiped` | Boolean |

- 변환은 `UserDataCodec`(순수 함수, JVM 테스트)이 맡는다. 알 수 없는 키는 무시, 깨진 값은 그 항목만 버린다.
- `<key>` = `DeckId.key`(`all` · `saved` · 카테고리 id). 키 이름은 PRD §6.1과 같다.
- 기록 초기화(FR-61) = `savedIds`, `lastPosition.*`, `deckOrder.*`, `deckFinished.*`, `shuffle.*`, `lastDeck`, `quizBest.*`, `quizProgress.*` 삭제. 나머지 유지.

### 7.7 콘텐츠 검증 규칙 (`ContentValidator`, 도메인)
| 규칙 | 위반 시 |
|---|---|
| 카드 필수 필드(`id`, `korean`, `romanization`, `category`, `style.type`, `style.background`, `style.foreground`) | 그 카드 건너뜀 |
| `id` 형식 `^[a-z0-9]+(-[a-z0-9]+)*$`, 중복 없음 | 두 번째부터 건너뜀 |
| `category`가 정의됨 | 건너뜀 |
| 색상 `#RRGGBB` | 건너뜀 |
| `style.type` 4종 중 하나, `shape`는 `circle`/`rect` | 건너뜀 |
| 카테고리 `id`가 `all`·`saved`가 아님, `order` 중복 없음 | 그 카테고리(와 카드) 건너뜀 |
| `en` 팩에 모든 카드의 `meaning`·`note`, 모든 카테고리 이름 | 앱: 그 카드 건너뜀 / 테스트: 실패 |
| 남은 카드 0장, JSON 파싱 실패 | `Failed` → SCR-90 |

---

## 8. 다국어 설계

### 8.1 원칙
| ID | 원칙 |
|---|---|
| **L1** | **언어 추가 = 파일 추가.** 코드를 고치지 않는다(C1). 지원 언어 목록은 `languages.json` 한 곳 + 안드로이드가 요구하는 `locales_config.xml` |
| **L2** | 문구는 종류별로 정해진 곳에만 둔다(§8.2). 코드에서 문자열을 이어 붙여 문장을 만들지 않는다 — 어순이 언어마다 다르다(`%1$s` 위치 인자 사용) |
| **L3** | **직역 금지, 현지화(transcreation).** 그 언어를 쓰는 사람이 평소 보는 앱 말투와 단어, 그 나라에 있는 비슷한 것으로 설명한다(§8.7) |
| **L4** | 학습 대상(한국어 단어·간판 글자·로마자)은 번역하지 않는다. 설명·뜻·UI만 현지화한다 |
| **L5** | 숫자·날짜·복수형은 그 언어 규칙(안드로이드 `plurals`, 지역 날짜 형식)으로 만든다 |
| **L6** | 글자가 길어져도 깨지지 않는 화면(고정 폭 금지, 줄바꿈·말줄임 규칙)과, 다른 문자(아랍어 등 오른쪽→왼쪽)를 고려한 레이아웃(`start`/`end`, 자동 반전 아이콘) |

### 8.2 문구의 종류와 위치
| 종류 | 위치 | 예 | 누가 고치나 |
|---|---|---|---|
| UI 문구·접근성 문구 | `res/values-<언어>/strings.xml` (`plurals` 포함) | 버튼, 제목, 대화상자, 스낵바, TalkBack | 개발 + 번역 검수 |
| 카드 뜻·설명, 카테고리 이름 | `assets/content/i18n/<tag>.json` | Restaurante, グルメ | 콘텐츠 작업 |
| 사진 번역 낱말 사전 + 어순 | 같은 파일의 `gloss` | 시장 → Mercado, `{word} {name}` | 콘텐츠 작업 |
| 언어 이름 | `languages.json` | Español / Spanish | 콘텐츠 작업 |
| 외래어 원어의 언어 이름 | 안드로이드 `Locale.getDisplayLanguage(uiLocale)` | francés, フランス語, 法语 | 자동 |
| 날짜 | `DateFormat.getBestDateTimePattern(locale, "MMMd")` | Oct 7 · 10월 7일 · 7 oct · 10月7日 | 자동 |

- 런처 이름 `app_name`("Ganpan Change")은 모든 언어 같음(`translatable="false"`). 화면 제목은 `app_title`(한국어만 "간판체인지").
- 프로토타입 전용 문구(`proto*`, `scanSample*`, `scanFail`)는 옮기지 않는다(PRD §1.5).

### 8.3 앱 언어 정하기
1. 사용자가 SCR-02나 설정에서 고른 언어(`AppCompatDelegate` 저장값)가 있으면 그것.
2. 없으면 기기 언어 목록을 `LanguageMatcher`로 맞춤(§4.4).
3. 그래도 없으면 `BuildConfig.DEFAULT_LANGUAGE`(디버그 `ko`, 출시 `en`).
- 매니페스트: `android:localeConfig="@xml/locales_config"`, API 32 이하용 `AppLocalesMetadataHolderService`(`autoStoreLocales=true`). `MainActivity`는 `AppCompatActivity`.
- 언어를 바꾸면 Activity가 다시 만들어지고, ViewModel은 `AppLanguage.current`를 보고 카드 문구를 다시 만든다 — **바로 반영**(FR-103, UI 테스트).

### 8.4 카드 뜻은 어느 언어로?
- 기본: 뜻·설명 모두 **UI 언어**.
- 예외 — 그 언어로 뜻을 보여주는 것이 학습에 의미가 없는 경우: `languages.json`의 `meaningFrom`. 한국어 UI는 `meaningFrom: "en"`(한국어 단어의 뜻을 한국어로 보여주면 퀴즈가 무의미). 설명(note)은 한국어.
- 어느 팩에 그 카드 문구가 없으면 `en`으로 대체한다. 단, 출시 전 테스트(TC-L10N-05)가 빠진 것을 모두 잡는다.

### 8.5 서식 규칙
| 항목 | 규칙 |
|---|---|
| 개수 | `plurals`: `signs_count`(en `%d sign`/`%d signs`, es `%d letrero`/`%d letreros`, ko·ja·zh는 `other` 하나) |
| 위치 | `sign_position` "%1$d / %2$d", `sign_of` "Sign %1$d of %2$d" / "全%2$d枚中 %1$d枚目"처럼 인자 순서를 언어가 정함 |
| 따옴표 | 언어별 기호: en “ ” / es « » / ja 「 」 / zh “ ” / ko ' ' |
| 외래어 칩 | `loanword_from` = `%1$s`(원어 언어 이름) + `%2$s`(낱말) — en "from %2$s", ko "%2$s에서 온 말", es "viene del %1$s «%2$s»", ja "%1$sの「%2$s」が由来", zh "来自%1$s“%2$s”" |
| 사전 풀이 | `gloss.pattern` (en·ja·zh `{name} {word}`, es `{word} {name}`) |
| 날짜 | §8.2 |
| 퍼센트 | `"%1$d%%"` — 언어에 따라 앞뒤 공백·기호가 다르면 그 언어 파일에서 정한다 |

### 8.6 글꼴·길이·방향
- Nunito: 라틴 문자(영어·스페인어). Jua: 한국어 학습 단어. 그 밖(일본어·중국어 UI, 한글 UI)은 시스템 글꼴. 글꼴에 없는 글자는 시스템 글꼴로 자동 대체된다 — 새 언어(태국어·베트남어 등)는 **화면 캡처로 깨짐을 확인**한다.
- 같은 문구가 언어마다 2배 이상 길어질 수 있다(스페인어 "Mostrar la pronunciación en letras latinas"). 버튼·칩은 최소 높이 + 최대 2줄 또는 말줄임을 정해 두고, 디버그 빌드의 **가짜 언어 en-XA(길고 악센트 붙은 글자)·ar-XB(오른쪽→왼쪽)**로 모든 화면을 확인한다.
- 오른쪽→왼쪽 언어가 추가되면 레이아웃은 자동 반전되지만, 카드 넘기기 방향은 고정(LTR, PRD §8.3)하고 ‹ › 아이콘은 반전하지 않는다.

### 8.7 현지화 가이드 — "직역하지 말고, 그 나라 말로"
**작성 원칙**
1. 문장을 단어 단위로 옮기지 않는다. **무엇을 알려주려는지**를 그 나라 사람이 평소 쓰는 말로 다시 쓴다.
2. 한국에만 있는 개념은 **그 나라에 있는 비슷한 것에 빗대어** 설명한다. 한국어 이름은 남긴다.
3. 그 나라 앱에서 흔히 쓰는 표현을 쓴다(버튼·안내 문구의 길이와 말투).
4. 문화 차이로 오해가 생기는 표기는 풀어서 설명한다(할인율 표기 등).
5. 짧고 친근하게. 같은 개념은 언제나 같은 용어(아래 용어집)로.
6. 사실을 지어내지 않는다(예: 외래어의 원어를 확인하고 쓴다 — §12-3).

**언어별 문체**
| 언어 | 말투 | 지역 | 표기 |
|---|---|---|---|
| English | 친근한 반말체, 짧은 문장, 문장형 대문자(Sentence case) | 미국 영어 기준 | “ ”, 숫자·날짜 en-US |
| 한국어 (개발용) | 해요체 | – | ' ' |
| Español | **tú**(친근), 스페인·중남미 모두 자연스러운 중립 표현, vosotros·지역 속어 금지 | es-ES 날짜, 중립 어휘 | « », ¿ ¡ |
| 日本語 | です・ます체, 딱딱하지 않게. 외래어는 カタカナ | 일본 | 「 」, 전각 문장부호 |
| 简体中文 | 짧고 활기찬 앱 말투(打卡·大头贴 같은 생활 어휘) | 중국 본토 | “ ”, 중국어 문장부호 |

**용어집** (이 표와 다르게 번역하지 않는다)
| 개념 | English | 한국어 | Español | 日本語 | 简体中文 |
|---|---|---|---|---|---|
| 카테고리 | Categories | 카테고리 | Temas | カテゴリー | 分类 |
| 전체 | All Signs | 전체 | Todos los letreros | すべての看板 | 全部招牌 |
| 저장(탭) | Saved | 저장 | Favoritos | お気に入り | 收藏 |
| 저장한 카드 | Saved | 저장한 카드 | Mis favoritos | お気に入り | 我的收藏 |
| 학습(탭) | Learn | 학습 | Aprender | 学習 | 学习 |
| 퀴즈 | Quiz | 퀴즈 | Test | クイズ | 小测验 |
| 이어서 보기 | Continue | 이어서 보기 | Seguir donde lo dejaste | 続きから | 接着看 |
| 섞기 | Shuffle | 섞기 | Barajar | シャッフル | 打乱顺序 |
| 섞어서 처음부터 | Shuffle & start over | 섞어서 처음부터 | Barajar y volver a empezar | シャッフルして最初から | 打乱顺序重新开始 |
| 틀린 문제 다시 풀기 | Retry mistakes | 틀린 문제 다시 풀기 | Repetir los fallos | まちがえた問題に再挑戦 | 再做一遍错题 |
| 최고 기록 | New best! | 최고 기록! | ¡Nuevo récord! | 自己ベスト更新! | 刷新纪录! |
| 사진 번역 | Photo translate | 사진 번역 | Traducir con foto | 写真で翻訳 | 拍照翻译 |
| 로마자 표기 | romanization | 로마자 표기 | pronunciación en letras latinas | ローマ字の読み | 罗马音 |
| 한국어 음성 | Korean voice | 한국어 음성 | Voz en coreano | 韓国語の読み上げ音声 | 韩语语音 |
| 저장 아이콘 | ♡ | ♡ | ♡ | ♡ | ♡ |

**문화에 맞춘 예** (현재 콘텐츠에서)
| 원문 | 직역하면 | 현지화 |
|---|---|---|
| 노래방 | 歌の部屋 | カラオケボックス (일본에 같은 것이 있음) |
| 찜질방 | 蒸し部屋 | 韓国式スーパー銭湯 |
| 셀프 사진관 | 自助照相馆 | 自助照相馆(大头贴) — 중국에서 통하는 말을 함께 |
| 30% 할인 | 30%折扣 | 打七折 (중국은 "남는 비율"로 말함) |
| 편의점 | Tienda de conveniencia | Tienda 24 horas (스페인어권 일상어) |
| 퀴즈 | Cuestionario | Test (스페인 앱에서 흔한 말) |
| 덱 | Mazo | Temas / カテゴリー / 分类 |

**작업 절차**
1. 원문(영어·한국어)을 쓸 때 `strings.xml`에 **맥락 주석**을 단다: 어디에 나오는지, 최대 길이, 인자 뜻. 예: `<!-- 카드 뷰어 하단 알약. 한 줄, 약 30자 이내. -->`
2. 번역(사람 또는 AI)에 "직역 금지, 현지 앱 말투, 용어집 준수, 한국 고유 개념은 현지의 비슷한 것으로" 지시를 붙인다.
3. **원어민 검수** — 아래 체크리스트.
4. 디버그 빌드에서 그 언어로 모든 화면을 캡처해 넘침·잘림을 확인한다.
5. 새로 정한 용어는 용어집에 추가한다.

**원어민 검수 체크리스트**
- [ ] 그 나라 사람이 앱에서 실제로 보는 말투인가? (번역투·직역 없음)
- [ ] 한국 고유의 것을 이해할 수 있는 비유가 있는가?
- [ ] 용어집과 같은 용어인가?
- [ ] 버튼·칩이 화면에서 잘리지 않는가? (캡처 확인)
- [ ] 숫자·날짜·복수형·따옴표가 그 언어 규칙인가?
- [ ] 사실(외래어 원어, 문화 설명)이 맞는가?
- [ ] 한국어 학습 단어·간판 글자를 번역하지 않았는가?

### 8.8 새 언어 추가 절차 (예: 프랑스어 `fr`)
1. `assets/content/languages.json`에 `{ "tag": "fr", "nativeName": "Français", "englishName": "French" }` 추가.
2. `assets/content/i18n/fr.json` — 카테고리 6개, 카드 60장 뜻·설명, 사전 73낱말, `gloss.pattern`.
3. `res/values-fr/strings.xml` — 영어 파일의 모든 키(복수형 포함).
4. `res/xml/locales_config.xml`에 `fr`, `build.gradle.kts`의 언어 필터에 `fr`.
5. `./gradlew test` — 다국어 테스트(TC-L10N)가 빠진 키·인자 불일치·용어집 누락을 모두 알려준다.
6. §8.7 검수 + 캡처 확인. **Kotlin 코드 수정 없음**(TC-EXT-03이 보장).

### 8.9 다국어 테스트 (자동)
§9.3의 TC-L10N 참고: 키 동일성, 인자 동일성, 복수형, 빈 문구 금지, 언어 목록 ↔ 리소스 폴더 ↔ 콘텐츠 팩 ↔ `locales_config` 일치, 카드·카테고리·사전 완전성, 금지 문자(☆), 외래어 언어 규칙, 날짜 형식.

---

## 9. 테스트 설계

### 9.1 테스트 종류와 위치
| 층 | 위치 | 도구 | 무엇을 | 비중 |
|---|---|---|---|---|
| 도메인 정책·서비스 | `domain/src/test` | JUnit4, kotlin-test, coroutines-test, Turbine | 규칙 전부 (§4.4) | 가장 많음 |
| ViewModel | `app/src/test` | 같은 도구 + `MainDispatcherRule` | 화면 상태·효과 | 많음 |
| 어댑터 | `app/src/test` (JVM) | 실제 DataStore(임시 파일), JSON 문자열, 가짜 `AssetLister` | 변환·저장·파일 규칙 | 보통 |
| 콘텐츠·다국어·아키텍처 | `app/src/test` (JVM) | 파일을 읽어 검사 | 데이터 무결성, 규칙 위반 | 보통 |
| UI | `app/src/androidTest` | Compose UI Test, `TestAppContainer` | 사용자 흐름 | 핵심 흐름만 |
| 기기 연동 | `app/src/androidTest` | 실제 ML Kit·TTS·카메라 | 연결 확인 | 최소 |
| 수동 | 에뮬레이터 + Galaxy S20 | 체크리스트 §9.5 | 눈으로 보는 품질 | 출시 전 |

### 9.2 Fake (`domain/src/testFixtures`)
| Fake | 동작 |
|---|---|
| `FakeUserDataStore(initial)` | `MutableStateFlow<UserData>`. `update`는 즉시 반영. 쓰기 횟수 기록(`writes`) |
| `FakeContentSource` / `TestContent` 빌더 | `testContent { category("food") { sign("sikdang", "식당") … } }`로 작은 콘텐츠를 빠르게 만듦. 실패 결과도 지정 가능 |
| `FakePhotoCatalog` | 지정한 사진 목록 |
| `FakeSpeaker` | 음성 파일이 있는 카드·TTS 여부 지정(`canSpeak`), `spoken` 기록, `status` 바꾸기 |
| `FakeTextRecognizer` | 정해진 줄 목록 또는 `Failed` |
| `FakeTranslator` | 정해진 사전, 또는 항상 빈 Map |
| `FakeAppLanguage` | `current` 바꾸기, `set` 기록, 기기 언어 지정 |
| `FixedClock(t)` | 고정 시각, `advance(ms)` |
| 시드 난수 | `Random(42)` — 테스트마다 시드 명시 |

### 9.3 테스트 케이스 카탈로그
기대값은 prototype3를 실제로 돌려 확인한 값이다(로마자·간판 찾기). ✱ = 설계 중에 찾아 prototype3도 함께 고친 동작(§12).

**TC-CNT 콘텐츠 로드·검증** (FR-91~94, §7.7)
| ID | 조건 | 기대 |
|---|---|---|
| CNT-01 | 실제 `assets/content` | 카드 60, 카테고리 6, 언어 5, skipped 0 |
| CNT-02 | 카드에 `korean` 없음 | 그 카드만 건너뜀, skipped에 id·사유 |
| CNT-03 | 같은 id 두 번 | 두 번째 건너뜀 |
| CNT-04 | 없는 category | 건너뜀 |
| CNT-05 | 색 `#B71C1` (5자리) | 건너뜀 |
| CNT-06 | `style.type: "neon"` | 건너뜀 |
| CNT-07 | 카테고리 id `all` 또는 `saved` | 그 카테고리와 카드 건너뜀 |
| CNT-08 | 카테고리 `order` 중복 | 뒤의 카테고리 건너뜀 |
| CNT-09 | JSON 문법 오류 | `Failed` → SCR-90 |
| CNT-10 | 유효 카드 0장 | `Failed` |
| CNT-11 | 알 수 없는 필드 추가 | 무시하고 정상 로드 |
| CNT-12 | `en` 팩에 어떤 카드의 `meaning` 없음 | 앱: 그 카드 건너뜀 / 무결성 테스트: 실패 |
| CNT-13 | id 형식 `Sik_dang` | 건너뜀 |

**TC-TXT 문구 고르기** (NFR-31, §8.4)
| ID | 조건 | 기대 |
|---|---|---|
| TXT-01 | es UI, sikdang | 뜻 "Restaurante", 설명 스페인어 |
| TXT-02 | ko UI, sikdang | 뜻 "Restaurant"(en), 설명 "밥 먹는 곳을 두루 이르는 말. …" |
| TXT-03 | ja 팩에 어떤 카드 note 없음 | en note |
| TXT-04 | 카테고리 food, ko | "음식점" |
| TXT-05 | 카테고리 food, zh-CN | "美食" |
| TXT-06 | All/Saved 이름 | 문구 리소스(`deck_all`, `deck_saved`)로, 콘텐츠 팩이 아님 |
| TXT-07 | 언어를 ja로 바꿈 | 열려 있는 화면의 뜻이 즉시 일본어로(ViewModel 테스트) |

**TC-PRON 발음 칩** (FR-60)
| ID | 발음 / 로마자 설정 | 기대 |
|---|---|---|
| PRON-01 | 식땅 / 켬 | `[식땅] · sikdang` |
| PRON-02 | 없음 / 켬 | `bunsik` |
| PRON-03 | 식땅 / 끔 | `[식땅]` |
| PRON-04 | 없음 / 끔 | `null`(칩 숨김) |

**TC-PHO 사진 짝짓기** (FR-20, 25, 27, PRD §6.4.1)
| ID | 파일 목록 | 기대 |
|---|---|---|
| PHO-01 | `sikdang.jpg` | 실제 1장 |
| PHO-02 | `sikdang.jpg, sikdang-2.jpg, sikdang-3.webp` | 실제 3장, 이 순서 |
| PHO-03 | `sikdang.jpg, sikdang-3.jpg` | 1장(-2가 없으면 -3부터 무시) |
| PHO-04 | `sikdang.jpg` + `ai/sikdang.png` | 실제만, isAi=false |
| PHO-05 | `ai/sikdang.png`만 | AI 1장, isAi=true |
| PHO-06 | 없음 | 빈 목록 → 그린 간판 |
| PHO-07 | `sikdang.jpeg`, `.png`, `.webp`, `.gif` | jpeg/png/webp 인정, gif 무시 |
| PHO-08 | `sikdang-2.jpg`만(첫 장 없음) | 실제 0장 → AI 확인 |
| PHO-09 | 퀴즈 유형 A, 사진 3장, 시드 고정 | 같은 사진, 같은 문제에서 다시 그려도 유지 |
| PHO-10 | `hotelx.jpg`, `hotel-x.jpg` | hotel 카드 사진으로 잡히지 않음(정확한 이름 규칙만) |

**TC-DECK 카드 순서·위치** (FR-1~8, 42, 43, 46, 102)
| ID | 조건 | 기대 |
|---|---|---|
| DECK-01 | 처음 연 food | 원래 순서, 0번, lastDeck=food, lastPosition=첫 카드 |
| DECK-02 | 7번째(index 6)에서 나가고 다시 열기 | index 6, 같은 순서 |
| DECK-03 | 섞기 켬(시드 42) | 순서 바뀜, index 0, shuffled=true, order 저장, finished=false |
| DECK-04 | 섞기 끔 | 원래 순서, order 삭제, index 0 |
| DECK-05 | 마지막 카드(index n−1)로 이동 | finished=true |
| DECK-06 | finished인 food를 다시 열기 | 새로 섞인 순서, index 0, shuffled=true, finished=false |
| DECK-07 | finished인 food를 startId로 열기 | 섞지 않음, 그 카드부터, finished 그대로 |
| DECK-08 | 완료 페이지에서 Shuffle & start over | 새 순서(이전과 다름, 시드 고정), index 0, 스낵바 Shuffled |
| DECK-09 | 저장된 순서에 없는 새 카드 추가 | 순서 끝에 붙음 |
| DECK-10 | 저장된 순서의 카드 삭제 | 빠짐, 나머지 순서 유지 |
| DECK-11 | lastPosition 카드가 삭제됨 | 0번부터 |
| DECK-12 | 카드 0장 카테고리 | 열 수 없음(`null`) |
| DECK-13 | 1장 카테고리에서 완료 페이지로 | finished=true |
| DECK-14 | moveTo(−1), moveTo(n+3) | 0, n으로 자름 |
| DECK-15 | 같은 index로 moveTo | 저장 횟수 변화 없음 |
| DECK-16 | 스와이프로 이동 / 버튼으로 이동 | hintSwiped=true / 변화 없음 |
| DECK-17 | 뒤집기 1회 + 스와이프 1회 | 힌트 영구 숨김 |
| DECK-18 | 완료 페이지(index n) | 위치 "Done", 진행률 100%, 다음 버튼 비활성, 힌트 숨김 |
| DECK-19 | 0번 | 이전 버튼 비활성 |
| DECK-20 | Saved: 저장 시각 3,1,2 | 3→2→1 순서 |
| DECK-21 | Saved에 데이터에 없는 id | 무시 |
| DECK-22 | Saved에서 카드 저장 해제 | 지금 화면에는 남아 있고, 다음에 열면 빠짐 |
| DECK-23 | 뒷면 상태에서 다음 카드로 | 다음 카드는 앞면, 이전 카드는 300ms 뒤 앞면 |

**TC-HOME Learn 탭** (FR-40, 41, 44)
| ID | 조건 | 기대 |
|---|---|---|
| HOME-01 | lastDeck 없음 | 이어서 보기 없음 |
| HOME-02 | lastPosition이 첫 카드 | 없음 |
| HOME-03 | food 4번째, 미완료 | 이어서 보기: food, "4 / 10", 진행 40%, 썸네일 = 4번째 카드 |
| HOME-04 | food finished | 없음 |
| HOME-05 | 카드 0장 카테고리 | 타일 숨김 |
| HOME-06 | 방문 전 / 7번째 | "10 signs" / "10 signs · 7/10" + 막대 70% |
| HOME-07 | 커버 | 사진 있는 첫 카드, 사진이 하나도 없으면 첫 카드 |
| HOME-08 | 카드 61장으로 늘림 | 섹션 "61 signs", All 타일 61 (하드코딩 없음) |
| HOME-09 | 카테고리 order 바꿈 | 타일 순서도 바뀜 |

**TC-SAVE 저장** (FR-50~53)
| ID | 조건 | 기대 |
|---|---|---|
| SAVE-01 | 저장 | saved[id]=현재 시각, 스낵바 "Saved to your list" + Undo |
| SAVE-02 | 다시 누름 | 해제, "Removed from Saved" |
| SAVE-03 | 저장 후 Undo | 해제 상태 |
| SAVE-04 | 해제 후 Undo | **원래 시각**으로 복원(목록 순서 그대로) |
| SAVE-05 | saveAll(3장 중 1장 이미 저장) | 2장 추가, 반환 2, 스낵바 "2 signs saved" |
| SAVE-06 | saveAll 같은 시각 | 시각+i로 저장되어 순서 안정 |
| SAVE-07 | 모두 저장된 상태 | Save all 비활성 |
| SAVE-08 | 앱 재시작(실제 DataStore) | 유지 |
| SAVE-09 | 결과 화면·사진 번역 결과·시트에서 저장 | 같은 저장소에 반영, 다른 화면도 갱신 |

**TC-QGEN 퀴즈 출제** (FR-71~76)
| ID | 조건 | 기대 |
|---|---|---|
| QGEN-01 | 카드 12장 | 10문제, 카드 중복 없음 |
| QGEN-02 | 3장 | 3문제 |
| QGEN-03 | 1장(전체 60장) | 1문제, 보기 4개(전체에서 채움) |
| QGEN-04 | 모든 문제 | 보기 서로 다름(글자 기준), 정답 정확히 1개 |
| QGEN-05 | food 10장 퀴즈 | 오답 3개 모두 food |
| QGEN-06 | 같은 카테고리 1장뿐 | 나머지 오답은 다른 카테고리 |
| QGEN-07 | 두 카드 뜻이 같음(유형 A) | 같은 뜻 보기가 나오지 않음 |
| QGEN-08 | 10문제, 소리 가능 | A·B·C 각각 3~4문제 |
| QGEN-09 | 음성 파일 0 + TTS 없음 | C 없음 |
| QGEN-10 | 일부 카드만 소리 가능 | 소리 없는 카드의 C는 B |
| QGEN-11 | 같은 시드 두 번 | 완전히 같은 문제 |
| QGEN-12 | 시드 20개 | 정답 위치 1~4가 모두 나옴 |
| QGEN-13 | Retry ids 2개 | 그 2장만 출제 |
| QGEN-14 | 전체 카드 2장 | 보기 2개(있는 만큼) |
| QGEN-15 | 유형 A 보기 글자 | 현재 UI 언어의 뜻(ko UI는 영어) |

**TC-QSES 퀴즈 진행·결과** (FR-77~85)
| ID | 조건 | 기대 |
|---|---|---|
| QSES-01 | 정답 고름 | correct+1, 보기 상태 정답 |
| QSES-02 | 오답 고름 | missed에 추가, 정답 보기도 정답 표시 |
| QSES-03 | 답한 뒤 다른 보기 | 무시(상태 그대로) |
| QSES-04 | 답하기 전 next | 무시 |
| QSES-05 | 마지막 문제 next | Finished(result) |
| QSES-06 | 2/3, 1/3, 5/8 | 67%, 33%, 63%(0.5 올림) |
| QSES-07 | 100 / 99 / 80 / 79 / 50 / 49 / 0 | PERFECT / GREAT / GREAT / GOOD / GOOD / KEEP / KEEP |
| QSES-08 | 기록 없이 80% | best=80 저장, newBest=false |
| QSES-09 | 이전 70 → 80 | newBest=true, best 80, 날짜 갱신 |
| QSES-10 | 이전 80 → 80 | newBest=false, best·날짜 그대로 |
| QSES-11 | 이전 80 → 60 | best 80 유지 |
| QSES-12 ✱ | Retry 회차 100% | best·newBest 변화 없음 |
| QSES-13 | 답할 때마다 | quizzes[deck]에 저장 |
| QSES-14 | 첫 답 전에 나가기 | 저장 없음, kept=false(문구 "won't be saved") |
| QSES-15 | 3문제 답하고 나가기 | 저장 남음, kept=true, 스낵바 "Quiz progress saved" |
| QSES-16 | Retry 중 나가기 | 저장 없음, kept=false |
| QSES-17 | 일반 회차 완주 | 저장 삭제 |
| QSES-18 | 저장 있는 카테고리 시작 | AskResume(answered=4, total=10, correct=1) |
| QSES-19 | 이어서 풀기 | 같은 문제·보기 순서·답 상태(피드백 화면부터) |
| QSES-20 | 처음부터 | 저장 삭제, 새 문제 |
| QSES-21 | 저장된 문제의 카드가 삭제됨 | 저장 무시 → 새로 시작 |
| QSES-22 | 저장 JSON 깨짐 | 무시 → 새로 시작, 앱 안 죽음 |
| QSES-23 | Quiz 탭 | "Paused at 4/10 · Best 80% · Oct 7" |
| QSES-24 | Saved 0장 | 시작 불가, 부제 "Save some signs first." |
| QSES-25 | 100% | 오답 목록 대신 "You got every sign right." |
| QSES-26 | 유형 C 표시 | 300ms 뒤 한 번 자동 재생(같은 문제 다시 그려도 한 번만) |
| QSES-27 | 정답/오답 | 진동 정답 1회 / 오답 2회 |

**TC-SCAN 간판 찾기** (FR-114~121) — prototype3 실행값
| ID | 읽은 줄 | 일치 | 제안 | 사전 풀이 | 그 밖 |
|---|---|---|---|---|---|
| SCAN-01 | `약국` | yakguk | – | – | – |
| SCAN-02 | `버스정류장` (붙여 씀) | beoseu-jeongnyujang | – | – | – |
| SCAN-03 | `★편의점★ 24시` | pyeonuijeom | – | – | – |
| SCAN-04 | `셀프 사진관` | selpeu-sajingwan (긴 쪽만) | – | – | – |
| SCAN-05 | `칼아타는 곳` | – | garataneun-got | – | – |
| SCAN-06 | `화장실` | hwajangsil (화장품 제안 없음) | – | – | – |
| SCAN-07 | `광양시장` | – (광장시장 아님) | – | 광양시장 = Gwangyang Market | – |
| SCAN-08 | `광장시장` | gwangjangsijang | – | – | – |
| SCAN-09 | `광양 시장` | – | – | 광양 시장 = Gwangyang Market | – |
| SCAN-10 | `서울역` | – | – | 서울역 = Seoul Station | – |
| SCAN-11 | `역` | – | – | – (이름 없는 한 글자) | – |
| SCAN-12 | `가나다라마시장` | – | – | – (이름 5음절) | 가나다라마시장 |
| SCAN-13 | `뷁쀍`, `안녕하세요` | – | – | – | 안녕하세요 (드문 글자 낱말 제외) |
| SCAN-14 | `가나 나라 다리 라면 마을버스` | – | – | – | 가나, 나라, 다리 (최대 3) |
| SCAN-15 | `약국 안녕하세요` | yakguk | – | – | – (카드가 있으면 숨김) |
| SCAN-16 | `광양 시장`, es UI | – | – | Mercado Gwangyang | – |
| SCAN-17 | `광양시장`, ja UI | – | – | Gwangyang 市場 | – |
| SCAN-18 | `서울역 남산공원 명동시장 인사동 미술관 종로약국` | myeongdong, insadong, namsangongwon, yakguk | – | 서울역, 명동시장, 인사동 미술관, 종로약국 (최대 4) | – |
| SCAN-19 | `abc 123` | – | – | – | – → "No text found" |
| SCAN-20 | `약국 화장실` | hwajangsil, yakguk (데이터 순서) | – | – | – |
| SCAN-21 | `뷁시장` | – | – | – (이름에 드문 글자) | – |
| SCAN-22 | `물품보간함` | – | mulpumbogwanham | – | – |
| SCAN-23 | `편의잠` (3음절) | – | – (4음절 미만은 제안 안 함) | – | 편의잠 |
| SCAN-24 | `한복 대여점` | hanbok-daeyeojeom | – | – | – |
| SCAN-25 | 인식 실패(`Failed`) | "No text found" 화면 + Retake/Another photo | | | |
| SCAN-26 | 번역기 있음 | 그 밖의 낱말에 UI 언어 번역 표시 | | | |
| SCAN-27 | 번역기 없음 | 로마자만 + 안내 한 줄 | | | |
| SCAN-28 | 결과 카드 탭 | 카드 뷰어(All, 그 카드부터, 섞지 않음) | | | |
| SCAN-29 | 카메라 권한 거부 | 사진 고르기 상태 + "Can't open the camera…" | | | |
| SCAN-30 | 사진 저장 여부 | 앱 저장소·캐시에 파일이 남지 않음(FR-119) | | | |

**TC-ROM 로마자** (FR-116) — prototype3 실행값
| 입력 | 기대 | 입력 | 기대 |
|---|---|---|---|
| 약국 | yakguk | 음악 | eumak |
| 설날 | seollal | 종로 | jongno |
| 식당 | sikdang | 편의점 | pyeonuijeom |
| 광장시장 | gwangjangsijang | 갈아타는 곳 | garataneun got |
| 학교 | hakgyo | 한국 | hanguk |
| 서울역 | seouryeok | 버스 정류장 | beoseu jeongnyujang |
| 영업중 | yeongeopjung | 흡연구역 | heubyeonguyeok |
| 경복궁 | gyeongbokgung | 홍대입구 | hongdaeipgu |
| 종로3가 | jongno3ga | 좋아 | joa |
| **알려진 한계** (현재 규칙 그대로 고정): 신라 → sinra (표준 silla) · 국물 → gukmul (gungmul) · 백마 → baekma (baengma) · 같이 → gati (gachi) · 독립문 → dokripmun (dongnimmun) | | | |

**TC-SET 설정·온보딩·언어** (FR-60~63, 100~103)
| ID | 조건 | 기대 |
|---|---|---|
| SET-01 | 로마자 끔 | 저장, 열린 카드 칩이 `[식땅]`만 |
| SET-02 | 기록 초기화 | saved·decks·lastDeck·best·quizzes 비움 / 로마자·온보딩·힌트·언어 유지, 스낵바 "Progress reset" |
| SET-03 | 초기화 취소 | 변화 없음 |
| SET-04 | 온보딩 완료(Get started/Skip) | onboardingDone=true, 첫 실행이면 SCR-02(뒤로 없음) |
| SET-05 | Replay intro 후 완료 | SCR-02(뒤로 가능) → Get started → 설정으로 |
| SET-06 | 언어 행 탭 | 즉시 언어 바뀜, 선택 표시 이동 |
| SET-07 | 기기 ja-JP / es-MX / zh-TW / fr-FR | ja / es / zh-CN / 기본값 |
| SET-08 | 한국어 음성 상태 | 확인 중 → 사용 가능 / 설치 안 됨 |
| SET-09 | 소리 불가 상태에서 🔊 | DLG-03 |
| SET-10 | 스플래시 | 첫 실행 → 온보딩, 이후 → Learn, 콘텐츠 실패 → SCR-90 |

**TC-L10N 다국어** (§8)
| ID | 검사 | 기대 |
|---|---|---|
| L10N-01 | `values/strings.xml`의 모든 키 | 다른 모든 언어 파일에 존재(`translatable="false"` 제외) |
| L10N-02 | 같은 키의 인자(`%1$s`, `%2$d` …) | 모든 언어에서 종류·번호가 같음 |
| L10N-03 | `plurals` | 각 언어에 필요한 수량(en·es `one`+`other`, ko·ja·zh `other`) |
| L10N-04 | 빈 문구, 앞뒤 공백, 이스케이프 안 된 `'` | 없음 |
| L10N-05 | 모든 언어 팩 | 카테고리 6개 이름, 카드 전부 note(ko 포함)·meaning(ko 제외), 사전 73낱말, `gloss.pattern`에 `{word}` 포함 |
| L10N-06 | `languages.json` ↔ `values-*` 폴더 ↔ `i18n/*.json` ↔ `locales_config.xml` ↔ Gradle 언어 필터 | 모두 같은 언어 집합 |
| L10N-07 | 문구 안 `☆` | 없음(저장 아이콘은 ♡) |
| L10N-08 | 외래어 칩 | 원어 언어가 데이터에 없으면 언어 이름 없이 표시, 있으면 `getDisplayLanguage`(café → francés/フランス語/法语) |
| L10N-09 | 날짜 2026-10-07 | en "Oct 7", ko "10월 7일", ja "10月7日", es "7 oct", zh "10月7日" |
| L10N-10 | `signs_count` 1·2 | en "1 sign"/"2 signs", es "1 letrero"/"2 letreros", ja "1枚" |
| L10N-11 | 사전 어순 | en·ja·zh 이름 먼저, es 낱말 먼저 |
| L10N-12 | 가짜 언어 en-XA·ar-XB 모든 화면 캡처(수동) | 잘림·겹침 없음 |

**TC-EXT 확장성** (C1, FR-91~93)
| ID | 조건 | 기대 |
|---|---|---|
| EXT-01 | 테스트 콘텐츠에 카드 1장 추가 | 카테고리 개수·카드 수·퀴즈 후보·사진 번역 일치에 나타남, 코드 변경 없음 |
| EXT-02 | 카테고리 1개 추가 | Learn 타일·Quiz 탭 항목 생김 |
| EXT-03 | 테스트용 언어 `fr` 파일 세트 추가 | 언어 목록에 나타나고 문구가 바뀜, 코드 변경 없음 |
| EXT-04 | 기존 사용자 데이터 + 카드 삭제 | 저장·위치·순서·퀴즈 기록이 깨지지 않음(FR-94) |

**TC-STORE 저장소 어댑터** (§7.6)
| ID | 조건 | 기대 |
|---|---|---|
| STORE-01 | `UserData` 전체 저장 → 다시 읽기 | 같은 값 |
| STORE-02 | 알 수 없는 키가 있음 | 무시 |
| STORE-03 | `best.food = "abc"` | 그 항목만 버림 |
| STORE-04 | 동시에 update 두 번 | 둘 다 반영(원자성) |
| STORE-05 | 읽기 IOException | 빈 UserData, 앱 안 죽음 |
| STORE-06 | 퀴즈 저장 JSON 왕복 | 문제·보기 순서·답 같음 |

**TC-VM ViewModel** (화면 상태)
| ID | 화면 | 기대 |
|---|---|---|
| VM-01 | Viewer 시작 | 앞면, 위치 "1 / 10", 이전 비활성, 힌트 보임 |
| VM-02 | Viewer 뒤집기 | 뒷면, 사진+단어+발음 칩+뜻+설명+카테고리 칩, hintFlipped 저장 |
| VM-03 | Viewer 뒷면에서 🔊 후 앞면으로 | 재생 멈춤(Speaker.stop) |
| VM-04 | Viewer 화면 나감 | 재생 멈춤 |
| VM-05 | Quiz 답함 | 피드백 패널 상태(정답/오답 색, 단어·발음·뜻), Next 문구(마지막이면 See results) |
| VM-06 | Quiz ✕ | DLG-01 효과, 문구는 kept 여부에 따라 |
| VM-07 | Result | 링 값, 메시지, 배지, 오답 목록, Save all 활성 여부, 버튼(Retry 숨김 조건) |
| VM-08 | Saved 0장 | 빈 상태, 동작 줄·개수 숨김 |
| VM-09 | Scan 상태 전이 | camera → working → result / camera → pick(권한 거부) / working → result(none) |
| VM-10 | Learn | 이어서 보기·타일 상태(TC-HOME) |
| VM-11 | Settings | 음성 상태 문구 3종, 언어 이름 |
| VM-12 | 모든 ViewModel | `Context`를 갖지 않음(TC-ARCH-04) |

**TC-UI 사용자 흐름** (Compose UI Test, `TestAppContainer`)
| ID | 흐름 | 기대 |
|---|---|---|
| UI-01 | 카드 왼쪽 스와이프 / 오른쪽 스와이프 | 다음 / 이전, 위치 표시 변경 |
| UI-02 | 첫 카드 오른쪽, 완료 페이지 왼쪽 스와이프 | 이동 없음 |
| UI-03 | 카드 탭 두 번 | 뒷면 → 앞면 |
| UI-04 | 뒷면에서 넘기기 | 다음 카드 앞면 |
| UI-05 | ♡ → Saved 탭 | 타일 표시, Undo로 사라짐 |
| UI-06 | 하단 탭 전환, Quiz/Saved에서 뒤로 | Learn으로 |
| UI-07 | 퀴즈: 답 → 피드백 → Next ×10 → 결과 | 점수·버튼 |
| UI-08 | 퀴즈 3문제 후 ✕ → 그만두기 → 다시 시작 | DLG-04, 이어서 풀기 동작 |
| UI-09 | 결과 → Retry mistakes | 틀린 카드만, 결과 화면이 쌓이지 않음(뒤로 → 탭) |
| UI-10 | 결과 오답 항목 탭 | 시트에 카드 뒷면, ♡ 동작 |
| UI-11 | 온보딩 Skip → 언어 English → Get started | Learn이 영어 |
| UI-12 | 설정 → Language → 日本語 | 즉시 일본어, 뒤로 → 설정(일본어) |
| UI-13 | 카테고리 끝까지 보고 다시 열기 | 섞기 켜짐 표시, 1번째부터 |
| UI-14 | 접근성: 앞면·♡·🔊·‹ ›·보기의 설명 | PRD §4.16 문구 |
| UI-15 | 글꼴 200% | 카드 뒷면 스크롤로 모두 보임, 버튼 잘림 없음 |

**TC-ARCH 구조 규칙** (§1, JVM 테스트 — 소스 파일을 읽어 검사)
| ID | 검사 | 기대 |
|---|---|---|
| ARCH-01 | `:domain` 의존성 | Android·Compose·serialization 없음(Gradle이 강제, 이 테스트는 import 문도 확인) |
| ARCH-02 | `ui/**` 파일의 import | `adapter` 패키지 없음 |
| ARCH-03 | `adapter/**` 파일의 import | `ui` 패키지 없음 |
| ARCH-04 | `*ViewModel.kt` | `android.content.Context` import 없음 |
| ARCH-05 | 모든 소스 | `!!` 없음 |
| ARCH-06 | `ui/screen/**`, `ui/component/**` | `Color(0x` 없음(색은 theme에서만) |
| ARCH-07 | 생성자 밖 `AppContainer` 참조 | `di/`와 `GanpanApplication`, `*Route` 함수 외에는 없음 |

### 9.4 버그 예방 — 놓치기 쉬운 경우 (모두 테스트 케이스로 존재)
- 카드 0장·1장·2장, 퀴즈 범위 1장, 전체 카드 4장 미만
- 데이터에서 카드가 사라진 뒤의 저장·위치·순서·진행 중 퀴즈 (FR-94)
- 같은 버튼 빠르게 두 번(보기 두 번 탭, ♡ 연타) — 상태가 한 번만 바뀜
- 언어 변경으로 화면이 다시 만들어질 때 진행 상태 유지
- 프로세스 종료 후 복원(카드 위치, 퀴즈)
- 음성 초기화가 늦게 끝나는 경우, 재생 중 화면 이동
- 카메라 권한 거부·카메라 없음·인식 실패·번역 모델 없음·비행기 모드
- 사진 파일 이름 규칙 위반, 깨진 이미지 파일(그린 간판으로 대체)
- 날짜 경계(최고 기록 날짜가 언어마다 다르게 표시)

### 9.5 수동 테스트 체크리스트 (출시 전, 에뮬레이터 + Galaxy S20)
- [ ] prototype3와 주요 화면 나란히 비교(색·크기·문구·애니메이션)
- [ ] 5개 언어 × 모든 화면 캡처, 원어민 검수(§8.7)
- [ ] TalkBack으로 카드 넘기기·퀴즈 풀기
- [ ] 글꼴 200%, 애니메이션 줄이기
- [ ] 기기 다크 모드에서도 밝은 테마(NFR-32)
- [ ] 비행기 모드로 전 기능(사진 번역 번역 제외)
- [ ] 한국어 TTS 없는 상태(음성 파일 있는 카드는 재생)
- [ ] 실제 거리 간판 사진 20장 사진 번역

---

## 10. 구현 순서 (TDD 단계)

각 단계는 **"먼저 쓸 테스트 → 구현 → 완료 기준"** 순서다. 단계마다 앱이 실행되는 상태를 유지한다.

| 단계 | 먼저 쓸 테스트 | 구현 | 완료 기준 |
|---|---|---|---|
| S1 뼈대 | ARCH-01~07(빈 프로젝트에서 통과), L10N-01·06 | Gradle 2모듈, Version Catalog, `AppContainer`, `MainActivity`, 빈 `GanpanTheme`, `strings.xml` 5개 | `./gradlew check` 통과, 빈 화면 실행 |
| S2 콘텐츠 | CNT-*, TXT-*, PHO-*, PRON-*, L10N-05 | `export-content.js`, 도메인 모델, `ContentValidator`, `TextResolver`, `PhotoResolver`, `AssetContentSource`, 사진·음성 카탈로그, `ContentService` | 실제 assets로 CNT-01 통과 |
| S3 디자인 시스템 | (미리보기 위주) ARCH-06 | 토큰, 글꼴, 입체 테두리, CMP-01~19, `SignBoard` 4종 | 컴포넌트 미리보기가 prototype3와 같아 보임 |
| S4 Learn·카드 뷰어 | DECK-*, HOME-*, VM-01~04·10, UI-01~04 | `DeckOrderPolicy`, `DeckService`, `UserDataStore` 어댑터(STORE-*), Learn·Viewer·완료 페이지 | 카테고리 열고 넘기고 뒤집기 |
| S5 저장 | SAVE-*, VM-08, UI-05 | `SavedService`, ♡, 스낵바 Undo, Saved 탭 | 저장·해제·Undo·재시작 유지 |
| S6 발음 | VM-03·04, SET-08·09 | `AndroidSpeaker`, 🔊, DLG-03 | 내장 음성·TTS 재생 |
| S7 퀴즈 | QGEN-*, QSES-*, VM-05~07, UI-07~10 | `QuizGenerator`, `QuizService`, Quiz 탭·문제·피드백·결과·시트, DLG-01·04 | 10문제 완주, 이어 풀기 |
| S8 시작·설정·언어 | SET-*, TXT-07, L10N-*, UI-11·12, EXT-03 | 스플래시, 사진 온보딩, SCR-02, 설정, 초기화, `AppCompatAppLanguage` | 5개 언어 전환 |
| S9 사진 번역 | SCAN-*, ROM-*, VM-09 | `SignMatcher`, `SignGlossary`, `Romanizer`, `CommonHangul`, `ScanService`, CameraX·Photo Picker·ML Kit 어댑터 | SCAN-01~24 통과, 실제 촬영 |
| S10 마무리 | UI-13~15, EXT-*, §9.5 | 접근성·다국어 검수, 성능(NFR-1·2) | 부록 C 체크리스트 전부 |

> 중간고사 시연은 S1~S5(+S7)로도 "카테고리 고르기 → 카드 넘기기·뒤집기 → 저장 → 퀴즈" 흐름을 보여줄 수 있다. 각 단계의 테스트 통과 화면(`./gradlew test` 결과)이 TDD를 보여주는 자료가 된다.

---

## 11. 코딩 규칙 요약
- 이름: 클래스 `PascalCase`, 함수·변수 `camelCase`, 상수 `UPPER_SNAKE`. Composable은 명사(`CategoryTile`), 화면은 `…Screen`/`…Route`.
- 공개 범위는 가장 좁게(`internal`/`private` 기본).
- 한 파일 한 주제, 300줄을 넘으면 나눈다.
- 문자열 리소스 키: `화면_요소_목적` (예: `viewer_hint`, `quiz_question_sign`, `snack_saved`).
- 로그는 어댑터에서만, 개인 정보·사진 내용은 남기지 않는다.
- 커밋: 테스트와 구현을 함께, 메시지에 FR·TC 번호.

---

## 12. 프로토타입에서 고친 점 · 앱이 다르게 하는 점

기준은 `design/prototype3.html` 하나다(2026-10-21, prototype.html·prototype2.html은 이전 시안으로 제외). 1·3·4는 설계 중에 찾은 prototype3의 문제로, **2026-10-21 prototype3와 `design/i18n.js`에서도 고쳐** 지금은 앱과 프로토타입이 같다.

| # | 내용 | 이유 |
|---|---|---|
| 1 | **Retry mistakes 회차는 최고 기록에 반영하지 않는다**(QSES-12). 고치기 전 prototype3는 틀린 2문제만 다시 풀어 100%가 나오면 최고 기록이 100%로 바뀌었다 — **prototype3도 고침** | 최고 기록은 전체 회차 점수여야 의미가 있음(버그) |
| 2 | 퀴즈 보기는 카드 id만 저장하고 글자는 그릴 때 현재 언어로 정한다 | 퀴즈 도중 언어를 바꿔도 맞는 글자 |
| 3 | 외래어 데이터에 **원어의 언어**를 넣는다(`kape` → `fr`, 나머지 `en`). 고치기 전에는 스페인어·일본어·중국어 문구가 카페(café)도 "영어에서 온 말"이라고 썼다 — **prototype3도 고침**(`LOAN_LANG`, `loan(word, lang)`) | 사실과 다른 설명(현지화 원칙 6) |
| 4 | 저장 안내 문구의 ☆를 ♡로(5개 언어) — **prototype3·i18n.js도 고침** | 저장 아이콘이 ♡ |
| 5 | 글자 인식은 ML Kit, 번역은 ML Kit(프로토타입은 Windows OCR·Tesseract·Chrome 번역) | 안드로이드 기기에서 오프라인 동작 |
| 6 | 프로토타입 전용 기능(조작 패널, 단축키, 예시 사진 버튼)은 만들지 않는다 | PRD §1.5 |

---

## 부록 A. 요구사항 ↔ 구현 ↔ 테스트 추적표
| FR | 도메인 | 어댑터·UI | 테스트 |
|---|---|---|---|
| FR-1~8 | DeckOrderPolicy.moveTo | ViewerScreen(HorizontalPager) | DECK-14~19, UI-01~02 |
| FR-10~14 | PronunciationLine, TextResolver | ViewerScreen 앞/뒷면, SpeakButton | PRON-*, VM-01~02, UI-03~04 |
| FR-20~28 | PhotoResolver | AssetPhotoCatalog, SignImage, SignBoard | PHO-* |
| FR-30~33 | – | AndroidSpeaker | VM-03~04, SET-08~09 |
| FR-40~46 | DeckOrderPolicy, DeckService, LearnHome | LearnScreen, CategoryTile, ContinueCard | DECK-*, HOME-*, UI-13 |
| FR-50~53 | SavedService | HeartButton, SavedScreen | SAVE-*, UI-05 |
| FR-60~63 | SettingsService, LanguageMatcher | SettingsScreen, LanguageScreen, AppCompatAppLanguage | SET-*, UI-11~12 |
| FR-70~85 | QuizGenerator, QuizSession, ScoreGrade, QuizService | Quiz·Result 화면, DataStore 퀴즈 저장 | QGEN-*, QSES-*, UI-07~10 |
| FR-90~94 | ContentValidator, DeckOrderPolicy.orderOf | AssetContentSource, export-content.js | CNT-*, EXT-* |
| FR-100~103 | SettingsService | OnboardingScreen, LanguageScreen | SET-04~06, UI-11 |
| FR-110~121 | SignMatcher, SignGlossary, Romanizer, CommonHangul, ScanService | ScanScreen, CameraX, ML Kit 어댑터 | SCAN-*, ROM-*, VM-09 |
| NFR-30~34 | TextResolver, LanguageMatcher | strings.xml, i18n/*.json | TXT-*, L10N-* |

## 부록 B. 핵심 코드 골격

**AppContainer (수동 주입의 유일한 조립 장소)**
```kotlin
interface AppContainer {
    val contentService: ContentService
    val deckService: DeckService
    val savedService: SavedService
    val quizService: QuizService
    val scanService: ScanService
    val settingsService: SettingsService
    val speaker: Speaker
    val appLanguage: AppLanguage
    val haptics: Haptics
}

class DefaultAppContainer(app: Application) : AppContainer {
    private val io = Dispatchers.IO
    private val random = Random.Default
    private val clock = Clock { System.currentTimeMillis() }
    private val assets = AndroidAssetLister(app.assets)
    private val store: UserDataStore by lazy { DataStoreUserDataStore(app.userDataStore, io) }
    override val appLanguage: AppLanguage by lazy { AppCompatAppLanguage(app, BuildConfig.DEFAULT_LANGUAGE) }
    override val speaker: Speaker by lazy { AndroidSpeaker(app, assets, io) }
    override val haptics: Haptics by lazy { AndroidHaptics(app) }
    override val contentService by lazy {
        ContentService(AssetContentSource(assets, io), AssetPhotoCatalog(assets, io))
    }
    override val deckService by lazy { DeckService(contentService, store, random) }
    override val savedService by lazy { SavedService(store, clock) }
    override val quizService by lazy { QuizService(contentService, store, speaker, random, clock) }
    override val scanService by lazy {
        ScanService(MlKitTextRecognizer(io), MlKitTranslator(io), contentService, SignMatcher(), SignGlossary(), Romanizer())
    }
    override val settingsService by lazy { SettingsService(store, appLanguage, contentService) }
}

open class GanpanApplication : Application() {
    val container: AppContainer by lazy { createContainer() }
    protected open fun createContainer(): AppContainer = DefaultAppContainer(this)
}
// androidTest: TestGanpanApplication이 createContainer()를 TestAppContainer(Fake 조립)로 바꾸고,
// 커스텀 테스트 러너(AndroidJUnitRunner.newApplication)가 이 Application을 쓰게 한다.
```

**ViewModel 팩토리**
```kotlin
object ViewModels {
    fun viewer(c: AppContainer) = viewModelFactory {
        initializer { ViewerViewModel(createSavedStateHandle(), c.deckService, c.savedService, c.speaker, c.appLanguage) }
    }
}
```

**TDD 한 바퀴 예 — FR-46 "다 본 카테고리는 다시 열면 새로 섞인다"**
```kotlin
class DeckServiceTest {
    private val content = testContent { category("food") { repeat(10) { sign("f$it") } } }
    private val contentService = ContentService(FakeContentSource(content), FakePhotoCatalog())   // 진짜 서비스 + 가짜 포트
    private val store = FakeUserDataStore()
    private val service = DeckService(contentService, store, Random(42))

    @Test fun `끝까지 본 카테고리를 다시 열면 새로 섞인 순서로 첫 카드부터`() = runTest {   // TC-DECK-06
        contentService.load()
        val first = service.open(DeckId.Of(CategoryId("food")), startId = null)!!.let {
            service.moveTo(it, index = 9, swiped = true)                                  // 마지막 카드 → finished
            it.ids
        }
        val again = service.open(DeckId.Of(CategoryId("food")), startId = null)!!

        assertEquals(0, again.index)
        assertNotEquals(first, again.ids)
        val progress = store.current.decks.getValue(DeckId.Of(CategoryId("food")))
        assertTrue(progress.shuffled)
        assertFalse(progress.finished)
    }
}
```
(테스트 코드에서만 `!!` 허용 — ARCH-05는 `src/main`만 검사한다.)
1. 이 테스트를 먼저 쓰면 컴파일 오류(Red) → 2. `DeckService.open`에 finished 분기를 넣어 통과(Green) → 3. 섞기 코드를 `DeckOrderPolicy.reshuffle`로 빼서 정리(Refactor) → 4. 커밋 "FR-46 reshuffle finished category (TC-DECK-06)".

## 부록 C. 코드 리뷰 체크리스트 (모든 변경에 적용)
- [ ] 도메인에 Android·직렬화·ML Kit import가 없다 (H1)
- [ ] 새 바깥 의존은 포트 뒤에 있다 (H3)
- [ ] Composable이 서비스·어댑터를 직접 부르지 않는다 (H5)
- [ ] 규칙은 도메인에 있다 — UI에 점수 구간·순서 규칙 같은 `if`가 없다 (H7)
- [ ] 생성자 주입만 쓴다, `AppContainer` 밖에서 객체를 조립하지 않는다 (D1, D2)
- [ ] 시간·난수를 주입받는다 (D3)
- [ ] 테스트가 먼저 있다, 버그 수정에는 재현 테스트가 있다 (T1, T3)
- [ ] 테스트에 근거 FR·TC 번호가 있다 (T6)
- [ ] 문구는 리소스/언어 팩에만, 5개 언어 모두 있다 (C2, L1)
- [ ] 문장을 코드에서 이어 붙이지 않았다 (L2)
- [ ] 새 번역은 현지화 가이드·용어집을 따랐다 (L3, §8.7)
- [ ] 색·크기는 토큰만 쓴다 (C6)
- [ ] `!!`가 없다 (C5)
- [ ] `./gradlew check` 통과, prototype3와 화면 비교 완료 (T7)
