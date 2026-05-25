# 📱 Brief: TeleNews 메인 사용자 페이지 — 모바일 전용 시안

**용도**: 이 문서는 [claude.ai/design](https://claude.ai/design) 의 **새 세션에 그대로 붙여넣기** 위한 brief 입니다.
**대상**: Claude Design (디자인 협업자)
**버전**: v1.0.0
**작성일**: 2026-05-24
**프로젝트**: TeleNews (Korean financial news AI curation)
**GitHub**: [`quentinjeon/openclaw-news`](https://github.com/quentinjeon/openclaw-news)
**선행 PRD**: [`20260524-mobile-optimization-prd.md`](./20260524-mobile-optimization-prd.md) — 기술적 위반 해결 (이미 구현 완료)
**관련 디자인 시스템**: 같은 GitHub 레포의 brand canon — claude.ai/design 의 이전 세션 (`bCd_rpqbK_0T7kbWYZHdlQ` → `jzS2qyE8gzpzakhNenetdQ`) 에서 이미 생성됨. **본 세션에서 그 브랜드 캐논을 100% 따라야 함.**

---

## 1. 한 줄 정의

**기존 데스크톱 페이지의 단순 축소판이 아닌, "진짜 모바일 앱처럼 보이는" 메인 사용자 페이지 시안을 만들어주세요.**

---

## 2. 컨텍스트

### 2.1 무엇을 만든 상태인가
선행 PRD (`20260524-mobile-optimization-prd.md`) 의 M1 ~ M4 가 이미 구현됐습니다:
- ✅ viewport / safe-area 메타
- ✅ BottomNav 폰트·높이 보정
- ✅ `text-[10px]` 51건 → `text-xs` (12px) 일소
- ✅ 차트 SVG `min-w-[480px]` 제거 → 컨테이너 stretch
- ✅ `/analysis` 차트+사이드바 모바일 stack
- ✅ 캔들차트 모바일 높이 (480 → 320)

→ **가로 스크롤·터치 타겟·폰트 floor 같은 "기술 위반" 은 끝났습니다.**

### 2.2 그래도 모바일이 아닌 이유
지금 화면은 **데스크톱 디자인을 모바일 viewport 에 단순히 끼워넣은 상태**입니다. iPhone SE 375×667 에뮬레이션 결과:

| 위치 | 데스크톱-그대로인 모습 | 진짜 모바일이라면 |
|---|---|---|
| **헤더** | 메뉴 / 로고 / 검색·종·로그인이 화면 양 끝으로 spread, 가운데 휑함 | 좌측 클러스터(로고+옵션 제목) + 우측 아이콘 그룹, 사이가 좁음 |
| **페이지 헤더** "📡 투자 정보 피드" | `text-2xl`(24px) + 큰 `mb-6` 여백 | `text-xl`(20px) + `mb-3`, sub-copy 옵션 |
| **AI 자율 에이전트 블로그 배너** | 풀폭 가로 길게, 우측 "보러가기 →" 가 잘리거나 휑 | compact 카드 / 또는 아이콘 + 짧은 카피 + 우측 chevron |
| **카테고리 탭** | 큼지막한 칩, 5개만 보이고 가로 스크롤 | 더 작은 칩 / 또는 horizontal pill scroll + 활성 칩 중앙 정렬 |
| **콘텐츠 타입 필터** (`유형 [전체] [뉴스] [공시] [리서치]`) | 한 줄 spread | segmented control 처럼 빽빽 / 또는 sticky 하단 시트 |
| **카드 사이 간격** | gap-4 (16px) — 데스크톱 비율 | 모바일은 gap-3 (12px) 가 더 자연스러움 |
| **푸터** | 데스크톱 footer 가 모바일에도 그대로 노출 | 모바일에선 BottomNav 만 / footer 는 me 페이지에서만 |

---

## 3. 목표 & 비목표

### 3.1 목표
1. **메인 사용자 페이지 5개**의 모바일 전용 시안:
   - `/` 홈 피드
   - `/articles/[id]` 기사 상세
   - `/analysis` 종목 분석 (모바일 stack 은 이미 구현 — 추가로 hero·필터 영역 다듬기)
   - `/blog`, `/blog/[trace_id]` 블로그
   - `/me` 마이페이지 (관심종목·결정 기록·포트폴리오 진입)
2. 시안은 **claude.ai/design 의 preview/ 카드 + ui_kits/mobile/<page>/index.html** 형식으로.
3. iPhone SE (375×667) 와 iPhone 14 (390×844) 두 viewport 에서 모두 fit.
4. **Brand canon 100% 준수** — 기존 색 토큰·radius·typography·emoji 셋·iconography 규칙 그대로.

### 3.2 비목표
- 데스크톱 시안 변경 (이번 작업은 **모바일 전용 분기** — `md:` 미만에서만 적용).
- 어드민 대시보드(`/(admin)/dashboard/*`) — 별도 PRD.
- 새 브랜드 (색 / 폰트 / 토큰) 도입.
- PWA, 푸시 알림, 오프라인.
- 차트 라이브러리 교체.

---

## 4. 페이지별 상세

### 4.1 `/` 홈 피드 (P0 — 가장 중요)

**현재 구조** (위에서 아래로):
1. 페이지 헤더 (h1 + sub-copy)
2. AI 블로그 배너
3. 카테고리 탭 (가로 스크롤)
4. 🔥 트렌딩 클러스터 (모바일 carousel — 이미 모범 패턴, 유지)
5. 콘텐츠 타입 필터 + 정렬 셀렉터
6. 기사 카드 그리드 (모바일 1열)

**시안에 담아주세요**:
- 페이지 헤더 영역을 hero 처럼 다듬을지 / 없애고 트렌딩을 위로 끌어올릴지 — 두 가지 대안 시안 권장.
- AI 블로그 배너의 모바일 변형 (compact / inline / sticky 등 3안 비교).
- 카테고리 탭의 모바일 처리 — 가로 스크롤 + 활성 칩 자동 중앙 정렬 / 또는 드롭다운 / 또는 BottomNav 추가 항목으로 승격.
- 콘텐츠 타입 필터: segmented control / 또는 토글 chip / 또는 sticky 바.
- 기사 카드 자체는 **brand canon 의 ArticleCard.jsx** 그대로 — 모바일 폭에 어떻게 fit 시킬지만.

### 4.2 `/articles/[id]` 기사 상세 (P0)

**현재 구조**:
- 뒤로 가기 버튼
- 기사 제목 (h1 큼)
- 메타 (작성자·시각·카테고리 chip)
- 히어로 이미지
- AI 요약 카드 (🤖 AI 요약)
- 본문 (prose)
- 공시 정보 / 리서치 정보 카드 (조건부)
- 키워드 칩
- 📈 종목 임팩트 분석 (NewsImpactSection — 차트는 이미 반응형)
- 원문 기사 보기 CTA

**시안에 담아주세요**:
- 뒤로 가기 + 제목이 모바일에서 어떻게 stack 될지 — sticky 헤더 변형 포함.
- AI 요약 카드: 본문 위에 expanded 로 둘지 / collapsed 로 시작할지.
- 키워드 칩: 본문 끝에 wrap 으로 둘지 / 우측 sticky 사이드 패널 으로 둘지 (모바일은 sidebar 가 없으니 wrap 으로).
- 원문 보기 CTA: inline 버튼 / 또는 floating action 버튼.

### 4.3 `/analysis` 종목 분석 (P1)

**현재 구조** (모바일 stack 이미 적용):
1. 관심종목 탭 + 검색
2. 종목 헤더 (이름·코드·현재가·등락률)
3. 기간 선택 (`1일 / 5일 / 1개월 / 6개월 / 연초대비 / 1년`)
4. 캔들스틱 차트 (320px 모바일 / 480px 데스크톱)
5. 뉴스 사이드바 (모바일에선 차트 아래로 stack)
6. 뉴스 밀도 범례
7. 하단: SignalPanel (AI 투자 시그널)

**시안에 담아주세요**:
- 기간 선택을 segmented control 로 다듬기 (현재는 wrap 된 버튼).
- 종목 헤더의 모바일 압축 — 가격과 등락률이 한 줄에 fit 되도록.
- 뉴스 사이드바 → 모바일에선 **bottom sheet 변형 검토** (캔들 클릭 시 위로 슬라이드 업).
- SignalPanel 의 모바일 카드 분해.

### 4.4 `/blog`, `/blog/[trace_id]` 블로그 (P1)

**현재 구조**:
- `/blog`: 페이지 헤더 + 블로그 카드 그리드 (`sm:grid-cols-2`)
- `/blog/[trace_id]`: 블로그 글 상세 (제목·메타·본문·관련 클러스터)

**시안에 담아주세요**:
- 블로그 카드 — 모바일에선 1열인데, 카드가 너무 크지 않게 (썸네일 + 제목 2줄 + 메타).
- 글 상세의 prose max-width 와 line-height (한글 가독성).

### 4.5 `/me` 마이페이지 (P2)

**현재 구조**:
- 관심종목 · 결정 기록 · 포트폴리오 진입 카드
- 각 진입 시 테이블 (현재 데스크톱 위주)

**시안에 담아주세요**:
- 마이페이지 홈의 모바일 dashboard 카드 (잔액·관심 종목 수·이번 주 결정 수 등).
- 관심종목 테이블 → **모바일 카드 리스트** 변환 시안 (이건 별도 PRD M5 와 직접 연결).

---

## 5. 산출물 명세 (이 형식으로 export 부탁드립니다)

```
ui_kits/mobile/
├── README.md                              # 디자인 결정 노트
├── _shared/
│   ├── MobileHeader.jsx                   # 모바일 전용 헤더
│   ├── MobileBottomSheet.jsx              # bottom sheet 패턴
│   └── MobileSegmentedControl.jsx         # segmented control
├── home/
│   ├── index.html                         # /  full screen mockup
│   ├── HomeHero.jsx                       # 페이지 헤더 / AI 블로그 배너 / 카테고리 탭
│   ├── HomeFeed.jsx                       # 기사 카드 그리드
│   └── ALTERNATIVES.md                    # 대안 시안 (2-3 안 비교)
├── article_detail/
│   ├── index.html
│   ├── ArticleStickyHeader.jsx
│   ├── ArticleHero.jsx
│   ├── ArticleBody.jsx
│   └── ArticleCTA.jsx
├── analysis/
│   ├── index.html
│   ├── AnalysisHero.jsx                   # 종목 정보 + 기간 선택
│   ├── AnalysisChartWithSheet.jsx         # 차트 + bottom sheet 뉴스
│   └── AnalysisSignalCards.jsx
├── blog/
│   ├── index.html
│   ├── BlogList.jsx
│   └── BlogDetail.jsx
└── me/
    ├── index.html
    ├── MeDashboard.jsx
    └── MeWatchlistCards.jsx               # 테이블 → 카드 변환
```

또한:
- `preview/` 에 페이지별 미리보기 카드 (group: "Mobile") 등록.
- `README.md` 에 페이지별 "어떻게 결정했는가" 노트 + 데스크톱 → 모바일 매핑 표.

---

## 6. 디자인 제약 (DO)

### 6.1 Brand canon 100% 준수
이전 세션에서 만든 brand canon (color tokens / radius / typography / emoji set / lucide icons / Korean tone) 을 **그대로** 사용. 새 토큰 도입 금지. 모르겠으면 `colors_and_type.css` 와 `README.md` 를 다시 읽어주세요.

### 6.2 모바일 패턴은 자유롭게
- sticky 헤더, bottom sheet, floating action button, segmented control, horizontal scroll, swipe gesture hint 등 — 모바일에 맞는 패턴이면 자유롭게 도입.
- 단, **emoji 셋**과 **lucide 아이콘 셋**은 brand canon 의 것만 사용. 새 emoji / 새 아이콘 셋 도입 금지.

### 6.3 코드 베이스 친화
- 시안은 React JSX. shadcn/ui (`Button`, `Card`, `Badge`, `Sheet`, `Tabs`) 의 variant 확장으로 표현 가능한 형태가 이상적 (production 이식 비용 ↓).
- Tailwind v4 클래스만 사용. inline style 최소화.

### 6.4 한국어
- 모든 카피는 brand canon 의 톤 (`~합니다`, `~해주세요`, `당신 / 우리 금지`) 그대로.
- 새 카피를 만들어야 하면 brand canon README §CONTENT FUNDAMENTALS / §Copy specimens 참조.

---

## 7. 디자인 제약 (DON'T)

- 데스크톱 시안 변경 / 데스크톱 컴포넌트의 색·radius·spacing 수정.
- 장식용 emoji (`✅ ❌ ⚠️ ❤️ 👍` 등) 추가. brand canon 정의 셋만.
- 카드에 `border` 사용 (`ring-1 ring-foreground/10` 만).
- bluish-purple gradient, 컬러 left-border-only 카드.
- 본문 폰트 < 14px, 캡션 < 12px (예외: 데이터-밀집 UI 에서만 `text-[11px]` 의 `tiny` 토큰).
- `당신 / 우리` 카피.
- 새 폰트, 새 아이콘 셋, 새 색 시스템.

---

## 8. 출력 검증 체크리스트

시안 완성 후 스스로 점검해주세요:
- [ ] 모든 시안이 iPhone SE 375×667 에서 가로 스크롤 0.
- [ ] 모든 시안이 iPhone 14 390×844 에서도 깨지지 않음.
- [ ] 모든 인터랙티브 요소 ≥ 40×40 px.
- [ ] 모든 색·radius·polygon spacing 이 brand canon 토큰 안.
- [ ] 카드는 `border` 가 아닌 `ring-1 ring-foreground/10`.
- [ ] 본문 ≥ 14px, 캡션 ≥ 12px.
- [ ] 카테고리 / 콘텐츠 타입 emoji 가 데이터와 함께 표시됨.
- [ ] `당신`, `우리` 단어 0회.
- [ ] 다크모드 시안도 함께 (light / dark 토글 비교).

---

## 9. 시안 의사결정 노트 (README.md 에 담아주세요)

각 페이지별로:
1. **레이아웃 결정** — 왜 이 구조인지 (예: "트렌딩을 위로 끌어올린 이유: 메인 가치 제안이라 fold 위에")
2. **대안 — 채택하지 않은 것** — 어떤 옵션을 고려했고 왜 안 됐는지
3. **데스크톱과의 차이** — 데스크톱 대비 어디가 다른지 (요소별)
4. **이식 노트** — production 코드 이식 시 주의점 (예: "Sheet 컴포넌트 신규 도입 필요")

---

## 10. 이 brief 의 끝

질문이 있으면 작업 전에 물어주세요. 시안이 다 만들어지면 export 해서 GitHub 에 PR 로 올릴게요 (또는 사용자가 새 URL 을 받아 코딩 에이전트에 넘김).

**중요**: claude.ai/design 의 이 세션은 [`bundles/2026-05-24-telenews-design-system/project/`](../design/visual/bundles/2026-05-24-telenews-design-system/project) 의 brand canon 위에서 시작됩니다. 그 위에 모바일 전용 시안만 추가하면 됩니다.
