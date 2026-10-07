# Ganpan Change (간판체인지) — 제품 요구사항 및 소프트웨어 요구사항 명세서 (PRD + SRS)

| 항목 | 내용 |
|---|---|
| 앱 이름 | **Ganpan Change** (한국어 표기: 간판체인지) |
| 문서 버전 | v0.3 (초안) — 화면 설계 명세 추가 |
| 작성일 | 2026-10-07 |
| 작성자 | 한재석 |
| 플랫폼 | Android (Kotlin + Jetpack Compose) |
| 상태 | 검토 중 |

---

## 1. 개요

### 1.1 제품 한 줄 요약
한국에 방문했거나 방문할 외국인이 **실제 거리 간판에 자주 나오는 한국어 단어**를 단어장처럼 **좌우 스와이프**로 넘기며 익히는 모바일 앱.

### 1.2 배경 및 문제
- 한글 자모는 몇 시간이면 읽을 수 있지만, **읽을 수 있는 것과 뜻을 아는 것은 다르다.** "화장실"을 소리 내어 읽어도 그게 Restroom인지 모르면 쓸모가 없다.
- 여행자가 실제로 마주치는 한국어의 상당수는 **간판**(약국, 출구, 편의점, 영업중 등)이다. 일반 한국어 교재는 이런 실용 어휘를 늦게 다루거나 다루지 않는다.
- 또한 간판의 글자는 표기와 실제 발음이 다른 경우가 많다(예: 식당 → [식땅], 편의점 → [펴니점]). 한글을 "대략" 읽는 사람이 가장 자주 틀리는 부분이다.

### 1.3 목표
| ID | 목표 | 측정 기준 |
|---|---|---|
| G-1 | 여행에 필요한 간판 어휘를 빠르게 익힌다 | 기본 덱 50개 카드를 10분 안에 한 바퀴 볼 수 있다 |
| G-2 | 간판을 "보는 순간" 뜻을 떠올리게 한다 | 카드 앞면은 간판 모양만, 뒷면에 뜻 — 스스로 떠올린 뒤 확인하는 구조 |
| G-3 | 표기와 다른 실제 발음을 알려준다 | 발음 변화가 있는 단어는 100% 표준 발음 표기 + 음성 제공 |
| G-4 | 여행 중 인터넷 없이도 쓴다 | 모든 기능 오프라인 동작 |
| G-5 | 익힌 것을 스스로 확인한다 | 덱별 퀴즈 10문제를 3분 안에 풀고 점수·오답을 확인할 수 있다 |
| G-6 | 카드를 계속 늘려갈 수 있다 | 데이터 파일에 항목만 추가하면 코드 수정 없이 덱·퀴즈에 반영된다 |

### 1.4 비목표 (이번 버전에서 하지 않는 것)
- 카메라로 실제 간판을 찍어 인식(OCR)하는 기능
- 회원가입·로그인·서버 동기화
- 간격 반복(SRS) 학습 알고리즘 (퀴즈는 포함, §3.8)
- 앱 업데이트 없이 서버에서 카드를 내려받는 기능 (카드 추가는 앱 내장 데이터 파일 수정으로 한다, §6.5)
- 실제 간판 사진 (2차 버전에서 교체 가능하도록 구조만 준비, §6.4)
- 영어 외 UI 언어 (구조는 다국어 대응 가능하게 설계, §7.4)
- iOS 버전

---

## 2. 사용자

### 2.1 대상 사용자
**한글을 대략 읽을 수 있는 외국인 방문자.** 자모를 알고 천천히 소리 내어 읽을 수 있으나, 어휘력은 거의 없는 수준.

### 2.2 페르소나
| | Emma (28, 미국) | Kenji (35, 일본) |
|---|---|---|
| 상황 | 다음 달 첫 한국 여행. 출국 전 비행기에서 공부 | 출장으로 서울 체류 중 |
| 한국어 수준 | 앱으로 한글 자모만 익힘 | K-드라마로 한글 읽기 가능, 어휘는 적음 |
| 원하는 것 | 화장실·출구·약국 정도는 바로 알아보기 | 식당 간판, 영업시간 문구 이해 |
| 사용 환경 | 기내 모드 (오프라인) | 지하철 이동 중 짧게 |

### 2.3 핵심 사용 시나리오
1. 앱을 열고 **"Food & Drink"** 덱을 고른다.
2. 화면에 빨간 바탕에 흰 글씨로 **「분식」**이라고 쓰인 간판이 보인다. 소리 내어 "분식"이라고 읽어 본다.
3. 카드를 **탭**하면 뒷면으로 뒤집히며 `bunsik` · **Korean snack food** · "떡볶이, 김밥 등을 파는 가게"라는 설명이 나온다.
4. 🔊 버튼을 눌러 발음을 듣는다.
5. 손가락을 **왼쪽으로 밀어** 다음 간판 **「포장」**으로 넘어간다. 앞 카드가 다시 보고 싶으면 **오른쪽으로 밀어** 돌아간다.
6. 헷갈리는 카드는 ☆을 눌러 저장하고, 나중에 **Saved** 탭에서 모아 본다.
7. 덱을 끝까지 본 뒤 **[Take Quiz]**를 눌러 10문제 퀴즈를 푼다. 「약국」 간판을 보고 보기 4개 중 **Pharmacy**를 고른다.
8. 결과 화면에서 틀린 문제만 모아 **[Retry mistakes]**로 다시 풀거나, ☆로 한 번에 저장한다.

---

## 3. 기능 요구사항 (Functional Requirements)

우선순위: **P0** = 1차 버전 필수, **P1** = 1차 버전 목표, **P2** = 이후 버전

### 3.1 카드 넘기기 (핵심 기능)

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-1 | 카드는 한 화면에 한 장씩, **가로 방향 페이저**로 표시한다. | P0 |
| FR-2 | 손가락을 **오른쪽 → 왼쪽(←)으로 밀면 다음 카드**로 이동한다. | P0 |
| FR-3 | 손가락을 **왼쪽 → 오른쪽(→)으로 밀면 이전 카드**로 이동한다. | P0 |
| FR-4 | 첫 카드에서 이전으로, 마지막 카드에서 다음으로 밀면 이동하지 않고 살짝 튕기는(오버스크롤) 효과만 보인다. 순환(wrap-around)하지 않는다. | P0 |
| FR-5 | 마지막 카드 다음에는 **덱 완료 카드**("You've seen all N signs!", N은 덱의 실제 카드 수)를 보여주며, [Take Quiz] [처음부터 다시] [덱 목록으로] 버튼을 제공한다. | P1 |
| FR-6 | 화면 하단에 현재 위치를 `12 / 50` 형식과 진행 막대로 표시한다. | P0 |
| FR-7 | 스와이프가 어려운 사용자를 위해 하단에 **◀ 이전 / 다음 ▶ 버튼**도 제공한다(스와이프와 동일 동작). | P0 |
| FR-8 | 스와이프는 손가락을 따라 카드가 실시간으로 움직이며, 화면 폭의 약 30% 이상 밀거나 빠르게 튕기면(fling) 넘어간다. 그 이하는 원래 카드로 복귀한다. | P0 |

**수용 기준 (FR-2, FR-3)**
- Given 덱의 3번째 카드를 보고 있을 때, When 왼쪽으로 스와이프하면, Then 4번째 카드가 보이고 위치 표시가 `4 / N`이 된다.
- Given 덱의 3번째 카드를 보고 있을 때, When 오른쪽으로 스와이프하면, Then 2번째 카드가 보이고 위치 표시가 `2 / N`이 된다.
- 카드를 넘기면 다음 카드는 항상 **앞면**(간판 면) 상태로 보인다.

### 3.2 카드 내용

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-10 | **앞면**: 간판 그림만 표시한다. 한국어 글자 외 영어 뜻·로마자는 보이지 않는다(먼저 떠올려 보게 하기 위함). | P0 |
| FR-11 | 카드를 **탭**하면 3D 뒤집기 애니메이션(약 300ms)으로 **뒷면**을 보여준다. 다시 탭하면 앞면으로 돌아온다. | P0 |
| FR-12 | **뒷면** 표시 항목: ① 한국어 단어 ② 표준 발음 `[식땅]`(표기와 다를 때만) ③ 로마자 표기(국립국어원 로마자 표기법) ④ 영어 뜻 ⑤ 한 줄 설명(어디서 볼 수 있는지, 무엇을 하는 곳인지) ⑥ 카테고리 태그 | P0 |
| FR-13 | 외래어는 원어를 표시한다(예: 카페 ← café, 세일 ← sale). 한글을 읽을 줄 아는 사용자에게 "읽어 보니 아는 단어"라는 성취감을 준다. | P1 |
| FR-14 | 뒷면에 🔊 버튼을 두고, 누르면 한국어 음성으로 단어를 읽어준다(§3.4). | P0 |

### 3.3 간판 그리기

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-20 | 간판은 사진이 아니라 **앱이 코드로 그린다**: 배경색, 글자색, 테두리, 글꼴 굵기, 방향(가로/세로)을 데이터로 지정한다. | P0 |
| FR-21 | 최소 **4가지 간판 스타일**을 지원한다: ① 가로형 상점 간판 ② 세로형 돌출 간판(약국·병원 등) ③ 안내 표지판(출구·화장실 — 공공시설 스타일) ④ 유리문·창문 스티커형(영업중·금연·당김). | P0 |
| FR-22 | 간판에는 실제처럼 보조 장식(전화번호 줄, 작은 아이콘 등)을 넣을 수 있으나, **학습 대상 단어가 가장 크고 눈에 띄어야 한다.** | P1 |
| FR-23 | 실존하는 상호·브랜드 로고는 사용하지 않는다(예: 특정 편의점 체인의 색 조합·로고 X). | P0 |

