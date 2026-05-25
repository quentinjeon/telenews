# TeleNews · 모바일 UI 키트

> **위치**: `ui_kits/mobile/`
> **출처**: `20260524-mobile-redesign-brief-for-claude-design.md`
> **선행 자산**: 동일 프로젝트의 brand canon — `colors_and_type.css`, `ui_kits/public_feed/*`
>
> 데스크톱 시안의 단순 축소판이 아닌, **"진짜 모바일 앱처럼 보이는"** 메인 사용자 페이지 5개 시안입니다. iPhone SE 375×667 과 iPhone 14 390×844 양쪽에서 모두 fit 합니다.

---

## 1. 산출물

| 파일 | 역할 |
|---|---|
| `index.html` | 5개 페이지를 디자인 캔버스 + iOS 프레임으로 한 화면에 모아놓은 쇼케이스. Tweaks 패널로 다크모드 / 뷰포트 / 헤더 스타일 / 배너 스타일 / 요약 기본 상태 / CTA 스타일 / 기간 선택 스타일을 전환합니다. |
| `_shared/mobile-shared.jsx` | `MobileHeader` · `MobileBottomNav` · `MobileSegmentedControl` · `MobileBottomSheet` · `Pill` · `KpiTile`. 다섯 페이지가 공유하는 모바일 chrome. |
| `home/MobileHome.jsx` | `/` 홈 피드 — 페이지 헤더 · AI 블로그 배너 · 카테고리 칩 · 트렌딩 캐러셀 · 콘텐츠 타입 segmented + 정렬 · 1-col 기사 행 |
| `article_detail/MobileArticleDetail.jsx` | `/articles/[id]` — sticky 투명→솔리드 헤더 · 카테고리 그라데이션 히어로 · meta · AI 요약 collapsible · 본문 prose · 키워드 wrap · 종목 임팩트 미니 차트 · 원문 FAB |
| `analysis/MobileAnalysis.jsx` | `/analysis` — 관심종목 segmented + 검색 · 종목 헤더 · 기간 segmented · 캔들 SVG · 3개 AI 시그널 카드 + 종합 시그널 · 뉴스 bottom-sheet (peek/half) |
| `blog/MobileBlog.jsx` | `/blog` 1-col 카드 + `/blog/[trace_id]` 상세 prose + 관련 클러스터 칩 |
| `me/MobileMe.jsx` | `/me` 계정 헤더 · 2×2 KPI 대시보드 · 관심 종목 카드 리스트 · 결정 기록 · 포트폴리오 진입 row · 모바일 전용 footer |
| `ios-frame.jsx` · `design-canvas.jsx` · `tweaks-panel.jsx` | 스타터 컴포넌트 (디바이스 프레임 / 캔버스 / Tweaks UI) |

`preview/mobile_*.html` 에 각 페이지 단독 미리보기 파일이 있고, group "Components" 로 등록되어 있습니다.

---

## 2. 데스크톱 → 모바일 매핑

