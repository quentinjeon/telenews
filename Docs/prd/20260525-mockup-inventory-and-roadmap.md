# 📋 Mockup Inventory + 우선순위 Roadmap (P0~P3)

**버전**: v1.0
**작성일**: 2026-05-25
**작성자**: Product
**상태**: 실행 가이드
**관련 PRD**:
- [`20260525-why-moved-wedge-v2-prd.md`](./20260525-why-moved-wedge-v2-prd.md) — wedge 정의, T1~T5 트리거
- [`20260525-wow-moments-integration-prd.md`](./20260525-wow-moments-integration-prd.md) — F1~F4 + gap analysis
- [`20260525-roles-and-tenancy-prd.md`](./20260525-roles-and-tenancy-prd.md) — 역할 모델
- [`20260526-f1-f2-blog-agent-integration-prd.md`](./20260526-f1-f2-blog-agent-integration-prd.md) — Blog + Agent loop

---

## 한 줄 요약

> 현재 프론트는 wedge IA 완성 + 50개 가까운 mockup이 살아있는 상태. **백엔드의 5종 (트리거·원인추정·Brief 생성·Telegram 발신·Brief 저장) 이 P0**. 이게 완료되어야 mockup이 실제 데이터로 교체된다. F1·F3·F4는 P1~P2 (병렬 개발자).

---

## 1. 현재 상태 (검증된 사실)

### 1.1 동작하는 것 ✅

| 영역 | 상태 |
|---|---|
| **마케팅 wedge** (`/`, `/preview`, `/onboarding`, `/b/[id]`) | 디자인 완성, 인터랙션 동작 |
| **회원가입 → 온보딩 → /me 흐름** | DB 가입 + watchlist 저장까지 end-to-end ✅ |
| **역할 게이트** (USER/ADMIN/Anonymous) | useRequireRole 훅 + AdminOnly 래퍼 |
| **백엔드 인프라** | MySQL, Redis, Kafka, Ollama 모두 가동 중 |
| **백엔드 API** | watchlist CRUD, stocks list/detail/timeline/clusters, auth |
| **DART 수집** | 10분 cron, 정상 동작 |
| **RSS 수집 + bge-m3 클러스터링** | 정상 동작 (어드민 큐레이션 워크플로우) |
| **Telegram 인바운드 수집** | `TelegramBotAdapter.scrapeChannel()` |

### 1.2 누락 (실제 Brief 발송에 필요한 백엔드 5종) ❌

| 모듈 | 위치 | 상태 |
|---|---|---|
| Trigger Engine (T1~T5) | `application/trigger/*` | **미존재** — v2 PRD §9에 정의만 있음 |
| Attribution Engine | `application/trigger/attribution/*` | **미존재** — v2 PRD §9.3 가중치표만 |
| Brief Generator (LLM 파이프라인) | `application/briefing/*` | **미존재** — 기존 ollama 어댑터는 있음 |
| Telegram Outbound Adapter | `infrastructure/telegram/TelegramBotAdapter.kt` 의 `sendMessage()` | **미존재** — 인바운드만 |
| Brief 저장 (Service + Repository) | `daily_briefings` 테이블 (V17) | **스키마만 존재**, Service/Repository ❌ |

---

## 2. Mockup Inventory (전수 조사)

총 ~50개의 mockup/placeholder/stub. 5개 그룹으로 분류.

### 2.1 그룹 A — Sample Brief 데이터 (✋ 가장 큰 mockup 덩어리)

| 파일 | 내용 | 어디서 쓰임 |
|---|---|---|
| `features/why-moved/data/briefs.ts` `BRIEFS = {A,B,C,D}` | 4개 specimen brief (verbatim from PRD §5.2) | landing PhoneTGFrame, /preview, /me 인박스, /onboarding Step3 미리보기, /b/[id], wow-moments showcase |
| `app/me/page.tsx` `SAMPLE_BRIEFS` | `BRIEFS.A,C,B,D` 배열 | /me 인박스 4건 표시 |
| `app/b/[id]/page.tsx` `resolveBrief()` | `BRIEFS[key]` lookup (A/B/C/D 만) | 공유 URL `/b/A,B,C,D` 만 동작 |

**무엇으로 교체?**
- 실제 `daily_briefings` 테이블 + `GET /api/v1/briefings` API
- /b/[id] 는 `GET /api/v1/briefings/{id}` (공개 — `share_token` 컬럼으로 보안)

