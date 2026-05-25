# 📋 PRD: F1+F2 디자인 구현 + Agent 블로그를 Why Moved? 메인 네비로 승격

**버전**: v1.0
**작성일**: 2026-05-26
**작성자**: Product (Claude Design 핸드오프 `wm_F1_F2_index.html` + agent-wallet M1~M7.5를 Why Moved? 메인 네비 위에 통합)
**상태**: Integration Plan (Stage 1 백로그)

**기반 문서 (반드시 함께 읽을 것)**:
- 디자인 산출물: Claude Design 핸드오프 v2 — `telenews-design-system/project/preview/wm_F1_F2_index.html` + 28개 시안 (F1 silent × 4패턴 × 3채널, F2 morning × 4채널, settings 2종, 신규 라벨 토큰 4종)
- 디자인 브리프: [`20260525-f1-f2-wow-design-brief-for-claude-design.md`](./20260525-f1-f2-wow-design-brief-for-claude-design.md) — 본 시안의 PO 의도
- 통합 PRD: [`20260525-wow-moments-integration-prd.md`](./20260525-wow-moments-integration-prd.md) — F1~F4 통합 설계 + Flyway V41~V46
- Agent PRD: [`20260523-autonomous-agent-wallet-prd.md`](./20260523-autonomous-agent-wallet-prd.md) — agent-wallet M1~M8
- 운영 규칙: [`/CLAUDE.md`](../../CLAUDE.md) — 비공개 데모, SEO 차단 (본 PRD가 *위배하지 않도록* 명시)

---

## 한 줄 요약

> **F1+F2 디자인 28개 시안을 production 코드로 옮기는 것**이 첫 번째 트랙. **레거시 AI 블로그(`/app/(admin)/blog/`)를 `(admin)` 레이아웃 바깥으로 끌어내 Why Moved? 메인 네비의 정식 항목**으로 승격하고, **agent-wallet의 자율 tick 루프가 *Why Moved? 브리프와 연결되는 분석글*을 계속 생성**해 watchlist 종목의 브리프 옆에 노출시키는 것이 두 번째 트랙.

비공개 데모 정책(CLAUDE.md)은 그대로 유지 — 본 PRD는 *콘텐츠와 라우트 구조만 준비*하며 production 공개 전환은 별도 의사결정으로 남긴다.

---

## 목차