### 3.4 발음 듣기

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-30 | Android 기본 TTS(TextToSpeech, `ko-KR`)로 단어를 읽는다. 오프라인에서도 동작해야 한다. | P0 |
| FR-31 | 기기에 한국어 음성 데이터가 없으면 🔊 버튼을 비활성화하고, 탭 시 "Korean voice not installed — open settings?" 안내와 함께 TTS 설정 화면으로 이동할 수 있게 한다. | P0 |
| FR-32 | 재생 중 다시 누르면 처음부터 다시 읽는다. 카드를 넘기면 재생을 멈춘다. | P1 |
| FR-33 | 0.75배속 "천천히 듣기" 옵션 | P2 |

### 3.5 덱(카테고리)

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-40 | 앱은 **하단 탭 3개(Learn · Quiz · Saved)**로 구성한다. Learn 탭에서 덱을 고른다. 1차 버전 덱: **All Signs**, **Food & Drink**, **Shopping & Services**, **Getting Around**, **Health & Safety**, **Facilities**. 저장 카드 덱(**Saved**)은 Saved 탭에서 연다(§4.13). | P0 |
| FR-44 | Learn 탭 맨 위에 **이어서 보기(Continue)** 배너로 마지막으로 보던 덱·카드로 바로 돌아갈 수 있게 한다(§4.7). | P1 |
| FR-41 | 각 덱 항목에 카드 수와 진행 상황(마지막으로 본 위치)을 표시한다. | P1 |
| FR-42 | 덱을 다시 열면 **마지막으로 보던 카드부터** 이어서 보여준다. | P1 |
| FR-43 | 덱 화면 상단에 **섞기(Shuffle)** 토글을 둔다. 켜면 카드 순서를 무작위로 섞는다(덱을 열 때마다 새로 섞음). | P1 |

### 3.6 저장(즐겨찾기)

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-50 | 카드 우측 상단 ☆ 버튼으로 카드를 저장/해제한다. 앞면·뒷면 모두에서 가능. | P1 |
| FR-51 | 저장한 카드는 **Saved 탭**에 최근 저장 순으로 모이며, 여기서 저장 카드만으로 학습(Study)하거나 퀴즈를 볼 수 있다. 저장 카드가 0개면 "Tap ☆ on any card to save it here." 안내를 보여준다. | P1 |
| FR-53 | 저장·해제 직후 스낵바에 [Undo]를 제공한다. | P1 |
| FR-52 | 저장 상태는 앱을 종료해도 유지된다. | P1 |

### 3.7 설정

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-60 | 로마자 표기 보이기/숨기기 (기본: 보이기). 한글 읽기에 익숙해진 사용자는 끌 수 있다. | P1 |
| FR-61 | 학습 기록 초기화(진행 위치 + 저장 카드 + 퀴즈 기록). 확인 대화상자 필수. | P2 |
| FR-62 | 앱 정보(버전, 오픈소스 라이선스). | P2 |

### 3.8 퀴즈

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-70 | **Quiz 탭**, 덱 완료 페이지, Saved 탭에서 퀴즈를 시작할 수 있다. 퀴즈 범위는 선택한 덱의 카드다(All Signs, 카테고리, Saved). | P0 |
| FR-71 | 퀴즈 한 회는 **10문제**. 덱 카드가 10장보다 적으면 덱 카드 수만큼 출제한다. 한 회 안에서 같은 카드는 두 번 나오지 않는다. | P0 |
| FR-72 | **문제 유형 A — 간판 → 뜻**: 간판 그림을 보여주고 영어 뜻 보기 4개 중 하나를 고른다. | P0 |
| FR-73 | **문제 유형 B — 뜻 → 간판**: 영어 뜻을 보여주고 한국어 단어 보기 4개 중 하나를 고른다. 한글을 읽는 능력을 확인하는 문제다. | P0 |
| FR-74 | **문제 유형 C — 듣고 고르기**: 🔊로 단어를 들려주고 한국어 단어 보기 4개 중 하나를 고른다. 한국어 TTS가 없는 기기에서는 이 유형을 출제하지 않는다. | P1 |
| FR-75 | 한 회 안에서 문제 유형을 섞어 출제한다(설정 없이 자동). | P0 |
| FR-76 | **오답 보기**는 정답과 다른 카드 3개에서 뽑되, **같은 카테고리를 우선**한다(너무 쉬운 보기 방지). 같은 카테고리 카드가 부족하면 전체 카드에서 채운다. 뜻이나 단어가 정답과 똑같은 보기는 만들지 않는다. | P0 |
| FR-77 | 보기를 고르면 즉시 정답(초록)/오답(빨강)을 표시하고, 오답이면 정답 보기도 초록으로 표시한다. 그 아래에 해당 카드의 뒷면 정보(발음, 로마자, 뜻)를 짧게 보여주고 🔊로 들을 수 있다. | P0 |
| FR-78 | [Next] 버튼으로 다음 문제로 넘어간다. 퀴즈 중에는 스와이프로 문제를 넘기지 않는다(실수로 건너뛰기 방지). | P0 |
| FR-79 | 진행 상황을 `3 / 10` 형식과 진행 막대로 표시한다. 퀴즈 도중 뒤로가기를 누르면 "Quit quiz?" 확인 후 종료하며, 기록은 남기지 않는다. | P0 |
| FR-80 | **결과 화면**: 점수(`8 / 10`), 틀린 문제 목록(간판 썸네일 + 단어 + 뜻), 버튼 [Retry mistakes] [Save mistakes ☆] [New quiz] [Done]. | P0 |
| FR-81 | [Retry mistakes]는 이번 회에 틀린 카드만으로 새 퀴즈를 시작한다. | P1 |
| FR-82 | 덱별 **최고 점수(%)와 마지막 응시일**을 저장하고 Quiz 탭 목록에 표시한다(§4.10). | P1 |
| FR-83 | 오답 보기는 전체 카드에서 채울 수 있으므로(FR-76), 덱에 카드가 **1장 이상**이면 퀴즈를 시작할 수 있다. 카드가 0장인 덱(예: 비어 있는 Saved)은 퀴즈 버튼을 비활성화하고 "Save some signs first." 안내를 보인다. | P0 |

**수용 기준 (퀴즈)**
- Given 카드 12장인 덱, When 퀴즈를 시작하면, Then 서로 다른 카드 10개로 10문제가 나온다.
- Given 카드 3장인 Saved 덱, When 퀴즈를 시작하면, Then 3문제가 나오고 각 문제의 보기는 4개이며 정답은 정확히 1개다.
- 모든 문제에서 보기 4개는 서로 다르고, 정답의 위치는 무작위다.
- 오답 선택 후 [Next]를 누르기 전까지 다른 보기를 다시 고를 수 없다.

### 3.9 카드 추가 (확장성)

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-90 | 1차 버전은 **카드 50장**을 제공한다. | P0 |
| FR-91 | 새 카드는 `signs.json`에 항목을 추가하는 것만으로 반영된다. **Kotlin 코드 수정 없이** 덱 목록, 카드 수, 카드 뷰어, 퀴즈 출제·오답 보기에 자동 포함된다. | P0 |
| FR-92 | 덱 카드 수·완료 문구·퀴즈 문제 수 등 카드 수와 관련된 모든 표시는 **하드코딩하지 않고** 실제 데이터에서 계산한다. | P0 |
| FR-93 | 새 카테고리를 추가할 때는 `categories` 목록(§6.2)에 항목 하나만 추가하면 Learn·Quiz 탭에 새 덱이 생긴다. | P1 |
| FR-94 | 카드가 추가·삭제되어도 기존 사용자의 저장 카드·진행 위치·퀴즈 기록이 깨지지 않는다(§6.5). | P0 |

### 3.10 온보딩

| ID | 요구사항 | 우선순위 |
|---|---|---|
| FR-100 | 첫 실행 시 3페이지 온보딩을 보여준다. 카드 뷰어와 같은 방향의 스와이프로 넘기며, Skip으로 건너뛸 수 있다(§4.6). | P1 |
| FR-101 | 온보딩은 한 번만 보이며, 설정의 **Replay intro**로 다시 볼 수 있다. | P1 |
| FR-102 | 카드 뷰어의 "Tap to flip · Swipe for next" 힌트는 사용자가 뒤집기와 스와이프를 한 번씩 해 본 뒤 다시 보이지 않는다. | P1 |

---

## 4. 화면 설계 명세

이 장은 화면설계서(와이어프레임·스토리보드)를 바로 그릴 수 있도록 **화면 목록, 공통 디자인 규칙, 화면별 레이아웃·구성요소·상태·동작·문구**를 정의한다. 모든 치수는 **dp**(글자는 **sp**) 단위다.

### 4.1 기준 프레임

| 항목 | 값 |
|---|---|
| 기준 화면 | **360 × 800dp** (세로). 검수용 보조 화면: 411 × 914dp(에뮬레이터 Medium Phone) |
| 방향 | 세로 고정 |
| 화면 표시 | Edge-to-edge. 상태 표시줄(약 24dp)과 하단 제스처 영역(약 16~48dp)은 시스템 inset으로 비워 둔다 |
| 좌우 여백 | 화면 가장자리에서 **16dp** (카드 뷰어의 카드는 24dp) |
| 격자 | 4dp 단위. 구성요소 간 기본 간격 12dp, 구역 간 간격 24dp |
| 태블릿 | 콘텐츠 최대 폭 480dp, 가운데 정렬 (NFR-41) |

### 4.2 디자인 시스템

#### 4.2.1 색상 토큰 — "차분한 네이비 + 오렌지"
UI는 절제하고 **간판 그림이 가장 눈에 띄도록** 한다. 간판 그림 자체의 색은 데이터(`style.*`)를 따르며 테마와 무관하다.

