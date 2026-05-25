# 📋 PRD: "Why Moved?" Wow Moments 통합 — 기존 자산과의 연결 설계

**버전**: v1.0
**작성일**: 2026-05-25
**작성자**: Product (Claude Design `wm_PO_wow_moments.html` PO 문서를 코드로 옮기는 통합 PRD)
**상태**: Integration Plan (Stage 1~3에 분산 편성 예정)

**기반 문서 (반드시 함께 읽을 것)**:
- 디자인 산출물: Claude Design 핸드오프 `telenews-design-system/project/preview/wm_PO_wow_moments.html` (4가지 wow 모먼트 PO Working Doc — F1 Silent Move / F2 Morning Signal / F3 Thesis Tracker / F4 Portfolio Diary)
- 상위 wedge PRD: [`20260525-why-moved-wedge-v2-prd.md`](./20260525-why-moved-wedge-v2-prd.md) — Why Moved? v2의 5종 트리거(T1~T5) 정의
- v1 안전장치 PRD: [`20260525-disclosure-briefing-wedge-prd.md`](./20260525-disclosure-briefing-wedge-prd.md) — 저작권 safe-by-design 원칙
- 디자인 브리프: [`20260525-why-moved-design-brief-for-claude-design.md`](./20260525-why-moved-design-brief-for-claude-design.md) — Trustworthy & Calm 톤 정의
- 운영 규칙: [`/CLAUDE.md`](../../CLAUDE.md) — 비공개 데모 단계, SEO 차단, Preview 배포 정책

---

## 한 줄 요약

> **PO가 제안한 4가지 wow 모먼트(F1 Silent Move · F2 Morning Signal · F3 Thesis Tracker · F4 Portfolio Diary)를 기존 TeleNews 코드베이스 위에 *얹는* 통합 설계서.**
> 새 모듈 5개(peer/sector 매핑, Telegram 발신 어댑터, Email 인프라, Thesis 도메인, Portfolio Diary 도메인)만 신규 작성하고 나머지 80%는 기존 자산(Watchlist · 스케줄러 · DART/RSS 파이프라인 · Ollama · daily_briefings 테이블 · BriefMessage 컴포넌트 · ShareCard)을 재배치한다.

---

## 목차

