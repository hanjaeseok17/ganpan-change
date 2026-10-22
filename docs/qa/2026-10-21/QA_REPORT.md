# QA 보고서 — Phase 2 빌드 (2026-10-21)

| 항목 | 내용 |
|---|---|
| 대상 | 브랜치 `phase-2` (커밋 f3edd37), debug 빌드 |
| 기기 | 에뮬레이터 Medium_Phone, Android API 37, 1080×2400 |
| 언어 | 한국어 · English · Español · 日本語 · 简体中文 (앱별 언어 설정으로 전환) |
| 추가 조건 | 글꼴 크기 200%, 기기 다크 모드, 언어 미지정(시스템 영어), 빠른 연속 탭 |
| 방법 | 화면마다 스크린샷, 보이는 버튼 전부 누르기, 시스템 뒤로가기, 문구를 기준 원문(prototype3 `i18n.js`)과 비교 |
| 코드 수정 | 없음 (보고만 함) |

## 1. 요약
- 지금 빌드에서 볼 수 있는 화면: **탭 3개(학습·퀴즈·저장)**, **설정(임시 화면)**, 시작 화면(스플래시 → 로딩).
- 누를 수 있는 버튼: 하단 탭 3개, ⚙ 설정, 설정의 ← 뒤로. **모두 의도대로 동작**했다.
- 발견한 문제는 **4건**이다(중간 2, 낮음 2). 앱이 죽거나 기능이 틀린 **높음 등급 문제는 없다**.
- 사진·카드가 안 보이는 것은 버그가 아니라 **아직 만들지 않은 화면**이다(3장 참고).

## 2. 발견한 문제

### QA-01 · 중간 · 스플래시가 끝난 뒤 로딩 화면이 한 번 더 나옴 — ✅ 해결 (2026-10-22, 스플래시를 데이터 준비까지 유지, 근거 ../2026-10-22/d16_1_splash.png)
- **근거**: [start_01_splash.png](start_01_splash.png) → [start_02_spinner_after_splash.png](start_02_spinner_after_splash.png) → [start_03_tabs.png](start_03_tabs.png)
- **설명**:
  - 시스템 스플래시("간" 아이콘)가 사라진 뒤 빈 화면에 작은 분홍 로딩 원이 약 0.7초 보이고, 그다음 탭 화면이 나온다.
  - 화면이 두 번 바뀌어 깜빡이는 느낌이 든다.
  - 앱 실행부터 탭이 보일 때까지 약 3.1~3.7초가 걸렸다. NFR-2 목표는 2초 이내다.
  - 단, 에뮬레이터와 debug 빌드라서 실제 휴대폰의 release 빌드보다 느리다. 측정할 때 스크린샷 시간(약 0.4초)도 포함됐다.
  - `am start -W`로 잰 첫 화면 표시 시간은 1.8~2.1초였다.
- **고쳐야 할 대상**: `MainActivity.kt`, `ui/AppScreen.kt`의 `AppUiState.Loading` 분기
- **수정 방향**:
  - SplashScreen API(`installSplashScreen()`)를 쓰고, `setKeepOnScreenCondition { 상태가 Loading }`으로 콘텐츠를 다 읽을 때까지 스플래시를 유지한다. 그러면 로딩 원 화면이 없어진다.
  - 계획서 D16(SCR-00 스플래시)에 이미 들어 있는 일이니, D16에서 꼭 이 조건까지 넣는다.
  - NFR-2는 실제 기기의 release 빌드로 다시 잰다.

### QA-02 · 중간 · 글꼴 200%에서 하단 탭 바 글자가 바 밖으로 밀림 — ✅ 해결 (2026-10-22, 근거 [qa02_after_font200_ja.png](qa02_after_font200_ja.png))
- **근거**: [x_font200_ja_saved.png](x_font200_ja_saved.png), [x_font200_es_saved.png](x_font200_es_saved.png), 비교용 기본 크기는 [en_01_learn.png](en_01_learn.png)
- **설명**:
  - 시스템 글꼴을 200%로 키우면 탭 이름("お気に入り", "Favoritos")이 커지는데, 바 높이는 68dp로 고정돼 있다.
  - 그래서 선택 알약이 바 위쪽 끝에 붙고, 글자가 아래 제스처 막대(홈 줄)에 거의 닿는다.
  - 일본어 "お気に入り"는 칸 너비를 거의 다 채운다.
  - NFR-23과 설계서 §6.4의 "고정 높이 대신 최소 높이" 규칙을 어긴다.
- **고쳐야 할 대상**: `ui/component/Bars.kt`
  - `GanpanBottomBar`의 `.height(68.dp)`(155행)
  - 상단 바의 `.height(BarHeight)`(71·113행)도 같은 방식