1. [컨텍스트 — 두 갈래 요청의 분리](#1-컨텍스트--두-갈래-요청의-분리)
2. [기존 자산 확정 (검증된 위치)](#2-기존-자산-확정-검증된-위치)
3. [Part A — F1+F2 디자인 구현 (28 시안 → 코드)](#3-part-a--f1f2-디자인-구현-28-시안--코드)
4. [Part B — 블로그를 admin → 메인 네비로 승격](#4-part-b--블로그를-admin--메인-네비로-승격)
5. [Part C — Agent 자율 루프와 블로그의 결합](#5-part-c--agent-자율-루프와-블로그의-결합)
6. [Part D — Agent 블로그가 Why Moved? 브리프에 등장하는 방식](#6-part-d--agent-블로그가-why-moved-브리프에-등장하는-방식)
7. [데이터 모델 변경](#7-데이터-모델-변경)
8. [API 명세 (신규/변경)](#8-api-명세-신규변경)
9. [프론트엔드 라우트·컴포넌트 변경 매트릭스](#9-프론트엔드-라우트컴포넌트-변경-매트릭스)
10. [Agent 측 변경 — tick loop의 Why-Moved 연결](#10-agent-측-변경--tick-loop의-why-moved-연결)
11. [비공개 데모 정책과의 정합](#11-비공개-데모-정책과의-정합)
12. [로드맵 — Sprint 단위 8주](#12-로드맵--sprint-단위-8주)
13. [성공 지표](#13-성공-지표)
14. [리스크와 완화](#14-리스크와-완화)
15. [Open Questions](#15-open-questions)
16. [검증 체크리스트](#16-검증-체크리스트)
17. [변경 이력](#17-변경-이력)

---

## 1. 컨텍스트 — 두 갈래 요청의 분리

사용자가 던진 한 메시지에는 *겉으로는 하나*지만 *실제로는 분리해야 하는 두 트랙*이 있다. PRD는 둘을 명확히 분리한다.

### 1.1 트랙 A — "F1+F2 디자인을 구현해라"

- 디자인 핸드오프 v2가 28개 시안을 production-grade 수준으로 만들어옴
- 디자인 브리프 `20260525-f1-f2-wow-design-brief-for-claude-design.md`와 통합 PRD `20260525-wow-moments-integration-prd.md` §5·§6에 *무엇을 만들지*는 이미 정의됨
- 이 PRD에서 추가하는 건: 각 시안 → 실제 컴포넌트 파일 1:1 매핑, 데이터 fetcher, Sprint 단위 작업 분해

### 1.2 트랙 B — "블로그를 Why Moved? 메인 네비에 추가하고 agent로 운영해라"

사용자의 표현: *"why moved가 메인페이지가 되었으니 네비게이터에 기존 레거시인 AI 블로그 기능이 고객들을 유인할 수 있는 페이지로 추가되었으면 좋겠어. 기능도 @agent를 포함해서 작업되었으면 좋겠고."*

**해석된 요구사항**:
1. 현재 블로그는 `frontend/src/app/(admin)/blog/page.tsx`에 있어 *admin 레이아웃 안에서만 열림*. Sidebar 하단에 `/blog` 링크가 있지만 클릭하면 admin 영역으로 점프하는 어색한 동작.
2. 이 페이지를 *공개 영역*(Why Moved? 메인 네비)으로 끌어올린다.
3. agent-wallet(`/Users/junyongsub/Snu_gra/agent`)이 *지속적으로 돌면서* 블로그 글을 생성한다.
4. 그 글들이 Why Moved? 브리프 옆/안에 *연결되어 노출*된다.
5. **/goal**: agent가 자율적으로 (a) 레거시 테마에 맞는 주제를 탐색하고 (b) 글을 쓰고 (c) 글이 Why Moved?에서 보이고 (d) agent가 계속 돌면서 개선되는 *지속 발전 루프*.

### 1.3 두 트랙의 교차점

- F1 brief (Silent Move)·F2 brief (Morning Signal) 옆에 *agent가 쓴 관련 분석글 1개*가 카드로 붙는다 — 트랙 A의 출력이 트랙 B의 노출 표면이 된다.
- agent의 `cluster_id` ↔ Why Moved? brief의 `cluster_id` 매칭으로 자연 연결 (둘 다 backend `article_clusters` 테이블의 같은 cluster를 참조).
- 두 트랙이 동시에 가도 충돌 없음 — 트랙 A는 시안 → React, 트랙 B는 라우트 이동 + agent API 확장.

---

## 2. 기존 자산 확정 (검증된 위치)

이 PRD의 *모든 매핑은 실제 파일이 있는지 검증된 사실*만 사용한다.

### 2.1 Frontend (Next.js, `com.openclaw.news` 아님 — package: 없음, app router)

| 자산 | 위치 | 상태 |
|---|---|---|
| Why Moved? 라우트 | `/src/app/why-moved/{page.tsx,b/,onboarding/,preview/}` | ✅ |
| Why Moved? 컴포넌트 | `/src/features/why-moved/components/{BriefMessage,CauseChips,ImpactChip,TelegramBubble,WebCard,ShareCard,LandingHero,OnboardingFlow}.tsx` | ✅ |
| Why Moved? 데이터 | `/src/features/why-moved/data/briefs.ts` | ✅ (mock 4종 A/B/C/D) |
| **블로그 페이지** | `/src/app/(admin)/blog/page.tsx`, `/src/app/(admin)/blog/[trace_id]/page.tsx`, `/src/app/(admin)/blog/[trace_id]/BlogPostDetailClient.tsx`, `/src/app/(admin)/blog/layout.tsx` | ✅ **admin 레이아웃 안에 잘못 위치** |
| 블로그 API 프록시 | `/src/app/api/blog/posts/route.ts`, `/src/app/api/blog/posts/[trace_id]/route.ts` — agent-serve(:8089)로 fetch | ✅ |
| 블로그 컴포넌트 | `/src/features/blog/components/{BlogPostCard,SimpleMarkdown}.tsx`, `/src/features/blog/hooks/useBlog.ts`, `/src/features/blog/api/blogApi.ts` | ✅ |
| 블로그 도메인 타입 | `/src/entities/blog.ts` — `BlogPostSummary`, `BlogPost`, `BlogListResponse`, `IMPACT_LABEL`, `IMPACT_COLOR` | ✅ |
| 블로그 서버 사이드 fetcher | `/src/lib/blogServerFetcher.ts` | ✅ |
| Sidebar | `/src/shared/components/layout/Sidebar.tsx` — *하단에 `/blog` Link가 이미 존재* (LN 73~80) | ✅ **이미 표면화됨, 라우트만 옮기면 됨** |

### 2.2 Backend (Kotlin/Spring, package `com.telenews`)

| 자산 | 위치 | 상태 |
|---|---|---|
| Watchlist 도메인 | `/backend/src/main/kotlin/com/telenews/domain/user/UserWatchlist.kt`, 테이블 `user_watchlists` (V15) | ✅ |
| 스케줄러 | `/backend/src/main/kotlin/com/telenews/infrastructure/scheduler/ScrapingScheduler.kt` — 14개 @Scheduled cron | ✅ |
| DART 수집 | `application/disclosure/usecase/CollectDartDisclosuresUseCase.kt`, 10분 cron | ✅ |
| RSS 수집 + bge-m3 클러스터링 | `application/scraper/.../RssCollectionJobService.kt`, `AssignArticleToClusterUseCase.kt` | ✅ |
| Stock 분봉 | 테이블 `stock_intraday_prices` (V33) — sparse, lazy fetch만 | ◐ 분봉 강화 필요 (F1 의존) |
| Telegram 발신 | `infrastructure/telegram/TelegramBotAdapter.kt` — **인바운드 스크래핑만** (sendMessage 없음) | ❌ |
| Email 인프라 | — | ❌ |
| `daily_briefings` 테이블 | V17 스키마만, 서비스 레이어 없음 | ◐ |

### 2.3 Agent (Python, `agent_wallet` 패키지)

| 자산 | 위치 | 상태 |
|---|---|---|
| FastAPI 서버 | `/agent/src/agent_wallet/api/server.py` — `agent-serve` :8089 | ✅ M1~M7.5 |
| 공개 블로그 엔드포인트 | `GET /api/agent/blog/posts?limit&offset`, `GET /api/agent/blog/posts/{trace_id}` (LN 198~) | ✅ 인증 없음, 누구나 접근 |
| Tick loop | `observe → filter → think → draft → review → act` (M2~M5 완료) | ✅ |
| SQLite | `agent_traces`, `agent_trace_steps`, `agent_state`, `agent_wallet_ledger` (4 테이블) | ✅ |
| LanceDB | `few_shots` (벡터 + SQL, embed_dim=1024) — *의미 회상*으로 글 품질 학습 | ✅ |
| Publisher | Mirror facade(M7) + X Thread(M7.5) + Telegram(M7.5) | ✅ |
| Wallet | M6 완료 — `agent-wallet-info`, `agent-wallet-send`, `agent-tip-listener` | ✅ |
| **M8 learn** | reward 24h 집계 + few-shot 자동 진입 | ⏳ |
| **Cluster 입력** | agent가 `cluster_id`, `cluster_category`, `disclosure_type`, `impact_direction`, `angle`을 trace에 기록 — *backend cluster와 매칭 가능* | ✅ |

### 2.4 두 PRD의 *교차점에서 확정된 사실*

- agent가 발행하는 글 1개 = `agent_traces.trace_id` 1행 = SQLite에 저장 + 노출은 frontend가 agent-serve(:8089)로 fetch
- agent는 `cluster_id`를 trace에 *이미* 기록하고 있음 — backend의 `article_clusters.id`와 *같은 값*이어야 자연 join 가능. **이게 본 PRD의 핵심 정합성 포인트**.
- backend는 cluster 단위로 trending 점수·brief를 관리. agent는 cluster 단위로 글을 씀. → *글이 brief 옆에 자연 매칭됨*.

---

## 3. Part A — F1+F2 디자인 구현 (28 시안 → 코드)

디자인 핸드오프 v2가 만든 28개 시안을 production React 컴포넌트로 옮긴다. 통합 PRD `20260525-wow-moments-integration-prd.md` §5·§6은 *왜·무엇*을 정의했고, 본 섹션은 *어디에·어떻게*를 결정한다.

### 3.1 디자인 → 컴포넌트 1:1 매핑

**F2 Morning Signal — 7 시안**

| 시안 | 컴포넌트 (신규 / 확장) | 위치 |
|---|---|---|
| `wm_F2_morning_tg_light.html` / `*_dark.html` | `MorningSignalMessage` (BriefMessage variant) | `/src/features/why-moved/components/MorningSignalMessage.tsx` |
| `wm_F2_morning_em_light.html` / `*_dark.html` | `MorningSignalEmail` (서버 사이드 렌더, 인라인 스타일) | `/src/features/notifications/email/MorningSignalEmail.tsx` |
| `wm_F2_morning_web.html` | `DailyDigestPage` | `/src/app/me/daily-digest/page.tsx` (신규 라우트) |
| `wm_F2_settings_light.html` / `*_dark.html` | `NotificationSettingsForm` | `/src/app/me/settings/page.tsx` (신규) + `/src/features/settings/components/NotificationSettingsForm.tsx` |

**F1 Silent Move — 13 시안**

| 시안 | 컴포넌트 |
|---|---|
| `wm_F1_silent_s{1..4}_tg_{light,dark}.html` (8개) | `SilentMoveMessage` + `pattern` prop = `S1`/`S2`/`S3`/`S4` |
| `wm_F1_silent_s1_em_{light,dark}.html` (2개) | `SilentMoveEmail` |
| `wm_F1_silent_s{1..4}_web.html` (4개) | `SilentMoveDetail` 페이지 — 패턴별 시각화 |
| `wm_F1_brief_inline_tail.html` | `BriefMessage`에 `silentTail` prop 추가 (1줄 alert) |

**신규 라벨 / 카탈리스트 컴포넌트 — 5종**

| 항목 | 컴포넌트 |
|---|---|
| `📡 Silent Move` 칩 | `CauseChips`에 추가 (tone `steel`) |
| `🌅 Morning Signal` 칩 | 동일 (`steel`) |
| `🔍 관찰` 칩 (점선 처리) | `ImpactChip` variant `observation` 추가 |
| `🎯 오늘의 주의` daution 박스 | `DautionBox` 신규 컴포넌트 |
| `S1~S4` 패턴 미니 칩 | `PatternMicroChip` 신규 (tone `gray`, size `xs`) |

**카테고리 컬러 바 (3 catalysts 좌측 2px)**

| 카테고리 | 토큰 | 사용처 |
|---|---|---|
| `미국시장 동조` | `pos` 청록 `oklch(0.55 0.10 178)` | F2 morning 카탈리스트 #1 위치 |
| `실적/공시 예정` | `warn` 황색 `oklch(0.72 0.13 85)` | F2 #2 |
| `어제 trigger 잔여` | `cold` 청 `oklch(0.62 0.07 245)` | F2 #3 |

### 3.2 컴포넌트 인터페이스 (변경 / 확장)

#### BriefMessage 확장

```tsx
// /src/features/why-moved/components/BriefMessage.tsx
type BriefVariant = 'why-moved' | 'silent' | 'morning' | 'diary-daily' | 'diary-weekly';
type ChannelMode = 'plain' | 'tg' | 'web';

interface BriefMessageProps {
  brief: BriefData;
  channel: ChannelMode;
  variant?: BriefVariant;           // 신규
  thesisImpact?: ThesisImpactSummary;  // F3 (다음 sprint)
  silentTail?: SilentTailNote;      // 신규 — F1 inline 변종
  relatedBlogPost?: BlogPostSummary; // 신규 — 트랙 B 교차점
}
```

#### SilentMoveMessage (신규)

```tsx
// /src/features/why-moved/components/SilentMoveMessage.tsx
interface SilentMoveData {
  id: string;
  ticker: { code: string; name: string };
  pattern: 'S1_PEER' | 'S2_NEWS_MUTE' | 'S3_VOLUME_ONLY' | 'S4_ETF';
  patternLabel: string;
  headline: string;     // "왜 안 움직였지?"
  sub: string;          // "peer는 +3.8%, 삼전 +0.2%로 비동조 감지"
  observations: string[]; // 5줄 이내
  chips: string[];        // 액션 칩
  peers?: Array<{ code: string; name: string; ret: number }>;  // S1만
  newsTones?: { positive: number; negative: number; neutral: number }; // S2만
  spark?: { price: number[]; volume: number[] };  // S3만
  etf?: { code: string; ret: number };  // S4만
  self: { ret: number; vol_ratio?: number };
}

interface SilentMoveMessageProps {
  data: SilentMoveData;
  channel: ChannelMode;
}
```

#### MorningSignalMessage (신규)

```tsx
// /src/features/why-moved/components/MorningSignalMessage.tsx
interface MorningData {
  date: string;          // 2026-05-25
  weekday: string;       // 월
  display: string;       // "5월 25일 (월)"
  topCatalysts: Array<{
    order: 1 | 2 | 3;
    category: '미국시장 동조' | '실적/공시 예정' | '어제 trigger 잔여' | string;
    title: string;
    summary: string;
    tone: 'pos' | 'warn' | 'cold';
  }>;
  dautionOfTheDay: string;
  sentAt: string;        // "08:30"
  reviewedAt?: string;
  watchlistSize: number;
}
```

### 3.3 시안 → 디자인 토큰 매핑 (`globals.css` 추가)

```css
/* /src/app/globals.css 끝에 추가 */
:root {
  --chip-steel: oklch(0.46 0.04 235);          /* Silent / Morning */
  --chip-steel-bg: oklch(0.97 0.01 235);
  --chip-warn: oklch(0.72 0.13 85);            /* daution */
  --chip-warn-bg: oklch(0.97 0.04 85);
  --chip-obs: oklch(0.65 0 0);                 /* 관찰 */
  --chip-obs-bg: oklch(0.96 0 0);
  --catalyst-pos: oklch(0.55 0.10 178);
  --catalyst-warn: oklch(0.72 0.13 85);
  --catalyst-cold: oklch(0.62 0.07 245);
}
.dark {
  --chip-steel-bg: oklch(0.27 0.04 235);
  --chip-warn-bg: oklch(0.27 0.05 85);
  --chip-obs-bg: oklch(0.20 0 0);
}
```

신규 토큰 6개만 추가, 기존 색·라디우스·spacing은 *건드리지 않는다* (디자인 캐논 P5).

### 3.4 백엔드 데이터 fetcher

F1·F2는 backend `daily_briefings` 테이블의 `briefing_type='SILENT_MOVE'` / `briefing_type='MORNING_SIGNAL'` row를 읽는다. 통합 PRD V46 마이그레이션 적용 전까지는 *mock 데이터*로 시안 검증:

```ts
// /src/features/why-moved/data/silentMoves.ts (mock, M2까지)
export const SILENT_SAMPLES: Record<string, SilentMoveData> = {
  S1: { /* 삼전 peer 비동조 */ },
  S2: { /* 현대차 뉴스 무반응 */ },
  S3: { /* HLB 거래량만 */ },
  S4: { /* LG엔솔 ETF 이격 */ },
};

// /src/features/why-moved/data/morning.ts
export const MORNING_SAMPLE: MorningData = { /* 디자인 브리프 §9.1 yaml 그대로 */ };
```

M3에서 backend API(`GET /api/v1/briefings?type=MORNING_SIGNAL`)로 교체. 그 전까지는 mock으로 *시각 검증 + 컴포넌트 안정화*만.

---

## 4. Part B — 블로그를 admin → 메인 네비로 승격

### 4.1 현재 상태 (검증된 사실)

- 파일 `/src/app/(admin)/blog/page.tsx`는 *내용은 공개적*이지만 `(admin)` 라우트 그룹 안에 있어 admin 레이아웃이 감싼다 (`/src/app/(admin)/blog/layout.tsx`).
- `/src/shared/components/layout/Sidebar.tsx`의 LN 73~80에 `<Link href="/blog">` 가 *이미 존재* — 메인 네비에서 보이지만 클릭 시 admin 레이아웃으로 점프 (좌측 admin 사이드바, 상단 admin 헤더 등 *공개 사용자에게 어색한 UI*).
- agent-serve는 누구나 접근 가능 (`/api/agent/blog/posts` 인증 없음 — server.py LN 198 주석 확인).

### 4.2 변경 — 두 옵션 비교 후 결정

| 옵션 | 변경 | 장점 | 단점 |
|---|---|---|---|
| **A** | `/src/app/(admin)/blog/*` → `/src/app/blog/*` 이동 (admin 폴더 밖) | 라우트 그룹 변경만, URL 유지 | layout 별도 필요 |
| B | 새 라우트 `/src/app/why-moved/insights/*` 만들고 기존 `(admin)/blog` 유지 | 의미 명확 ("Why Moved? Insights") | URL 변경, 마이그레이션 |
| C | `/blog`를 메인 layout 안에서 *재라우팅* (rewrite) | 변경 최소 | next.js rewrite 복잡, debug 어려움 |

**결정: A + URL 별칭** — `/src/app/blog/*`로 이동 + `next.config.ts`에 `redirects()` 추가로 `/(admin)/blog/*` 잔재 차단.

또한 사용자가 표현한 의도("Why Moved? 메인 네비")를 반영해 **사이드바 진입점 라벨**도 변경:

```tsx
// /src/shared/components/layout/Sidebar.tsx (변경)
<Link href="/blog" className="...">
  <Newspaper className="h-4 w-4" />
  AI 분석 리포트     {/* "AI 블로그"에서 변경 */}
</Link>
```

### 4.3 새 페이지 구조 (Why Moved? 톤 일치)

블로그 페이지는 admin look에서 *Why Moved? Trustworthy & Calm 톤*으로 리디자인:

- 헤더: `📡 AI 분석 리포트` (브랜드 일관) + 부제 "에이전트가 매일 공시·시장 데이터를 분석해 직접 발행한 글입니다."
- 카드 그리드: 기존 `BlogPostCard` 유지하되 *Why Moved?의 BriefMessage와 시각 위계 동일*하게 (chip 톤, 라디우스 14px, 1px hairline)
- 광고 슬롯(`CoupangSlot`, `AdSenseSlot`): **비공개 데모 정책상 모두 제거** (§11 참조)
- 면책 고지: 페이지 푸터에 "본 글은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다." 고정

### 4.4 사이드바 추가 항목 (메인 네비 재편)

| 위치 | 라벨 | 경로 | 변경 |
|---|---|---|---|
| 상단 | 전체 뉴스 (`전체 뉴스`) | `/` | 유지 |
| 상단 | 카테고리 13종 | `/` (필터) | 유지 |
| 하단 그룹 | **AI 분석 리포트** | `/blog` | **승격 — 메인 네비 1순위로 부각** |
| 하단 그룹 | Why Moved? | `/why-moved` | 유지 |
| 하단 그룹 | 종목 분석 | `/analysis` | 유지 |
| 하단 그룹 | 종목 | `/stocks` | 유지 |

**시각 차이**: AI 분석 리포트 항목 옆에 *🤖 라이브* 배지 (agent가 24시간 이내 새 글을 발행했으면 표시). 호버 시 툴팁: "에이전트가 자동으로 매일 분석글을 발행합니다."

### 4.5 모바일 사이드바 (Sheet)

기존 모바일 시트 그대로. 단 *상단에 가장 보이는 위치*에 AI 분석 리포트를 배치 (Sheet 안 첫 항목 다음).

---

## 5. Part C — Agent 자율 루프와 블로그의 결합

> **/goal (사용자 원문)**: agent가 스스로 블로그를 legacy 테마에 맞춰 탐색하고 글을 작성하는데 그 글들이 why-moved에서 보이면서 에이전트가 계속 돌면서 개발되는 게 중요하지.

이 goal을 4가지 핵심 루프로 분해한다.

### 5.1 Loop 1 — Agent의 자율 글쓰기 (이미 작동 중, 보강만)

agent-wallet M5까지 *이미 작동*. tick → observe → filter → think → draft → review → act → trace 저장. 본 PRD에서 추가하는 건:

**legacy 테마 keyword pinning** — agent가 글의 주제를 고를 때 *레거시 13개 카테고리* (`STOCK`, `ECONOMY`, `CRYPTO`, `FOREX`, `REAL_ESTATE`, `TECH`, `STARTUP`, `POLITICS`, `GLOBAL`, `SPORTS`, `ENTERTAINMENT`, `SOCIETY`, `OTHERS`) 안에서 *카테고리 다양성*을 유지하도록 `filter` 단계 룰 추가:

```python
# /agent/src/agent_wallet/agent/filter.py (확장)
def diversify_by_category(candidates: list[Cluster], recent_traces: list[Trace]) -> list[Cluster]:
    """최근 7일간 같은 카테고리 글이 3편 이상이면 그 카테고리 candidate 점수 -0.5"""
    cat_count = Counter(t.cluster_category for t in recent_traces if t.outcome == "PUBLISHED")
    for c in candidates:
        if cat_count.get(c.category, 0) >= 3:
            c.score -= 0.5
    return sorted(candidates, key=lambda c: c.score, reverse=True)
```

이게 *"legacy 테마에 맞춰 탐색한다"*의 코드 형태. 카테고리 13종을 골고루 돌면서 글을 쓰게 됨.

### 5.2 Loop 2 — Agent 글 ↔ Why Moved? cluster 매칭

agent의 `agent_traces`에는 `cluster_id`가 *이미* 기록됨 (test fixture에서 확인 — `cluster_id INT`). 이 ID는 *backend의 `article_clusters.id`와 동일한 값*이어야 한다. **이 정합성을 강제하는 게 본 트랙의 가장 중요한 단일 결정**.

#### 5.2.1 검증 (M8 진입 전 1회)

```sql
-- agent SQLite와 backend Postgres의 cluster_id 정합 점검
-- agent SQLite
SELECT DISTINCT cluster_id FROM agent_traces WHERE outcome = 'PUBLISHED';
-- backend Postgres  
SELECT id FROM article_clusters WHERE id IN (...);
-- 두 결과의 교집합이 ≥ 80% 이어야 OK
```

agent의 `observe` 단계가 backend의 `article_clusters` 테이블을 fetch한다면 자동으로 일치. *현재 agent의 observe가 어디서 cluster를 가져오는지* — 점검 필요(§15 Open Question Q3).

#### 5.2.2 매칭 API

backend에 신규 엔드포인트 추가:

```
GET /api/v1/briefings/{briefingId}/related-blog-posts
  → backend daily_briefings.cluster_id를 읽고 
  → agent-serve(:8089)로 cluster_id 일치하는 blog post 조회 (서버 사이드)
  → 결과를 frontend에 전달
```

이게 *Why Moved? 브리프 옆에 agent 글이 카드로 붙는 자연 연결고리*.

### 5.3 Loop 3 — Agent 글이 Why Moved? 페이지에 등장

3 surface에서 agent 글이 *유기적으로* 등장:

| Surface | 등장 방식 |
|---|---|
| `/why-moved` 랜딩 페이지 | hero 아래 새 섹션: "🤖 AI가 쓴 최근 분석" — agent 최신 글 3개 카드 그리드 |
| `/why-moved/b/[id]` 브리프 상세 | 본문 아래: "이 종목 / 클러스터에 대한 AI 분석" — 같은 cluster_id의 agent 글 1~2개 카드 |
| `/me/daily-digest` (F2) | morning brief 본문 아래: "오늘 다룬 주제의 AI 분석" — top3 catalyst 각각 cluster_id 매칭 글 1개 |
| (별도) `/blog` 메인 | 모든 agent 글 카탈로그 — Part B |

이 3 surface 모두 *같은 컴포넌트* `RelatedBlogPostCard`를 사용 (재사용성).

### 5.4 Loop 4 — Agent의 지속 발전 (M8 learn 반영)

agent PRD M8(learn) — 24h reward 집계 + few-shot 자동 진입. 사용자의 *"agent가 계속 돌면서 개발되는 게 중요하지"*는 M8의 자동화를 확장하는 것:

| 신호 | Agent 학습에 반영 |
|---|---|
| Frontend `RelatedBlogPostCard` 클릭률 (UTM 트래킹) | agent가 *어떤 cluster_id의 글이 viral*인지 학습 → 그 카테고리 점수 가중치 |
| 글 발행 후 24h 안에 같은 cluster brief가 추가 발동 | *cluster 활성도* 신호 — agent가 추가 글 작성 |
| Mirror·X·Telegram reward (M8 PRD) | onchain reward 누적 → few-shot 자동 진입 |
| 운영자 👎 / 🚩 | 즉시 negative few-shot (LanceDB `few_shots` 테이블) |
| **신규**: Why Moved? 브리프에 *thesis_impact*가 붙은 경우 (F3 진행 시) | thesis 강화 사건과 agent 글 cluster가 같으면 → *user thesis와 정합*한 글 — bonus reward |

learn loop의 출력: agent가 *시간이 지날수록 더 잘 쓰는* 자기 진화. 본 PRD에서는 *signal 채널 추가*만 명시, 실제 알고리즘은 agent PRD M8 자체에 위임.

### 5.5 데몬 모드 — agent가 *계속 돈다*

현재 agent는 `agent-tick`을 *외부 cron*이 호출해야 1회 실행. 본 PRD에서는 두 가지 옵션 중 하나로 *지속 실행*:

| 옵션 | 방법 | 장단 |
|---|---|---|
| **D1** | systemd timer (또는 crontab) — 10분마다 `agent-tick` | 가장 단순, 운영자 친화 |
| D2 | `agent-serve` 안에 background scheduler (APScheduler) — 외부 의존 없음 | API 서버에 부담, 분리 안 됨 |
| D3 | k8s CronJob | 인프라 과대 |

**결정: D1** — 운영 서버에 `/etc/systemd/system/agent-tick.timer` 추가 (10분 간격). agent 운영자가 직접 관리. 향후 Stage 3 production 진입 시 D3로 격상.

agent-serve(:8089)는 별도 systemd unit. 둘은 *데몬*과 *API*로 분리.

---

## 6. Part D — Agent 블로그가 Why Moved? 브리프에 등장하는 방식

§5.3의 3 surface 각각의 디자인·동작.

### 6.1 Surface 1 — `/why-moved` 랜딩 hero 아래

기존 `LandingHero` 컴포넌트 다음에 새 섹션 `LatestAiInsights` 추가:

```tsx
// /src/app/why-moved/page.tsx
<LandingHero variant="A" />
<LatestAiInsights limit={3} />   {/* 신규 */}
<TrustBadgeStrip />
<BeforeAfterComparison />
<CtaSection />
```

`LatestAiInsights`:
- 헤더: "🤖 AI가 쓴 최근 분석" + 부제 "에이전트가 매일 공시·시장을 분석해 발행합니다."
- `useBlogList(3, 0)` (기존 hook 재사용)
- 카드 3개 — `RelatedBlogPostCard` (BriefMessage와 시각 위계 동일)
- 푸터: `[모두 보기 →]` 버튼 → `/blog`

`/why-moved` 자체는 *Why Moved? 마케팅 페이지*이지만 이 섹션을 통해 *agent 글이 곧 product*임을 보여줌 — 사용자가 가입 안 해도 콘텐츠 가치 즉시 확인.

### 6.2 Surface 2 — `/why-moved/b/[id]` 브리프 상세 안

각 brief 상세 페이지 본문 끝에 *같은 cluster_id의 agent 글*을 1~2개 카드로:

```tsx
// /src/app/why-moved/b/[id]/page.tsx
<WebCard brief={brief} />
<ShareCardPreview brief={brief} />
{relatedBlogPosts.length > 0 && (
  <RelatedAiInsights briefId={brief.id} clusterId={brief.clusterId} />
)}
```

`RelatedAiInsights`:
- 헤더: "이 종목 / 이슈에 대한 AI 심층 분석"
- 본문: 같은 cluster_id로 매칭된 agent 글 1~2개 (오래된 글은 disclaimer 표시)
- 호버 시 *agent가 이 글을 *얼마나 자주 업데이트하는지* 1줄 안내 ("M8 learn 결과 이 cluster는 주 1.2회 업데이트됨")

### 6.3 Surface 3 — `/me/daily-digest` (F2) 안

morning brief 본문 아래:

```tsx
// /src/app/me/daily-digest/page.tsx
<MorningSignalMessage data={morning} channel="web" />
<MorningCatalystInsights catalysts={morning.topCatalysts} />   {/* 신규 */}
```

`MorningCatalystInsights`:
- top3 catalyst 각각의 cluster_id로 backend에 query
- 매칭되는 agent 글 1개씩 — 3개 카드 row
- 사용자가 아침에 *catalyst 한 줄 + agent 심층 분석 1편* 함께 읽을 수 있음 — *daily ritual + viral 콘텐츠*의 결합

### 6.4 카드 컴포넌트 — RelatedBlogPostCard (신규)

3 surface 공통:

```tsx
interface RelatedBlogPostCardProps {
  post: BlogPostSummary;
  size?: 'sm' | 'md';
  surface?: 'landing' | 'brief-detail' | 'morning-digest';
}
```

시각:
- 14px radius, 1px hairline (Why Moved? 캐논)
- 헤더 칩: `🤖 AI` (steel tone) + `{category}` (gray tone)
- 본문: `content_excerpt` 100자 이내 + `disclosure_type` mini chip
- 푸터: 발행일 + agent trace 링크 (admin only)
- 호버: `hover:shadow-md hover:-translate-y-0.5` (캐논)

### 6.5 UTM 트래킹 (Loop 4의 입력)

3 surface 모두 카드 클릭 시 UTM 부여:
- `utm_source=why-moved&utm_medium=landing_insights`
- `utm_source=why-moved&utm_medium=brief_related`
- `utm_source=why-moved&utm_medium=morning_catalyst`

이게 agent의 learn loop에 *어떤 surface가 viral한가* 신호를 제공.

---

## 7. 데이터 모델 변경

### 7.1 Backend (Flyway V47 — 통합 PRD V41~V46 다음)

```sql
-- V47__add_briefing_cluster_link.sql
-- Briefing이 어느 cluster_id를 다루는지 명시 (agent 글과 매칭용)
ALTER TABLE daily_briefings
  ADD COLUMN cluster_id BIGINT REFERENCES article_clusters(id),
  ADD COLUMN related_blog_trace_ids JSONB DEFAULT '[]'::JSONB;
-- agent trace_id는 string이므로 JSONB로 보관 (외부 시스템 ID, FK 불가)

CREATE INDEX idx_briefings_cluster ON daily_briefings(cluster_id);
```

### 7.2 Agent SQLite (변경 없음)

agent의 `agent_traces.cluster_id`는 *이미* 존재. backend cluster_id와 동일 값이라는 *정합성 약속*만 명시. 스키마 변경 없음.

### 7.3 변경 없음 (확인된)

- `user_watchlists` (V15) — 그대로
- `article_clusters` (V22) — 그대로
- `stock_intraday_prices` (V33) — F1 강화 필요 (통합 PRD §6.4) — 별도 마이그레이션 아님

---

## 8. API 명세 (신규/변경)

### 8.1 Backend (Spring) 신규

| 메서드 | 경로 | 용도 | Part |
|---|---|---|---|
| GET | `/api/v1/briefings/{id}/related-blog-posts?limit=3` | brief의 cluster_id로 agent-serve에 query → blog post 반환 | D |
| GET | `/api/v1/clusters/{clusterId}/related-blog-posts?limit=3` | cluster_id 직접 매칭 | D |
| POST | `/api/v1/blog-posts/track-click` | UTM/referer 기록 → agent learn 신호 | C Loop 4 |
| GET | `/api/v1/blog-posts/recent?limit=3` | landing surface — agent 최신 글 프록시 | D Surface 1 |

### 8.2 Agent (FastAPI) 변경

| 메서드 | 경로 | 변경 |
|---|---|---|
| GET | `/api/agent/blog/posts` | 기존, *변경 없음* |
| GET | `/api/agent/blog/posts?cluster_id={id}&limit&offset` | **신규 쿼리 파라미터** — backend가 cluster_id로 query 가능 |
| GET | `/api/agent/blog/posts/recent-by-categories?categories=STOCK,TECH&limit=3` | **신규** — 카테고리 다양성 보장 (legacy 13종 중) |
| POST | `/api/agent/learn/click-signal` | **신규** (M8) — frontend UTM 클릭 → learn loop 입력 |

agent 서버 변경은 `/agent/src/agent_wallet/api/server.py`에 라우트 4개 추가. *각 라우트는 SQLite SELECT 1회* 수준의 가벼운 로직.

### 8.3 Frontend Route Handlers

| 경로 | 변경 |
|---|---|
| `/src/app/api/blog/posts/route.ts` | 그대로 |
| `/src/app/api/blog/posts/[trace_id]/route.ts` | 그대로 |
| `/src/app/api/blog/posts/by-cluster/[clusterId]/route.ts` | **신규** — agent-serve fanout |
| `/src/app/api/briefings/[id]/related-blog/route.ts` | **신규** — backend fanout |

---

## 9. 프론트엔드 라우트·컴포넌트 변경 매트릭스

### 9.1 라우트 이동·신규

| 경로 | 변경 종류 | 위치 |
|---|---|---|
| `/blog` | **이동** | `/src/app/(admin)/blog/page.tsx` → `/src/app/blog/page.tsx` |
| `/blog/[trace_id]` | **이동** | 동일 — admin 폴더 밖으로 |
| `/blog/layout.tsx` | **신규** | 메인 layout 적용 (Sidebar + Header) — admin layout 제거 |
| `/me/daily-digest` | **신규** | F2 Web |
| `/me/settings` | **신규** | F2 Settings |
| `/why-moved/b/silent-[code]` | **신규** | F1 Silent Move detail |
| 기존 `/(admin)/dashboard/blog-curation` 등 | 그대로 — 어드민 검수 큐는 admin layout 유지 |

### 9.2 컴포넌트 신규/확장

| 컴포넌트 | 파일 | 종류 | Part |
|---|---|---|---|
| `MorningSignalMessage` | `/src/features/why-moved/components/MorningSignalMessage.tsx` | 신규 | A |
| `SilentMoveMessage` | `/src/features/why-moved/components/SilentMoveMessage.tsx` | 신규 | A |
| `SilentMoveDetail` | `/src/features/why-moved/components/SilentMoveDetail.tsx` | 신규 | A |
| `DautionBox` | `/src/features/why-moved/components/DautionBox.tsx` | 신규 | A |
| `PatternMicroChip` | `/src/features/why-moved/components/PatternMicroChip.tsx` | 신규 | A |
| `CatalystRow` | `/src/features/why-moved/components/CatalystRow.tsx` | 신규 | A |
| `NotificationSettingsForm` | `/src/features/settings/components/NotificationSettingsForm.tsx` | 신규 | A |
| `BriefMessage` | 기존 | **확장** (variant, silentTail, relatedBlogPost props) | A·D |
| `CauseChips` | 기존 | **확장** (📡 / 🌅 신규 chip) | A |
| `ImpactChip` | 기존 | **확장** (🔍 관찰 dashed 칩) | A |
| `RelatedBlogPostCard` | `/src/features/blog/components/RelatedBlogPostCard.tsx` | 신규 | D |
| `LatestAiInsights` | `/src/features/why-moved/components/LatestAiInsights.tsx` | 신규 | D Surface 1 |
| `RelatedAiInsights` | `/src/features/why-moved/components/RelatedAiInsights.tsx` | 신규 | D Surface 2 |
| `MorningCatalystInsights` | `/src/features/why-moved/components/MorningCatalystInsights.tsx` | 신규 | D Surface 3 |
| `BlogPostCard` | 기존 | **재디자인** (Why Moved? 캐논 매칭) | B |
| `Sidebar` | 기존 | **변경** (라벨 "AI 분석 리포트" + 🤖 라이브 배지) | B |

### 9.3 Email 템플릿 (서버 사이드)

기존 React Email 또는 신규 도입 결정 필요:

| 컴포넌트 | 파일 | 비고 |
|---|---|---|
| `MorningSignalEmail` | `/src/features/notifications/email/MorningSignalEmail.tsx` | F2-E light/dark variant prop |
| `SilentMoveEmail` | `/src/features/notifications/email/SilentMoveEmail.tsx` | F1-E (S1 대표) |
| `EmailLayout` | `/src/features/notifications/email/EmailLayout.tsx` | 공통 헤더/푸터/구독 해지 |

발송 측은 backend Postmark adapter (통합 PRD §9.3) — 본 PRD에서는 *템플릿 컴포넌트만* 정의.

---

## 10. Agent 측 변경 — tick loop의 Why-Moved 연결

### 10.1 변경 파일 (Python)

| 파일 | 변경 |
|---|---|
| `/agent/src/agent_wallet/agent/filter.py` | `diversify_by_category` 함수 추가 (§5.1) — legacy 13 카테고리 다양성 룰 |
| `/agent/src/agent_wallet/api/server.py` | `?cluster_id=` 쿼리 파라미터 + `/recent-by-categories` + `/learn/click-signal` 라우트 추가 (§8.2) |
| `/agent/src/agent_wallet/agent/observe.py` | backend `article_clusters` fetch 시 *trending cluster 우선* 룰 강화 (Why Moved? 브리프 발동된 cluster를 high score로) — 정합성 자동 보장 |
| `/agent/src/agent_wallet/agent/learn.py` (M8 진행 중) | click signal 입력 추가 — frontend UTM 클릭 카운트 |
| `/agent/scripts/seed_legacy_categories.py` | **신규** — 13개 카테고리 시드 — initial few-shot 1개씩 |

### 10.2 데몬 운영

| 파일 | 위치 |
|---|---|
| `agent-tick.service` (systemd) | 운영 서버 `/etc/systemd/system/` — `ExecStart=uv run agent-tick`, 작업 디렉토리 `/path/to/agent` |
| `agent-tick.timer` (systemd) | 10분 간격 — `OnCalendar=*:0/10` |
| `agent-serve.service` | `ExecStart=uv run agent-serve --port 8089`, restart on-failure |

운영 문서는 `agent/README.md`에 *systemd 섹션* 추가.

### 10.3 logging / observability

agent의 모든 trace는 *cluster_id*를 포함하므로 backend join 가능. 추가 작업:
- `structlog` 출력에 `trace_id`·`cluster_id`·`category`·`outcome`을 *반드시* 포함 (기존 PRD §9 그대로)
- frontend는 trace_id를 *내부 검증*용으로 admin 화면에만 표시 (`/dashboard/agent`)

---

## 11. 비공개 데모 정책과의 정합

`CLAUDE.md`의 비공개 데모 정책과 본 PRD가 *충돌하지 않는*지 명시.

| 정책 항목 | 본 PRD의 처리 |
|---|---|
| **`vercel --prod` 금지** | 본 PRD는 production 공개를 *전제하지 않는다*. 모든 viral·UTM·고객 유인 기능은 *Vercel Preview 인증 안*에서 작동. |
| Preview URL = Vercel Authentication | agent-serve는 *별도 서버*(self-hosted)로 운영. 프록시는 backend → frontend → Vercel 통해 보호. |
| `robots.txt`, `sitemap.xml` 차단 유지 | `/blog`로 라우트 이동해도 *기존 `frontend/src/app/robots.ts`·`sitemap.ts`가 그대로 동작*. 새 페이지에 별도 SEO 메타 추가 ❌. |
| `openGraph`, `twitter`, `JSON-LD` 추가 금지 | 블로그 카드의 share 기능은 *내부 미리보기*만 (Telegram bot deep link). OG 메타 ❌. |
| `ads.txt` 삭제 유지 | 기존 `/blog`에 있던 `CoupangSlot`·`AdSenseSlot`·`AdSenseScript` **모두 제거** (§4.3 명시). |
| metadata `noindex/nofollow` 상속 | `/blog/layout.tsx`는 메인 layout을 따르므로 자동 상속. 별도 작업 없음. |

**예외 1**: agent의 X·Telegram·Mirror 발행은 *agent 측 정책*. 본 PRD에서 *frontend에 OG 메타 추가하지 않는다*는 것이지 *agent가 X에 글을 올리지 못한다*는 의미는 아님 (agent PRD §8.3 그대로).

**예외 2**: 향후 production 공개 결정 시 *별도 PR 1개로 일괄 되돌리는 작업*이 필요 (CLAUDE.md 정책 그대로). 본 PRD는 그 *콘텐츠와 라우트 구조*를 *미리 준비*하는 것.

---

## 12. 로드맵 — Sprint 단위 8주

통합 PRD `20260525-wow-moments-integration-prd.md` §16의 M1~M2 백로그를 *Sprint*로 분해.

### Sprint 1 (Week 1-2) · Part A 70% + Part B 100%

| 트랙 | 작업 | 산출 |
|---|---|---|
| A | F1·F2 design tokens 추가 (`globals.css` 6개 var) | 1 PR |
| A | `MorningSignalMessage` + `MorningCatalystInsights` 컴포넌트 + mock data | 1 PR |
| A | `SilentMoveMessage` × 4 패턴 + mock data | 1 PR |
| A | `BriefMessage`에 `silentTail` prop 추가 | 1 PR |
| A | `DautionBox`, `CatalystRow`, `PatternMicroChip` 작성 | 1 PR |
| **B** | `/(admin)/blog/*` → `/blog/*` 이동, `/blog/layout.tsx` 신규, admin layout 제거 | **1 PR (가장 중요)** |
| B | `Sidebar.tsx` 라벨 변경, 🤖 라이브 배지 컴포넌트 | 1 PR |
| B | `BlogPostCard` Why Moved? 톤 매칭 리디자인 | 1 PR |
| B | `CoupangSlot`/`AdSenseSlot` import 제거 + 면책 푸터 추가 | 1 PR |

검증: §16 체크리스트 Sprint 1 항목

### Sprint 2 (Week 3-4) · Part A 30% + Part D Surface 1·2

| 트랙 | 작업 |
|---|---|
| A | `/me/daily-digest/page.tsx` + `DailyDigestPage` 컴포넌트 (web) |
| A | `/me/settings/page.tsx` + `NotificationSettingsForm` (light/dark) |
| A | `/why-moved/b/silent-[code]/page.tsx` + `SilentMoveDetail` × 4 패턴 |
| **D** | `RelatedBlogPostCard` 컴포넌트 + `LatestAiInsights` (Surface 1) |
| **D** | `/why-moved` 랜딩에 `LatestAiInsights` 섹션 추가 |
| **D** | `/why-moved/b/[id]`에 `RelatedAiInsights` 섹션 추가 (Surface 2) |
| D | Frontend route handler `/api/blog/posts/by-cluster/[clusterId]/route.ts` |

### Sprint 3 (Week 5-6) · Part C + Part D Surface 3

| 트랙 | 작업 |
|---|---|
| C | Agent `filter.py`에 `diversify_by_category` 추가 + 테스트 |
| C | Agent `api/server.py`에 cluster_id 쿼리 + recent-by-categories + click-signal 라우트 |
| C | Agent `observe.py` trending cluster 우선 룰 검토 |
| **C** | systemd unit 파일 (`agent-tick.timer`, `agent-serve.service`) + 운영 문서 |
| D | `/me/daily-digest`에 `MorningCatalystInsights` 추가 (Surface 3) |
| D | UTM 트래킹 — `RelatedBlogPostCard` 클릭 시 `/api/v1/blog-posts/track-click` POST |
| D | Backend `/api/v1/briefings/{id}/related-blog-posts` 엔드포인트 |

### Sprint 4 (Week 7-8) · Email 템플릿 + 통합 검증

| 트랙 | 작업 |
|---|---|
| A | `MorningSignalEmail` + `SilentMoveEmail` + `EmailLayout` 컴포넌트 |
| A | Email Postmark 어댑터 (backend 측) — 통합 PRD §9.3 |
| A | E2E 테스트 — F2 morning Telegram + Email + Web 동시 검증 |
| A | E2E 테스트 — F1 4 패턴 각각 검증 |
| D | Surface 1·2·3 모두 같은 cluster_id로 일관된 블로그 글 노출 검증 |
| C | M8 learn loop — click-signal → category 가중치 변화 검증 (24h 관찰) |
| **PO** | §16 통합 검증 체크리스트 통과 |

---

## 13. 성공 지표

### 13.1 Sprint별

| Sprint | 통과 기준 |
|---|---|
| S1 | (B) `/blog` 클릭 시 admin layout 안 보임 + 404 없음. (A) F1·F2 mock 컴포넌트 모두 Storybook 또는 preview에서 정상 렌더. |
| S2 | (A) `/me/daily-digest` 모바일 SE 가로 스크롤 ❌. (D) `/why-moved` 랜딩에 agent 글 3개 카드 정확 노출. |
| S3 | (C) agent-tick 10분 cron 5회 연속 성공. (D) brief 상세에서 related blog post 클릭 시 UTM 정확 부여. |
| S4 | (A) Email 발송 5명 테스트 Gmail/Naver 모두 깨짐 없음. (C) click-signal 24h 쌓이고 agent learn loop가 카테고리 가중치 조정. |

### 13.2 통합 KPI (M2 종료 = Stage 1 Go/No-Go)

| KPI | 목표 | 측정 |
|---|---|---|
| `/blog` page view (preview 인증 사용자) | 일 50+ | Vercel Analytics |
| F2 Morning Signal 발송 → 클릭률 | 50%+ | UTM `utm_medium=morning_*` |
| F1 Silent Move 발송 → 클릭률 | 30%+ | UTM `utm_medium=silent_*` |
| Agent 글 카드 클릭률 (Surface 1·2·3 평균) | 15%+ | UTM `utm_medium=*_insights` |
| Agent 카테고리 다양성 (최근 7일) | 13 중 ≥ 6 카테고리 | `agent_traces.cluster_category` GROUP BY |
| Cluster_id 정합 (backend ↔ agent) | ≥ 80% | §5.2.1 SQL |
| Agent tick 성공률 (10분 cron) | ≥ 90% | structlog `tick_completed` event count |

### 13.3 의도적 무시 지표

(통합 PRD §19.4와 동일) — 수집 기사 수, 소스 수, 생성 콘텐츠 수, 화면 수, 어드민 기능 수.

---

## 14. 리스크와 완화

| # | 리스크 | 영향 | 완화 |
|---|---|---|---|
| R1 | `(admin)/blog/*` → `/blog/*` 이동 시 기존 deep link 깨짐 | MEDIUM | `next.config.ts`에 `redirects()` 추가 — `/(admin)/blog/:path*` → `/blog/:path*` 308 (Sprint 1 PR에 포함) |
| R2 | Agent의 cluster_id가 backend article_clusters와 *불일치* | **HIGH** | §5.2.1 검증 SQL을 *Sprint 3 시작 전 반드시 실행*. 불일치 시 agent observe 단계 수정. |
| R3 | systemd timer 안 돌면 블로그가 *멈춤* (사용자 의도 위배) | HIGH | systemd timer + `agent-tick` healthcheck (마지막 성공 trace 시각 모니터링). 운영자 알림 (Telegram). |
| R4 | F2 Morning Signal LLM 출력 품질 미달 → daily ritual 자리 못 잡음 | **HIGH** | Sprint 1까지 mock으로 *시각 검증만*. Sprint 4에서 실제 LLM 통합 + 운영자 5분 검수 큐 (통합 PRD §12). 품질 70% 미달 시 자동화 보류. |
| R5 | Email 발송 도달률 낮음 (Gmail 스팸) | MEDIUM | Postmark + SPF/DKIM/DMARC. Sprint 4 5명 베타 테스트. |
| R6 | Agent의 글이 *legacy 테마 13종 모두* 다루는 게 *적합하지 않은* 카테고리 (예: SPORTS, ENTERTAINMENT) | MEDIUM | 13종 중 *투자 관련 7종*(STOCK, ECONOMY, CRYPTO, FOREX, REAL_ESTATE, TECH, STARTUP)만 active로 가중치. 나머지는 score -1.0. Sprint 3에서 결정. |
| R7 | RelatedBlogPostCard가 Why Moved? 브리프의 정직 톤을 *깨뜨림* (agent 글이 단언조이면) | MEDIUM | agent self-review 5체크(M4)의 *banned 단어 리스트*에 통합 PRD §13.3 안전 필터 동일 적용. |
| R8 | 비공개 데모 정책 위배 (실수로 OG 메타 추가) | LOW | `/blog/layout.tsx` 작성 시 *명시적으로* metadata `title`만 설정. PR review 시 `noindex` 상속 확인. |
| R9 | agent-serve가 다운되면 frontend `/blog` 페이지 빈 화면 | LOW | 기존 `useBlog.ts`의 error 핸들링 그대로 (admin layout 안의 안내 메시지를 *공개 톤*으로 재작성 — "AI 분석을 불러오는 중입니다. 잠시 후 다시 시도해주세요.") |
| R10 | F1 Silent Move false positive → "헐, 안 움직였네!"가 *반복* 노이즈 | HIGH | 통합 PRD §6.4 peer 그룹 시드 품질에 의존. Sprint 1·2까지 mock만, Sprint 3에서 backend Silent Move detector 실제 가동 시 운영자 100% 검수. |
| R11 | Agent learn loop가 *negative few-shot*만 쌓여서 글이 점점 안전한 쪽으로 *경직* | MEDIUM | M8 PRD에 *positive few-shot도 일정 비율 강제 진입* 룰 추가 권고 (PRD M8 외 문서) |
| R12 | 사용자가 *legacy 13 카테고리*가 너무 광범위하다고 느낌 | LOW | Sprint 3 §R6 처리로 7종으로 축소 — 메인 네비에 *"AI 분석 리포트"* 라벨이 충분히 추상적이라 OK |

---

## 15. Open Questions

PO/팀과 결정 필요:

| Q | 내용 | Owner |
|---|---|---|
| Q1 | `/blog` 라우트의 *공식 한국어 라벨*: "AI 분석 리포트" vs "🤖 자동 분석" vs "에이전트 리포트" | PO + Design |
| Q2 | Sprint 3 §R6 — agent가 다룰 카테고리를 7종으로 축소 vs 13종 모두 active | PO |
| Q3 | Agent observe 단계가 *현재* backend article_clusters를 어떻게 fetch하는지 — backend REST? DB 직접? (정합성 검증 전제) | Eng |
| Q4 | systemd vs k8s vs 단순 cron — 운영 서버 인프라 정책 | Eng + PO |
| Q5 | `RelatedBlogPostCard` 호버 시 보이는 "agent 업데이트 빈도" 안내 — production 공개 시 *너무 transparent*한지 검토 | PO + Legal |
| Q6 | UTM 클릭이 agent learn loop의 *positive signal*로 충분한가, 아니면 *체류시간*도 필요한가 | PO + Data |
| Q7 | Agent가 글을 쓸 때 *Why Moved? 정직 톤*("~로 추정됩니다")을 자동 적용해야 하는가, 아니면 *agent 본래 톤*을 유지하는가 | PO + Design (Q1과 묶어서) |
| Q8 | Surface 2 (brief 상세)에 agent 글이 *없는* cluster의 경우 — fallback empty state vs 섹션 자체 숨김 | Design |
| Q9 | 비공개 데모 단계인데도 UTM 트래킹 의미가 있나? (preview 인증 사용자 = ~10명) — *데이터 부족*해도 통계 시스템 미리 깔아두기는 OK | PO |
| Q10 | F1·F2 Email 발송이 *agent 자체 X/Telegram 발행*과 *상호 보완*인가 *경쟁*인가 — agent가 발행한 글이 Email 본문에 들어가는 경우 톤 조합 | PO + Design |

---

## 16. 검증 체크리스트

각 Sprint 종료 시 PO 확인.

### Sprint 1 (Part B 100% + Part A 컴포넌트)

- [ ] `/blog` 클릭 → 메인 layout (admin sidebar/header 안 보임)
- [ ] `(admin)/blog/*` deep link 308 redirect 정상 동작
- [ ] `CoupangSlot`/`AdSenseSlot`/`AdSenseScript` import 0건 (grep)
- [ ] 면책 푸터 ("본 글은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.") 표시
- [ ] Sidebar 라벨 "AI 분석 리포트" + 🤖 라이브 배지 (24h 글 있을 때만)
- [ ] `BlogPostCard` 14px radius + 1px hairline (Why Moved? 캐논 시각)
- [ ] F1·F2 mock 컴포넌트 모두 iPhone SE 375×667 가로 스크롤 ❌
- [ ] F1 4 패턴 모두 같은 라벨(`📡` + `🔍`) + 다른 본문 구조 확인
- [ ] F2 3 catalysts 좌측 컬러 바 (pos/warn/cold) 일관

### Sprint 2 (Surface 1·2 + 신규 라우트)

- [ ] `/me/daily-digest` 페이지 모바일·데스크톱 둘 다 정상
- [ ] `/me/settings` 채널·시간·일일 cap 안내 일치
- [ ] `/why-moved` 랜딩 hero 아래 `LatestAiInsights` 3개 카드 노출
- [ ] `/why-moved/b/[id]` 본문 아래 `RelatedAiInsights` 노출 (cluster_id 매칭 있을 때만)
- [ ] `RelatedBlogPostCard` 디자인이 BriefMessage와 시각 위계 일관

### Sprint 3 (Agent 변경 + Surface 3 + 정합)

- [ ] agent `filter.py` `diversify_by_category` 단위 테스트 통과
- [ ] agent `/api/agent/blog/posts?cluster_id=X` 정확한 row 반환
- [ ] agent `/recent-by-categories?categories=STOCK,TECH` 카테고리 다양성 확인
- [ ] agent-tick.timer 10분 cron 5회 연속 성공 (structlog `tick_completed`)
- [ ] agent-serve.service restart on-failure 동작 확인
- [ ] **`SELECT DISTINCT cluster_id FROM agent_traces` ∩ `backend article_clusters.id` ≥ 80%**
- [ ] `/me/daily-digest` morning brief 아래 `MorningCatalystInsights` top3 cluster 매칭 글 노출
- [ ] UTM 클릭 시 `/api/v1/blog-posts/track-click` POST 도착 확인

### Sprint 4 (Email + 통합 + Go/No-Go)

- [ ] Postmark 발송 도달률 (Gmail/Naver/Daum) ≥ 95%
- [ ] Email dark mode (`prefers-color-scheme` + `[data-ogsc]`) 깨짐 없음
- [ ] F1·F2 Email 본문에 면책 고지 + 🤖 AI 자동 생성 뱃지 모두 포함
- [ ] click-signal 24h 누적 후 agent의 category 가중치 변화 측정 (즉시 변하지 않아도 OK, signal 기록만 확인)
- [ ] §13.2 통합 KPI 6개 중 5개 이상 통과

### 횡단 (모든 Sprint)

- [ ] 모든 메시지 하단 면책 고지
- [ ] 모든 brief에 `🤖 AI 자동 생성` 뱃지
- [ ] 새 색 토큰 도입 ❌ (오직 6 var만 추가)
- [ ] OG 메타·JSON-LD·`ads.txt` 추가 0건
- [ ] iPhone SE 375×667 모든 신규 페이지 가로 스크롤 ❌
- [ ] 다크모드 텍스트 contrast WCAG AA

---

## 17. 변경 이력

| 버전 | 일자 | 내용 |
|---|---|---|
| v1.0 | 2026-05-26 | 최초 작성 — Claude Design 핸드오프 v2 (F1+F2 28 시안)를 production 코드로 매핑(Part A) + 레거시 AI 블로그를 admin → 메인 네비로 승격(Part B) + agent-wallet의 자율 tick 루프를 Why Moved?와 결합(Part C) + agent 글이 3 surface(랜딩·brief 상세·daily-digest)에 등장하는 데이터 흐름(Part D). Flyway V47 추가, agent FastAPI 라우트 3개 신규, 8주 4 Sprint 분해. 비공개 데모 정책(§11) 위배 0건 명시. |

---

## 부록 A — 디자인 산출물 ↔ 컴포넌트 1:1 매핑 (테이블)

Sprint 1·2 작업자가 빠르게 찾기 위한 *flat lookup*.

| 디자인 파일 | React 컴포넌트 | 라우트 |
|---|---|---|
| `wm_F2_morning_tg_light.html` | `MorningSignalMessage variant="tg" dark={false}` | (Telegram 발송 — 별도) |
| `wm_F2_morning_tg_dark.html` | `MorningSignalMessage variant="tg" dark={true}` | 동일 |
| `wm_F2_morning_em_light.html` | `MorningSignalEmail dark={false}` | (Email 발송) |
| `wm_F2_morning_em_dark.html` | `MorningSignalEmail dark={true}` | 동일 |
| `wm_F2_morning_web.html` | `DailyDigestPage` + `MorningSignalMessage variant="web"` | `/me/daily-digest` |
| `wm_F2_settings_light.html` | `NotificationSettingsForm dark={false}` | `/me/settings` |
| `wm_F2_settings_dark.html` | `NotificationSettingsForm dark={true}` | 동일 |
| `wm_F1_silent_s1_tg_light.html` | `SilentMoveMessage pattern="S1" variant="tg" dark={false}` | (TG 발송) |
| `wm_F1_silent_s1_tg_dark.html` | 동일 dark={true} | — |
| `wm_F1_silent_s2_tg_*.html` | `pattern="S2"` × dark/light | — |
| `wm_F1_silent_s3_tg_*.html` | `pattern="S3"` × dark/light | — |
| `wm_F1_silent_s4_tg_*.html` | `pattern="S4"` × dark/light | — |
| `wm_F1_silent_s1_em_*.html` | `SilentMoveEmail pattern="S1" dark={...}` | (Email 발송) |
| `wm_F1_silent_s{1..4}_web.html` | `SilentMoveDetail pattern="S{N}"` | `/why-moved/b/silent-[code]` |
| `wm_F1_brief_inline_tail.html` | `BriefMessage silentTail={...}` | `/why-moved/b/[id]` |
| `wm_F1_F2_index.html` | (개발 참고용 카탈로그 — 코드 변환 ❌) | — |

---

## 부록 B — Agent README 패치 (시안)

agent의 README에 *Why Moved? 통합* 섹션을 추가:

```markdown
## Why Moved? 통합 (M8 이후)

agent가 발행한 모든 글은 `agent_traces.cluster_id`를 통해 backend의 `article_clusters`와 자동 매핑된다.
Frontend는 3 surface에서 이 글을 노출:

1. `/why-moved` 랜딩 — 최신 3개
2. `/why-moved/b/{id}` brief 상세 — 같은 cluster_id 1~2개
3. `/me/daily-digest` morning brief — top3 catalyst 각 1개

운영:
- `agent-tick`은 systemd timer로 10분마다 1회 실행 (운영 문서 참조)
- `agent-serve`는 :8089 별도 unit
- 카테고리 다양성은 `filter.py:diversify_by_category`가 자동 보장
- frontend UTM 클릭 신호는 `POST /api/agent/learn/click-signal`로 입력 → M8 learn loop
```

---

## 부록 C — 비공개 데모 → 공개 전환 시 *추가로* 해야 할 일

본 PRD는 *비공개 데모 단계*에서 모든 콘텐츠 자산을 준비한다. 향후 공개 전환 시 1 PR로 일괄 처리:

- `robots.ts` `Disallow: /` 제거
- `sitemap.ts`에 `/blog`, `/blog/[trace_id]`, `/why-moved`, `/why-moved/b/[id]` 추가
- `/src/app/layout.tsx`의 `metadata.robots` noindex/nofollow 제거
- `next.config.ts` `X-Robots-Tag` 헤더 제거
- `public/ads.txt` 복원 *여부* 별도 결정
- `/blog/*` 및 `/why-moved/*` 페이지에 *최소한의* `openGraph`, `twitter`, `alternates.canonical` 추가
- `/blog/[trace_id]`에 JSON-LD `Article` schema 추가 (SEO 효과)
- agent의 X·Telegram 발행에 *web 카드 URL* 첨부 (이미 가능)
- Vercel Production 배포 결정 (`vercel --prod`)

위 작업은 *별도 PR + 별도 PRD*로 분리. 본 PRD에서는 *콘텐츠와 라우트 구조만 준비*.
