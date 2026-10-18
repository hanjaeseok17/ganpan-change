# AI 간판 사진 만들기

AI 이미지 모델은 한글을 틀리게 쓰기 때문에 두 단계로 만듭니다.

1. **장면 생성** (`gen.js`): FLUX.1-schnell(Hugging Face, 무료)로 실제 장소처럼 보이는 사진을 만들되, 간판 글자는 비워 둡니다. 프롬프트는 `prompts.json`.
2. **한글 합성** (`compose.html`): `layout.json`에 적은 간판 네 모서리 위치에 정확한 한글을 원근·질감에 맞춰 씁니다. 결과는 `design/photos/ai/<카드 ID>.png`로 저장되고 앱·프로토타입에 자동 반영됩니다.

## 실행

```bash
node tools/ai-photos/server.js
```

```bash
node tools/ai-photos/gen.js
```

합성: 서버를 켠 상태에서 브라우저로 `http://localhost:5173/tools/ai-photos/compose.html?save=1` (일부만: `?id=sikdang,gukbap&save=1`)

## 무료 사용 한도

- 로그인 없이는 하루에 몇 장밖에 만들 수 없습니다(`GPU quota exceeded`).
- 무료 Hugging Face 계정의 **읽기(read) 토큰**을 환경 변수로 지정하면 한도가 늘어납니다. 토큰은 파일에 저장하지 마세요.

```powershell
$env:HF_TOKEN = "hf_여기에_토큰"
```

## 구도 원칙

- 간판은 **실제 위치에 붙어 있게**: 가게 간판은 건물 입구 위, 명소는 기둥에 달린 갈색 관광 안내 표지판(뒤에 명소가 보이게) 또는 입구에 붙은 이름판.
- 화면 한가운데에 큰 빈 판만 세워 둔 구도는 쓰지 않습니다.