| 토큰 | 라이트 | 다크 | 용도 |
|---|---|---|---|
| `primary` | `#1F2A44` 네이비 | `#AFC3E8` | 주요 버튼, 선택된 탭 아이콘, 강조 텍스트 |
| `onPrimary` | `#FFFFFF` | `#11151C` | primary 위 글자 |
| `primaryContainer` | `#E3E8F2` | `#2B3650` | 선택된 탭 배경 알약, 토널 버튼, All Signs 덱 배경 |
| `onPrimaryContainer` | `#1F2A44` | `#DCE5F7` | primaryContainer 위 글자 |
| `accent` | `#F57C00` 오렌지 | `#FF9A3D` | 진행 막대, 점수 링, 강조 배지 |
| `onAccent` | `#1F2A44` | `#11151C` | accent 위 글자 (흰 글자 금지: 대비 부족) |
| `background` | `#F5F6F8` | `#11151C` | 화면 배경 |
| `surface` | `#FFFFFF` | `#1A202B` | 카드, 목록 항목, 하단 탭 |
| `surfaceVariant` | `#ECEEF2` | `#242B38` | 보조 영역, 비활성 트랙 |
| `textPrimary` | `#1A1C20` | `#E7E9EE` | 본문 |
| `textSecondary` | `#5B6270` | `#A5ADBB` | 보조 설명, 로마자 |
| `textDisabled` | `#A0A6B1` | `#5F6775` | 비활성 |
| `outline` | `#D5D9E0` | `#343C4A` | 테두리, 구분선 |
| `success` / `successContainer` | `#2E7D32` / `#E8F5E9` | `#81C784` / `#1E3323` | 퀴즈 정답 |
| `error` / `errorContainer` | `#C62828` / `#FDECEA` | `#EF9A9A` / `#3A1F22` | 퀴즈 오답, 초기화 버튼 |
| `star` | `#FFB300` | `#FFC94D` | 저장(★) 아이콘 |
| `scrim` | `#000000` 40% | `#000000` 60% | 대화상자 뒤 어둡게 |

#### 4.2.2 글꼴
- 글꼴: 시스템 기본(라틴 Roboto, 한글 Noto Sans CJK KR). 별도 글꼴 파일을 넣지 않는다(NFR-3).
- 한국어 학습 단어는 같은 위계의 영어보다 **한 단계 크게** 쓴다.

| 스타일 | 크기/행간 | 굵기 | 사용처 |
|---|---|---|---|
| `headline` | 24/32sp | SemiBold | 탭 화면 제목 |
| `titleLarge` | 22/28sp | SemiBold | 카드 뒷면 한국어 단어 보조, 결과 메시지 |
| `title` | 18/24sp | SemiBold | 앱 바 제목, 덱 이름 |
| `body` | 16/24sp | Regular | 본문, 설명 |
| `label` | 14/20sp | Medium | 버튼, 칩, 보조 정보 |
| `caption` | 12/16sp | Regular | 날짜, 힌트 |
| `koDisplay` | 36/44sp | Bold | 카드 뒷면 한국어 단어 |
| `meaning` | 28/36sp | SemiBold | 카드 뒷면 영어 뜻 |
| `koChoice` | 22/28sp | Medium | 퀴즈 한국어 보기 |
| `score` | 40/48sp | Bold | 퀴즈 결과 점수 |

#### 4.2.3 모양 · 그림자 · 아이콘
| 항목 | 값 |
|---|---|
| 모서리 반경 | 학습 카드 20dp · 목록 카드 16dp · 버튼/보기 12dp · 칩 8dp · 대화상자 28dp |
| 그림자 | 라이트: 학습 카드 2dp, 목록 카드 1dp / 다크: 그림자 대신 surface 명도 차이 |
| 아이콘 | Material Symbols **Rounded**, 24dp (터치 영역 48dp) |
| 터치 영역 | 최소 48 × 48dp (NFR-21) |

#### 4.2.4 모션
| 동작 | 시간 · 곡선 |
|---|---|
| 카드 스와이프 정착 | 스프링(감쇠 1.0, 강성 Medium-Low) — `HorizontalPager` 기본 |
| 카드 뒤집기 | Y축 회전 0°→180°, **300ms**, FastOutSlowIn. 90° 지점에서 앞/뒷면 교체. 카메라 거리 12 × density |
| 탭 전환 | 크로스페이드 150ms |
| 전체 화면 진입(카드 뷰어·퀴즈) | 오른쪽에서 슬라이드 인 300ms |
| 퀴즈 보기 색 변화 | 150ms |
| 퀴즈 피드백 패널 | 아래에서 슬라이드 업 200ms |
| ★ 저장 | 아이콘 1.0→1.2→1.0 크기 튕김 200ms |
| 시스템 "애니메이션 줄이기" 켜짐 | 뒤집기·튕김은 페이드 100ms로 대체 |

### 4.3 화면 목록 및 이동

#### 4.3.1 화면 목록
| ID | 화면 | 진입 | 하단 탭 |
|---|---|---|---|
| SCR-00 | 스플래시 | 앱 실행 | – |
| SCR-01 | 온보딩 (3페이지) | 첫 실행, 설정 > Replay intro | – |
| SCR-10 | **Learn** 탭 — 덱 목록 | 기본 시작 화면 | ● |
| SCR-11 | 카드 뷰어 (앞면/뒷면) | SCR-10 덱 선택, SCR-30 Study/카드 선택 | – (전체 화면) |
| SCR-12 | 덱 완료 페이지 | SCR-11 마지막 카드 다음 | – |
| SCR-20 | **Quiz** 탭 — 퀴즈 범위 선택 | 하단 탭 | ● |
| SCR-21 | 퀴즈 문제 (유형 A/B/C) | SCR-20, SCR-12, SCR-30, SCR-22 | – (전체 화면) |
| SCR-22 | 퀴즈 결과 | SCR-21 마지막 문제 후 | – |
| SCR-30 | **Saved** 탭 — 저장 카드 | 하단 탭 | ● |
| SCR-40 | 설정 | 각 탭 상단 ⚙ | – |
| SCR-90 | 데이터 오류 | 카드 데이터 로드 실패 | – |
| DLG-01 | 퀴즈 그만두기 확인 | SCR-21 ✕ 또는 뒤로가기 | |
| DLG-02 | 기록 초기화 확인 | SCR-40 | |
| DLG-03 | 한국어 음성 없음 안내 | 비활성 🔊 탭 | |

#### 4.3.2 화면 이동도
```
SCR-00 Splash ─(첫 실행)─▶ SCR-01 Onboarding ─Get started─┐
      └────────(이후 실행)───────────────────────────────┤
                                                          ▼
              ┌──────────── 하단 탭 ────────────┐
              │ SCR-10 Learn │ SCR-20 Quiz │ SCR-30 Saved │ ──⚙──▶ SCR-40 Settings
              └──────┬───────┴──────┬──────┴──────┬───────┘
                 덱 탭 │        Start │      Study/카드 │  Quiz
                     ▼              │             ▼     │
              SCR-11 Card Viewer ◀──┼─────────────┘     │
                     │ 마지막 다음     │                   │
                     ▼              ▼                   │
              SCR-12 Deck Complete ─Take quiz─▶ SCR-21 Quiz ◀┘
                                                 │ 10문제 후
                                                 ▼
                                          SCR-22 Result ─Retry mistakes / New quiz─▶ SCR-21
```

#### 4.3.3 뒤로가기 규칙
| 현재 화면 | 시스템 뒤로가기 / ← 동작 |
|---|---|
| SCR-10 Learn | 앱 종료 |
| SCR-20 Quiz, SCR-30 Saved | Learn 탭으로 이동 |
| SCR-11 카드 뷰어, SCR-12 | 진입한 탭(Learn 또는 Saved)으로 복귀. 현재 카드 `id`를 마지막 위치로 저장 |
| SCR-21 퀴즈 | **DLG-01** 표시 |
| SCR-22 결과 | 진입한 탭(Quiz/Learn/Saved)으로 복귀 |
| SCR-40 설정 | 이전 탭으로 복귀 |
| SCR-01 온보딩 | 첫 실행: 앱 종료 / 다시 보기: 설정으로 복귀 |

#### 4.3.4 내비게이션 경로 (구현 참고)
`onboarding` · `learn` · `quiz` · `saved` · `settings` · `deck/{deckId}?startId={signId}` · `quiz/run/{deckId}?ids={id1,id2,…}` · `quiz/result`
- `deckId`: `all`, `saved`, 또는 카테고리 `id`
- `ids`: Retry mistakes 시 출제할 카드 `id` 목록

### 4.4 공통 구성요소

| ID | 구성요소 | 규격 |
|---|---|---|
| CMP-01 | **상단 앱 바** | 높이 64dp, 배경 `background`. 탭 화면: 왼쪽 16dp에 제목(`headline`), 오른쪽 ⚙(48dp). 하위 화면: 왼쪽 ←(48dp) + 제목(`title`) + 오른쪽 동작 아이콘. 스크롤 시 `surface`로 바뀌고 1dp 구분선 |
| CMP-02 | **하단 탭 바** | Material 3 NavigationBar, 높이 80dp, 배경 `surface`. 탭 3개: **Learn**(`menu_book`) · **Quiz**(`quiz`) · **Saved**(`star`). 선택 탭: 아이콘 `primary` + 64×32dp 알약 배경 `primaryContainer` + 라벨 `label` Bold. 비선택: 아이콘·라벨 `textSecondary`. 전체 화면(SCR-11/12/21/22/40/01)에서는 숨김 |
| CMP-03 | **간판(SignBoard)** | §4.5 참고. 크기는 부모가 정하고 내부는 비율 유지 |
| CMP-04 | **미니 간판 썸네일** | CMP-03을 56×56dp(목록) 또는 타일 폭에 맞게 축소. 배경막 포함, 모서리 12dp. 글자 최소 10sp 미만이면 첫 글자만 표시 |
| CMP-05 | **덱 목록 카드** | §4.7 참고 |
| CMP-06 | **주 버튼(Filled)** | 높이 56dp(화면 하단 CTA) 또는 48dp, 모서리 12dp, 배경 `primary`, 글자 `onPrimary` `label` 16sp. 비활성: `textDisabled` 12% 배경 |
| CMP-07 | **토널 버튼** | 높이 48dp, 배경 `primaryContainer`, 글자 `onPrimaryContainer` |
| CMP-08 | **외곽선 버튼** | 높이 48dp, 1dp `outline`, 글자 `primary` |
| CMP-09 | **텍스트 버튼** | 높이 48dp, 글자 `primary` (위험 동작은 `error`) |
| CMP-10 | **진행 막대** | 높이 4dp, 모서리 2dp, 채움 `accent`, 트랙 `surfaceVariant`. 값 변경 시 250ms 애니메이션 |
| CMP-11 | **★ 저장 토글** | 48dp 터치, 아이콘 24dp. 미저장: `star` 외곽선 아이콘 `textSecondary` / 저장: 채운 `star` 아이콘 `star` 색. 탭 시 스낵바(CMP-13) |
| CMP-12 | **🔊 발음 버튼** | 48dp 원형, 아이콘 `volume_up` `primary`. 재생 중: 아이콘이 `graphic_eq`로 바뀌고 펄스. TTS 없음: `textDisabled` + 탭 시 DLG-03 |
| CMP-13 | **스낵바** | 하단 탭 위 16dp, 모서리 8dp, 4초. 문구는 §4.15 |
| CMP-14 | **카테고리 칩** | 높이 28dp, 모서리 8dp, 배경 `surfaceVariant`, `caption` Medium, 앞에 `#` |
| CMP-15 | **빈 상태** | 가운데 정렬: 아이콘 96dp(`textDisabled`) · 제목 `title` · 설명 `body` `textSecondary` · 버튼(선택) |