### 2.2 그룹 B — F1~F4 Coming Soon stubs

| 파일 | 표면 | 무엇을 보여주나 |
|---|---|---|
| `app/me/daily-digest/page.tsx` | F2 Morning Signal | `<ComingSoon feature="F2" />` placeholder |
| `app/me/thesis-report/page.tsx` | F3 Thesis Tracker | `<ComingSoon feature="F3" />` |
| `app/me/diary/page.tsx` | F4 Portfolio Diary | `<ComingSoon feature="F4" />` |
| `app/me/settings/page.tsx` | 알림 설정 (횡단) | `<ComingSoon feature="횡단" />` |
| `features/why-moved/components/ComingSoon.tsx` | 공용 placeholder 카드 | "곧 도착합니다" + PRD § 링크 |

**무엇으로 교체?** — wow-moments PRD §14.1 의 신규 컴포넌트 (다른 개발자 영역)

### 2.3 그룹 C — Marketing 페이지의 가짜 수치

| 위치 | 하드코딩 값 | 무엇이어야 하나 |
|---|---|---|
| `LandingHero.tsx:306` Eyebrow | `"오늘 4,318건 트리거 분석 중"` | 백엔드 카운터 `/api/v1/stats/triggers/today` |
| `LandingHero.tsx:276` Trust line | `"오늘만 4,318건 분석"` | 동일 |
| `LandingHero.tsx:614` Closing CTA | `"오늘 4,318건의 종목 움직임..."` | 동일 |
| `TelegramBubble.tsx:92` bot time | `"bot · 14:32"` | brief.timeISO 또는 그대로 (시각 데모니 OK) |
| `PhoneTGFrame.tsx:50,64` 폰 시계 | `"14:32"`, `"14:32 ✓✓"` | 현재 시각 또는 그대로 (데모니 OK) |
| `OnboardingFlow.tsx:745` 임계값 hint | `"5일 변동성의 2.4σ 자동"` | 사용자별 설정 (`/me/settings` → backend) |

**무엇으로 교체?**
- Eyebrow/Trust/Closing: `GET /api/v1/stats/today` (오늘 트리거 N건) — public endpoint
- PhoneTGFrame 시계: client `Date()` 또는 그대로 (마케팅 모킹이라 영향 작음)

### 2.4 그룹 D — Onboarding의 백엔드 미연결 부분

| 위치 | 현재 동작 | 무엇이어야 하나 |
|---|---|---|
| `OnboardingFlow.tsx` Step 1 채널 선택 | 로컬 state, 백엔드 ❌ | `PUT /api/v1/users/me/settings` (channels: ['telegram','email']) |
| `OnboardingFlow.tsx` Step 1 "✈️ Telegram" 카드 | 단순 라벨 | Telegram bot deep link (`t.me/openclaw_brief_bot?start={onboarding_token}`) — 클릭 시 bot 시작 |
| `OnboardingFlow.tsx` Step 2 `SUGGESTED_STOCKS` | 하드코딩 8종목 | `GET /api/v1/stocks?limit=8&sort=trigger_today` (오늘 트리거 발생 종목) |
| `OnboardingFlow.tsx` Step 2 검색창 | 시각만, 검색 ❌ | `GET /api/v1/stocks?q={query}` (이미 backend 존재 — 호출만 추가) |
| `OnboardingFlow.tsx` Step 3 임계값 | 하드코딩 텍스트 | 사용자 변경 가능한 슬라이더 + `PUT /api/v1/users/me/settings` |
| `OnboardingFlow.tsx` Step 3 미리보기 | `BRIEFS.A` 고정 | 사용자가 1번째로 선택한 종목 기반 가상 brief (또는 그대로 — 마케팅 데모) |

### 2.5 그룹 E — F1~F4 Mockup 카드 (wow-moments showcase 내부)

`/preview/wow-moments` 페이지 안의 inline 카드들. 다른 개발자가 실제 컴포넌트로 만들면 swap.