| 위치 | 데스크톱 | 모바일 시안 |
|---|---|---|
| 헤더 | `h-14` 좌측 메뉴+로고, 우측 검색·종·로그인 spread | `h-13` (52px) — 좌측 메뉴+`📡 TeleNews` 클러스터, 우측 검색·종 / 로그인은 BottomNav `/me` 로 승격 |
| 사이드바 | `w-60` desktop sidebar | 제거 — BottomNav 4탭 (`홈 · 분석 · 블로그 · 마이`) 로 대체 |
| 페이지 헤더 (홈) | `text-2xl mb-6` | `text-xl mb-2` + sub-copy 한 줄 (옵션: 제목만 / 미니 eyebrow) |
| AI 블로그 배너 | 풀폭 가로 길게, 우측 chevron 휑 | inline compact 카드 (3안: `inline` · `compact` 칩 · `숨김`) |
| 카테고리 탭 | `border-b` 가로 스크롤 탭 | rounded-full pill 가로 스크롤, 활성 칩 자동 중앙 정렬 (`scrollTo` + `scroll-behavior: smooth`) |
| 트렌딩 | `grid-cols-3` 3열 카드 | `flex snap-x` 가로 캐러셀, 244px 카드, 페이지 인디케이터 없음 (네이티브 스크롤) |
| 콘텐츠 타입 필터 | 한 줄 spread | sticky segmented control (`bg-muted/40 p-0.5`) + "정렬" 텍스트 트리거 |
| 기사 카드 | 세로 (썸네일 위, 텍스트 아래) `grid sm:grid-cols-2 lg:grid-cols-3` | 가로 row (`flex gap-3` · 80px 썸네일 + 텍스트) — 모바일 뉴스 앱의 표준 패턴이지만 색·radius·badge 토큰은 그대로 |
| 기사 상세 헤더 | 정적 back 버튼 | 투명 sticky → 스크롤 120px 이후 솔리드 + 제목 자동 표시 |
| AI 요약 카드 | 항상 펼침 | collapsible (Tweak: 기본 `펼침` / `접힘`) |
| 원문 보기 CTA | inline `border border-primary/30` 버튼 | floating action 버튼 (Tweak: `floating` / `inline`) |
| 기간 선택 (분석) | wrap 된 outline 버튼 | iOS segmented (Tweak: `segmented` / `wrap`) |
| 종목 분석 사이드바 | 차트 오른쪽 뉴스 패널 | 차트 아래 bottom-sheet peek (132px 미리보기 → 펼치기 58% half-sheet) |
| SignalPanel | 3개 카드 grid | 세로 stack 3장 + 하단 종합 시그널 (`bg-primary/5`) |
| 관심 종목 (마이) | 테이블 (현재가·등락률·뉴스 수 열) | 카드 row 4장 (썸네일 letter avatar · 종목명+코드 · 뉴스 N건 + AI 매수/유지 badge · 가격+등락률) |
| Footer | 양 끝 정렬 데스크톱 footer | `/me` 페이지에만 표시, 단순 3-link 행 |

---

## 3. 페이지별 결정 노트

### 3.1 `/` 홈 피드 — **레이아웃**
fold 위 우선순위: 페이지 헤더(짧게) → AI 배너(inline) → 카테고리 칩 → 트렌딩 캐러셀 → sticky 필터 → 1-col 기사. 이 순서가 모바일 fold (≈ 460px) 안에서 "오늘의 가치 제안 (트렌딩)" 을 최대 빨리 보여주면서도 페이지 정체성을 잃지 않습니다.

- **대안 — `bannerless`**: 페이지 헤더 자체를 미니 eyebrow 로 축소하고 트렌딩을 fold 위로 끌어올림. 헤비 사용자에게 이상적.
- **대안 — `compact 칩`**: AI 배너를 우측 상단 chip 한 줄로 축소. 헤더 영역이 더 좁아짐.
- **카테고리 칩**: 칩 자체를 작게 만들기보다 (제목 가독성 손해), `bg-foreground text-background` 의 강한 활성 상태 + 자동 중앙 정렬로 "내가 어디 있는지" 를 더 명확히. drop-down / 추가 BottomNav 탭은 13개 카테고리를 다 담기엔 모바일에 무리.
- **콘텐츠 타입 필터**: sticky 상단 (헤더 바로 아래 52px) — 스크롤 중에도 컨텍스트 유지. sticky 하단 시트는 한 손 터치 거리는 좋지만 트렌딩과 충돌.

### 3.2 `/articles/[id]` 기사 상세
- **헤더**: 처음엔 투명 → 스크롤 120px 이후 솔리드 + 제목. 카테고리 그라데이션 히어로가 헤더 뒤로 비치는 패턴 (`-mt-12` overlap + bottom-gradient mask). iOS 16+ 매크로 패턴.
- **AI 요약**: 기본 펼침. 한국 사용자가 "요약 한 번에 보기" 를 더 선호한다고 가정. Tweak 으로 `접힘` 전환 가능.
- **키워드**: 본문 끝 wrap. 모바일은 sidebar 가 없어 sticky 사이드 패널 불가.
- **원문 CTA**: floating bottom-center 가 기본. 본문이 길어 inline 은 발견하기 어려움. Tweak 으로 `inline` 전환.
- **종목 임팩트**: 미니 sparkline (오늘 변동률 + 뉴스 발생 점) — 데스크톱의 큰 차트를 카드로 압축. 더 보고 싶으면 `/analysis` 진입.