### 4.5 간판 그리기 규격 (CMP-03)

간판은 **배경막(backdrop)** 위에 그린다. 배경막은 간판이 붙어 있는 장소를 암시하며, 테마와 무관하게 고정 색이다.

| 스타일 `type` | 쓰임 | 배경막 | 간판 모양 · 비율 | 글자 |
|---|---|---|---|---|
| `storefront` 가로 상점 간판 | 식당, 편의점, 노래방 | 건물 벽 `#E4DED5`→`#D6CFC4` 세로 그라데이션 | 직사각형 **가로:세로 = 2.6:1**, 배경막 폭의 88%, 모서리 4dp. `border` 색 테두리 6dp를 안쪽 6dp 띄워 이중선 | 한 줄, Bold, 자간 +8%. 자동 크기: 최대 72sp ~ 최소 28sp. 간판 높이의 55% 이내 |
| `vertical` 세로 돌출 간판 | 약국, 병원 | 건물 벽(위와 동일) | 직사각형 **1:3.2**, 배경막 높이의 85%, 가로 가운데. 모서리 6dp, 테두리 4dp | 한 글자씩 세로 배열, Bold, 글자 크기 = 간판 폭의 60% |
| `public` 공공 안내 표지판 | 출구, 화장실, 지하철 | 콘크리트 `#CFD5DC` 단색 | 직사각형 **2:1**, 모서리 8dp, 테두리 없음. 왼쪽 1/3에 픽토그램(`style.icon`, 간판 높이의 50%) | Bold, 최대 56sp. 픽토그램 오른쪽 가운데 정렬 |
| `sticker` 유리문 스티커 | 영업중, 당기세요, 금연 | 유리 `#CFE3EE`→`#A9C6D6` 대각선 그라데이션 + 흰색 반사 사선 2줄(투명도 30%) | `style.shape`: `circle`(지름 = 배경막 짧은 변의 70%) 또는 `rect`(2:1, 모서리 16dp) | Bold, 최대 56sp. 원형이면 최대 2줄 |

공통 규칙
- **간판에는 영어를 쓰지 않는다.** 실제 공공 표지판에는 영어가 함께 있지만, 앱에서는 앞면에서 뜻을 떠올리게 하기 위해 한국어만 표시한다.
- `style.subText`(전화번호, "24시" 등)는 `caption` 크기로 간판 아래쪽 오른쪽에 둔다. 학습 단어보다 커질 수 없다(FR-22).
- 글자와 간판 배경의 대비가 3:1 미만인 데이터는 데이터 검증 테스트에서 경고한다.
- 실제 사진(`image`)이 있으면 배경막·간판 대신 사진을 꽉 채워(`Crop`) 보여준다(§6.4).

### 4.6 SCR-01 온보딩

첫 실행 시 1회. 3페이지를 **카드 뷰어와 같은 방향의 스와이프**로 넘겨, 앱의 핵심 제스처를 자연스럽게 익히게 한다.

```
┌──────────────────────────────┐ 0
│                       Skip   │ 24~72  상단: Skip(텍스트 버튼, 오른쪽 16dp)
│                              │
│      ┌────────────────┐      │ 120
│      │   일러스트       │      │        240×240dp, 가운데
│      │   (페이지별)     │      │
│      └────────────────┘      │ 360
│                              │
│   Read the signs around you  │ 392    headline, 가운데
│                              │
│   You can already sound out  │ 440    body textSecondary, 가운데, 최대 3줄
│   Hangul. Now learn what     │
│   the signs actually mean.   │
│                              │
│            ● ○ ○             │ 640    페이지 점 8dp, 간격 8dp (현재: primary, 나머지: outline)
│  ┌────────────────────────┐  │ 680
│  │          Next          │  │        CMP-06 56dp, 좌우 16dp
│  └────────────────────────┘  │ 736
└──────────────────────────────┘ 800
```

| 페이지 | 일러스트 | 제목 | 설명 | 버튼 |
|---|---|---|---|---|
| 1 | 가로 간판 「식당」 (CMP-03 실물 사용) | Read the signs around you | You can already sound out Hangul. Now learn what the signs actually mean. | Next |
| 2 | 카드 + 왼쪽으로 미는 손 아이콘이 1.2초마다 반복 이동 | Swipe for the next sign | Swipe left for the next sign, right to go back. Tap a card to see its meaning. | Next |
| 3 | 4지선다 보기 중 하나가 초록으로 바뀌는 그림 | Test yourself | Take quick quizzes and save the signs you miss. | **Get started** |

- 완료(또는 Skip) 시 `onboardingDone = true` 저장 후 SCR-10으로 이동(뒤로가기로 돌아오지 않음).

### 4.7 SCR-10 Learn 탭 (덱 목록)

```
┌──────────────────────────────┐ 0
│ (상태 표시줄)                 │ 24
│ Ganpan Change            ⚙   │ 24~88   CMP-01, 부제 없음
├──────────────────────────────┤
│ ┌──────────────────────────┐ │ 96      [A] 이어서 보기 배너 (조건부)
│ │ ┌────┐ Continue          │ │         높이 88dp, primaryContainer, 모서리 16dp
│ │ │식당│ Food & Drink        │ │
│ │ └────┘ Sign 5 of 12    ▶ │ │
│ └──────────────────────────┘ │ 184
│                              │
│ Decks                        │ 208     섹션 제목 title, 아래 8dp
│ ┌──────────────────────────┐ │ 240     [B] All Signs (강조형)
│ │ ┌────┐ All Signs        › │ │         높이 88dp, primary 배경, onPrimary 글자
│ │ │분식│ 50 signs           │ │
│ │ └────┘ ━━━━━░░░░░░░░░░░░ │ │
│ └──────────────────────────┘ │ 328
│ ┌──────────────────────────┐ │ 340     [C] 카테고리 덱 (반복, 간격 12dp)
│ │ ┌────┐ Food & Drink     › │ │         높이 88dp, surface, 모서리 16dp, 그림자 1dp
│ │ │포장│ 12 signs · 5/12    │ │
│ │ └────┘ ━━━━━━━░░░░░░░░░░ │ │
│ └──────────────────────────┘ │
│  …                           │
├──────────────────────────────┤ 720
│  📖 Learn   ❓ Quiz   ★ Saved │ 720~800 CMP-02
└──────────────────────────────┘
```

| 구성요소 | 내용 · 규격 | 동작 |
|---|---|---|
| [A] Continue 배너 | 마지막으로 본 덱이 있고, 그 덱의 마지막 위치가 1번째 카드가 아닐 때만 표시. 썸네일(CMP-04, 마지막 카드) · "Continue" `label` `textSecondary` · 덱 이름 `title` · "Sign 5 of 12" `label` · 오른쪽 ▶ 아이콘 | 탭 → SCR-11(해당 덱, 해당 카드) |
| [B] All Signs | 모든 카드. 썸네일 = 전체 1번째 카드. "50 signs"(실제 수). 진행 막대 = 마지막 위치 ÷ 카드 수 | 탭 → SCR-11 |
| [C] 카테고리 덱 | `categories.order` 순서. 제목 = `title.en`. 부제: 처음이면 "12 signs", 본 적 있으면 "12 signs · 5/12" | 탭 → SCR-11 |
| ⚙ | 설정 아이콘 | 탭 → SCR-40 |

- 카드가 0장인 카테고리는 목록에서 숨긴다.
- 목록은 세로 스크롤. 하단 탭 바에 가리지 않도록 아래 여백 16dp.

### 4.8 SCR-11 카드 뷰어

#### 4.8.1 레이아웃 (앞면)
```
┌──────────────────────────────┐ 0
│ (상태 표시줄)                 │ 24
│ ←  Food & Drink          🔀  │ 24~88   CMP-01: ←, 제목(덱 이름), 섞기 토글
│                              │
│  ┌────────────────────────┐  │ 104     [A] 학습 카드: 좌우 24dp, 위 16dp
│  │                     ☆  │  │         ★ 토글: 카드 안 오른쪽 위 8dp
│  │                        │  │
│  │   ┌────────────────┐   │  │         [B] CMP-03 간판 (카드 안 여백 16dp)
│  │   │   분  식        │   │  │
│  │   └────────────────┘   │  │
│  │                        │  │
│  │                        │  │
│  └────────────────────────┘  │ 600     카드 높이 = 남은 공간, 최대 520dp
│  Tap to flip · Swipe for next │ 616     [C] 힌트 caption textSecondary (조건부)
│                              │
│   (◀)       5 / 12       (▶) │ 660~720 [D] 조작 줄 높이 64dp
│ ━━━━━━━━━━━━━░░░░░░░░░░░░░░░ │ 728     [E] CMP-10 진행 막대, 좌우 24dp
│ (제스처 영역)                 │ 800
└──────────────────────────────┘
```