| 위치 | mockup | 실제 컴포넌트 (다른 개발자) |
|---|---|---|
| `F1Mockup()` TelegramMockup | F1 Silent Move 메시지 시각 모킹 | `<TelegramBubble variant='silent' />` (wow PRD §14.2) |
| `F2Mockup()` TelegramMockup | F2 Morning Signal 메시지 시각 모킹 | `<MorningSignalCard />` (wow PRD §14.3) |
| `F3Mockup()` ThesisInputCard etc. | F3 입력/footer/weekly 모킹 | `<ThesisInputCard />`, `<ThesisDeltaChip />`, `<WeeklyThesisCard />` (wow PRD §14.3) |
| `F4Mockup()` DiaryDailyCard etc. | F4 daily/weekly/yearly 카드 시각 모킹 | `<DailyDiaryCard />`, `<WeeklyRecapCard />`, `<YearlyWrapped />` (wow PRD §14.3) |

### 2.6 추가 mockup 영역 — 백엔드 도메인 부재

`(admin)/dashboard/*` 안의 일부 어드민 화면도 *현재 동작하지만 데이터가 없으면 빈 상태*. 직접 mockup 은 아니나 P0 백엔드 다 깔리면 자연스럽게 채워짐.

---

## 3. 우선순위 프레임워크 — 왜 이 순서인가

### 3.1 wedge 약속 vs 현재 상태

**wedge 약속**: "내 종목이 -3.2% 빠졌을 때 메시지 1통이 옵니다."

이를 위해 **백엔드의 5종 인프라**가 모두 필요. **다섯 중 하나라도 없으면 약속이 거짓이 된다.**

```
[T1 가격 변동 감지]  →  [원인 후보 수집]  →  [LLM 5줄 생성]  →  [Telegram 발송]  →  [/me 인박스에 저장]
       Trigger Engine        Attribution            BriefGenerator        OutboundAdapter       BriefRepository
```

**그래서 P0 = 이 5개.** 나머지는 모두 이 위에 얹는 것.

### 3.2 우선순위 표

| Priority | 기간 | 목표 |
|---|---|---|
| **P0** | M1 (Jun, 4주) | **wedge 약속을 1명에게라도 지키기.** Concierge MVP (20명 수동) → Stage 1 자동화 (50명) |
| **P1** | M2~M5 (Jul~Oct, 16주) | F2 자동화, F1 Silent Move, F3 Thesis, T2/T4 트리거 |
| **P2** | M6+Dec (Nov~Dec, 6주) | F4 Diary, 유료화, Yearly Wrapped 캠페인 |
| **P3** | Stage 4 (2027+) | B2B ORG, API key, PRO 티어 세분화, 일반 피드 재오픈 |

---

## 4. P0 상세 계획 — Stage 0~1 (M1, 4주)

> **목표**: 20명 → 50명에게 wedge 약속이 실제로 도착하기 시작.

### 4.1 P0 백엔드 5종 (Critical Path)

#### W1 — Foundation (Week 1)

| Task | 위치 | 의존성 | 검증 |
|---|---|---|---|
| **B0.1** Flyway V41: `stock_peer_groups` 테이블 (silent move 대비 미리 깔기) | `backend/.../db/migration/V41__*.sql` | — | `flyway info` 통과 |
| **B0.2** Flyway V46: `daily_briefings.briefing_type` + `delivery_status` + `sent_via` + `sent_at` 컬럼 추가 | 같은 폴더 | — | 기존 row migrate |
| **B0.3** `TelegramOutboundAdapter.sendMessage(chatId, text, inlineKeyboard?)` | `infrastructure/telegram/TelegramBotAdapter.kt` 확장 | TELEGRAM_BOT_TOKEN | 10명 테스트 발송 성공 |
| **B0.4** Bot user mapping — `user_telegram_links` 테이블 + deep link 생성 | V42 신규 | B0.3 | `t.me/{bot}?start={token}` 클릭 → user_id 매칭 |

**Exit Gate (W1 종료)**: Telegram bot 으로 임의 메시지를 임의 사용자에게 발송 가능.

#### W2 — Trigger + Attribution

| Task | 위치 | 의존성 |
|---|---|---|
| **B0.5** `Trigger`, `TriggerResult`, `BriefDraft` 도메인 객체 정의 | `domain/trigger/*.kt` | — |
| **B0.6** T1 Price Move detector (15분 윈도우, ±N% 또는 σ 기준) | `application/trigger/PriceMoveDetector.kt` | StockIntraday |
| **B0.7** T3 DART disclosure detector (P0 화이트리스트 15종) | `application/trigger/DartDisclosureDetector.kt` | 기존 DART 수집 |
| **B0.8** AttributionEngine (DART/RSS/sector 후보 수집 + 가중치 랭킹) | `application/trigger/attribution/AttributionEngine.kt` | B0.5~B0.7 |
| **B0.9** Stock intraday 분봉 lazy → 5분 cron 강화 | `infrastructure/scheduler/*` | Yahoo Finance API |
| **B0.10** Trigger evaluation cron `0 */1 * * * 9-15` (장중 1분마다) | scheduler 추가 | B0.6~B0.8 |

