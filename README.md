# 간판체인지 (Ganpan Change)

외국인을 위한 **한국 간판 읽기** 안드로이드 앱입니다.
거리의 한국어 간판을 카드처럼 넘기며 뜻과 발음을 익히고, 퀴즈로 확인하고, 간판을 직접 찍어 바로 읽을 수 있습니다.

- 작성자: 한재석
- 플랫폼: Android 네이티브 앱 (Kotlin + Jetpack Compose)
- 지원 언어: 한국어 · English · Español · 日本語 · 简体中文 (직역이 아닌 현지화)

<p>
  <img src="docs/screenshots/01-home.jpg" width="200" alt="홈 화면">
  <img src="docs/screenshots/02-card-front.jpg" width="200" alt="카드 앞면">
  <img src="docs/screenshots/03-card-back.jpg" width="200" alt="카드 뒷면">
</p>
<p>
  <img src="docs/screenshots/04-quiz.jpg" width="200" alt="퀴즈">
  <img src="docs/screenshots/05-saved.jpg" width="200" alt="저장한 간판">
  <img src="docs/screenshots/06-photo-translate.jpg" width="200" alt="사진 번역 결과">
</p>

## 주요 기능

| 기능 | 내용 |
|---|---|
| 간판 카드 | 실사 간판 사진 180장, 6개 카테고리 (음식, 편의·쇼핑, 핫플레이스, 명소, 교통, 여행 필수). 좌우로 넘기고 탭하면 뒤집혀 뜻·발음·설명이 나옴 |
| 발음 듣기 | 실제 발음 표기(예: 편의점 → [펴니점])와 한국어 음성 |
| 퀴즈 | 간판 보고 뜻 고르기 · 뜻 보고 단어 고르기 · 듣고 고르기, 이어 풀기 |
| 저장·복습 | ♡로 저장한 간판과 틀린 간판을 모아 다시 학습 |
| **사진 번역 (신규 기능)** | 간판을 찍거나 사진을 올리면 기기 안에서 글자를 읽고(Google ML Kit) 앱의 간판 카드·브랜드 36개·간판 단어 사전과 맞춰 뜻을 보여 줌. 사진은 서버로 보내지 않음 |
| 5개 언어 | 앱 문구와 간판 180장의 뜻·설명을 5개 언어로 제공 (예: "1+1" → 스페인어 "2x1", 중국어 "买一送一") |

모든 기능은 인터넷 없이 동작합니다. 사진 번역의 기기 번역 모델만 처음 한 번 내려받습니다.

## 기술 스택

- **Kotlin**, **Jetpack Compose** (Material 3), Navigation Compose
- Google **ML Kit** 한국어 글자 인식 / 기기 번역, **CameraX**
- DataStore (진행·저장 상태), Coil (이미지), kotlinx.serialization
- 구조: 가벼운 헥사고날 구조, 수동 DI, 테스트 먼저 작성(TDD)
  - `domain/`: 순수 Kotlin 모듈. 학습·퀴즈·사진 번역 규칙과 단위 테스트
  - `app/`: 안드로이드 화면(Compose)과 기기 어댑터(카메라, ML Kit, 음성, 저장소)
- minSdk 26 · targetSdk 37 · JDK 17

## 빌드와 실행

Android Studio로 폴더를 열고 실행하거나, 명령줄에서:

```bash
./gradlew :app:installDebug
```

테스트:

```bash
./gradlew check
```

```bash
./gradlew connectedDebugAndroidTest
```

앱을 빌드·실행하는 데 API 키는 필요 없습니다.

## 폴더 구성

| 경로 | 내용 |
|---|---|
| `app/` | 안드로이드 앱 |
| `domain/` | 앱 규칙(순수 Kotlin)과 단위 테스트 |
| `design/prototype3.html` | 앱의 기준이 된 HTML 시제품 (브라우저에서 바로 열림) |
| `design/photos/` | 간판 사진 (AI로 생성한 사진) |
| `docs/PRD_SRS.md` | 제품·소프트웨어 요구사항 명세서 |
| `docs/IMPLEMENTATION_DESIGN.md` | 구현 설계서 |
| `docs/간판체인지 구현계획서.md` | 8단계 구현 계획서 |
| `docs/qa/` | 에뮬레이터·실기기(갤럭시 탭 S7) QA 보고서와 스크린샷 |
| `tools/` | 간판 데이터를 앱으로 옮기는 스크립트, 앱 아이콘 생성, 사진·음성 제작 도구 |

## 개발 과정

1. **PRD/SRS 작성**: 무엇을, 누구를 위해, 어떤 화면으로 만들지 정리
2. **HTML 시제품**: 화면·문구·기능을 HTML 하나로 먼저 완성하고 브라우저에서 확인 (시제품 1 → 2 → 3)
3. **문서 갱신**: 시제품 3을 기준으로 PRD/SRS v1.0 확정
4. **구현 설계서 · 구현 계획서**: 구조, 테스트 케이스, 8단계 계획
5. **단계별 구현**: Phase 1~8, 단계마다 테스트와 리뷰
6. **실기기 검증**: 실제 매장 사진 219장으로 브랜드 36개 인식 확인, 갤럭시 탭에서 5개 언어 QA 후 발견한 문제 수정

## 참고

- `tools/`의 사진·음성 제작 스크립트는 외부 서비스 키를 저장소가 아닌 로컬 `.env` 파일(또는 환경 변수)에서 읽습니다. `.env`는 `.gitignore`로 제외되어 있으며 저장소에 포함되어 있지 않습니다.