| 구성요소 | 내용 · 규격 | 동작 |
|---|---|---|
| ← | 뒤로 | §4.3.3 |
| 제목 | 덱 이름 (`title`), 한 줄 말줄임 | – |
| 🔀 섞기 | 꺼짐: `shuffle` `textSecondary` / 켜짐: `shuffle_on` `primary` + 배경 `primaryContainer` 원 | 탭 → 순서 섞기/복원, 1번째 카드로 이동, 스낵바 "Shuffled" / "Original order" |
| [A] 학습 카드 | 배경 `surface`, 모서리 20dp, 그림자 2dp. 페이지 사이 간격 16dp(옆 카드가 살짝 보이지 않게 0dp peek) | 탭 → 뒤집기(§4.2.4). 좌우 스와이프 → 이전/다음 (FR-2/3/8) |
| ☆ / ★ | CMP-11 | 탭 → 저장 토글, 스낵바 |
| [B] 간판 | CMP-03, 카드 안 상하좌우 16dp | – |
| [C] 힌트 | "Tap to flip · Swipe for next". 사용자가 **뒤집기 1회 + 스와이프 1회**를 모두 해 볼 때까지 표시 후 영구 숨김 | – |
| [D] ◀ | 48dp 원형 외곽선 버튼, 왼쪽 24dp. 1번째 카드에서 비활성(38% 투명) | 탭 → 이전 카드 |
| [D] 위치 | "5 / 12" `label` 16sp, 가운데 | – |
| [D] ▶ | 48dp 원형 외곽선 버튼, 오른쪽 24dp. 마지막 카드에서도 활성(→ SCR-12) | 탭 → 다음 카드 |
| [E] 진행 막대 | 값 = 현재 번호 ÷ 카드 수 | – |

#### 4.8.2 카드 뒷면
```
  ┌────────────────────────┐
  │                     ★  │
  │ 약국              (🔊) │   koDisplay 36sp + CMP-12 (오른쪽 정렬, 세로 가운데)
  │ [약꾹] · yakguk        │   body textSecondary. 발음 없으면 "yakguk"만, 로마자 끄면 "[약꾹]"만
  │                        │   24dp
  │ Pharmacy               │   meaning 28sp, primary
  │ ┌──────────┐           │   외래어 칩 (FR-13): "from café" CMP-14, 해당 시에만
  │                        │   16dp
  │ Look for the red 약    │   body textPrimary, 최대 4줄, 넘치면 카드 안 스크롤
  │ sign. Most open until  │
  │ 9 pm.                  │
  │                        │
  │ #Health & Safety       │   CMP-14, 카드 아래쪽 왼쪽 24dp
  └────────────────────────┘
```
- 카드 안 여백 24dp, 정렬 왼쪽.
- 뒷면에서 스와이프하면 다음 카드는 앞면으로 나타난다(FR-11 수용 기준).
- 시스템 글꼴 200%: 설명이 먼저 스크롤 영역으로 들어가고, 단어·뜻은 잘리지 않는다(NFR-23).

#### 4.8.3 상태
| 상태 | 표시 |
|---|---|
| 기본 | 위 레이아웃 |
| Saved 덱에서 진입 + 마지막 카드 저장 해제 | 카드는 현재 세션에서는 남겨 두고(갑자기 사라지지 않게), 다음 진입 시 제외 |
| 덱 카드 0장 | 진입 불가(Learn에서 숨김, Saved는 Study 버튼 비활성) |
| TTS 준비 중(앱 시작 직후) | 🔊 회색 + 작은 원형 로딩 16dp |

### 4.9 SCR-12 덱 완료 페이지
카드 뷰어 페이저의 **마지막 다음 페이지**로 붙는다(오른쪽으로 밀면 마지막 카드로 돌아감). 진행 막대는 100%, 위치 표시는 "Done".

```
  ┌────────────────────────┐
  │                        │
  │          🎉            │   이모지 대신 Material `celebration` 아이콘 72dp, accent
  │   You've seen all      │   headline, 가운데
  │       12 signs!        │
  │                        │
  │   Ready to test        │   body textSecondary
  │   yourself?            │
  │                        │
  │ ┌────────────────────┐ │   CMP-06 "Take quiz"
  │ └────────────────────┘ │
  │ ┌────────────────────┐ │   CMP-08 "Start over" → 1번째 카드
  │ └────────────────────┘ │
  │       Back to decks    │   CMP-09 → 진입한 탭
  └────────────────────────┘
```

### 4.10 SCR-20 Quiz 탭 (퀴즈 범위 선택)

```
┌──────────────────────────────┐
│ Quiz                     ⚙   │ CMP-01
├──────────────────────────────┤
│ ┌──────────────────────────┐ │ [A] 안내 카드: surfaceVariant, 모서리 16dp, 여백 16dp
│ │ 10 questions per round   │ │     title
│ │ 🖼 Sign → meaning         │ │     아이콘 20dp + label, 3줄
│ │ 🔤 Meaning → word         │ │
│ │ 🔊 Listen → word          │ │     (TTS 없으면 이 줄 회색 + "needs Korean voice")
│ └──────────────────────────┘ │
│ Choose a deck                │ 섹션 제목
│ ┌──────────────────────────┐ │ [B] 퀴즈 범위 항목: 높이 72dp, surface, 모서리 16dp
│ │ All Signs        [Start] │ │     제목 title + 부제 caption
│ │ Best 80% · Oct 7         │ │     오른쪽 CMP-07 토널 버튼 "Start" (폭 88dp)
│ └──────────────────────────┘ │
│ ┌──────────────────────────┐ │
│ │ Food & Drink     [Start] │ │
│ │ Not taken yet            │ │
│ └──────────────────────────┘ │
│  …                           │
│ ┌──────────────────────────┐ │
│ │ ★ Saved          [Start] │ │     저장 0개면 버튼 비활성 + 부제 "Save some signs first."
│ │ 3 signs                  │ │
│ └──────────────────────────┘ │
├──────────────────────────────┤
│  📖 Learn   ❓ Quiz   ★ Saved │
└──────────────────────────────┘
```
- 순서: All Signs → 카테고리(order 순) → Saved.
- 부제 규칙: 응시 기록 있으면 "Best {n}% · {MMM d}", 없으면 "Not taken yet". Saved는 "{n} signs" 뒤에 기록을 이어 붙인다.
- 항목 전체를 탭해도 Start와 같다.

### 4.11 SCR-21 퀴즈 문제

#### 4.11.1 레이아웃 (유형 A: 간판 → 뜻, 답하기 전)
```
┌──────────────────────────────┐ 0
│ ✕  Food & Drink        3/10  │ 24~88   CMP-01: ✕(닫기), 덱 이름, 오른쪽 "3/10" label
│ ━━━━━━━░░░░░░░░░░░░░░░░░░░░░ │ 88      CMP-10, 좌우 0dp(전체 폭)
│                              │
│  ┌────────────────────────┐  │ 108     [A] 문제 영역: 높이 220dp, 좌우 24dp
│  │   ┌──────────────┐     │  │         유형 A: 학습 카드 모양 + CMP-03
│  │   │   포  장      │     │  │
│  │   └──────────────┘     │  │
│  └────────────────────────┘  │ 328
│  What does this sign mean?   │ 344     [B] 질문 body textSecondary, 가운데
│                              │
│  ┌────────────────────────┐  │ 384     [C] 보기 4개: 높이 56dp(최소), 간격 12dp, 좌우 24dp
│  │ Takeout                │  │
│  └────────────────────────┘  │
│  ┌────────────────────────┐  │
│  │ Restaurant             │  │
│  └────────────────────────┘  │
│  ┌────────────────────────┐  │
│  │ Delivery               │  │
│  └────────────────────────┘  │
│  ┌────────────────────────┐  │
│  │ Café                   │  │
│  └────────────────────────┘  │ 620
│                              │
│ (피드백 패널 자리 — 답한 뒤)   │ 640~800
└──────────────────────────────┘
```

#### 4.11.2 유형별 문제 영역 [A] · 질문 [B] · 보기 [C]
| 유형 | [A] 문제 영역 | [B] 질문 | [C] 보기 |
|---|---|---|---|
| A 간판 → 뜻 | CMP-03 간판 (학습 카드 모양) | What does this sign mean? | 영어 뜻 4개, `body` 18sp |
| B 뜻 → 단어 | `surface` 카드에 영어 뜻 `meaning` 28sp 가운데 | Which word means this? | 한국어 단어 4개, `koChoice` 22sp |
| C 듣고 고르기 | 가운데 96dp 원형 버튼(`primary` 배경, `volume_up` 40dp `onPrimary`) + 아래 "Tap to listen again" caption. 문제 표시 300ms 후 자동 1회 재생 | Which word did you hear? | 한국어 단어 4개, `koChoice` 22sp |

#### 4.11.3 보기 버튼 상태
| 상태 | 배경 | 테두리 | 글자 | 오른쪽 아이콘 |
|---|---|---|---|---|
| 기본 | `surface` | 1dp `outline` | `textPrimary` | – |
| 누름 | `primaryContainer` | 1dp `primary` | `textPrimary` | – |
| 정답(고름) | `successContainer` | 2dp `success` | `textPrimary` | `check_circle` `success` |
| 오답(고름) | `errorContainer` | 2dp `error` | `textPrimary` | `cancel` `error` |
| 정답(안 고름, 오답 시 표시) | `successContainer` | 2dp `success` | `textPrimary` | `check_circle` `success` |
| 나머지(답한 뒤) | `surface` | 1dp `outline` | `textDisabled` | – |

- 답한 뒤에는 모든 보기가 비활성(FR-77 수용 기준).
- 색만으로 구분하지 않도록 아이콘을 함께 표시한다(색각 이상 사용자).
- 진동: 정답 짧게 1회, 오답 짧게 2회(시스템 진동 설정 따름).