**Exit Gate (W2)**: T1 가격 변동 감지 + 원인 후보 3종 (DART, RSS, sector) 가 timestamped 로그에 찍힘.

#### W3 — Brief Generation + Storage

| Task | 위치 | 의존성 |
|---|---|---|
| **B0.11** Brief LLM 프롬프트 (Ollama qwen2.5:3b — 트리거 유형별 5종) | `prompt_templates` 테이블 (V20) 에 row 추가 | — |
| **B0.12** `GenerateBriefUseCase` — Trigger + Attribution → LLM 호출 → BriefDraft | `application/briefing/GenerateBriefUseCase.kt` | B0.11 |
| **B0.13** 안전 필터 (매수/매도/목표가/확실 등 금지어 차단 + 재생성) | `application/briefing/SafetyFilter.kt` | B0.12 |
| **B0.14** `BriefRepository` + `daily_briefings` JPA Entity | `domain/briefing/Brief.kt` + `infrastructure/persistence/BriefJpaRepository.kt` | B0.2 |
| **B0.15** `BriefService.save(brief)` + `findRecent(userId, limit)` | `application/briefing/BriefService.kt` | B0.14 |

**Exit Gate (W3)**: 임의 (사용자, 종목, 트리거) 입력으로 LLM Brief 5줄이 DB에 저장됨. 안전 필터 100% 통과.

#### W4 — End-to-end Pipeline + Operator Review

| Task | 위치 | 의존성 |
|---|---|---|
| **B0.16** `DispatchBriefUseCase` — review queue → Telegram 발송 + DB 상태 업데이트 | `application/briefing/DispatchBriefUseCase.kt` | B0.3, B0.15 |
| **B0.17** 운영자 검수 큐 — 어드민에 `briefing_type` 필터 + Approve/Reject 버튼 | `(admin)/dashboard/curation/page.tsx` 확장 | B0.15 |
| **B0.18** `GET /api/v1/briefings?userId=me&limit=20` REST endpoint | `presentation/rest/briefing/BriefController.kt` | B0.15 |
| **B0.19** `GET /api/v1/stats/today` (count of triggers today) | `presentation/rest/stat/StatController.kt` | B0.15 |
| **B0.20** end-to-end 통합 테스트 (Trigger → Attribution → Brief → Review → Telegram → Inbox) | `test/.../E2EBriefPipelineTest.kt` | 전부 |

**Exit Gate (W4 — Stage 0 종료)**:
- 운영자 1인이 20명 (PO + 친구 5명 + 텔레그램 모집 14명) 에게 수동 검수 후 Telegram 발송 가능
- 발송된 brief 가 `/me` 인박스에 자동 나타남
- Stage 0 검증 지표: 도움됨 비율 60%+ · 7일 리텐션 50%+ · 결제 의향 3명+

### 4.2 P0 프론트엔드 (백엔드와 병렬)

#### W1~W2 — UI 데이터 연결 준비

| Task | 위치 | 의존성 | 시간 |
|---|---|---|---|
| **F0.1** `briefingApi.ts` + `useBriefings()` 훅 | `features/briefings/api/*` + `hooks/useBriefings.ts` | — | 0.5d |
| **F0.2** /me 인박스에 `useBriefings()` 연결 — 실제 brief 있으면 SAMPLE_BRIEFS 대체 | `app/me/page.tsx` | F0.1, B0.18 | 0.5d |
| **F0.3** /b/[id] 를 `briefingApi.getById(id)` 호출로 변경 (sample → DB) | `app/b/[id]/page.tsx` | F0.1, B0.18 | 0.5d |
| **F0.4** Onboarding Step 2 `SUGGESTED_STOCKS` 를 `stocksApi.search()` 로 교체 (기존 backend StockController 사용) | `OnboardingFlow.tsx` + `stocksApi.ts` | — | 1d |
| **F0.5** Onboarding Step 1 — Telegram 봇 deep link 생성 + onboarding_token 발급 + bot 시작 시 매칭 | `OnboardingFlow.tsx` + `userSettingsApi.ts` | B0.4 | 1d |
| **F0.6** Landing 카운터 (`4,318건`) — `useTodayStats()` 훅으로 실제 값 표시 | `LandingHero.tsx` 3곳 + `statsApi.ts` | F0.1 변형, B0.19 | 0.5d |