- **수정 방향**:
  - `heightIn(min = 68.dp)` + 위아래 여백으로 바꿔 글자가 커지면 바도 같이 커지게 한다.
  - 탭 이름에 `maxLines = 1`과 말줄임을 준다.
  - 탭 이름이 너무 커지지 않게 글자 배율 상한(예: 1.5배)을 두는 것도 방법이다.
  - 글꼴 200% `@Preview`(설계서 §6.4)와 UI 테스트를 추가한다.

### QA-03 · 낮음 · 스페인어 "재생 중" 음성 안내 문구가 어색함 — ✅ 해결 (Reproduciendo)
- **근거**: 화면에 보이지 않는 TalkBack 문구(🔊 버튼 재생 중). `values-es/strings.xml` 21행 `playing = "Sonando"`
- **설명**:
  - "Sonando"는 "(소리가) 울리는 중"에 가깝다.
  - 스페인어 Android와 음악 앱에서 재생 상태를 말할 때는 보통 "Reproduciendo"를 쓴다.
  - 화면 낭독기 사용자에게 어색하게 들린다.
- **고쳐야 할 대상**: `app/src/main/res/values-es/strings.xml`의 `playing`
- **수정 방향**: `Reproduciendo`로 바꾼다. 한국어 "재생 중"·일본어 "再生中"·중국어 "播放中"과도 뜻이 맞는다.

### QA-04 · 낮음 · 일본어 "뒤로" 버튼만 히라가나 표기 — ✅ 해결 (戻る)
- **근거**: TalkBack 문구(← 버튼). `values-ja/strings.xml` 14행 `back = "もどる"`
- **설명**:
  - 일본어 Android와 앱들은 뒤로 버튼을 보통 한자 섞인 "戻る"로 쓴다.
  - 같은 파일의 "閉じる"(닫기), "設定"(설정)은 한자로 써서 표기가 섞여 있다.
- **고쳐야 할 대상**: `app/src/main/res/values-ja/strings.xml`의 `back`
- **수정 방향**: `戻る`로 바꾼다.

## 3. 문제 아님 — 아직 만들지 않은 부분 (계획대로)
| 보이는 현상 | 이유 | 만들 단계 |
|---|---|---|
| 탭 안에 사진·카드가 없고 "학습/퀴즈/저장" 글자만 있음 | 탭 안 화면(카테고리 사진 타일, 이어서 보기, 퀴즈 목록, 저장 목록)은 아직 임시 화면이다. 사진 60장과 사진을 그리는 부품은 앱 안에 이미 있다 | Phase 3~5 |
| 설정 화면이 비어 있음 | 설정 항목은 아직 없다. 제목과 ← 버튼만 동작한다 | Phase 6 |
| 스플래시가 크림색 배경이고 앱 이름이 없음 (PRD: 분홍 배경 + 흰 아이콘 + 앱 이름) | SCR-00 스플래시 디자인은 아직 안 만들었다 | D16 |
| 언어를 정하지 않으면(시스템 영어) 영어로 나옴 — [default_01_no_app_locale.png](default_01_no_app_locale.png) | NFR-30(개발 중 한국어 기본) 적용은 언어 선택 기능과 함께 한다. `DEFAULT_LANGUAGE` 값만 정의돼 있다 | D17 |
| 온보딩·언어 선택·카드 뷰어·퀴즈·결과·사진 번역·오류 화면 | 버튼으로 갈 수 있는 길이 아직 없다. 화면 이동 규칙은 자동 UI 테스트(NavigationTest 6개)로 확인했다. 오류 화면은 단위 테스트로 확인했다 | Phase 3~7 |

## 4. 통과한 항목
| 확인 내용 | 결과 | 근거 |
|---|---|---|
| 하단 탭 3개 누르기 → 해당 탭 선택 표시(분홍 알약 + 채운 아이콘 + 분홍 글자), 상단 제목 변경 | 5개 언어 모두 통과 | `*_01`~`*_03` |
| 저장 탭에서 시스템 뒤로가기 → 학습 탭 | 통과 | `*_04_saved_systemback` |
| 퀴즈 탭에서 시스템 뒤로가기 → 학습 탭 | 통과 | `*_08_quiz_systemback` |
| 학습 탭에서 시스템 뒤로가기 → 앱 나감(홈 화면) | 5개 언어 모두 통과 | 실행 로그(홈 런처가 맨 위) |
| ⚙ → 설정 열림, ← 버튼 → 원래 탭(퀴즈) 유지 | 통과 | `*_05`, `*_06` |
| 설정에서 시스템 뒤로가기 → 원래 탭 유지 | 통과 | `*_07` |
| ⚙ 세 번 빠르게 누르기 → 설정이 한 번만 쌓임(뒤로 한 번에 복귀) | 통과 | `ko_09`, `ko_10` |
| 기기 다크 모드에서도 밝은 분홍 테마, 상태 표시줄 아이콘 어두운색 유지(NFR-32) | 통과 | `x_dark_ko_learn` |
| 버튼 터치 영역 48dp 이상(⚙ = 126px = 48dp) | 통과 | UI 구조 덤프 |
| TalkBack 이름: ⚙ "Settings/설정…", 탭 이름 읽힘 | 통과 | UI 구조 덤프 |
| 글꼴 200%: 상단 제목·설정 제목 잘림 없음 | 통과 | `x_font200_*_settings` |
| 화면 문구가 기준 원문(prototype3 `i18n.js`)과 일치 | 5개 언어 일치 | 4장 |
| 일본어·중국어 전각 문장부호(：) | 통과 | strings.xml |

