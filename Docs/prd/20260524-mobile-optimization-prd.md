# 📱 PRD: 모바일 최적화 (Mobile Optimization)

**버전**: v1.0.0 (Draft)
**작성일**: 2026-05-24
**작성자**: Frontend / Product
**상태**: 토의 (Discussion)
**대상**: TeleNews Frontend (`/openclaw-news/frontend`, Next.js 14 App Router, Tailwind v4, shadcn/ui)
**배포 URL**: https://frontend-nine-rho-82.vercel.app/

**관련 PRD**:
- [20260517-news-clustering-curation-prd.md](./20260517-news-clustering-curation-prd.md)
- [20260523-autonomous-agent-wallet-prd.md](./20260523-autonomous-agent-wallet-prd.md)
- [stock-chart-news-analysis-prd.md](./stock-chart-news-analysis-prd.md)

---

## 목차

1. [배경 & 문제](#1-배경--문제)
2. [목표 & 비목표](#2-목표--비목표)
3. [성공 지표](#3-성공-지표)
4. [모바일 디자인 원칙](#4-모바일-디자인-원칙)
5. [현황 진단 (Audit)](#5-현황-진단-audit)
6. [요구사항](#6-요구사항)
7. [페이지별 상세 변경 사항](#7-페이지별-상세-변경-사항)
8. [구현 마일스톤](#8-구현-마일스톤)
9. [테스트 전략](#9-테스트-전략)
10. [리스크 & 완화](#10-리스크--완화)
11. [Out of Scope](#11-out-of-scope)

---

## 1. 배경 & 문제

### 1.1 컨텍스트
TeleNews는 금융 뉴스·공시·종목 분석을 제공하는 웹 서비스로, 사용자가 출퇴근·이동 중 빠르게 정보를 확인하는 모바일 사용 비중이 높을 것으로 예상된다. 현재 데스크톱 기준으로 설계된 화면이 다수 존재하여, iPhone(≈375px) / Android(≈360–412px) 환경에서 가로 스크롤, 잘린 컴포넌트, 작은 터치 타겟 등의 문제가 발생한다.

### 1.2 핵심 문제 (실측)

| # | 위치 | 증상 | 사용자 영향 |
|---|---|---|---|
| 1 | [`app/analysis/page.tsx:162-223`](../../frontend/src/app/analysis/page.tsx) | 차트 영역 `flex-[3]` + 뉴스 사이드바 고정 `w-[380px] shrink-0` — 모바일 375px 화면에 합계 ≥ 380px의 사이드바 + 차트가 가로로 배치됨 | 모바일에서 차트가 거의 안 보이고 가로 스크롤 강제 |
| 2 | [`features/clusters/components/ClusterTimelineChart.tsx:71`](../../frontend/src/features/clusters/components/ClusterTimelineChart.tsx) | SVG 컨테이너 `min-w-[480px]` 고정 | 모바일에서 가로 스크롤 발생, 클러스터 타임라인 가독성 저하 |
| 3 | [`features/articles/components/NewsImpactSection.tsx:250`](../../frontend/src/features/articles/components/NewsImpactSection.tsx) | 동일 (`min-w-[480px]`) | 기사 상세에서 임팩트 차트가 화면 밖으로 나감 |
| 4 | [`features/agent/components/AgentTraceTable.tsx`](../../frontend/src/features/agent/components/AgentTraceTable.tsx) | 9 컬럼 HTML 테이블 (`overflow-x-auto`만 적용) | 모바일에서 의미 있는 정보를 한눈에 볼 수 없음 |
| 5 | [`app/(admin)/dashboard/*/page.tsx`](../../frontend/src/app/(admin)/dashboard) | 어드민 대시보드 다수 페이지가 데스크톱 기준으로 작성됨 (`grid-cols-3+`, 큰 카드, 다중 컬럼 폼) | 모바일에서 운영자가 빠른 점검 불가 |
| 6 | [`shared/components/layout/BottomNav.tsx:27-28`](../../frontend/src/shared/components/layout/BottomNav.tsx) | 라벨 폰트 `text-[10px]` | 모바일 메인 네비 라벨 가독성 저하 |
| 7 | [`app/layout.tsx`](../../frontend/src/app/layout.tsx) | `viewport` 메타데이터 명시 없음 (Next.js 기본값 의존), `themeColor` / `safe-area` 미설정 | iOS 노치/홈 인디케이터 영역 처리가 일관되지 않을 가능성 |
| 8 | 다수 페이지 | 본문 폰트 hierarchy 일부 (`text-[10px]`, `text-[11px]`)가 모바일 최소 가독선 미만 | 정보 가독성·접근성 저하 |

### 1.3 잘 되어 있는 부분 (유지)
- 공통 레이아웃: `Header` + 데스크톱 `Sidebar` (`md:block`) + 모바일 `BottomNav` (`md:hidden`) + 메뉴 시트 분리 구조 — 골격은 적절.
- [`TrendingClustersSection`](../../frontend/src/features/clusters/components/TrendingClustersSection.tsx): 모바일에서 가로 스크롤 카드, 데스크톱에서 그리드로 명시적 분기 — 본 PRD의 **모범 패턴(Reference Pattern)** 으로 채택.
- 홈/기사 상세/블로그 페이지: `max-w-*` + `px-3 sm:px-6 lg:px-8` 반응형 패딩이 적용되어 있음.

---

## 2. 목표 & 비목표

### 2.1 목표 (Goals)
1. **G1**: iPhone SE(375px) ~ Pixel 7(412px) 폭에서 **모든 사용자 페이지에 가로 스크롤이 발생하지 않는다** (단, 의도적 horizontal scroll 컴포넌트는 예외).
2. **G2**: 핵심 사용자 동선 (홈 피드 → 기사 상세, 홈 → 종목 분석, 블로그) 의 주요 정보가 모바일 한 화면(스크롤 1회 이내)에서 의미 있게 표시된다.
3. **G3**: 모든 인터랙티브 요소(버튼·링크·탭)의 터치 타겟이 **최소 40×40 px** 이상 (WCAG 2.5.5 Level AAA 권장 44×44 목표).
4. **G4**: 본문 최소 폰트 **14 px** 이상, 보조 정보 최소 **12 px** 이상 유지.
5. **G5**: Lighthouse Mobile **Performance ≥ 80, Accessibility ≥ 95, Best Practices ≥ 95** (홈 페이지 기준).

### 2.2 비목표 (Non-Goals)
- PWA 설치/오프라인 캐시 / 푸시 알림 (별도 PRD).
- 모바일 전용 신규 기능 (예: 흔들기 새로고침, 햅틱) — 본 PRD는 **기존 화면의 모바일 적합화** 에 집중.
- 어드민 대시보드(`/(admin)/dashboard/*`) 의 모바일 1급 지원 — **읽기 가능(legible)** 까지만 보장, 운영자 사용 비중이 데스크톱 위주이므로 P2.
- 디자인 시스템 전면 개편 (색상·타이포 변경) — 현재 토큰 유지.

---

## 3. 성공 지표

| 지표 | 측정 방법 | 목표 |
|---|---|---|
| 가로 스크롤 0건 | Playwright e2e: 모든 라우트를 375 × 812 뷰포트로 방문 후 `document.documentElement.scrollWidth <= window.innerWidth` 검증 | 100% |
| 터치 타겟 충족률 | axe-core / 수동 audit (interactive 요소 중 ≥ 40×40 비율) | ≥ 95% |
| 본문 최소 폰트 | grep + 디자인 토큰 점검: `text-\[10px\]` / `text-\[11px\]` 사용 0건 (의도적 캡션 제외) | 0건 |
| Lighthouse Mobile (Home) | CI에서 Lighthouse CI | Perf ≥ 80 / A11y ≥ 95 / BP ≥ 95 |
| 모바일 CLS | Web Vitals (real users 미수집 시 Lighthouse) | CLS ≤ 0.1 |
| 360 px 폭 회귀 테스트 통과 | Playwright snapshot (Galaxy S8 폭) | 통과 |

---

## 4. 모바일 디자인 원칙

### 4.1 Breakpoint 표준 (Tailwind 기본 유지)
| 별칭 | min-width | 대표 디바이스 | 용도 |
|---|---|---|---|
| (base) | 0 | iPhone SE(375), Galaxy S8(360) | **Mobile-first 기본 스타일** |
| `sm` | 640 | iPad mini portrait | 큰 모바일/소형 태블릿 |
| `md` | 768 | iPad portrait | 데스크톱 사이드바 등장 |
| `lg` | 1024 | iPad landscape, 노트북 | 멀티 컬럼 그리드 |
| `xl` | 1280 | 데스크톱 | 와이드 컨테이너 |

### 4.2 핵심 원칙
1. **Mobile-first**: 기본 클래스는 모바일 기준, `sm:` / `md:` 로 데스크톱 추가. 데스크톱 → 모바일 역방향 오버라이드 금지.
2. **고정 px 폭 금지**: `w-[Npx]`, `min-w-[Npx]` 는 데스크톱(`md:`) 이상에서만 적용. 모바일은 `w-full` 또는 `flex-1` / 뷰포트 단위(`w-[80vw]`) 사용.
3. **Stack-first 레이아웃**: 두 컬럼 이상이 필요한 경우 모바일에서 **세로 스택**, `md:` 부터 가로 배치.
4. **터치 타겟 최소 사이즈**: 버튼 `h-10` (40px), 아이콘 버튼 `size-10` 권장. shadcn `size="sm"` (h-9 = 36px) 까지는 허용, `size="icon-sm"` 신규 도입 시 명시.
5. **Safe-area 대응**: 고정 상단/하단 요소는 `env(safe-area-inset-*)` 패딩 적용 (iOS 홈 인디케이터 / 노치).
6. **가독성 최저선**: 본문 `text-sm` (14px), 캡션 `text-xs` (12px) 이상. `text-[10px]` / `text-[11px]` 는 의도적 데이터-밀집 UI 에만 허용 (코드 주석 필수).
7. **모바일 전용 컴포넌트 분기 패턴**: [`TrendingClustersSection`](../../frontend/src/features/clusters/components/TrendingClustersSection.tsx) 참조. `block sm:hidden` (모바일) / `hidden sm:block` (데스크톱) 의 명시적 분기를 권장.

---

## 5. 현황 진단 (Audit)

### 5.1 사용자 페이지

| 페이지 | 현재 상태 | 심각도 | 주요 문제 |
|---|---|---|---|
| `/` (홈 피드) | △ | 🟡 P1 | 카테고리 탭 가로 스크롤·필터 영역 wrap 점검 필요 |
| `/articles/[id]` | △ | 🟡 P1 | 본문 OK, 임팩트 차트(`min-w-[480px]`) 모바일 미대응 |
| `/stocks` | ○ | 🟢 P2 | `max-w-3xl px-4` 적용, 큰 이슈 없음 |
| `/stocks/[code]` | ✕ | 🔴 P0 | 차트+사이드바 레이아웃이 모바일 미고려 (analysis와 동일 패턴) |
| `/analysis` | ✕ | 🔴 P0 | 동상. 사이드바 고정 380px |
| `/blog` | △ | 🟡 P1 | `grid sm:grid-cols-2` 까지만 — OK, 카드 내부 폰트 점검 |
| `/blog/[trace_id]` | △ | 🟡 P1 | 글 본문 가독성 (line-height, max-width prose) 점검 |
| `/me/*` (포트폴리오/관심종목/결정 기록) | △ | 🟡 P1 | `WatchlistTable` 등 테이블 모바일 분기 필요 |
| `/login`, `/register` | △ | 🟡 P1 | 폼 입력란 최소 폭/높이 점검 |

### 5.2 어드민 페이지 (P2 — 읽기 가능 수준만 보장)

| 페이지 | 현재 상태 | 주요 문제 |
|---|---|---|
| `/(admin)/dashboard` (홈) | △ | 카드 그리드 모바일 `grid-cols-1` 강제 필요 |
| `/(admin)/dashboard/agent` | ✕ | `AgentTraceTable` 9컬럼, 모바일에서 의미 정보 손실 |
| `/(admin)/dashboard/clusters` | ✕ | `ClusterTimelineChart` min-w 문제 |
| `/(admin)/dashboard/curation` | △ | 카드 + 액션 버튼 다수, 터치 타겟 점검 |
| 기타 | △ | 운영 페이지 — 모바일 차단 배너 표시 옵션도 검토 가능 |

### 5.3 공통 컴포넌트

| 컴포넌트 | 파일 | 이슈 |
|---|---|---|
| `Header` | [`shared/components/layout/Header.tsx`](../../frontend/src/shared/components/layout/Header.tsx) | 검색 `max-w-sm` 모바일 폭 제약, 메뉴 시트 OK |
| `BottomNav` | [`shared/components/layout/BottomNav.tsx`](../../frontend/src/shared/components/layout/BottomNav.tsx) | 라벨 `text-[10px]`, safe-area inset 없음 |
| `Sidebar` | [`shared/components/layout/Sidebar.tsx`](../../frontend/src/shared/components/layout/Sidebar.tsx) | 데스크톱 전용 — OK |
| `Footer` | [`shared/components/layout/Footer.tsx`](../../frontend/src/shared/components/layout/Footer.tsx) | 모바일 노출 여부 검토 (현재 BottomNav 와 중복 가능성) |
| `ClusterTimelineChart` | [`features/clusters/components/ClusterTimelineChart.tsx`](../../frontend/src/features/clusters/components/ClusterTimelineChart.tsx) | SVG min-width 고정 |
| `NewsImpactSection` | [`features/articles/components/NewsImpactSection.tsx`](../../frontend/src/features/articles/components/NewsImpactSection.tsx) | 동상 |
| `CandlestickChart` | [`features/stocks/components/CandlestickChart.tsx`](../../frontend/src/features/stocks/components/CandlestickChart.tsx) | `clientWidth` 의존 — 컨테이너가 좁아지면 자동 축소되나, 모바일 전용 높이 미정의 |
| `AgentTraceTable` | [`features/agent/components/AgentTraceTable.tsx`](../../frontend/src/features/agent/components/AgentTraceTable.tsx) | 9컬럼, 모바일 카드 뷰 필요 |
| `WatchlistTable` | [`features/watchlist/components/WatchlistTable.tsx`](../../frontend/src/features/watchlist/components/WatchlistTable.tsx) | 4컬럼, 모바일 카드 뷰 권장 |

---

## 6. 요구사항

### 6.1 글로벌 (G)

- **G-1 (P0)** [`app/layout.tsx`](../../frontend/src/app/layout.tsx) 에 Next.js 14 `viewport` 메타데이터를 명시적으로 export.
  ```ts
  export const viewport: Viewport = {
    width: 'device-width',
    initialScale: 1,
    maximumScale: 5, // 접근성을 위해 확대 허용
    themeColor: [
      { media: '(prefers-color-scheme: light)', color: '#ffffff' },
      { media: '(prefers-color-scheme: dark)', color: '#0a0a0a' },
    ],
  };
  ```
- **G-2 (P0)** `globals.css` 에 safe-area 헬퍼 추가. 고정 상/하단 요소가 노치/홈 인디케이터 영역에 가리지 않도록.
  ```css
  @layer utilities {
    .pb-safe { padding-bottom: max(env(safe-area-inset-bottom), 0px); }
    .pt-safe { padding-top: max(env(safe-area-inset-top), 0px); }
    .h-bottom-nav { height: calc(3.5rem + env(safe-area-inset-bottom)); }
  }
  ```
- **G-3 (P0)** 본문 최소 폰트 보정: 코드 베이스 전체에서 `text-[10px]` / `text-[11px]` 를 검색해 모두 `text-xs` (12px) 이상으로 교체. 의도적 캡션·범례는 `// mobile-ok: dense-data` 주석 필수.
- **G-4 (P1)** Tailwind 컨테이너 헬퍼 표준화. 페이지 루트는 `mx-auto w-full max-w-6xl px-4 sm:px-6 lg:px-8` 패턴으로 통일.
- **G-5 (P1)** `BottomNav` 라벨 폰트 `text-[10px]` → `text-xs`, 높이 `h-bottom-nav` 적용, `main` 의 `pb-14` 도 `pb-[calc(3.5rem+env(safe-area-inset-bottom))] md:pb-0` 로 보정.

### 6.2 차트·데이터 시각화 (C)

- **C-1 (P0)** `ClusterTimelineChart` 와 `NewsImpactSection` 의 SVG 컨테이너 `min-w-[480px]` 제거. SVG 를 **`viewBox`** 기반 반응형으로 전환 (`<svg viewBox="0 0 720 220" preserveAspectRatio="xMidYMid meet" className="w-full h-auto" />`). 가독성을 위해 모바일에서는 일부 라벨/그리드 라인을 숨김 (`md:` 분기).
- **C-2 (P0)** `CandlestickChart` 모바일 높이 조정. 데스크톱 480px → 모바일 320–360px. `useMediaQuery` 또는 `className="h-[320px] md:h-[480px]"` 컨테이너로 처리.
- **C-3 (P1)** 차트 인터랙션: 모바일에서 hover tooltip 대신 **tap-to-show** UX. lightweight-charts 의 `crosshair` 모드를 모바일에서 `Magnet` 으로 조정.

### 6.3 페이지 레이아웃 (L)

- **L-1 (P0)** `/analysis`, `/stocks/[code]` 의 "차트 + 뉴스 사이드바" 레이아웃을 모바일 stack 으로 전환:
  ```tsx
  <div className="flex flex-col gap-4 md:flex-row md:gap-4">
    <div className="min-w-0 md:flex-[3]">{/* 차트 */}</div>
    <div className="w-full md:w-[380px] md:shrink-0">{/* 뉴스 */}</div>
  </div>
  ```
  추가로 모바일에서는 뉴스 사이드바를 **접힘(collapsed) 상태** 로 두고 "캔들 클릭 시 시트(`Sheet`) 로 표시" 패턴 검토.
- **L-2 (P0)** `AgentTraceTable` 모바일 카드 뷰 분기. `hidden md:block` 으로 테이블 숨기고, `md:hidden` 으로 카드 리스트 렌더링. 카드에는 핵심 컬럼 (시각·outcome·cluster·reward·excerpt) 만 표시, "자세히" → 시트.
- **L-3 (P1)** `WatchlistTable`, 기타 4컬럼 이상 테이블 동일 패턴 적용.
- **L-4 (P1)** `Header` 검색바 모바일 폭 확장. 모바일에서 풀폭(`w-full`) + 검색 아이콘 탭으로 펼침 패턴 도입 검토.

### 6.4 어드민 (A — P2)

- **A-1 (P2)** `(admin)/dashboard/layout.tsx` 에 모바일 안내 배너 추가: "이 페이지는 데스크톱에서 최적화되어 있습니다" (`block md:hidden`).
- **A-2 (P2)** 어드민 카드 그리드 `grid-cols-1 sm:grid-cols-2 lg:grid-cols-3` 패턴으로 통일.

### 6.5 접근성·인터랙션 (I)

- **I-1 (P1)** 모든 인터랙티브 요소 터치 타겟 ≥ 40×40px (shadcn `Button` 기본 `h-10` 유지, `size="sm"` (`h-9`) 까지 허용, `size="icon"` 은 `h-10 w-10` 보장).
- **I-2 (P1)** `:hover` 전용 인터랙션을 `:hover focus-visible:` 로 확장 (모바일 탭 시 시각 피드백).
- **I-3 (P2)** `prefers-reduced-motion` 대응 — 트랜지션을 무시하도록 globals.css 에 보강.

---

## 7. 페이지별 상세 변경 사항

### 7.1 `/` (홈 피드)
- **AS-IS**: `max-w-6xl px-3 sm:px-6` 기본 OK.
- **TO-BE**:
  - `ArticleCategoryTabs` 가로 스크롤 + scrollbar-hide 확인. 활성 탭이 화면 중앙으로 자동 스크롤되도록 `scrollIntoView({inline: 'center'})`.
  - "AI 블로그 진입 배너" 모바일에서 우측 "보러가기 →" 잘림 점검 → `flex-wrap` 또는 우측 액션을 `sm:` 부터만 표시.
  - `ContentTypeFilter` + `SortSelector` `flex-wrap` 유지, 모바일에서 두 줄 허용.

### 7.2 `/articles/[id]`
- **AS-IS**: 본문 OK.
- **TO-BE**:
  - `NewsImpactSection` SVG `viewBox` 전환 (C-1).
  - 공시 정보 그리드 `grid-cols-1 sm:grid-cols-2` 유지.
  - 본문 prose 최대 폭 `max-w-prose`, line-height ≥ 1.6.

### 7.3 `/stocks/[code]`, `/analysis`
- **AS-IS**: `flex gap-4` + `w-[380px]` 사이드바 → 모바일 깨짐.
- **TO-BE** (L-1):
  - 모바일: 세로 스택. 차트 → "뉴스 보기" 트리거 → `Sheet` 또는 inline 확장.
  - 데스크톱(`md:`): 기존 좌(차트)/우(뉴스) 레이아웃 유지.
  - 차트 높이: `h-[320px] md:h-[480px]`.
  - 뉴스 밀도 범례 폰트 `text-[10px]` → `text-xs`.

### 7.4 `/blog`, `/blog/[trace_id]`
- **AS-IS**: 카드 그리드 OK.
- **TO-BE**:
  - 카드 내부 메타 정보 (날짜·작성자) 폰트 ≥ `text-xs`.
  - 상세 본문 `prose prose-sm sm:prose-base` 적용.

### 7.5 `/me/*`
- **AS-IS**: 테이블 위주.
- **TO-BE** (L-3):
  - `WatchlistTable`: 모바일 카드 분기.
  - `/me/decisions`, `/me/portfolio` 동일.

### 7.6 `BottomNav` & 글로벌
- 라벨 `text-[10px]` → `text-xs`.
- safe-area 헬퍼 적용 (G-2).
- `main` 의 `pb-14` → `pb-[calc(3.5rem+env(safe-area-inset-bottom))]`.

---

## 8. 구현 마일스톤

| # | 마일스톤 | 범위 | 추정 |
|---|---|---|---|
| **M1** | 글로벌 기반 정비 | G-1 ~ G-5 (viewport, safe-area, BottomNav, 폰트 최소선) | 2h |
| **M2** | 차트 SVG 반응형화 | C-1: `ClusterTimelineChart`, `NewsImpactSection` viewBox 전환 | 3h |
| **M3** | 분석·종목 페이지 레이아웃 | L-1: `/analysis`, `/stocks/[code]` 모바일 스택 + 시트 전환 | 4h |
| **M4** | 모바일 캔들차트 높이/인터랙션 | C-2, C-3 | 2h |
| **M5** | 테이블 모바일 카드 뷰 | L-2 (`AgentTraceTable`), L-3 (`WatchlistTable` 등) | 3h |
| **M6** | 사용자 페이지 정리 | 7.1 ~ 7.5 잔여 항목 | 3h |
| **M7** | 어드민 모바일 안내 + 카드 그리드 | A-1, A-2 | 1h |
| **M8** | 접근성·QA·Playwright 회귀 추가 | 9절 테스트 | 3h |
| **합계** | | | **~21h** |

마일스톤은 순서대로 진행 권장. M1 ~ M3 만 완료해도 핵심 사용자 페이지의 모바일 UX 가 크게 개선됨 (≥ 70% 가치).

---

## 9. 테스트 전략

### 9.1 자동화
- **Playwright e2e**: `frontend/tests` 에 모바일 뷰포트(`375 × 812`, `360 × 740`) 시나리오 추가.
  - 각 라우트 진입 → `expect(scrollWidth).toBeLessThanOrEqual(innerWidth)` 검증.
  - 주요 인터랙션 (탭 전환, 검색, 카드 클릭) 작동 확인.
- **Lighthouse CI**: PR 별로 홈/기사 상세/분석 페이지에 대해 모바일 점수 회귀 감지.
- **Visual regression** (선택): `@playwright/test` 의 `toHaveScreenshot()` 으로 핵심 페이지 모바일 스냅샷.

### 9.2 수동
- 실기기: iPhone SE(2nd) / iPhone 14 / Galaxy S22 / iPad mini.
- 다크 모드 양 테마에서 위 동선 점검.
- iOS Safari 의 100vh 이슈 (주소창 토글 시) — `dvh` (dynamic viewport) 사용 권장.

### 9.3 회귀 체크리스트
- [ ] 가로 스크롤 0건 (`/`, `/articles/[id]`, `/stocks/[code]`, `/analysis`, `/blog`, `/blog/[trace_id]`, `/me/*`).
- [ ] BottomNav 라벨 가독.
- [ ] `/analysis` 모바일에서 차트 + 뉴스 모두 의미 있게 접근 가능.
- [ ] `AgentTraceTable` 모바일에서 카드로 표시.
- [ ] 모든 폼 input 모바일 키보드와 충돌 없음 (zoom-in 방지 — input 폰트 ≥ 16px 권장 iOS Safari).

---

## 10. 리스크 & 완화

| 리스크 | 완화 |
|---|---|
| 차트 라이브러리(lightweight-charts) 의 모바일 동작 차이 | 컨테이너 ResizeObserver 가 이미 적용되어 있음 ([`CandlestickChart.tsx:46`](../../frontend/src/features/stocks/components/CandlestickChart.tsx)). 모바일 높이만 별도 조정. |
| SVG `viewBox` 전환 시 좌표 계산 코드 광범위 수정 | 기존 W/H 상수를 `viewBox` 에 그대로 사용 → 내부 좌표 계산은 유지. 컨테이너만 `w-full h-auto` 변경 → 최소 변경. |
| `Sheet` 패턴으로 변경 시 데스크톱 사용자 UX 회귀 | `md:hidden` / `hidden md:block` 분기로 데스크톱은 기존 레이아웃 유지. |
| iOS Safari 의 동적 viewport (100vh 의 주소창 점프) | `dvh` 단위 사용, fixed BottomNav 는 safe-area inset 으로 처리. |
| 어드민 페이지 모바일 미지원에 대한 운영자 불만 | A-1 안내 배너로 의도 명시, 추후 별도 PRD 로 P1 승격 검토. |

---

## 11. Out of Scope

- PWA (manifest, service worker, install prompt).
- 모바일 푸시 알림.
- 오프라인 캐시 / 백그라운드 동기화.
- 다국어 (i18n) 모바일 폰트 최적화.
- 모바일 전용 신규 기능 (제스처, 햅틱 등).
- 어드민 대시보드의 P1 수준 모바일화.
- 차트 라이브러리 교체 (현재 lightweight-charts 유지).

---

## 부록 A. 모범 사례 코드 — TrendingClustersSection 패턴

[`TrendingClustersSection.tsx:119-127`](../../frontend/src/features/clusters/components/TrendingClustersSection.tsx) 의 분기 패턴을 본 PRD 의 표준으로 채택:

```tsx
{/* 모바일: 가로 스크롤 카드 */}
<div className="-mx-4 flex gap-3 overflow-x-auto px-4 pb-1 sm:hidden">
  {items.map(...)}
</div>

{/* 데스크톱: 그리드 */}
<div className="hidden sm:grid sm:grid-cols-2 lg:grid-cols-3 sm:gap-4">
  {items.map(...)}
</div>
```

장점:
- 모바일/데스크톱 의도가 코드에서 분명히 분리됨.
- 모바일 한정 최적화(`-mx-4` edge-bleed, `w-[72vw]` 카드 폭)를 데스크톱에 영향 없이 적용 가능.
- 테스트 시 각 분기를 독립적으로 검증 가능.

---

## 부록 B. 참고 자료

- WCAG 2.5.5 Target Size (Enhanced) — 최소 44×44 CSS 픽셀.
- iOS Human Interface Guidelines — Layout, Adaptivity and Layout.
- Material Design — Touch targets (48dp 권장).
- Next.js 14 — [`viewport` Metadata API](https://nextjs.org/docs/app/api-reference/functions/generate-viewport).
- Tailwind v4 — [Responsive design](https://tailwindcss.com/docs/responsive-design).