#### 4.11.4 피드백 패널 (답한 뒤)
```
├──────────────────────────────┤ 640   surface, 위쪽 모서리 20dp, 그림자 3dp, 여백 16dp
│ ✔ Correct!                   │       title, success (오답: "✘ Not quite", error)
│ 포장 · pojang · Takeout  (🔊)│       body: 한국어 Bold + 발음/로마자 + 뜻, CMP-12
│ ┌──────────────────────────┐ │
│ │         Next  →          │ │       CMP-06 56dp. 마지막 문제: "See results"
│ └──────────────────────────┘ │
└──────────────────────────────┘ 800
```
- 패널이 보기를 가리면 보기 영역이 위로 스크롤된다.
- 퀴즈 화면에서는 좌우 스와이프로 문제를 넘기지 않는다(FR-78).

### 4.12 SCR-22 퀴즈 결과

```
┌──────────────────────────────┐
│                       Done   │ 상단: 오른쪽 텍스트 버튼 "Done"
│          ╭──────╮            │ [A] 점수 링: 지름 160dp, 두께 12dp, accent / 트랙 surfaceVariant
│          │ 8/10 │            │     가운데 "8/10" score 40sp + "80%" label textSecondary
│          ╰──────╯            │     0→점수 800ms 애니메이션
│         Great job!           │ [B] 메시지 titleLarge
│        ★ New best!           │ [C] 최고 기록 갱신 시 배지: accent 배경 칩, onAccent 글자
│                              │
│ Missed (2)          Save all │ [D] 섹션 제목 + 텍스트 버튼 "Save all"
│ ┌──────────────────────────┐ │ [E] 오답 항목: 높이 72dp, surface, 모서리 16dp
│ │ ┌────┐ 약국            ☆ │ │     CMP-04 + 한국어 title + 뜻 label + CMP-11
│ │ │약국│ Pharmacy           │ │
│ │ └────┘                   │ │
│ └──────────────────────────┘ │
│ ┌──────────────────────────┐ │
│ │ ┌────┐ 출구            ★ │ │
│ │ │출구│ Exit               │ │
│ │ └────┘                   │ │
│ └──────────────────────────┘ │
│ ┌──────────────────────────┐ │ [F] CMP-06 "Retry mistakes" (오답 0개면 숨김)
│ └──────────────────────────┘ │
│ ┌──────────────────────────┐ │ [G] CMP-08 "New quiz" (같은 덱으로 새 10문제)
│ └──────────────────────────┘ │
└──────────────────────────────┘
```

| 점수 구간 | [B] 메시지 |
|---|---|
| 100% | Perfect! (오답 목록 대신 `celebration` 아이콘과 "You got every sign right.") |
| 80~99% | Great job! |
| 50~79% | Nice work — keep going! |
| 0~49% | Keep practicing. You've got this! |

- "Save all" → 오답 카드 모두 저장, 스낵바 "{n} signs saved". 이미 모두 저장돼 있으면 비활성.
- 오답 항목 탭 → 해당 카드의 뒷면을 바텀시트로 미리보기(높이 최대 60%).

### 4.13 SCR-30 Saved 탭

#### 4.13.1 저장 카드가 있을 때
```
┌──────────────────────────────┐
│ Saved                    ⚙   │ CMP-01
│ 6 signs                      │ label textSecondary, 제목 아래 (앱 바 안)
├──────────────────────────────┤
│ ┌────────────┐┌────────────┐ │ [A] 동작 줄: CMP-07 "Study" + CMP-07 "Quiz", 각 폭 50% − 6dp
│ │ ▶ Study    ││ ❓ Quiz     │ │
│ └────────────┘└────────────┘ │
│ ┌────────────┐┌────────────┐ │ [B] 2열 격자, 간격 12dp, 타일 높이 168dp
│ │┌──────────┐││┌──────────┐│ │     타일: surface, 모서리 16dp
│ ││ 약 국     ││││ 출 구     ││ │     위: CMP-04 (타일 폭 − 16dp, 높이 96dp)
│ │└──────────┘││└──────────┘│ │
│ │약국      ★ ││출구      ★ │ │     한국어 title + ★(CMP-11) 오른쪽
│ │Pharmacy    ││Exit        │ │     뜻 label textSecondary, 한 줄 말줄임
│ └────────────┘└────────────┘ │
│  …                           │
├──────────────────────────────┤
│  📖 Learn   ❓ Quiz   ★ Saved │
└──────────────────────────────┘
```
- 정렬: 최근 저장 순.
- 타일 탭 → SCR-11(Saved 덱, 해당 카드부터).
- ★ 탭 → 저장 해제, 타일 페이드아웃 200ms, 스낵바 "Removed from Saved" [Undo].

#### 4.13.2 빈 상태
CMP-15: 아이콘 `star`(외곽선) · 제목 "No saved signs yet" · 설명 "Tap ☆ on any card to save it here." · CMP-07 "Browse decks" → Learn 탭. 동작 줄 [A]는 숨긴다.

### 4.14 SCR-40 설정

목록 항목 높이 56dp(2줄 항목 72dp), 좌우 16dp, 구분선 없이 섹션 제목으로 묶는다.

| 섹션 | 항목 | 오른쪽 표시 | 동작 |
|---|---|---|---|
| Learning | Show romanization | 스위치 (기본 ON) | 즉시 반영 (FR-60) |
| Learning | Korean voice / 부제: "Ready" 또는 "Not installed" | › | 탭 → 시스템 TTS 설정 화면 |
| Help | Replay intro | › | SCR-01 |
| Data | Reset progress (글자 `error`) / 부제: "Saved signs, positions and quiz scores" | – | DLG-02 |
| About | Version | "1.0.0" | – |
| About | Open-source licenses | › | 라이선스 화면(Google OSS Licenses) |

### 4.15 대화상자 · 스낵바 · 오류 화면 문구

| ID | 제목 | 내용 | 버튼 (왼쪽 → 오른쪽) |
|---|---|---|---|
| DLG-01 | Quit quiz? | Your answers in this round won't be saved. | Keep going · **Quit** |
| DLG-02 | Reset all progress? | Saved signs, deck positions and quiz scores will be deleted. This can't be undone. | Cancel · **Reset** (`error`) |
| DLG-03 | Korean voice not installed | To hear pronunciations, add Korean in your device's text-to-speech settings. | Not now · **Open settings** |

| 상황 | 스낵바 문구 | 동작 |
|---|---|---|
| 카드 저장 | Saved to your list | Undo |
| 저장 해제 | Removed from Saved | Undo |
| 결과에서 Save all | {n} signs saved | – |
| 섞기 켬 / 끔 | Shuffled / Original order | – |
| 초기화 완료 | Progress reset | – |

**SCR-90 데이터 오류**: CMP-15, 아이콘 `error` · "Couldn't load signs" · "Please reinstall the app if this keeps happening." · CMP-07 "Try again"(다시 로드). 카드 일부만 잘못된 경우에는 이 화면을 띄우지 않고 해당 카드만 건너뛴다(§6.3).

### 4.16 접근성 라벨 (TalkBack)

| 요소 | contentDescription / 읽기 |
|---|---|
| 카드 앞면 | "Sign: {korean}. Double-tap to reveal meaning." |
| 카드 뒷면 | "{korean}, pronounced {pronunciation or korean}, {romanization}. Meaning: {meaning}. {note}" |
| ☆ / ★ | "Save sign" / "Remove from saved" |
| 🔊 | "Play pronunciation" (재생 중: "Playing") |
| ◀ / ▶ | "Previous sign" / "Next sign" |
| 위치 | "Sign {n} of {total}" |
| 🔀 | "Shuffle, off" / "Shuffle, on" |
| 퀴즈 보기 | "Option {1–4}: {text}". 답한 뒤 "{text}, correct" / "{text}, your answer, incorrect" |
| 퀴즈 진행 | "Question {n} of {total}" |
| 점수 링 | "Score {correct} out of {total}, {percent} percent" |
| 미니 간판 썸네일 | "Sign: {korean}" |

- 카드 뷰어에서 TalkBack 사용 시 스와이프 대신 ◀ ▶ 버튼과 "다음/이전 페이지" 접근성 동작(scroll forward/backward)을 제공한다.

### 4.17 앱 아이콘 · 스플래시

| 항목 | 규격 |
|---|---|
| 앱 아이콘 | 적응형 아이콘. 배경 `#1F2A44`(네이비). 전경: 오렌지 `#F57C00` 가로 간판(2.2:1, 모서리 6dp) 안에 흰색 Bold **"간"** |
| 앱 이름(런처) | Ganpan Change |
| 스플래시 (SCR-00) | Android SplashScreen API. 배경 `#1F2A44`, 가운데 앱 아이콘. 카드 데이터 로드가 끝날 때까지 유지(최대 1초 목표) |

---

## 5. 콘텐츠

### 5.1 콘텐츠 범위
- 1차 버전: **카드 50장**, 5개 카테고리에 고르게 분배(카테고리당 8~12장). 이후 데이터 파일 수정만으로 계속 추가한다(§3.9, §6.5).
- 선정 기준: ① 여행자가 실제로 자주 마주친다 ② 몰라서 곤란한 상황이 생길 수 있다(화장실, 출구, 약국, 당김/밂) ③ 한국 고유 업종이라 번역만으로 이해가 어렵다(분식, 노래방, PC방, 찜질방).

### 5.2 샘플 카드 (일부)