## 5. 문구 현지화 점검 (화면 + TalkBack 문구 전체)
판단 기준: 그 나라 앱에서 실제로 쓰는 말인가, 단어를 그대로 옮긴 말(직역)인가.

| 키 | 한국어 | English | Español | 日本語 | 简体中文 | 판단 |
|---|---|---|---|---|---|---|
| 앱 제목 | 간판체인지 | Ganpan Change | Ganpan Change | Ganpan Change | Ganpan Change | 브랜드 이름이라 영문 유지(PRD §0 결정). 문제 없음 |
| 학습 탭 | 학습 | Learn | Aprender | 学習 | 学习 | 자연스러움 |
| 퀴즈 탭 | 퀴즈 | Quiz | Test | クイズ | 小测验 | 스페인에서 "test"는 일상어("hacer un test")라 자연스러움. 중국어 "小测验"은 부담 없는 퀴즈 느낌이라 좋음 |
| 저장 탭 | 저장 | Saved | Favoritos | お気に入り | 收藏 | es·ja·zh는 각 나라 앱에서 쓰는 "즐겨찾기" 표현으로 잘 바꿨음(직역 아님) |
| 설정 | 설정 | Settings | Ajustes | 設定 | 设置 | 각 OS 표준 용어와 같음 |
| 뒤로 | 뒤로 | Back | Atrás | もどる | 返回 | 일본어만 QA-04 |
| 닫기 | 닫기 | Close | Cerrar | 閉じる | 关闭 | 자연스러움 |
| ♡ 저장 | 카드 저장 | Save sign | Añadir a Favoritos | お気に入りに追加 | 加入收藏 | 탭 이름과 연결되게 현지화됨 |
| ♡ 해제 | 저장 해제 | Remove from saved | Quitar de Favoritos | お気に入りから外す | 取消收藏 | 자연스러움 |
| 🔊 | 발음 듣기 | Play pronunciation | Escuchar cómo se pronuncia | 発音を聞く | 听发音 | 자연스러움 |
| 재생 중 | 재생 중 | Playing | Sonando | 再生中 | 播放中 | 스페인어만 QA-03 |
| 오류 제목 | 간판 데이터를 불러오지 못했어요 | Couldn't load signs | No se han podido cargar los letreros | 看板データを読み込めませんでした | 招牌数据加载失败 | 자연스러움 |
| 오류 설명 | 계속되면 앱을 다시 설치해 주세요. | Please reinstall the app if this keeps happening. | Si vuelve a pasar, reinstala la app. | くり返し起こる場合は、アプリを入れなおしてください。 | 如果反复出现，请重新安装应用。 | 자연스러움. 각 언어의 존댓말 수준(해요체, tú, です・ます)이 앱 톤과 맞음 |
| 다시 시도 | 다시 시도 | Try again | Reintentar | もう一度試す | 重试 | 자연스러움 |
| 장 수 | %d장 | %d sign(s) | %d letrero(s) | %d枚 | %d张 | 각 언어의 세는 말(장·枚·张)을 써서 좋음. 영어·스페인어 단수/복수 구분 있음 |

## 6. 스크린샷 목록
- 언어별 흐름(언어 접두어 `ko` `en` `es` `ja` `zh`):
  - `01_learn`, `02_quiz`, `03_saved`
  - `04_saved_systemback`
  - `05_settings`, `06_settings_backbutton`, `07_settings_systemback`
  - `08_quiz_systemback`
  - `ko_01_learn`은 언어를 바꾼 직후라 로딩 중에 찍혔다(QA-01과 같은 현상).
- 시작 과정: `start_01_splash`, `start_02_spinner_after_splash`, `start_03_tabs`
- 특수 조건:
  - 글꼴 200%: `x_font200_es_saved`, `x_font200_es_quiz`, `x_font200_es_settings`, `x_font200_ja_saved`, `x_font200_ja_settings`
  - 다크 모드: `x_dark_ko_learn`
  - 언어 미지정: `default_01_no_app_locale`
  - 연속 탭: `ko_09_settings_triple_tap`, `ko_10_after_one_back`