#### W3 — UX 정합

| Task | 위치 | 시간 |
|---|---|---|
| **F0.7** /me 첫 진입 — 빈 인박스이지만 watchlist 있으면 "트리거 대기 중" 메시지 | `app/me/page.tsx` | 0.3d |
| **F0.8** Brief 도착 시 toast 알림 (in-app, react-query refetch interval) | `useBriefings.ts` | 0.5d |
| **F0.9** Brief 카드의 [👍][👎][🚩] 피드백 버튼 → `POST /api/v1/briefings/{id}/feedback` | `BriefMessage.tsx` 확장 (운영자 영역과 협의 필요) | 0.5d |

#### W4 — Stage 1 자동화 준비

| Task | 위치 | 시간 |
|---|---|---|
| **F0.10** Brief 도착 알림 권한 요청 (브라우저 Notification API) | `features/notifications/*` | 0.3d |
| **F0.11** 사용자 검수 큐 통과 후 자동 도착 알림 시각 표시 | `BriefMessage.tsx` | 0.3d |

### 4.3 P0 인프라 / 운영

| Task | 시간 |
|---|---|
| **I0.1** Telegram Bot 생성 (`@openclaw_brief_bot`), TOKEN 백엔드 `.env` 주입 | 0.5d |
| **I0.2** Bot webhook 또는 polling 설정 (현재 polling — 유지) | 0.5d |
| **I0.3** 20명 concierge 모집 — 텔레그램 주식방·종목토론방·지인 (운영자 1인 작업) | 1주 |
| **I0.4** 운영자 검수 SLA 모니터링 (장중 5분 이내) | 매일 |
| **I0.5** Stage 0 끝 PO 인터뷰 5명 (도움됨/안 맞음/원하는 변형) | 0.5d |

### 4.4 P0 Go/No-Go (M1 종료)

- [ ] morning brief 또는 Why Moved? brief 오픈율 40%+
- [ ] 7일 리텐션 30%+
- [ ] 도움됨 비율 60%+
- [ ] 오류 신고율 < 5%
- [ ] "이유 미확정" 비율 < 30%
- [ ] 결제 의향 (월 1만원) 3명+ 답변

미달성 시 → wedge 자체 재검토 (페르소나·트리거 임계·메시지 톤).

---

## 5. P1 상세 계획 — Stage 2 (M2~M5, Jul~Oct, 16주)

### 5.1 M2 (Jul, 4주) — F2 Morning Signal 자동화

> **소유자**: 다른 개발자 (wow PRD §5)

내가 하지 말아야 할 작업이지만, **프론트엔드 인터페이스를 미리 약속해두자**:

| Task | 누가 | 내가 도와줄 부분 |
|---|---|---|
| F2 ScrapingScheduler `08:25` / `08:30` cron | 다른 개발자 | — |
| MorningCurator LLM 프롬프트 | 다른 개발자 | 안전 필터는 재사용 (B0.13) |
| Email infra (Postmark) | 다른 개발자 | — |
| `<MorningSignalCard />` 컴포넌트 | 다른 개발자 | `BriefMessage` variant 확장 *방식*만 합의 |
| `/me/daily-digest` 실제 구현 | 다른 개발자 | 내가 만든 stub 페이지를 교체 |
| `/me/settings` 실제 구현 | 다른 개발자 | 내가 만든 stub 페이지를 교체 |

**내가 미리 깔아두는 인터페이스 (지금 P0 W3 안에서)**:
- `BriefMessage` 의 `variant` prop 자리 — 현재는 `channel='plain'|'tg'|'web'`. wow PRD §14.2 가 `variant='silent'|'morning'|'diary-daily'|'diary-weekly'|'wrapped'` 추가를 명시. 내가 *추가만 하지 말고* 다른 개발자가 ship 할 때 그곳에 패치하기 쉽게 prop 자리만 미리 비워둔다.

### 5.2 M3 (Aug, 4주) — F1 Silent Move