| 한국어 | 표준 발음 | 로마자 | 영어 뜻 | 카테고리 | 간판 스타일 |
|---|---|---|---|---|---|
| 화장실 | – | hwajangsil | Restroom | Facilities | 안내 표지판 |
| 출구 | – | chulgu | Exit | Facilities | 안내 표지판 |
| 입구 | [입꾸] | ipgu | Entrance | Facilities | 안내 표지판 |
| 당기세요 | – | danggiseyo | Pull | Facilities | 유리문 스티커 |
| 미세요 | – | miseyo | Push | Facilities | 유리문 스티커 |
| 약국 | [약꾹] | yakguk | Pharmacy | Health & Safety | 세로 돌출 간판 |
| 병원 | – | byeongwon | Hospital / Clinic | Health & Safety | 가로 상점 간판 |
| 금연 | [그면] | geumyeon | No smoking | Health & Safety | 유리문 스티커 |
| 식당 | [식땅] | sikdang | Restaurant | Food & Drink | 가로 상점 간판 |
| 분식 | – | bunsik | Korean snack food | Food & Drink | 가로 상점 간판 |
| 포장 | – | pojang | Takeout | Food & Drink | 유리문 스티커 |
| 영업중 | [영업쭝] | yeongeopjung | Open (now) | Shopping & Services | 유리문 스티커 |
| 준비중 | – | junbijung | Closed (preparing) | Shopping & Services | 유리문 스티커 |
| 편의점 | [펴니점] | pyeonuijeom | Convenience store | Shopping & Services | 가로 상점 간판 |
| 환전 | – | hwanjeon | Currency exchange | Shopping & Services | 가로 상점 간판 |
| 노래방 | – | noraebang | Karaoke room | Shopping & Services | 가로 상점 간판 |
| 지하철 | – | jihacheol | Subway | Getting Around | 안내 표지판 |
| 버스 정류장 | [버스 정뉴장] | beoseu jeongnyujang | Bus stop | Getting Around | 안내 표지판 |
| 주차장 | – | juchajang | Parking lot | Getting Around | 안내 표지판 |
| 카페 | – | kape | Café (← café) | Food & Drink | 가로 상점 간판 |

> 표준 발음은 국립국어원 『표준국어대사전』, 로마자는 「국어의 로마자 표기법」을 따른다. 콘텐츠 확정 전 전 항목을 사전과 대조해 검수한다.

---

## 6. 데이터 명세

### 6.1 저장 위치
- 카드 콘텐츠: 앱에 내장된 JSON 파일 `app/src/main/assets/signs.json` (읽기 전용)
- 사용자 데이터: 기기 로컬 **Jetpack DataStore (Preferences)**

| 키 | 형식 | 설명 |
|---|---|---|
| `savedIds` | `id` → 저장 시각 | 저장 카드, Saved 탭 최근순 정렬용 |
| `lastPosition.{deckId}` | 카드 `id` | 덱별 마지막으로 본 카드 |
| `lastDeck` | `deckId` | Continue 배너용 |
| `shuffle.{deckId}` | Boolean | 덱별 섞기 상태 |
| `quizBest.{deckId}` | 퍼센트(0~100) + 날짜 | 덱별 최고 퀴즈 점수 |
| `showRomanization` | Boolean (기본 true) | 설정 |
| `onboardingDone` | Boolean | 온보딩 완료 |
| `hintFlipped`, `hintSwiped` | Boolean | 카드 뷰어 힌트 숨김 조건 |
- 퀴즈 문제는 저장하지 않고, 퀴즈를 시작할 때마다 현재 카드 데이터에서 **생성**한다. 그래서 카드를 추가하면 퀴즈에도 바로 반영된다.

### 6.2 카드 데이터 구조 (`signs.json`)
```json
{
  "version": 1,
  "categories": [
    { "id": "food",      "title": { "en": "Food & Drink" },        "order": 1 },
    { "id": "shopping",  "title": { "en": "Shopping & Services" }, "order": 2 },
    { "id": "transport", "title": { "en": "Getting Around" },      "order": 3 },
    { "id": "health",    "title": { "en": "Health & Safety" },     "order": 4 },
    { "id": "facility",  "title": { "en": "Facilities" },          "order": 5 }
  ],
  "signs": [
    {
      "id": "sikdang",
      "korean": "식당",
      "pronunciation": "식땅",
      "romanization": "sikdang",
      "meaning": { "en": "Restaurant" },
      "note": { "en": "General word for a place to eat. Often part of a longer name, e.g. 김밥식당." },
      "loanwordOf": null,
      "category": "food",
      "style": {
        "type": "storefront",
        "background": "#B71C1C",
        "foreground": "#FFFFFF",
        "border": "#FFD54F",
        "orientation": "horizontal",
        "subText": "☎ 02-123-4567"
      },
      "image": null
    }
  ]
}
```

| 필드 | 필수 | 설명 |
|---|---|---|
| `id` | ✔ | 고유 ID(로마자 소문자, 중복 불가). 저장/진행 기록의 키 |
| `korean` | ✔ | 간판에 표시되는 한국어 |
| `pronunciation` | | 표준 발음. 표기와 같으면 `null` |
| `romanization` | ✔ | 로마자 표기 |
| `meaning` | ✔ | 언어 코드별 뜻. 1차는 `en`만 |
| `note` | ✔ | 언어 코드별 한 줄 설명 |
| `loanwordOf` | | 외래어 원어 |
| `category` | ✔ | `categories`에 정의된 `id` 중 하나 |
| `style.type` | ✔ | `storefront` · `vertical` · `public` · `sticker` |
| `style.*` 색상 | ✔ | `#RRGGBB` (`background`, `foreground` 필수, `border` 선택) |
| `style.orientation` | | `horizontal`(기본) · `vertical` |
| `style.icon` | | `public` 스타일의 픽토그램(Material Symbols 이름, 예: `wc`, `logout`, `subway`) |
| `style.shape` | | `sticker` 스타일의 모양: `circle` · `rect`(기본) |
| `style.subText` | | 간판 보조 문구(전화번호, "24시" 등) |
| `image` | | 실제 사진 파일명. 값이 있으면 그림 대신 사진 표시(2차 버전) |

### 6.3 데이터 검증
- 앱 시작 시 JSON을 파싱하고, 필수 필드가 없거나 `id`가 중복되거나 정의되지 않은 `category`를 쓴 카드는 **건너뛰고 로그를 남긴다**(앱이 죽지 않음).
- 단위 테스트로 `signs.json` 전체가 규칙을 지키는지 검사한다(§9). 카드를 추가한 뒤 이 테스트만 돌리면 데이터 오류를 바로 찾을 수 있다.

### 6.4 실제 사진으로 확장
`image` 필드에 `assets/signs/<id>.webp`가 지정되면 코드로 그린 간판 대신 사진을 보여준다. 사진은 **직접 촬영한 것만** 사용한다(저작권).

### 6.5 카드 추가 방법
1. `signs.json`의 `signs` 배열 끝에 새 항목을 추가한다(§6.2 필드 규칙).
2. `id`는 **한 번 정하면 바꾸지 않는다.** 저장 카드·진행 위치가 `id`로 연결되어 있기 때문이다.
3. 단위 테스트(`SignsJsonTest`)를 실행해 오류가 없는지 확인한다.
4. 앱을 빌드하면 덱 목록의 카드 수, 카드 뷰어, 퀴즈 출제·오답 보기에 자동 반영된다. Kotlin 코드는 수정하지 않는다.

**기존 사용자 데이터 처리**
- 카드가 **삭제**되어 저장 목록에 없는 `id`가 남아 있으면 조용히 무시한다(에러 없음).
- 덱의 마지막 위치는 **카드 번호가 아니라 카드 `id`**로 저장한다. 카드가 추가돼 순서가 바뀌어도 같은 카드에서 이어 보며, 그 카드가 삭제됐으면 덱의 처음부터 보여준다.
- 퀴즈 최고 점수는 퍼센트로 저장하므로 덱 카드 수가 바뀌어도 의미가 유지된다.

---

## 7. 비기능 요구사항 (Non-Functional Requirements)

### 7.1 성능
| ID | 요구사항 |
|---|---|
| NFR-1 | 스와이프·뒤집기 애니메이션은 중급 기기에서 끊김 없이(60fps, 프레임 드롭 5% 이하) 동작한다. |
| NFR-2 | 앱 콜드 스타트부터 Learn 탭 표시까지 2초 이내(중급 기기 기준). |
| NFR-3 | 설치 용량 15MB 이하(사진 미포함 기준). |

### 7.2 오프라인 · 개인정보
| ID | 요구사항 |
|---|---|
| NFR-10 | 모든 기능은 네트워크 없이 동작한다. **INTERNET 권한을 요청하지 않는다.** |
| NFR-11 | 개인정보를 수집하지 않는다. 계정, 광고, 분석 SDK 없음. |
| NFR-12 | 사용자 데이터는 기기에만 저장되며, 앱 삭제 시 함께 삭제된다. |

### 7.3 접근성
| ID | 요구사항 |
|---|---|
| NFR-20 | TalkBack 사용 시 카드 앞면은 "Sign: 식당. Double-tap to reveal meaning.", 뒷면은 "식당, Restaurant"처럼 읽힌다. |
| NFR-21 | 모든 터치 대상은 최소 48×48dp. |
| NFR-22 | 뒷면 텍스트는 배경 대비 4.5:1 이상. |
| NFR-23 | 시스템 글꼴 크기 200%에서도 뒷면 내용이 잘리지 않는다(스크롤 허용). |
| NFR-24 | 스와이프 외에 ◀ ▶ 버튼으로 모든 탐색이 가능하다(FR-7). |

### 7.4 다국어 · 표시
| ID | 요구사항 |
|---|---|
| NFR-30 | UI 문자열은 모두 `strings.xml` 리소스로 관리한다(하드코딩 금지). 1차 UI 언어는 영어. |
| NFR-31 | 카드 뜻·설명은 `meaning`/`note`의 언어 코드 맵으로 저장해, 일본어·중국어 추가 시 데이터만 늘리면 되게 한다. |
| NFR-32 | 다크 모드를 지원한다. 단, **간판 그림 자체의 색은 바꾸지 않는다**(실제 간판 색 유지). |
| NFR-33 | 1차 버전은 세로 화면 고정. |

### 7.5 호환성
| ID | 요구사항 |
|---|---|
| NFR-40 | minSdk 26 (Android 8.0) 이상, targetSdk는 개발 시점 최신. |
| NFR-41 | 폰 화면 360dp~480dp 폭에서 레이아웃이 깨지지 않는다. 태블릿은 카드 최대 폭 480dp로 가운데 정렬. |