1. [Why Now — 이 통합 PRD의 존재 이유](#1-why-now--이-통합-prd의-존재-이유)
2. [Wow Moments 한눈에 (디자인 PO 문서 요약)](#2-wow-moments-한눈에-디자인-po-문서-요약)
3. [기존 자산 vs 신규 모듈 (Gap Analysis)](#3-기존-자산-vs-신규-모듈-gap-analysis)
4. [통합 설계 원칙 (5가지)](#4-통합-설계-원칙-5가지)
5. [F2 — 내일의 시그널 (Morning Signal) 통합](#5-f2--내일의-시그널-morning-signal-통합)
6. [F1 — 왜 안 움직였지? (Silent Move) 통합](#6-f1--왜-안-움직였지-silent-move-통합)
7. [F3 — 투자 가설 트래커 (Thesis Tracker) 통합](#7-f3--투자-가설-트래커-thesis-tracker-통합)
8. [F4 — 포트폴리오 다이어리 (Portfolio Diary) 통합](#8-f4--포트폴리오-다이어리-portfolio-diary-통합)
9. [횡단 신규 인프라 5종](#9-횡단-신규-인프라-5종)
10. [데이터 스키마 변경 (Flyway V41~V46)](#10-데이터-스키마-변경-flyway-v41v46)
11. [API 신규/변경 명세](#11-api-신규변경-명세)
12. [발송 정책 — 메시지 폭격 방지](#12-발송-정책--메시지-폭격-방지)
13. [LLM 프롬프트 변경 — Thesis Scorer / Morning Curator](#13-llm-프롬프트-변경--thesis-scorer--morning-curator)
14. [프론트엔드 라우트·컴포넌트 변경 매트릭스](#14-프론트엔드-라우트컴포넌트-변경-매트릭스)
15. [디자인 토큰 매핑](#15-디자인-토큰-매핑)
16. [로드맵 — 6개월 트랙별 (PO 문서 기반)](#16-로드맵--6개월-트랙별-po-문서-기반)
17. [성공 지표 (각 F별 + 통합 North Star)](#17-성공-지표-각-f별--통합-north-star)
18. [리스크와 완화](#18-리스크와-완화)
19. [Open Questions (PO 문서 Q1~Q6 + 코드 관점 추가)](#19-open-questions-po-문서-q1q6--코드-관점-추가)
20. [검증 체크리스트](#20-검증-체크리스트)
21. [변경 이력](#21-변경-이력)

---

## 1. Why Now — 이 통합 PRD의 존재 이유

### 1.1 현재 위치

- `20260525-why-moved-wedge-v2-prd.md` — **무엇을** 만들지 정의함 (5트리거 wedge, Brief Object v2, GTM 단계 0~4)
- Claude Design 핸드오프 — Hook 4화면(H1~H4)의 **visual** 정의 + PO Working Doc(`wm_PO_wow_moments.html`)에서 4가지 wow 모먼트(F1~F4)를 **PRD-style proposal**로 제시
- 기존 코드베이스 — Watchlist, 스케줄러, DART/RSS 파이프라인, Ollama LLM, `daily_briefings` 테이블, Why Moved? 프론트엔드 4화면(H1~H4)이 이미 일부 구현됨

### 1.2 문제

세 문서가 따로 산다. PO 문서는 "F1~F4가 wow다"라고 말하지만 **어디 코드에 붙이는지** 명시 안 함. v2 wedge PRD는 T1~T5 트리거를 정의하지만 F1~F4가 그 위에 어떻게 얹히는지 미정의. 디자인은 화면이 있지만 데이터/스케줄/발송 책임이 어디인지 미지정.

### 1.3 이 PRD가 해결하는 것

**4가지 wow 모먼트를 기존 자산 위에 *얹는* 정확한 매핑** — 파일 경로, 클래스 이름, DB 테이블, API 엔드포인트, 신규로 만들 모듈을 명시한다. 결과적으로 엔지니어가 이 문서 하나만 보고 Stage 1~3 백로그를 끊을 수 있어야 한다.

---

## 2. Wow Moments 한눈에 (디자인 PO 문서 요약)

PO Working Doc(`wm_PO_wow_moments.html`)이 제시한 "wow의 4가지 종류":

| 종류 | 질문 | 본질 |
|---|---|---|
| **AHA** | "헐, 이런 걸 알려준다고?" | 정보의 새로운 각도. 기존 인지를 뒤집는 순간. |
| **DAILY** | "이거 매일 받으면 좋겠다" | 습관화. 특정 시간에 기다려지는 것. retention 엔진. |
| **DEEP** | "쓸수록 똑똑해진다" | 시간이 지날수록 가치 누적. 메타인지 · 개인 history. |
| **VIRAL** | "이거 친구한테 보여주고 싶다" | 한 장의 카드로 정체성·재미·신뢰. 공유 → 신규 유입. |

각 카테고리에 후보 하나씩 배치:

| ID | 제목 | 카테고리 | 우선순위 | 한 줄 정의 | 성공 가설 |
|---|---|---|---|---|---|
| **F1** | 왜 안 움직였지? (Silent Move Alert) | AHA | **P0** | peer가 움직였는데 내 종목은 안 움직일 때 4가지 silent 패턴 중 하나로 알린다. | 주 1–2회 알림 · 트리거 절반의 호기심 |
| **F2** | 내일의 시그널 (Morning Signal · 08:30) | DAILY | **P0** | 매일 08:30 KST, 내 관심종목 5개의 오늘 catalysts를 5줄로. 미장 동조 · 오늘 일정 · 어제 잔여 + AI가 고른 주의 1가지. | D1 retention +15pp |
| **F3** | 투자 가설 트래커 (Thesis Tracker) | DEEP | **P1** | 종목 추가 시 "왜 샀어요?" 1줄을 받고, 이후 모든 brief에 가설 강화/약화 라벨이 inline으로 붙는다. 일요일 21:00 weekly 가설 변화 리포트. | 쓸수록 가치 ↑ · 정직 브랜드 강화 |
| **F4** | 포트폴리오 다이어리 (Portfolio Diary) | VIRAL | **P2** | 매일 15:30 마감 후 카드 1장. 일요일 weekly recap. 12/31 Spotify Wrapped식 yearly. | 공유 → 신규 유입 채널 |

### 2.1 디자인 PO 문서의 전략적 순서 (그대로 채택)

1. **F2** 먼저 — daily ritual 부재가 가장 큰 ceiling
2. **F1** 이어 — wow가 가장 강하고 차별화 명확
3. **F3** — F1·F2 양쪽에 inline 라벨로 통합 가능
4. **F4** 마지막 — F1~F3 데이터가 누적된 뒤가 가장 풍성

### 2.2 PO 문서가 명시한 "지금의 한계"

- **Reactive only — proactive 없음** : 트리거가 없는 날엔 침묵.
- **Daily ritual 부재** : 09:00 직전 5분을 못 잡고 있다.
- **메타인지 zero** : 사용자가 "왜 샀는지" 잊는다. AI도 추적 안 함.

→ F2가 1번 ceiling, F3가 2·3번 ceiling, F4가 retention 종합 ceiling을 잡는다.

---

## 3. 기존 자산 vs 신규 모듈 (Gap Analysis)

### 3.1 백엔드 자산 매트릭스

| # | 항목 | 상태 | 위치 | F1 | F2 | F3 | F4 |
|---|---|---|---|---|---|---|---|
| 1 | Watchlist 도메인 | ✅ 완성 | [domain/user/UserWatchlist.kt](../../backend/src/main/kotlin/com/telenews/domain/user/UserWatchlist.kt) · 테이블 `user_watchlists` (V15) | trigger 대상 | watchlist<3 fallback 조건 | thesis가 watchlist에 붙음 | — |
| 2 | 스케줄러(Spring `@Scheduled`) | ✅ 완성 | [infrastructure/scheduler/ScrapingScheduler.kt](../../backend/src/main/kotlin/com/telenews/infrastructure/scheduler/ScrapingScheduler.kt) — 14개 cron job | — | **08:30 KST 신규 cron** | **21:00 일요일 신규 cron** | **15:30 daily + 21:00 일 + 12/31** 신규 cron |
| 3 | DART 수집 | ✅ 완성 | `application/disclosure/usecase/CollectDartDisclosuresUseCase.kt` · 10분 cron | T3 후보 | "오늘 공시 예정" 캘린더는 신규 필터 | — | — |
| 4 | RSS 수집 + bge-m3 클러스터링 | ✅ 완성 | `application/scraper/.../RssCollectionJobService.kt` · `AssignArticleToClusterUseCase.kt` | T4 후보 | "미장 동조" 시 외신 RSS 활용 | — | — |
| 5 | Stock Price 일봉 | ✅ 완성 | `domain/stock/StockPrice.kt` · 테이블 `stock_prices` (V11) · 18:30 KST 수집 | peer 비교 입력 | NVDA/TSM 종가 입력 | — | 일일 P/L |
| 6 | Stock Intraday 분봉 | ◐ 부분 | 테이블 `stock_intraday_prices` (V33) — DART hook 시점 lazy fetch만 | **15분 윈도우 σ 계산 필요 — sparse → 강화** | — | — | — |
| 7 | Sector 필드 | ◐ 부분 | `stocks.sector` (nullable) · 시드 V13 — 많은 row가 NULL | **peer 그룹 정의의 전제 — 시드 강화 필요** | 섹터 ETF 가격 입력 | — | — |
| 8 | Sector→ticker 역방향 매핑 | ❌ 없음 | — | **신규 필요 (peer 그룹 후보)** | — | — | — |
| 9 | Sector ETF 가격 (KODEX 반도체 등) | ❌ 없음 | — | **신규 필요** | "갭 예측"에 사용 가능 | — | — |
| 10 | Telegram 발신 (sendMessage) | ❌ 없음 | `infrastructure/telegram/TelegramBotAdapter.kt` — 인바운드 스크래핑만 | 발송 채널 | 발송 채널 | 발송 채널 | 카드 이미지 발송 |
| 11 | Email 인프라 | ❌ 없음 | — | — | **신규 필요 (Postmark/SendGrid)** | weekly report 채널 | yearly Wrapped 채널 |
| 12 | Ollama LLM (qwen2.5:3b, bge-m3) | ✅ 완성 | `infrastructure/ai/ollama/*` · `prompt_templates` 테이블 (V20) | brief 생성 재사용 | **Morning Curator 프롬프트 신규** | **Thesis Scorer 프롬프트 신규** | **Narrative Generator 프롬프트 신규** |
| 13 | OpenAI 폴백 | ✅ 완성 | OpenAI 어댑터 존재 | — | "오늘의 주의 1가지" 품질 부족 시 폴백 | — | — |
| 14 | Trigger Engine (T1~T5) | ◐ PRD-only | v2 PRD §9에 정의, 코드 미구현 | **T1+T5 평가 로직 구현 필요** | — | — | — |
| 15 | Attribution Engine (원인 추정) | ◐ PRD-only | v2 PRD §9.3 가중치 표 정의 | — | "어제 trigger 잔여" 재사용 | — | — |
| 16 | Brief Object v2 | ◐ PRD-only | v2 PRD §10 yaml 스키마 정의 | 그대로 사용 | "morning brief"라는 새 타입 추가 | `brief.thesis_impact` 필드 추가 | — |
| 17 | 운영자 검수 큐 | ✅ 완성 | 기존 어드민 큐레이션 워크플로우 재활용 | brief 검수 동일 | morning brief는 발송 전 검수 | — | diary는 검수 생략 가능 (개인 메시지) |
| 18 | `daily_briefings` 테이블 | ◐ 스키마만 | V17 — 서비스/리포지토리 없음 | brief 저장소 | morning brief 저장소 | — | diary card 저장소 |
| 19 | `notifications` 테이블 | ◐ 스키마만 | V17 — in-app 알림만 | — | — | — | — |
| 20 | Portfolio 도메인 | ✅ 완성 | `application/user/usecase/portfolio/*` (Add/Reduce/Remove/Get) · 테이블 `user_portfolios` (V16) | — | — | — | **일일 P/L 계산 신규 (스냅샷 테이블)** |
| 21 | Onboarding API | ❌ 없음 | `RegisterUserUseCase` 단순 가입만 | — | — | **thesis 입력 step 신규** | — |
| 22 | Agent Signals | ✅ 완성 | News/Chart/Portfolio Agent + `agent_signals`/`signal_factors` (V15) · `technical_indicators` (V17) | T2/T3/T4 재사용 | — | — | — |

### 3.2 프론트엔드 자산 매트릭스

| # | 항목 | 상태 | 위치 | F1 | F2 | F3 | F4 |
|---|---|---|---|---|---|---|---|
| 1 | Why Moved? 라우트 골격 | ✅ 일부 | [/src/app/why-moved/](../../frontend/src/app/why-moved) — `page.tsx`, `b/`, `onboarding/`, `preview/` | Brief detail 확장 | — | onboarding 흐름 확장 | — |
| 2 | BriefMessage 컴포넌트 | ✅ 완성 | `/src/features/why-moved/components/BriefMessage.tsx` — `plain` / `tg` / `web` 채널 분기 | **`silent` 변형 신규** | digest 카드 변형 | thesis 칩 inline 추가 | — |
| 3 | CauseChips / ImpactChip | ✅ 완성 | `/src/features/why-moved/components/{CauseChips,ImpactChip}.tsx` | `📡 Silent Move` 칩 추가 | 그대로 재사용 | `ThesisDeltaChip` 신규 | — |
| 4 | TelegramBubble | ✅ 완성 | `/src/features/why-moved/components/TelegramBubble.tsx` | 미리보기 그대로 | morning 미리보기 | 그대로 | — |
| 5 | ShareCard (1080×1350) | ✅ 완성 | `/src/features/why-moved/components/ShareCard.tsx` — 클라이언트 렌더 | 그대로 | — | — | **`DiaryCard` / `WeeklyRecap` / `YearlyWrapped` 신규 카드 디자인** |
| 6 | Server-side OG ImageResponse | ❌ 없음 | — | — | — | — | **신규 (`/api/og/diary/[date]`) — 카톡/스레드 OG에 필요** |
| 7 | OnboardingFlow | ✅ 완성 | `/src/features/why-moved/components/OnboardingFlow.tsx` · 라우트 `/why-moved/onboarding/page.tsx` | — | 알림 설정 step 추가 | **thesis 입력 step 신규** | — |
| 8 | /me/watchlist 페이지 | ✅ 완성 | `/src/features/watchlist/components/{AddStockModal,WatchlistTable}.tsx` · 라우트 `/src/app/me/watchlist/page.tsx` | — | — | **`thesis` 필드 추가 (AddStockModal 확장 · WatchlistTable 칼럼 추가)** | — |
| 9 | /me/portfolio | ✅ 완성 | `/src/app/me/portfolio/page.tsx` | — | — | — | diary 데이터 소스 |
| 10 | /me/decisions | ✅ 완성 | `/src/app/me/decisions/page.tsx` | — | — | thesis 변화와 연동 가능 | — |
| 11 | 사용자 설정 페이지 | ❌ 없음 | — | — | **`/me/settings` 신규 (알림 시간 · 채널)** | — | — |
| 12 | Sidebar `/me/` | ✅ 완성 | `/src/app/me/layout.tsx` — 3개 항목 | — | "일일 다이제스트" 추가 | "가설 트래커" 추가 | "다이어리" 추가 |
| 13 | E2E 테스트 | ◐ 미미 | `/tests/e2e/feed.spec.ts` 1개만 | 신규 spec | 신규 spec | 신규 spec | 신규 spec |

### 3.3 GAP 요약

**완전히 새로 만들어야 하는 것 (5종)**:
1. **Peer/Sector 매핑 모듈** — `stocks.sector` 완전 시드 + sector→ticker 역인덱스 + Sector ETF 가격 수집기 (KODEX 반도체, KODEX 자동차, TIGER 2차전지 등)
2. **Telegram 발신 어댑터** — `TelegramBotAdapter`에 `sendMessage(chatId, text, inlineKeyboard)` 메서드 추가
3. **Email 인프라** — Spring Boot Mail 또는 Postmark/SendGrid 어댑터, MJML 또는 React Email 템플릿, Gmail/Naver dark mode 호환 인라인 스타일
4. **Thesis 도메인** — 새 테이블 `user_theses`, AddThesisUseCase, ThesisScorer LLM 파이프라인
5. **Portfolio Diary 도메인** — 새 테이블 `portfolio_diary_cards` + `portfolio_daily_snapshots`, DiaryGenerator 잡, 카드 이미지 렌더 라우트

**기존 모듈을 *확장*만 하면 되는 것**:
- 스케줄러: `@Scheduled` 메서드 4개 추가 (08:30 / 15:30 / 21:00 Sun / 12/31)
- `daily_briefings` 테이블: `briefing_type` 컬럼 추가(`WHY_MOVED` / `MORNING_SIGNAL` / `WEEKLY_THESIS` / `DAILY_DIARY` / `WEEKLY_RECAP` / `YEARLY_WRAPPED`) + `delivery_status` / `sent_via` / `sent_at` 컬럼
- BriefMessage: `variant` prop 확장 (`why-moved` | `silent` | `morning` | `diary-daily` | `diary-weekly` | `wrapped`)
- Watchlist 도메인: `thesis_text`, `thesis_keywords` (JSON) 컬럼 추가 — 또는 새 `user_theses` 테이블 정규화

---

## 4. 통합 설계 원칙 (5가지)

이 PRD 전체를 관통하는 원칙. 모든 구현 결정의 tie-breaker로 사용한다.

### P1. **트리거가 곧 Brief, Brief가 곧 메시지**

기존 v2 PRD의 Brief Object를 *공통 단위*로 유지한다. F1·F2는 새 트리거 타입(`silent_move` · `morning_signal`)을 추가하는 것이지 새 객체 모델을 만드는 것이 아니다. F3는 모든 Brief에 `thesis_impact` 필드를 추가하는 *가로 라벨*이다. F4는 Brief가 아닌 *Diary* 라는 별도 객체지만 발송 채널은 동일하다.

### P2. **"이유 미확정"의 정직함이 모든 wow의 안전망**

F1·F3가 가장 큰 false positive 리스크. peer가 움직였는데 내 종목이 안 움직였다 → 진짜 정보가 아닐 수 있다. 가설이 강화됐다고 단언 → 환각일 수 있다. 두 기능 모두 **임계 미달 시 강제로 "관찰" / "무관" 라벨**을 부여해 추측하지 않는다. 디자인의 `🔍 관찰` · `— 무관` 칩이 그 정직함의 시각적 표현.

### P3. **Korean retail의 시간 ritual을 정확히 따라간다**

- 08:30 = 출근길 핸드폰 봄 → F2
- 09:00~15:30 = 장중 → 기존 Why Moved? 트리거 (F1 포함)
- 15:30 = 장 마감 직후 → F4 daily card
- 21:00 일요일 = 다음 주 준비 → F3 weekly thesis + F4 weekly recap

이 4 ritual time을 점유한다. 다른 시간엔 침묵.

### P4. **한 사용자에게 하루 메시지 ≤ N건 (스팸 방지)**

F1~F4가 모두 발동하면 사용자가 하루 10통 받을 수 있다. **사용자별 발송 캘린더 1개**를 두고 통합 발송 정책으로 묶는다 (§12 참조). 기본 cap: Free 3통/일, Pro 8통/일, Pro+ 무제한 (단, 같은 종목 같은 트리거 30분 dedupe는 유지).

### P5. **기존 코드 삭제 금지, 진입 경로만 좁힘**

v1 PRD의 §17 원칙을 이어받음. 13개 카테고리 피드, 3개 AI 에이전트, AI 콘텐츠 자동 생성은 *코드는 유지*하되 사용자 진입 경로만 차단한다. F1~F4 작업으로 기존 자산을 **건드리지 않는다** — 다만 `daily_briefings` 테이블처럼 스키마만 있고 서비스 없는 것은 채워 넣어도 OK (오직 *추가*만 허용).

---

## 5. F2 — 내일의 시그널 (Morning Signal) 통합

> **F2는 4가지 중 가장 먼저 만든다 (PO 문서 전략적 순서 #1).**

### 5.1 사용자 시나리오

매일 08:30 KST. 김주식(38세 직장인)의 핸드폰에 Telegram 알림이 울린다.

```
🌅 Morning Signal · 월 · 05.25
오늘 09:00 전 봐야 할 3가지

① 미국시장 동조 · 갭상승 가능성
   엔비디아 +3.4% → SK하이닉스 갭+ 예상

② 실적 발표 · 장 후
   NAVER 16:30, 컨센서스 영익 4,250억

③ 공시 예정
   HLB 임시주총 13:00 — CB 발행 의안

🎯 오늘의 주의 1가지
반도체 갭상승 시 단기 차익실현 매물 가능. 전일 외인 순매수 1,820억.

🤖 AI 자동 생성 · 08:30
```

(디자인 핸드오프 `Features12.jsx` F2Mockup 그대로)

### 5.2 데이터 흐름

```
[20:30 KST] 미국 장 마감 후 NVDA/TSM/MU/SOXX 등 핵심 peer 종가 수집
    ↓ (Yahoo Finance Stock Price Client 재사용 + ticker list 확장)
[20:35] 사용자별 "내일 catalysts" 후보 수집 (Watchlist 5종목 한정)
    ├─ 미장 동조 후보: 내 종목 ↔ 미장 peer 매핑 → 갭 예측
    ├─ 오늘 일정 후보: 실적 발표 캘린더 (CompanyEarnings 신규) + DART 임시주총·CB·증자 예고
    └─ 어제 trigger 잔여: 장 마감 후 발생한 모든 Why Moved Brief 요약
    ↓
[08:25] Morning Curator LLM 호출 (top 3 + "오늘의 주의 1가지" 선정)
    ↓ (Ollama qwen2.5:3b — 품질 미달 시 OpenAI GPT-4o-mini 폴백)
[08:28] 운영자 검수 큐 (Stage 1까지) — Stage 2부터 자동 발송
    ↓
[08:30] Telegram 발송 (1:1 봇 채팅, 메시지)
    └─ Email 발송 (Pro·Pro+ 사용자 한정)
```

### 5.3 기존 자산 매핑

| Morning Signal의 부분 | 어디서 옴 |
|---|---|
| 미국 종가 데이터 | `YahooFinanceStockPriceClient` 재사용 — 종목 리스트만 `["NVDA","TSM","MU","SOXX","KWEB","TLT","SPY","QQQ"]` 추가 |
| 한국 종목 → 미장 peer 매핑 | 신규 시드 데이터 (예: `005930`(삼전) ↔ `MU`, `373220`(LG엔솔) ↔ `TSLA`). 처음엔 50개 핵심 종목만 수동 매핑, 점진 확장. 신규 테이블 `ticker_us_peer_map` (V41) |
| 오늘 일정 (실적/공시 예정) | DART OpenAPI에서 *이미* 수집 중이지만 *과거 공시* 위주. **공시 예정 캘린더는 별도** — 한국거래소 KIND `disclosure_event` 또는 38커뮤니케이션 IPO 캘린더에서 보강. 신규 테이블 `scheduled_market_events` (V42) |
| 어제 trigger 잔여 | `daily_briefings` 테이블에서 `briefing_type='WHY_MOVED' AND created_at >= 15:30 어제` 조회 |
| Morning Curator LLM | 신규 prompt_template key `MORNING_SIGNAL_V1` · `MORNING_DAUTION_V1` (§13.1 참조) |
| 스케줄러 | `ScrapingScheduler.kt`에 새 메서드 `scheduleMorningSignalGeneration()` cron `"0 25 8 * * MON-FRI"` (08:25 생성), `scheduleMorningSignalDispatch()` cron `"0 30 8 * * MON-FRI"` (08:30 발송) |
| 발송 | 신규 `TelegramOutboundAdapter.sendMessage()` + 신규 `EmailAdapter.send()` (§9 참조) |

### 5.4 신규 모듈

1. **`CollectUsPeerPricesUseCase`** — 매일 20:30 KST cron, 미장 종가 수집.
2. **`CollectScheduledMarketEventsUseCase`** — KIND 공시예정 + 실적 발표 캘린더 수집 (1일 1회 새벽 06:00 KST).
3. **`GenerateMorningSignalUseCase`** — 사용자별로 watchlist 순회, 후보 수집, LLM 호출, Brief Object 생성.
4. **`DispatchMorningSignalUseCase`** — 검수 통과한 Morning Brief를 Telegram·Email로 발송.

모두 패키지 `com.telenews.application.briefing.morning.*`.

### 5.5 Fallback 정책

| 조건 | 동작 |
|---|---|
| Watchlist < 3종목 | 시장 전체 brief로 fallback — "KOSPI/KOSDAQ 핵심 3건" (대형주 시총 상위 + 거래량 상위) |
| Watchlist = 0 | Morning Signal 미발송. 대신 "관심종목 5개 등록하시면 매일 아침 brief를 받습니다" 1통(주 1회 한정) |
| 토·일 | 미발송 (사용자 토글 가능, `/me/settings`) |
| 공휴일 (한국 증시 휴장) | 미발송 — 별도 휴장일 캘린더 시드 (V42 동일 테이블) |
| LLM 호출 실패 | 템플릿 기반 fallback 메시지 ("오늘 09:00 전 봐야 할 정보: [어제 trigger N건 / 실적 N건]") + 운영자 알림 |

### 5.6 발송 spec (디자인 핸드오프 일치)

- 발송 시각: **08:30 KST 정시** (생성은 08:25)
- 메시지 길이: 모닝 콘텐츠는 "충분히 읽고 출근"이 기준 → 디자인 mockup의 ~280자 fix
- 채널 우선순위: Telegram (필수) → Email (Pro 옵트인) → in-app `daily_briefings` 카드 (항상)
- 검수 SLA: Stage 1은 발송 전 운영자 5분 검수, Stage 2부터 자동 발송 + 사후 spot check

### 5.7 성공 지표 (F2)

- **D1 retention +15pp** (PO 문서 가설). 측정: Morning Signal 받은 사용자의 다음날 앱 활성 vs 미수신군
- **Morning Signal 오픈율** 50%+ (Telegram message read receipt)
- **"오늘의 주의 1가지" 클릭률** 25%+ — 가장 정보 가치 있는 chunk인지 검증
- **사용자 토글로 OFF한 비율** < 10% — OFF가 많으면 스팸으로 인식

### 5.8 비용 추정

- LLM 호출 1통/유저/일 × 활성 사용자
- 활성 100명 가정: 100통/일 × 약 1,500 tokens/통 ≈ 150K tokens/일 (Ollama 로컬이면 무료, OpenAI 폴백 시 약 $0.10/일)
- Yahoo Finance API: 무료 (rate limit 주의)
- KIND/38커뮤니케이션: 무료, 단 스크래핑 robots 확인 필요

---

## 6. F1 — 왜 안 움직였지? (Silent Move) 통합

> **F2 다음 (전략적 순서 #2).** v2 PRD의 T5 (Decoupling)를 *반대로* 바라본 것이라고 보면 정확하다.

### 6.1 사용자 시나리오

장중 11:42. SK하이닉스는 +4.2%, 마이크론 ADR도 간밤 +3.5%, KODEX 반도체 ETF도 +2.1%. 그런데 김주식의 보유 종목 **삼성전자는 +0.2%**.

Telegram 알림:

```
📡 Silent Move · 🔍 관찰
[삼성전자] 005930 — 왜 안 움직였지?
peer는 +3.8% 이동, 삼전 +0.2%로 비동조 감지

▸ SK하이닉스 +4.2%, 마이크론 ADR +3.5% (간밤)
▸ KODEX 반도체 +2.1% — 섹터 동조 강세
▸ 삼전: +0.2%, 거래량 평소 0.9배 (보통)
▸ 동시간대 부정 공시·보도 없음
▸ 비동조 원인 미확정 — 외인 매도 누적 가능성

[peer 비교] [외인 수급] [DART]
🤖 AI 자동 생성 · 11:42
```

(디자인 핸드오프 `Features12.jsx` F1Mockup 그대로)

### 6.2 4가지 Silent 패턴 (PO 문서)

| ID | 패턴 | 감지 룰 |
|---|---|---|
| **S1** | Peer 비동조 | peer 그룹 평균 \|z\| > 1.5 ∧ 내 종목 \|z\| < 0.5 |
| **S2** | 부정 뉴스 무반응 | 24h 부정 톤 보도 ≥ 6건 ∧ 가격 변동 ±0.5% 이내 |
| **S3** | 거래량만 폭증 | 거래량 z > 2.5 ∧ 가격 변동 ±0.5% 이내 → 매집 가능성 |
| **S4** | 섹터 ETF 이격 | 섹터 ETF 변동 \|z\| > 1.5 ∧ 내 종목 \|z\| < 0.5 |

S1과 S4는 **peer 정의가 핵심**. S2와 S3는 *기존 트리거의 부정 케이스*이므로 v2 T1·T2 코드를 그대로 재활용한다.

### 6.3 신규 모듈 — Peer Group 정의

이 PRD 전체에서 *가장 큰* 신규 자산. F1·F2·F4 모두 사용한다.

**테이블 `stock_peer_groups` (V41)**:
```sql
CREATE TABLE stock_peer_groups (
    id BIGSERIAL PRIMARY KEY,
    stock_code VARCHAR(20) NOT NULL,           -- 005930
    peer_stock_code VARCHAR(20) NOT NULL,      -- 000660 (SK하이닉스)
    peer_type VARCHAR(20) NOT NULL,            -- 'SECTOR' | 'ETF' | 'US_PEER' | 'MANUAL'
    weight DOUBLE PRECISION DEFAULT 1.0,
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (stock_code, peer_stock_code)
);
CREATE INDEX idx_peer_stock ON stock_peer_groups(stock_code);
```

**시드 전략**:
1. 1차: KRX 업종 코드를 기반으로 자동 시드 (반도체 안에 있는 모든 종목끼리 peer)
2. 2차: 시총 비슷한 top 5만 강한 peer로 분류 — `peer_type='SECTOR'`, `weight=1.0`
3. 3차: 섹터 대표 ETF를 `peer_type='ETF'`, `weight=0.5`로 추가
4. 4차: 핵심 50종목에 한해 미장 peer 1~2개 수동 추가 (`peer_type='US_PEER'`, `weight=0.3`)

### 6.4 신규 모듈 — Silent Move Detector

`application/trigger/silent/DetectSilentMoveUseCase.kt` (신규)

```kotlin
// 매 15분 cron — 장 운영 시간만 (09:00~15:30 KST)
fun detect(ticker: String, now: ZonedDateTime): SilentMoveResult? {
    val myReturn = priceWindow(ticker, "15min") // %
    val myVolumeZ = volumeZ(ticker, lookback = 5) // σ
    val peers = peerGroupService.peersOf(ticker)
    val peerAvgReturn = peers.map { priceWindow(it, "15min") }.average()
    val peerAvgZ = peers.map { returnZ(it, lookback = 5) }.average()
    val sectorEtfReturn = peers.first { it.type == "ETF" }?.let { priceWindow(it.code, "15min") }
    
    return when {
        peerAvgZ > 1.5 && abs(returnZ(ticker, 5)) < 0.5 ->
            SilentMoveResult(pattern = "S1_PEER", peerSummary = ...)
        sectorEtfReturn != null && abs(sectorEtfReturn) > 1.5 && abs(myReturn) < 0.5 ->
            SilentMoveResult(pattern = "S4_ETF", etfSummary = ...)
        newsBurstNegative(ticker, "24h") >= 6 && abs(myReturn) < 0.5 ->
            SilentMoveResult(pattern = "S2_NEWS_MUTE", ...)
        myVolumeZ > 2.5 && abs(myReturn) < 0.5 ->
            SilentMoveResult(pattern = "S3_VOLUME_ONLY", ...)
        else -> null
    }
}
```

**의도적 제약**:
- 결과 라벨은 항상 `🔍 관찰` (긍정/부정 단언 금지) — Trustworthy & Calm 톤
- 같은 (사용자, 종목, 패턴) 30분 dedupe
- LLM 호출 *없이* 결정론적 룰만으로 1차 발동 → 그 위에 LLM이 5줄 설명 생성

### 6.5 발송 정책 (F1)

- 빈도: 주 1~2회/사용자 가정 (PO 문서)
- 시각: 장중 즉시
- 채널: Telegram 1순위, Email은 Pro+에만 (Email은 즉시성 떨어짐)
- false positive 컨트롤: Stage 1까지 100% 운영자 검수, Stage 2 이후 자동 발송 + 👎 비율 모니터링

### 6.6 성공 지표 (F1)

- **클릭률** (peer 비교 / 외인 수급 버튼) 30%+ — wow가 강하면 더 알고 싶어 함
- **공유율** 5%+ (디자인의 📤 버튼) — AHA 모먼트의 viral 지표
- **👎 비율** < 15% — false positive 컨트롤
- **"관찰" 라벨 비율** < 60% — 너무 많으면 노이즈

### 6.7 비용 추정

- 5분 → 15분 cron으로 변경 (분봉 데이터 부하 줄이기)
- 활성 100명 × Watchlist 5종목 = 500종목 × 4 윈도우/시간 × 6.5시간 = 13,000 평가/일
- σ 계산은 메모리 캐시 (Redis 또는 Caffeine) — DB 부하 없음
- LLM 호출은 *발동 시에만* — 일 평균 100명 × 1.5 알림/일 = 150 호출/일 (낮음)

---

## 7. F3 — 투자 가설 트래커 (Thesis Tracker) 통합

> **F1·F2 완성 후 (전략적 순서 #3).** F1·F2 양쪽 brief에 inline 라벨로 통합 가능하다는 게 PO 문서의 핵심 관찰.

### 7.1 3개의 터치포인트

PO 문서가 정확히 명시:

| 터치포인트 | 시점 | 형태 |
|---|---|---|
| ① **입력** | 종목을 watchlist에 추가할 때 | 1줄 freeform 입력 ("HBM 수요 폭증 수혜. AI 데이터센터 capex 계속 늘 것"). AI가 키워드 자동 추출 (`#HBM`, `#AI수혜`) |
| ② **Inline footer** | 모든 brief (F1, F2, Why Moved? 등) 하단 | 칩 1개: `▲ 강화` / `▼ 약화` / `— 무관` / `⚠ 재고 필요` |
| ③ **Weekly report** | 매주 일요일 21:00 | 가설 변화 종합 (강화 N개 / 약화 N개 / 재고 필요 N개) |

### 7.2 데이터 모델

**테이블 `user_theses` (V43)**:
```sql
CREATE TABLE user_theses (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    stock_code VARCHAR(20) NOT NULL,
    thesis_text TEXT NOT NULL,                  -- "HBM 수요 폭증 수혜..."
    thesis_keywords JSONB DEFAULT '[]'::JSONB,  -- ["#HBM", "#AI수혜", "#반도체"]
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (user_id, stock_code)
);

-- 매 brief가 thesis에 미친 영향 기록
CREATE TABLE brief_thesis_impacts (
    id BIGSERIAL PRIMARY KEY,
    briefing_id BIGINT NOT NULL REFERENCES daily_briefings(id),
    user_thesis_id BIGINT NOT NULL REFERENCES user_theses(id),
    impact VARCHAR(20) NOT NULL,                -- 'STRENGTHEN' | 'WEAKEN' | 'UNRELATED' | 'REVIEW_NEEDED'
    confidence DOUBLE PRECISION,                -- 0.0~1.0
    reasoning TEXT,                             -- "HBM3E 양산은 직접적 강화 시그널"
    created_at TIMESTAMP DEFAULT NOW()
);
CREATE INDEX idx_thesis_impact_user_week ON brief_thesis_impacts(user_thesis_id, created_at);
```

`user_watchlists` 테이블에 `thesis_text` 컬럼을 추가하는 방안도 검토했으나, **정규화 + 향후 thesis 진화/히스토리 추적 가능성**을 고려해 별도 테이블로 결정.

### 7.3 ThesisScorer LLM 파이프라인

`application/thesis/usecase/ScoreThesisImpactUseCase.kt` (신규)

**입력**: Brief Object v2 + UserThesis (text + keywords)
**출력**: `impact: STRENGTHEN | WEAKEN | UNRELATED | REVIEW_NEEDED` + `confidence` + `reasoning` (1줄)

**호출 시점**: 매 Brief 생성 후 → 해당 종목의 thesis가 있다면 ScoreThesisImpact 호출 → 결과를 `brief_thesis_impacts` 저장 → BriefMessage 컴포넌트가 footer에 chip 렌더

**프롬프트 스켈레톤** (§13.2 참조):

```
[역할] 당신은 retail 투자자의 투자 가설과 시장 사건의 정합성을 평가하는 어시스턴트.
[제약]
- 단언 금지. 환각 금지. confidence < 0.6이면 'REVIEW_NEEDED'.
- thesis와 사건이 직접 관련 없으면 'UNRELATED' (가장 흔한 답).
- reasoning은 1줄 (50자 이내).
[입력]
- thesis: "{thesis_text}"
- keywords: {keywords}
- brief headline: "{headline}"
- brief summary: {summary_5_lines}
- brief cause_label: {cause}
- brief impact_label: {impact}
[출력 JSON] { "impact": "...", "confidence": 0.x, "reasoning": "..." }
```

### 7.4 4가지 라벨 정의

| 라벨 | 한국어 | 색 톤 (디자인 토큰) | 발동 조건 |
|---|---|---|---|
| `STRENGTHEN` | ▲ 강화 | `pos` (oklch 0.55 0.10 178 차분한 청록) | confidence ≥ 0.7 ∧ thesis 키워드와 brief가 직접 매칭 ∧ impact_label이 thesis 방향과 일치 |
| `WEAKEN` | ▼ 약화 | `neg` (oklch 0.58 0.16 28 차분한 적색) | confidence ≥ 0.7 ∧ thesis가 부정되는 사건 |
| `UNRELATED` | — 무관 | `obs` (oklch 0.65 0 0 무채색) | thesis 키워드 매칭 ≤ 1 ∨ confidence < 0.6 |
| `REVIEW_NEEDED` | ⚠ 재고 필요 | `warn` (oklch 0.72 0.13 85 차분한 황색) | **누적된 약화 시그널이 임계를 넘었을 때만** — 단발이 아니라 4주간 ≥ 3 WEAKEN |

`REVIEW_NEEDED`는 PO 문서가 강조한 *정직함의 정점* — 단언이 아니라 "당신이 직접 다시 봐주세요"의 권유.

### 7.5 사용자 흐름

#### 7.5.1 입력 (Onboarding · 종목 추가 시)

기존 `AddStockModal`에 thesis textarea 추가:

```tsx
// /src/features/watchlist/components/AddStockModal.tsx (확장)
<Field label="왜 이 종목을 관심에 넣으셨어요? (선택)">
  <Textarea
    value={thesis}
    onChange={(e) => setThesis(e.target.value)}
    placeholder="예: HBM 수요 폭증 수혜, AI 데이터센터 capex 계속 늘 것"
    maxLength={200}
  />
  {extractedKeywords.length > 0 && (
    <div className="mt-2 flex gap-1.5">
      {extractedKeywords.map((k) => <Chip tone="cool" size="sm">{k}</Chip>)}
      <span className="text-xs text-muted">AI가 키워드 자동 추출</span>
    </div>
  )}
</Field>
```

**키워드 자동 추출**: thesis 입력 후 onBlur → 백엔드 `/api/v1/theses/extract-keywords` 호출 → bge-m3 embedding으로 카테고리 anchor와 비교 → top 3 키워드 반환

#### 7.5.2 Inline footer (모든 brief)

기존 `BriefMessage` 컴포넌트에 prop 추가:

```tsx
<BriefMessage
  brief={brief}
  thesisImpact={{ impact: 'STRENGTHEN', confidence: 0.82, reasoning: 'HBM3E 양산은 직접적 강화 시그널' }}
  channel="tg"
/>
```

`thesisImpact`가 있으면 `BriefMessage` 하단에 `ThesisDeltaChip` 컴포넌트를 자동 렌더 (디자인 핸드오프 `Features34.jsx` `ThesisInlineFooter` 참조).

#### 7.5.3 Weekly report (일요일 21:00)

신규 라우트 `/me/thesis-report` + 라우트 `/me/thesis-report/[week]` (디자인 핸드오프 `Features34.jsx` `ThesisWeeklyCard` 참조).

발송은 Telegram·Email 동시. 메시지에 `openclaw.app/me/thesis-report/2026-W21` 링크 첨부.

### 7.6 성공 지표 (F3)

- **Thesis 입력률** 60%+ (watchlist에 종목 추가한 사용자 중)
- **Inline footer 정확도** — 사용자 👎 < 20% (false STRENGTHEN/WEAKEN 컨트롤)
- **Weekly report 오픈율** 35%+ (deeper engagement)
- **`REVIEW_NEEDED` 라벨 후 watchlist 조정 비율** 10%+ — 메타인지 효과 측정
- **Thesis 보유 사용자의 7일 retention** vs 미보유 — +20pp 가설

### 7.7 비용·복잡도

- ScoreThesisImpact LLM 호출이 *모든 Brief × 모든 thesis*에 발동
- 활성 100명 × Watchlist 5 × Brief 1.5/일 = 750 호출/일
- Ollama 로컬: 무료
- false confidence가 가장 큰 리스크 — confidence threshold 튜닝 필요

---

## 8. F4 — 포트폴리오 다이어리 (Portfolio Diary) 통합

> **마지막 (전략적 순서 #4).** F1~F3 데이터가 누적된 뒤가 가장 풍성 (PO 문서).

### 8.1 3개의 케이던스

| 케이던스 | 시각 | 형태 | 채널 |
|---|---|---|---|
| **Daily** | 매일 15:30 KST | 카드 1장 (winner/loser + "🌙 기억할 1가지" AI 1문장) | Telegram (이미지 + 텍스트) · `/me/diary/[date]` 페이지 |
| **Weekly Recap** | 매주 일요일 21:00 | 주간 통계 카드 (brief 수신 N건 · 가장 활발 · 가설 변화 · "이번 주의 한 줄") | Telegram · Email · `/me/diary/weekly/[week]` |
| **Yearly Wrapped** | 12/31 | Spotify Wrapped식 6~10장 카드 (받은 brief 개수, 가장 움직인 종목, 가설 적중률, N주년 뱃지) | Telegram · Email · `/me/diary/wrapped/[year]` · 인스타 스토리·카톡 공유 카드 |

### 8.2 데이터 모델

**테이블 `portfolio_daily_snapshots` (V44)**:
```sql
CREATE TABLE portfolio_daily_snapshots (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    snapshot_date DATE NOT NULL,                  -- 2026-05-25
    portfolio_value NUMERIC(18,2),
    daily_pnl NUMERIC(18,2),
    daily_pnl_pct NUMERIC(8,4),
    winner_stock_code VARCHAR(20),                -- 005930
    winner_pct NUMERIC(8,4),                      -- 4.2
    winner_trigger_summary TEXT,                  -- "HBM 양산 공시"
    loser_stock_code VARCHAR(20),
    loser_pct NUMERIC(8,4),
    loser_trigger_summary TEXT,
    ai_one_liner TEXT,                            -- "반도체 안에서도 종목 간 비동조가 컸던 하루..."
    brief_count_today INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (user_id, snapshot_date)
);

-- 카드 이미지 캐시
CREATE TABLE diary_card_renders (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    card_type VARCHAR(30) NOT NULL,               -- 'DAILY' | 'WEEKLY_RECAP' | 'YEARLY_WRAPPED'
    reference_date DATE,
    image_url TEXT,                               -- /api/og/diary/2026-05-25-u001.png
    rendered_at TIMESTAMP DEFAULT NOW()
);
```

`user_portfolios` 테이블이 이미 존재하므로 일일 스냅샷만 신규.

### 8.3 신규 모듈

1. **`SnapshotPortfolioDailyUseCase`** — 15:30 KST cron, 모든 사용자에 대해 일일 P/L 계산 후 snapshot 저장.
2. **`GenerateDailyDiaryUseCase`** — 15:32 KST cron, snapshot 위에 LLM Narrative Generator로 "🌙 기억할 1가지" 1문장 + winner/loser narrative 추가.
3. **`GenerateWeeklyRecapUseCase`** — 일요일 21:00 cron, 한 주의 snapshot 집계 + Brief 통계 + Thesis 변화 합산.
4. **`GenerateYearlyWrappedUseCase`** — 12/31 23:00 cron (1회/년).
5. **카드 이미지 렌더 API** `/api/og/diary/[type]/[date]/[userId]` — Next.js `ImageResponse` (next/og) 또는 Satori로 1080×1350 PNG 생성.

### 8.4 카드 디자인 (디자인 핸드오프 그대로)

#### Daily Card (320×400, 그라데이션)

디자인 핸드오프 `Features34.jsx` `DailyDiaryCard` 참조:
- 배경: `linear-gradient(160deg, oklch(0.97 0.01 230) 0%, oklch(0.94 0.02 250) 100%)`
- 상단: 날짜 + "오늘의 다이어리"
- 중앙: "내 포트폴리오의 오늘 이야기" (28px, weight 700)
- 카드 안 카드 (white 65% blur): 오늘의 winner +4.2% / loser −3.2%
- 하단 다크 박스: 🌙 기억할 1가지 + AI 1문장

#### Weekly Recap Card (380×~520)

- 상단: `📊 Weekly Recap · 일요일` 칩 + WK 번호
- 3 grid 통계: brief 수신 / 가장 활발 / 가설 변화
- 하단: "이번 주의 한 줄" 박스

#### Yearly Wrapped (다중 카드, Spotify식)

- 1번 카드: 받은 brief 개수 (대형 숫자)
- 2번 카드: 가장 움직인 종목 top 3
- 3번 카드: 가설 적중률 (%)
- 4번 카드: 가입 N주년 뱃지
- 5번 카드: "당신의 차분함을 응원합니다" 마무리

### 8.5 발송 정책

- Daily: in-app만 (15:30) → 사용자 토글 시 Telegram도 (`/me/settings`)
- Weekly: Telegram 필수 + Email
- Yearly: Telegram + Email + 카카오톡 공유 카드 URL (`/api/og/diary/yearly/[year]/[userId]`)

### 8.6 검수 없음 (개인 메시지)

F4는 *사용자 본인 데이터에 대한 narrative*이므로 검수 큐 통과 불필요. 단, "투자 권유"·"매수/매도"·"목표가" 단어 자동 차단(§13.3)은 동일하게 적용.

### 8.7 viral 트래킹

- 공유 카드 URL에 UTM 파라미터: `?utm_source=kakao&utm_medium=diary_yearly&utm_campaign=wrapped_2026`
- 신규 가입 funnel: diary 카드 → `/why-moved` 랜딩 → 가입 → activation
- 측정: `referral_source='diary_share'` 비율 (Stage 4 KPI)

### 8.8 성공 지표 (F4)

- **Daily 카드 오픈율** 40%+ (단순한 메트릭이지만 daily ritual 신호)
- **Weekly 공유 클릭률** 10%+
- **Yearly Wrapped 카톡 공유율** 25%+ (12월 viral 캠페인)
- **diary URL → 신규 가입 funnel** 3% 전환

### 8.9 비용·복잡도

- 카드 이미지 렌더: Vercel `ImageResponse` 무료 한도 안에서 가능 (활성 100명 × 1 card/일 = 3,000 cards/월)
- LLM Narrative: 사용자당 일 2회 호출 (winner/loser narrative + 🌙 한 줄) — 활성 100명 × 2 호출 = 200/일
- Yearly Wrapped: 1년에 1번이지만 카드 6~10장 × 모든 사용자 → 사전 캐시 권장

---

## 9. 횡단 신규 인프라 5종

F1~F4가 공통으로 필요로 하는 신규 모듈. **이게 가장 큰 작업**.

### 9.1 Peer / Sector 매핑 (§6.3)

이미 상세. 정리:
- `stocks.sector` 시드 데이터 강화 (NULL 제거)
- 신규 테이블 `stock_peer_groups` (V41)
- 신규 시드: 핵심 200종목 × 평균 5 peer = 1,000 row
- Sector ETF 가격 수집 — `YahooFinanceStockPriceClient` 호출 대상에 ETF 코드 추가
- 미장 peer 매핑 — `ticker_us_peer_map` 테이블 (V41 동일 마이그레이션) — 핵심 50종목만 수동 시드

### 9.2 Telegram 발신 어댑터

현재 `TelegramBotAdapter`는 인바운드(getUpdates) 전용. 발신 추가:

```kotlin
// infrastructure/telegram/TelegramBotAdapter.kt 확장
suspend fun sendMessage(
    chatId: String,
    text: String,
    parseMode: String = "HTML",          // 또는 "Markdown"
    inlineKeyboard: List<List<InlineButton>>? = null,
    disableNotification: Boolean = false,
): TelegramMessageResult

data class InlineButton(val text: String, val callback: String)
```

**chatId 발견 흐름**:
1. 사용자가 `/me/settings`에서 "Telegram 연결" 버튼 클릭
2. 백엔드가 deep link `https://t.me/{bot_username}?start={user_token}` 생성
3. 사용자가 봇 시작 → bot이 `/start {user_token}` 받음
4. `RegisterTelegramChatUseCase`가 user_token ↔ chat_id 매핑 저장 (테이블 `user_telegram_links` V45)

**Inline keyboard 콜백**:
- `[👍 도움됨]` → callback `feedback:{brief_id}:helpful`
- `[👎 안 맞음]` → callback `feedback:{brief_id}:not_helpful`
- `[🚩 오류]` → callback `feedback:{brief_id}:error`
- `[📤 공유]` → 봇이 ShareCard URL을 답신

기존 `TelegramScraperPort`와 별개의 `TelegramNotifierPort` 인터페이스 신설. 같은 봇 토큰 공유 OK.

### 9.3 Email 인프라

**선택지**:

| 옵션 | 장점 | 단점 |
|---|---|---|
| Spring Boot `JavaMailSender` + SMTP | 간단, 의존성 작음 | 발송량 제한, 추적 어려움 |
| **Postmark** (추천) | 발송 도달률 높음, 무료 100통/월, transactional 특화 | 비용 (활성 1000명 후 유료) |
| SendGrid | 인지도, 무료 100통/일 | dashboard 복잡 |
| Resend | 모던, React Email 통합 | 신생 |

Stage 1 추천: **Postmark**. 100통/월은 Stage 0~1에 충분.

**템플릿 시스템**:
- MJML 또는 React Email로 작성 → 컴파일 시 인라인 스타일 HTML
- Gmail dark mode, Naver Mail, Daum Mail 호환 (`prefers-color-scheme` 대신 명시적 dark variant 발송)
- 디자인 핸드오프 `wm_H2_email_*_*.html` 6종 (variant A/B/C/D × light/dark) 그대로 채택

**모듈**:
- `infrastructure/notification/email/PostmarkEmailAdapter.kt`
- `application/notification/SendEmailBriefingUseCase.kt`
- `domain/notification/EmailTemplate.kt` (key/subject/body_html/body_text)

### 9.4 Thesis 도메인 (§7.2)

이미 상세. 정리:
- 신규 테이블 `user_theses` + `brief_thesis_impacts` (V43)
- 신규 도메인 `domain/thesis/UserThesis.kt`
- 신규 application: `application/thesis/usecase/{AddThesis, ExtractKeywords, ScoreThesisImpact, GenerateWeeklyReport}UseCase.kt`
- 신규 prompt_template keys: `THESIS_KEYWORD_EXTRACT_V1`, `THESIS_IMPACT_SCORER_V1`

### 9.5 Portfolio Diary 도메인 (§8.2)

이미 상세. 정리:
- 신규 테이블 `portfolio_daily_snapshots` + `diary_card_renders` (V44)
- 신규 도메인 `domain/diary/PortfolioDailySnapshot.kt`
- 신규 application: `application/diary/usecase/{Snapshot, GenerateDailyDiary, GenerateWeeklyRecap, GenerateYearlyWrapped}UseCase.kt`
- 신규 prompt_template keys: `DIARY_DAILY_ONE_LINER_V1`, `DIARY_WEEKLY_LINE_V1`

---

## 10. 데이터 스키마 변경 (Flyway V41~V46)

기존 Flyway 마이그레이션은 V40까지 있다. F1~F4 통합용 신규 마이그레이션 6종 제안:

| 버전 | 파일명 | 내용 |
|---|---|---|
| V41 | `V41__add_stock_peer_groups_and_us_peers.sql` | `stock_peer_groups` 테이블 + `ticker_us_peer_map` 테이블 + `stocks.sector` NULL 정리 시드 |
| V42 | `V42__add_scheduled_market_events.sql` | `scheduled_market_events` 테이블 (실적/공시 예정/휴장일) |
| V43 | `V43__add_user_theses_and_impacts.sql` | `user_theses` + `brief_thesis_impacts` 테이블 |
| V44 | `V44__add_portfolio_diary.sql` | `portfolio_daily_snapshots` + `diary_card_renders` 테이블 |
| V45 | `V45__add_user_telegram_links_and_settings.sql` | `user_telegram_links` (chat_id 매핑) + `user_notification_settings` (delivery time / channel / weekday_only) |
| V46 | `V46__extend_daily_briefings.sql` | 기존 `daily_briefings` 테이블에 `briefing_type`, `sent_via`, `sent_at`, `delivery_status` 컬럼 추가 |

### 10.1 V46 상세 (가장 중요)

기존 `daily_briefings` 테이블은 V17에서 만들었지만 서비스 레이어가 없다. F1~F4가 모두 이 테이블을 *통합 발송 로그*로 사용한다.

```sql
ALTER TABLE daily_briefings
  ADD COLUMN briefing_type VARCHAR(30) NOT NULL DEFAULT 'WHY_MOVED',
    -- 'WHY_MOVED' | 'MORNING_SIGNAL' | 'SILENT_MOVE' | 'WEEKLY_THESIS'
    -- | 'DAILY_DIARY' | 'WEEKLY_RECAP' | 'YEARLY_WRAPPED'
  ADD COLUMN trigger_summary JSONB,                  -- trigger detail (T1, T5 등)
  ADD COLUMN sent_via JSONB DEFAULT '[]'::JSONB,     -- ["telegram", "email"]
  ADD COLUMN sent_at TIMESTAMP,
  ADD COLUMN delivery_status VARCHAR(20) DEFAULT 'PENDING',
    -- 'PENDING' | 'REVIEWING' | 'APPROVED' | 'SENT' | 'FAILED' | 'SUPPRESSED'
  ADD COLUMN thesis_impact_summary JSONB;            -- {impact, confidence, reasoning}

CREATE INDEX idx_briefings_user_type_date
  ON daily_briefings(user_id, briefing_type, briefing_date);
CREATE INDEX idx_briefings_delivery_status
  ON daily_briefings(delivery_status) WHERE delivery_status IN ('PENDING','REVIEWING');
```

---

## 11. API 신규/변경 명세

### 11.1 신규 API (F1~F4 통합)

| 메서드 | 경로 | 용도 | F |
|---|---|---|---|
| POST | `/api/v1/theses` | thesis 생성/업데이트 (user_id + stock_code + thesis_text) | F3 |
| POST | `/api/v1/theses/extract-keywords` | thesis_text → 키워드 추출 (Ollama bge-m3 anchor 매칭) | F3 |
| GET | `/api/v1/theses/{user_id}` | 사용자의 모든 thesis 조회 | F3 |
| GET | `/api/v1/theses/weekly-report/{user_id}/{week}` | 주간 가설 변화 리포트 | F3 |
| GET | `/api/v1/briefings` | 사용자 brief 리스트 (type/date 필터) | F1·F2·F3·F4 |
| GET | `/api/v1/briefings/{id}` | brief 단건 + thesis_impact_summary 포함 | 동일 |
| GET | `/api/v1/diary/{user_id}/{date}` | 일일 다이어리 카드 데이터 | F4 |
| GET | `/api/v1/diary/{user_id}/weekly/{week}` | 주간 recap 데이터 | F4 |
| GET | `/api/v1/diary/{user_id}/yearly/{year}` | yearly Wrapped 데이터 | F4 |
| GET | `/api/og/diary/[type]/[date]/[userId]` (Next.js) | 카드 PNG 1080×1350 | F4 |
| POST | `/api/v1/notification-settings` | 알림 시간/채널 설정 | F2 |
| POST | `/api/v1/telegram/link` | Telegram chat_id 등록 (봇이 `/start` 받을 때) | 횡단 |
| POST | `/api/v1/feedback` | 👍👎🚩 피드백 + UTM 추적 | 횡단 |

### 11.2 변경 API

- `POST /api/v1/watchlist` — 기존 등록 API에 `thesis_text` (optional) 필드 추가. 응답에 `extracted_keywords` 포함.
- `GET /api/v1/articles/{id}` — 응답에 `thesis_impact_summary` 추가 (사용자가 로그인한 경우, 해당 종목의 thesis 있는 경우)

---

## 12. 발송 정책 — 메시지 폭격 방지

원칙 P4의 구체화. F1~F4가 모두 발동하면 사용자가 하루에 받을 수 있는 메시지가 너무 많다.

### 12.1 사용자별 발송 캘린더

신규 application: `application/notification/DispatchCalendarService.kt`

```kotlin
fun shouldDispatch(userId: Long, briefing: Briefing, now: ZonedDateTime): DispatchDecision {
    val recent = repo.findRecentSent(userId, since = now.minusHours(24))
    val tier = userService.tier(userId)  // FREE | PRO | PRO_PLUS
    val capPerDay = when (tier) { FREE -> 3; PRO -> 8; PRO_PLUS -> Int.MAX_VALUE }
    
    // 1. 일일 cap 초과?
    if (recent.size >= capPerDay) return SuppressDecision("Daily cap reached")
    
    // 2. 같은 종목 같은 trigger 30분 dedupe
    val dupKey = "${briefing.stockCode}:${briefing.triggerType}"
    if (recent.any { "${it.stockCode}:${it.triggerType}" == dupKey && 
                     it.sentAt.isAfter(now.minusMinutes(30)) }) {
        return SuppressDecision("Dedup window")
    }
    
    // 3. Morning Signal 직후 30분 안에 Silent Move 발동 → 묶어서 보내기 (Stage 2+)
    // (구현은 Stage 2)
    
    // 4. Wake 시간 존중: Free는 09:00~22:00만, Pro는 사용자 설정
    if (!withinWakeWindow(userId, now)) return DeferDecision(nextWindowStart)
    
    return AllowDecision
}
```

### 12.2 우선순위

같은 시간대에 여러 briefing이 발동했을 때:

| 우선순위 | Briefing | 이유 |
|---|---|---|
| 1 | T3 (DART P0 공시) | 시간 정확, 명시적 |
| 2 | Morning Signal (08:30) | daily ritual 핵심 |
| 3 | T1+T2 결합 | 가격 + 거래량은 강한 신호 |
| 4 | Silent Move (F1) | 새로운 wow, 신중히 |
| 5 | T1 단독 | |
| 6 | T4 (집중 보도) | |
| 7 | T5 (Decoupling) | |
| 8 | Daily Diary (15:30) | 정보보다 narrative |
| 9 | Weekly recap / Thesis report | 일요일 21:00, 별도 시간대 |

### 12.3 발송 검수 큐 (Stage 1)

`daily_briefings.delivery_status = 'REVIEWING'`인 row를 어드민이 5분 SLA로 처리:
- 승인 → `APPROVED` → 발송
- 수정 → 텍스트 편집 후 `APPROVED`
- 폐기 → `SUPPRESSED`

기존 어드민 큐레이션 UI(`/dashboard/curation`) 재활용. `briefing_type` 필터 추가.

---

## 13. LLM 프롬프트 변경 — Thesis Scorer / Morning Curator

### 13.1 Morning Curator (F2)

`prompt_templates` 테이블에 신규 row:

```yaml
key: MORNING_SIGNAL_V1
layer: GENERATION
version: 1
content: |
  [역할] 한국 retail 투자자를 위한 장 시작 30분 전 brief 작성 어시스턴트.
  
  [톤]
  - 차분함, 정직함. "확실", "보장", "추천" 단어 금지.
  - "~로 추정됩니다", "~할 가능성이 있습니다" 사용.
  - 단언 금지. 환각 금지.
  
  [입력]
  - 사용자 watchlist: {watchlist_with_thesis}
  - 미국시장 종가 변동: {us_peer_returns}
  - 오늘 일정 (실적/공시): {scheduled_events_today}
  - 어제 trigger 잔여: {yesterday_briefs_summary}
  
  [출력 형식 JSON]
  {
    "top3_catalysts": [
      {"order": 1, "title": "...", "summary": "...", "tone": "cool|warn|cold"},
      {"order": 2, "title": "...", "summary": "...", "tone": "..."},
      {"order": 3, "title": "...", "summary": "...", "tone": "..."}
    ],
    "daution_of_the_day": "...50자 이내, 추정 표현 사용, '주의'/'관찰' 톤"
  }
  
  3가지를 고를 때 우선순위: 미장 갭 임팩트 큰 종목 > 오늘 실적/공시 예정 종목 > 어제 강한 trigger 잔여.
  3가지가 모두 같은 종목이면 분산해서 다시 고름.
```

### 13.2 Thesis Scorer (F3)

```yaml
key: THESIS_IMPACT_SCORER_V1
layer: CLASSIFICATION
version: 1
content: |
  [역할] retail 투자자의 투자 가설(thesis)과 시장 사건(brief)의 정합성 평가자.
  
  [제약]
  - 단언 금지. 환각 금지.
  - confidence < 0.6이면 무조건 "REVIEW_NEEDED" 또는 "UNRELATED".
  - reasoning은 1줄 50자 이내.
  - thesis 키워드와 brief가 직접 매칭되지 않으면 UNRELATED를 우선 고려.
  
  [4가지 라벨]
  - STRENGTHEN: thesis가 강화됨. 직접적 강화 사건 발생.
  - WEAKEN: thesis가 약화됨. 가설의 핵심 전제가 부정됨.
  - UNRELATED: thesis와 직접 관련 없음. (가장 흔한 답)
  - REVIEW_NEEDED: 누적 약화 시그널 다수 (호출자가 결정, LLM은 무관/약화 중 선택)
  
  [입력]
  - thesis_text: {thesis_text}
  - thesis_keywords: {thesis_keywords}
  - brief_headline: {headline}
  - brief_summary: {summary_5_lines}
  - brief_cause_label: {cause}
  - brief_impact_label: {impact}
  
  [출력 JSON]
  { "impact": "STRENGTHEN|WEAKEN|UNRELATED", 
    "confidence": 0.x, 
    "reasoning": "1줄 50자 이내" }
```

### 13.3 안전 필터 (모든 LLM 출력)

모든 LLM 응답에 정규식 차단:

```kotlin
val BLOCKED_PHRASES = listOf(
    "매수", "매도", "목표가", "확실", "보장", "추천",
    "반드시", "무조건", "오를 것", "내릴 것"
)
// 응답에 포함되면 재생성. 3회 실패 시 운영자 알림.
```

기존 `OllamaContentGeneratorAdapter`의 후처리 필터를 재사용 가능.

---

## 14. 프론트엔드 라우트·컴포넌트 변경 매트릭스

### 14.1 신규 라우트

| 경로 | F | 컴포넌트 | 데이터 소스 |
|---|---|---|---|
| `/me/daily-digest` (또는 `/me/morning`) | F2 | `MorningSignalCard` + `BriefMessage variant='morning'` | `/api/v1/briefings?type=MORNING_SIGNAL` |
| `/me/settings` | F2 (횡단) | `NotificationSettingsForm` | `/api/v1/notification-settings` |
| `/me/thesis-report` | F3 | `WeeklyThesisCard` (디자인의 `ThesisWeeklyCard` 그대로) | `/api/v1/theses/weekly-report` |
| `/me/diary` | F4 | `DiaryCalendar` (월 단위 카드 그리드) | `/api/v1/diary/{userId}` |
| `/me/diary/[date]` | F4 | `DailyDiaryCard` (디자인 그대로) | `/api/v1/diary/{userId}/{date}` |
| `/me/diary/weekly/[week]` | F4 | `WeeklyRecapCard` (디자인 그대로) | `/api/v1/diary/{userId}/weekly/{week}` |
| `/me/diary/wrapped/[year]` | F4 | `YearlyWrapped` (다중 카드 슬라이드) | `/api/v1/diary/{userId}/yearly/{year}` |
| `/api/og/diary/[type]/[date]/[userId]` | F4 | Next.js `ImageResponse` | 동일 데이터 |

### 14.2 확장 컴포넌트

| 파일 | 변경 |
|---|---|
| `/src/features/why-moved/components/BriefMessage.tsx` | `variant` prop 확장: `silent` / `morning` / `diary-daily` / `diary-weekly` / `wrapped` 추가. `thesisImpact` prop 추가. |
| `/src/features/why-moved/components/CauseChips.tsx` | `📡 Silent Move` 칩 추가 (cool tone) |
| `/src/features/why-moved/components/ImpactChip.tsx` | `🌅 Morning` 칩 추가 |
| `/src/features/watchlist/components/AddStockModal.tsx` | `thesis` textarea + keyword chips 추가 |
| `/src/features/watchlist/components/WatchlistTable.tsx` | `thesis` 컬럼 + 최근 thesis_impact chip 추가 |
| `/src/features/why-moved/components/OnboardingFlow.tsx` | step 추가: `thesis-input` (watchlist 추가 직후) + `notification-settings` (마지막 단계) |
| `/src/app/me/layout.tsx` | 사이드바에 `일일 다이제스트` · `가설 트래커` · `다이어리` · `설정` 4개 추가 |

### 14.3 신규 컴포넌트

| 컴포넌트 | 위치 | F |
|---|---|---|
| `ThesisDeltaChip` | `/src/features/thesis/components/ThesisDeltaChip.tsx` | F3 |
| `ThesisInputCard` | `/src/features/thesis/components/ThesisInputCard.tsx` (디자인의 `ThesisInputCard` 그대로) | F3 |
| `WeeklyThesisCard` | `/src/features/thesis/components/WeeklyThesisCard.tsx` (디자인의 `ThesisWeeklyCard`) | F3 |
| `SilentMoveCompareCard` | `/src/features/why-moved/components/SilentMoveCompareCard.tsx` (peer-vs-self 비교 시각화) | F1 |
| `MorningSignalCard` | `/src/features/briefings/components/MorningSignalCard.tsx` | F2 |
| `NotificationSettingsForm` | `/src/features/settings/components/NotificationSettingsForm.tsx` | F2 |
| `DailyDiaryCard`, `WeeklyRecapCard`, `YearlyWrapped` | `/src/features/diary/components/*.tsx` (디자인 그대로) | F4 |
| `DiaryCalendar` | `/src/features/diary/components/DiaryCalendar.tsx` | F4 |

---

## 15. 디자인 토큰 매핑

디자인 PO 문서가 정의한 색 토큰을 기존 `globals.css`에 매핑:

| PO 문서 토큰 | OKLCH | 기존 매핑 | 용도 |
|---|---|---|---|
| `pos` | `oklch(0.55 0.10 178)` 차분한 청록 | 신규 추가 `--chip-pos` | F3 ▲ 강화, F1 긍정 (참고) |
| `neg` | `oklch(0.58 0.16 28)` 차분한 적색 | 신규 추가 `--chip-neg` | F3 ▼ 약화 |
| `warn` | `oklch(0.72 0.13 85)` 차분한 황색 | 신규 추가 `--chip-warn` | F3 ⚠ 재고 필요, F2 daution |
| `cold` | `oklch(0.62 0.07 245)` 차분한 청 | 신규 추가 `--chip-cold` | F2 정보 칩, Silent Move |
| `obs` | `oklch(0.65 0 0)` 무채색 | 기존 `--muted-foreground`에 근접 | F3 — 무관, F1 관찰 |
| `p0/p1/p2` | 우선순위 칩 | 신규 | 어드민/내부 사용 |

기존 `globals.css`는 `oklch` 기반이므로 추가 변수만 정의하면 됨. 충돌 없음.

**다크 모드**: 모든 토큰의 lightness만 반전. `pos` 다크는 `oklch(0.75 0.10 178)` 식으로 톤만 올림.

---

## 16. 로드맵 — 6개월 트랙별 (PO 문서 기반)

PO 문서의 6개월 Gantt를 기존 `20260525-why-moved-wedge-v2-prd.md` 로드맵과 합침:

```
M1 · Jun (Week 1-4)    Stage 0~1 — Concierge MVP + 자동화 MVP
  ─ T1+T3 트리거 (v2 PRD §11)
  ─ [신규] V41 peer_groups + V46 daily_briefings 확장
  ─ [신규] Telegram 발신 어댑터
  ─ F2 morning brief MVP (수동 발송, 20명 concierge)
  → Go/No-Go: morning brief 오픈율 40%+, 7일 retention 30%+

M2 · Jul (Week 5-8)    Stage 1 — F2 자동화
  ─ ScrapingScheduler에 08:25 / 08:30 cron 추가
  ─ MorningCurator LLM 프롬프트 튜닝
  ─ Email 인프라 (Postmark 셋업)
  ─ /me/settings 페이지
  → Go/No-Go: D1 retention +10pp 측정 (PO 가설은 +15pp)

M3 · Aug (Week 9-12)   Stage 2 — F1 Silent Move
  ─ peer 그룹 시드 완성 (200종목 × 5 peer)
  ─ Sector ETF 가격 수집
  ─ T1·T5 트리거 v2 PRD 구현 + Silent Move detector
  ─ Stock intraday 분봉 강화 (lazy → 5분 cron)
  ─ Why Moved? brief에 SilentMove variant 추가
  → Go/No-Go: Silent Move 알림 👎 < 15%, 클릭률 30%+

M4 · Sep (Week 13-16)  Stage 2 — F2 정착 + 뉴스레터/포맷 AB
  ─ Morning Signal A/B (Telegram 단독 vs Email 동시)
  ─ Brief 포맷 AB (3 vs 5 catalysts)
  ─ T2/T4 트리거 추가 (v2 PRD)
  → Go/No-Go: WMBR 100+ (v2 Stage 2 목표)

M5 · Oct (Week 17-20)  Stage 2 — F3 Thesis Tracker
  ─ V43 user_theses 마이그레이션
  ─ Thesis 입력 UX (AddStockModal 확장)
  ─ Thesis Scorer LLM 프롬프트
  ─ Inline footer (BriefMessage 확장)
  ─ Weekly report (일 21:00 cron)
  → Go/No-Go: 입력률 60%+, footer 정확도 (👎 < 20%)

M6 · Nov (Week 21-24)  Stage 3 — 유료화 + F4 다이어리 MVP
  ─ Stripe/토스페이먼츠 결제
  ─ Free/Pro/Pro+ tier 분기
  ─ V44 portfolio_daily_snapshots
  ─ F4 Daily card (15:30 cron) + Weekly recap (일 21:00)
  ─ /api/og/diary/* 라우트
  → Go/No-Go: 무료→유료 3%+, MRR ₩2M+

(Dec)                  F4 Yearly Wrapped 12/31 캠페인
  ─ 12/31 23:00 cron, viral 캠페인 준비
  ─ 카톡/인스타 공유 카드 최적화
```

PO 문서의 Roadmap section과 거의 일치. 다만 **Email 인프라를 M2로 앞당김** (F2가 의존하기 때문). 그리고 **유료화를 M6로 묶음** (PO 문서엔 명시 없지만 v2 PRD Stage 3과 정합).

---

## 17. 성공 지표 (각 F별 + 통합 North Star)

### 17.1 통합 North Star (변경 없음)

> **WMBR (Weekly Moved-Brief Recipients)** — 주 2회 이상 brief를 열람한 활성 사용자 수
> (v2 PRD §19)

### 17.2 wow별 보조 지표

| F | 지표 | 측정 방법 | Stage 2 목표 |
|---|---|---|---|
| F2 | Morning Signal D1 retention 차이 | 수신군 vs 미수신군 다음날 활성 차이 | +10pp |
| F2 | Morning Signal 오픈율 | Telegram message read receipt | 50%+ |
| F2 | "오늘의 주의 1가지" 클릭률 | inline action 클릭 | 25%+ |
| F1 | Silent Move 알림 클릭률 | peer 비교 버튼 클릭 | 30%+ |
| F1 | Silent Move 공유율 | 📤 버튼 | 5%+ |
| F1 | 👎 비율 | feedback | < 15% |
| F3 | Thesis 입력률 | watchlist에 thesis 있는 비율 | 60%+ |
| F3 | Inline footer 👎 | thesis chip에 대한 👎 | < 20% |
| F3 | Weekly report 오픈율 | URL 클릭 | 35%+ |
| F4 | Daily diary 오픈율 | 카드 보기 | 40%+ |
| F4 | Weekly recap 공유율 | 공유 카드 URL UTM | 10%+ |
| F4 | Yearly Wrapped 카톡 공유율 | UTM `utm_medium=diary_yearly` | 25%+ (M6) |

### 17.3 의도적으로 무시할 vanity metrics

(v2 PRD §19.4와 동일) — 수집된 기사 수, 소스 수, 생성된 콘텐츠 수, AI 요약 건수, 어드민 화면 수.

---

## 18. 리스크와 완화

| # | 리스크 | 영향도 | 완화 |
|---|---|---|---|
| R1 | F2 Morning Signal 품질 낮음 → daily ritual 자리 못 잡음 | **CRITICAL** | Stage 0 concierge 운영자 직접 5분 검수. 품질 70% 미달 시 자동화 보류. |
| R2 | F1 Silent Move false positive 다발 | **HIGH** | peer 그룹 시드 품질이 전부. 200종목 수동 검수 + Stage 1 모든 알림 운영자 검수. |
| R3 | Thesis Scorer 환각 → 잘못된 ▲강화/▼약화 단언 | **HIGH** | confidence threshold 0.7 고정. 모든 라벨에 reasoning 첨부 — 사용자가 검토 가능. ⚠재고 필요 라벨로 hedge. |
| R4 | 메시지 폭격 → unsubscribe | HIGH | §12 발송 정책. 일일 cap. 사용자 토글. |
| R5 | LLM 비용 폭증 | MEDIUM | Ollama 로컬 우선. OpenAI 폴백은 *명시적 토글*로 제어. 활성 1000명 가정 시 일 5,000 호출 = 약 $30/일. |
| R6 | Email 발송 도달률 낮음 (스팸 분류) | MEDIUM | Postmark 사용, SPF/DKIM/DMARC 셋업. 발송 도달률 모니터링. |
| R7 | F4 카드 이미지 렌더 부하 | LOW | Vercel ImageResponse 무료 한도(월 1,000 호출) 내 가능. 캐시 적극 활용. Yearly Wrapped는 사전 generation. |
| R8 | Yearly Wrapped 12/31 timing | LOW | 12월 1주차에 dry run, 12/15 베타 발송, 12/31 본 발송. |
| R9 | 비공개 데모 단계인데 viral 시도? | MEDIUM | CLAUDE.md 정책상 외부 공유 카드는 Pro+ 한정, 그 외는 in-app 미리보기만 제공. Vercel Authentication으로 공개 노출 차단 유지. **Production 배포는 별도 의사결정 필요.** |
| R10 | 한국 휴장일 캘린더 누락 | LOW | KRX 공식 휴장일 캘린더 시드 + 신정·설·추석 등 lunar holiday 라이브러리 사용. |
| R11 | Telegram bot 동일 토큰이 인바운드 스크래핑과 발신을 겸함 | LOW | Telegram Bot API는 동시 인바운드/아웃바운드 OK. 다만 `getUpdates` long polling이 webhook과 충돌 — 발신은 sendMessage(REST)이므로 충돌 없음. |
| R12 | 카카오톡 미리보기 잘림 | LOW | 디자인 핸드오프의 1080×1350 비율 + 핵심 정보 위쪽 60% 안에 배치 원칙 준수. |

---

## 19. Open Questions (PO 문서 Q1~Q6 + 코드 관점 추가)

PO 문서가 던진 6개 + 코드 관점에서 추가 8개.

### PO 문서 Q (그대로 채택)

| Q | 내용 | Owner |
|---|---|---|
| Q1 | "왜 안 움직였지?" 컨셉을 retail 5명 인터뷰로 검증 | PO + UXR |
| Q2 | F2 morning brief 1통/유저/일 × 활성. LLM 비용 손익분기 계산 | PO + Eng |
| Q3 | Thesis 입력 — 1줄 freeform vs 구조화 폼 | Design |
| Q4 | Diary viral 채널 — 카톡 vs 스레드 vs 인스타. 카드 비율 확정 | Growth |
| Q5 | F1 silent move false positive 임계 정의 v1 | PO + Data |
| Q6 | 발송 시점 통합 — F2(08:30) / 일반 brief / F3(일 21:00) / F4(15:30) — 사용자 메시지 폭격 정책 | PO |

### 코드 관점 추가 Q (이 PRD에서 신규 발의)

| Q | 내용 | Owner |
|---|---|---|
| Q7 | Sector ETF 가격 데이터 소스 — KRX API 직접 vs Yahoo Finance 우회 | Eng |
| Q8 | 미장 peer 매핑 50종목 수동 시드 — 시드 데이터 작성자는? | PO + Eng |
| Q9 | Telegram chat_id 매핑 deep link — bot username, start parameter 보안 | Eng |
| Q10 | Postmark vs SendGrid vs Resend — 한국 발송 도달률 비교 (Gmail/Naver/Daum) | Eng |
| Q11 | `daily_briefings` 테이블의 `briefing_type` 추가 시 기존 row 마이그레이션 — DEFAULT 'WHY_MOVED' 적용? | Eng |
| Q12 | Stock intraday 5분 cron 부하 — 100명 × 5종목 = 500종목 분봉 fetch. Yahoo rate limit? | Eng |
| Q13 | 카드 이미지 PNG 캐시 — Vercel CDN vs S3 + CloudFront. CLAUDE.md 비공개 정책상 어떤 게 안전? | Eng + PO |
| Q14 | Thesis 입력 UI — onboarding 1회만? watchlist 추가 시마다? Stage 1 KPI로 입력률 측정 | PO + Design |

---

## 20. 검증 체크리스트

각 Stage 종료 시 PO가 확인:

### Stage 1 종료 (M2 말, F2 자동화 완료)

- [ ] Telegram 발신 어댑터 정상 동작 (10명 테스트 발송 성공)
- [ ] 08:30 KST cron 정시 발송 (Asia/Seoul 타임존 정확)
- [ ] MorningCurator LLM 출력에 금지 표현(매수/매도/목표가) 0건
- [ ] 운영자 검수 큐가 어드민에서 보임 (`briefing_type` 필터 동작)
- [ ] watchlist < 3종목 fallback 동작 (시장 전체 brief)
- [ ] 토·일 자동 미발송 (cron 표현 정확)
- [ ] Postmark Email 발송 도달률 측정 (Gmail/Naver/Daum 각 5통)

### Stage 2 종료 (M5 말, F1 + F3 완료)

- [ ] peer 그룹 시드 — 핵심 200종목 모두 peer 1개 이상
- [ ] Silent Move detector 일일 발동 횟수 측정 (false positive ratio)
- [ ] Thesis 입력 UX — watchlist 추가 흐름에서 60% 입력 (PO 목표)
- [ ] ThesisScorer 결과 분포 — STRENGTHEN 30% / WEAKEN 15% / UNRELATED 50% / REVIEW_NEEDED 5% 목표
- [ ] Inline footer 칩이 모든 brief variant에 일관되게 보임
- [ ] Weekly report 21:00 일요일 cron 동작

### Stage 3 종료 (M6 말, F4 daily/weekly + 유료화)

- [ ] portfolio_daily_snapshots 매일 15:30 정확히 채워짐
- [ ] DailyDiaryCard 카드 이미지 1080×1350 정확 (디자인 핸드오프와 시각 일치)
- [ ] 카톡 미리보기 잘림 없음
- [ ] OG 카드 URL이 Vercel Authentication 통과 (CLAUDE.md 비공개 정책)
- [ ] 무료→유료 3%+ 전환 확인 (실제 결제 시도 기준)

### 12/31 Yearly Wrapped 발송

- [ ] 12월 1주차 dry run, 12/15 베타 5명 발송, 12/31 본 발송
- [ ] 카드 6~10장 모두 personal data 정확
- [ ] 가설 적중률 계산식 사전 합의 (PO + Data Q14)
- [ ] viral 캠페인 트래킹 (UTM, 전환 funnel)

### 횡단 (모든 Stage)

- [ ] 모든 메시지 하단 면책 고지 ("본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.")
- [ ] 모든 brief에 `🤖 AI 자동 생성` 뱃지
- [ ] iPhone SE (375×667)에서 BriefMessage 모든 variant 가로 스크롤 없음
- [ ] 다크모드 텍스트 contrast WCAG AA
- [ ] CLAUDE.md 비공개 데모 정책 — SEO 메타 추가 ❌, ads.txt ❌, JSON-LD ❌

---

## 21. 변경 이력

| 버전 | 일자 | 내용 |
|---|---|---|
| v1.0 | 2026-05-25 | 최초 작성 — Claude Design 핸드오프 `wm_PO_wow_moments.html` PO 문서를 기존 코드베이스 위에 매핑. 신규 인프라 5종 정의, V41~V46 마이그레이션, F1~F4 × 기존 자산 매트릭스, 6개월 통합 로드맵. |

---

## 부록 A — 디자인 핸드오프 파일 매핑

작업 시 참고할 디자인 산출물 위치:

| 디자인 파일 | 이 PRD에서의 용도 |
|---|---|
| `telenews-design-system/project/preview/wm_PO_wow_moments.html` | F1~F4 wow 모먼트 PO Working Doc (이 PRD의 출발점) |
| `telenews-design-system/project/ui_kits/why-moved/PO-wow/PoDoc.jsx` | TldrRow / CeilingSection / FrameworkSection 시각 컨셉 |
| `telenews-design-system/project/ui_kits/why-moved/PO-wow/Features12.jsx` | F1 Mockup (Silent Move Telegram), F2 Mockup (Morning Signal Telegram) |
| `telenews-design-system/project/ui_kits/why-moved/PO-wow/Features34.jsx` | F3 ThesisInputCard / ThesisInlineFooter / ThesisWeeklyCard, F4 DailyDiaryCard / WeeklyRecapCard / Yearly preview |
| `telenews-design-system/project/ui_kits/why-moved/PO-wow/Roadmap.jsx` | 우선순위 매트릭스 + 6개월 Gantt + Open Questions |
| `telenews-design-system/project/preview/wm_H1_hero_desktop_A.html` etc. | H1 랜딩 (Why Moved? landing) — F2 morning signal 진입로 디자인에 참고 |
| `telenews-design-system/project/preview/wm_H2_telegram_*.html` | H2 Brief 메시지 4 variants × Telegram light/dark — F1·F2·F3 brief에 그대로 적용 |
| `telenews-design-system/project/preview/wm_H2_email_*.html` | H2 Email variants — F2 email + F3 weekly report email + F4 yearly email에 그대로 적용 |
| `telenews-design-system/project/preview/wm_H3_share_*.html` | H3 1080×1350 + 1200×630 + 1080×1920 공유 카드 — F4 카드 디자인 베이스 |
| `telenews-design-system/project/preview/wm_H4_onboarding_*.html` | H4 onboarding 3-step — F3 thesis 입력 step 추가 가이드 |
| `telenews-design-system/project/colors_and_type.css` | 디자인 토큰 CSS 변수 — frontend `globals.css`에 추가 |

---

## 부록 B — 기존 PRD와의 관계

| PRD | 이 PRD에서의 위치 |
|---|---|
| `multi-source-investment-insight-prd.md` (최상위) | Stage 4에서 "확장"의 비전. 이 PRD는 그 비전의 *축소된 wedge* 위에 *wow*를 얹는 작업. |
| `20260525-disclosure-briefing-wedge-prd.md` (v1) | T3 트리거의 원형. 이 PRD는 v1의 모든 safe-by-design 원칙(저작권, 검수, 면책)을 그대로 유지. |
| `20260525-why-moved-wedge-v2-prd.md` (v2) | T1~T5 트리거 정의. 이 PRD는 v2 위에 F1(=T1+T5의 *반대 해석*), F2(=morning ritual), F3(=메타인지 가로 라벨), F4(=narrative 마무리)를 얹음. |
| `20260524-mobile-redesign-brief-for-claude-design.md` | 모바일 뉴스피드 리디자인 — 이 PRD와 *별개*. 두 wedge가 공존(Why Moved + 일반 피드)할지 결정 필요 (CLAUDE.md 비공개 데모 정책상 둘 다 노출 OFF 가능). |
| `20260525-why-moved-design-brief-for-claude-design.md` | Trustworthy & Calm 톤 정의. 이 PRD의 모든 LLM 프롬프트와 컴포넌트는 이 톤을 따름. |

---

## 결론

> **"움직임은 시작이고, 설명은 우리가 한다."**
>
> v2 wedge가 *움직임을 설명*하는 reactive 제품이라면, 이 통합 PRD는 그 위에 4가지 wow를 얹어 **매일 기다려지는 제품**으로 만든다.
>
> - F2가 daily ritual을 자리잡고
> - F1이 차별화 명확한 AHA를 던지고
> - F3가 시간이 지날수록 가치를 누적시키고
> - F4가 한 장의 카드로 외부에 노출되는 viral 모먼트를 만든다.
>
> 코드 관점에서 보면, *80%가 이미 있는 것*이다. 만들어야 할 것은 5종 — peer/sector 매핑, Telegram 발신, Email 인프라, Thesis 도메인, Diary 도메인. 나머지는 기존 자산을 *제자리*로 옮기는 작업.
>
> 비공개 데모 단계(CLAUDE.md)라는 운영 제약 안에서, Stage 1(F2 자동화) → Stage 2(F1·F3) → Stage 3(F4 + 유료화)의 6개월 로드맵으로 끊는다. 각 stage 종료 시 PO가 §20 체크리스트로 검증하고, 통과 시에만 다음 stage로 이행.
>
> **wow는 한 종류가 아니다.** AHA·DAILY·DEEP·VIRAL 네 카테고리가 retention 곡선의 다른 구간을 잡는다 — 그래서 4가지 후보를 *동시에* 시작하지 않고 *순서*로 쌓는다.