| Task | 의존 | 내 작업 / 다른 개발자 작업 |
|---|---|---|
| `stock_peer_groups` 시드 (200종목 × 5 peer) | B0.1 | 다른 개발자 |
| Sector ETF 가격 수집 (KODEX 반도체 등) | — | 다른 개발자 |
| US peer 매핑 50종목 수동 시드 | — | PO + 다른 개발자 |
| T5 Decoupling detector + S1/S2/S3/S4 Silent Move detector | B0.6 | 다른 개발자 |
| `BriefMessage variant='silent'` UI | — | 다른 개발자 (내 컴포넌트 위에) |
| **내 작업**: `/preview/wow-moments` F1 inline mockup 을 실제 `<SilentMoveCompareCard />` import 로 교체 | — | 다른 개발자가 ship 후 내가 swap |

### 5.3 M4 (Sep, 4주) — F2 정착 + AB + T2/T4

| Task | 누가 |
|---|---|
| Morning Signal A/B (Telegram 단독 vs Email 동시) | 다른 개발자 |
| Brief 포맷 AB (3 vs 5 catalysts) | 다른 개발자 |
| T2 Volume Spike detector | 백엔드 — 내 P0 인프라 위에 추가 |
| T4 News Burst detector | 같음 |

**내 작업**: T2/T4 가 백엔드에 추가되면 wedge brief 변형이 늘어남. `BriefMessage` 가 자동으로 처리 (변경 ❌ — 이미 cause+impact 라벨 시스템).

### 5.4 M5 (Oct, 4주) — F3 Thesis Tracker

> **소유자**: 다른 개발자 (wow PRD §7)

| Task | 누가 |
|---|---|
| V43 `user_theses` 마이그레이션 | 다른 개발자 |
| `AddStockModal` 에 thesis textarea 추가 | 다른 개발자 — 내 watchlist UI 위에 |
| Onboarding `thesis-input` step 추가 | 다른 개발자 — 내 OnboardingFlow 위에 |
| Thesis Scorer LLM 프롬프트 | 다른 개발자 |
| `BriefMessage` 에 `thesisImpact` prop + `<ThesisDeltaChip />` inline | 다른 개발자 |
| Weekly report cron `0 0 21 * * SUN` | 다른 개발자 |
| `/me/thesis-report` 실제 구현 | 다른 개발자 (내 stub 교체) |

### 5.5 P1 Go/No-Go (M5 종료)

- WMBR (Weekly Moved-Brief Recipients) 100+
- Silent Move 👎 < 15%, 클릭률 30%+
- Thesis 입력률 60%+
- footer 정확도 (👎 < 20%)

---

## 6. P2 상세 계획 — Stage 3 (M6~Dec, Nov~Dec, 6주)

### 6.1 M6 (Nov, 4주) — 유료화 + F4 Diary MVP

> **소유자**: 다른 개발자 (F4) + 결제는 양쪽 협업

| Task | 누가 |
|---|---|
| Stripe / 토스페이먼츠 어댑터 | 백엔드 (협업) |
| Free/Pro/Pro+ tier 분기 (JWT claim `tier`) | 백엔드 (역할 PRD §10.1 의 PRO_USER 토대) |
| `/me/billing` 페이지 | 프론트 (내가 만들 가능성 큼 — 결제 UI 는 Stage 4 까지 보류했었지만 여기 필요) |
| V44 `portfolio_daily_snapshots` 테이블 | 다른 개발자 |
| F4 Daily card (15:30 cron) | 다른 개발자 |
| F4 Weekly recap (일 21:00) | 다른 개발자 |
| `/api/og/diary/[type]/[date]/[userId]` Next.js `ImageResponse` | 프론트 (내가 작업) |
| `/me/diary` 실제 구현 | 다른 개발자 (내 stub 교체) |

### 6.2 Dec (12월) — F4 Yearly Wrapped 캠페인

| Task | 누가 |
|---|---|
| Yearly Wrapped (12/31 23:00 cron) | 다른 개발자 |
| 카드 6~10장 PNG 사전 캐시 | 프론트·백엔드 |
| 카톡·인스타·스레드 공유 카드 최적화 | 프론트 (내가 작업) |
| UTM 트래킹 + 전환 funnel 측정 | 프론트 |

### 6.3 P2 Go/No-Go

- 무료→유료 전환 3%+
- MRR ₩2M+
- Yearly Wrapped 카톡 공유율 25%+
- 신규 가입 funnel (diary URL → register) 3%+