---

## 8. 시스템 설계

### 8.1 기술 스택
| 영역 | 선택 |
|---|---|
| 언어 | Kotlin |
| UI | Jetpack Compose, Material 3 |
| 카드 넘기기 | Compose Foundation `HorizontalPager` |
| 화면 이동 | Navigation Compose |
| 상태 관리 | ViewModel + `StateFlow` (단방향 데이터 흐름) |
| JSON | kotlinx.serialization |
| 로컬 저장 | Jetpack DataStore (Preferences) |
| 음성 | Android `TextToSpeech` |
| 테스트 | JUnit, Compose UI Test |

### 8.2 구조
```
app/src/main/java/.../ganpan/
├── MainActivity.kt
├── data/
│   ├── Sign.kt               # 데이터 모델
│   ├── SignRepository.kt     # assets/signs.json 로드·검증
│   └── UserPrefsRepository.kt# DataStore: 저장 카드, 진행 위치, 퀴즈 기록, 설정
├── quiz/
│   ├── QuizGenerator.kt      # 카드 목록 → 문제 생성 (유형 선택, 오답 보기 선정)
│   └── QuizModels.kt         # Question, Choice, QuizResult
├── tts/
│   └── KoreanSpeaker.kt      # TextToSpeech 래퍼 (초기화·가용성 확인)
├── ui/
│   ├── home/                 # 덱 목록
│   ├── deck/                 # 카드 뷰어 (Pager, 위치 표시, 버튼)
│   ├── card/                 # 카드 앞/뒷면, 뒤집기
│   ├── sign/                 # 간판 그리기 (스타일별 Composable)
│   ├── quiz/                 # Quiz 탭, 퀴즈 진행 화면, 결과 화면
│   ├── saved/                # Saved 탭
│   ├── onboarding/
│   ├── components/           # 공통 구성요소 CMP-01~15 (§4.4)
│   └── settings/
└── ui/theme/
```

### 8.2.1 퀴즈 생성 규칙 (`QuizGenerator`)
- 입력: 덱의 카드 목록, 전체 카드 목록, 문제 수(기본 10), TTS 사용 가능 여부, `Random`
- `Random`을 **외부에서 주입**받아, 테스트에서는 고정 시드로 항상 같은 문제가 나오게 한다.
- UI(Compose)와 Android API에 의존하지 않는 순수 Kotlin 클래스로 만들어 단위 테스트가 쉽도록 한다.

### 8.3 스와이프 방향 구현 기준
`HorizontalPager`의 기본 동작(LTR 레이아웃)에서 **왼쪽으로 밀면 page + 1, 오른쪽으로 밀면 page − 1**이며 이것이 FR-2/FR-3과 일치한다. 기기 언어가 아랍어 등 RTL이어도 방향이 뒤집히지 않도록 뷰어 영역은 `LayoutDirection.Ltr`로 고정한다.

### 8.4 개발 환경 제약
- 프로젝트 경로(`바탕화면\간판`)에 한글이 포함되어 있어, Windows에서 Android Gradle Plugin 빌드가 실패할 수 있다. `gradle.properties`에 `android.overridePathCheck=true`를 추가한다.
- 프로젝트 폴더가 OneDrive 동기화 대상이므로 `build/`, `.gradle/` 등 빌드 산출물은 `.gitignore`에 포함하고, 빌드 속도 문제 발생 시 OneDrive 밖으로 이동을 검토한다.

---

## 9. 테스트 계획

| 구분 | 내용 |
|---|---|
| 단위 테스트 | `signs.json` 검증(필수 필드, `id` 중복, 색상 형식, 정의된 카테고리) · 덱 필터링 · 섞기 · 진행 위치 저장/복원(카드 추가·삭제 후 포함) |
| 퀴즈 단위 테스트 | 문제 수 = min(10, 덱 카드 수) · 한 회 내 카드 중복 없음 · 보기 4개 모두 다름 · 정답 정확히 1개 · 같은 카테고리 오답 우선 · 덱 1장일 때 전체 카드로 보기 채움 · TTS 없으면 유형 C 미출제 · 고정 시드에서 결과 재현 |
| UI 테스트 | 왼쪽 스와이프 → 다음 카드(위치 `n+1`) · 오른쪽 스와이프 → 이전 카드 · 첫/마지막 카드 경계 · 탭 → 뒤집기 · 넘긴 후 앞면 복귀 · ☆ 저장 후 Saved 탭에 표시 · 하단 탭 전환 · 뒤로가기 규칙(§4.3.3) · 퀴즈 정답/오답 표시 · 답하기 전 [Next] 비활성 · 결과 점수 · Retry mistakes |
| 확장성 테스트 | 테스트용 `signs.json`에 카드 1장·카테고리 1개를 추가했을 때 코드 수정 없이 덱 목록·카드 수·퀴즈에 나타나는지 확인 |
| 수동 테스트 | 에뮬레이터(API 37) + 실기기(USB 연결) · TalkBack · 글꼴 200% · 다크 모드 · 비행기 모드 · 한국어 TTS 미설치 기기 |
| 콘텐츠 검수 | 전 카드의 표준 발음·로마자를 사전과 대조, 영어 뜻 자연스러움 확인 |

---

## 10. 일정 (마일스톤)

| 단계 | 내용 | 완료 기준 |
|---|---|---|
| M1 | 프로젝트 생성, 데이터 모델, `signs.json` 샘플 10장 | JSON 로드 단위 테스트 통과 |
| M2 | 카드 뷰어: 좌우 스와이프, ◀ ▶ 버튼, 위치 표시 | FR-1~FR-8 UI 테스트 통과 |
| M3 | 간판 그리기 4종 + 카드 뒤집기 + 뒷면 | FR-10~FR-23 |
| M4 | TTS, 하단 탭(Learn·Saved), 저장·진행 위치, 온보딩 | FR-30~FR-53, FR-100~FR-102 |
| M5 | 퀴즈: 문제 생성, 퀴즈 화면, 결과 화면, 최고 점수 | FR-70~FR-83, 퀴즈 단위 테스트 통과 |
| M6 | 콘텐츠 50장 완성, 확장성 확인, 접근성·다크 모드, 실기기 테스트 | 전 P0/P1 요구사항 충족 |

---

## 11. 결정 사항 및 가정

### 11.1 확정된 결정
| 항목 | 결정 | 근거 |
|---|---|---|
| 스와이프 방향 | ← 왼쪽으로 밀면 다음, → 오른쪽으로 밀면 이전 | 사진·단어장 앱의 표준 동작 |
| 간판 이미지 | 앱이 코드로 그린 간판 | 저작권 문제 없음, 사진 수집 없이 바로 개발 가능 |
| 개발 방식 | Kotlin + Jetpack Compose | Google 권장 방식, Android Studio 기본 템플릿 |
| UI 언어 | 영어 | 대상 사용자의 공통 언어. 다국어는 구조만 준비 |
| 학습 방식 | 앞면(간판) → 탭 → 뒷면(뜻) | 스스로 떠올린 뒤 확인하는 것이 기억에 효과적 |
| 로마자 | 기본 표시, 설정에서 끌 수 있음 | 한글을 "대략" 읽는 사용자의 확인용 |
| 순환 | 마지막 카드에서 처음으로 넘어가지 않음 | 덱을 다 봤다는 완료감 제공 |
| 앱 이름 | **Ganpan Change** (간판체인지) | 사용자 결정 |
| 카드 수 | 1차 50장, 데이터 파일로 계속 추가 | 사용자 결정 |
| 퀴즈 | 1차 버전에 포함, 4지선다 3유형(간판→뜻, 뜻→간판, 듣고 고르기), 회당 10문제 | 사용자 결정(포함 여부) / 형식은 학습 효과·구현 난이도 고려 |
| 퀴즈 중 스와이프 | 사용하지 않음, [Next] 버튼으로만 이동 | 실수로 문제를 건너뛰는 것 방지 |
| 화면 구조 | 하단 탭 3개 (Learn · Quiz · Saved), 설정은 상단 ⚙ | 사용자 결정 |
| 디자인 톤 | 차분한 네이비 `#1F2A44` + 오렌지 `#F57C00`, UI는 절제 | 사용자 결정. 색이 다양한 간판 그림이 돋보이도록 |
| 기준 화면 | 360 × 800dp 세로 | 가장 흔한 Android 폰 크기 계열 |
| 간판 위 영어 | 표시하지 않음 | 앞면에서 뜻을 스스로 떠올리게 하기 위함 |
| 카드 뷰어·퀴즈 | 하단 탭 숨긴 전체 화면 | 학습에 집중, 카드 크기 확보 |
| 온보딩 | 3페이지, 카드와 같은 스와이프로 넘김 | 핵심 제스처를 시작부터 익힘 |

### 11.2 가정
- 대부분의 Android 기기에 Google TTS 한국어 음성이 설치되어 있거나 설치 가능하다.
- 대상 사용자는 한글 자모를 이미 알고 있으므로, 자모 학습 기능은 제공하지 않는다.

### 11.3 열린 질문
- 퀴즈에 시간 제한을 둘지? (현재: 없음)
- 간격 반복(자주 틀린 카드를 더 자주 출제) 기능을 2차 버전에 넣을지?

---

## 12. 용어

| 용어 | 뜻 |
|---|---|
| 카드 | 간판 하나에 해당하는 학습 단위. 앞면(간판)과 뒷면(뜻) |
| 덱 | 카드 묶음(카테고리별 또는 Saved) |
| 페이저 | 좌우로 넘기는 화면 컴포넌트 |
| TTS | Text-to-Speech, 글자를 음성으로 읽어주는 기능 |
| 표준 발음 | 표기와 실제 소리가 다를 때의 발음(예: 식당 → [식땅]) |
| 퀴즈 회차 | 한 번 시작해서 결과 화면까지의 문제 묶음(기본 10문제) |
| 오답 보기 | 4지선다에서 정답이 아닌 보기 3개 |