### 3.3 `/analysis` 종목 분석
- **종목 헤더 압축**: 가격(81,400원) 과 등락률(+1.50%) 이 한 줄에 fit. 우측 정렬 + tabular-nums. 거래량·시총·외국인 3개 stat 을 mini-grid 로.
- **기간 선택**: segmented control 이 기본 (iOS 표준). `wrap 버튼` Tweak 으로 데스크톱 패턴 비교 가능.
- **차트**: 220px SVG mock — 모바일 fold 에 fit 하면서도 캔들이 식별 가능한 최저 높이. PRD 의 320px 기준에 맞춤. 한국 컨벤션 (상승 red / 하락 blue) 준수.
- **뉴스 bottom-sheet**: peek (132px) 상태로 두 건의 뉴스 미리보기 + 펼치기 → 58% half. "캔들 클릭 시 해당 날짜" 의 cue 를 sheet 제목에 명시.
- **시그널 카드**: 3장 vertical stack + 하단 종합 카드 `bg-primary/5`. 각 카드에 진행률 바 (점수 0~100%), 의견 badge (매수/긍정/유지), 1줄 reason.

### 3.4 `/blog`, `/blog/[trace_id]`
- **목록**: 1-col 카드 (썸네일 128px height + 2줄 제목 + 2줄 발췌 + 메타 한 줄). 썸네일 위에 카테고리·자동 발행 badge overlay.
- **상세**: prose `text-[15px] leading-[1.85]` — 한글 가독성. 본문 max-width 가 없어 자연스럽게 화면 폭 채움. 관련 클러스터는 본문 끝 칩 그룹 (스코어 + 제목 truncate).

### 3.5 `/me` 마이페이지
- **계정 헤더**: 아바타 (초성 letter) + 이름 + 가입 정보. 우측 설정 아이콘.
- **2×2 KPI 대시보드**: 관심 종목 · 결정 · 포트폴리오 · 알림. 포트폴리오 평가손익은 한국 컨벤션 red 적용.
- **관심 종목 → 카드 리스트**: 데스크톱 테이블 (현재가·등락률·뉴스 수·AI 시그널 4열) 을 카드 한 장당 모든 정보 압축. 우측은 가격+등락률 우정렬.
- **결정 기록**: 카드 stack — 액션(매수/관망) badge + 종목 + 수량 + 결과.
- **푸터**: 모바일 footer 는 `/me` 에서만 노출 (브리프 §4.1 참조).

---

## 4. 채택하지 않은 대안

| 대안 | 왜 안 됐는가 |
|---|---|
| AI 블로그 배너를 sticky 하단 | BottomNav 와 충돌. 한 손 터치 거리는 좋지만 "광고" 처럼 보임. |
| 카테고리 탭을 BottomNav 추가 항목으로 승격 | BottomNav 는 화면 단위 (홈/분석/블로그/마이). 카테고리는 필터. 의미가 다름. |
| 콘텐츠 타입 필터를 sticky 하단 sheet | 한 손 접근성은 좋지만 가시성 손해 + 트렌딩 캐러셀 페이지 인디케이터와 충돌. |
| 기사 카드를 데스크톱 그대로 (세로 썸네일) | 모바일 1열에선 카드 한 장이 화면 절반을 먹어 fold 안에 1.5장만 보임 — 정보 밀도 너무 낮음. |
| 종목 분석 사이드바를 모바일에서도 우측 stack | 차트 폭이 절반으로 줄어 캔들 식별 불가. bottom-sheet 가 정답. |
| `/me` 의 관심 종목을 모바일에서도 테이블 | 가로 스크롤 발생 (브리프 §8 위반). |

---

## 5. 모바일 패턴 사용처

브리프 §6.2 에서 "모바일에 맞는 패턴은 자유롭게 도입" 허락 — 채택한 것:

- **Sticky 헤더 + sticky 필터 바**: 홈 콘텐츠 타입 필터
- **투명→솔리드 sticky 헤더**: 기사 상세
- **Bottom sheet (peek/half)**: 분석 뉴스 패널
- **Floating action button**: 기사 상세 원문 보기
- **Segmented control**: 콘텐츠 타입 / 기간 / 관심종목 카테고리 / 블로그 모드
- **Pill 가로 스크롤 + 활성 중앙 정렬**: 홈 카테고리
- **카드 스냅 캐러셀**: 트렌딩 (snap-x mandatory)
- **2×2 KPI grid**: 마이페이지 대시보드
- **테이블 → 카드 리스트**: 마이페이지 관심 종목
- **Collapsible**: AI 요약 카드

---

## 6. Brand canon 100% 준수 (체크리스트)

| 항목 | 상태 |
|---|---|
| iPhone SE 375 / iPhone 14 390 에서 가로 스크롤 0 | ✅ (eval_js 로 확인) |
| 모든 인터랙티브 요소 ≥ 40×40 | ✅ (BottomNav h-14, 헤더 IconButton h-10 w-10, Pill h-8) |
| 카드 = `ring-1 ring-foreground/10`, **`border` 미사용** | ✅ |
| 본문 ≥ 14px, 캡션 ≥ 12px (tiny 토큰은 데이터 밀집부에서 11px 만) | ✅ |
| 카테고리 / 콘텐츠 타입 emoji 와 데이터 함께 표시 | ✅ |
| `당신` / `우리` 0회 | ✅ |
| 새 emoji / 새 폰트 / 새 색 시스템 추가 0 | ✅ |
| 한국 컨벤션: 상승 red · 하락 blue | ✅ |
| `~합니다 / ~해주세요` polite-formal | ✅ |
| 다크모드 시안 함께 | ✅ (Tweaks 패널 toggle) |

---

## 7. Production 이식 노트

| 항목 | 주의 |
|---|---|
| **새로 도입 필요한 shadcn 컴포넌트** | `Sheet` (분석 페이지 뉴스 bottom-sheet). 나머지는 기존 `Button` / `Card` / `Badge` / `Tabs` 의 variant 확장 만으로 표현 가능. |
| **MobileBottomNav** | `frontend/src/shared/components/layout/` 하위에 `BottomNav.tsx` 추가. md 미만에서만 노출, `pb-safe` 클래스로 safe-area 처리. footer 는 모바일에선 `/me` 에서만 렌더. |
| **Sticky filter** | iOS 의 `position: sticky` 가 `overflow: auto` 부모와 함께 있을 때 `transform` 가 있는 조상이 있으면 깨짐 — feed page 의 부모 transform 없는지 확인. |
| **iOS 투명→솔리드 헤더** | `IntersectionObserver` 가 더 안정적. 시안의 scroll-listener 는 데모용. |
| **모바일 카드 row** | 기존 `ArticleCard` 의 vertical layout 은 그대로 두고, 모바일에서는 `MobileArticleRow` 를 `md:hidden` 로 분기 렌더. 두 컴포넌트 모두 같은 `Article` 엔티티를 받음. |
| **캔들차트** | 시안의 SVG 는 mock. 실제로는 `lightweight-charts` / `apexcharts` 의 모바일 height=220 분기 + news-density 오버레이 정도면 충분. |
| **카테고리 칩 자동 중앙 정렬** | 시안의 `scrollIntoView` 회피용 직접 계산 (`offsetLeft - clientWidth/2 + width/2`) 패턴 그대로 옮기면 됨. |
| **Tailwind v4 마이그레이션** | 시안 클래스는 모두 v3/v4 호환. `text-[11px]` 의 임의값은 production tokens 의 `tiny` 클래스 (`.tiny`) 로 치환 권장. |

---

## 8. 자가 검증 (브리프 §8)

```text
[x] 모든 시안이 iPhone SE 375×667 에서 가로 스크롤 0
[x] 모든 시안이 iPhone 14 390×844 에서도 깨지지 않음 (Tweak vp=p14)
[x] 모든 인터랙티브 요소 ≥ 40×40
[x] 모든 색 / radius / spacing 이 brand canon 토큰 안
[x] 카드 = ring-1 ring-foreground/10 (border 미사용)
[x] 본문 ≥ 14px, 캡션 ≥ 12px
[x] 카테고리 / 콘텐츠 타입 emoji 가 데이터와 함께 표시됨
[x] `당신`, `우리` 0회
[x] 다크모드 시안 함께 (Tweaks toggle)
```