---

## 7. P3 (Stage 4+, 2027~) — 보류

지금은 **건드리지 않는다**. 들어가지 마.

| 항목 | 이유 |
|---|---|
| Multi-tenant ORG (B2B 증권사) | wedge 검증 전 |
| API key 발급 (B2B 통합) | 동일 |
| OPERATOR 부분 admin role | wedge 검증 전, RBAC 인프라 비용 큼 |
| PRO_USER 티어 세분화 | 결제 데이터 누적 필요 |
| 일반 13개 카테고리 뉴스 피드 재오픈 | 저작권 처리 결정 필요 (현재 admin) |
| `/articles/[id]`, `/analysis`, `/stocks` 공개 재오픈 | 동일 |
| Subdomain-based multi-tenant | ORG 결정 후 |
| Slack/Discord 발신 채널 | wedge 검증 후, Telegram + Email 로 충분 |

---

## 8. 병렬 개발자와의 조정

### 8.1 누가 무엇을 만드나 (요약)

| 영역 | 내가 (현재 개발자) | 다른 개발자 |
|---|---|---|
| Marketing wedge (Landing, Preview, Onboarding, /b/[id]) | ✅ 완료 | — |
| 회원가입 → 온보딩 → /me 흐름 | ✅ 완료 | — |
| 역할 게이트 (USER/ADMIN) | ✅ 완료 | — |
| 백엔드 5종 (Trigger/Attribution/Brief/Telegram/Repository) | **P0 — 같이 작업** | **P0 — 같이 작업** (TBD: 책임 분담 결정 필요) |
| F1 Silent Move | — | M3 (P1) |
| F2 Morning Signal | — | M2 (P1) |
| F3 Thesis Tracker | — | M5 (P1) |
| F4 Portfolio Diary | — | M6+ (P2) |
| Blog + Agent loop (`20260526` PRD) | 일부 (UI) | 일부 (Agent) |
| 결제·유료화 | TBD | TBD |
| `/api/og/diary/*` PNG 렌더 | 내가 | — |
| 운영자 검수 큐 확장 | — | 같이 |

### 8.2 IA 슬롯 약속 (내가 미리 깔아둔 것)

이미 stub 으로 깔려 있어서 다른 개발자가 swap 만 하면 됨:
- `/me/daily-digest` (F2)
- `/me/thesis-report` (F3)
- `/me/diary` (F4)
- `/me/settings` (횡단)

다른 개발자가 컴포넌트 ship 시 `page.tsx` 내용만 교체. 사이드바·게이트·역할 처리는 그대로.

### 8.3 컴포넌트 확장 약속

| 컴포넌트 | 현재 | 누가 확장 |
|---|---|---|
| `BriefMessage` `channel` prop | `'plain'|'tg'|'web'` | F1/F2/F3/F4 가 `variant` prop 추가 (다른 개발자) |
| `CauseChips` | 6종 cause | F1 silent: `📡 Silent Move` 칩 추가 (다른 개발자) |
| `OnboardingFlow` | 3 step | F3: `thesis-input` step + F2: `notification-settings` step 추가 (다른 개발자) |
| `AddStockModal` | code 입력만 | F3: thesis textarea 추가 (다른 개발자) |
| `WatchlistTable` | code/alert/memo | F3: thesis 컬럼 + thesis_impact chip (다른 개발자) |

### 8.4 충돌 위험 / 조정 필요

| 위험 | 완화 |
|---|---|
| `BriefMessage` variant 충돌 — 동일 prop 을 두 개발자가 동시에 확장 | 한쪽이 base, 다른 쪽이 extension 으로 분리. 또는 prop 이름 다르게 (`channel` vs `variant`) |
| Onboarding `thesis-input` step 추가 위치 | 현재 3step → 4step 으로 늘어남. 진행률 바 (1/4, 2/4) 자동 업데이트 |
| `/preview/wow-moments` 의 F1~F4 inline mockup vs 실제 컴포넌트 | F1~F4 컴포넌트 ship 후 wow-moments 페이지가 inline mockup → 실제 import 로 swap. 내가 작업. |
| 운영자 검수 큐 확장 | wow PRD §17 의 검수 큐 vs 내 P0 B0.17 검수 큐. 같은 어드민 화면을 공유 — 충돌 안 나게 협의 |

---

## 9. 위험 & 완화

| 위험 | 완화 |
|---|---|
| **Yahoo Finance rate limit** (P0 B0.9) | 5분 cron + 1분 안에 200종목 batch. Rate limit 시 5분→10분 fallback. |
| **Telegram bot 미리보기 차단** (한국 KISA 신고 가능성) | 1:1 봇 채팅만 사용. 채널 발송 ❌. |
| **LLM 환각 / 안전 필터 false positive** | 운영자 검수 큐 + 안전 필터 + 사용자 👎 피드백으로 학습 |
| **Stage 0 미달성 시 wedge 자체 재검토** | M1 종료 후 PO 가 5명 인터뷰 + 데이터 검증 |
| **병렬 개발자와 코드 충돌** | 매주 1회 sync, IA 슬롯·컴포넌트 prop 약속 (§8) 준수 |
| **저작권 (뉴스 본문 노출)** | Brief 안전 원칙 (v1 PRD §3) — 본문 노출 ❌, 메타만. P0 코드부터 강제. |
| **비공개 데모 (CLAUDE.md) 유지** | Vercel Authentication, robots noindex, sitemap empty — 이미 적용 |

---

## 10. 즉시 실행 가능한 다음 7일 (W1)

내가 단독으로 시작 가능:

| Day | Task |
|---|---|
| **D1** | B0.1 V41 peer_groups 마이그레이션 작성 + B0.2 V46 daily_briefings 확장 |
| **D2** | I0.1 Telegram bot 생성, TOKEN 주입 + B0.3 `TelegramOutboundAdapter.sendMessage()` 구현 |
| **D3** | B0.3 unit test (실제 telegram 발송) + B0.4 user_telegram_links 테이블 + deep link 생성 |
| **D4** | F0.4 Onboarding Step 2 stocksApi 연결 (PRD §2.4 — 백엔드는 이미 있음) + F0.6 Landing 카운터 stub |
| **D5** | F0.5 Telegram bot deep link 생성 + onboarding_token UI 진입로 |
| **D6** | end-to-end 수동 테스트: 가입 → 종목 5개 → Telegram 봇 연결 → 봇이 "환영" 메시지 발송 |
| **D7** | I0.5 PO 인터뷰 5명 + W1 회고 |

---

## 11. 검증 체크리스트 (각 Priority 종료 시)

### P0 (M1 종료)
- [ ] 1명의 진짜 사용자에게 자동 발송된 Brief 가 도착
- [ ] Telegram 인박스 메시지가 `/me` 웹 인박스와 동기화
- [ ] 운영자가 어드민 검수 큐에서 reject 가능
- [ ] 도움됨 비율 60%+
- [ ] 결제 의향 3명+

### P1 (M5 종료)
- [ ] F2 morning brief 매일 08:30 정시 발송
- [ ] F1 Silent Move 알림이 첫 사용자에게 도착
- [ ] F3 Thesis 입력률 60%+
- [ ] WMBR 100+

### P2 (Dec 종료)
- [ ] 무료→유료 전환 3%+
- [ ] Yearly Wrapped 12/31 발송 + 카톡 공유 5건+
- [ ] MRR ₩2M+

---

## 12. Open Questions

| Q | 결정 필요 |
|---|---|
| Q1 | P0 백엔드 5종을 *내가 다 하나* vs *다른 개발자와 분담*? | 즉시 |
| Q2 | Telegram bot username (예: `@openclaw_brief_bot`) 등록 누가? | W1 |
| Q3 | Yahoo Finance 만으로 충분한가 vs KIS Developers (한국투자증권 API)? | W2 |
| Q4 | 운영자 검수 큐 위치 — 기존 `/dashboard/curation` 안 vs 신규 `/dashboard/briefings`? | W3 |
| Q5 | Brief 카드의 👍👎 피드백을 어떻게 저장? (별도 테이블 vs `daily_briefings` 컬럼) | W3 |
| Q6 | 결제 도입 시점 — M6 (계획) vs 더 빨리? Stage 0 결제 의향 5명 넘으면 앞당김? | M1 종료 시 |

---

## 13. 변경 이력

| 버전 | 일자 | 내용 |
|---|---|---|
| v1.0 | 2026-05-25 | 최초 작성 — mockup 50개 분류, P0~P3 4단계 우선순위, 백엔드 5종을 P0 critical path 로 명시, 병렬 개발자 조정 매트릭스 |
